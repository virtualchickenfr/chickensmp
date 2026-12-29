package net.chickensmp.duels;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/** One arena: a round piece of natural terrain inside a closed wall (sides, sky and ground). */
final class Arena {
    enum State { NEW, BUILDING, FREE, USED, RESETTING }
    private record Change(int x, int y, int z, BlockData data) {}
    static final int WALL = 5;

    final DuelsPlugin pl;
    final String id, name;
    final int cx, cz, r;
    State state = State.NEW;
    int floor, wallTop, roof; // floor: nothing below can be broken, roof: invisible ceiling
    private ChunkSnapshot[][] clean;

    Arena(DuelsPlugin pl, String id, String name, int cx, int cz, int r) {
        this.pl = pl;
        this.id = id;
        this.name = name;
        this.cx = cx;
        this.cz = cz;
        this.r = r;
    }

    World world() { return pl.world; }
    private int reach() { return r + WALL + 3; }
    private int c0x() { return cx - reach() >> 4; }
    private int c0z() { return cz - reach() >> 4; }
    private int nx() { return (cx + reach() >> 4) - c0x() + 1; }
    private int nz() { return (cz + reach() >> 4) - c0z() + 1; }

    static double dist(double x, double z, int cx, int cz) { return Math.hypot(x - cx - 0.5, z - cz - 0.5); }

    /** Is this spot inside the walls, with room for a player? */
    boolean inside(Location l) {
        return l.getWorld() == world() && dist(l.getX(), l.getZ(), cx, cz) <= r + 0.75 && l.getY() > floor - 0.5 && l.getY() < roof - 1;
    }

    /** May players change this block? Never the wall, the ceiling or the ground below. */
    boolean editable(Block b) {
        return b.getWorld() == world() && dist(b.getX() + 0.5, b.getZ() + 0.5, cx, cz) <= r && b.getY() > floor && b.getY() < roof;
    }

    // ------------------------------------------------------------ chunks

    CompletableFuture<Void> load() {
        List<CompletableFuture<Chunk>> l = new ArrayList<>();
        for (int i = 0; i < nx(); i++) for (int k = 0; k < nz(); k++) l.add(world().getChunkAtAsync(c0x() + i, c0z() + k));
        return CompletableFuture.allOf(l.toArray(CompletableFuture[]::new)).thenRun(() -> {
            for (int i = 0; i < nx(); i++) for (int k = 0; k < nz(); k++) world().addPluginChunkTicket(c0x() + i, c0z() + k, pl);
        });
    }

    void unload() {
        for (int i = 0; i < nx(); i++) for (int k = 0; k < nz(); k++) world().removePluginChunkTicket(c0x() + i, c0z() + k, pl);
    }

    private ChunkSnapshot[][] snap() {
        ChunkSnapshot[][] s = new ChunkSnapshot[nx()][nz()];
        for (int i = 0; i < nx(); i++) for (int k = 0; k < nz(); k++) s[i][k] = world().getChunkAt(c0x() + i, c0z() + k).getChunkSnapshot(false, false, false);
        return s;
    }

    private void snapLater(int i, ChunkSnapshot[][] s, Consumer<ChunkSnapshot[][]> done) {
        for (int n = 0; n < 6 && i < nx() * nz(); n++, i++) s[i / nz()][i % nz()] = world().getChunkAt(c0x() + i / nz(), c0z() + i % nz()).getChunkSnapshot(false, false, false);
        int next = i;
        if (next >= nx() * nz()) done.accept(s);
        else Bukkit.getScheduler().runTask(pl, () -> snapLater(next, s, done));
    }

    private ChunkSnapshot at(ChunkSnapshot[][] s, int x, int z) { return s[(x >> 4) - c0x()][(z >> 4) - c0z()]; }

    private void apply(List<Change> l, int from, int perTick, Runnable done) {
        int to = Math.min(l.size(), from + perTick);
        for (int i = from; i < to; i++) {
            Change c = l.get(i);
            world().getBlockAt(c.x, c.y, c.z).setBlockData(c.data, false);
        }
        if (to >= l.size()) done.run();
        else Bukkit.getScheduler().runTask(pl, () -> apply(l, to, perTick, done));
    }

    // ------------------------------------------------------------ building it (once)

    private static boolean ground(Material m) {
        return m.isSolid() && !Tag.LEAVES.isTagged(m) && !Tag.LOGS.isTagged(m) && m != Material.CACTUS && m != Material.BAMBOO && m != Material.MELON && m != Material.PUMPKIN
            && m != Material.BEE_NEST && m != Material.PACKED_ICE && m != Material.MUSHROOM_STEM && m != Material.RED_MUSHROOM_BLOCK && m != Material.BROWN_MUSHROOM_BLOCK;
    }

    void build(Runnable done) {
        state = State.BUILDING;
        load().thenRun(() -> Bukkit.getScheduler().runTask(pl, () -> snapLater(0, new ChunkSnapshot[nx()][nz()], s -> Bukkit.getScheduler().runTaskAsynchronously(pl, () -> {
            List<Change> l;
            try {
                l = plan(s);
            } catch (Throwable t) {
                pl.getLogger().log(java.util.logging.Level.SEVERE, "Couldn't plan the arena " + id, t);
                return;
            }
            Bukkit.getScheduler().runTask(pl, () -> apply(l, 0, 5000, () -> {
                clearEntities();
                snapLater(0, new ChunkSnapshot[nx()][nz()], now -> Bukkit.getScheduler().runTaskAsynchronously(pl, () -> {
                    String hole = leak(now);
                    if (hole != null) {
                        pl.getLogger().severe("Arena " + id + " is NOT closed (" + hole + ") and will not be used.");
                        return;
                    }
                    pl.getLogger().info("Arena " + id + " built and closed: " + l.size() + " blocks, ground " + (floor + 8) + ", wall to " + wallTop + ".");
                    Bukkit.getScheduler().runTask(pl, done);
                }));
            }));
        }))));
    }

    private List<Change> plan(ChunkSnapshot[][] s) {
        int min = world().getMinHeight(), n = 2 * reach() + 1;
        int[][] g = new int[n][n];
        List<Integer> all = new ArrayList<>();
        for (int dx = -reach(); dx <= reach(); dx++) for (int dz = -reach(); dz <= reach(); dz++) {
            ChunkSnapshot c = at(s, cx + dx, cz + dz);
            int y = 200;
            while (y > min + 1 && !ground(c.getBlockType(cx + dx & 15, y, cz + dz & 15))) y--;
            g[dx + reach()][dz + reach()] = y;
            if (Math.hypot(dx, dz) <= r) all.add(y);
        }
        all.sort(null);
        int low = all.get(all.size() / 20), high = all.get(all.size() - 1 - all.size() / 100);
        floor = low - 8;
        wallTop = high + pl.getConfig().getInt("wall-height", 30);
        roof = wallTop + 6;
        BlockData stone = Material.STONE.createBlockData(), barrier = Material.BARRIER.createBlockData(), air = Material.AIR.createBlockData();
        List<Change> l = new ArrayList<>();
        for (int dx = -reach(); dx <= reach(); dx++) for (int dz = -reach(); dz <= reach(); dz++) {
            double d = Math.hypot(dx, dz);
            int x = cx + dx, z = cz + dz, top = g[dx + reach()][dz + reach()];
            ChunkSnapshot c = at(s, x, z);
            if (d <= r + 1) {
                // no caves: solid ground from 4 below the surface down to under the floor, and never an open hole
                for (int y = Math.max(Math.min(top - 4, high), floor + 1); y >= floor - 4; y--) {
                    Material m = c.getBlockType(x & 15, y, z & 15);
                    if (!m.isSolid() || m.hasGravity()) l.add(new Change(x, y, z, stone));
                }
                if (d <= r) for (int y = top + 1; y < roof; y++) if (c.getBlockType(x & 15, y, z & 15) == Material.LAVA) l.add(new Change(x, y, z, air));
            }
            if (d > r && d <= r + WALL) {
                for (int y = floor - 4; y <= wallTop + 2; y++) {
                    BlockData b = wall(dx, dz, d, y);
                    if (b != null) l.add(new Change(x, y, z, b));
                }
            }
            // invisible: a second wall behind the first one, the ring above it and the ceiling
            if (d > r + WALL && d <= r + WALL + 1.6) for (int y = floor - 4; y <= roof; y++) l.add(new Change(x, y, z, barrier));
            if (d > r && d <= r + 1.6) for (int y = wallTop + 1; y <= roof; y++) l.add(new Change(x, y, z, barrier));
            if (d <= r + WALL + 1.6) l.add(new Change(x, roof, z, barrier));
        }
        return l;
    }

    /** Walks through every reachable block like water would. Returns a spot outside if there is a way out. */
    private String leak(ChunkSnapshot[][] s) {
        int n = 2 * reach() + 1, h = roof + 3 - (floor - 6);
        java.util.BitSet seen = new java.util.BitSet(n * n * h);
        java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
        open.add(new int[] {0, roof - 2, 0});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            double d = Math.hypot(p[0], p[2]);
            if (d > r + 1.7 || p[1] >= roof || p[1] <= floor - 3) return p[0] + cx + " " + p[1] + " " + (p[2] + cz);
            for (int[] o : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                int x = p[0] + o[0], y = p[1] + o[1], z = p[2] + o[2], i = ((x + reach()) * n + z + reach()) * h + y - (floor - 6);
                if (seen.get(i)) continue;
                seen.set(i);
                if (!at(s, cx + x, cz + z).getBlockType(cx + x & 15, y, cz + z & 15).isSolid()) open.add(new int[] {x, y, z});
            }
        }
        return seen.cardinality() < 100_000 ? "only " + seen.cardinality() + " blocks inside" : null;
    }

    /** The visible wall: dark bricks with 24 pillars, blue light bands and battlements. */
    private BlockData wall(int dx, int dz, double d, int y) {
        double a = Math.toDegrees(Math.atan2(dz, dx)) + 360, step = a % 15;
        boolean pillar = step < 2.6 || step > 12.4, face = d <= r + 1.6;
        int up = wallTop - y;
        if (up < 0) return d > r + 1.6 && (int) (a / 3) % 2 == 0 ? Material.POLISHED_BLACKSTONE_BRICKS.createBlockData() : null; // battlements
        Material m;
        if (up <= 1) m = Material.POLISHED_BLACKSTONE;
        else if (up == 4 || up == 16) m = pillar ? Material.CHISELED_POLISHED_BLACKSTONE : face ? Material.LIGHT_BLUE_STAINED_GLASS : Material.SEA_LANTERN;
        else if (up == 3 || up == 5 || up == 15 || up == 17) m = Material.POLISHED_BLACKSTONE;
        else if (pillar) m = up % 8 == 0 && step < 1.3 && face ? Material.SEA_LANTERN : Material.POLISHED_BLACKSTONE_BRICKS;
        else {
            int h = (int) ((dx * 73428767L ^ dz * 912931L ^ y * 438289L) >>> 3 & 15);
            m = h < 3 ? Material.CRACKED_DEEPSLATE_BRICKS : h < 6 ? Material.DEEPSLATE_TILES : h == 6 ? Material.COBBLED_DEEPSLATE : Material.DEEPSLATE_BRICKS;
        }
        return m.createBlockData();
    }

    // ------------------------------------------------------------ a duel

    /** Loads the chunks and remembers every block. */
    void prepare(Runnable ready) {
        state = State.USED;
        load().thenRun(() -> Bukkit.getScheduler().runTask(pl, () -> {
            clearEntities();
            snapLater(0, new ChunkSnapshot[nx()][nz()], s -> {
                clean = s;
                ready.run();
            });
        }));
    }

    /** Spots on opposite sides, looking at each other: [side][player]. Team members stand next to each other. */
    List<Location[]> spots(int n) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int i = 0; i < 400; i++) {
            double a = rnd.nextDouble(Math.PI * 2), d = r * (i < 250 ? rnd.nextDouble(0.55, 0.75) : rnd.nextDouble(0.2, 0.8));
            Location[][] s = {side(a, d, n), side(a + Math.PI, d, n)};
            if (s[0] == null || s[1] == null) continue;
            for (int k = 0; k < 2; k++) for (Location l : s[k]) {
                l.setDirection(s[1 - k][0].toVector().subtract(l.toVector()));
                l.setPitch(0);
            }
            return List.of(s);
        }
        return null;
    }

    /** Spots for an FFA: all around the middle, everybody as far away from the next one as possible. */
    List<Location[]> ring(int n) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double step = Math.PI * 2 / n;
        for (int i = 0; i < 60; i++) {
            double a = rnd.nextDouble(Math.PI * 2);
            List<Location[]> l = new ArrayList<>();
            for (int k = 0; k < n; k++) {
                Location s = null;
                for (int t = 0; t < 40 && s == null; t++) s = spot(a + k * step + rnd.nextDouble(-0.2, 0.2) * step, r * rnd.nextDouble(i < 40 ? 0.6 : 0.45, 0.82));
                if (s == null) break;
                s.setDirection(new org.bukkit.util.Vector(cx + 0.5 - s.getX(), 0, cz + 0.5 - s.getZ()));
                s.setPitch(0);
                l.add(new Location[] {s});
            }
            if (l.size() == n) return l;
        }
        return null;
    }

    private Location[] side(double a, double d, int n) {
        Location[] l = new Location[n];
        for (int k = 0; k < n; k++) {
            double off = (k == 0 ? 0 : k == 1 ? 1 : -1) * 3 / d; // 3 blocks to the left and right
            if ((l[k] = spot(a + off, d)) == null) return null;
        }
        return l;
    }

    private Location spot(double a, double d) {
        int x = cx + (int) Math.round(Math.cos(a) * d), z = cz + (int) Math.round(Math.sin(a) * d);
        Block b = world().getBlockAt(x, roof - 1, z); // right below the invisible ceiling
        while (b.isPassable() && !b.isLiquid() && b.getY() > floor) b = b.getRelative(0, -1, 0); // grass, flowers, snow layers
        Material m = b.getType();
        if (!ground(m) || b.isLiquid() || m == Material.MAGMA_BLOCK || m == Material.POWDER_SNOW || b.getY() <= floor + 1) return null;
        if (!b.getRelative(0, 1, 0).isPassable() || !b.getRelative(0, 2, 0).isPassable() || b.getRelative(0, 1, 0).isLiquid()) return null;
        Location l = new Location(world(), x + 0.5, b.getY() + 1, z + 0.5);
        return inside(l) ? l : null;
    }

    void clearEntities() {
        for (int i = 0; i < nx(); i++) for (int k = 0; k < nz(); k++) for (Entity e : world().getChunkAt(c0x() + i, c0z() + k).getEntities()) if (!(e instanceof Player)) e.remove();
    }

    private List<Change> changes(ChunkSnapshot[][] now) {
        List<Change> l = new ArrayList<>();
        for (int i = 0; i < nx(); i++) for (int k = 0; k < nz(); k++) for (int y = floor - 4; y <= roof; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            BlockData was = clean[i][k].getBlockData(x, y, z);
            if (!was.equals(now[i][k].getBlockData(x, y, z))) l.add(new Change((c0x() + i << 4) + x, y, (c0z() + k << 4) + z, was));
        }
        return l;
    }

    /** Puts every changed block back. */
    void reset(Runnable done) {
        state = State.RESETTING;
        clearEntities();
        snapLater(0, new ChunkSnapshot[nx()][nz()], now -> Bukkit.getScheduler().runTaskAsynchronously(pl, () -> {
            List<Change> l = changes(now);
            Bukkit.getScheduler().runTask(pl, () -> apply(l, 0, 3000, () -> {
                clearEntities();
                clean = null;
                unload();
                state = State.FREE;
                done.run();
            }));
        }));
    }

    /** At shutdown there are no later ticks. */
    void resetNow() {
        if (clean == null) return;
        clearEntities();
        for (Change c : changes(snap())) world().getBlockAt(c.x, c.y, c.z).setBlockData(c.data, false);
        clearEntities();
        clean = null;
    }
}
