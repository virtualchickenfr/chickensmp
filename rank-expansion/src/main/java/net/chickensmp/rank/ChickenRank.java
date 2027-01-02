package net.chickensmp.rank;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.Configurable;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * The tier (LT5 to HT1): made of everything the leaderboards count (kills, deaths, playtime, money, shards). Shown only under the player
 * (TAB below-name) and on the scoreboard. Loaded with /papi reload, settings in plugins/PlaceholderAPI/config.yml, expansions.chickenrank.
 * %chickenrank_name% (with colour), _plain, _color, _points, _parts
 * Board at spawn: %chickenrank_top_<n>_name|tier|points%, %chickenrank_position%. Everybody, offline too: read from EconomyCore's leaderboards.
 * %chickenrank_lb_<kills|deaths|playtime|balance|shards>_<n>_name|value%, %chickenrank_lb_<board>_position%: EconomyCore's leaderboards, but
 * with the last good state. EconomyCore empties them for up to 5 minutes after every /profilemanager edit.
 */
public final class ChickenRank extends PlaceholderExpansion implements Listener, Taskable, Configurable {
    private final Map<UUID, Score> scores = new ConcurrentHashMap<>();
    private static final String[] BOARDS = {"kills", "deaths", "playtime", "balance", "shards"};
    private record Entry(String name, Score score) {}
    private volatile List<Entry> top = List.of();
    private volatile Map<String, Integer> places = Map.of();
    private record Board(List<String[]> rows, Map<String, Integer> places) {}
    private volatile Map<String, Board> boards = Map.of();
    private BukkitTask timer, reader;

    @Override public String getIdentifier() { return "chickenrank"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.3.0"; }

    /** Value that gives all 200 points of a category. */
    @Override public Map<String, Object> getDefaults() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("full-kills", 1000);
        m.put("full-kd", 3);
        m.put("full-playtime-days", 60);
        m.put("full-money-millions", 10000);
        m.put("full-shards", 50000);
        m.put("update-seconds", 10);
        m.put("board-seconds", 60);
        return m;
    }

    @Override public String onRequest(OfflinePlayer p, String params) {
        if (params.startsWith("top_")) return top(params.split("_"));
        if (params.startsWith("lb_")) return board(p, params.split("_"));
        if (p == null) return "";
        if (params.equals("position")) {
            Integer place = p.getName() == null ? null : places.get(p.getName().toLowerCase(Locale.ROOT));
            return place == null ? "-" : String.valueOf(place);
        }
        Score s = scores.get(p.getUniqueId());
        if (s == null) return ""; // the first seconds after joining
        return switch (params) {
            case "name" -> s.color() + "&l" + s.name();
            case "plain" -> s.name();
            case "color" -> s.color();
            case "points" -> String.valueOf(s.points());
            case "parts" -> s.parts();
            default -> null;
        };
    }

    /** lb, board, number, what - or lb, board, position */
    private String board(OfflinePlayer p, String[] a) {
        if (a.length < 3 || !List.of(BOARDS).contains(a[1])) return null;
        Board b = boards.get(a[1]);
        if (a.length == 3) {
            if (!a[2].equals("position")) return null;
            Integer place = b == null || p == null || p.getName() == null ? null : b.places.get(p.getName().toLowerCase(Locale.ROOT));
            return place == null ? "-" : String.valueOf(place);
        }
        if (a.length != 4 || !a[2].matches("\\d{1,4}")) return null;
        int n = Integer.parseInt(a[2]), what = a[3].equals("name") ? 0 : a[3].equals("value") ? 1 : -1;
        return what < 0 ? null : b == null || n < 1 || n > b.rows.size() ? "-" : b.rows.get(n - 1)[what];
    }

    /** top, number, what */
    private String top(String[] a) {
        if (a.length != 3 || !a[1].matches("\\d{1,4}")) return null;
        List<Entry> t = top;
        int n = Integer.parseInt(a[1]);
        Entry e = n >= 1 && n <= t.size() ? t.get(n - 1) : null;
        return switch (a[2]) {
            case "name" -> e == null ? "-" : e.name;
            case "tier" -> e == null ? "-" : e.score.color() + "&l" + e.score.name();
            case "points" -> e == null ? "0" : String.valueOf(e.score.points());
            default -> null;
        };
    }

    @Override public void start() {
        int every = Math.max(2, getInt("update-seconds", 10)) * 20;
        timer = Bukkit.getScheduler().runTaskTimer(getPlaceholderAPI(), () -> Bukkit.getOnlinePlayers().forEach(this::update), 20, every);
        reader = Bukkit.getScheduler().runTaskTimer(getPlaceholderAPI(), this::read, 60, Math.max(30, getInt("board-seconds", 60)) * 20L);
    }

    @Override public void stop() {
        if (timer != null) timer.cancel();
        if (reader != null) reader.cancel();
        timer = reader = null;
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(getPlaceholderAPI(), () -> { if (timer == null) return; update(e.getPlayer()); if (top.isEmpty()) read(); }, 40);
    }

    @EventHandler public void onQuit(PlayerQuitEvent e) { scores.remove(e.getPlayer().getUniqueId()); }

    private void update(Player p) {
        if (!p.isOnline()) return;
        String[] v = PlaceholderAPI.setPlaceholders(p, "%economy_kills%;%economy_deaths%;%economy_playtime%;%economy_money%;%economy_shards%").split(";", -1);
        if (v.length != 5) return;
        double hours = Score.hours(v[2]);
        if (hours < 0) return; // not loaded yet
        scores.put(p.getUniqueId(), score(Score.number(v[0]), Score.number(v[1]), hours, Score.number(v[3]), Score.number(v[4])));
    }

    private Score score(double kills, double deaths, double hours, double money, double shards) {
        return Score.of(kills, deaths, hours, money, shards, getInt("full-kills", 1000), getInt("full-kd", 3), getInt("full-playtime-days", 60) * 24.0,
            getInt("full-money-millions", 10000) * 1e6, getInt("full-shards", 50000));
    }

    /** Goes through all five leaderboards, 100 places a tick, then sorts everybody. */
    private void read() {
        if (Bukkit.getOnlinePlayers().isEmpty()) return; // EconomyCore's placeholders need a player, and nobody looks anyway
        Map<String, double[]> all = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        new org.bukkit.scheduler.BukkitRunnable() {
            int board = 0, place = 1;
            List<String[]> rows = new ArrayList<>();
            final Map<String, Board> now = new HashMap<>();
            @Override public void run() {
                Player any = Bukkit.getOnlinePlayers().stream().findFirst().orElse(null);
                if (timer == null || any == null) { cancel(); return; }
                for (int i = 0; i < 100; i++, place++) {
                    String b = "%economy_lb_" + BOARDS[board] + "_" + place, k = b + "_name%", v = b + "_value%";
                    String name = PlaceholderAPI.setPlaceholders(any, k).trim();
                    if (place > 5000 || !name.matches("[.\\w]{2,20}") || name.equals(k)) { // "N/A" and the like: end of this board
                        if (rows.isEmpty()) { cancel(); return; } // EconomyCore is just collecting its lists again: keep what we have
                        Map<String, Integer> at = new HashMap<>();
                        for (int q = 0; q < rows.size(); q++) at.putIfAbsent(rows.get(q)[0].toLowerCase(Locale.ROOT), q + 1);
                        now.put(BOARDS[board], new Board(rows, at));
                        rows = new ArrayList<>();
                        place = 1;
                        if (++board == BOARDS.length) { cancel(); boards = now; sort(all, names); }
                        return;
                    }
                    String value = PlaceholderAPI.setPlaceholders(any, v);
                    String key = name.toLowerCase(Locale.ROOT);
                    names.put(key, name);
                    rows.add(new String[] {name, value});
                    all.computeIfAbsent(key, x -> new double[BOARDS.length])[board] = board == 2 ? Math.max(0, Score.hours(value)) : Score.number(value);
                }
            }
        }.runTaskTimer(getPlaceholderAPI(), 1, 1);
    }

    private void sort(Map<String, double[]> all, Map<String, String> names) {
        if (all.isEmpty()) return;
        Map<String, Score> made = new HashMap<>();
        all.forEach((k, v) -> made.put(k, score(v[0], v[1], v[2], v[3], v[4])));
        for (Player p : Bukkit.getOnlinePlayers()) { // the same numbers as under the player
            Score s = scores.get(p.getUniqueId());
            if (s != null && made.containsKey(p.getName().toLowerCase(Locale.ROOT))) made.put(p.getName().toLowerCase(Locale.ROOT), s);
        }
        List<Entry> t = new ArrayList<>();
        made.forEach((k, s) -> t.add(new Entry(names.get(k), s)));
        t.sort(Comparator.comparingInt((Entry e) -> -e.score.points()).thenComparing(e -> e.name));
        Map<String, Integer> where = new HashMap<>();
        for (int i = 0; i < t.size(); i++) where.put(t.get(i).name.toLowerCase(Locale.ROOT), i + 1);
        top = List.copyOf(t);
        places = where;
    }
}
