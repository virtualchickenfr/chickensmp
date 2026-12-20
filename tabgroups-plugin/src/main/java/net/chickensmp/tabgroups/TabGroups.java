package net.chickensmp.tabgroups;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate.Action;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate.PlayerInfo;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * One tab list header per rank, shown only while at least one player of that rank
 * is online and visible to the viewer. Headers are fake list entries (packets only);
 * real players are ordered with the vanilla list order, so ranks stay together.
 */
public final class TabGroups extends JavaPlugin implements Listener {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&').hexColors().build();
    private static final EnumSet<Action> ADD = EnumSet.of(Action.ADD_PLAYER, Action.UPDATE_LISTED,
            Action.UPDATE_LATENCY, Action.UPDATE_GAME_MODE, Action.UPDATE_DISPLAY_NAME, Action.UPDATE_LIST_ORDER);

    private LuckPerms lp;
    private final List<String> ranks = new ArrayList<>();
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, String> aliases = new HashMap<>();
    private String format;
    private int latency, emptyLatency, slots, spacers;
    private boolean fill;
    private boolean headers;
    private BukkitTask task;
    /** viewer -> (rank -> header text currently shown) */
    private final Map<UUID, Map<String, Fake>> shown = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        lp = LuckPermsProvider.get();
        load();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        if (task != null) task.cancel();
        for (Player p : Bukkit.getOnlinePlayers()) {
            clear(p);
            p.setPlayerListOrder(0);
        }
        shown.clear();
    }

    private void load() {
        reloadConfig();
        ranks.clear(); texts.clear(); aliases.clear();
        ConfigurationSection rs = getConfig().getConfigurationSection("ranks");
        if (rs != null) for (String k : rs.getKeys(false)) { ranks.add(k.toLowerCase(Locale.ROOT)); texts.put(k.toLowerCase(Locale.ROOT), rs.getString(k, "")); }
        if (!ranks.contains("default")) { ranks.add("default"); texts.put("default", "&7&lMEMBER "); }
        ConfigurationSection as = getConfig().getConfigurationSection("aliases");
        if (as != null) for (String k : as.getKeys(false)) aliases.put(k.toLowerCase(Locale.ROOT), as.getString(k, "default").toLowerCase(Locale.ROOT));
        format = getConfig().getString("header-format", "%prefix%&7(%count%)");
        latency = getConfig().getInt("header-latency", 0);
        emptyLatency = getConfig().getInt("empty-latency", -1);
        slots = Math.min(80, Math.max(0, getConfig().getInt("slots", 80)));
        spacers = Math.max(0, getConfig().getInt("spacer-lines", 2));
        fill = getConfig().getBoolean("fill-empty-slots", true);
        headers = getConfig().getBoolean("headers", false);
        if (task != null) task.cancel();
        int ticks = Math.max(5, getConfig().getInt("refresh-ticks", 20));
        task = Bukkit.getScheduler().runTaskTimer(this, this::refresh, 20L, ticks);
    }

    /** Rank of a player = the configured rank with the highest LuckPerms weight among his groups. */
    String rankOf(Player p) {
        User u = lp.getUserManager().getUser(p.getUniqueId());
        if (u == null) return "default";
        String best = "default";
        int bestW = Integer.MIN_VALUE;
        for (Group g : u.getInheritedGroups(u.getQueryOptions())) {
            String n = g.getName().toLowerCase(Locale.ROOT);
            n = aliases.getOrDefault(n, n);
            if (!ranks.contains(n)) continue;
            int w = g.getWeight().orElse(0);
            if (w > bestW || (w == bestW && ranks.indexOf(n) < ranks.indexOf(best))) { bestW = w; best = n; }
        }
        return best;
    }

    private String headerText(String rank, int count) {
        String t = texts.getOrDefault(rank, "");
        if (t == null || t.isEmpty()) {
            Group g = lp.getGroupManager().getGroup(rank);
            String prefix = g == null ? null : g.getCachedData().getMetaData().getPrefix();
            t = prefix == null || prefix.isBlank() ? "&7&l" + rank.toUpperCase(Locale.ROOT) + " " : prefix;
        }
        t = t.replace("&r", "");
        if (!t.endsWith(" ")) t = t + " ";
        return format.replace("%prefix%", t).replace("%count%", String.valueOf(count));
    }

    private int base(String rank) {
        int i = ranks.indexOf(rank);
        return (ranks.size() - Math.max(0, i)) * 100;
    }

    static UUID headerId(String rank) {
        return UUID.nameUUIDFromBytes(("chickensmp-tabgroups:" + rank).getBytes(StandardCharsets.UTF_8));
    }

    private String profileName(String key) {
        String h = Integer.toHexString(key.hashCode() & 0xfffffff);
        return ("!t" + h).substring(0, Math.min(16, 2 + h.length()));
    }

    void refresh() {
        Map<UUID, String> rankOf = new HashMap<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            String r = rankOf(p);
            rankOf.put(p.getUniqueId(), r);
            int order = base(r);
            if (p.getPlayerListOrder() != order) p.setPlayerListOrder(order);
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Map<String, Integer> counts = new HashMap<>();
            int visible = 0;
            for (Player t : Bukkit.getOnlinePlayers()) {
                if (t != viewer && !viewer.canSee(t)) continue;
                counts.merge(rankOf.get(t.getUniqueId()), 1, Integer::sum);
                visible++;
            }
            Map<String, Fake> want = new LinkedHashMap<>();
            if (!headers) { apply(viewer, want); continue; } // normal tab list: only sorted by rank
            List<String> present = new ArrayList<>();
            for (String r : ranks) if (counts.containsKey(r)) present.add(r);
            for (int i = 0; i < present.size(); i++) {
                String r = present.get(i);
                int b = base(r);
                want.put(r, new Fake(headerText(r, counts.get(r)), b + 50, latency));
                if (i < present.size() - 1) for (int k = 1; k <= spacers; k++) want.put("sp:" + r + ":" + k, new Fake("", b - k, emptyLatency));
            }
            if (fill) {
                int free = slots - visible - want.size();
                for (int k = 0; k < free; k++) want.put("fill:" + k, new Fake("", -1000 - k, emptyLatency));
            }
            apply(viewer, want);
        }
    }

    record Fake(String text, int order, int latency) {}

    private void apply(Player viewer, Map<String, Fake> want) {
        Map<String, Fake> have = shown.computeIfAbsent(viewer.getUniqueId(), k -> new HashMap<>());
        List<UUID> remove = new ArrayList<>();
        for (String key : new ArrayList<>(have.keySet())) if (!want.containsKey(key)) { remove.add(headerId(key)); have.remove(key); }
        if (!remove.isEmpty()) send(viewer, new WrapperPlayServerPlayerInfoRemove(remove));
        List<PlayerInfo> add = new ArrayList<>();
        List<PlayerInfo> change = new ArrayList<>();
        for (Map.Entry<String, Fake> e : want.entrySet()) {
            String key = e.getKey();
            Fake f = e.getValue();
            Fake old = have.get(key);
            if (f.equals(old)) continue;
            PlayerInfo info = new PlayerInfo(new UserProfile(headerId(key), profileName(key)), true, f.latency(),
                    GameMode.SURVIVAL, LEGACY.deserialize(f.text()), null, f.order(), false);
            (old == null ? add : change).add(info);
            have.put(key, f);
        }
        if (!add.isEmpty()) send(viewer, new WrapperPlayServerPlayerInfoUpdate(ADD, add));
        if (!change.isEmpty()) send(viewer, new WrapperPlayServerPlayerInfoUpdate(
                EnumSet.of(Action.UPDATE_DISPLAY_NAME, Action.UPDATE_LIST_ORDER), change));
    }

    private void clear(Player viewer) {
        Map<String, Fake> have = shown.remove(viewer.getUniqueId());
        if (have == null || have.isEmpty()) return;
        List<UUID> ids = new ArrayList<>();
        for (String r : have.keySet()) ids.add(headerId(r));
        send(viewer, new WrapperPlayServerPlayerInfoRemove(ids));
    }

    private void send(Player p, Object wrapper) {
        try {
            PacketEvents.getAPI().getPlayerManager().sendPacket(p,
                    (com.github.retrooper.packetevents.wrapper.PacketWrapper<?>) wrapper);
        } catch (Throwable t) {
            getLogger().warning("Could not send tab packet to " + p.getName() + ": " + t);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        shown.remove(e.getPlayer().getUniqueId());
        Bukkit.getScheduler().runTaskLater(this, this::refresh, 10L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        shown.remove(e.getPlayer().getUniqueId());
        Bukkit.getScheduler().runTaskLater(this, this::refresh, 2L);
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent e) {
        Bukkit.getScheduler().runTaskLater(this, this::refresh, 5L);
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("reload")) {
            for (Player p : Bukkit.getOnlinePlayers()) clear(p);
            load();
            refresh();
            s.sendMessage("§b§lTAB §7» §fReloaded, " + ranks.size() + " ranks.");
            return true;
        }
        s.sendMessage("§b§lTAB §7» §fRanks online:");
        Map<String, List<String>> by = new LinkedHashMap<>();
        for (Player p : Bukkit.getOnlinePlayers()) by.computeIfAbsent(rankOf(p), k -> new ArrayList<>()).add(p.getName());
        for (String r : ranks) if (by.containsKey(r)) s.sendMessage(" §7" + r + " §f" + String.join(", ", by.get(r)));
        s.sendMessage("§7/tabgroups reload");
        return true;
    }
}
