package net.chickensmp.events;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Closes the ways around the event rules:
 * - ender pearls (stasis chambers, "pearl pulls"): a pearl only works in the event it was thrown in, only while its
 *   owner is playing there, and only inside the arena. Pearls from outside never pull a player out, event pearls
 *   never pull anyone (back) in.
 * - portals in event worlds do nothing.
 * - nobody can join or watch an event to get out of a fight.
 * - a player who comes back after logging out in an event can't do anything until the saved items are back.
 */
final class Shield implements Listener {
    private final EventsPlugin plugin;
    private final NamespacedKey round;
    private final Map<UUID, Long> combat = new HashMap<>();
    private final Set<UUID> pending = new HashSet<>();

    Shield(EventsPlugin plugin) {
        this.plugin = plugin;
        this.round = new NamespacedKey(plugin, "round");
    }

    private boolean session(Player p) {
        return plugin.current != null && plugin.current.inSession(p.getUniqueId());
    }

    /** The running game if this player is alive in it right now. */
    private EventGame playing(Player p) {
        EventGame g = plugin.current;
        if (g == null || g.state != EventGame.State.RUNNING || g.paused) return null;
        Participant pa = g.players.get(p.getUniqueId());
        return pa != null && !pa.left && pa.alive && p.getWorld().equals(g.world) && !g.frozen(pa) ? g : null;
    }

    // ------------------------------------------------------------ ender pearls

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPearl(ProjectileLaunchEvent e) {
        if (e.getEntity() instanceof EnderPearl pearl && plugin.isEventWorld(pearl.getWorld()))
            pearl.getPersistentDataContainer().set(round, PersistentDataType.STRING, pearl.getWorld().getName());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPearlHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof EnderPearl pearl) || !(pearl.getShooter() instanceof Player p)) return;
        boolean ours = plugin.isEventWorld(pearl.getWorld());
        if (!ours && !session(p) && !plugin.isEventWorld(p.getWorld())) return; // normal survival pearl
        EventGame g = playing(p);
        boolean valid = ours && g != null && pearl.getWorld().equals(g.world)
            && g.world.getName().equals(pearl.getPersistentDataContainer().get(round, PersistentDataType.STRING));
        if (valid && g.mode.inside(pearl.getLocation())) return;
        e.setCancelled(true);
        pearl.remove();
        plugin.getLogger().info("Blocked a pearl of " + p.getName() + (valid ? " (outside the arena)" : ours ? " (event pearl, not playing)" : " (thrown before the event)"));
        if (valid) {
            giveBack(p);
            p.sendActionBar(Text.c("&cYou can't pearl out of the arena."));
        } else if (!ours) {
            plugin.store.refundPearl(p.getUniqueId()); // thrown before the event: comes back with the items
        }
    }

    /** One pearl back onto a stack that has room (the kits fill every slot), else into a free slot. */
    private static void giveBack(Player p) {
        for (org.bukkit.inventory.ItemStack it : p.getInventory().getStorageContents())
            if (it != null && it.getType() == Material.ENDER_PEARL && Items.isKit(it) && it.getAmount() < it.getMaxStackSize()) {
                it.setAmount(it.getAmount() + 1);
                return;
            }
        p.getInventory().addItem(Items.kit(Material.ENDER_PEARL, 1));
    }

    /** Last line of defence, whatever caused it: pearls and chorus fruit never cross the edge of an event. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSelfTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        if (e.getTo() == null || plugin.teleportAllowed(p.getUniqueId())) return;
        World from = e.getFrom().getWorld(), to = e.getTo().getWorld();
        if (!plugin.isEventWorld(from) && !plugin.isEventWorld(to) && !session(p)) return;
        switch (e.getCause()) {
            case ENDER_PEARL, CONSUMABLE_EFFECT -> {
                EventGame g = playing(p);
                if (g == null || !to.equals(g.world) || !from.equals(g.world) || !g.mode.inside(e.getTo())) e.setCancelled(true);
            }
            case NETHER_PORTAL, END_PORTAL, END_GATEWAY -> e.setCancelled(true);
            default -> {
            }
        }
    }

    /** Removes the pearls a player still has in the air (or in a stasis chamber) in an event world. */
    void clearPearls(Player p) {
        try {
            for (EnderPearl pearl : p.getEnderPearls()) if (plugin.isEventWorld(pearl.getWorld())) pearl.remove();
        } catch (Throwable t) {
            plugin.getLogger().warning("Could not remove the event pearls of " + p.getName() + ": " + t);
        }
    }

    // ------------------------------------------------------------ portals

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPortal(PlayerPortalEvent e) {
        if (plugin.isEventWorld(e.getFrom().getWorld()) || session(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityPortal(EntityPortalEvent e) {
        if (plugin.isEventWorld(e.getFrom().getWorld())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPortalCreate(PortalCreateEvent e) {
        if (plugin.isEventWorld(e.getWorld())) e.setCancelled(true);
    }

    // ------------------------------------------------------------ no escape from a fight into an event

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFight(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player v) || plugin.isEventWorld(v.getWorld())) return;
        Player a = EventGame.attacker(e);
        if (a == null || a.equals(v)) return;
        long now = System.currentTimeMillis();
        combat.put(v.getUniqueId(), now);
        combat.put(a.getUniqueId(), now);
    }

    /** Seconds until this player may join an event, 0 = now. */
    int combatLeft(Player p) {
        Long t = combat.get(p.getUniqueId());
        if (t == null) return 0;
        long left = plugin.getConfig().getInt("combat-block-seconds", 15) * 1000L - (System.currentTimeMillis() - t);
        if (left > 0) return (int) ((left + 999) / 1000);
        combat.remove(p.getUniqueId());
        return 0;
    }

    // ------------------------------------------------------------ back after a logout: locked until the items are restored

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        if (plugin.store.has(id)) pending.add(id);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        pending.remove(e.getPlayer().getUniqueId());
        combat.remove(e.getPlayer().getUniqueId());
    }

    void restored(UUID id) {
        pending.remove(id);
    }

    private void lock(Player p, Cancellable e) {
        if (!pending.isEmpty() && pending.contains(p.getUniqueId())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST) public void lDrop(PlayerDropItemEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lUse(PlayerInteractEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lEntity(PlayerInteractEntityEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lPlace(BlockPlaceEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lBreak(BlockBreakEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lSwap(PlayerSwapHandItemsEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.LOWEST) public void lCommand(PlayerCommandPreprocessEvent e) { lock(e.getPlayer(), e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lPickup(EntityPickupItemEvent e) { if (e.getEntity() instanceof Player p) lock(p, e); }
    @EventHandler(priority = EventPriority.HIGHEST) public void lDamage(EntityDamageEvent e) { if (e.getEntity() instanceof Player p) lock(p, e); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void lClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        lock(p, e);
        // an event item outside an event is gone the moment someone touches it
        if (!session(p) && !plugin.isEventWorld(p.getWorld()) && Items.isKit(e.getCurrentItem())) {
            e.setCancelled(true);
            e.setCurrentItem(null);
            plugin.getLogger().warning("Removed an event item from " + p.getName() + " (outside an event).");
        }
    }

    // ------------------------------------------------------------ nobody in an event world who doesn't belong there

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(org.bukkit.event.player.PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (!plugin.isEventWorld(p.getWorld()) || session(p) || plugin.host(p)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || !plugin.isEventWorld(p.getWorld()) || session(p) || plugin.host(p)) return;
            Location l = plugin.fallbackSpawn();
            plugin.getLogger().warning(p.getName() + " got into the event world without joining - sent to " + l.getWorld().getName());
            plugin.allowTeleport(p, l);
        });
    }
}
