package net.chickensmp.rank;

import java.util.LinkedHashMap;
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
 */
public final class ChickenRank extends PlaceholderExpansion implements Listener, Taskable, Configurable {
    private final Map<UUID, Score> scores = new ConcurrentHashMap<>();
    private BukkitTask timer;

    @Override public String getIdentifier() { return "chickenrank"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.1.0"; }

    /** Value that gives all 200 points of a category. */
    @Override public Map<String, Object> getDefaults() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("full-kills", 1000);
        m.put("full-kd", 3);
        m.put("full-playtime-days", 60);
        m.put("full-money-millions", 10000);
        m.put("full-shards", 50000);
        m.put("update-seconds", 10);
        return m;
    }

    @Override public String onRequest(OfflinePlayer p, String params) {
        if (p == null) return "";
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

    @Override public void start() {
        int every = Math.max(2, getInt("update-seconds", 10)) * 20;
        timer = Bukkit.getScheduler().runTaskTimer(getPlaceholderAPI(), () -> Bukkit.getOnlinePlayers().forEach(this::update), 20, every);
    }

    @Override public void stop() {
        if (timer != null) timer.cancel();
        timer = null;
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(getPlaceholderAPI(), () -> { if (timer != null) update(e.getPlayer()); }, 40);
    }

    @EventHandler public void onQuit(PlayerQuitEvent e) { scores.remove(e.getPlayer().getUniqueId()); }

    private void update(Player p) {
        if (!p.isOnline()) return;
        String[] v = PlaceholderAPI.setPlaceholders(p, "%economy_kills%;%economy_deaths%;%economy_playtime%;%economy_money%;%economy_shards%").split(";", -1);
        if (v.length != 5) return;
        double hours = Score.hours(v[2]);
        if (hours < 0) return; // not loaded yet
        scores.put(p.getUniqueId(), Score.of(Score.number(v[0]), Score.number(v[1]), hours, Score.number(v[3]), Score.number(v[4]),
            getInt("full-kills", 1000), getInt("full-kd", 3), getInt("full-playtime-days", 60) * 24.0, getInt("full-money-millions", 10000) * 1e6, getInt("full-shards", 50000)));
    }
}
