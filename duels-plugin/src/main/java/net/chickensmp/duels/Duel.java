package net.chickensmp.duels;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** One duel from the match until both players are out again. */
final class Duel {
    enum State { LOADING, COUNTDOWN, FIGHT, LOOT, OVER }

    final DuelsPlugin pl;
    final Arena arena;
    final UUID a, b;
    final Map<UUID, Location> back = new HashMap<>(), safe = new HashMap<>(), start = new HashMap<>();
    State state = State.LOADING;
    UUID winner;
    int seconds;

    Duel(DuelsPlugin pl, Arena arena, Player a, Player b) {
        this.pl = pl;
        this.arena = arena;
        this.a = a.getUniqueId();
        this.b = b.getUniqueId();
    }

    UUID other(UUID u) { return u.equals(a) ? b : a; }
    /** Is the player still part of it (not the one who lost)? */
    boolean in(UUID u) { return state != State.OVER && (state != State.LOOT || u.equals(winner)); }
    boolean locked() { return state == State.COUNTDOWN; }

    List<Player> players() {
        List<Player> l = new ArrayList<>();
        for (UUID u : List.of(a, b)) {
            Player p = Bukkit.getPlayer(u);
            if (p != null && in(u)) l.add(p);
        }
        return l;
    }

    // ------------------------------------------------------------ start

    void begin() {
        arena.prepare(() -> {
            if (state != State.LOADING) {
                free();
                return;
            }
            Player x = Bukkit.getPlayer(a), y = Bukkit.getPlayer(b);
            Location[] s = arena.spots();
            boolean ok = s != null && x != null && y != null && pl.problem(x, this) == null && pl.problem(y, this) == null;
            if (!ok) {
                if (s == null) pl.getLogger().warning("No start spots in the arena " + arena.id);
                cancel(false);
                return;
            }
            state = State.COUNTDOWN;
            seconds = Math.max(1, pl.getConfig().getInt("countdown-seconds", 5)) + 1;
            CompletableFuture.allOf(enter(x, s[0]), enter(y, s[1])).thenRun(() -> Bukkit.getScheduler().runTask(pl, () -> {
                if (state != State.COUNTDOWN) return;
                for (UUID u : List.of(a, b)) {
                    Player p = Bukkit.getPlayer(u);
                    if (p == null || p.getWorld() != arena.world()) {
                        cancel(true);
                        return;
                    }
                }
            }));
        });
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
                        pl.title(p, "&#FCE300&l" + seconds, "&fDuel against &#00FC99" + pl.name(other(p.getUniqueId())), 25);
                        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
                    } else {
                        pl.title(p, "&#FC0000&lFIGHT", "&7" + arena.name, 25);
                        p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.4f);
                        p.sendMessage(pl.msg("start"));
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
                    Player o = Bukkit.getPlayer(other(p.getUniqueId()));
                    if (o != null) p.sendActionBar(pl.color("&#00FC99" + o.getName() + " &#FC0000" + Math.max(1, Math.round(o.getHealth() + o.getAbsorptionAmount())) + " HP &8• &7" + clock(max - seconds)));
                }
                if (seconds >= max) draw();
            }
            case LOOT -> {
                seconds--;
                Player w = Bukkit.getPlayer(winner);
                if (w == null) return;
                w.sendActionBar(pl.color("&7You go back in &#FCE300" + seconds + "s &8• &#FCE300/duel leave"));
                if (seconds <= 0) leave();
            }
            default -> { }
        }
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
        if (state != State.FIGHT && state != State.COUNTDOWN) return;
        UUID w = other(loser.getUniqueId());
        winner = w;
        state = State.LOOT;
        seconds = Math.max(5, pl.getConfig().getInt("loot-seconds", 60));
        loser.setGlowing(false);
        pl.forget(loser.getUniqueId());
        pl.stats.result(w, pl.name(w), loser.getUniqueId(), loser.getName());
        Bukkit.broadcast(pl.msg("result", "%winner%", pl.name(w), "%loser%", loser.getName()));
        Player p = Bukkit.getPlayer(w);
        if (p == null) {
            leave();
            return;
        }
        p.setGlowing(false);
        p.setFireTicks(0);
        if (!p.isDead()) p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        pl.title(p, "&#00FC00&lYOU WON", "&fTake the loot", 50);
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1f);
        p.sendMessage(pl.msg("won", "%seconds%", String.valueOf(seconds)));
        Bukkit.getScheduler().runTask(pl, this::keepItems);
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

    /** The winner goes back and gets everything that still lies around. */
    void leave() {
        if (state != State.LOOT) return;
        Player p = Bukkit.getPlayer(winner);
        List<ItemStack> rest = new ArrayList<>();
        for (Item i : items()) {
            rest.add(i.getItemStack());
            i.remove();
        }
        state = State.OVER;
        if (p != null) {
            home(p, rest);
            p.sendMessage(pl.msg("back"));
        } else if (!rest.isEmpty()) pl.stash(winner, rest);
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
        if (!extra.isEmpty()) pl.give(p, extra);
    }

    private UUID offer; // who offered a draw
    private long offerUntil, offerAgain;

    /** /draw: the first one offers, the other one agrees with the same command. Nobody can end a fight alone. */
    void draw(Player p, boolean yes) {
        UUID u = p.getUniqueId();
        long now = System.currentTimeMillis();
        boolean open = offer != null && now < offerUntil;
        Player o = Bukkit.getPlayer(other(u));
        if (state != State.FIGHT || o == null || p.isDead() || o.isDead()) {
            pl.fail(p, "draw-not-now");
            return;
        }
        if (!yes) {
            if (!open || offer.equals(u)) {
                pl.fail(p, "draw-none");
                return;
            }
            offer = null;
            offerAgain = now + 30_000;
            p.sendMessage(pl.msg("draw-denied-you"));
            o.sendMessage(pl.msg("draw-denied", "%player%", p.getName()));
        } else if (open && !offer.equals(u)) {
            for (Player x : players()) x.sendMessage(pl.msg("draw-agreed"));
            both();
        } else if (open) {
            pl.fail(p, "draw-waiting");
        } else if (now < offerAgain) {
            pl.fail(p, "draw-again", "%seconds%", String.valueOf((offerAgain - now + 999) / 1000));
        } else {
            offer = u;
            offerUntil = now + 30_000;
            offerAgain = offerUntil;
            p.sendMessage(pl.msg("draw-sent", "%player%", o.getName()));
            o.sendMessage(pl.msg("draw-offer", "%player%", p.getName()).append(pl.button("&#00FC00&l[ACCEPT]", "/draw", "&fBoth keep their items"))
                .append(net.kyori.adventure.text.Component.space()).append(pl.button("&#FC0000&l[DECLINE]", "/draw no", "&fFight on")));
            o.playSound(o.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
        }
    }

    /** The time is over. */
    void draw() {
        for (Player p : players()) p.sendMessage(pl.msg("draw"));
        both();
    }

    /** Stopped without a result: both keep everything. */
    void cancel(boolean entered) {
        if (state == State.OVER) return;
        for (Player p : players()) p.sendMessage(pl.msg("cancelled"));
        if (entered) both();
        else {
            state = State.OVER;
            for (UUID u : List.of(a, b)) pl.forget(u);
            close();
        }
    }

    /** Both go back, thrown items go to the one who threw them. */
    private void both() {
        Map<UUID, List<ItemStack>> rest = new HashMap<>(Map.of(a, new ArrayList<>(), b, new ArrayList<>()));
        for (Item i : items()) {
            List<ItemStack> l = i.getThrower() == null ? null : rest.get(i.getThrower());
            if (l == null) continue;
            l.add(i.getItemStack());
            i.remove();
        }
        List<Player> here = players();
        state = State.OVER;
        for (Player p : here) {
            if (p.isDead()) pl.stash(p.getUniqueId(), rest.get(p.getUniqueId()));
            else home(p, rest.get(p.getUniqueId()));
            rest.remove(p.getUniqueId());
        }
        rest.forEach((u, l) -> { if (!l.isEmpty()) pl.stash(u, l); });
        close();
    }

    private void close() {
        pl.duels.remove(a, this);
        pl.duels.remove(b, this);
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
