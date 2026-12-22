package net.chickensmp.guiclean;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.event.UserDisconnectEvent;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemModel;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerOpenWindow;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One look for every chest menu, done in the inventory packets only (the server-side items never change):
 * decorative glass panes disappear and buttons made of panes, arrows and barriers get the icons of the resource pack.
 * Works for normal menus and for menus that only exist as packets (EconomyCore).
 */
public final class GuiClean extends JavaPlugin {
    private record Window(int id, int size, String title) { }

    private volatile boolean enabled, icons, lightTitles;
    private volatile List<String> skip = List.of();
    private final Map<UUID, Window> open = new ConcurrentHashMap<>();
    private PacketListenerCommon listener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        load();
        PacketListener pl = new PacketListener() {
            @Override
            public void onPacketSend(PacketSendEvent e) {
                if (e.getPacketType() != PacketType.Play.Server.OPEN_WINDOW && !enabled) return;
                try {
                    if (e.getPacketType() == PacketType.Play.Server.OPEN_WINDOW) window(e);
                    else if (e.getPacketType() == PacketType.Play.Server.WINDOW_ITEMS) items(e);
                    else if (e.getPacketType() == PacketType.Play.Server.SET_SLOT) slot(e);
                } catch (Throwable t) {
                    // never break inventories because of this
                }
            }

            @Override
            public void onUserDisconnect(UserDisconnectEvent e) {
                if (e.getUser() != null && e.getUser().getUUID() != null) open.remove(e.getUser().getUUID());
            }
        };
        listener = PacketEvents.getAPI().getEventManager().registerListener(pl, PacketListenerPriority.HIGHEST);
        getLogger().info("GuiClean ready (enabled=" + enabled + ", icons=" + icons + ").");
    }

    @Override
    public void onDisable() {
        if (listener != null) PacketEvents.getAPI().getEventManager().unregisterListener(listener);
    }

    private void load() {
        reloadConfig();
        getConfig().options().copyDefaults(true);
        enabled = getConfig().getBoolean("enabled", true);
        icons = getConfig().getBoolean("icons", true);
        lightTitles = getConfig().getBoolean("light-titles", true);
        List<String> l = new ArrayList<>();
        for (String s : getConfig().getStringList("skip-titles")) l.add(s.toLowerCase(Locale.ROOT));
        skip = l;
    }

    private static String plain(Component c) {
        return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c);
    }

    private void window(PacketSendEvent e) {
        UUID id = e.getUser().getUUID();
        if (id == null) return;
        WrapperPlayServerOpenWindow w = new WrapperPlayServerOpenWindow(e);
        int type = w.getType(), size = type >= 0 && type <= 5 ? (type + 1) * 9 : type == 16 ? 5 : -1; // chests and hoppers
        String title = plain(w.getTitle()).toLowerCase(Locale.ROOT);
        for (String s : skip) if (!s.isEmpty() && title.contains(s)) size = -1;
        // a real chest, barrel or hopper in the world is storage, not a menu
        // (hopper menus made by plugins report a location too, so they are not checked)
        if (size >= 9 && e.getPlayer() instanceof Player p) {
            InventoryView v = p.getOpenInventory();
            if (v != null && v.getTopInventory().getLocation() != null && v.getTopInventory().getSize() == size) size = -1;
        }
        open.put(id, new Window(w.getContainerId(), size, title));
        // chests, hoppers and shulker boxes are dark in the resource pack (Bedrock players don't have it)
        if (enabled && lightTitles && (type >= 0 && type <= 5 || type == 16 || type == 20) && id.getMostSignificantBits() != 0) {
            Component t = w.getTitle(), l = light(t, true);
            if (!l.equals(t)) { w.setTitle(l); e.markForReEncode(true); }
        }
    }

    private static final TextColor LIGHT = TextColor.color(0xE2E6ED);

    /** Black and dark gray title text becomes light, every other colour stays. */
    static Component light(Component c, boolean root) {
        if (c == null) return Component.empty();
        TextColor k = c.color();
        if (k == null ? root : dark(k)) c = c.color(LIGHT);
        if (c.children().isEmpty()) return c;
        List<Component> l = new ArrayList<>();
        for (Component x : c.children()) l.add(light(x, false));
        return c.children(l);
    }

    private static boolean dark(TextColor k) {
        int hi = Math.max(k.red(), Math.max(k.green(), k.blue())), lo = Math.min(k.red(), Math.min(k.green(), k.blue()));
        return hi < 0x78 && hi - lo < 0x18;
    }

    private Window menu(PacketSendEvent e, int windowId) {
        UUID id = e.getUser().getUUID();
        Window w = id == null || windowId <= 0 ? null : open.get(id);
        return w == null || w.id != windowId || w.size <= 0 ? null : w;
    }

    private void items(PacketSendEvent e) {
        WrapperPlayServerWindowItems w = new WrapperPlayServerWindowItems(e);
        Window m = menu(e, w.getWindowId());
        if (m == null) return;
        List<ItemStack> list = w.getItems();
        boolean changed = false;
        for (int i = 0; i < Math.min(m.size, list.size()); i++) {
            ItemStack a = list.get(i), b = view(a);
            if (a != b) { list.set(i, b); changed = true; }
        }
        if (changed) { w.setItems(list); e.markForReEncode(true); }
    }

    private void slot(PacketSendEvent e) {
        WrapperPlayServerSetSlot w = new WrapperPlayServerSetSlot(e);
        Window m = menu(e, w.getWindowId());
        if (m == null || w.getSlot() < 0 || w.getSlot() >= m.size) return;
        ItemStack a = w.getItem(), b = view(a);
        if (a != b) { w.setItem(b); e.markForReEncode(true); }
    }

    /** What the player sees instead of this item (the same object = unchanged). */
    private ItemStack view(ItemStack it) {
        if (it == null || it.isEmpty()) return it;
        String type = it.getType().getName().getKey();
        boolean pane = type.endsWith("glass_pane");
        boolean blank = blankModel(it);
        if (!pane && !blank && !type.equals("arrow") && !type.equals("barrier")) return it;
        Component custom = it.getComponentOr(ComponentTypes.CUSTOM_NAME, null);
        if (custom == null) return it; // a normal item somebody owns
        String name = plain(custom).trim();
        if (pane && name.isEmpty()) return lore(it) ? it : ItemStack.EMPTY;
        if (!icons) return it;
        String icon = icon(type, pane, blank, name.toUpperCase(Locale.ROOT));
        if (icon == null) return it;
        ItemStack c = it.copy();
        c.setComponent(ComponentTypes.ITEM_MODEL, new ItemModel(new ResourceLocation("chickensmp", "gui/" + icon)));
        return c;
    }

    private static boolean blankModel(ItemStack it) {
        ItemModel m = it.getComponentOr(ComponentTypes.ITEM_MODEL, null);
        return m != null && m.getModelLocation() != null && "chickensmp:blank".equals(m.getModelLocation().toString());
    }

    private static boolean lore(ItemStack it) {
        var l = it.getComponentOr(ComponentTypes.LORE, null);
        if (l != null) for (Component c : l.getLines()) if (!plain(c).isBlank()) return true;
        return false;
    }

    private static boolean has(String name, String... words) {
        for (String w : words) if (name.contains(w)) return true;
        return false;
    }

    /** Icon by the button's name first, then by the colour of the pane. */
    static String icon(String type, boolean pane, boolean blank, String n) {
        boolean red = type.startsWith("red_"), green = type.startsWith("lime_") || type.startsWith("green_");
        boolean gray = type.startsWith("gray_") || type.startsWith("light_gray_") || type.startsWith("black_");
        if (n.startsWith("+")) return "plus";
        if (n.startsWith("-") && n.length() > 1) return "minus";
        if (has(n, "NEXT")) return "next";
        if (has(n, "PREV")) return "prev";
        if (type.equals("arrow") && n.startsWith("PAGE") && n.endsWith("»")) return "next";
        if (type.equals("arrow") && n.startsWith("« PAGE")) return "prev";
        if (has(n, "BACK")) return "back";
        if (has(n, "CLOSE")) return "close";
        if (has(n, "CANCEL", "DECLINE", "DENY", "ABORT")) return "cancel";
        if (gray && has(n, "CONFIRM", "SAVE")) return "confirm_off";
        if (!gray && has(n, "CONFIRM", "SAVE", "ACCEPT") && (pane || blank)) return red ? "delete" : "confirm";
        if (blank && has(n, "OFF", "AWAY")) return "cancel";
        if (!pane) return null;
        if (red && has(n, "DELETE", "REMOVE", "WIPE", "RESET", "LEAVE", "DISBAND")) return "delete";
        if (red) return n.length() > 3 ? "tile_red" : "cancel";
        if (green && has(n, "BUY", "YES", "OK", "CLAIM", "CREATE", "SELL", "DONE")) return "confirm";
        if (green) return "tile_green";
        if (gray) return n.startsWith("#") || has(n, "EMPTY", "NOBODY") ? "empty" : "tile_gray";
        if (type.startsWith("yellow_")) return "tile_yellow";
        if (type.startsWith("white_")) return "tile_white";
        if (type.startsWith("orange_") || type.startsWith("brown_")) return "tile_orange";
        if (type.startsWith("purple_") || type.startsWith("magenta_") || type.startsWith("pink_")) return "tile_purple";
        return type.startsWith("glass_") ? null : "tile_blue";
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
        s.sendMessage("GuiClean: " + (enabled ? "on" : "off") + ", icons " + (icons ? "on" : "off") + ", skip " + skip);
        return true;
    }
}
