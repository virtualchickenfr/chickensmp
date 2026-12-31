package net.chickensmp.worldloader;

import java.io.File;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Loads existing extra worlds early (before EconomyCore and Multiverse) so locations stored in them resolve. */
public final class WorldLoader extends JavaPlugin implements Listener {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        File container = Bukkit.getWorldContainer();
        Swap.run(this, container.toPath().toAbsolutePath().normalize());
        reloadConfig(); // the swap may have changed it
        getServer().getPluginManager().registerEvents(this, this);
        for (String name : getConfig().getStringList("worlds")) {
            if (Bukkit.getWorld(name) != null) continue;
            File folder = new File(container, name);
            if (!new File(folder, "level.dat").isFile()) {
                getLogger().warning("World folder '" + name + "' not found - skipped.");
                continue;
            }
            long t = System.currentTimeMillis();
            try {
                World w = new WorldCreator(name).createWorld(); // settings (seed, generator, flat layers) come from its level.dat
                getLogger().info(w == null ? "Could not load " + name + "." : "Loaded " + name + " early (" + (System.currentTimeMillis() - t) + " ms).");
            } catch (Exception e) {
                getLogger().warning("Could not load " + name + ": " + e);
            }
        }
    }

    /** people who logged out in the old version of a world would come back inside the rock of the new one */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) { rescue(e.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) { rescue(e.getPlayer()); }

    private void rescue(Player p) {
        ConfigurationSection c = getConfig().getConfigurationSection("arrival." + p.getWorld().getName());
        if (c == null) return;
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!p.isOnline() || !p.getWorld().getName().equals(c.getName()) || p.getLocation().getY() >= c.getDouble("below-y")) return;
            p.setFallDistance(0);
            p.teleportAsync(new Location(p.getWorld(), c.getDouble("x"), c.getDouble("y"), c.getDouble("z"), (float) c.getDouble("yaw"), (float) c.getDouble("pitch")));
        }, 2L);
    }
}
