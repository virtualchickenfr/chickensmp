package net.chickensmp.luckycatch;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.plugin.Plugin;

/**
 * Console command "luckycatch <player>": the next Tidal catch of that player is the best fish that can be caught right now.
 * Works once per command, survives a restart (plugins/PlaceholderAPI/luckycatch.txt). "luckycatch" alone lists who is waiting.
 * Only the dice of Tidal are replaced while that one catch is handled, so messages, Fishdex and stats stay normal.
 */
public final class ChickenLuckyCatch extends PlaceholderExpansion implements Listener {
    private final File file = new File("plugins/PlaceholderAPI/luckycatch.txt");
    private final Set<String> waiting = new TreeSet<>();
    private Field dice;
    private SecureRandom normal;
    private Loaded loaded;

    public ChickenLuckyCatch() {
        try {
            if (file.exists()) for (String l : Files.readAllLines(file.toPath())) if (!l.isBlank()) waiting.add(l.trim());
        } catch (IOException x) {
            log("could not read " + file + ": " + x);
        }
    }

    @Override public String getIdentifier() { return "chickenluckycatch"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("waiting") ? String.valueOf(waiting.size()) : null; }

    /** Always the last entry: no money catch, the rarest tier, the last (= most valuable) fish in it, no second fish. */
    private static final class Loaded extends SecureRandom {
        boolean used;
        @Override public double nextDouble() { used = true; return 1 - 1e-9; }
        @Override public int nextInt(int bound) { return bound - 1; }
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsole(ServerCommandEvent e) {
        if (!(e.getSender() instanceof ConsoleCommandSender)) return;
        String[] a = e.getCommand().trim().split("\\s+");
        if (!a[0].equalsIgnoreCase("luckycatch")) return;
        e.setCancelled(true);
        if (a.length > 1 && a[1].matches("[.A-Za-z0-9_]{2,20}")) {
            waiting.add(a[1].toLowerCase(Locale.ROOT));
            save();
        }
        log("waiting: " + waiting);
    }

    // Tidal listens at HIGH
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void before(PlayerFishEvent e) {
        restore();
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH || !waiting.contains(e.getPlayer().getName().toLowerCase(Locale.ROOT))) return;
        Plugin tidal = Bukkit.getPluginManager().getPlugin("Tidal");
        if (tidal == null || !tidal.isEnabled()) return;
        try {
            dice = tidal.getClass().getDeclaredField("random");
            dice.setAccessible(true);
            normal = (SecureRandom) dice.get(tidal);
            loaded = new Loaded();
            dice.set(tidal, loaded);
        } catch (ReflectiveOperationException | RuntimeException x) {
            log("failed: " + x);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void after(PlayerFishEvent e) {
        boolean used = loaded != null && loaded.used;
        restore();
        if (!used) return;
        waiting.remove(e.getPlayer().getName().toLowerCase(Locale.ROOT));
        save();
        log(e.getPlayer().getName() + " got the lucky catch, waiting: " + waiting);
    }

    private void restore() {
        if (loaded == null) return;
        loaded = null;
        try {
            Plugin tidal = Bukkit.getPluginManager().getPlugin("Tidal");
            if (tidal != null) dice.set(tidal, normal);
        } catch (ReflectiveOperationException | RuntimeException x) {
            log("could not restore: " + x);
        }
    }

    private void save() {
        try {
            Files.write(file.toPath(), waiting);
        } catch (IOException x) {
            log("could not write " + file + ": " + x);
        }
    }

    private static void log(String s) {
        Bukkit.getLogger().info("[ChickenLuckyCatch] " + s);
    }
}
