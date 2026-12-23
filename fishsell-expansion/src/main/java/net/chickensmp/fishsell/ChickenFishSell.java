package net.chickensmp.fishsell;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Tidal fish in EconomyCore's /sell: when the sell menu closes, the custom fish are taken out before EconomyCore
 * counts the items (it would pay the price of a plain cod) and sold through Tidal at their own price.
 * A PlaceholderAPI expansion, so it can be loaded without a restart. %chickenfishsell_sold% = fish sold since it was loaded.
 */
public final class ChickenFishSell extends PlaceholderExpansion implements Listener {
    private static final NamespacedKey FISH = new NamespacedKey("tidal", "fish");
    private String title;
    private long sold;

    @Override public String getIdentifier() { return "chickenfishsell"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public boolean persist() { return true; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("sold") ? String.valueOf(sold) : null; }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClose(InventoryCloseEvent e) {
        Inventory top = e.getInventory();
        if (!(e.getPlayer() instanceof Player p) || !isSell(e, top)) return;
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < top.getSize(); i++) {
            ItemStack it = top.getItem(i);
            if (it != null && !it.isEmpty() && it.getPersistentDataContainer().has(FISH, PersistentDataType.STRING)) slots.add(i);
        }
        if (slots.isEmpty()) return;
        Plugin tidal = Bukkit.getPluginManager().getPlugin("Tidal");
        ItemStack[] fish = new ItemStack[slots.size()];
        for (int i = 0; i < fish.length; i++) {
            fish[i] = top.getItem(slots.get(i)).clone();
            top.setItem(slots.get(i), null);
        }
        double[] r = {0, 0};
        try {
            if (tidal != null && tidal.isEnabled()) {
                Method sell = tidal.getClass().getDeclaredMethod("sell", Player.class, ItemStack[].class);
                sell.setAccessible(true);
                r = (double[]) sell.invoke(tidal, p, fish); // pays and clears the sold entries
            }
        } catch (ReflectiveOperationException | RuntimeException x) {
            Bukkit.getLogger().warning("[ChickenFishSell] could not sell the fish of " + p.getName() + ": " + x);
        }
        // whatever Tidal did not take goes back to the player, never to the price of a plain cod
        for (ItemStack it : fish) if (it != null) p.getInventory().addItem(it).values().forEach(l -> p.getWorld().dropItem(p.getLocation(), l));
        if (r[0] <= 0) return;
        sold += (long) r[0];
        try {
            Method money = tidal.getClass().getDeclaredMethod("money", double.class);
            money.setAccessible(true);
            Method send = tidal.getClass().getDeclaredMethod("send", CommandSender.class, String.class, Object[].class);
            send.setAccessible(true);
            send.invoke(tidal, p, "sold", new Object[] {"count", (long) r[0], "amount", money.invoke(tidal, r[1])});
        } catch (ReflectiveOperationException | RuntimeException x) {
            p.sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&aSold " + (long) r[0] + " fish"));
        }
    }

    private boolean isSell(InventoryCloseEvent e, Inventory top) {
        Plugin eco = Bukkit.getPluginManager().getPlugin("EconomyCore");
        if (eco == null || top.getLocation() != null) return false;
        if (title == null) {
            String t = YamlConfiguration.loadConfiguration(new File(eco.getDataFolder(), "economy/sell/config.yml")).getString("gui.title", "");
            title = PlainTextComponentSerializer.plainText().serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(t)).trim();
        }
        return !title.isEmpty() && PlainTextComponentSerializer.plainText().serialize(e.getView().title()).trim().equals(title);
    }
}
