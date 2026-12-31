package net.chickensmp.worldloader;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Replaces a world by a prepared one during a start, before any other plugin (EconomyCore, Multiverse, Boards ...) has looked at it.
 * Runs once if plugins/ChickenSMPWorldLoader/swap.yml exists; the file is renamed afterwards. Everything is checked first; if a step
 * fails, all earlier steps are undone and the server starts with the old world.
 */
final class Swap {
    private Swap() { }

    static void run(WorldLoader pl, Path root) {
        Path f = pl.getDataFolder().toPath().resolve("swap.yml");
        if (!Files.isRegularFile(f)) return;
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"));
        List<Undo> undo = new ArrayList<>();
        String end = "done";
        try {
            YamlConfiguration c = new YamlConfiguration();
            c.load(f.toFile());
            String world = need(c, "world"), with = need(c, "with");
            Path old = root.resolve(world), neu = root.resolve(with), keep = root.resolve(world + "-alt-" + stamp);
            if (!Files.isRegularFile(neu.resolve("level.dat")) || !Files.isDirectory(neu.resolve("region"))) throw new IOException("new world '" + with + "' is not complete");
            if (!Files.isDirectory(old) || Files.exists(keep)) throw new IOException("old world '" + world + "' missing");
            // new texts of all files first, so a wrong pattern stops everything before anything was touched
            Map<Path, String> files = new LinkedHashMap<>();
            for (Map<?, ?> m : c.getMapList("replace")) {
                Path p = root.resolve(String.valueOf(m.get("file")));
                String t = files.containsKey(p) ? files.get(p) : Files.readString(p, StandardCharsets.UTF_8), from = String.valueOf(m.get("from"));
                int at = t.indexOf(from);
                if (at < 0 || t.indexOf(from, at + 1) >= 0) throw new IOException("text is not there exactly once in " + p + ": " + from);
                files.put(p, t.replace(from, String.valueOf(m.get("to"))));
            }
            if (Files.isRegularFile(old.resolve("uid.dat"))) Files.copy(old.resolve("uid.dat"), neu.resolve("uid.dat"), StandardCopyOption.REPLACE_EXISTING); // same id = same world for player files and Multiverse
            Files.move(old, keep);
            undo.add(() -> Files.move(keep, old));
            Files.move(neu, old);
            undo.add(() -> Files.move(old, neu));
            for (Map.Entry<Path, String> e : files.entrySet()) {
                Path bak = e.getKey().resolveSibling(e.getKey().getFileName() + ".bak-" + stamp);
                Files.copy(e.getKey(), bak);
                undo.add(() -> Files.copy(bak, e.getKey(), StandardCopyOption.REPLACE_EXISTING));
                Files.writeString(e.getKey(), e.getValue(), StandardCharsets.UTF_8);
            }
            if (c.isString("sqlite.file")) sql(root.resolve(c.getString("sqlite.file")), c.getStringList("sqlite.updates"));
            pl.getLogger().info("World '" + world + "' was replaced by '" + with + "'. The old one is kept as " + keep.getFileName() + ".");
        } catch (Exception e) {
            end = "failed";
            pl.getLogger().severe("World not replaced, everything stays as it was: " + e);
            for (int i = undo.size() - 1; i >= 0; i--) try { undo.get(i).run(); } catch (Exception x) { pl.getLogger().severe("Could not undo a step: " + x); }
        }
        try { Files.move(f, f.resolveSibling("swap-" + end + "-" + stamp + ".yml")); } catch (IOException e) { pl.getLogger().severe("Could not rename swap.yml: " + e); }
    }

    private static String need(YamlConfiguration c, String key) throws IOException {
        String s = c.getString(key, "");
        if (!s.matches("[A-Za-z0-9_-]+")) throw new IOException("'" + key + "' is missing or not a plain folder name");
        return s;
    }

    /** every statement has to change exactly one row, otherwise nothing is saved */
    private static void sql(Path db, List<String> updates) throws Exception {
        if (!Files.isRegularFile(db)) throw new IOException(db + " not found");
        Class.forName("org.sqlite.JDBC");
        try (Connection k = DriverManager.getConnection("jdbc:sqlite:" + db.toAbsolutePath()); Statement s = k.createStatement()) {
            k.setAutoCommit(false);
            for (String u : updates) {
                int n = s.executeUpdate(u);
                if (n != 1) { k.rollback(); throw new IOException(n + " rows instead of 1: " + u); }
            }
            k.commit();
        }
    }

    private interface Undo { void run() throws Exception; }
}
