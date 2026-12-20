package net.chickensmp.dungeons;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps blocks that staff build in the Delvers' Hall. The dungeon world is recreated at every start,
 * so the difference between the hall and its template is stored in lobby-edits.txt (local coords)
 * and placed again after the world was created.
 */
final class LobbyEdits {
    static final int MARGIN = 24, TOP = 24;
    private final Dungeons pl;
    private final DungeonData.Vol v;
    final File file;

    LobbyEdits(Dungeons pl, DungeonData.Vol v) {
        this.pl = pl;
        this.v = v;
        this.file = new File(pl.getDataFolder(), "lobby-edits.txt");
    }

    private BlockData template(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= v.w() || y >= v.h() || z >= v.l()) return null;
        short id = v.blocks()[x + z * v.w() + y * v.w() * v.l()];
        return id == 0 ? null : v.palette()[id];
    }

    /** Scans the hall in world w (only generated chunks) and returns "x y z data" lines. */
    List<String> scan(World w) {
        List<String> out = new ArrayList<>();
        int x1 = v.w() + MARGIN, z1 = v.l() + MARGIN, y0 = Math.max(w.getMinHeight(), Gen.BASE_Y), y1 = Math.min(w.getMaxHeight(), Gen.BASE_Y + v.h() + TOP);
        for (int cx = 0; cx <= (x1 - 1) >> 4; cx++) {
            for (int cz = (-Gen.BAND) >> 4; cz <= (-Gen.BAND + z1 - 1) >> 4; cz++) {
                if (!w.isChunkGenerated(cx, cz)) continue;
                for (int dx = 0; dx < 16; dx++) {
                    int x = (cx << 4) + dx;
                    if (x >= x1) break;
                    for (int dz = 0; dz < 16; dz++) {
                        int wz = (cz << 4) + dz, z = wz + Gen.BAND;
                        if (z < 0 || z >= z1) continue;
                        for (int y = y0; y < y1; y++) {
                            BlockData now = w.getBlockData(x, y, wz);
                            BlockData t = template(x, y - Gen.BASE_Y, z);
                            boolean same = t == null ? now.getMaterial().isAir() : now.equals(t);
                            if (!same) out.add(x + " " + (y - Gen.BASE_Y) + " " + z + " " + now.getAsString());
                        }
                    }
                }
            }
        }
        return out;
    }

    void save(World w) {
        try {
            List<String> lines = scan(w);
            File tmp = new File(file.getPath() + ".tmp");
            Files.write(tmp.toPath(), lines, StandardCharsets.UTF_8);
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            pl.getLogger().warning("Couldn't save the hall edits: " + e);
        }
    }

    int count() {
        try {
            return file.isFile() ? Files.readAllLines(file.toPath()).size() : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    /** Places the stored edits into the fresh world. */
    int apply(World w) {
        if (!file.isFile()) return 0;
        int n = 0;
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                String[] p = line.split(" ", 4);
                if (p.length < 4) continue;
                try {
                    BlockData d = Bukkit.createBlockData(p[3]);
                    w.getBlockAt(Integer.parseInt(p[0]), Integer.parseInt(p[1]) + Gen.BASE_Y, Integer.parseInt(p[2]) - Gen.BAND).setBlockData(d, false);
                    n++;
                } catch (Exception bad) {
                    pl.getLogger().warning("Bad hall edit line: " + line);
                }
            }
        } catch (IOException e) {
            pl.getLogger().warning("Couldn't read the hall edits: " + e);
        }
        return n;
    }

    /** One-time bridge: read the edits from the previous world folder (saved with save-all) before it is deleted. */
    void importFrom(File prevDir, String marker) {
        if (file.isFile() || !new File(prevDir, "region").isDirectory()) return;
        String name = prevDir.getName();
        try {
            new File(prevDir, "uid.dat").delete();
            World w = new org.bukkit.WorldCreator(name).generator(new Gen(List.of(), 0, v)).biomeProvider(new Gen.Biomes())
                .keepSpawnLoaded(net.kyori.adventure.util.TriState.FALSE).createWorld();
            if (w == null) return;
            w.setAutoSave(false);
            save(w);
            Bukkit.unloadWorld(w, false);
            pl.getLogger().info("Imported " + count() + " hall edits from the previous dungeon world.");
        } catch (Exception e) {
            pl.getLogger().warning("Couldn't import hall edits: " + e);
        }
    }
}
