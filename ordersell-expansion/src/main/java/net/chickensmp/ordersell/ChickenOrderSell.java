package net.chickensmp.ordersell;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.clip.placeholderapi.expansion.Configurable;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.scheduler.BukkitTask;

/**
 * /sell, the spawner menu and the sell axe: when a player order pays more than the normal sell price, the items go to the
 * order with the highest price first, then to the next one, the rest is sold as usual. Plain items only (nothing enchanted or named).
 * The delivery is made by the Order plugin itself (see Seller). A PlaceholderAPI expansion, so it can be loaded without a restart.
 * Settings: plugins/PlaceholderAPI/config.yml, expansions.chickenordersell. %chickenordersell_items% / _money% / _busy% since it was loaded.
 */
public final class ChickenOrderSell extends PlaceholderExpansion implements Listener, Taskable, Configurable {
    private static final String BRIDGE = "de.economysmp.core.api.SpawnerEconomyBridge";

    private final Map<UUID, Deque<Job>> jobs = new LinkedHashMap<>();
    private final Map<UUID, List<String>> later = new HashMap<>();
    private Book book;
    private BukkitTask timer;
    private Object service;
    private String title;
    private int confirm = 15, next = 53, list = 54, deliver = 36, ask = 27;
    private long items, money;
    private long configAt;
    private boolean lockdown;

    @Override public String getIdentifier() { return "chickenordersell"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) {
        return switch (params) {
            case "items" -> String.valueOf(items);
            case "money" -> String.valueOf(money);
            case "busy" -> String.valueOf(jobs.size());
            default -> null;
        };
    }

    @Override public Map<String, Object> getDefaults() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sell", true);
        m.put("spawners", true);
        m.put("sellaxe", true);
        m.put("max-items-per-sale", 100000);
        m.put("max-items-per-spawner-click", 23040);
        return m;
    }

    private boolean on(String key) { return !"false".equalsIgnoreCase(String.valueOf(get(key, true))); }
    private static Plugin host() { return Bukkit.getPluginManager().getPlugin("PlaceholderAPI"); }
    private static Plugin eco() { Plugin p = Bukkit.getPluginManager().getPlugin("EconomyCore"); return p != null && p.isEnabled() ? p : null; }
    Plugin orders() { Plugin p = Bukkit.getPluginManager().getPlugin("Order"); return p != null && p.isEnabled() ? p : null; }
    PluginCommand command() { return Bukkit.getPluginCommand("order"); }
    int confirmSlot() { return confirm; }
    void log(String s) { Bukkit.getLogger().info("[ChickenOrderSell] " + s); }

    // ---------------------------------------------------------------- start and stop

    @Override public void start() {
        Plugin o = orders();
        if (o == null || eco() == null) return;
        File dir = o.getDataFolder();
        if (!"sqlite".equalsIgnoreCase(YamlConfiguration.loadConfiguration(new File(dir, "database.yml")).getString("type", "sqlite"))) { log("the Order plugin does not use sqlite, nothing is done"); return; }
        book = new Book(new File(dir, YamlConfiguration.loadConfiguration(new File(dir, "database.yml")).getString("sqlite.file", "orders.db")));
        YamlConfiguration c = YamlConfiguration.loadConfiguration(new File(dir, "gui/confirm_deliver.yml")), g = YamlConfiguration.loadConfiguration(new File(dir, "gui/main.yml"));
        confirm = c.getInt("confirm.SLOT", 15);
        ask = 9 * c.getInt("gui.rows", 3);
        next = g.getInt("next-page.SLOT", 53);
        list = 9 * g.getInt("gui.rows", 6);
        deliver = 9 * YamlConfiguration.loadConfiguration(new File(dir, "gui/deliver.yml")).getInt("gui.rows", 4);
        timer = Bukkit.getScheduler().runTaskTimer(host(), this::tick, 1, 1);
        try {
            wrap();
        } catch (ReflectiveOperationException | RuntimeException e) {
            log("sell axe: " + e);
        }
        // our click handler has to be asked before the one of the spawner menu (same priority, so the order of registration counts)
        Bukkit.getScheduler().runTask(host(), () -> {
            HandlerList h = InventoryClickEvent.getHandlerList();
            for (RegisteredListener l : h.getRegisteredListeners()) if (l.getListener().getClass().getName().equals("net.chickensmp.admin.Menu$Listen")) { h.unregister(l); h.register(l); }
        });
    }

    @Override public void stop() {
        endAll();
        if (timer != null) timer.cancel();
        timer = null;
        if (service != null) Bukkit.getServicesManager().unregister(service);
        service = null;
        if (book != null) book.close();
        book = null;
    }

    private void endAll() {
        for (UUID id : new ArrayList<>(jobs.keySet())) end(id);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDisable(PluginDisableEvent e) {
        if (List.of("Order", "EconomyCore", "PlaceholderAPI", "Vault").contains(e.getPlugin().getName())) endAll();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        end(e.getPlayer().getUniqueId());
        later.remove(e.getPlayer().getUniqueId());
    }

    private boolean busy(Player p) {
        Deque<Job> d = jobs.get(p.getUniqueId());
        return d != null && d.peek() != null && d.peek().running();
    }

    /** A command could open a menu in between: it runs right after the delivery. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        if (!busy(e.getPlayer())) return;
        e.setCancelled(true);
        later.computeIfAbsent(e.getPlayer().getUniqueId(), k -> new ArrayList<>()).add(e.getMessage());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && busy(e.getPlayer())) e.setUseInteractedBlock(Event.Result.DENY);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onUse(PlayerInteractEntityEvent e) {
        if (busy(e.getPlayer())) e.setCancelled(true);
    }

    // ---------------------------------------------------------------- deliveries

    List<Book.Order> book() {
        try {
            return book == null ? List.of() : book.open();
        } catch (Exception e) {
            log("orders can't be read: " + e);
            return List.of();
        }
    }

    int nextPage(Seller.Screen menu) { return menu.at(next) != null && !menu.at(next).isEmpty() ? next : -1; }
    int listSize() { return list; }
    int deliverSize() { return deliver; }
    int confirmSize() { return ask; }

    private boolean ready(Player p) {
        Plugin o = orders();
        if (book == null || timer == null || o == null || command() == null) return false;
        File f = new File(o.getDataFolder(), "config.yml");
        if (f.lastModified() != configAt) { configAt = f.lastModified(); lockdown = YamlConfiguration.loadConfiguration(f).getBoolean("lockdown"); }
        if (lockdown) return false;
        // a player who is using the order menus himself right now is left alone
        Object holder = p.getOpenInventory().getTopInventory().getHolder(false);
        return holder == null || holder.getClass().getClassLoader() != o.getClass().getClassLoader();
    }

    private interface Price { double of(Material m, long n); }

    private long limit(String key, long def) {
        try { return Long.parseLong(String.valueOf(get(key, def))); } catch (NumberFormatException e) { return def; }
    }

    /** Which items go to which order (at most max); the amounts are taken out of `have`. */
    private List<Job.Part> plan(Player p, Map<Material, Long> have, Price sell, long max) {
        List<Job.Part> out = new ArrayList<>();
        if (have.isEmpty() || !ready(p)) return out;
        Map<String, Long> taken = new HashMap<>();
        for (Deque<Job> d : jobs.values()) for (Job j : d) for (Job.Part x : j.parts) taken.merge(x.order.id(), x.left(), Long::sum);
        Map<Material, Double> normal = new HashMap<>();
        for (Book.Order o : book()) {
            long left = have.getOrDefault(o.item(), 0L);
            if (left <= 0 || max <= 0 || o.buyer().equals(p.getUniqueId())) continue;
            if (o.price() <= normal.computeIfAbsent(o.item(), m -> sell.of(m, left)) + 1e-6) continue;
            long n = Math.min(max, Math.min(left, o.open() - taken.getOrDefault(o.id(), 0L)));
            if (n <= 0) continue;
            out.add(new Job.Part(o, n));
            max -= n;
            if (left == n) have.remove(o.item()); else have.put(o.item(), left - n);
        }
        return out;
    }

    private void begin(Player p, List<Job.Part> parts, Inventory after) {
        Job j = new Job(this, p, parts, after);
        jobs.computeIfAbsent(p.getUniqueId(), k -> new ArrayDeque<>()).add(j);
    }

    private void tick() {
        for (UUID id : new ArrayList<>(jobs.keySet())) {
            Deque<Job> d = jobs.get(id);
            Job j = d.peek();
            boolean done;
            try {
                done = j.tick();
            } catch (RuntimeException | LinkageError e) {
                log(j.player.getName() + ": " + e);
                e.printStackTrace();
                j.stop();
                done = true;
            }
            if (!done) continue;
            d.poll();
            if (d.isEmpty()) jobs.remove(id);
            finish(j);
            List<String> wait = d.isEmpty() ? later.remove(id) : null;
            if (wait != null && j.player.isOnline()) wait.forEach(j.player::chat);
        }
    }

    private void end(UUID id) {
        Deque<Job> d = jobs.remove(id);
        if (d != null) for (Job j : d) {
            j.stop();
            finish(j);
        }
    }

    private void finish(Job j) {
        Map<String, Long> rest = new HashMap<>();
        for (Job.Part x : j.parts) {
            Book.Order o = x.order;
            if (x.left() > 0) rest.merge(o.item().name(), x.left(), Long::sum);
            if (x.done <= 0) continue;
            items += x.done;
            money += (long) (x.done * o.price());
            log(j.player.getName() + ": " + x.done + " " + o.item() + " to the order of " + o.name() + " for $" + num(x.done * o.price()) + " ($" + num(o.price()) + " each, " + j.ticks() + " ticks, order " + o.id() + ")");
        }
        if (j.after != null && j.player.isOnline() && !j.after.isEmpty()) j.player.openInventory(j.after);
        if (rest.isEmpty()) return;
        // no order took these: the normal sell price
        try {
            Object r = sellNormal(j.player, rest);
            log(j.player.getName() + ": no order took " + rest + ", sold normally: " + r);
        } catch (ReflectiveOperationException | RuntimeException e) {
            log(j.player.getName() + ": COULD NOT SELL " + rest + ": " + e);
            rest.forEach((m, n) -> { for (long k = n; k > 0; k -= 64) j.player.getInventory().addItem(new ItemStack(Material.valueOf(m), (int) Math.min(64, k))).values().forEach(l -> j.player.getWorld().dropItem(j.player.getLocation(), l)); });
        }
    }

    static String num(double d) { return d == Math.rint(d) ? String.format(Locale.US, "%,.0f", d) : String.format(Locale.US, "%,.2f", d); }

    // ---------------------------------------------------------------- EconomyCore's own selling

    private static Class<?> api() throws ClassNotFoundException { return Class.forName(BRIDGE, true, eco().getClass().getClassLoader()); }

    /** The seller of EconomyCore, not our own in front of it. */
    private Object original() throws ReflectiveOperationException {
        for (RegisteredServiceProvider<?> r : Bukkit.getServicesManager().getRegistrations(api())) if (!Proxy.isProxyClass(r.getProvider().getClass())) return r.getProvider();
        throw new ClassNotFoundException("no seller");
    }

    private Object sellNormal(Player p, Map<String, Long> what) throws ReflectiveOperationException { return api().getMethod("sell", Player.class, Map.class).invoke(original(), p, what); }

    /** What /sell pays for one, with the sell multiplier of the player. */
    private double normalPrice(Player p, Material m, long n) {
        try {
            return (double) api().getMethod("estimate", UUID.class, Map.class).invoke(original(), p.getUniqueId(), Map.of(m.name(), n)) / n;
        } catch (ReflectiveOperationException | RuntimeException e) {
            log("no price for " + m + ": " + e);
            return Double.MAX_VALUE; // then it is sold as always
        }
    }

    /** The sell axe asks EconomyCore's seller; ours stands in front of it and takes out what the orders want. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void wrap() throws ReflectiveOperationException {
        Class api = api();
        original();
        service = Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[] {api}, (o, m, a) -> {
            if (m.getDeclaringClass() == Object.class) return switch (m.getName()) { case "equals" -> o == a[0]; case "hashCode" -> System.identityHashCode(o); default -> "ChickenOrderSell"; };
            if (m.getName().equals("sell") && Bukkit.isPrimaryThread() && on("sellaxe")) return sellWithOrders(m, (Player) a[0], (Map<String, Long>) a[1]);
            return pass(m, a);
        });
        Bukkit.getServicesManager().register(api, service, host(), ServicePriority.Highest);
    }

    private Object pass(Method m, Object... a) throws Throwable {
        try { return m.invoke(original(), a); } catch (InvocationTargetException e) { throw e.getCause(); }
    }

    private Object sellWithOrders(Method m, Player p, Map<String, Long> what) throws Throwable {
        Map<Material, Long> have = new LinkedHashMap<>();
        what.forEach((k, n) -> { Material x = Material.matchMaterial(k); if (x != null && n > 0) have.put(x, n); });
        List<Job.Part> parts = plan(p, have, (x, n) -> normalPrice(p, x, n), limit("max-items-per-sale", 100000));
        if (parts.isEmpty()) return pass(m, p, what);
        Map<String, Long> rest = new HashMap<>(what);
        double total = 0;
        Set<Object> sold = new HashSet<>();
        for (Job.Part x : parts) {
            String k = x.order.item().name();
            sold.add(k);
            total += x.n * x.order.price();
            if (rest.merge(k, -x.n, Long::sum) <= 0) rest.remove(k);
        }
        if (!rest.isEmpty()) {
            Object r = pass(m, p, rest);
            total += (double) r.getClass().getMethod("getTotal").invoke(r);
            sold.addAll((Set<?>) r.getClass().getMethod("getSoldMaterials").invoke(r));
        }
        begin(p, parts, null);
        return m.getReturnType().getConstructor(double.class, Set.class).newInstance(total, sold);
    }

    // ---------------------------------------------------------------- /sell

    private static boolean plain(ItemStack it) { return it != null && !it.isEmpty() && !it.hasItemMeta(); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClose(InventoryCloseEvent e) {
        Inventory top = e.getInventory();
        if (!(e.getPlayer() instanceof Player p) || e.getReason() == InventoryCloseEvent.Reason.DISCONNECT || !isSell(e, top) || !on("sell")) return;
        Map<Material, Long> have = new LinkedHashMap<>();
        for (ItemStack it : top.getContents()) {
            if (plain(it)) have.merge(it.getType(), (long) it.getAmount(), Long::sum);
            else if (box(it) instanceof ShulkerBox b) for (ItemStack in : b.getInventory().getContents()) if (plain(in)) have.merge(in.getType(), (long) in.getAmount(), Long::sum);
        }
        List<Job.Part> parts = plan(p, have, (m, n) -> normalPrice(p, m, n), limit("max-items-per-sale", 100000));
        if (parts.isEmpty()) return;
        Map<Material, Long> take = new HashMap<>();
        for (Job.Part x : parts) take.merge(x.order.item(), x.n, Long::sum);
        take(top, take);
        for (int i = 0; i < top.getSize() && !take.isEmpty(); i++) {
            ItemStack it = top.getItem(i);
            if (!(box(it) instanceof ShulkerBox b)) continue;
            take(b.getInventory(), take);
            BlockStateMeta m = (BlockStateMeta) it.getItemMeta();
            m.setBlockState(b);
            it.setItemMeta(m);
            top.setItem(i, it);
        }
        begin(p, parts, null);
    }

    private static Object box(ItemStack it) { return it != null && it.getItemMeta() instanceof BlockStateMeta m && m.hasBlockState() ? m.getBlockState() : null; }

    private static void take(Inventory inv, Map<Material, Long> what) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (!plain(it)) continue;
            long n = Math.min(it.getAmount(), what.getOrDefault(it.getType(), 0L));
            if (n <= 0) continue;
            if (what.merge(it.getType(), -n, Long::sum) <= 0) what.remove(it.getType());
            if (n == it.getAmount()) inv.setItem(i, null); else { it.setAmount((int) (it.getAmount() - n)); inv.setItem(i, it); }
        }
    }

    private boolean isSell(InventoryCloseEvent e, Inventory top) {
        Plugin eco = eco();
        if (eco == null || top.getLocation() != null) return false;
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        if (title == null) title = plain.serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(
                YamlConfiguration.loadConfiguration(new File(eco.getDataFolder(), "economy/sell/config.yml")).getString("gui.title", ""))).trim();
        return !title.isEmpty() && plain.serialize(e.getView().title()).trim().equals(title);
    }

    // ---------------------------------------------------------------- spawner menu (ChickenSMPAdmin)

    private static Object field(Object o, Class<?> c, String name) throws ReflectiveOperationException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    @SuppressWarnings("unchecked")
    @EventHandler(priority = EventPriority.LOWEST)
    public void onSpawner(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        Object menu = top.getHolder(false);
        if (e.getRawSlot() != 48 || menu == null || !menu.getClass().getName().equals("net.chickensmp.admin.SpawnerMenu") || !(e.getWhoClicked() instanceof Player p) || !on("spawners")) return;
        try {
            Object data = field(menu, menu.getClass(), "data"), spawners = field(menu, menu.getClass(), "sp");
            Map<Material, Long> store = (Map<Material, Long>) field(data, data.getClass(), "items");
            Method valid = spawners.getClass().getDeclaredMethod("valid", data.getClass()), refresh = spawners.getClass().getDeclaredMethod("refresh", data.getClass());
            valid.setAccessible(true);
            refresh.setAccessible(true);
            Method price = spawners.getClass().getMethod("price", Material.class);
            Field dirty = spawners.getClass().getDeclaredField("dirty");
            dirty.setAccessible(true);
            Map<?, ?> clicks = (Map<?, ?>) field(menu, menu.getClass().getSuperclass(), "clicks");
            if (!(boolean) valid.invoke(spawners, data) || !clicks.containsKey(48)) return;
            Map<Material, Double> prices = new HashMap<>();
            for (Material m : store.keySet()) prices.put(m, (double) price.invoke(spawners, m));
            Map<Material, Long> have = new LinkedHashMap<>(store);
            long max = limit("max-items-per-spawner-click", 23040);
            List<Job.Part> parts = plan(p, have, (m, n) -> prices.get(m), max);
            if (parts.isEmpty()) return;
            boolean more = parts.stream().mapToLong(x -> x.n).sum() >= max;
            for (Job.Part x : parts) if (store.merge(x.order.item(), -x.n, Long::sum) <= 0) store.remove(x.order.item());
            dirty.setBoolean(spawners, true);
            begin(p, parts, top);
            // very full spawner: the rest stays inside for the next click instead of going away at the lower price
            if (more) p.sendMessage(LegacyComponentSerializer.builder().character('&').hexCharacter('#').hexColors().build().deserialize("&#00A4FC&lSPAWNER &r&7» &fDelivering &#FCE300" + num(max) + " &fitems to orders. Click again to sell the rest."));
            // nothing left for the normal sale: the menu must not say "Nothing to sell"
            if (more || store.keySet().stream().noneMatch(m -> prices.get(m) > 0)) clicks.remove(48);
            Bukkit.getScheduler().runTask(host(), () -> { try { refresh.invoke(spawners, data); } catch (ReflectiveOperationException ignored) { } });
        } catch (ReflectiveOperationException | RuntimeException x) {
            log("spawner menu: " + x);
        }
    }
}
