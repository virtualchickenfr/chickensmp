package net.chickensmp.killguard;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import me.clip.placeholderapi.expansion.Configurable;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.scheduler.BukkitTask;

/**
 * Against kill farming: a kill only counts (kill statistic, shards, bounty) when it is not the same victim again and again, not somebody
 * from the same connection and not a brand new account. The fight itself, the drops and the plugins of the arenas stay as they are:
 * only the plugins in the setting "listeners" are told that this death had no killer.
 * A PlaceholderAPI expansion, so it can be loaded without a restart. Settings: plugins/PlaceholderAPI/config.yml, expansions.chickenkillguard.
 */
public final class ChickenKillGuard extends PlaceholderExpansion implements Listener, Taskable, Configurable {
    private static final String SAME = "same connection";
    private static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    /** Counted kills of one killer on one victim. */
    private static final class Pair { long last; int today; }
    /** Kills of one killer that did not count. */
    private static final class Farm { long since, told; int n; }

    private final Map<String, Pair> pairs = new HashMap<>();
    private final Map<UUID, Farm> farms = new HashMap<>();
    private final Map<UUID, Long> hinted = new HashMap<>();
    private final Map<RegisteredListener, RegisteredListener> wrapped = new LinkedHashMap<>(); // ours -> theirs
    private LocalDate day = LocalDate.now(ZONE);
    private PlayerDeathEvent asked;
    private boolean answer, dirty;
    private UUID farmer; // killer of a death that does not count, in this tick
    private int farmTick, blocked;
    private BukkitTask timer;

    @Override public String getIdentifier() { return "chickenkillguard"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) {
        return switch (params) {
            case "blocked" -> String.valueOf(blocked);
            case "listeners" -> String.valueOf(wrapped.size());
            default -> null;
        };
    }

    @Override public Map<String, Object> getDefaults() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("same-victim-minutes", 10);
        m.put("same-victim-per-day", 5);
        m.put("new-player-minutes", 30);
        m.put("same-connection-counts", false);
        m.put("alert-staff-after", 10);
        m.put("listeners", "EconomyCore,net.chickensmp.extras.Rewards,net.chickensmp.quests.");
        return m;
    }

    private static Plugin host() { return Bukkit.getPluginManager().getPlugin("PlaceholderAPI"); }
    private static void log(String s) { Bukkit.getLogger().info("[KillGuard] " + s); }
    private static Component c(String s) { return LegacyComponentSerializer.builder().character('&').hexCharacter('#').hexColors().build().deserialize(s); }
    private static Path file() { return host().getDataFolder().toPath().resolve("chickenkillguard.txt"); }

    // ---------------------------------------------------------------- start and stop

    @Override public void start() {
        load();
        timer = Bukkit.getScheduler().runTaskTimer(host(), () -> { save(); Bukkit.getScheduler().runTask(host(), this::wrap); }, 1200, 1200);
        Bukkit.getScheduler().runTask(host(), () -> {
            StringBuilder all = new StringBuilder();
            for (RegisteredListener l : PlayerDeathEvent.getHandlerList().getRegisteredListeners()) all.append(' ').append(l.getPlugin().getName()).append(':').append(l.getListener().getClass().getName().replaceAll("[lI1]{12,}", "~")).append('@').append(l.getPriority());
            log("listeners:" + all);
            wrap();
        });
    }

    @Override public void stop() {
        if (timer != null) timer.cancel();
        timer = null;
        HandlerList h = PlayerDeathEvent.getHandlerList();
        List<RegisteredListener> there = List.of(h.getRegisteredListeners());
        wrapped.forEach((ours, theirs) -> { if (there.contains(ours)) { h.unregister(ours); h.register(theirs); } });
        wrapped.clear();
        save();
    }

    /** Puts us in front of the death listeners that count kills. */
    private void wrap() {
        if (timer == null) return;
        HandlerList h = PlayerDeathEvent.getHandlerList();
        String[] names = String.valueOf(get("listeners", "EconomyCore,net.chickensmp.extras.Rewards,net.chickensmp.quests.")).split("\\s*,\\s*");
        for (RegisteredListener l : h.getRegisteredListeners()) {
            if (wrapped.containsKey(l) || l.getListener() == this) continue;
            boolean mine = false;
            for (String n : names) mine |= !n.isBlank() && (l.getPlugin().getName().equals(n) || l.getListener().getClass().getName().startsWith(n));
            if (!mine) continue;
            RegisteredListener ours = new RegisteredListener(l.getListener(), (x, e) -> {
                if (!(e instanceof PlayerDeathEvent d) || !farmed(d)) { l.callEvent(e); return; }
                Player v = d.getEntity(), k = v.getKiller();
                v.setKiller(null);
                try { l.callEvent(e); } finally { v.setKiller(k); }
            }, l.getPriority(), l.getPlugin(), l.isIgnoringCancelled());
            h.unregister(l);
            h.register(ours);
            wrapped.put(ours, l);
            log("counts kills: " + l.getPlugin().getName() + " " + l.getListener().getClass().getName().replaceAll("[lI1]{12,}", "~"));
        }
    }

    // ---------------------------------------------------------------- the rule

    /** Asked by several listeners during one death, decided once. */
    private boolean farmed(PlayerDeathEvent e) {
        if (e.isCancelled()) return false;
        if (asked == e) return answer;
        asked = e;
        answer = false;
        Player v = e.getEntity(), k = v.getKiller();
        if (k == null || k.equals(v)) return false;
        String why = why(k, v);
        if (why == null) return false;
        blocked++;
        farmer = k.getUniqueId();
        farmTick = Bukkit.getCurrentTick();
        tell(k, v, why);
        return answer = true;
    }

    private String why(Player k, Player v) {
        if (!"true".equalsIgnoreCase(String.valueOf(get("same-connection-counts", false))) && k.getAddress() != null && v.getAddress() != null
                && k.getAddress().getAddress().equals(v.getAddress().getAddress())) return SAME;
        if (v.getStatistic(Statistic.PLAY_ONE_MINUTE) < getInt("new-player-minutes", 30) * 1200) return v.getName() + " is still new here";
        LocalDate now = LocalDate.now(ZONE);
        if (!now.equals(day)) { day = now; pairs.values().forEach(p -> p.today = 0); }
        long t = System.currentTimeMillis(), wait = getInt("same-victim-minutes", 10) * 60000L;
        Pair p = pairs.computeIfAbsent(k.getUniqueId() + ";" + v.getUniqueId(), x -> new Pair());
        if (p.today >= getInt("same-victim-per-day", 5)) return "you killed " + v.getName() + " too often today";
        if (t - p.last < wait) return "you already killed " + v.getName() + " a moment ago";
        p.last = t;
        p.today++;
        dirty = true;
        return null;
    }

    private void tell(Player k, Player v, String why) {
        long t = System.currentTimeMillis();
        if (t - hinted.getOrDefault(k.getUniqueId(), 0L) > 10000) {
            hinted.put(k.getUniqueId(), t);
            k.sendMessage(c(why.equals(SAME) ? "&cThis kill does not count." : "&cThis kill does not count, " + why + ".")); // nobody is told who shares a connection
        }
        Farm f = farms.computeIfAbsent(k.getUniqueId(), x -> new Farm());
        if (t - f.since > 600000) { f.since = t; f.n = 0; }
        f.n++;
        log(k.getName() + " -> " + v.getName() + " does not count (" + why + "), " + f.n + " in 10 minutes");
        int after = getInt("alert-staff-after", 10);
        if (after <= 0 || f.n < after || t - f.told < 1800000) return;
        f.told = t;
        Component m = c("&#FC0000&lKILLS &r&7» &#00FC99" + k.getName() + " &fmight be farming kills on &#00FC99" + v.getName() + "&f. &#FCE300" + f.n + " &fkills did not count.");
        for (Player s : Bukkit.getOnlinePlayers()) if (s.hasPermission("chickensmp.support.see")) s.sendMessage(m);
    }

    /** Minecraft's own statistic. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onStatistic(PlayerStatisticIncrementEvent e) {
        if (e.getStatistic() == Statistic.PLAYER_KILLS && farmTick == Bukkit.getCurrentTick() && e.getPlayer().getUniqueId().equals(farmer)) e.setCancelled(true);
    }

    // ---------------------------------------------------------------- memory over restarts

    private void load() {
        try {
            if (!Files.exists(file())) return;
            List<String> all = Files.readAllLines(file());
            boolean today = !all.isEmpty() && all.get(0).equals(day.toString());
            for (String s : all.subList(Math.min(1, all.size()), all.size())) {
                String[] a = s.split(";");
                Pair p = new Pair();
                p.last = Long.parseLong(a[2]);
                p.today = today ? Integer.parseInt(a[3]) : 0;
                pairs.put(a[0] + ";" + a[1], p);
            }
        } catch (IOException | RuntimeException e) {
            log("could not read " + file() + ": " + e);
        }
    }

    private void save() {
        long t = System.currentTimeMillis();
        hinted.values().removeIf(x -> t - x > 60000);
        farms.values().removeIf(f -> t - f.since > 3600000);
        if (!dirty) return;
        dirty = false;
        pairs.values().removeIf(p -> p.today == 0 && t - p.last > 86400000);
        List<String> out = new ArrayList<>();
        out.add(day.toString());
        pairs.forEach((k, p) -> out.add(k + ";" + p.last + ";" + p.today));
        try {
            Files.write(file(), out);
        } catch (IOException e) {
            log("could not save: " + e);
        }
    }
}
