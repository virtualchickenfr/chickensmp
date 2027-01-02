package net.chickensmp.hoppersleep;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import me.clip.placeholderapi.expansion.Configurable;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.inventory.CraftInventory;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitTask;

/**
 * Empty hoppers that have had nothing to do for a few seconds sleep: the game looks for items in every one of them on every tick, here they
 * only look every 8th tick (every 2nd one when something can move past above them: rails, water, air; every 40th one below a
 * solid block, where nothing can be pulled from above). The look itself is the game's own
 * hopper tick. An item on its way into a sleeping hopper, or into the container above it, wakes it at once. Nothing is saved anywhere:
 * without this class every hopper is a normal one again.
 * Loaded with /papi reload, settings in plugins/PlaceholderAPI/config.yml, expansions.chickenhoppersleep. %chickenhoppersleep_state%
 */
public final class ChickenHopperSleep extends PlaceholderExpansion implements Listener, Taskable, Configurable {
    private static final int COVERED = 40, SLOW = 8, FAST = 2, SWEEP = 100;

    private static final class Sleeper {
        final TickingBlockEntity ticker;
        final HopperBlockEntity hopper;
        final BlockPos pos;
        int every, next, looked;
        Sleeper(TickingBlockEntity ticker, HopperBlockEntity hopper) { this.ticker = ticker; this.hopper = hopper; this.pos = hopper.getBlockPos(); }
    }

    private static final class Ward {
        final Long2ObjectOpenHashMap<Sleeper> asleep = new Long2ObjectOpenHashMap<>();
        @SuppressWarnings("unchecked") final List<Sleeper>[] due = new List[COVERED]; // who looks at tick % 40
        ReferenceOpenHashSet<HopperBlockEntity> idle = new ReferenceOpenHashSet<>(), idleNow = new ReferenceOpenHashSet<>();
        int at;
        long woken;
        Ward() { for (int i = 0; i < COVERED; i++) due[i] = new ArrayList<>(); }
    }

    private final Map<ServerLevel, Ward> wards = new IdentityHashMap<>();
    private Class<?> wrapper, bound;
    private Field inner, entity;
    private BukkitTask task;
    private int tick;
    private String off = "";

    @Override public String getIdentifier() { return "chickenhoppersleep"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.1.0"; }
    @Override public Map<String, Object> getDefaults() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("enabled", true);
        m.put("disabled-worlds", "chickenauth_limbo,chickensmp_duels");
        return m;
    }

    @Override public String onRequest(OfflinePlayer p, String params) {
        if (!params.equals("state")) return null;
        if (!off.isEmpty()) return off;
        StringBuilder b = new StringBuilder();
        wards.forEach((l, w) -> b.append(l.getWorld().getName()).append(": ").append(w.asleep.size()).append(" asleep, ").append(w.woken).append(" woken, ")
            .append(l.blockEntityTickers.size()).append(" ticking; "));
        return b.isEmpty() ? "nothing asleep" : b.toString().trim();
    }

    @Override public void start() {
        if (!getPlaceholderAPI().getConfig().getBoolean("expansions.chickenhoppersleep.enabled", true)) { off = "off"; return; }
        try {
            wrapper = Class.forName("net.minecraft.world.level.chunk.LevelChunk$RebindableTickingBlockEntityWrapper");
            bound = Class.forName("net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity");
            inner = wrapper.getDeclaredField("ticker");
            entity = bound.getDeclaredField("blockEntity");
            inner.setAccessible(true);
            entity.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            off = "off, unknown server version";
            getPlaceholderAPI().getLogger().warning("[HopperSleep] " + off + ": " + e);
            return;
        }
        task = Bukkit.getScheduler().runTaskTimer(getPlaceholderAPI(), this::run, 40, 1);
    }

    @Override public void stop() {
        if (task != null) task.cancel();
        task = null;
        wards.forEach((level, w) -> { for (Sleeper s : w.asleep.values()) if (!s.ticker.isRemoved()) level.addBlockEntityTicker(s.ticker); });
        wards.clear();
    }

    private void run() {
        tick++;
        try {
            String no = "," + getString("disabled-worlds", "") + ",";
            for (World world : Bukkit.getWorlds()) {
                if (no.contains("," + world.getName() + ",")) continue;
                ServerLevel level = ((CraftWorld) world).getHandle();
                Ward w = wards.computeIfAbsent(level, k -> new Ward());
                look(level, w);
                sweep(level, w);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            off = "off after an error";
            stop();
            getPlaceholderAPI().getLogger().log(Level.SEVERE, "[HopperSleep] stopped, all hoppers are normal again", e);
        }
    }

    /** The sleepers whose turn it is: one normal hopper tick. */
    private void look(ServerLevel level, Ward w) {
        List<Sleeper> now = w.due[tick % COVERED];
        if (now.isEmpty()) return;
        List<Sleeper> again = new ArrayList<>(now.size());
        w.due[tick % COVERED] = new ArrayList<>();
        int n = 0;
        try {
            for (; n < now.size(); n++) {
                Sleeper s = now.get(n);
                long key = s.pos.asLong();
                if (w.asleep.get(key) != s) continue; // woken
                if (s.ticker.isRemoved()) { w.asleep.remove(key); continue; } // broken or unloaded
                if (level.shouldTickBlocksAt(s.pos)) {
                    s.ticker.tick();
                    if (w.asleep.get(key) != s) continue;
                    if (!s.hopper.isEmpty() || s.hopper.cooldownTime > 0) { wake(level, w, key); ahead(level, w, s); continue; }
                    if (tick - s.looked >= SWEEP) { s.looked = tick; s.every = every(level, s.pos); } // something was built above it
                }
                again.add(s);
            }
        } finally {
            for (; n < now.size(); n++) again.add(now.get(n)); // after an error nobody gets lost
            for (Sleeper s : again) w.due[(tick + s.every) % COVERED].add(s);
        }
    }

    /** Goes through all tickers once in 100 ticks. Empty and without a move in two rounds: sleep. */
    private void sweep(ServerLevel level, Ward w) throws ReflectiveOperationException {
        List<TickingBlockEntity> all = level.blockEntityTickers;
        int end = Math.min(all.size(), w.at + all.size() / SWEEP + 20);
        ReferenceOpenHashSet<TickingBlockEntity> gone = null;
        for (; w.at < end; w.at++) {
            TickingBlockEntity t = all.get(w.at);
            if (t.getClass() != wrapper) continue;
            Object b = inner.get(t);
            if (b.getClass() != bound || !(entity.get(b) instanceof HopperBlockEntity h) || t.isRemoved() || h.cooldownTime > 0 || !h.isEmpty()) continue;
            if (!w.idle.contains(h)) { w.idleNow.add(h); continue; }
            if (level.getBlockEntity(h.getBlockPos().above()) instanceof HopperBlockEntity up && !up.isEmpty()) continue; // item sorters
            Sleeper s = new Sleeper(t, h), old = w.asleep.put(s.pos.asLong(), s);
            if (old != null && !old.ticker.isRemoved() && old.ticker != t) level.addBlockEntityTicker(old.ticker);
            s.looked = tick;
            s.every = every(level, s.pos);
            w.due[(tick + 1 + (int) ((s.pos.getX() * 3L + s.pos.getZ() * 5L + s.pos.getY()) & 1023) % s.every) % COVERED].add(s);
            (gone == null ? gone = new ReferenceOpenHashSet<>() : gone).add(t);
        }
        if (gone != null) {
            ReferenceOpenHashSet<TickingBlockEntity> g = gone;
            all.removeIf(g::contains);
            w.at = Math.max(0, w.at - g.size());
        }
        if (w.at >= all.size()) {
            w.at = 0;
            w.idle = w.idleNow;
            w.idleNow = new ReferenceOpenHashSet<>();
        }
    }

    private static int every(ServerLevel level, BlockPos pos) {
        BlockPos up = pos.above();
        BlockState s = level.getBlockState(up);
        if (s.getCollisionShape(level, up).isEmpty()) return FAST; // rails, water, air: things move past quickly
        return s.isCollisionShapeFullBlock(level, up) && !s.hasBlockEntity() && !s.is(BlockTags.DOES_NOT_BLOCK_HOPPERS) ? COVERED : SLOW;
    }

    private static void wake(ServerLevel level, Ward w, long key) {
        Sleeper s = w.asleep.remove(key);
        if (s == null) return;
        w.woken++;
        if (!s.ticker.isRemoved()) level.addBlockEntityTicker(s.ticker);
    }

    /** The hopper this one points at is next. */
    private static void ahead(ServerLevel level, Ward w, Sleeper s) {
        BlockState b = s.hopper.getBlockState();
        if (b.hasProperty(HopperBlock.FACING)) { Direction d = b.getValue(HopperBlock.FACING); wake(level, w, s.pos.relative(d).asLong()); }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent e) {
        awake(e.getDestination(), true);
        awake(e.getInitiator(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) { awake(e.getView().getTopInventory(), true); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) { awake(e.getView().getTopInventory(), true); }

    private void awake(Inventory inv, boolean into) {
        if (!(inv instanceof CraftInventory c) || !(c.getInventory() instanceof BlockEntity b) || !(b.getLevel() instanceof ServerLevel level)) return;
        Ward w = wards.get(level);
        if (w == null) return;
        if (b instanceof HopperBlockEntity h) {
            w.idle.remove(h);
            w.idleNow.remove(h);
            wake(level, w, b.getBlockPos().asLong());
        }
        if (into) wake(level, w, b.getBlockPos().below().asLong());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onUnload(WorldUnloadEvent e) { wards.remove(((CraftWorld) e.getWorld()).getHandle()); }
}
