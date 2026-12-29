package net.chickensmp.duels;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;

/** Everything that keeps the players in and the arena whole. */
final class Guard implements Listener {
    private final DuelsPlugin pl;
    private final Set<UUID> kickedByServer = new java.util.HashSet<>();
    private UUID dying;

    Guard(DuelsPlugin pl) { this.pl = pl; }

    private Duel of(Entity e) { return e instanceof Player ? pl.duels.get(e.getUniqueId()) : null; }
    private boolean here(Entity e) { return e.getWorld() == pl.world; }

    private Duel active(Player p) {
        Duel d = of(p);
        return d != null && d.state != Duel.State.LOADING && d.in(p.getUniqueId()) ? d : null;
    }

    private Arena arena(Location l) {
        for (Arena a : pl.arenas) if (Arena.dist(l.getX(), l.getZ(), a.cx, a.cz) <= a.r + Arena.WALL + 3) return a;
        return null;
    }

    private boolean editable(Block b) {
        Arena a = arena(b.getLocation());
        return a != null && a.state == Arena.State.USED && a.editable(b);
    }

    // ------------------------------------------------------------ ways out

    @EventHandler(priority = EventPriority.LOWEST)
    public void onTeleportFirst(PlayerTeleportEvent e) { teleport(e); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTeleport(PlayerTeleportEvent e) { teleport(e); }

    private void teleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        if (pl.moving.contains(p.getUniqueId())) return;
        Duel d = active(p);
        if (d != null) {
            boolean own = switch (e.getCause()) {
                case ENDER_PEARL, CONSUMABLE_EFFECT, DISMOUNT, UNKNOWN -> true;
                default -> false;
            };
            Location t = e.getTo();
            if (own && !d.locked() && d.arena.inside(t)) {
                double r = Arena.dist(t.getX(), t.getZ(), d.arena.cx, d.arena.cz), max = d.arena.r - 0.5;
                if (r <= max) return;
                // a pearl that hits the wall lands right in front of it
                Location in = t.clone();
                in.setX(d.arena.cx + 0.5 + (t.getX() - d.arena.cx - 0.5) * max / r);
                in.setZ(d.arena.cz + 0.5 + (t.getZ() - d.arena.cz - 0.5) * max / r);
                if (in.getBlock().isPassable() && in.clone().add(0, 1, 0).getBlock().isPassable()) {
                    e.setTo(in);
                    return;
                }
            }
            e.setCancelled(true);
            return;
        }
        // nobody else gets in, except staff
        if (e.getTo().getWorld() == pl.world && e.getFrom().getWorld() != pl.world && !p.hasPermission("chickensmp.duels.admin")) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (p.getWorld() != pl.world || pl.moving.contains(p.getUniqueId())) return;
        Duel d = active(p);
        if (d == null) return;
        Location f = e.getFrom(), t = e.getTo();
        if (d.locked()) {
            if (f.getX() != t.getX() || f.getZ() != t.getZ() || t.getY() > f.getY()) {
                Location s = f.clone();
                s.setYaw(t.getYaw());
                s.setPitch(t.getPitch());
                e.setTo(s);
            }
        } else if (!d.arena.inside(t) && d.arena.inside(f)) e.setTo(f);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Duel d = active(e.getPlayer());
        if (d == null) return;
        String[] w = e.getMessage().substring(1).trim().toLowerCase(Locale.ROOT).split("\\s+");
        String c = w[0];
        if (c.equals("draw") || c.endsWith(":draw")) {
            e.setCancelled(true);
            d.draw(e.getPlayer(), w.length < 2 || !List.of("no", "deny", "decline").contains(w[1]));
            return;
        }
        if (pl.getConfig().getStringList("allowed-commands").contains(c)) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage(pl.msg("no-command"));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPortal(PlayerPortalEvent e) { if (here(e.getPlayer())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityPortal(EntityPortalEvent e) { if (here(e.getEntity())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPortalCreate(PortalCreateEvent e) { if (e.getWorld() == pl.world) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onFlight(PlayerToggleFlightEvent e) { if (active(e.getPlayer()) != null) e.setCancelled(true); }

    /** A pearl from outside can't pull a player out and a pearl from inside is worth nothing later. */
    @EventHandler
    public void onLaunch(ProjectileLaunchEvent e) {
        if (e.getEntity().getShooter() instanceof Player p) {
            Duel d = active(p);
            if (d != null && d.state != Duel.State.FIGHT) e.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ death, quit, join

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent e) {
        Duel d = active(e.getPlayer());
        if (d != null && !e.isCancelled()) d.lost(e.getPlayer());
    }

    /** Marks everything this player drops now, see onItem. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeathMark(PlayerDeathEvent e) {
        if (active(e.getPlayer()) == null) return;
        dying = e.getPlayer().getUniqueId();
        Bukkit.getScheduler().runTask(pl, () -> dying = null);
    }

    /** The loot always drops here, whatever other plugins want. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeathDrops(PlayerDeathEvent e) {
        if (active(e.getPlayer()) == null || !here(e.getPlayer()) || !e.getKeepInventory()) return;
        e.setKeepInventory(false);
        if (e.getDrops().isEmpty()) for (ItemStack i : e.getPlayer().getInventory().getContents()) if (i != null && !i.isEmpty() && !i.containsEnchantment(org.bukkit.enchantments.Enchantment.VANISHING_CURSE)) e.getDrops().add(i.clone());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) { if (e.getRespawnLocation().getWorld() == pl.world) e.setRespawnLocation(pl.spawn()); }

    /** A restart or a maintenance kick is not a lost duel. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent e) {
        String r = PlainTextComponentSerializer.plainText().serialize(e.reason()).toLowerCase(Locale.ROOT);
        boolean server = switch (e.getCause()) {
            case RESTART_COMMAND, WHITELIST -> true;
            default -> r.contains("restart") || r.contains("maintenance") || r.contains("server closed") || r.contains("shutting down");
        };
        if (server && of(e.getPlayer()) != null) kickedByServer.add(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        UUID u = p.getUniqueId();
        boolean server = kickedByServer.remove(u) || pl.stopping || Bukkit.isStopping();
        pl.teams.quit(p);
        pl.combat.remove(u);
        Duel d = of(p);
        if (d == null) return;
        switch (d.state) {
            case LOADING -> { if (d.ffa) d.skip(u); else d.cancel(false); }
            case COUNTDOWN, FIGHT -> {
                if (server) d.cancel(true);
                else if (!p.isDead()) {
                    p.setHealth(0); // drops everything for the winner
                    if (d.state == Duel.State.FIGHT || d.state == Duel.State.COUNTDOWN) d.lost(p); // if the death event was swallowed
                }
            }
            case LOOT -> d.leave(p);
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        pl.welcome(e.getPlayer());
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (e.getPlayer().isOnline()) pl.welcome(e.getPlayer()); }, 100L);
    }

    // ------------------------------------------------------------ damage

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent e) {
        if (!here(e.getEntity())) return;
        if (e.getEntity() instanceof Player p) {
            Duel d = of(p);
            if (d == null || d.state != Duel.State.FIGHT) e.setCancelled(true);
        } else if (e.getEntity() instanceof Item) e.setCancelled(true); // items can't burn or explode
    }

    /** No damage between the members of a team (weapons, arrows, potions). */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onTeamHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player v) || !here(v) || pl.getConfig().getBoolean("friendly-fire", false)) return;
        Entity s = e.getDamager() instanceof Projectile q && q.getShooter() instanceof Entity x ? x : e.getDamager() instanceof AreaEffectCloud c && c.getSource() instanceof Entity y ? y : e.getDamager();
        Duel d = of(v);
        if (d != null && s instanceof Player p && of(p) == d && d.mates(v.getUniqueId(), p.getUniqueId())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player v) || here(v)) return;
        Entity s = e.getDamager() instanceof Projectile q && q.getShooter() instanceof Entity x ? x : e.getDamager();
        if (!(s instanceof Player) || s == v) return;
        long now = System.currentTimeMillis();
        pl.combat.put(v.getUniqueId(), now);
        pl.combat.put(s.getUniqueId(), now);
    }

    // ------------------------------------------------------------ blocks

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreak(BlockBreakEvent e) { block(e.getPlayer(), e.getBlock(), e); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlace(BlockPlaceEvent e) {
        if (!here(e.getPlayer())) return;
        block(e.getPlayer(), e.getBlock(), e);
        Material m = e.getBlockPlaced().getType();
        if (!e.isCancelled() && (e.getBlockPlaced().getState(false) instanceof Container || m == Material.ENDER_CHEST || m.name().endsWith("_SHELF") || m == Material.CHISELED_BOOKSHELF || m == Material.DECORATED_POT || m == Material.LECTERN || m == Material.JUKEBOX || m == Material.CAMPFIRE || m == Material.SOUL_CAMPFIRE)) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(pl.msg("no-container"));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEmpty(PlayerBucketEmptyEvent e) { block(e.getPlayer(), e.getBlock(), e); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onFill(PlayerBucketFillEvent e) { block(e.getPlayer(), e.getBlock(), e); }

    private void block(Player p, Block b, Cancellable e) {
        if (!here(p)) return;
        Duel d = active(p);
        if (d == null) {
            if (!p.isOp() || arena(b.getLocation()) != null) e.setCancelled(true);
        } else if (d.state != Duel.State.FIGHT || !d.arena.editable(b)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent e) {
        Duel d = here(e.getPlayer()) ? active(e.getPlayer()) : null;
        if (d != null && d.locked()) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent e) {
        if (!here(e.getEntity())) return;
        e.blockList().removeIf(b -> !editable(b));
        e.setYield(0);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        if (e.getBlock().getWorld() != pl.world) return;
        e.blockList().removeIf(b -> !editable(b));
        e.setYield(0);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onFlow(BlockFromToEvent e) { if (e.getBlock().getWorld() == pl.world && !editable(e.getToBlock())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onExtend(BlockPistonExtendEvent e) { if (e.getBlock().getWorld() == pl.world) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onRetract(BlockPistonRetractEvent e) { if (e.getBlock().getWorld() == pl.world) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDispense(BlockDispenseEvent e) { if (e.getBlock().getWorld() == pl.world) e.setCancelled(true); }

    // ------------------------------------------------------------ entities and items

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSpawn(CreatureSpawnEvent e) { if (here(e.getEntity())) e.setCancelled(true); }

    /** Crystals and TNT carts are part of the fight. Things that can hold items are not. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityPlace(EntityPlaceEvent e) {
        if (!here(e.getEntity())) return;
        EntityType t = e.getEntityType();
        Arena a = arena(e.getEntity().getLocation());
        if (t != EntityType.END_CRYSTAL && t != EntityType.TNT_MINECART || a == null || !a.inside(e.getEntity().getLocation())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onHanging(HangingPlaceEvent e) { if (here(e.getEntity())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItem(ItemSpawnEvent e) {
        if (!here(e.getEntity())) return;
        Duel.keep(e.getEntity());
        if (dying != null) pl.mark(e.getEntity(), dying);
    }

    /** Loot of different players stays apart, so it can be given back. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onMerge(ItemMergeEvent e) {
        if (here(e.getEntity()) && !java.util.Objects.equals(pl.dropper(e.getEntity()), pl.dropper(e.getTarget()))) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        Duel d = active(e.getPlayer());
        if (d != null && d.locked()) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (here(e.getEntity()) && e.getEntity() instanceof LivingEntity && (!(e.getEntity() instanceof Player p) || active(p) == null)) e.setCancelled(true);
    }

    /** No ender chest and no other storage while the duel runs. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p) || active(p) == null) return;
        InventoryType t = e.getInventory().getType();
        if (t != InventoryType.CRAFTING && t != InventoryType.PLAYER && t != InventoryType.WORKBENCH && t != InventoryType.ANVIL) e.setCancelled(true);
    }
}
