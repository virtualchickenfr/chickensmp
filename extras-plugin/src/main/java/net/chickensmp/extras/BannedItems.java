package net.chickensmp.extras;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Removes banned items (default: elytra) from inventories, ender chests, containers and shulker/bundle contents. */
final class BannedItems implements Listener {
    private final JavaPlugin plugin;
    private final Set<Material> banned = EnumSet.noneOf(Material.class);
    private boolean enabled;
    private String bypass;

    BannedItems(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
        Bukkit.getScheduler().runTaskTimer(plugin, () -> { if (enabled) for (Player p : Bukkit.getOnlinePlayers()) purgePlayer(p); }, 200L, 200L);
    }

    void reload() {
        banned.clear();
        enabled = plugin.getConfig().getBoolean("banned-items.enabled", true);
        bypass = plugin.getConfig().getString("banned-items.bypass-permission", "");
        List<String> l = plugin.getConfig().getStringList("banned-items.materials");
        if (l.isEmpty()) l = List.of("ELYTRA");
        for (String s : l) { Material m = Material.matchMaterial(s); if (m != null) banned.add(m); }
    }

    private boolean skip(Player p) { return !enabled || banned.isEmpty() || (bypass != null && !bypass.isEmpty() && p.hasPermission(bypass) && !p.isOp()); }

    /** Cleans one stack (also nested shulker boxes / bundles). Returns the cleaned stack or null if it is banned. */
    private ItemStack clean(ItemStack it, int[] count) {
        if (it == null || it.getType().isAir()) return it;
        if (banned.contains(it.getType())) { count[0] += it.getAmount(); return null; }
        if (it.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof ShulkerBox box) {
            Inventory in = box.getInventory();
            boolean changed = false;
            for (int i = 0; i < in.getSize(); i++) {
                ItemStack c = in.getItem(i); ItemStack n = clean(c, count);
                if (n != c) { in.setItem(i, n); changed = true; }
            }
            if (changed) { bsm.setBlockState(box); it = it.clone(); it.setItemMeta(bsm); }
        } else if (it.getItemMeta() instanceof BundleMeta bm && bm.hasItems()) {
            List<ItemStack> keep = new ArrayList<>(); boolean changed = false;
            for (ItemStack c : bm.getItems()) { ItemStack n = clean(c, count); if (n != c) changed = true; if (n != null) keep.add(n); }
            if (changed) { bm.setItems(keep); it = it.clone(); it.setItemMeta(bm); }
        }
        return it;
    }

    int purge(Inventory inv) {
        if (inv == null) return 0;
        int[] count = {0};
        ItemStack[] c = inv.getContents();
        boolean changed = false;
        for (int i = 0; i < c.length; i++) { ItemStack n = clean(c[i], count); if (n != c[i]) { c[i] = n; changed = true; } }
        if (changed) inv.setContents(c);
        return count[0];
    }

    void purgePlayer(Player p) {
        if (skip(p)) return;
        int n = purge(p.getInventory()) + purge(p.getEnderChest());
        ItemStack cur = p.getItemOnCursor();
        if (cur != null && banned.contains(cur.getType())) { n += cur.getAmount(); p.setItemOnCursor(null); }
        if (n > 0) plugin.getLogger().info("Removed " + n + " banned item(s) from " + p.getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> purgePlayer(e.getPlayer()), 20L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p) || skip(p)) return;
        Inventory top = e.getView().getTopInventory();
        Object h = top.getHolder();
        boolean storage = h instanceof org.bukkit.block.Container || h instanceof org.bukkit.block.DoubleChest
            || top.getType() == org.bukkit.event.inventory.InventoryType.ENDER_CHEST
            || (h != null && h.getClass().getName().toLowerCase().contains("enderchest"))
            || (h instanceof org.bukkit.entity.Entity && !(h instanceof org.bukkit.entity.HumanEntity));
        Bukkit.getScheduler().runTask(plugin, () -> {
            int n = (storage ? purge(top) : 0) + purge(p.getInventory());
            if (n > 0) plugin.getLogger().info("Removed " + n + " banned item(s) from a container opened by " + p.getName());
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p && skip(p)) return;
        if (banned.contains(e.getItem().getItemStack().getType())) { e.setCancelled(true); e.getItem().remove(); }
    }
}
