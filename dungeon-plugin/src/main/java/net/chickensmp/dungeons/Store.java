package net.chickensmp.dungeons;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

/** Stats, cooldowns and return points (crash safety) on disk. */
final class Store {
    private final File statsFile, returnsFile, pendingFile;
    private final YamlConfiguration stats, returns, pending;

    Store(File dir) {
        dir.mkdirs();
        statsFile = new File(dir, "stats.yml");
        returnsFile = new File(dir, "returns.yml");
        stats = YamlConfiguration.loadConfiguration(statsFile);
        returns = YamlConfiguration.loadConfiguration(returnsFile);
        // old files hold Bukkit locations: one of a world that is unloaded later (hall, event) made every save fail
        for (String k : returns.getKeys(false)) if (returns.get(k) instanceof Location l) returns.set(k, l.isWorldLoaded() ? text(l) : null);
        pendingFile = new File(dir, "pending.yml");
        pending = YamlConfiguration.loadConfiguration(pendingFile);
    }

    private void save(YamlConfiguration y, File f) {
        try {
            y.save(f);
        } catch (IOException | RuntimeException e) { // never stops a run
            org.bukkit.Bukkit.getLogger().warning("[ChickenSMPDungeons] Couldn't save " + f.getName() + ": " + e);
        }
    }

    private static String text(Location l) {
        return l.getWorld().getName() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch();
    }

    // ---- boss chest items a player hasn't received yet ----
    List<ItemStack> pending(UUID u) {
        String b = pending.getString(u.toString());
        if (b == null) return List.of();
        try {
            return new ArrayList<>(List.of(ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(b))));
        } catch (Exception e) {
            org.bukkit.Bukkit.getLogger().warning("[ChickenSMPDungeons] Unreadable pending item of " + u + ": " + e);
            return List.of();
        }
    }

    void setPending(UUID u, List<ItemStack> items) {
        pending.set(u.toString(), items.isEmpty() ? null : Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items)));
        save(pending, pendingFile);
    }

    void addPending(UUID u, ItemStack it) {
        List<ItemStack> l = new ArrayList<>(pending(u));
        l.add(it);
        setPending(u, l);
    }

    // ---- return points ----
    void setReturn(UUID u, Location l) {
        returns.set(u.toString(), text(l));
        save(returns, returnsFile);
    }

    Location getReturn(UUID u) {
        String s = returns.getString(u.toString());
        if (s == null) return null;
        try {
            String[] a = s.split(";");
            org.bukkit.World w = org.bukkit.Bukkit.getWorld(a[0]);
            return w == null ? null : new Location(w, Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]), Float.parseFloat(a[4]), Float.parseFloat(a[5]));
        } catch (RuntimeException e) {
            return null;
        }
    }

    boolean hasReturn(UUID u) {
        return returns.contains(u.toString());
    }

    void clearReturn(UUID u) {
        returns.set(u.toString(), null);
        save(returns, returnsFile);
    }

    // ---- cooldowns ----
    long cooldownUntil(UUID u, String dungeon, String diff) {
        return stats.getLong(u + ".cooldown." + dungeon + "." + diff, 0);
    }

    void setCooldown(UUID u, String dungeon, String diff, long until) {
        stats.set(u + ".cooldown." + dungeon + "." + diff, until);
        save(stats, statsFile);
    }

    void resetCooldowns(UUID u) {
        stats.set(u + ".cooldown", null);
        save(stats, statsFile);
    }

    // ---- music on/off ----
    boolean music(UUID u) {
        return stats.getBoolean(u + ".music", true);
    }

    void setMusic(UUID u, boolean on) {
        stats.set(u + ".music", on ? null : false);
        save(stats, statsFile);
    }

    // ---- stats ----
    void recordClear(UUID u, String name, String dungeon, String diff, long seconds) {
        String b = u + ".";
        stats.set(b + "name", name);
        stats.set(b + "clears." + dungeon + "." + diff, stats.getInt(b + "clears." + dungeon + "." + diff) + 1);
        stats.set(b + "clears-total", stats.getInt(b + "clears-total") + 1);
        long best = stats.getLong(b + "best." + dungeon + "." + diff, Long.MAX_VALUE);
        if (seconds < best) stats.set(b + "best." + dungeon + "." + diff, seconds);
        save(stats, statsFile);
    }

    void recordRun(UUID u, String name) {
        stats.set(u + ".name", name);
        stats.set(u + ".runs", stats.getInt(u + ".runs") + 1);
        save(stats, statsFile);
    }

    int clears(UUID u) {
        return stats.getInt(u + ".clears-total");
    }

    int runs(UUID u) {
        return stats.getInt(u + ".runs");
    }

    int clears(UUID u, String dungeon, String diff) {
        return stats.getInt(u + ".clears." + dungeon + "." + diff);
    }

    long best(UUID u, String dungeon, String diff) {
        return stats.getLong(u + ".best." + dungeon + "." + diff, -1);
    }

    record Entry(String name, String diff, long seconds) {}

    /** Fastest clears of one dungeon (best per player and difficulty). */
    List<Entry> top(String dungeon, List<String> diffs) {
        List<Entry> out = new ArrayList<>();
        for (String k : stats.getKeys(false)) {
            ConfigurationSection s = stats.getConfigurationSection(k);
            if (s == null) continue;
            for (String d : diffs) {
                long t = s.getLong("best." + dungeon + "." + d, -1);
                if (t > 0) out.add(new Entry(s.getString("name", "?"), d, t));
            }
        }
        out.sort((a, b) -> {
            int c = Integer.compare(diffs.indexOf(b.diff), diffs.indexOf(a.diff));
            return c != 0 ? c : Long.compare(a.seconds, b.seconds);
        });
        return out;
    }
}
