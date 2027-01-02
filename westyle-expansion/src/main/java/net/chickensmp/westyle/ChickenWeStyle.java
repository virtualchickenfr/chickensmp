package net.chickensmp.westyle;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * WorldEdit and WorldGuard messages in the ChickenSMP style, without changing the two plugins.
 * 1. WorldGuard: the default of the deny messages ("Hey! Sorry, but you can't ...") is replaced, so it counts in every world.
 * 2. Everything WorldEdit and WorldGuard print through WorldEdit's text adapter is restyled (colours, prefix).
 * 3. {@link Packets}: deny messages go to the action bar, old plain messages of WorldGuard get the prefix too.
 * A PlaceholderAPI expansion: loaded with /papi reload, everything is put back when it stops.
 */
public final class ChickenWeStyle extends PlaceholderExpansion implements Taskable {
    private static final String TEXT = "com.sk89q.worldedit.util.formatting.text.";
    private final AtomicLong styled = new AtomicLong();
    private final Map<Object, Object> oldDefaults = new LinkedHashMap<>();
    private Object[] adapters;
    private Object original;
    private Packets packets;

    @Override public String getIdentifier() { return "chickenwestyle"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getRequiredPlugin() { return "WorldGuard"; }
    @Override public String onRequest(OfflinePlayer p, String params) {
        return switch (params) {
            case "styled" -> String.valueOf(styled.get());
            case "state" -> "flags " + oldDefaults.size() + "/3, adapter " + (adapters != null) + ", packets " + (packets != null);
            default -> null;
        };
    }

    @Override public void start() {
        try {
            Class<?> flags = Class.forName("com.sk89q.worldguard.protection.flags.Flags", true, loader("WorldGuard"));
            flag(flags, "DENY_MESSAGE", "&cYou can't %what% here.");
            flag(flags, "ENTRY_DENY_MESSAGE", "&cYou can't enter this area.");
            flag(flags, "EXIT_DENY_MESSAGE", "&cYou can't leave this area.");
        } catch (ReflectiveOperationException | RuntimeException e) { warn("deny messages", e); }
        try { hookAdapter(loader("WorldEdit")); } catch (ReflectiveOperationException | RuntimeException e) { warn("text adapter", e); }
        if (Bukkit.getPluginManager().isPluginEnabled("packetevents")) {
            packets = new Packets(styled);
            packets.register();
        }
    }

    @Override public void stop() {
        oldDefaults.forEach((flag, old) -> {
            try { defaultField(flag).set(flag, old); } catch (ReflectiveOperationException e) { warn("put back", e); }
        });
        oldDefaults.clear();
        if (adapters != null) adapters[0] = original;
        adapters = null;
        if (packets != null) packets.unregister();
        packets = null;
    }

    private static ClassLoader loader(String plugin) throws ClassNotFoundException {
        Plugin p = Bukkit.getPluginManager().getPlugin(plugin);
        if (p == null) throw new ClassNotFoundException(plugin + " is missing");
        return p.getClass().getClassLoader();
    }

    private static void warn(String what, Exception e) { Bukkit.getLogger().warning("[ChickenWeStyle] " + what + ": " + e); }

    private static Field defaultField(Object flag) throws NoSuchFieldException {
        Field f = flag.getClass().getDeclaredField("defaultValue");
        f.setAccessible(true);
        return f;
    }

    private void flag(Class<?> flags, String name, String text) throws ReflectiveOperationException {
        Object flag = flags.getField(name).get(null);
        Field f = defaultField(flag);
        oldDefaults.put(flag, f.get(flag));
        f.set(flag, text);
    }

    /** WorldEdit keeps its adapters in an immutable list; the first one gets every message, so we stand in front of it. */
    private void hookAdapter(ClassLoader we) throws ReflectiveOperationException {
        Class<?> holder = Class.forName(TEXT + "adapter.bukkit.TextAdapter0", true, we);
        Class<?> type = Class.forName(TEXT + "adapter.bukkit.Adapter", true, we);
        Field lf = holder.getDeclaredField("ADAPTERS");
        lf.setAccessible(true);
        Object list = lf.get(null);
        Field af = list.getClass().getDeclaredField("array");
        af.setAccessible(true);
        Object[] array = (Object[]) af.get(list);
        Object gson = Class.forName(TEXT + "serializer.gson.GsonComponentSerializer", true, we).getField("INSTANCE").get(null);
        Method toJson = gson.getClass().getMethod("serialize", Class.forName(TEXT + "Component", true, we));
        original = array[0];
        Object first = original;
        InvocationHandler h = (proxy, m, args) -> {
            if (m.getDeclaringClass() == Object.class) return m.invoke(first, args);
            if (m.getName().equals("sendMessage")) {
                @SuppressWarnings("unchecked") List<CommandSender> to = (List<CommandSender>) args[0];
                List<CommandSender> players = new ArrayList<>();
                for (CommandSender s : to) if (s instanceof Player) players.add(s);
                if (!players.isEmpty()) try {
                    String json = (String) toJson.invoke(gson, args[1]);
                    boolean guard = fromGuard();
                    Map<CommandSender, Component> out = new LinkedHashMap<>();
                    for (CommandSender s : players) out.put(s, Style.restyle(json, guard, Style.first(((Player) s).getUniqueId())));
                    to.removeAll(players);
                    out.forEach(CommandSender::sendMessage);
                    styled.incrementAndGet();
                } catch (ReflectiveOperationException | RuntimeException e) { warn("message", e); }
                if (to.isEmpty()) return null;
            }
            m.setAccessible(true);
            try { return m.invoke(first, args); } catch (InvocationTargetException e) { throw e.getCause(); }
        };
        array[0] = Proxy.newProxyInstance(we, new Class<?>[]{type}, h);
        adapters = array;
    }

    private static boolean fromGuard() {
        return StackWalker.getInstance().walk(s -> s.limit(60).anyMatch(f -> f.getClassName().startsWith("com.sk89q.worldguard.")));
    }
}
