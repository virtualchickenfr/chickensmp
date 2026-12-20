package net.chickensmp.guiclean;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hides decorative glass panes in chest-like menus by rewriting the inventory packets.
 * The server-side inventory is untouched, so every plugin's click handling stays the same.
 */
public final class GuiClean extends JavaPlugin {
    private volatile boolean enabled, keepNamed;
    private volatile List<String> skip = List.of();
    private PacketListenerCommon listener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        load();
        PacketListener pl = new PacketListener() {
            @Override
            public void onPacketSend(PacketSendEvent e) {
                if (!enabled) return;
                try {
                    if (e.getPacketType() == PacketType.Play.Server.WINDOW_ITEMS) items(e);
                    else if (e.getPacketType() == PacketType.Play.Server.SET_SLOT) slot(e);
                } catch (Throwable t) {
                    // never break inventories because of this
                }
            }
        };
        listener = PacketEvents.getAPI().getEventManager().registerListener(pl, PacketListenerPriority.HIGHEST);
        getLogger().info("GuiClean ready (enabled=" + enabled + ").");
    }

    @Override
    public void onDisable() {
        if (listener != null) PacketEvents.getAPI().getEventManager().unregisterListener(listener);
    }

    private void load() {
        reloadConfig();
        enabled = getConfig().getBoolean("enabled", true);
        keepNamed = getConfig().getBoolean("keep-named", true);
        List<String> l = new ArrayList<>();
        for (String s : getConfig().getStringList("skip-titles")) l.add(s.toLowerCase(Locale.ROOT));
        skip = l;
    }

    /** Size of the open menu's top part, or -1 if it is not a menu we clean. */
    private int topSize(Player p) {
        InventoryView v = p.getOpenInventory();
        if (v == null) return -1;
        InventoryType t = v.getTopInventory().getType();
        if (t == InventoryType.CRAFTING || t == InventoryType.CREATIVE || t == InventoryType.PLAYER) return -1;
        if (!skip.isEmpty()) {
            String title = PlainTextComponentSerializer.plainText().serialize(v.title()).toLowerCase(Locale.ROOT);
            for (String s : skip) if (!s.isEmpty() && title.contains(s)) return -1;
        }
        return v.getTopInventory().getSize();
    }

    private void items(PacketSendEvent e) {
        WrapperPlayServerWindowItems w = new WrapperPlayServerWindowItems(e);
        if (w.getWindowId() == 0 || !(e.getPlayer() instanceof Player p)) return;
        int top = topSize(p);
        if (top <= 0) return;
        List<com.github.retrooper.packetevents.protocol.item.ItemStack> list = w.getItems();
        boolean changed = false;
        for (int i = 0; i < Math.min(top, list.size()); i++) {
            if (filler(list.get(i))) { list.set(i, com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY); changed = true; }
        }
        if (changed) { w.setItems(list); e.markForReEncode(true); }
    }

    private void slot(PacketSendEvent e) {
        WrapperPlayServerSetSlot w = new WrapperPlayServerSetSlot(e);
        if (w.getWindowId() <= 0 || !(e.getPlayer() instanceof Player p)) return;
        int top = topSize(p);
        if (top <= 0 || w.getSlot() < 0 || w.getSlot() >= top) return;
        if (filler(w.getItem())) { w.setItem(com.github.retrooper.packetevents.protocol.item.ItemStack.EMPTY); e.markForReEncode(true); }
    }

    private boolean filler(com.github.retrooper.packetevents.protocol.item.ItemStack pe) {
        if (pe == null || pe.isEmpty()) return false;
        String type = pe.getType().getName().getKey();
        if (!type.endsWith("glass_pane")) return false;
        if (!keepNamed) return true;
        ItemStack it = SpigotConversionUtil.toBukkitItemStack(pe);
        ItemMeta m = it.getItemMeta();
        if (m == null) return true;
        String name = m.hasDisplayName() ? PlainTextComponentSerializer.plainText().serialize(m.displayName())
                : (m.hasItemName() ? PlainTextComponentSerializer.plainText().serialize(m.itemName()) : "");
        if (!name.isBlank()) return false;
        // blank name but real lore -> it is still a button
        if (m.hasLore() && m.lore() != null)
            for (var line : m.lore()) if (!PlainTextComponentSerializer.plainText().serialize(line).isBlank()) return false;
        return true;
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        String sub = a.length == 0 ? "status" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "on" -> { getConfig().set("enabled", true); saveConfig(); enabled = true; }
            case "off" -> { getConfig().set("enabled", false); saveConfig(); enabled = false; }
            case "reload" -> load();
            default -> { }
        }
        s.sendMessage("GuiClean: " + (enabled ? "on" : "off") + ", keep-named " + keepNamed + ", skip " + skip);
        return true;
    }
}
