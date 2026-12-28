package probe;
import java.io.*; import java.util.*;
import org.bukkit.*; import org.bukkit.command.*; import org.bukkit.event.*; import org.bukkit.permissions.*; import org.bukkit.plugin.*; import org.bukkit.plugin.java.JavaPlugin;
public class Probe extends JavaPlugin {
  @Override public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
    try (PrintWriter w = new PrintWriter(a[0])) {
      TreeMap<String,String> o = new TreeMap<>();
      for (var e : new HashMap<>(getServer().getCommandMap().getKnownCommands()).entrySet()) { Command k = e.getValue();
        String own = k instanceof PluginIdentifiableCommand p ? p.getPlugin().getName() : k.getClass().getSimpleName();
        o.put(e.getKey(), own + " " + k.getName() + " perm=" + k.getPermission() + " al=" + new TreeSet<>(k.getAliases()) + " desc=" + k.getDescription() + " use=" + k.getUsage()+" ex="+(k instanceof PluginCommand pc ? pc.getExecutor().getClass().getName()+"/"+(pc.getTabCompleter()==null?null:pc.getTabCompleter().getClass().getName()):"")); }
      o.forEach((k,v) -> w.println("CMD " + k + " = " + v.replace("\n","|")));
      TreeSet<String> p = new TreeSet<>();
      for (Permission x : getServer().getPluginManager().getPermissions()) p.add("PERM " + x.getName() + " " + x.getDefault() + " " + new TreeMap<>(x.getChildren()));
      p.forEach(w::println);
      List<String> h = new ArrayList<>();
      for (HandlerList hl : HandlerList.getHandlerLists()) { String ev = "?"; int i = 0;
        for (RegisteredListener r : hl.getRegisteredListeners()) { 
          h.add("EVT " + name(hl) + " " + r.getPriority().getSlot() + " " + String.format("%03d", i++) + " " + r.getPlugin().getName() + " " + r.getListener().getClass().getName() + " ic=" + r.isIgnoringCancelled()); } }
      Collections.sort(h); h.forEach(w::println);
      TreeMap<String,Integer> t = new TreeMap<>();
      for (var x : getServer().getScheduler().getPendingTasks()) t.merge(x.getOwner().getName() + " sync=" + x.isSync(), 1, Integer::sum);
      t.forEach((k,v) -> w.println("TASK " + k + " " + v));
      for (Class<?> k : getServer().getServicesManager().getKnownServices()) for (var r : getServer().getServicesManager().getRegistrations((Class<Object>) (Class<?>) k)) w.println("SVC " + k.getName() + " " + r.getPlugin().getName());
      for (String x : new TreeSet<>(getServer().getMessenger().getIncomingChannels())) w.println("CHI " + x);
      for (String x : new TreeSet<>(getServer().getMessenger().getOutgoingChannels())) w.println("CHO " + x);
      if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) { Class<?> pa = Class.forName("me.clip.placeholderapi.PlaceholderAPI"); for (Object x : new TreeSet<>((Set<String>) pa.getMethod("getRegisteredIdentifiers").invoke(null))) w.println("PAPI " + x); }
      for (Plugin x : getServer().getPluginManager().getPlugins()) w.println("PLUG " + x.getName() + " " + x.isEnabled());
      for (int i = 1; i < a.length; i++) { Plugin x = getServer().getPluginManager().getPlugin(a[i]); w.println("GET " + a[i] + " " + (x == null ? null : x.getClass().getName() + " " + x.isEnabled() + " " + x.getPluginMeta().getVersion() + " " + x.getDataFolder())); }
      s.sendMessage("probe ok");
    } catch (Throwable e) { e.printStackTrace(); s.sendMessage("probe FAIL " + e); }
    return true; }
  private static final Map<HandlerList,String> N = new IdentityHashMap<>();
  private String name(HandlerList hl) { return N.computeIfAbsent(hl, x -> { for (RegisteredListener r : hl.getRegisteredListeners()) for (var m : all(r.getListener().getClass())) if (m.isAnnotationPresent(EventHandler.class) && m.getParameterCount() == 1) try {
      Class<?> k = m.getParameterTypes()[0]; if (find(k) == hl) { Class<?> d = k; while (true) { try { d.getDeclaredMethod("getHandlerList"); return d.getSimpleName(); } catch (NoSuchMethodException q) { d = d.getSuperclass(); } } } } catch (Throwable q) { } return "?"; }); }
  private static List<java.lang.reflect.Method> all(Class<?> c) { List<java.lang.reflect.Method> l = new ArrayList<>(); try { l.addAll(List.of(c.getMethods())); l.addAll(List.of(c.getDeclaredMethods())); } catch (Throwable t) { } return l; }
  private static HandlerList find(Class<?> k) throws Exception { while (k != null) { try { var m = k.getDeclaredMethod("getHandlerList"); m.setAccessible(true); return (HandlerList) m.invoke(null); } catch (NoSuchMethodException e) { k = k.getSuperclass(); } } return null; }
}
