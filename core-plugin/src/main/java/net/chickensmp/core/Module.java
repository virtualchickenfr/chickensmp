package net.chickensmp.core;

import io.papermc.paper.plugin.configuration.PluginMeta;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginBase;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginLoader;

/**
 * Takes the place of JavaPlugin for a plugin that lives inside the core. Everything players or data could notice stays:
 * name (item keys, command prefix, log), data folder, config, commands and permissions of the old plugin.
 */
public abstract class Module extends PluginBase {
    /** Set right before the constructor runs, because fields of a plugin may already use it. */
    static PluginDescriptionFile next;

    private final PluginDescriptionFile info = next;
    private final File folder = new File(Core.get().getDataFolder().getParentFile(), info.getName());
    private final File configFile = new File(folder, "config.yml");
    private final Logger log = Logger.getLogger(info.getPrefix() != null ? info.getPrefix() : info.getName());
    private FileConfiguration config;
    private boolean enabled, naggable = true;

    void on() {
        enabled = true;
        onEnable();
    }

    void off() {
        if (!enabled) return;
        enabled = false;
        onDisable();
    }

    // ---- what JavaPlugin offers ----

    @Override public final File getDataFolder() { return folder; }
    @Override public final PluginDescriptionFile getDescription() { return info; }
    @Override public final PluginMeta getPluginMeta() { return info; }
    @Override public final Server getServer() { return Bukkit.getServer(); }
    @Override public final boolean isEnabled() { return enabled; }
    @Override public Logger getLogger() { return log; }
    @Override public final boolean isNaggable() { return naggable; }
    @Override public final void setNaggable(boolean b) { naggable = b; }
    @Override public final PluginLoader getPluginLoader() { return Core.get().getPluginLoader(); }
    @Override public final LifecycleEventManager<Plugin> getLifecycleManager() { return Core.get().getLifecycleManager(); }
    protected final ClassLoader getClassLoader() { return getClass().getClassLoader(); }
    protected File getFile() { return Core.get().jar(); }

    @Override public void onLoad() { }
    @Override public void onEnable() { }
    @Override public void onDisable() { }
    @Override public ChunkGenerator getDefaultWorldGenerator(String world, String id) { return null; }
    @Override public BiomeProvider getDefaultBiomeProvider(String world, String id) { return null; }
    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) { return false; }
    @Override public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) { return null; }

    @Override
    public InputStream getResource(String name) {
        if (name == null) throw new IllegalArgumentException("Filename cannot be null");
        return getClassLoader().getResourceAsStream("modules/" + info.getName() + "/" + name);
    }

    protected final Reader getTextResource(String name) {
        InputStream in = getResource(name);
        return in == null ? null : new InputStreamReader(in, StandardCharsets.UTF_8);
    }

    @Override
    public void saveResource(String name, boolean replace) {
        if (name == null || name.isEmpty()) throw new IllegalArgumentException("ResourcePath cannot be null or empty");
        name = name.replace('\\', '/');
        try (InputStream in = getResource(name)) {
            if (in == null) throw new IllegalArgumentException("The embedded resource '" + name + "' cannot be found in " + info.getName());
            File f = new File(folder, name);
            f.getParentFile().mkdirs();
            if (f.exists() && !replace) log.warning("Could not save " + f.getName() + " to " + f + " because " + f.getName() + " already exists.");
            else Files.write(f.toPath(), in.readAllBytes());
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not save " + name, e);
        }
    }

    @Override
    public FileConfiguration getConfig() {
        if (config == null) reloadConfig();
        return config;
    }

    @Override
    public void reloadConfig() {
        config = YamlConfiguration.loadConfiguration(configFile);
        Reader def = getTextResource("config.yml");
        if (def != null) config.setDefaults(YamlConfiguration.loadConfiguration(def));
    }

    @Override
    public void saveConfig() {
        try {
            getConfig().save(configFile);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Could not save config to " + configFile, e);
        }
    }

    @Override public void saveDefaultConfig() { if (!configFile.exists()) saveResource("config.yml", false); }

    public PluginCommand getCommand(String name) {
        String n = name.toLowerCase(Locale.ENGLISH);
        PluginCommand c = Bukkit.getPluginCommand(n);
        if (c == null || c.getPlugin() != this) c = Bukkit.getPluginCommand(info.getName().toLowerCase(Locale.ENGLISH) + ":" + n);
        return c != null && c.getPlugin() == this ? c : null;
    }

    @Override public String toString() { return info.getFullName(); }
}
