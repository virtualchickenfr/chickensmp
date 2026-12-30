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
import org.bukkit.plugin.Plugin;

/**
 * Players who logged out at the old spawn (world Spawn1) come back at the new one (Spawn2). A PlaceholderAPI expansion, so it can be
 * loaded without a restart. Also covers cracked players (they come out of the login limbo) and people who are put back into Spawn1 by
 * an event, duel or dungeon that they had started from there. Going to Spawn1 on purpose still works.
 * %chickenoldspawn_moved% = players moved since it was loaded.
 */
public final class ChickenOldSpawn extends PlaceholderExpansion implements Listener, Taskable {
    private static final String OLD = "Spawn1", NEW = "Spawn2";
    private long moved;

    @Override public String getIdentifier() { return "chickenoldspawn"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("moved") ? String.valueOf(moved) : null; }

    /** loaded while the server is running: the players who are standing there right now */
    @Override public void start() { for (Player p : Bukkit.getOnlinePlayers()) later(p, 1L); }
    @Override public void stop() { }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) { later(e.getPlayer(), 3L); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        String from = e.getFrom().getName();
        if (from.startsWith("chickenauth_") || from.startsWith("chickensmp_") || from.equals("event_lobby")) later(e.getPlayer(), 1L);
    }

    private void later(Player p, long ticks) {
        Plugin host = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (host == null || !p.getWorld().getName().equals(OLD)) return;
        Bukkit.getScheduler().runTaskLater(host, () -> {
            World w = Bukkit.getWorld(NEW);
            if (w == null || !p.isOnline() || p.isDead() || !p.getWorld().getName().equals(OLD)) return;
            p.leaveVehicle();
            p.setFallDistance(0);
            // same place as /spawn (plugins/ChickenSMPSpawn/data.yml)
            p.teleportAsync(new Location(w, 0.5, 65, 14.5, 0f, 0f), PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(ok -> { if (ok) moved++; });
        }, ticks);
    }
}
