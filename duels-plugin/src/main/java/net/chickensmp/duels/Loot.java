package net.chickensmp.duels;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** What the winner of an FFA can't carry waits here (/duel loot). Items can only be taken out, one click at a time. */
final class Loot implements Listener {
    private final class View implements InventoryHolder {
        final UUID who;
        final Inventory inv = Bukkit.createInventory(this, 54, pl.color("&8ᴅᴜᴇʟ ʟᴏᴏᴛ"));
        View(UUID who) { this.who = who; }
        @Override public Inventory getInventory() { return inv; }
    }

    private final DuelsPlugin pl;
    private final File file;
    private final YamlConfiguration y;

    Loot(DuelsPlugin pl) {
        this.pl = pl;
        file = new File(pl.getDataFolder(), "loot.yml");
        y = YamlConfiguration.loadConfiguration(file);
    }

    boolean has(UUID u) { return y.contains(u.toString()); }

    private List<ItemStack> of(UUID u) {
        List<ItemStack> l = new ArrayList<>();
        if (!has(u)) return l;
        for (ItemStack i : ItemStack.deserializeItemsFromBytes(java.util.Base64.getDecoder().decode(y.getString(u.toString())))) if (i != null && !i.isEmpty()) l.add(i);
        return l;
    }

    private void set(UUID u, List<ItemStack> l) {
        y.set(u.toString(), l.isEmpty() ? null : java.util.Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(l)));
        try {
            y.save(file);
        } catch (IOException e) {
            pl.getLogger().severe("Couldn't save loot.yml: " + e);
        }
    }

    /** Fills the inventory, the rest is kept. */
    void give(Player p, List<ItemStack> items) {
        Map<Integer, ItemStack> over = p.getInventory().addItem(items.toArray(ItemStack[]::new));
        if (over.isEmpty()) {
            p.sendMessage(pl.msg("collected"));
            return;
        }
        List<ItemStack> l = of(p.getUniqueId());
        l.addAll(over.values());
        set(p.getUniqueId(), l);
        p.sendMessage(pl.msg("loot-waiting", "%count%", String.valueOf(l.size())).append(pl.button("&#00FC00&l[OPEN]", "/duel loot", "&fTake your items")));
    }

    void open(Player p) {
        if (!has(p.getUniqueId())) {
            pl.fail(p, "loot-none");
            return;
        }
        View v = new View(p.getUniqueId());
        fill(v);
        p.openInventory(v.inv);
    }

    private void fill(View v) {
        List<ItemStack> l = of(v.who);
        v.inv.clear();
        for (int i = 0; i < Math.min(54, l.size()); i++) v.inv.setItem(i, l.get(i));
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder(false) instanceof View v)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !p.getUniqueId().equals(v.who) || e.getClickedInventory() != v.inv) return;
        List<ItemStack> l = of(v.who);
        int s = e.getSlot();
        if (s >= l.size()) return;
        Map<Integer, ItemStack> over = p.getInventory().addItem(l.get(s).clone());
        if (over.isEmpty()) l.remove(s);
        else {
            if (over.values().iterator().next().getAmount() == l.get(s).getAmount()) {
                pl.fail(p, "loot-full");
                return;
            }
            l.set(s, over.values().iterator().next());
        }
        set(v.who, l);
        fill(v);
        p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.5f, 1.2f);
        if (l.isEmpty()) Bukkit.getScheduler().runTask(pl, () -> p.closeInventory());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) { if (e.getView().getTopInventory().getHolder(false) instanceof View) e.setCancelled(true); }
}
