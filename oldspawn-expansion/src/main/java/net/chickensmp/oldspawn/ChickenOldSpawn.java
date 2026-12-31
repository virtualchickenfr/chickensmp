package net.chickensmp.oldspawn;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

/**
 * Players who logged out at the old spawn (world Spawn1) come back at the new one (Spawn2). A PlaceholderAPI expansion, so it can be
 * loaded without a restart. Also covers cracked players (they come out of the login limbo) and people who are put back into Spawn1 by
 * an event, duel or dungeon that they had started from there. Going to Spawn1 on purpose still works.
 * Since 2026-12-30 19:05 the world Spawn1 does not exist any more (deleted by the owner). The game then puts people who logged out there at
 * the same coordinates of the overworld, deep underground. They are recognised by the world name in their player file.
 * %chickenoldspawn_moved% = players moved since it was loaded.
 */
public final class ChickenOldSpawn extends PlaceholderExpansion implements Listener, Taskable {
    private static final String OLD = "Spawn1", NEW = "Spawn2";
    private long moved;
    /** joined with a player file that still says Spawn1, not moved yet */
    private final Set<UUID> lost = new HashSet<>();

    @Override public String getIdentifier() { return "chickenoldspawn"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.1.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("moved") ? String.valueOf(moved) : null; }

    /** loaded while the server is running: the players who are standing there right now */
    @Override public void start() { for (Player p : Bukkit.getOnlinePlayers()) later(p, 1L); }
    @Override public void stop() { }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (Bukkit.getWorld(OLD) == null && OLD.equalsIgnoreCase(savedWorld(p.getUniqueId()))) lost.add(p.getUniqueId());
        later(p, 3L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { lost.remove(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        String from = e.getFrom().getName();
        if (from.startsWith("chickenauth_") || from.startsWith("chickensmp_") || from.equals("event_lobby")) later(e.getPlayer(), 1L);
    }

    /** name of the world in the player file ("minecraft:spawn1" -> "spawn1"), null if there is none; still the old file while joining */
    private static String savedWorld(UUID id) {
        Path f = Bukkit.getWorlds().get(0).getWorldFolder().toPath().resolve("playerdata").resolve(id + ".dat");
        if (!Files.isRegularFile(f)) return null;
        try (InputStream in = new GZIPInputStream(Files.newInputStream(f))) {
            byte[] b = in.readAllBytes(), key = "\u0008\u0000\u0009Dimension".getBytes(StandardCharsets.ISO_8859_1); // string tag "Dimension"
            for (int i = 0; i + key.length + 2 < b.length; i++) {
                if (b[i] != 8 || !Arrays.equals(b, i, i + key.length, key, 0, key.length)) continue;
                int at = i + key.length, n = (b[at] & 255) << 8 | b[at + 1] & 255;
                String s = new String(b, at + 2, Math.min(n, b.length - at - 2), StandardCharsets.UTF_8);
                return s.substring(s.indexOf(':') + 1);
            }
        } catch (IOException e) { return null; }
        return null;
    }

    /** at the old spawn, or at its coordinates in the overworld because the old spawn is gone */
    private boolean wrong(Player p) {
        Location l = p.getLocation();
        if (l.getWorld().getName().equals(OLD)) return true;
        return lost.contains(p.getUniqueId()) && l.getWorld().equals(Bukkit.getWorlds().get(0))
                && l.getX() > -290 && l.getX() < -60 && l.getZ() > 310 && l.getZ() < 540;
    }

    private void later(Player p, long ticks) {
        Plugin host = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (host == null || !wrong(p)) return;
        Bukkit.getScheduler().runTaskLater(host, () -> {
            World w = Bukkit.getWorld(NEW);
            if (w == null || !p.isOnline() || p.isDead() || !wrong(p)) return;
            lost.remove(p.getUniqueId());
            p.leaveVehicle();
            p.setFallDistance(0);
            // same place as /spawn (plugins/ChickenSMPSpawn/data.yml)
            p.teleportAsync(new Location(w, 0.5, 65, 14.5, 0f, 0f), PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(ok -> { if (ok) moved++; });
        }, ticks);
    }
}
