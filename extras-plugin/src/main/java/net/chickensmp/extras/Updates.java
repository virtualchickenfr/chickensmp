package net.chickensmp.extras;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

/** The update screen: a dialog with banner, one icon + text per change; once per update after joining, always with /updates. */
@SuppressWarnings("UnstableApiUsage")
final class Updates implements Listener {
    private record Entry(ItemStack icon, String name, List<String> text) {}
    private record Button(String text, String command) {}
    private record Update(String id, String title, String date, List<Entry> entries, List<Button> buttons) {}

    static final String PRE = "&#00A4FC&lUPDATES &r&7» &f";
    /** 4 x 2 tiles of chickensmp:font/update/banner.png (256 x 72 px), F801 = -1 px */
    private static final String BANNER = "\uEC30\uF801\uEC31\uF801\uEC32\uF801\uEC33\n\n\n\n\uEC34\uF801\uEC35\uF801\uEC36\uF801\uEC37\n\n\n";
    private static final int WIDTH = 270;

    private final Extras pl;
    private final NamespacedKey seen;
    private final Map<UUID, BukkitTask> waiting = new HashMap<>();
    private final Set<UUID> pack = new HashSet<>();
    private List<Update> updates = List.of();

    Updates(Extras pl) {
        this.pl = pl;
        seen = new NamespacedKey(pl, "update_seen");
        load();
    }

    int load() {
        File f = new File(pl.getDataFolder(), "updates.yml");
        if (!f.isFile()) pl.saveResource("updates.yml", false);
        List<Update> l = new ArrayList<>();
        for (Map<?, ?> m : YamlConfiguration.loadConfiguration(f).getMapList("updates")) {
            List<Entry> es = new ArrayList<>();
            for (Object o : list(m.get("entries"))) if (o instanceof Map<?, ?> e) {
                List<String> t = new ArrayList<>();
                for (Object x : list(e.get("text"))) t.add(String.valueOf(x));
                es.add(new Entry(icon(String.valueOf(e.get("icon"))), str(e.get("name")), t));
            }
            List<Button> bs = new ArrayList<>();
            for (Object o : list(m.get("buttons"))) if (o instanceof Map<?, ?> b) bs.add(new Button(str(b.get("text")), str(b.get("command"))));
            if (m.get("id") != null && !es.isEmpty()) l.add(new Update(str(m.get("id")), str(m.get("title")), str(m.get("date")), es, bs));
        }
        updates = l;
        return l.size();
    }

    private static List<?> list(Object o) { return o instanceof List<?> l ? l : List.of(); }
    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static Component c(String s) { return Extras.c(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE); }

    private ItemStack icon(String s) {
        if (s.contains("/")) {
            ItemStack it = new ItemStack(Material.STICK);
            it.setData(DataComponentTypes.ITEM_MODEL, s.contains(":") ? Key.key(s) : Key.key("chickensmp", s));
            return it;
        }
        Material m = Material.matchMaterial(s.toUpperCase(Locale.ROOT));
        if (m == null || !m.isItem()) {
            pl.getLogger().warning("updates.yml: unknown icon " + s);
            m = Material.PAPER;
        }
        return new ItemStack(m);
    }

    // ------------------------------------------------------------------ screen

    void open(Player p, int index) {
        if (updates.isEmpty()) {
            p.sendMessage(c(PRE + "There are no updates yet."));
            return;
        }
        int i = Math.max(0, Math.min(index, updates.size() - 1));
        Update u = updates.get(i);
        if (i == 0) p.getPersistentDataContainer().set(seen, PersistentDataType.STRING, u.id);
        if (!dialogs(p)) {
            chat(p, u);
            return;
        }
        List<DialogBody> body = new ArrayList<>();
        body.add(DialogBody.plainMessage(Component.text(BANNER), WIDTH));
        body.add(DialogBody.plainMessage(c("&7" + u.date), WIDTH));
        for (Entry e : u.entries) {
            StringBuilder t = new StringBuilder("&#00A4FC&l" + e.name);
            for (String s : e.text) t.append("\n&r&f").append(s);
            body.add(DialogBody.item(e.icon, DialogBody.plainMessage(c(t.toString()), WIDTH), false, false, 16, 16));
        }
        List<ActionButton> bs = new ArrayList<>();
        for (Button b : u.buttons) bs.add(button("&f" + b.text, "/" + b.command));
        if (i + 1 < updates.size()) bs.add(button("&fOlder Update", "/updates " + (i + 2)));
        ActionButton ok = ActionButton.create(c("&#00FC00Got it"), null, 130, null);
        Dialog d = Dialog.create(f -> f.empty()
            .base(DialogBase.builder(c("&#00A4FC&l" + u.title)).canCloseWithEscape(true).pause(false).afterAction(DialogBase.DialogAfterAction.CLOSE).body(body).build())
            .type(bs.isEmpty() ? DialogType.notice(ok) : DialogType.multiAction(bs, ok, 2)));
        p.showDialog(d);
        p.playSound(p.getLocation(), Sound.UI_TOAST_IN, 0.8f, 1.1f);
    }

    private static ActionButton button(String text, String command) {
        return ActionButton.create(c(text), null, 130, DialogAction.staticAction(ClickEvent.runCommand(command)));
    }

    private void chat(Player p, Update u) {
        p.sendMessage(c(""));
        p.sendMessage(c(PRE + "&#00A4FC&l" + u.title + " &r&7" + u.date));
        for (Entry e : u.entries) p.sendMessage(c(" &#00A4FC▪ &f" + e.name.charAt(0) + e.name.substring(1).toLowerCase(Locale.ROOT) + (e.text.isEmpty() ? "" : "&7: " + String.join(" ", e.text))));
        p.sendMessage(c(""));
    }

    /** Dialogs exist since 1.21.6; Bedrock and older clients get the text in chat. */
    private static boolean dialogs(Player p) {
        if (p.getUniqueId().getMostSignificantBits() == 0) return false;
        try {
            Object api = Class.forName("com.viaversion.viaversion.api.Via").getMethod("getAPI").invoke(null);
            Object v = Class.forName("com.viaversion.viaversion.api.ViaAPI").getMethod("getPlayerVersion", UUID.class).invoke(api, p.getUniqueId());
            return !(v instanceof Integer n) || n < 0 || n >= 771;
        } catch (ReflectiveOperationException | LinkageError e) {
            return true;
        }
    }

    // ------------------------------------------------------------------ join

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (updates.isEmpty() || !pl.getConfig().getBoolean("updates.show-on-join", true)) return;
        String id = updates.get(0).id;
        if (!p.hasPlayedBefore()) { // new players get the guide, everything is new for them
            p.getPersistentDataContainer().set(seen, PersistentDataType.STRING, id);
            return;
        }
        if (id.equals(p.getPersistentDataContainer().get(seen, PersistentDataType.STRING))) return;
        UUID u = p.getUniqueId();
        long start = System.currentTimeMillis();
        stop(u);
        waiting.put(u, Bukkit.getScheduler().runTaskTimer(pl, () -> {
            long ms = System.currentTimeMillis() - start;
            if (!p.isOnline() || ms > 300_000) { stop(u); return; }
            if (p.getWorld().getName().equals("chickenauth_limbo") || p.isDead()) return;          // still logging in
            if (!pack.contains(u) && ms < pl.getConfig().getLong("updates.fallback-seconds", 12) * 1000) return; // pack still loading
            if (p.getOpenInventory().getTopInventory().getType() != InventoryType.CRAFTING) return; // another menu is open
            stop(u);
            open(p, 0);
        }, 40L, 10L));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPack(PlayerResourcePackStatusEvent e) {
        if (e.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED) Bukkit.getScheduler().runTaskLater(pl, () -> pack.add(e.getPlayer().getUniqueId()), 15L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        stop(e.getPlayer().getUniqueId());
        pack.remove(e.getPlayer().getUniqueId());
    }

    private void stop(UUID u) {
        BukkitTask t = waiting.remove(u);
        if (t != null) t.cancel();
    }

    // ------------------------------------------------------------------ /updates [number|reload]

    void command(CommandSender s, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("reload") && s.hasPermission("chickensmp.extras.admin")) {
            s.sendMessage(c(PRE + "Loaded &#FCE300" + load() + " &fupdates."));
            return;
        }
        if (!(s instanceof Player p)) {
            s.sendMessage(c(PRE + "&cOnly players can do that."));
            return;
        }
        int n = 1;
        if (a.length > 0) try { n = Integer.parseInt(a[0]); } catch (NumberFormatException ignored) { }
        open(p, n - 1);
    }
}
