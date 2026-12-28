package net.chickensmp.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommandYamlParser;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.java.JavaPlugin;

/** The small ChickenSMP plugins in one jar. A module that fails is switched off alone, all others keep running. */
public final class Core extends JavaPlugin implements Listener {
    private static Core core;
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Map<String, String> state = new LinkedHashMap<>();
    private Map<String, Plugin> lookup;

    static Core get() { return core; }
    File jar() { return getFile(); }

    private List<String> lines(String file) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(getResource(file), StandardCharsets.UTF_8))) {
            return r.lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
        } catch (Exception e) {
            throw new IllegalStateException(file, e);
        }
    }

    @Override
    public void onLoad() {
        core = this;
        saveDefaultConfig();
        for (String name : lines("modules.txt")) {
            if (getConfig().getStringList("disabled-modules").contains(name)) {
                state.put(name, "switched off in the config");
                continue;
            }
            if (new File(getDataFolder().getParentFile(), "").list((d, f) -> f.matches(java.util.regex.Pattern.quote(name) + "(-[0-9][^/]*)?\\.jar")).length > 0) {
                state.put(name, "the old jar is still in the plugins folder");
                getLogger().warning(name + ": the old jar is still in the plugins folder, the module stays off.");
                continue;
            }
            try (InputStream in = getResource("modules/" + name + "/plugin.yml")) {
                PluginDescriptionFile info = new PluginDescriptionFile(in);
                Module.next = info;
                Module m = (Module) Class.forName(info.getMain(), true, getClassLoader()).getDeclaredConstructor().newInstance();
                m.onLoad();
                modules.put(name, m);
            } catch (Throwable t) {
                failed(name, t);
            }
        }
    }

    private void failed(String name, Throwable t) {
        state.put(name, "error: " + t);
        getLogger().log(Level.SEVERE, "Module " + name + " doesn't work and stays off, the others keep running.", t);
    }

    @Override
    public void onEnable() {
        findLookup();
        getServer().getPluginManager().registerEvents(this, this);
        for (Map.Entry<String, Module> en : new LinkedHashMap<>(modules).entrySet()) {
            Module m = en.getValue();
            PluginDescriptionFile info = m.getDescription();
            if (getServer().getPluginManager().getPlugin(en.getKey()) != null) {
                state.put(en.getKey(), "the old jar is still in the plugins folder");
                getLogger().warning(en.getKey() + ": the old jar is still in the plugins folder, the module stays off.");
                modules.remove(en.getKey());
                continue;
            }
            String missing = null;
            for (String d : info.getDepend()) if (!modules.containsKey(d) && !getServer().getPluginManager().isPluginEnabled(d)) missing = d;
            if (missing != null) {
                state.put(en.getKey(), missing + " is missing");
                getLogger().warning(en.getKey() + ": " + missing + " is missing, the module stays off.");
                modules.remove(en.getKey());
                continue;
            }
            try {
                for (Permission p : info.getPermissions()) if (getServer().getPluginManager().getPermission(p.getName()) == null) getServer().getPluginManager().addPermission(p);
                getServer().getCommandMap().registerAll(info.getName(), PluginCommandYamlParser.parse(m));
                if (lookup != null) lookup.put(en.getKey().toLowerCase(Locale.ENGLISH), m);
                m.on();
                state.put(en.getKey(), "on");
            } catch (Throwable t) {
                failed(en.getKey(), t);
                close(m);
                modules.remove(en.getKey());
            }
        }
        getLogger().info(modules.size() + " of " + state.size() + " modules are on.");
    }

    /** Other plugins ask for the old plugins by name (Bukkit.getPluginManager().getPlugin) and get the module. */
    @SuppressWarnings("unchecked")
    private void findLookup() {
        try {
            Object o = getServer().getPluginManager();
            for (String f : new String[] {"paperPluginManager", "instanceManager", "lookupNames"}) {
                Field x = o.getClass().getDeclaredField(f);
                x.setAccessible(true);
                o = x.get(o);
            }
            lookup = (Map<String, Plugin>) o;
        } catch (ReflectiveOperationException | ClassCastException e) {
            getLogger().log(Level.SEVERE, "Other plugins can't find the modules by name", e);
        }
    }

    /** Which plugin a command belongs to depended on the order of the old plugins. This puts it back to exactly that. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoaded(ServerLoadEvent e) {
        Map<String, Command> known = getServer().getCommandMap().getKnownCommands();
        for (String l : lines("commands.txt")) { // label owner command
            String[] a = l.split(" ");
            Command want = known.get(a[1].toLowerCase(Locale.ENGLISH) + ":" + a[2]);
            Command now = known.get(a[0]);
            if (want == null || now == want) continue;
            if (!modules.containsKey(a[1]) && !(now instanceof PluginIdentifiableCommand c && c.getPlugin() instanceof Module)) continue; // not our business
            known.put(a[0], want);
            getLogger().info("/" + a[0] + " belongs to " + a[1] + " again.");
        }
        sortListeners();
    }

    /** Listeners with the same priority run in the order in which the plugins started. order.txt is the order from before the core. */
    private void sortListeners() {
        List<String> order = lines("order.txt");
        int changed = 0;
        for (HandlerList h : HandlerList.getHandlerLists()) {
            List<RegisteredListener> now = List.of(h.getRegisteredListeners());
            Map<RegisteredListener, Integer> rank = new IdentityHashMap<>();
            EventPriority slot = null;
            int last = -1;
            for (RegisteredListener l : now) {
                if (l.getPriority() != slot) last = -1;
                slot = l.getPriority();
                int i = order.indexOf(l.getPlugin().getName());
                rank.put(l, last = i >= 0 ? i : last); // plugins that are not in the list stay behind their neighbour
            }
            List<RegisteredListener> want = new ArrayList<>(now);
            want.sort(Comparator.comparing(RegisteredListener::getPriority).thenComparing(rank::get));
            if (want.equals(now)) continue;
            for (RegisteredListener l : now) h.unregister(l);
            h.registerAll(want);
            changed++;
        }
        HandlerList.bakeAll();
        getLogger().info("Listener order restored for " + changed + " events.");
    }

    private void close(Module m) {
        try {
            m.off();
        } catch (Throwable t) {
            getLogger().log(Level.SEVERE, "Error while stopping " + m.getName(), t);
        }
        getServer().getScheduler().cancelTasks(m);
        getServer().getAsyncScheduler().cancelTasks(m);
        getServer().getGlobalRegionScheduler().cancelTasks(m);
        getServer().getServicesManager().unregisterAll(m);
        HandlerList.unregisterAll(m);
        getServer().getMessenger().unregisterIncomingPluginChannel(m);
        getServer().getMessenger().unregisterOutgoingPluginChannel(m);
        for (org.bukkit.World w : getServer().getWorlds()) w.removePluginChunkTickets(m);
    }

    @Override
    public void onDisable() {
        for (Module m : new ArrayList<>(modules.values()).reversed()) close(m);
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        s.sendMessage("ChickenSMPCore " + getPluginMeta().getVersion() + ": " + modules.size() + " of " + state.size() + " modules are on.");
        state.forEach((n, t) -> { if (a.length > 0 || !t.equals("on")) s.sendMessage(" " + n + ": " + t); });
        return true;
    }
}
