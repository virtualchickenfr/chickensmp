package net.chickensmp.duels;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The waiting list of the FFA: with 3 players a timer of one minute starts, more can join until it is over. */
final class Ffa {
    private final DuelsPlugin pl;
    private final Set<UUID> in = new LinkedHashSet<>();
    private final Map<UUID, Long> told = new HashMap<>();
    private int left = -1; // seconds until the start, -1 = not enough players
    private long announced;
    private boolean waiting; // the timer is over, but all arenas are in use

    Ffa(DuelsPlugin pl) { this.pl = pl; }

    int min() { return Math.max(2, pl.getConfig().getInt("ffa.min-players")); }
    private int max() { return Math.max(min(), pl.getConfig().getInt("ffa.max-players")); }
    private int timer() { return Math.max(5, pl.getConfig().getInt("ffa.timer-seconds")); }
    boolean has(UUID u) { return in.contains(u); }
    String status() { return in.size() + (left < 0 ? "" : " (" + left + "s)"); }

    /** For the menu. */
    String line() {
        return left >= 0 ? "Starts in &#FCE300" + left + "s&f, &#FCE300" + in.size() + " &fplayers." : in.isEmpty() ? "Starts with &#FCE300" + min() + " &fplayers." : "&#FCE300" + in.size() + "/" + min() + " &fplayers are waiting.";
    }

    void toggle(Player p) {
        UUID u = p.getUniqueId();
        if (in.contains(u)) {
            leave(p);
            return;
        }
        String why = pl.problem(p, null);
        if (why != null) {
            pl.fail(p, why);
            return;
        }
        if (in.size() >= max()) {
            pl.fail(p, "ffa-full", "%count%", String.valueOf(max()));
            return;
        }
        if (pl.teams.queued(u) > 0) pl.teams.unqueue(pl.teams.leader(u));
        in.add(u);
        p.sendMessage(pl.msg("ffa-join"));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
        for (Player o : players()) if (o != p) o.sendMessage(pl.msg("ffa-joined", "%player%", p.getName(), "%count%", count()));
        long now = System.currentTimeMillis();
        if (left < 0 && in.size() >= min()) start();
        else if (left < 0 && now - told.getOrDefault(u, 0L) > pl.getConfig().getLong("announce-seconds", 60) * 1000) {
            told.put(u, now);
            others(pl.msg("ffa-searching", "%player%", p.getName(), "%count%", count()));
        }
        if (in.size() >= max() && left > 10) {
            left = 10;
            tell(pl.msg("ffa-last", "%seconds%", "10"));
        }
    }

    void leave(Player p) {
        if (!in.remove(p.getUniqueId())) return;
        p.sendMessage(pl.msg("queue-leave"));
        check();
    }

    /** Without a message: he plays something else now or is gone. */
    void drop(UUID u) { if (in.remove(u)) check(); }

    /** These players wanted to play, but too many others were missing. */
    void again(List<UUID> l) {
        for (UUID u : l) if (Bukkit.getPlayer(u) != null && in.size() < max()) in.add(u);
        tell(pl.msg("ffa-again", "%count%", count()));
        if (left < 0 && in.size() >= min()) start();
    }

    private String count() { return in.size() < min() ? in.size() + "/" + min() : String.valueOf(in.size()); }

    private void start() {
        left = timer();
        waiting = false;
        tell(pl.msg("ffa-timer", "%seconds%", String.valueOf(left), "%count%", count()));
        for (Player p : players()) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
        long now = System.currentTimeMillis();
        if (now - announced < pl.getConfig().getLong("announce-seconds", 60) * 1000) return;
        announced = now;
        others(pl.msg("ffa-open", "%seconds%", String.valueOf(left), "%count%", count()));
    }

    private void check() {
        if (left < 0 || in.size() >= min()) return;
        left = -1;
        waiting = false;
        tell(pl.msg("ffa-stopped", "%count%", count()));
    }

    private List<Player> players() {
        List<Player> l = new ArrayList<>();
        for (UUID u : in) if (Bukkit.getPlayer(u) != null) l.add(Bukkit.getPlayer(u));
        return l;
    }

    private void tell(Component c) { players().forEach(p -> p.sendMessage(c)); }

    /** Everybody who could still join. */
    private void others(Component c) {
        Component m = c.append(pl.button("&#00FC00&l[JOIN]", "/duel ffa", "&fFight with your own items"));
        for (Player o : Bukkit.getOnlinePlayers()) if (!in.contains(o.getUniqueId()) && !pl.duels.containsKey(o.getUniqueId())) o.sendMessage(m);
    }

    /** Every second. */
    void second() {
        if (left < 0 || pl.stopping) return;
        if (left > 0) {
            left--;
            for (Player p : players()) {
                p.sendActionBar(pl.color("&#FC0000&lFFA &7• &fStarts in &#FCE300" + left + "s &7• &#FCE300" + in.size() + " &fplayers"));
                if (left > 0 && left <= 5) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
            }
            if (left == 30) others(pl.msg("ffa-open", "%seconds%", "30", "%count%", count()));
            if (left == 10) tell(pl.msg("ffa-last", "%seconds%", "10"));
            if (left > 0) return;
        }
        // whoever can't fight now loses his place, the others don't wait for him
        for (Player p : players()) {
            String why = pl.problem(p, null);
            if (why == null) continue;
            in.remove(p.getUniqueId());
            p.sendMessage(pl.msg(why));
            p.sendMessage(pl.msg("ffa-missed"));
        }
        if (in.size() < min()) {
            check();
            return;
        }
        List<UUID> l = new ArrayList<>(in);
        java.util.Collections.shuffle(l); // for the start spots
        left = -1; // before drop() counts the rest
        if (pl.beginFfa(l)) {
            in.removeAll(l);
            waiting = false;
            return;
        }
        left = 0;
        if (!waiting) tell(pl.msg("ffa-wait"));
        waiting = true;
    }
}
