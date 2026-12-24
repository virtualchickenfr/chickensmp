package net.chickensmp.events;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;
import org.bukkit.GameMode;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Finds out why somebody can't break or place in a PvP event: counts what the client sends and what the server makes of it
 * and writes one line per fighter into the server log (15 s and 45 s after the start and at the end).
 * No packets = the client itself refuses (border, game mode); packets without events = another plugin or the anticheat took them;
 * cancelled events name the first priority at which they were cancelled.
 */
final class BuildWatch implements Listener {
    private static final int DIG = 0, USE = 1, CLICK = 2, CLICK_NO = 3, DAMAGE = 4, DAMAGE_NO = 5, BREAK = 6, BREAK_NO = 7, PLACE = 8, PLACE_NO = 9, LOST = 10, N = 11;
    private final EventsPlugin plugin;
    private final Map<UUID, AtomicIntegerArray> seen = new ConcurrentHashMap<>();
    private final Map<UUID, String> first = new ConcurrentHashMap<>();

    BuildWatch(EventsPlugin plugin) {
        this.plugin = plugin;
    }

    void start(EventGame g) {
        seen.clear();
        first.clear();
        for (Participant pa : g.alive()) seen.put(pa.id, new AtomicIntegerArray(N));
    }

    void stop() {
        seen.clear();
        first.clear();
    }

    /** Netty thread. */
    void packet(UUID id, boolean dig, boolean cancelled) {
        AtomicIntegerArray a = seen.get(id);
        if (a == null) return;
        a.incrementAndGet(cancelled ? LOST : dig ? DIG : USE);
    }

    private void count(Player p, int what, Cancellable e) {
        AtomicIntegerArray a = seen.get(p.getUniqueId());
        if (a == null) return;
        a.incrementAndGet(what);
        if (e.isCancelled()) a.incrementAndGet(what + 1);
    }

    private void early(Player p, String where, Cancellable e) {
        if (e.isCancelled() && seen.containsKey(p.getUniqueId())) first.putIfAbsent(p.getUniqueId(), where);
    }

    @EventHandler(priority = EventPriority.LOW) public void b1(BlockBreakEvent e) { early(e.getPlayer(), "break before LOW", e); }
    @EventHandler(priority = EventPriority.HIGH) public void b2(BlockBreakEvent e) { early(e.getPlayer(), "break before HIGH", e); }
    @EventHandler(priority = EventPriority.LOW) public void p1(BlockPlaceEvent e) { early(e.getPlayer(), "place before LOW", e); }
    @EventHandler(priority = EventPriority.HIGH) public void p2(BlockPlaceEvent e) { early(e.getPlayer(), "place before HIGH", e); }
    @EventHandler(priority = EventPriority.MONITOR) public void b(BlockBreakEvent e) { count(e.getPlayer(), BREAK, e); early(e.getPlayer(), "break at the end", e); }
    @EventHandler(priority = EventPriority.MONITOR) public void p(BlockPlaceEvent e) { count(e.getPlayer(), PLACE, e); early(e.getPlayer(), "place at the end", e); }
    @EventHandler(priority = EventPriority.MONITOR) public void d(BlockDamageEvent e) { count(e.getPlayer(), DAMAGE, e); early(e.getPlayer(), "start digging", e); }

    private void click(PlayerInteractEvent e, String when) {
        AtomicIntegerArray a = seen.get(e.getPlayer().getUniqueId());
        if (a == null || (e.getAction() != Action.LEFT_CLICK_BLOCK && e.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        boolean no = e.useInteractedBlock() == org.bukkit.event.Event.Result.DENY || (e.getItem() != null && e.useItemInHand() == org.bukkit.event.Event.Result.DENY);
        if (when == null) {
            a.incrementAndGet(CLICK);
            if (no) a.incrementAndGet(CLICK_NO);
        }
        if (no) first.putIfAbsent(e.getPlayer().getUniqueId(), "click " + (when == null ? "at the end" : when));
    }

    @EventHandler(priority = EventPriority.LOW) public void c1(PlayerInteractEvent e) { click(e, "before LOW"); }
    @EventHandler(priority = EventPriority.HIGH) public void c2(PlayerInteractEvent e) { click(e, "before HIGH"); }
    @EventHandler(priority = EventPriority.MONITOR) public void c(PlayerInteractEvent e) { click(e, null); }

    void report(EventGame g, String when) {
        for (Participant pa : g.alive()) {
            Player p = pa.player();
            AtomicIntegerArray a = seen.get(pa.id);
            if (p == null || a == null) continue;
            WorldBorder wb = g.world.getWorldBorder();
            plugin.getLogger().info("[build] " + when + " " + p.getName() + " (" + p.getClientBrandName() + ", protocol " + p.getProtocolVersion() + "): packets dig=" + a.get(DIG) + " use=" + a.get(USE) + " refused=" + a.get(LOST)
                + " | clicks " + a.get(CLICK) + "/" + a.get(CLICK_NO) + " dig " + a.get(DAMAGE) + "/" + a.get(DAMAGE_NO) + " break " + a.get(BREAK) + "/" + a.get(BREAK_NO) + " place " + a.get(PLACE) + "/" + a.get(PLACE_NO)
                + " (all/cancelled) | " + p.getGameMode() + (p.getGameMode() == GameMode.SURVIVAL ? "" : " (!)") + " own border=" + (p.getWorldBorder() != null) + " inside=" + wb.isInside(p.getLocation()) + " border " + (int) wb.getSize()
                + " at " + (int) wb.getCenter().getX() + "/" + (int) wb.getCenter().getZ() + (first.containsKey(pa.id) ? " | first refused: " + first.get(pa.id) : ""));
        }
    }
}
