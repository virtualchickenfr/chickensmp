import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.command.*;
import org.bukkit.generator.*;
import org.bukkit.plugin.java.JavaPlugin;
public class Scan extends JavaPlugin {
    public void onEnable() { Bukkit.getScheduler().runTaskLater(this, this::go, 40); }
    void go() {
        long seed = 20261223L; int R = 52;
        World w = new WorldCreator("scan").seed(seed).generateStructures(false).createWorld(); w.setAutoSave(false);
        BiomeProvider bp = w.vanillaBiomeProvider(); Map<String, Integer> found = new TreeMap<>();
        String[] want = {"cherry_grove","desert","ice_spikes","flower_forest","snowy_plains"};
        Set<String> ws = new HashSet<>(Arrays.asList(want)); Random r = new Random(7);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
        long t0 = System.currentTimeMillis(); while (System.currentTimeMillis() - t0 < 400) {
            int x = (r.nextInt(3000) - 1500) * 16 + 8, z = (r.nextInt(3000) - 1500) * 16 + 8; String b = bp.getBiome(w, x, 90, z).getKey().getKey();
            if (!ws.contains(b) || found.getOrDefault(b, 0) >= 3) continue;
            int same = 0, n = 0; for (int dx = -R; dx <= R; dx += 13) for (int dz = -R; dz <= R; dz += 13) if (dx*dx+dz*dz <= R*R) { n++; if (bp.getBiome(w, x+dx, 90, z+dz).getKey().getKey().equals(b)) same++; }
            if (same < n * .88) continue;
            int lo = 999, hi = -999, water = 0, k = 0; // rough heights from a few chunks
            for (int dx = -48; dx <= 48; dx += 24) for (int dz = -48; dz <= 48; dz += 24) { if (dx*dx+dz*dz > 2600) continue; int y = w.getHighestBlockYAt(x+dx, z+dz, HeightMap.OCEAN_FLOOR); lo = Math.min(lo, y); hi = Math.max(hi, y); k++; if (w.getBlockAt(x+dx, w.getHighestBlockYAt(x+dx, z+dz, HeightMap.WORLD_SURFACE), z+dz).isLiquid()) water++; }
            if (hi - lo > (b.contains("cherry") || b.contains("windswept") ? 36 : 18) || lo < 62 || water > 0) continue;
            found.merge(b, 1, Integer::sum); getLogger().info("FOUND " + b + " " + x + " " + z + " y " + lo + ".." + hi);
        }
        }, 1, 1);
        getLogger().info("SCAN DONE");
    }
}
