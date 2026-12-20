package net.chickensmp.dungeons;

import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

/**
 * Generator of the dungeon world. Dungeon type t lives in the z band [t*BAND, t*BAND + l),
 * instance slot s at x = s*SLOT. Every slot is a fresh copy of the layout; everything
 * else is void. Chunks are generated on demand (async on Paper's worker threads).
 */
final class Gen extends ChunkGenerator {
    static final int SLOT = 512;
    static final int BAND = 1024;
    static final int BASE_Y = 0;

    private final List<DungeonData> types;
    private final int slots;
    private final DungeonData.Vol lobby;

    Gen(List<DungeonData> types, int slots, DungeonData.Vol lobby) {
        this.types = types;
        this.slots = slots;
        this.lobby = lobby;
    }

    /** The lobby sits in the z band [-BAND, -BAND + l) at x 0. */
    static Location lobbyOrigin(World w) {
        return new Location(w, 0, BASE_Y, -BAND);
    }

    static Location origin(World w, DungeonData d, int slot) {
        return new Location(w, slot * SLOT, BASE_Y, d.index * BAND);
    }

    @Override
    public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData data) {
        int bx = cx << 4, bz = cz << 4;
        if (lobby != null && bx >= 0 && bz < 0 && bz >= -BAND) {
            fill(info, data, lobby.w(), lobby.h(), lobby.l(), lobby.blocks(), lobby.palette(), bx, bz + BAND);
            return;
        }
        if (bx < 0 || bz < 0) return;
        int t = bz / BAND;
        if (t >= types.size()) return;
        int slot = bx / SLOT;
        if (slot >= slots) return;
        DungeonData d = types.get(t);
        int lx0 = bx - slot * SLOT, lz0 = bz - t * BAND;
        if (lx0 >= d.w || lz0 >= d.l) return;
        int minY = Math.max(info.getMinHeight(), BASE_Y), maxY = Math.min(info.getMaxHeight(), BASE_Y + d.h);
        for (int x = 0; x < 16; x++) {
            int lx = lx0 + x;
            if (lx >= d.w) break;
            for (int z = 0; z < 16; z++) {
                int lz = lz0 + z;
                if (lz >= d.l) break;
                for (int y = minY; y < maxY; y++) {
                    short id = d.blocks[d.idx(lx, y - BASE_Y, lz)];
                    if (id == 0) continue;
                    BlockData b = d.palette[id];
                    data.setBlock(x, y, z, b);
                }
            }
        }
    }

    private static void fill(WorldInfo info, ChunkData data, int w, int h, int l, short[] blocks, BlockData[] pal, int lx0, int lz0) {
        if (lx0 >= w || lz0 >= l) return;
        int minY = Math.max(info.getMinHeight(), BASE_Y), maxY = Math.min(info.getMaxHeight(), BASE_Y + h);
        for (int x = 0; x < 16 && lx0 + x < w; x++) {
            for (int z = 0; z < 16 && lz0 + z < l; z++) {
                for (int y = minY; y < maxY; y++) {
                    short id = blocks[(lx0 + x) + (lz0 + z) * w + (y - BASE_Y) * w * l];
                    if (id != 0) data.setBlock(x, y, z, pal[id]);
                }
            }
        }
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return false; }
    @Override public boolean shouldGenerateStructures() { return false; }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, -4000.5, 200, -4000.5);
    }

    static final class Biomes extends BiomeProvider {
        @Override public Biome getBiome(WorldInfo info, int x, int y, int z) { return Biome.THE_VOID; }
        @Override public List<Biome> getBiomes(WorldInfo info) { return List.of(Biome.THE_VOID); }
    }
}
