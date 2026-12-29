package net.chickensmp.duels;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Teams, queue and challenges. The first member of a team is its leader and starts the duels. */
final class Teams {
    static final int MAX = 3;
    private final DuelsPlugin pl;
    private final Map<UUID, List<UUID>> teams = new HashMap<>(); // member -> team
    private final Map<UUID, Map<UUID, Long>> invites = new HashMap<>(); // invited -> leader -> until
    private final Map<UUID, Integer> queue = new LinkedHashMap<>(); // leader -> players per side
    private final Map<UUID, Map<UUID, Long>> requests = new HashMap<>(); // challenged leader -> challenger leader -> until
    private final Map<UUID, Long> told = new HashMap<>();

    Teams(DuelsPlugin pl) { this.pl = pl; }

    static int mode(String s) {
        return switch (s) {
            case "1v1", "1", "solo" -> 1;
            case "2v2", "2" -> 2;
            case "3v3", "3" -> 3;
            default -> 0;
        };
    }

    List<UUID> of(UUID u) { return teams.getOrDefault(u, List.of(u)); }
    UUID leader(UUID u) { return of(u).getFirst(); }
    int queued(UUID u) { return queue.getOrDefault(leader(u), 0); }
    int waiting() { return queue.keySet().stream().mapToInt(u -> of(u).size()).sum(); }
    private int waiting(int n) { return queue.entrySet().stream().filter(e -> e.getValue() == n).mapToInt(e -> of(e.getKey()).size()).sum(); }

    private void tell(List<UUID> t, Component c) {
        for (UUID u : t) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) p.sendMessage(c);
        }
    }

    private boolean leads(Player p) { return leader(p.getUniqueId()).equals(p.getUniqueId()) || pl.fail(p, "leader-only", "%player%", pl.name(leader(p.getUniqueId()))); }

    /** Can the whole team of this leader fight now? Tells him why not. */
    private boolean ready(Player p) {
        for (UUID u : of(p.getUniqueId())) {
            Player m = Bukkit.getPlayer(u);
            String why = m == null ? "not-here" : pl.problem(m, null);
            if (why == null) continue;
            return m == p ? pl.fail(p, why) : pl.fail(p, "mate-busy", "%player%", pl.name(u));
        }
        return true;
    }

    private boolean free(UUID leader) {
        for (UUID u : of(leader)) {
            Player m = Bukkit.getPlayer(u);
            if (m == null || pl.problem(m, null) != null) return false;
        }
        return true;
    }

    // ------------------------------------------------------------ queue

    /** n = players per side, 0 = as many as the team has. The same mode again leaves the queue. */
    void queue(Player p, int n) {
        UUID u = p.getUniqueId();
        List<UUID> t = of(u);
        if (!leads(p)) return;
        if (n == 0) n = queue.containsKey(u) ? queue.get(u) : t.size();
        if (queue.getOrDefault(u, 0) == n) {
            unqueue(u);
            return;
        }
        if (t.size() > n) {
            pl.fail(p, "team-too-big", "%mode%", n + "v" + n, "%size%", String.valueOf(t.size()));
            return;
        }
        if (!ready(p)) return;
        queue.remove(u);
        t.forEach(pl.ffa::drop);
        queue.put(u, n);
        tell(t, n == 1 ? pl.msg("queue-join") : pl.msg("queue-join-team", "%mode%", n + "v" + n, "%count%", waiting(n) + "/" + 2 * n));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
        match();
        long now = System.currentTimeMillis();
        if (queue.containsKey(u) && now - told.getOrDefault(u, 0L) > pl.getConfig().getLong("announce-seconds", 60) * 1000) {
            told.put(u, now);
            Component c = pl.msg(n == 1 ? "searching" : "searching-team", "%player%", p.getName(), "%mode%", n + "v" + n, "%count%", waiting(n) + "/" + 2 * n)
                .append(pl.button("&#00FC00&l[JOIN]", "/duel queue " + n + "v" + n, "&fFight with your own items"));
            for (Player o : Bukkit.getOnlinePlayers()) if (!t.contains(o.getUniqueId()) && !pl.duels.containsKey(o.getUniqueId()) && queued(o.getUniqueId()) != n) o.sendMessage(c);
        }
    }

    void unqueue(UUID leader) { if (queue.remove(leader) != null) tell(of(leader), pl.msg("queue-leave")); }

    /** /duel leave: first the queue, then the team. */
    void leave(Player p) {
        UUID u = p.getUniqueId(), l = leader(u);
        if (pl.ffa.has(u)) pl.ffa.leave(p);
        else if (queue.containsKey(l)) unqueue(l);
        else if (teams.containsKey(u)) leaveTeam(p);
        else pl.fail(p, "nothing");
    }

    void match() {
        if (pl.stopping) return;
        queue.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
        for (int n = 1; n <= MAX; n++) while (match(n)) { }
    }

    /** Whoever waits longest plays first. */
    private boolean match(int n) {
        List<UUID> l = new ArrayList<>();
        for (Map.Entry<UUID, Integer> e : queue.entrySet()) if (e.getValue() == n && free(e.getKey())) l.add(e.getKey()); // others stay in the queue until they are back
        List<UUID> a = new ArrayList<>(), b = new ArrayList<>();
        for (int first = 0; first < l.size(); first++) {
            a.clear();
            b.clear();
            if (fill(l, first, n, a, b)) return pl.begin(List.copyOf(a), List.copyOf(b));
        }
        return false;
    }

    /** Puts whole teams on both sides until both are full. */
    private boolean fill(List<UUID> l, int from, int n, List<UUID> a, List<UUID> b) {
        if (a.size() == n && b.size() == n) return true;
        for (int i = from; i < l.size(); i++) {
            List<UUID> t = of(l.get(i));
            for (List<UUID> side : List.of(a, b)) {
                if (side.size() + t.size() > n) continue;
                side.addAll(t);
                if (fill(l, i + 1, n, a, b)) return true;
                side.removeAll(t);
                if (a.isEmpty() && b.isEmpty()) break; // the other side would be the same
            }
            if (a.isEmpty() && b.isEmpty()) return false; // this one can't play, the caller tries the next one
        }
        return false;
    }

    // ------------------------------------------------------------ challenges between teams of the same size

    void challenge(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        if (o == null || !p.canSee(o)) {
            pl.fail(p, "not-online");
            return;
        }
        if (o == p) {
            pl.fail(p, "self");
            return;
        }
        UUID u = p.getUniqueId(), ol = leader(o.getUniqueId());
        List<UUID> t = of(u), ot = of(ol);
        if (t.contains(o.getUniqueId())) {
            pl.fail(p, "same-team");
            return;
        }
        if (!leads(p) || !ready(p)) return;
        Player boss = Bukkit.getPlayer(ol);
        if (boss == null || ot.stream().anyMatch(pl.duels::containsKey)) {
            pl.fail(p, "other-busy", "%player%", o.getName());
            return;
        }
        if (t.size() != ot.size()) {
            pl.fail(p, "team-size", "%player%", o.getName(), "%theirs%", String.valueOf(ot.size()), "%yours%", String.valueOf(t.size()));
            return;
        }
        Long back = requests.getOrDefault(u, Map.of()).get(ol);
        if (back != null && back > System.currentTimeMillis()) {
            accept(p, boss.getName());
            return;
        }
        int s = pl.getConfig().getInt("request-seconds", 60);
        Long old = requests.computeIfAbsent(ol, k -> new HashMap<>()).put(u, System.currentTimeMillis() + s * 1000L);
        p.sendMessage(pl.msg("request-sent", "%player%", boss.getName(), "%seconds%", String.valueOf(s)));
        if (old != null && old > System.currentTimeMillis()) return; // no spam
        String mode = t.size() + "v" + t.size();
        boss.sendMessage((t.size() == 1 ? pl.msg("request", "%player%", p.getName()) : pl.msg("request-team", "%player%", p.getName(), "%mode%", mode, "%team%", names(t)))
            .append(pl.button("&#00FC00&l[ACCEPT]", "/duel accept " + p.getName(), "&fFight now")).append(Component.space())
            .append(pl.button("&#FC0000&l[DECLINE]", "/duel deny " + p.getName(), "&fNo duel")));
        boss.playSound(boss.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
    }

    String names(List<UUID> t) { return String.join("&f, &#00FC99", t.stream().map(pl::name).toList()); }

    void accept(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        UUID u = p.getUniqueId();
        Long until = o == null ? null : requests.getOrDefault(u, Map.of()).get(o.getUniqueId());
        if (until == null || until < System.currentTimeMillis()) pl.fail(p, "no-request");
        else if (!leads(p) || !ready(p)) return;
        else if (!leader(o.getUniqueId()).equals(o.getUniqueId()) || !free(o.getUniqueId())) pl.fail(p, "other-busy", "%player%", o.getName());
        else if (of(u).size() != of(o.getUniqueId()).size()) pl.fail(p, "team-size", "%player%", o.getName(), "%theirs%", String.valueOf(of(o.getUniqueId()).size()), "%yours%", String.valueOf(of(u).size()));
        else if (!pl.begin(of(o.getUniqueId()), of(u))) pl.fail(p, pl.noArena());
    }

    void deny(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        Map<UUID, Long> r = requests.get(p.getUniqueId()), i = invites.get(p.getUniqueId());
        if (o != null && r != null && r.remove(o.getUniqueId()) != null) {
            p.sendMessage(pl.msg("denied-you"));
            o.sendMessage(pl.msg("denied", "%player%", p.getName()));
        } else if (o != null && i != null && i.remove(o.getUniqueId()) != null) {
            p.sendMessage(pl.msg("invite-denied-you"));
            o.sendMessage(pl.msg("invite-denied", "%player%", p.getName()));
        } else pl.fail(p, "no-request");
    }

    // ------------------------------------------------------------ teams

    void invite(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        UUID u = p.getUniqueId();
        if (o == null || !p.canSee(o)) pl.fail(p, "not-online");
        else if (o == p) pl.fail(p, "self-invite");
        else if (!leads(p)) return;
        else if (of(u).contains(o.getUniqueId())) pl.fail(p, "same-team");
        else if (of(u).size() >= MAX) pl.fail(p, "team-full");
        else if (teams.containsKey(o.getUniqueId())) pl.fail(p, "has-team", "%player%", o.getName());
        else {
            int s = pl.getConfig().getInt("request-seconds", 60);
            Long old = invites.computeIfAbsent(o.getUniqueId(), k -> new HashMap<>()).put(u, System.currentTimeMillis() + s * 1000L);
            p.sendMessage(pl.msg("invite-sent", "%player%", o.getName(), "%seconds%", String.valueOf(s)));
            if (old != null && old > System.currentTimeMillis()) return; // no spam
            o.sendMessage(pl.msg("invite", "%player%", p.getName()).append(pl.button("&#00FC00&l[JOIN]", "/duel join " + p.getName(), "&fJoin the team")).append(Component.space())
                .append(pl.button("&#FC0000&l[DECLINE]", "/duel deny " + p.getName(), "&fNo, thanks")));
            o.playSound(o.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
        }
    }

    void join(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        UUID u = p.getUniqueId();
        Long until = o == null ? null : invites.getOrDefault(u, Map.of()).get(o.getUniqueId());
        if (until == null || until < System.currentTimeMillis()) pl.fail(p, "no-invite");
        else if (teams.containsKey(u)) pl.fail(p, "leave-first");
        else if (!leader(o.getUniqueId()).equals(o.getUniqueId()) || pl.duels.containsKey(o.getUniqueId())) pl.fail(p, "other-busy", "%player%", o.getName());
        else if (of(o.getUniqueId()).size() >= MAX) pl.fail(p, "team-full");
        else {
            invites.remove(u);
            unqueue(u);
            unqueue(o.getUniqueId());
            clear(u);
            clear(o.getUniqueId());
            List<UUID> t = new ArrayList<>(of(o.getUniqueId()));
            t.add(u);
            set(t);
            tell(t, pl.msg("team-joined", "%player%", p.getName(), "%team%", names(t)));
        }
    }

    void kick(Player p, String name) {
        if (!leads(p)) return;
        for (UUID m : of(p.getUniqueId())) {
            if (m.equals(p.getUniqueId()) || !pl.name(m).equalsIgnoreCase(name)) continue;
            Player o = Bukkit.getPlayer(m);
            remove(m);
            if (o != null) o.sendMessage(pl.msg("team-kicked"));
            return;
        }
        pl.fail(p, "not-in-team");
    }

    void leaveTeam(Player p) {
        if (!teams.containsKey(p.getUniqueId())) {
            pl.fail(p, "nothing");
            return;
        }
        remove(p.getUniqueId());
        p.sendMessage(pl.msg("team-left-you"));
    }

    /** Takes one player out of his team. The next one leads it, a team of one is no team. */
    private void remove(UUID u) {
        List<UUID> t = teams.remove(u);
        if (t == null) return;
        teams.put(u, t); // for the message below
        unqueue(t.getFirst());
        t.forEach(this::clear);
        for (UUID m : t) teams.remove(m);
        List<UUID> rest = new ArrayList<>(t);
        rest.remove(u);
        if (rest.size() > 1) set(rest);
        tell(rest, pl.msg("team-left", "%player%", pl.name(u)));
    }

    private void set(List<UUID> t) { for (UUID m : t) teams.put(m, t); }

    private void clear(UUID u) {
        requests.remove(u);
        requests.values().forEach(m -> m.remove(u));
    }

    /** A duel starts: no more waiting and no open challenges. The team stays together. */
    void drop(UUID u) {
        queue.remove(u);
        pl.ffa.drop(u);
        clear(u);
    }

    void quit(Player p) {
        UUID u = p.getUniqueId();
        if (teams.containsKey(u)) remove(u);
        drop(u);
        invites.remove(u);
        invites.values().forEach(m -> m.remove(u));
        told.remove(u);
    }

    void tidy(long now) {
        for (Map<UUID, Map<UUID, Long>> x : List.of(requests, invites)) for (Iterator<Map<UUID, Long>> it = x.values().iterator(); it.hasNext(); ) {
            Map<UUID, Long> m = it.next();
            m.values().removeIf(t -> t < now);
            if (m.isEmpty()) it.remove();
        }
    }
}
