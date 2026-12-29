package net.chickensmp.duels;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** One fight (1v1, 2v2, 3v3, or an FFA where every side is one player) from the match until everybody is out again. */
final class Duel {
    enum State { LOADING, COUNTDOWN, FIGHT, LOOT, OVER }

    final DuelsPlugin pl;
    final Arena arena;
    final boolean ffa;
    private final List<List<UUID>> sides = new ArrayList<>();
    /** Dead, or already gone back with the loot. */
    final Set<UUID> out = new HashSet<>();
    final Map<UUID, Location> back = new HashMap<>(), safe = new HashMap<>(), start = new HashMap<>();
    State state = State.LOADING;
    private List<UUID> winner;
    int seconds;
    private final Map<UUID, Integer> kills = new HashMap<>();

    Duel(DuelsPlugin pl, Arena arena, boolean ffa, List<List<UUID>> sides) {
        this.pl = pl;
        this.arena = arena;
        this.ffa = ffa;
        for (List<UUID> s : sides) this.sides.add(List.copyOf(s));
    }

    /** Players per side. */
    int size() { return sides.isEmpty() ? 0 : sides.getFirst().size(); }
    private boolean solo() { return !ffa && size() == 1; }
    private String mode() { return ffa ? "FFA" : size() + "v" + size(); }
    private List<UUID> all() { return sides.stream().flatMap(List::stream).toList(); }
    private List<UUID> team(UUID u) {
        for (List<UUID> s : sides) if (s.contains(u)) return s;
        return List.of();
    }
    private List<UUID> enemies(UUID u) {
        List<UUID> own = team(u);
        return sides.stream().filter(s -> s != own).flatMap(List::stream).toList();
    }
    boolean mates(UUID x, UUID y) { return !x.equals(y) && team(x).contains(y); }
    /** Is the player still part of it (not dead, not one of those who lost)? */
    boolean in(UUID u) { return state != State.OVER && !out.contains(u) && (state != State.LOOT || winner.contains(u)); }
    boolean locked() { return state == State.COUNTDOWN; }

    private List<Player> alive(List<UUID> t) {
        List<Player> l = new ArrayList<>();
        for (UUID u : t) {
            Player p = Bukkit.getPlayer(u);
            if (p != null && in(u)) l.add(p);
        }
        return l;
    }

    List<Player> players() { return alive(all()); }

    private String names(List<UUID> t) { return String.join("&f, &#00FC99", t.stream().map(pl::name).toList()); }

    // ------------------------------------------------------------ start

    void begin() {
        arena.prepare(() -> {
            if (state != State.LOADING) {
                free();
                return;
            }
            boolean ok = true;
            for (UUID u : all()) {
                Player p = Bukkit.getPlayer(u);
                if (p != null && pl.problem(p, this) == null) continue;
                if (ffa) { // the others play without him
                    if (p != null) p.sendMessage(pl.msg("ffa-missed"));
                    skip(u);
                } else ok = false;
            }
            if (ffa && sides.size() < pl.ffa.min()) {
                List<UUID> rest = all();
                cancel(false);
                pl.ffa.again(rest);
                return;
            }
            List<Location[]> s = !ok ? null : ffa ? arena.ring(sides.size()) : arena.spots(size());
            if (s == null) {
                if (ok) pl.getLogger().warning("No start spots in the arena " + arena.id);
                cancel(false);
                return;
            }
            state = State.COUNTDOWN;
            seconds = Math.max(1, pl.getConfig().getInt("countdown-seconds", 5)) + 1;
            List<CompletableFuture<Boolean>> tps = new ArrayList<>();
            for (int k = 0; k < sides.size(); k++) for (int i = 0; i < size(); i++) tps.add(enter(Bukkit.getPlayer(sides.get(k).get(i)), s.get(k)[i]));
            CompletableFuture.allOf(tps.toArray(CompletableFuture[]::new)).thenRun(() -> Bukkit.getScheduler().runTask(pl, () -> {
                if (state != State.COUNTDOWN) return;
                for (UUID u : all()) {
                    if (out.contains(u)) continue;
                    Player p = Bukkit.getPlayer(u);
                    if (p == null || p.getWorld() != arena.world()) {
                        if (ffa) {
                            if (p != null) p.sendMessage(pl.msg("ffa-missed"));
                            skip(u);
                            continue;
                        }
                        cancel(true);
                        return;
                    }
                }
                if (ffa && players().size() < 2) cancel(true);
            }));
        });
    }

    /** FFA: this player is not part of it, nothing happened to him. */
    void skip(UUID u) {
        sides.removeIf(s -> s.contains(u));
        pl.duels.remove(u, this);
        pl.moving.remove(u);
        pl.forget(u);
    }

    private CompletableFuture<Boolean> enter(Player p, Location l) {
        UUID u = p.getUniqueId();
        back.put(u, p.getLocation());
        safe.put(u, l.clone());
        start.put(u, l.clone());
        pl.saveBack(u, p.getLocation());
        p.closeInventory();
        p.leaveVehicle();
        p.eject();
        pl.moving.add(u);
        return p.teleportAsync(l).whenComplete((ok, t) -> Bukkit.getScheduler().runTask(pl, () -> {
            pl.moving.remove(u);
            if (p.isOnline() && in(u) && p.getWorld() == arena.world()) fresh(p);
        }));
    }

    static void fresh(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.setFlying(false);
        p.setAllowFlight(false);
        p.setInvulnerable(false);
        p.setGliding(false);
        p.setFallDistance(0);
        p.setFireTicks(0);
        p.setFreezeTicks(0);
        p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        p.setFoodLevel(20);
        p.setSaturation(10);
    }

    // ------------------------------------------------------------ every second

    void second() {
        switch (state) {
            case COUNTDOWN -> {
                seconds--;
                for (Player p : players()) {
                    if (seconds > 0) {
                        pl.title(p, "&#FCE300&l" + seconds, ffa ? "&fEveryone against everyone, &#FCE300" + players().size() + " &fplayers" : (solo() ? "&fDuel against &#00FC99" : "&fAgainst &#00FC99") + names(enemies(p.getUniqueId())), 25);
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
                    } else {
                        pl.title(p, "&#FC0000&lFIGHT", "&7" + arena.name, 25);
                        p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.4f);
                        p.sendMessage(pl.msg(ffa ? "start-ffa" : solo() ? "start" : "start-team"));
                    }
                }
                if (seconds <= 0) {
                    state = State.FIGHT;
                    seconds = 0;
                }
            }
            case FIGHT -> {
                seconds++;
                int max = pl.getConfig().getInt("max-seconds", 600), glow = pl.getConfig().getInt("glow-after-seconds", 180);
                for (Player p : players()) {
                    if (seconds >= glow && !p.isGlowing()) p.setGlowing(true);
                    p.sendActionBar(pl.color(bar(p) + " &8• &7" + clock(max - seconds)));
                }
                if (seconds >= max) draw();
            }
            case LOOT -> {
                seconds--;
                for (Player w : players()) w.sendActionBar(pl.color("&7You go back in &#FCE300" + seconds + "s &8• &#FCE300/duel leave"));
                if (seconds <= 0) leave();
            }
            default -> { }
        }
    }

    /** Health of everybody else: own team in green, enemies in red. */
    private String bar(Player p) {
        UUID u = p.getUniqueId();
        if (ffa) return "&#FC0000" + players().size() + " &fplayers left &8• &fKills &#FC0000" + kills.getOrDefault(u, 0);
        List<String> l = new ArrayList<>();
        if (solo()) {
            for (Player o : alive(enemies(u))) l.add("&#00FC99" + o.getName() + " &#FC0000" + hp(o) + " HP");
        } else {
            for (Player o : alive(team(u))) if (o != p) l.add("&#00FC00" + o.getName() + " &f" + hp(o));
            for (Player o : alive(enemies(u))) l.add("&#FC0000" + o.getName() + " &f" + hp(o));
        }
        return String.join(" &8• ", l);
    }

    private static long hp(Player o) { return Math.max(1, Math.round(o.getHealth() + o.getAbsorptionAmount())); }

    private static final Particle.DustOptions MATE = new Particle.DustOptions(Color.fromRGB(0x00FC00), 1f);

    /** A small green mark above the own team, only for the team. */
    void marks() {
        if (size() == 1 || state != State.COUNTDOWN && state != State.FIGHT) return;
        for (Player p : players()) for (Player o : alive(team(p.getUniqueId()))) if (o != p && o.getWorld() == p.getWorld() && !o.isInvisible())
            p.spawnParticle(Particle.DUST, o.getLocation().add(0, o.getHeight() + 0.75, 0), 3, 0.06, 0.06, 0.06, 0, MATE, true);
    }

    private static String clock(int s) { return Math.max(0, s) / 60 + ":" + String.format("%02d", Math.max(0, s) % 60); }

    /** Several times a second: nobody can be anywhere but in the arena. */
    void watch() {
        if (state != State.COUNTDOWN && state != State.FIGHT && state != State.LOOT) return;
        for (Player p : players()) {
            UUID u = p.getUniqueId();
            if (pl.moving.contains(u) || p.isDead()) continue;
            Location l = p.getLocation();
            if (locked()) {
                Location s = start.get(u);
                if (l.getWorld() != s.getWorld() || l.distanceSquared(s) > 0.6) move(p, keepLook(s, l));
                continue;
            }
            if (p.getGameMode() != GameMode.SURVIVAL) p.setGameMode(GameMode.SURVIVAL);
            if (p.getAllowFlight()) {
                p.setFlying(false);
                p.setAllowFlight(false);
            }
            if (arena.inside(l)) {
                if (((Entity) p).isOnGround() && Arena.dist(l.getX(), l.getZ(), arena.cx, arena.cz) <= arena.r) safe.put(u, l);
            } else {
                pl.getLogger().warning(p.getName() + " was outside of the arena " + arena.id + " at " + l.getWorld().getName() + " " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ() + " and was put back.");
                move(p, safe.get(u));
            }
        }
    }

    private static Location keepLook(Location to, Location look) {
        Location l = to.clone();
        l.setYaw(look.getYaw());
        l.setPitch(look.getPitch());
        return l;
    }

    void move(Player p, Location to) {
        UUID u = p.getUniqueId();
        boolean had = !pl.moving.add(u);
        p.leaveVehicle();
        p.setFallDistance(0);
        p.teleport(to);
        if (!had) pl.moving.remove(u);
    }

    // ------------------------------------------------------------ the end

    /** One player died (or logged out, which kills him). */
    void lost(Player loser) {
        UUID l = loser.getUniqueId();
        if (state != State.FIGHT && state != State.COUNTDOWN || !out.add(l)) return;
        loser.setGlowing(false);
        pl.forget(l);
        pl.duels.remove(l, this);
        List<UUID> own = team(l), foe = enemies(l);
        if (ffa) {
            Player k = loser.getKiller();
            if (k != null && k != loser && in(k.getUniqueId()) && pl.duels.get(k.getUniqueId()) == this) kills.merge(k.getUniqueId(), 1, Integer::sum);
            else k = null;
            List<Player> left = players();
            for (Player p : left) {
                p.sendMessage(pl.msg(k == null ? "ffa-fallen" : "ffa-fallen-by", "%player%", loser.getName(), "%killer%", k == null ? "" : k.getName(), "%left%", String.valueOf(left.size())));
                p.playSound(p.getLocation(), p == k ? Sound.ENTITY_EXPERIENCE_ORB_PICKUP : Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 1f);
            }
            loser.sendMessage(pl.msg("ffa-fallen-you", "%place%", String.valueOf(left.size() + 1), "%count%", String.valueOf(sides.size())));
            if (left.size() > 1) {
                agreed();
                return;
            }
            foe = left.stream().map(Player::getUniqueId).toList();
            own = all().stream().filter(u -> !left.stream().map(Player::getUniqueId).toList().contains(u)).toList();
        } else if (!alive(own).isEmpty()) {
            for (Player p : players()) {
                p.sendMessage(pl.msg("fallen", "%player%", loser.getName(), "%left%", alive(team(p.getUniqueId())).size() + "v" + alive(enemies(p.getUniqueId())).size()));
                p.playSound(p.getLocation(), own.contains(p.getUniqueId()) ? Sound.ENTITY_WITHER_HURT : Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1f);
            }
            loser.sendMessage(pl.msg("fallen-you"));
            agreed();
            return;
        }
        winner = foe;
        state = State.LOOT;
        seconds = Math.max(5, ffa ? pl.getConfig().getInt("ffa.loot-seconds", 120) : pl.getConfig().getInt("loot-seconds", 60));
        pl.stats.result(foe, own);
        Bukkit.broadcast(pl.msg(ffa ? "result-ffa" : solo() ? "result" : "result-team", "%winner%", names(foe), "%loser%", names(own), "%mode%", mode(), "%count%", String.valueOf(own.size())));
        List<Player> w = players();
        if (w.isEmpty()) {
            leave();
            return;
        }
        for (Player p : w) {
            p.setGlowing(false);
            p.setFireTicks(0);
            if (!p.isDead()) p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
            pl.title(p, "&#00FC00&lYOU WON", "&fTake the loot", 50);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1f);
            p.sendMessage(pl.msg("won", "%seconds%", String.valueOf(seconds)));
        }
        Bukkit.getScheduler().runTask(pl, () -> { // the drops of the last one are there now
            if (state != State.LOOT) return;
            returnFallen(winner);
            keepItems();
        });
    }

    /** What fallen players dropped and nobody picked up goes back to them. */
    private void returnFallen(List<UUID> team) {
        Map<UUID, List<ItemStack>> back = new HashMap<>();
        for (Item i : items()) {
            UUID o = pl.dropper(i);
            if (o == null || !team.contains(o) || !out.contains(o)) continue;
            back.computeIfAbsent(o, k -> new ArrayList<>()).add(i.getItemStack());
            i.remove();
        }
        back.forEach((u, l) -> {
            Player p = Bukkit.getPlayer(u);
            if (p != null) p.sendMessage(pl.msg("fallen-back"));
            pl.deliver(u, l);
        });
    }

    /** Loot can't burn, explode or disappear. */
    void keepItems() {
        for (Item i : items()) keep(i);
    }

    static void keep(Item i) {
        i.setInvulnerable(true);
        i.setUnlimitedLifetime(true);
        i.setFireTicks(0);
    }

    private List<Item> items() {
        List<Item> l = new ArrayList<>();
        for (Item i : arena.world().getEntitiesByClass(Item.class)) if (Arena.dist(i.getLocation().getX(), i.getLocation().getZ(), arena.cx, arena.cz) <= arena.r + Arena.WALL + 3) l.add(i);
        return l;
    }

    /** One winner goes back early. The last one takes everything that still lies around. */
    void leave(Player p) {
        UUID u = p.getUniqueId();
        if (state != State.LOOT || !in(u)) return;
        if (players().size() <= 1) {
            leave();
            return;
        }
        out.add(u);
        pl.duels.remove(u, this);
        home(p, List.of());
        p.sendMessage(pl.msg("back"));
    }

    /** The winners go back and share everything that still lies around. */
    void leave() {
        if (state != State.LOOT) return;
        returnFallen(winner);
        List<Player> w = players();
        List<ItemStack> rest = new ArrayList<>();
        for (Item i : items()) {
            rest.add(i.getItemStack());
            i.remove();
        }
        state = State.OVER;
        for (int k = 0; k < w.size(); k++) {
            List<ItemStack> share = new ArrayList<>();
            for (int i = k; i < rest.size(); i += w.size()) share.add(rest.get(i));
            home(w.get(k), share);
            w.get(k).sendMessage(pl.msg("back"));
        }
        if (w.isEmpty() && !rest.isEmpty() && !winner.isEmpty()) pl.stash(winner.getFirst(), rest);
        close();
    }

    private void home(Player p, List<ItemStack> extra) {
        UUID u = p.getUniqueId();
        Location to = pl.valid(back.get(u));
        p.setGlowing(false);
        p.closeInventory(); // an item on the cursor goes back into the inventory first
        move(p, to);
        p.setFallDistance(0);
        p.setFireTicks(0);
        pl.forget(u);
        if (!extra.isEmpty()) {
            if (ffa && state == State.OVER && winner != null) pl.loot.give(p, extra); // the items of many players don't fit
            else pl.give(p, extra);
        }
    }

    private UUID offer; // who offered a draw
    private final Set<UUID> yes = new HashSet<>();
    private long offerUntil, offerAgain;

    /** /draw: one offers, everybody who still fights has to agree with the same command. Nobody can end a fight alone. */
    void draw(Player p, boolean agree) {
        UUID u = p.getUniqueId();
        long now = System.currentTimeMillis();
        boolean open = offer != null && now < offerUntil, team = !solo();
        List<Player> others = players();
        others.remove(p);
        if (state != State.FIGHT || p.isDead() || others.isEmpty() || others.stream().anyMatch(Player::isDead)) {
            pl.fail(p, "draw-not-now");
            return;
        }
        if (!agree) {
            if (!open || offer.equals(u)) {
                pl.fail(p, "draw-none");
                return;
            }
            offer = null;
            offerAgain = now + 30_000;
            p.sendMessage(pl.msg("draw-denied-you"));
            for (Player o : others) o.sendMessage(pl.msg("draw-denied", "%player%", p.getName()));
        } else if (open && yes.contains(u)) {
            pl.fail(p, team ? "draw-waiting-team" : "draw-waiting");
        } else if (open) {
            yes.add(u);
            if (!agreed()) for (Player x : players()) x.sendMessage(pl.msg("draw-yes", "%player%", p.getName(), "%count%", yes.stream().filter(this::in).count() + "/" + players().size()));
        } else if (now < offerAgain) {
            pl.fail(p, "draw-again", "%seconds%", String.valueOf((offerAgain - now + 999) / 1000));
        } else {
            offer = u;
            yes.clear();
            yes.add(u);
            offerUntil = now + 30_000;
            offerAgain = offerUntil;
            p.sendMessage(pl.msg("draw-sent", "%player%", team ? "everyone" : others.getFirst().getName()));
            for (Player o : others) {
                o.sendMessage(pl.msg(team ? "draw-offer-team" : "draw-offer", "%player%", p.getName()).append(pl.button("&#00FC00&l[ACCEPT]", "/draw", team ? "&fEverybody keeps the items" : "&fBoth keep their items"))
                    .append(net.kyori.adventure.text.Component.space()).append(pl.button("&#FC0000&l[DECLINE]", "/draw no", "&fFight on")));
                o.playSound(o.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
            }
        }
    }

    /** Ends the duel if everybody who still fights wants the draw. */
    private boolean agreed() {
        List<Player> l = players();
        if (state != State.FIGHT || offer == null || System.currentTimeMillis() >= offerUntil || l.isEmpty()) return false;
        for (Player x : l) if (!yes.contains(x.getUniqueId())) return false;
        for (Player x : l) x.sendMessage(pl.msg(solo() ? "draw-agreed" : "draw-agreed-team"));
        both();
        return true;
    }

    /** The time is over. */
    void draw() {
        for (Player p : players()) p.sendMessage(pl.msg(solo() ? "draw" : "draw-team"));
        both();
    }

    /** Stopped without a result: both keep everything. */
    void cancel(boolean entered) {
        if (state == State.OVER) return;
        for (Player p : players()) p.sendMessage(pl.msg("cancelled"));
        if (entered) both();
        else {
            state = State.OVER;
            for (UUID u : all()) pl.forget(u);
            close();
        }
    }

    /** Everybody goes back, items on the ground go to the one who dropped them. */
    private void both() {
        returnFallen(all());
        Map<UUID, List<ItemStack>> rest = new HashMap<>();
        for (UUID u : all()) rest.put(u, new ArrayList<>());
        for (Item i : items()) {
            UUID o = pl.dropper(i);
            List<ItemStack> l = rest.get(o != null ? o : i.getThrower());
            if (l == null) continue;
            l.add(i.getItemStack());
            i.remove();
        }
        List<Player> here = players();
        state = State.OVER;
        for (Player p : here) {
            List<ItemStack> l = rest.remove(p.getUniqueId());
            if (p.isDead()) pl.stash(p.getUniqueId(), l);
            else home(p, l);
        }
        rest.forEach(pl::deliver);
        close();
    }

    private void close() {
        for (UUID u : all()) pl.duels.remove(u, this);
        free();
    }

    private void free() {
        if (pl.stopping) arena.resetNow();
        else arena.reset(pl::match);
    }

    /** Server stops: everybody goes back at once. */
    void stop() {
        if (state == State.LOOT) leave();
        else if (state != State.OVER) cancel(state != State.LOADING);
    }
}
