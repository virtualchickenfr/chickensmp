package net.chickensmp.fishsell;

import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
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
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("sold") ? String.valueOf(sold) : null; }

    private static boolean isFish(ItemStack it) {
        return it != null && !it.isEmpty() && it.getPersistentDataContainer().has(FISH, PersistentDataType.STRING);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClose(InventoryCloseEvent e) {
        Inventory top = e.getInventory();
        if (!(e.getPlayer() instanceof Player p) || !isSell(e, top)) return;
        List<ItemStack> found = new ArrayList<>();
        for (int i = 0; i < top.getSize(); i++) {
            ItemStack it = top.getItem(i);
            if (isFish(it)) {
                found.add(it.clone());
                top.setItem(i, null);
            } else if (it != null && it.getItemMeta() instanceof BlockStateMeta m && m.hasBlockState() && m.getBlockState() instanceof ShulkerBox box) {
                boolean any = false; // EconomyCore also sells what is inside a shulker box
                for (int j = 0; j < box.getInventory().getSize(); j++) if (isFish(box.getInventory().getItem(j))) {
                    found.add(box.getInventory().getItem(j).clone());
                    box.getInventory().setItem(j, null);
                    any = true;
                }
                if (any) {
                    m.setBlockState(box);
                    it.setItemMeta(m);
                    top.setItem(i, it);
                }
            }
        }
        if (found.isEmpty()) return;
        Plugin tidal = Bukkit.getPluginManager().getPlugin("Tidal");
        ItemStack[] fish = found.toArray(new ItemStack[0]);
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

    /** /worthmanager set <item> <price> is for players only; this makes it work from the console too (prices change without a restart). */
    @EventHandler(ignoreCancelled = true)
    public void onConsole(ServerCommandEvent e) {
        if (!(e.getSender() instanceof ConsoleCommandSender) || !e.getCommand().matches("worthmanager set [A-Za-z_]+ [0-9.]+")) return;
        PluginCommand cmd = Bukkit.getPluginCommand("worthmanager");
        if (cmd == null) return;
        e.setCancelled(true);
        String[] args = e.getCommand().substring("worthmanager ".length()).split(" ");
        UUID id = new UUID(0, 0);
        Player admin = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class}, (o, m, a) -> switch (m.getName()) {
            case "hasPermission", "isOp", "isOnline", "isPermissionSet" -> true;
            case "getName" -> "Console";
            case "getUniqueId" -> id;
            case "getServer" -> Bukkit.getServer();
            case "getLocation" -> Bukkit.getWorlds().get(0).getSpawnLocation();
            case "getWorld" -> Bukkit.getWorlds().get(0);
            case "hashCode" -> 0;
            case "equals" -> o == a[0];
            case "toString" -> "Console";
            case "sendMessage", "sendRichMessage" -> {
                for (Object x : a) if (x instanceof String t) Bukkit.getConsoleSender().sendMessage(t); else if (x instanceof Component t) Bukkit.getConsoleSender().sendMessage(t);
                yield null;
            }
            default -> m.isDefault() ? InvocationHandler.invokeDefault(o, m, a) : m.getReturnType() == boolean.class ? (Object) false : m.getReturnType() == int.class ? (Object) 0
                    : m.getReturnType() == long.class ? (Object) 0L : m.getReturnType() == float.class ? (Object) 0f : m.getReturnType() == double.class ? (Object) 0d : null;
        });
        try {
            cmd.getExecutor().onCommand(admin, cmd, "worthmanager", args);
        } catch (RuntimeException x) {
            Bukkit.getLogger().warning("[ChickenFishSell] worthmanager: " + x);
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
