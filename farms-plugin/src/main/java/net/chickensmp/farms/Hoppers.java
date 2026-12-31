package net.chickensmp.farms;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.Hopper;
import org.bukkit.block.data.Directional;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Fast hoppers: a hopper that moves something runs the normal game code with a whole stack and then waits ticks-per-stack ticks (less for
 * less than a stack, so mixed items are never slower than in the normal game). The game does every move itself (slots, sides, furnaces, shulker boxes), only the amount and the waiting time change.
 * <p>
 * spigot.yml stays at 1 item / 8 ticks, so everything that relies on it is left alone:
 * item sorters (filter hopper read by a comparator, the hopper above and the one below it) are fast too, but never move so much that the
 * comparator would show something it doesn't show in the normal game, and nothing the filter wants is pushed past it;
 * hopper clocks and hoppers that feed a crafter stay normal. All moves fire the normal events, so protection plugins see every one.
 */
final class Hoppers implements Listener {
    private enum Role { FREE, FILTER, ABOVE, BELOW, NORMAL }

    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
    private static final int STACK = 64;
    private int keep = 32, per = 20;

    private static final class Active {
        final Block block;
        final Object level, be, pos, spigot;
        Role role;
        int until;       // last tick of the boost, every move renews it
        int next, looked; // when it may move again, when its role was looked up
        int hold, seen;  // hopper above a filter: how long it has been waiting, and what the filter held then
        Active(Block block, Object level, Object be, Object pos, Object spigot) { this.block = block; this.level = level; this.be = be; this.pos = pos; this.spigot = spigot; }
    }

    private final Farms plugin;
    private final Map<UUID, Map<Long, Active>> active = new HashMap<>();
    private final Map<Block, Integer> locks = new HashMap<>(); // filter hopper -> comparator signal at which the hopper below is locked
    private final List<Block> fresh = new ArrayList<>();
    private BukkitTask task;
    private Pattern disabled;
    private int max, tick;
    private boolean on, busy;
    private long moves, last;
    private int most; // biggest amount in the current step
    // game code
    private Method tickMethod, suck, eject, getEntity, removed, state;
    private Field cooldown, amount, spigotField;
    private Constructor<?> newPos;

    Hoppers(Farms plugin) { this.plugin = plugin; }

    void load() {
        on = plugin.getConfig().getBoolean("hoppers.enabled", true);
        per = Math.max(1, plugin.getConfig().getInt("hoppers.ticks-per-stack", 20));
        keep = Math.max(20, per + 12);
        max = plugin.getConfig().getInt("hoppers.max-per-tick", 3000);
        disabled = Pattern.compile(plugin.getConfig().getString("hoppers.disabled-worlds", "^(chickensmp_event_.*|chickensmp_duels|chickenauth_limbo)$"));
        active.clear();
        if (!on || task != null) return;
        try {
            Class<?> hopper = Class.forName("net.minecraft.world.level.block.entity.HopperBlockEntity"), level = Class.forName("net.minecraft.world.level.Level"),
                bp = Class.forName("net.minecraft.core.BlockPos"), bs = Class.forName("net.minecraft.world.level.block.state.BlockState"),
                be = Class.forName("net.minecraft.world.level.block.entity.BlockEntity"), hop = Class.forName("net.minecraft.world.level.block.entity.Hopper");
            tickMethod = hopper.getMethod("pushItemsTick", level, bp, bs, hopper);
            suck = hopper.getMethod("suckInItems", level, hop);
            cooldown = hopper.getField("cooldownTime");
            eject = hopper.getDeclaredMethod("ejectItems", level, bp, hopper);
            eject.setAccessible(true);
            getEntity = level.getMethod("getBlockEntity", bp);
            removed = be.getMethod("isRemoved");
            state = be.getMethod("getBlockState");
            spigotField = level.getField("spigotConfig");
            amount = spigotField.getType().getField("hopperAmount");
            newPos = bp.getConstructor(int.class, int.class, int.class);
        } catch (ReflectiveOperationException e) {
            on = false;
            plugin.getLogger().warning("Fast hoppers are off, this server version is unknown: " + e);
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::run, 1L, 1L);
    }

    String stats() {
        int[] n = new int[Role.values().length];
        for (Map<Long, Active> m : active.values()) for (Active a : m.values()) n[a.role.ordinal()]++;
        return on ? n[0] + " fast hoppers (" + per + " ticks per stack), " + (n[1] + n[2] + n[3]) + " in item sorters, " + last + " stack moves in the last second" : "fast hoppers are off";
    }

    // ------------------------------------------------------------------ which hoppers are moving something
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent e) { if (busy) most = Math.max(most, e.getItem().getAmount()); else seen(e.getInitiator()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(InventoryPickupItemEvent e) { if (!busy) seen(e.getInventory()); }

    private void seen(Inventory inv) {
        if (!on || !(inv.getHolder(false) instanceof Hopper h)) return; // hopper minecarts stay normal
        Block b = h.getBlock();
        Map<Long, Active> m = active.get(b.getWorld().getUID());
        Active a = m == null ? null : m.get(b.getBlockKey());
        if (a != null) a.until = tick + keep;
        else fresh.add(b);
    }

    private void add(Block b) throws ReflectiveOperationException {
        World w = b.getWorld();
        if (b.getType() != Material.HOPPER || disabled.matcher(w.getName()).matches()) return;
        Map<Long, Active> m = active.computeIfAbsent(w.getUID(), k -> new LinkedHashMap<>());
        if (m.containsKey(b.getBlockKey())) return;
        Object level = w.getClass().getMethod("getHandle").invoke(w), pos = newPos.newInstance(b.getX(), b.getY(), b.getZ()), be = getEntity.invoke(level, pos);
        if (be == null || !cooldown.getDeclaringClass().isInstance(be)) return;
        Active a = new Active(b, level, be, pos, spigotField.get(level));
        a.role = role(b);
        a.until = tick + keep;
        m.put(b.getBlockKey(), a);
    }

    // ------------------------------------------------------------------ what kind of hopper is it
    private static boolean read(Block b) { // by a comparator, directly or through one block
        for (BlockFace f : SIDES) {
            Block n = b.getRelative(f);
            if (n.getType() == Material.COMPARATOR ? ((Directional) n.getBlockData()).getFacing() == f.getOppositeFace()
                : n.getType().isOccluding() && n.getRelative(f).getType() == Material.COMPARATOR && ((Directional) n.getRelative(f).getBlockData()).getFacing() == f.getOppositeFace()) return true;
        }
        return false;
    }

    private static Block target(Block hopper) { return hopper.getRelative(((Directional) hopper.getBlockData()).getFacing()); }

    private static Inventory inv(Block b) { return b.getState(false) instanceof Container c ? c.getInventory() : null; }

    /** A filter has something in all five slots. */
    private static boolean filter(Block b) {
        if (b.getType() != Material.HOPPER || !read(b)) return false;
        Inventory i = inv(b);
        if (i == null) return false;
        for (ItemStack s : i.getContents()) if (s == null || s.isEmpty()) return false;
        return true;
    }

    private static Role role(Block b) {
        Block to = target(b), below = b.getRelative(BlockFace.DOWN), above = b.getRelative(BlockFace.UP);
        if (to.getType() == Material.CRAFTER) return Role.NORMAL;
        if ((to.getType() == Material.HOPPER || to.getType() == Material.DROPPER) && target(to).equals(b)) return Role.NORMAL; // clocks
        if (above.getType() == Material.HOPPER && target(above).equals(b) && to.equals(above)) return Role.NORMAL;
        if (read(b)) return filter(b) && !filter(below) && !filter(above) ? Role.FILTER : Role.NORMAL;
        boolean f1 = filter(below), f2 = filter(above);
        if (f1 && f2) return Role.NORMAL;
        if (f1) return to.equals(below) ? Role.NORMAL : Role.ABOVE;
        if (f2) return Role.BELOW;
        if ((below.getType() == Material.HOPPER && read(below)) || (above.getType() == Material.HOPPER && read(above)) || (to.getType() == Material.HOPPER && read(to))) return Role.NORMAL;
        return Role.FREE;
    }

    // ------------------------------------------------------------------ moving
    private void run() {
        tick++;
        if (tick % 20 == 0) { last = moves; moves = 0; }
        try {
            if (!fresh.isEmpty()) {
                for (Block b : fresh) add(b);
                fresh.clear();
            }
            if (active.isEmpty() || (Bukkit.getAverageTickTime() > 45 && tick % 4 != 0)) return;
            busy = true;
            int left = max;
            try {
                for (Iterator<Map<Long, Active>> i = active.values().iterator(); i.hasNext(); ) {
                    Map<Long, Active> m = i.next();
                    for (Iterator<Active> j = m.values().iterator(); j.hasNext(); ) {
                        Active a = j.next();
                        if (tick > a.until || (boolean) removed.invoke(a.be)) { j.remove(); continue; }
                        if (tick < a.next) continue;
                        if (left-- <= 0) break;
                        most = 0;
                        if (!step(a)) j.remove();
                    }
                    if (m.isEmpty()) i.remove();
                }
            } finally {
                busy = false;
            }
        } catch (ReflectiveOperationException e) {
            on = false;
            active.clear();
            fresh.clear();
            if (task != null) task.cancel();
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Fast hoppers stopped, hoppers are normal again", e);
        }
    }

    private boolean step(Active a) throws ReflectiveOperationException {
        if (!a.block.getWorld().isChunkLoaded(a.block.getX() >> 4, a.block.getZ() >> 4) || a.block.getType() != Material.HOPPER) return false;
        if (tick - a.looked >= 10) { a.role = role(a.block); a.looked = tick; } // something was built next to it
        if (a.role == Role.NORMAL || !enabled(a.block)) {
            if (a.role == Role.BELOW) learn(a.block.getRelative(BlockFace.UP));
            return true;
        }
        switch (a.role) {
            case FREE -> whole(a);
            case ABOVE -> {
                learn(a.block.getRelative(BlockFace.DOWN));
                if (waits(a)) { // the filter first takes out what it wants, so nothing slips past
                    cooldown.setInt(a.be, 3);
                    a.until = tick + keep;
                } else {
                    if (!whole(a) && cooldown.getInt(a.be) < 2) cooldown.setInt(a.be, 2);
                }
            }
            case FILTER -> {
                learn(a.block);
                Inventory i = inv(a.block);
                Integer lock = locks.get(a.block);
                if (i == null || lock == null) return true;
                int most = Math.max(lock + 1, signal(i, 0)), n = 0;
                while (n < STACK && signal(i, n + 1) <= most) n++;
                if (n > 0) count(a, limited(a, n, () -> suck.invoke(null, a.level, a.be)));
            }
            case BELOW -> {
                Block f = a.block.getRelative(BlockFace.UP);
                count(a, limited(a, STACK, () -> eject.invoke(null, a.level, a.pos, a.be)));
                Inventory i = inv(f);
                Integer lock = locks.get(f);
                ItemStack first = i == null ? null : i.getItem(0);
                if (lock == null || first == null) return true;
                int now = signal(i, 0), n = 0;
                if (now <= lock) return true; // about to be locked
                while (n + 1 < first.getAmount() && signal(i, -(n + 1)) == now) n++;
                if (n > 0) { int k = n; count(a, limited(a, k, () -> suck.invoke(null, a.level, a.be))); }
            }
            default -> { }
        }
        return true;
    }

    private interface Move { Object run() throws ReflectiveOperationException; }

    /** The normal hopper tick (push, then pull), with a whole stack and without waiting. */
    private boolean whole(Active a) throws ReflectiveOperationException {
        cooldown.setInt(a.be, 1);
        boolean moved = limited(a, STACK, () -> { tickMethod.invoke(null, a.level, a.pos, state.invoke(a.be), a.be); return cooldown.getInt(a.be) > 0; });
        count(a, moved);
        if (moved) a.next = tick + pause(Math.min(per, 8));
        else if (per > 1) a.next = tick + 4;
        // the game's own hopper waits as long as ours, otherwise it would move single items in between
        if (moved) cooldown.setInt(a.be, Math.max(1, a.next - tick + 1));
        return moved;
    }

    /** A stack takes ticks-per-stack ticks, less takes less. */
    private int pause(int min) { return Math.max(min, (int) Math.ceil(per * Math.min(most, STACK) / (double) STACK)); }

    private boolean limited(Active a, int n, Move move) throws ReflectiveOperationException {
        int before = amount.getInt(a.spigot);
        amount.setInt(a.spigot, n);
        try {
            return (boolean) move.run();
        } finally {
            amount.setInt(a.spigot, before);
        }
    }

    private void count(Active a, boolean moved) {
        if (!moved) return;
        moves++;
        a.until = tick + keep;
        a.next = tick + pause(1);
    }

    private static boolean enabled(Block hopper) { return ((org.bukkit.block.data.type.Hopper) hopper.getBlockData()).isEnabled(); }

    /** What a comparator shows for this hopper, with some more or less items in its first slot. */
    private static int signal(Inventory i, int more) {
        double fill = 0;
        boolean any = false;
        ItemStack[] all = i.getContents();
        for (int k = 0; k < all.length; k++) {
            ItemStack s = all[k];
            if (s == null || s.isEmpty()) continue;
            int n = Math.min(s.getMaxStackSize(), s.getAmount() + (k == 0 ? more : 0));
            if (n > 0) any = true;
            fill += (double) n / s.getMaxStackSize();
        }
        return (int) Math.floor(fill / all.length * 14 + 1e-6) + (any ? 1 : 0);
    }

    /** Remembers the signal at which the hopper below a filter is locked (one item less: the filter has just taken one). */
    private void learn(Block filter) {
        Block below = filter.getRelative(BlockFace.DOWN);
        if (filter.getType() != Material.HOPPER || below.getType() != Material.HOPPER || enabled(below)) return;
        Inventory i = inv(filter);
        if (i == null) return;
        if (locks.size() > 5000) locks.clear();
        locks.merge(filter, signal(i, -1), Math::min);
    }

    /** Has the hopper above a filter something that the filter (or the hopper below it) still has room for? */
    private static boolean waits(Active a) {
        Block f = a.block.getRelative(BlockFace.DOWN), l = f.getRelative(BlockFace.DOWN);
        if (f.getType() != Material.HOPPER || !enabled(f)) return false;
        Inventory from = inv(a.block), to = inv(f), low = l.getType() == Material.HOPPER ? inv(l) : null;
        ItemStack t = to == null ? null : to.getItem(0);
        if (from == null || t == null || t.isEmpty()) return false;
        boolean wanted = false;
        for (ItemStack s : from.getContents()) if (s != null && !s.isEmpty() && t.isSimilar(s)) { wanted = true; break; }
        if (!wanted) { a.hold = 0; return false; }
        int sum = t.getAmount();
        boolean room = t.getAmount() < t.getMaxStackSize();
        if (low != null) for (ItemStack s : low.getContents()) {
            if (s == null || s.isEmpty()) { room = true; continue; }
            sum = sum * 31 + s.getAmount();
            if (s.getAmount() < s.getMaxStackSize() && s.isSimilar(t)) room = true;
        }
        if (!room) return false;                       // storage is full: on to the next one, like in the normal game
        if (sum != a.seen) { a.seen = sum; a.hold = 0; }
        return a.hold++ < 60;                          // switched off or stuck: don't block the line
    }
}
