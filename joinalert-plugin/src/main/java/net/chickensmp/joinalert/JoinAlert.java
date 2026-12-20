package net.chickensmp.joinalert;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Staff with chickensmp.joinalert.see get a chat line when someone is kept out by maintenance. */
public final class JoinAlert extends JavaPlugin implements Listener {
    private final Map<String, Long> last = new HashMap<>();

    @Override public void onEnable() { Bukkit.getPluginManager().registerEvents(this, this); }

    /** Maintenance API by reflection (eu.kennytv.maintenance); null if not readable. */
    private Boolean maintenanceOn() {
        try {
            Class<?> p = Class.forName("eu.kennytv.maintenance.api.MaintenanceProvider");
            Object api = p.getMethod("get").invoke(null);
            if (api == null) return null;
            return (Boolean) api.getClass().getMethod("isMaintenance").invoke(api);
        } catch (Throwable t) { return null; }
    }

    private boolean isMaintenanceKick(Component reason) {
        Boolean on = maintenanceOn();
        if (on != null) return on;
        String r = reason == null ? "" : PlainTextComponentSerializer.plainText().serialize(reason).toLowerCase();
        return r.contains("maintenance");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPre(AsyncPlayerPreLoginEvent e) {
        if (e.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        if (!isMaintenanceKick(e.kickMessage())) return;
        String name = e.getName(); UUID id = e.getUniqueId();
        Bukkit.getScheduler().runTask(this, () -> alert(name, id));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent e) {
        if (e.getResult() == PlayerLoginEvent.Result.ALLOWED) return;
        if (!isMaintenanceKick(e.kickMessage())) return;
        alert(e.getPlayer().getName(), e.getPlayer().getUniqueId());
    }

    private void alert(String name, UUID id) {
        long now = System.currentTimeMillis();
        Long prev = last.get(name.toLowerCase());
        if (prev != null && now - prev < 10_000) return; // one line per player every 10 s
        last.put(name.toLowerCase(), now);
        Component msg = Component.text("MAINTENANCE ", TextColor.color(0xFCE300)).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, true)
                .append(Component.text("» ", TextColor.color(0xAAAAAA)).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, false))
                .append(Component.text(name, TextColor.color(0xFCE300)).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, false))
                .append(Component.text(" tried to join but maintenance is on.", TextColor.color(0xFFFFFF)).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, false));
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.hasPermission("chickensmp.joinalert.see")) continue;
            p.sendMessage(msg);
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, 1.6f);
        }
        getLogger().info(name + " (" + id + ") tried to join during maintenance.");
    }
}
