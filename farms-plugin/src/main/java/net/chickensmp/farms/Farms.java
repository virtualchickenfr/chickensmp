package net.chickensmp.farms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Plants grow faster: every tracked plant gets (multiplier - 1) extra random ticks on average for every
 * random tick vanilla gives it, so growth is multiplier x vanilla. Only in ticking chunks near players.
 */
public final class Farms extends JavaPlugin implements Listener {
    static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexCharacter('#').hexColors().build();
    static Component c(String s) { return LEGACY.deserialize(s); }
    static final String PRE = "&#00FC00&lFARMS &r&7» &f";

    // column plants: tracked by the base block, the growing tip is ticked
    private static final Set<Material> UP_KELP = EnumSet.of(Material.KELP, Material.KELP_PLANT);
    private static final Set<Material> UP_BAMBOO = EnumSet.of(Material.BAMBOO, Material.BAMBOO_SAPLING);
    private static final Set<Material> UP_CANE = EnumSet.of(Material.SUGAR_CANE);
    private static final Set<Material> UP_CACTUS = EnumSet.of(Material.CACTUS);
    private static final Set<Material> UP_TWIST = EnumSet.of(Material.TWISTING_VINES, Material.TWISTING_VINES_PLANT);
    private static final Set<Material> DOWN_WEEP = EnumSet.of(Material.WEEPING_VINES, Material.WEEPING_VINES_PLANT);
    private static final Set<Material> DOWN_CAVE = EnumSet.of(Material.CAVE_VINES, Material.CAVE_VINES_PLANT);
    private static final List<Set<Material>> UP = List.of(UP_KELP, UP_BAMBOO, UP_CANE, UP_CACTUS, UP_TWIST);
    private static final List<Set<Material>> DOWN = List.of(DOWN_WEEP, DOWN_CAVE);

    /** The plants of a world by chunk, so a run only goes through the chunks near players. */
    private static final class Plants {
        final Map<Long, Set<Long>> chunks = new HashMap<>();
        int size;
        static long chunk(long key) { return Chunk.getChunkKey(Block.getBlockKeyX(key) >> 4, Block.getBlockKeyZ(key) >> 4); }
        boolean contains(long key) { Set<Long> c = chunks.get(chunk(key)); return c != null && c.contains(key); }
        void add(long key) { if (chunks.computeIfAbsent(chunk(key), k -> new HashSet<>()).add(key)) size++; }
        long[] all() {
            long[] a = new long[size];
            int i = 0;
            for (Set<Long> c : chunks.values()) for (long k : c) a[i++] = k;
            return a;
        }
    }
    private final Map<UUID, Plants> plants = new HashMap<>();
    private final Set<Material> tracked = EnumSet.noneOf(Material.class);
    private Pattern disabled;
    private int multiplier, maxPlants, chunkRadius;
    private boolean fullWarned;
    private long extraTicks, extraTicksLast;
    private final Hoppers hoppers = new Hoppers(this);

    @Override public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        for (World w : Bukkit.getWorlds()) load(w);
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::run, 40L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, () -> { for (World w : Bukkit.getWorlds()) save(w, true); }, 20L * 300, 20L * 300);
        getLogger().info("ChickenSMPFarms ready: plants grow " + multiplier + "x faster (" + total() + " plants tracked).");
    }

    @Override public void onDisable() {
        for (World w : Bukkit.getWorlds()) save(w, false);
    }

    private void loadSettings() {
        reloadConfig();
        multiplier = Math.max(1, Math.min(100, getConfig().getInt("multiplier", 20)));
        maxPlants = getConfig().getInt("max-plants", 300000);
        chunkRadius = getConfig().getInt("player-chunk-radius", 8);
        disabled = Pattern.compile(getConfig().getString("disabled-worlds", "^$"));
        tracked.clear();
        for (String s : getConfig().getStringList("plants")) {
            Material m = Material.matchMaterial(s);
            if (m != null) tracked.add(m); else getLogger().warning("Unknown plant in config: " + s);
        }
        hoppers.load();
    }

    private int total() { int n = 0; for (Plants s : plants.values()) n += s.size; return n; }

    private boolean enabled(World w) { return !disabled.matcher(w.getName()).matches(); }

    /** Base material that the config lists for a family (KELP for kelp plant etc.). */
    private boolean isTracked(Material m) {
        if (tracked.contains(m)) return true;
        return switch (m) {
            case KELP_PLANT -> tracked.contains(Material.KELP);
            case BAMBOO_SAPLING -> tracked.contains(Material.BAMBOO);
            case TWISTING_VINES_PLANT -> tracked.contains(Material.TWISTING_VINES);
            case WEEPING_VINES_PLANT -> tracked.contains(Material.WEEPING_VINES);
            case CAVE_VINES_PLANT -> tracked.contains(Material.CAVE_VINES);
            default -> false;
        };
    }

    private static Set<Material> family(Material m, List<Set<Material>> list) {
        for (Set<Material> f : list) if (f.contains(m)) return f;
        return null;
    }

    /** Registers the plant at b (column plants by their base block). */
    void track(Block b) {
        if (b == null || !isTracked(b.getType()) || !enabled(b.getWorld())) return;
        Block base = b;
        Set<Material> f = family(b.getType(), UP);
        if (f != null) { for (int i = 0; i < 64 && f.contains(base.getRelative(0, -1, 0).getType()); i++) base = base.getRelative(0, -1, 0); }
        else if ((f = family(b.getType(), DOWN)) != null) { for (int i = 0; i < 64 && f.contains(base.getRelative(0, 1, 0).getType()); i++) base = base.getRelative(0, 1, 0); }
        Plants set = plants.computeIfAbsent(b.getWorld().getUID(), k -> new Plants());
        if (set.size >= maxPlants && !set.contains(base.getBlockKey())) {
            if (!fullWarned) { fullWarned = true; getLogger().warning("max-plants reached (" + maxPlants + "), new plants are not tracked."); }
            return;
        }
        set.add(base.getBlockKey());
    }

    /** The block that should get the random tick, or null if the plant is gone. */
    private Block tip(Block base) {
        Material m = base.getType();
        if (!isTracked(m)) return null;
        Set<Material> f = family(m, UP);
        if (f != null) {
            Block t = base;
            for (int i = 0; i < 64 && f.contains(t.getRelative(0, 1, 0).getType()); i++) t = t.getRelative(0, 1, 0);
            return t;
        }
        if ((f = family(m, DOWN)) != null) {
            Block t = base;
            for (int i = 0; i < 64 && f.contains(t.getRelative(0, -1, 0).getType()); i++) t = t.getRelative(0, -1, 0);
            return t;
        }
        return base;
    }

    private static int poisson(double lambda) {
        double l = Math.exp(-lambda), p = 1;
        int k = 0;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        do { k++; p *= r.nextDouble(); } while (p > l);
        return k - 1;
    }

    /** Every second: extra random ticks for tracked plants in ticking chunks near players. */
    private void run() {
        if (multiplier <= 1) return;
        long done = 0;
        for (World w : Bukkit.getWorlds()) {
            Plants set = plants.get(w.getUID());
            if (set == null || set.size == 0 || !enabled(w)) continue;
            Integer rts = w.getGameRuleValue(GameRules.RANDOM_TICK_SPEED);
            int speed = rts == null ? 3 : rts;
            if (speed <= 0) continue;
            double lambda = (multiplier - 1) * speed * 20.0 / 4096.0;
            Set<Long> near = new HashSet<>();
            for (Player p : w.getPlayers()) {
                if (p.getGameMode() == org.bukkit.GameMode.SPECTATOR) continue;
                int cx = p.getLocation().getBlockX() >> 4, cz = p.getLocation().getBlockZ() >> 4;
                for (int dx = -chunkRadius; dx <= chunkRadius; dx++) for (int dz = -chunkRadius; dz <= chunkRadius; dz++) near.add(Chunk.getChunkKey(cx + dx, cz + dz));
            }
            if (near.isEmpty()) continue;
            List<Block> toTick = new ArrayList<>();
            for (long ck : near) {
                Set<Long> here = set.chunks.get(ck);
                if (here == null) continue;
                int cx = (int) ck, cz = (int) (ck >> 32);
                if (!w.isChunkLoaded(cx, cz)) continue;
                Chunk.LoadLevel lv = w.getChunkAt(cx, cz).getLoadLevel();
                if (lv != Chunk.LoadLevel.TICKING && lv != Chunk.LoadLevel.ENTITY_TICKING) continue;
                for (Iterator<Long> it = here.iterator(); it.hasNext(); ) {
                    long key = it.next();
                    int n = poisson(lambda);
                    if (n == 0) continue;
                    Block tip = tip(w.getBlockAt(Block.getBlockKeyX(key), Block.getBlockKeyY(key), Block.getBlockKeyZ(key)));
                    if (tip == null) { it.remove(); set.size--; continue; }
                    for (int i = 0; i < n; i++) toTick.add(tip);
                }
                if (here.isEmpty()) set.chunks.remove(ck);
            }
            for (Block b : toTick) {
                if (!b.getType().isAir() && b.getBlockData().isRandomlyTicked()) { b.randomTick(); done++; }
            }
        }
        extraTicks += done;
        extraTicksLast = done;
    }

    // ------------------------------------------------------------------ registration
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) { track(e.getBlockPlaced()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent e) {
        Block b = e.getBlock();
        Bukkit.getScheduler().runTask(this, () -> { track(b); track(b.getRelative(0, -1, 0)); track(b.getRelative(0, 1, 0)); });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent e) {
        Block src = e.getSource();
        Bukkit.getScheduler().runTask(this, () -> track(src));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFertilize(BlockFertilizeEvent e) {
        Block b = e.getBlock();
        Bukkit.getScheduler().runTask(this, () -> track(b));
    }

    @EventHandler
    public void onUnload(WorldUnloadEvent e) {
        save(e.getWorld(), false);
        plants.remove(e.getWorld().getUID());
    }

    // ------------------------------------------------------------------ storage
    private File file(World w) { return new File(new File(getDataFolder(), "plants"), w.getName() + ".dat"); }

    private void load(World w) {
        File f = file(w);
        if (!f.exists()) return;
        Plants set = new Plants();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            int n = in.readInt();
            for (int i = 0; i < n; i++) set.add(in.readLong());
        } catch (IOException ex) { getLogger().warning("Could not read " + f + ": " + ex.getMessage()); }
        plants.put(w.getUID(), set);
    }

    private void save(World w, boolean async) {
        Plants set = plants.get(w.getUID());
        if (set == null) return;
        long[] copy = set.all();
        File f = file(w);
        Runnable r = () -> {
            try {
                f.getParentFile().mkdirs();
                File tmp = new File(f.getPath() + ".tmp");
                try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))) {
                    out.writeInt(copy.length);
                    for (long k : copy) out.writeLong(k);
                }
                Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) { getLogger().warning("Could not save " + f + ": " + ex.getMessage()); }
        };
        if (async) Bukkit.getScheduler().runTaskAsynchronously(this, r); else r.run();
    }

    // ------------------------------------------------------------------ command
    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        String sub = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : "stats";
        switch (sub) {
            case "reload" -> {
                loadSettings();
                s.sendMessage(c(PRE + "Reloaded. Plants grow &#FCE300" + multiplier + "x &ffaster."));
            }
            case "scan" -> {
                if (!(s instanceof Player p)) { s.sendMessage(c(PRE + "&cOnly players can scan.")); return true; }
                int r = 24;
                if (a.length > 1) try { r = Math.max(1, Math.min(48, Integer.parseInt(a[1]))); } catch (NumberFormatException ignored) {}
                Block o = p.getLocation().getBlock();
                int before = total();
                World w = p.getWorld();
                int minY = Math.max(w.getMinHeight(), o.getY() - r), maxY = Math.min(w.getMaxHeight() - 1, o.getY() + r);
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = minY; y <= maxY; y++) {
                    Block b = w.getBlockAt(o.getX() + x, y, o.getZ() + z);
                    if (isTracked(b.getType())) track(b);
                }
                s.sendMessage(c(PRE + "Found &#FCE300" + (total() - before) + " &fnew plants (radius " + r + ")."));
            }
            default -> {
                s.sendMessage(c(PRE + "Plants grow &#FCE300" + multiplier + "x &ffaster."));
                for (World w : Bukkit.getWorlds()) {
                    Plants set = plants.get(w.getUID());
                    if (set != null && set.size > 0) s.sendMessage(c("  &7" + w.getName() + ": &#FCE300" + set.size + " &fplants" + (enabled(w) ? "" : " &c(off here)")));
                }
                s.sendMessage(c("  &7Extra growth ticks: &#FCE300" + extraTicksLast + "&7/s, &#FCE300" + extraTicks + " &7since start"));
                s.sendMessage(c("  &7Hoppers: &#FCE300" + hoppers.stats()));
            }
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        if (a.length == 1) return List.of("stats", "scan", "reload");
        return List.of();
    }
}
