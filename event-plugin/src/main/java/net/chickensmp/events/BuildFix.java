package net.chickensmp.events;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.RayTraceResult;

/**
 * Some clients refuse to break and place in PvP events and don't show the border: they have a wrong border or game mode.
 * A client that refuses still swings the arm, but never sends "start digging". That is how such a player is found here:
 * step 1 sends game mode and border again, step 2 gives his client a border that is far away (so it can't refuse anything)
 * and draws the real one with particles. The rules don't change: Guard, damage and movement use the border of the world.
 */
final class BuildFix implements Listener {
    private static final int SWINGS = 6;
    private static final long FRESH = 20_000;

    private static final class State {
        volatile long dug;
        int swings, step;
        long last;
    }

    private final EventsPlugin plugin;
    private final Map<UUID, State> all = new ConcurrentHashMap<>();
    private static final Particle.DustOptions RED = new Particle.DustOptions(Color.fromRGB(0xFC0000), 1.6f);

    BuildFix(EventsPlugin plugin) {
        this.plugin = plugin;
    }

    void start(EventGame g) {
        all.clear();
        for (Participant pa : g.alive()) all.put(pa.id, new State());
    }

    void stop() {
        for (Map.Entry<UUID, State> e : all.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null && e.getValue().step > 1) p.setWorldBorder(null);
        }
        all.clear();
    }

    /** Netty thread: the client started to break a block, so it is fine. */
    void dug(UUID id) {
        State st = all.get(id);
        if (st != null) st.dug = System.currentTimeMillis();
    }

    /** The border this client should have right now. */
    void border(Player p) {
        State st = all.get(p.getUniqueId());
        if (st == null || st.step < 2) {
            p.setWorldBorder(null);
            return;
        }
        WorldBorder real = p.getWorld().getWorldBorder(), far = Bukkit.createWorldBorder();
        far.setCenter(real.getCenter());
        far.setSize(1_000_000);
        far.setWarningDistance(0);
        p.setWorldBorder(far);
    }

    private FightMode fight(Player p) {
        EventGame g = plugin.current;
        if (g == null || g.state != EventGame.State.RUNNING || g.paused || !(g.mode instanceof FightMode m)) return null;
        Participant pa = g.players.get(p.getUniqueId());
        return pa != null && pa.alive && !pa.left && p.getWorld().equals(g.world) ? m : null;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void swing(PlayerAnimationEvent e) {
        Player p = e.getPlayer();
        State st = all.get(p.getUniqueId());
        if (st == null || st.step > 1) return;
        FightMode m = fight(p);
        if (m == null) return;
        long now = System.currentTimeMillis();
        if (now - st.dug < FRESH || now - st.last < 150) return;
        Location eye = p.getEyeLocation();
        // 3.5 of 4.5 blocks: a click that just reaches a block here may miss it on the client
        RayTraceResult hit = p.getWorld().rayTrace(eye, eye.getDirection(), 3.5, FluidCollisionMode.NEVER, false, 0.3, x -> x != p);
        if (hit == null || hit.getHitBlock() == null || hit.getHitBlock().getType().getHardness() < 0
            || !m.canBreak(plugin.current.players.get(p.getUniqueId()), hit.getHitBlock())) return;
        st.last = now;
        if (++st.swings < SWINGS) return;
        // the packet of this very click may still be on its way
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (all.get(p.getUniqueId()) != st || System.currentTimeMillis() - st.dug < FRESH || st.swings < SWINGS || fight(p) == null) return;
            fix(p, "swings at blocks but never digs");
        }, 3L);
    }

    /** By itself or with /event fix. Returns false if there is nothing to fix here. */
    boolean fix(Player p, String why) {
        State st = all.get(p.getUniqueId());
        if (st == null || fight(p) == null) return false;
        st.swings = 0;
        if (st.step < 2) st.step++;
        plugin.getLogger().info("[build] fix step " + st.step + " for " + p.getName() + " (" + p.getClientBrandName() + ", protocol " + p.getProtocolVersion()
            + ", ping " + p.getPing() + ", view " + p.getClientViewDistance() + ", pack " + p.getResourcePackStatus() + "): " + why);
        if (Bukkit.getPluginCommand("borderfix") != null) // prints the last border packets of this player
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "borderfix " + p.getName() + " info");
        p.setGameMode(GameMode.ADVENTURE); // the client only gets the packet when it changes
        p.setGameMode(GameMode.SURVIVAL);
        p.setAllowFlight(false);
        border(p);
        return true;
    }

    /** Every 10 ticks: the real border for players whose client got the far one. */
    void draw() {
        for (Map.Entry<UUID, State> e : all.entrySet()) {
            if (e.getValue().step < 2) continue;
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null || fight(p) == null) continue;
            WorldBorder wb = p.getWorld().getWorldBorder();
            Location l = p.getLocation();
            double h = wb.getSize() / 2, cx = wb.getCenter().getX(), cz = wb.getCenter().getZ();
            for (int side = -1; side <= 1; side += 2) {
                wall(p, l, cx + side * h, true, cz - h, cz + h);
                wall(p, l, cz + side * h, false, cx - h, cx + h);
            }
        }
    }

    private void wall(Player p, Location l, double at, boolean x, double from, double to) {
        if (Math.abs((x ? l.getX() : l.getZ()) - at) > 24) return;
        double mid = x ? l.getZ() : l.getX();
        for (double a = Math.max(from, mid - 12); a <= Math.min(to, mid + 12); a += 2)
            for (double y = l.getY() - 2; y <= l.getY() + 8; y += 2)
                p.spawnParticle(Particle.DUST, x ? at : a, y, x ? a : at, 1, 0, 0, 0, 0, RED, true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void world(PlayerChangedWorldEvent e) {
        State st = all.remove(e.getPlayer().getUniqueId());
        if (st != null && st.step > 1) e.getPlayer().setWorldBorder(null);
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        all.remove(e.getPlayer().getUniqueId());
    }
}
