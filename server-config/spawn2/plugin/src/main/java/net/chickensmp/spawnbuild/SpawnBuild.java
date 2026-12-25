package net.chickensmp.spawnbuild;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.*;
import org.bukkit.generator.*;
import org.bukkit.plugin.java.JavaPlugin;

/** Creates the world "Spawn2" from plugins/SpawnBuild/spawn2.vol.gz (made by server-config/spawn2/gen.py). Only needed once, the finished world is a normal one. */
public final class SpawnBuild extends JavaPlugin {
    static int W, H, L, OY = -22;
    static short[] vol;
    static BlockData[] pal;

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String world, String id) {
        load();
        return new Gen();
    }

    void load() {
        if (vol != null) return;
        File f = new File(getDataFolder(), "spawn2.vol.gz");
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new FileInputStream(f)), 1 << 20))) {
            W = in.readInt(); H = in.readInt(); L = in.readInt();
            pal = new BlockData[in.readInt()];
            for (int i = 0; i < pal.length; i++) {
                String s = in.readUTF();
                try { pal[i] = Bukkit.createBlockData(s); } catch (IllegalArgumentException e) { getLogger().warning("Unknown block " + s + ": " + e.getMessage()); pal[i] = Material.AIR.createBlockData(); }
            }
            byte[] b = in.readNBytes(W * H * L * 2);
            vol = new short[W * H * L];
            for (int i = 0; i < vol.length; i++) vol[i] = (short) ((b[2 * i] & 255) << 8 | b[2 * i + 1] & 255);
            getLogger().info("Loaded " + W + "x" + H + "x" + L + ", " + pal.length + " block types");
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        load();
        World w = new WorldCreator("Spawn2").generator(new Gen()).type(WorldType.FLAT).generatorSettings("{\"layers\":[],\"biome\":\"minecraft:birch_forest\",\"structure_overrides\":[]}").generateStructures(false).createWorld();
        w.setSpawnLocation(new Location(w, .5, 65, 14.5, 180, 0));
        w.setGameRule(GameRule.DO_MOB_SPAWNING, false); w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false); w.setGameRule(GameRule.DO_WEATHER_CYCLE, false); w.setGameRule(GameRule.RANDOM_TICK_SPEED, 0);
        int n = 0;
        if (a.length > 0 && a[0].equals("all")) { int r = W / 32 + 1; for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) { w.getChunkAt(x, z); n++; } w.save(); }
        s.sendMessage("Spawn2 ready, " + n + " chunks made.");
        return true;
    }

    static final class Gen extends ChunkGenerator {
        @Override public void generateNoise(WorldInfo i, Random r, int cx, int cz, ChunkData d) {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int X = cx * 16 + x + W / 2, Z = cz * 16 + z + L / 2;
                if (X < 0 || X >= W || Z < 0 || Z >= L) continue;
                for (int y = 0; y < H; y++) { int v = vol[(X * H + y) * L + Z] & 0xffff; if (v != 0) d.setBlock(x, y + OY, z, pal[v]); }
            }
        }
        @Override public BiomeProvider getDefaultBiomeProvider(WorldInfo i) {
            return new BiomeProvider() {
                @Override public Biome getBiome(WorldInfo w, int x, int y, int z) { return Biome.BIRCH_FOREST; }
                @Override public List<Biome> getBiomes(WorldInfo w) { return List.of(Biome.BIRCH_FOREST); }
            };
        }
        @Override public Location getFixedSpawnLocation(World w, Random r) { return new Location(w, .5, 65, 14.5, 180, 0); }
    }
}
