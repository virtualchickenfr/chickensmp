package net.chickensmp.spawn2;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import javax.sql.DataSource;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

/**
 * One-time helper for the new spawn (world Spawn2), loaded with /papi reload: %spawn2setup_crates% writes the six crate
 * positions into the database of the Crates plugin, through the plugin's own connection. Crates reads them at the next restart.
 */
public final class ChickenSpawn2Setup extends PlaceholderExpansion {
    private static final Object[][] CRATES = {{58, 68, 50, "basic"}, {58, 68, 54, "plus"}, {58, 68, 58, "core"}, {58, 68, 62, "supreme"}, {58, 68, 66, "crimson"}, {58, 68, 70, "cherry"}};

    @Override public String getIdentifier() { return "spawn2setup"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }

    @Override
    public String onRequest(OfflinePlayer p, String params) {
        if (p != null || !params.equals("crates")) return null; // console only
        try {
            DataSource ds = find(Bukkit.getPluginManager().getPlugin("Crates"));
            if (ds == null) return "no database found";
            try (Connection c = ds.getConnection()) {
                int n = 0;
                for (Object[] b : CRATES) {
                    try (PreparedStatement q = c.prepareStatement("SELECT 1 FROM crate_bindings WHERE world='Spawn2' AND x=? AND y=? AND z=?")) {
                        for (int i = 0; i < 3; i++) q.setInt(i + 1, (Integer) b[i]);
                        try (ResultSet r = q.executeQuery()) { if (r.next()) continue; }
                    }
                    try (PreparedStatement q = c.prepareStatement("INSERT INTO crate_bindings (world, x, y, z, crate_name) VALUES ('Spawn2', ?, ?, ?, ?)")) {
                        for (int i = 0; i < 3; i++) q.setInt(i + 1, (Integer) b[i]);
                        q.setString(4, (String) b[3]);
                        n += q.executeUpdate();
                    }
                }
                try (PreparedStatement q = c.prepareStatement("SELECT world, COUNT(*) FROM crate_bindings GROUP BY world"); ResultSet r = q.executeQuery()) {
                    StringBuilder s = new StringBuilder(n + " added;");
                    while (r.next()) s.append(' ').append(r.getString(1)).append('=').append(r.getInt(2));
                    return s.toString();
                }
            }
        } catch (Throwable t) { return "failed: " + t; }
    }

    /** the plugin's own connection pool: walk through its objects until a DataSource shows up */
    private static DataSource find(Plugin plugin) throws IllegalAccessException {
        if (plugin == null) return null;
        ClassLoader own = plugin.getClass().getClassLoader();
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Object> todo = new ArrayDeque<>();
        todo.add(plugin);
        while (!todo.isEmpty() && seen.size() < 5000) {
            Object o = todo.poll();
            if (!seen.add(o)) continue;
            for (Class<?> k = o.getClass(); k != null && k.getClassLoader() == own; k = k.getSuperclass())
                for (Field f : k.getDeclaredFields()) {
                    if (f.getType().isPrimitive() || Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object v = f.get(o);
                    if (v instanceof DataSource d) return d;
                    if (v != null && v.getClass().getClassLoader() == own) todo.add(v);
                }
        }
        return null;
    }
}
