package net.chickensmp.acplus;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * The End is closed: portals, commands, plugin teleports (RTP) into the locked worlds are cancelled.
 * Players who are still there (join / world change) are sent to the safe spot. Bypass: chickensmp.acplus.end.bypass (op).
 */
final class EndLock implements Listener {
    static final String BYPASS = "chickensmp.acplus.end.bypass";
    private final SusPlugin pl;

    EndLock(SusPlugin pl) {
        this.pl = pl;
    }

    private boolean on() {
        return pl.getConfig().getBoolean("end-lock.enabled", true);
    }

    private boolean locked(World w) {
        if (w == null || !on()) return false;
        List<String> ws = pl.getConfig().getStringList("end-lock.worlds");
        if (ws.isEmpty()) return w.getEnvironment() == World.Environment.THE_END;
        for (String s : ws) if (s.equalsIgnoreCase(w.getName())) return true;
        return false;
    }

    private void deny(Player p) {
        String m = pl.getConfig().getString("end-lock.message", "<color:#A303F9><bold>END</bold></color> <gray>»</gray> <white>The End is <color:#FC0000>closed</color>.</white>");
        Component c = MiniMessage.miniMessage().deserialize(m);
        p.sendMessage(c);
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.6f);
    }

    private Location safe() {
        String w = pl.getConfig().getString("end-lock.send-to-world", "Spawn1");
        World sw = Bukkit.getWorld(w);
        if (sw == null) sw = Bukkit.getWorlds().get(0);
        return sw.getSpawnLocation().add(0.5, 0, 0.5);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (e.getPlayer().hasPermission(BYPASS)) return;
        if (e.getTo() != null && locked(e.getTo().getWorld()) || e.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL && !locked(e.getFrom().getWorld())) {
            e.setCancelled(true);
            deny(e.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        Location to = e.getTo();
        if (to == null || !locked(to.getWorld()) || locked(e.getFrom().getWorld())) return;
        if (e.getPlayer().hasPermission(BYPASS)) return;
        e.setCancelled(true);
        deny(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityPortal(EntityPortalEvent e) {
        if (e.getTo() != null && locked(e.getTo().getWorld()) && !locked(e.getFrom().getWorld())) e.setCancelled(true);
    }

    private void kick(Player p) {
        if (!locked(p.getWorld()) || p.hasPermission(BYPASS)) return;
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline() || !locked(p.getWorld())) return;
            p.teleportAsync(safe(), PlayerTeleportEvent.TeleportCause.PLUGIN);
            deny(p);
        }, 5L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        kick(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        kick(e.getPlayer());
    }
}
