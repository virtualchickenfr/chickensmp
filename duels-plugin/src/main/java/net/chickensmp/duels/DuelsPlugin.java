package net.chickensmp.duels;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.java.JavaPlugin;

/** /duel: 1v1 with your own items in a big natural arena, with no way out before it is decided. */
public final class DuelsPlugin extends JavaPlugin {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexColors().build();
    World world;
    Stats stats;
    Screens screens;
    boolean stopping;
    final List<Arena> arenas = new ArrayList<>();
    final Map<UUID, Duel> duels = new HashMap<>();
    /** Players this plugin is teleporting right now. */
    final Set<UUID> moving = new HashSet<>();
    final Map<UUID, Long> combat = new HashMap<>();
    private final LinkedHashSet<UUID> queue = new LinkedHashSet<>();
    private final Map<UUID, Map<UUID, Long>> requests = new HashMap<>(); // challenged -> challenger -> until
    private final Map<UUID, Long> told = new HashMap<>();
    private File backFile, stashFile;
    private YamlConfiguration backs, stash;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        backs = YamlConfiguration.loadConfiguration(backFile = new File(getDataFolder(), "returns.yml"));
        stash = YamlConfiguration.loadConfiguration(stashFile = new File(getDataFolder(), "stash.yml"));
        stats = new Stats(this);
        screens = new Screens(this);
        world = new WorldCreator(getConfig().getString("world", "chickensmp_duels")).seed(getConfig().getLong("seed")).generateStructures(false).createWorld();
        rules(world);
        YamlConfiguration built = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "built.yml"));
        int r = getConfig().getInt("radius", 48);
        for (Map<?, ?> m : getConfig().getMapList("arenas")) {
            Arena a = new Arena(this, String.valueOf(m.get("id")), String.valueOf(m.get("name")), ((Number) m.get("x")).intValue(), ((Number) m.get("z")).intValue(), r);
            arenas.add(a);
            if (!key(a).equals(built.getString(a.id + ".key"))) continue;
            a.floor = built.getInt(a.id + ".floor");
            a.wallTop = built.getInt(a.id + ".wall-top");
            a.roof = built.getInt(a.id + ".roof");
            a.state = Arena.State.FREE;
        }
        getServer().getPluginManager().registerEvents(new Guard(this), this);
        Bukkit.getScheduler().runTaskTimer(this, () -> new HashSet<>(duels.values()).forEach(Duel::second), 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, () -> new HashSet<>(duels.values()).forEach(Duel::watch), 1L, 1L);
        Bukkit.getScheduler().runTaskTimer(this, this::tidy, 100L, 100L);
        Bukkit.getScheduler().runTaskLater(this, this::buildNext, 100L);
        for (Player p : Bukkit.getOnlinePlayers()) welcome(p);
    }

    @Override
    public void onDisable() {
        stopping = true;
        for (Duel d : new HashSet<>(duels.values())) d.stop();
    }

    private static String key(Arena a) { return a.cx + "," + a.cz + "," + a.r + ",2"; }

    /** Builds the arenas one after the other, saves the world once, after that the world is never saved with a duel in it. */
    private void buildNext() {
        for (Arena a : arenas) {
            if (a.state != Arena.State.NEW) continue;
            long t = System.currentTimeMillis();
            a.build(() -> {
                world.save();
                File f = new File(getDataFolder(), "built.yml");
                YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
                y.set(a.id + ".key", key(a));
                y.set(a.id + ".floor", a.floor);
                y.set(a.id + ".wall-top", a.wallTop);
                y.set(a.id + ".roof", a.roof);
                write(y, f);
                a.unload();
                a.state = Arena.State.FREE;
                getLogger().info("Arena " + a.id + " is ready (" + (System.currentTimeMillis() - t) / 1000 + " s).");
                match();
                Bukkit.getScheduler().runTaskLater(this, this::buildNext, 40L);
            });
            return;
        }
    }

    private static void rules(World w) {
        w.setAutoSave(false);
        w.setDifficulty(Difficulty.HARD);
        w.setPVP(true);
        w.setTime(5000);
        w.setStorm(false);
        w.setThundering(false);
        w.setClearWeatherDuration(Integer.MAX_VALUE / 2);
        try {
            w.setViewDistance(8);
        } catch (Throwable ignored) {
        }
        rule(w, GameRules.ADVANCE_TIME, false);
        rule(w, GameRules.ADVANCE_WEATHER, false);
        rule(w, GameRules.KEEP_INVENTORY, false);
        rule(w, GameRules.IMMEDIATE_RESPAWN, true);
        rule(w, GameRules.SHOW_DEATH_MESSAGES, false);
        rule(w, GameRules.SPAWN_MOBS, false);
        rule(w, GameRules.SPAWN_MONSTERS, false);
        rule(w, GameRules.SPAWN_PHANTOMS, false);
        rule(w, GameRules.SPAWN_PATROLS, false);
        rule(w, GameRules.SPAWN_WANDERING_TRADERS, false);
        rule(w, GameRules.SPAWN_WARDENS, false);
        rule(w, GameRules.MOB_GRIEFING, false);
        rule(w, GameRules.BLOCK_DROPS, false);
        rule(w, GameRules.RANDOM_TICK_SPEED, 0);
        rule(w, GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0);
    }

    private static <T> void rule(World w, GameRule<T> r, T v) {
        try {
            w.setGameRule(r, v);
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------ text

    Component color(String s) { return LEGACY.deserialize(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE); }

    String raw(String key, String... rep) {
        String def = getConfig().getDefaults() == null ? null : getConfig().getDefaults().getString("messages." + key);
        String s = getConfig().getString("messages." + key, def == null ? key : def).replace("%prefix%", getConfig().getString("messages.prefix", ""));
        for (int i = 0; i + 1 < rep.length; i += 2) s = s.replace(rep[i], rep[i + 1]);
        return s;
    }

    Component msg(String key, String... rep) { return color(raw(key, rep)); }

    void title(Player p, String t, String s, int ticks) {
        p.showTitle(Title.title(color(t), color(s), Title.Times.times(Duration.ZERO, Duration.ofMillis(ticks * 50L), Duration.ofMillis(300))));
    }

    String name(UUID u) {
        String n = Bukkit.getOfflinePlayer(u).getName();
        return n == null ? "?" : n;
    }

    boolean fail(Player p, String key, String... rep) {
        p.sendMessage(msg(key, rep));
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
        return false;
    }

    // ------------------------------------------------------------ who may start

    /** Why this player can't fight now (a message key), or null. */
    String problem(Player p, Duel own) {
        Duel d = duels.get(p.getUniqueId());
        if (d != null && d != own) return "in-duel";
        if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR || p.getGameMode() == GameMode.CREATIVE || p.isSleeping() || p.isInsideVehicle() && p.getVehicle() instanceof Player) return "not-here";
        for (MetadataValue v : p.getMetadata("vanished")) if (v.asBoolean()) return "not-here";
        String w = p.getWorld().getName();
        if (p.getWorld() == world) return "not-here";
        for (String s : getConfig().getStringList("blocked-worlds")) if (w.startsWith(s)) return "not-here";
        if (System.currentTimeMillis() - combat.getOrDefault(p.getUniqueId(), 0L) < getConfig().getLong("combat-seconds", 15) * 1000) return "in-combat";
        return null;
    }

    private Arena freeArena() {
        List<Arena> l = new ArrayList<>(arenas);
        java.util.Collections.shuffle(l);
        for (Arena a : l) if (a.state == Arena.State.FREE) return a;
        return null;
    }

    private String noArena() { return arenas.stream().anyMatch(a -> a.state == Arena.State.USED || a.state == Arena.State.RESETTING) ? "no-arena" : "preparing"; }

    boolean queued(UUID u) { return queue.contains(u); }

    void join(Player p) {
        UUID u = p.getUniqueId();
        if (queue.contains(u)) {
            unqueue(p);
            return;
        }
        String why = problem(p, null);
        if (why != null) {
            fail(p, why);
            return;
        }
        queue.add(u);
        p.sendMessage(msg("queue-join"));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.4f);
        match();
        long now = System.currentTimeMillis();
        if (queue.contains(u) && now - told.getOrDefault(u, 0L) > getConfig().getLong("announce-seconds", 60) * 1000) {
            told.put(u, now);
            Component c = msg("searching", "%player%", p.getName()).append(button("&#00FC00&l[JOIN]", "/duel queue", "&fFight with your own items"));
            for (Player o : Bukkit.getOnlinePlayers()) if (o != p && !duels.containsKey(o.getUniqueId())) o.sendMessage(c);
        }
    }

    Component button(String text, String cmd, String hover) {
        return color(text).clickEvent(ClickEvent.runCommand(cmd)).hoverEvent(HoverEvent.showText(color(hover)));
    }

    void unqueue(Player p) {
        if (queue.remove(p.getUniqueId())) p.sendMessage(msg("queue-leave"));
        else fail(p, "nothing");
    }

    void drop(UUID u) {
        queue.remove(u);
        requests.remove(u);
        requests.values().forEach(m -> m.remove(u));
    }

    /** Takes the first two players of the queue who can fight. */
    void match() {
        if (stopping) return;
        while (true) {
            Player first = null, second = null;
            for (Iterator<UUID> it = queue.iterator(); it.hasNext(); ) {
                Player p = Bukkit.getPlayer(it.next());
                if (p == null) {
                    it.remove();
                    continue;
                }
                if (problem(p, null) != null) continue; // stays in the queue until he is back
                if (first == null) first = p;
                else {
                    second = p;
                    break;
                }
            }
            if (second == null || !begin(first, second)) return;
        }
    }

    private boolean begin(Player a, Player b) {
        Arena arena = freeArena();
        if (arena == null) return false;
        drop(a.getUniqueId());
        drop(b.getUniqueId());
        Duel d = new Duel(this, arena, a, b);
        duels.put(a.getUniqueId(), d);
        duels.put(b.getUniqueId(), d);
        a.sendMessage(msg("found", "%player%", b.getName()));
        b.sendMessage(msg("found", "%player%", a.getName()));
        getLogger().info("Duel " + a.getName() + " vs " + b.getName() + " in " + arena.id);
        d.begin();
        return true;
    }

    void challenge(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        if (o == null || !p.canSee(o)) fail(p, "not-online");
        else if (o == p) fail(p, "self");
        else if (problem(p, null) != null) fail(p, problem(p, null));
        else if (duels.containsKey(o.getUniqueId())) fail(p, "other-busy", "%player%", o.getName());
        else {
            Long back = requests.getOrDefault(p.getUniqueId(), Map.of()).get(o.getUniqueId());
            if (back != null && back > System.currentTimeMillis()) {
                accept(p, o.getName());
                return;
            }
            int s = getConfig().getInt("request-seconds", 60);
            Long old = requests.computeIfAbsent(o.getUniqueId(), k -> new HashMap<>()).put(p.getUniqueId(), System.currentTimeMillis() + s * 1000L);
            p.sendMessage(msg("request-sent", "%player%", o.getName(), "%seconds%", String.valueOf(s)));
            if (old != null && old > System.currentTimeMillis()) return; // no spam
            o.sendMessage(msg("request", "%player%", p.getName()).append(button("&#00FC00&l[ACCEPT]", "/duel accept " + p.getName(), "&fFight now")).append(Component.space())
                .append(button("&#FC0000&l[DECLINE]", "/duel deny " + p.getName(), "&fNo duel")));
            o.playSound(o.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
        }
    }

    void accept(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        Long until = o == null ? null : requests.getOrDefault(p.getUniqueId(), new HashMap<>()).get(o.getUniqueId());
        if (until == null || until < System.currentTimeMillis()) fail(p, "no-request");
        else if (problem(p, null) != null) fail(p, problem(p, null));
        else if (problem(o, null) != null) fail(p, "other-busy", "%player%", o.getName());
        else if (!begin(o, p)) fail(p, noArena());
    }

    void deny(Player p, String name) {
        Player o = Bukkit.getPlayerExact(name);
        if (o == null || requests.getOrDefault(p.getUniqueId(), new HashMap<>()).remove(o.getUniqueId()) == null) fail(p, "no-request");
        else {
            p.sendMessage(msg("denied-you"));
            o.sendMessage(msg("denied", "%player%", p.getName()));
        }
    }

    private void tidy() {
        long now = System.currentTimeMillis();
        requests.values().forEach(m -> m.values().removeIf(t -> t < now));
        requests.values().removeIf(Map::isEmpty);
        combat.values().removeIf(t -> now - t > 60_000);
        match();
        // nobody stays in the duel world without a duel
        for (Player p : world.getPlayers()) if (!duels.containsKey(p.getUniqueId()) && !p.isDead() && !p.hasPermission("chickensmp.duels.admin")) welcome(p);
    }

    // ------------------------------------------------------------ ways back and saved items

    Location spawn() {
        World w = Bukkit.getWorld(getConfig().getString("spawn.world", ""));
        if (w == null) return Bukkit.getWorlds().getFirst().getSpawnLocation();
        return new Location(w, getConfig().getDouble("spawn.x"), getConfig().getDouble("spawn.y"), getConfig().getDouble("spawn.z"));
    }

    Location valid(Location l) { return l == null || l.getWorld() == null || l.getWorld() == world || Bukkit.getWorld(l.getWorld().getUID()) == null ? spawn() : l; }

    void saveBack(UUID u, Location l) {
        backs.set(u + ".world", l.getWorld().getName());
        backs.set(u + ".pos", List.of(l.getX(), l.getY(), l.getZ(), (double) l.getYaw(), (double) l.getPitch()));
        write(backs, backFile);
    }

    void forget(UUID u) {
        if (!backs.contains(u.toString())) return;
        backs.set(u.toString(), null);
        write(backs, backFile);
    }

    /** After a crash: out of the duel world, to where the player came from. */
    void welcome(Player p) {
        UUID u = p.getUniqueId();
        if (duels.containsKey(u)) return;
        if (p.getWorld() == world && !p.isDead()) {
            World w = Bukkit.getWorld(backs.getString(u + ".world", ""));
            List<Double> c = backs.getDoubleList(u + ".pos");
            Location to = w == null || c.size() < 5 ? spawn() : valid(new Location(w, c.get(0), c.get(1), c.get(2), c.get(3).floatValue(), c.get(4).floatValue()));
            moving.add(u);
            p.leaveVehicle();
            p.setGlowing(false);
            p.teleport(to);
            moving.remove(u);
        }
        if (p.getWorld() != world) forget(u);
        if (p.isDead()) return;
        List<?> l = stash.getList(u.toString());
        if (l != null && !blockedWorld(p)) {
            stash.set(u.toString(), null);
            write(stash, stashFile);
            List<ItemStack> items = new ArrayList<>();
            for (Object o : l) if (o instanceof ItemStack i) items.add(i);
            give(p, items);
        }
    }

    private boolean blockedWorld(Player p) {
        for (String s : getConfig().getStringList("blocked-worlds")) if (p.getWorld().getName().startsWith(s)) return true;
        return false;
    }

    /** Items for a player who is not here. */
    void stash(UUID u, List<ItemStack> items) {
        if (items == null || items.isEmpty()) return;
        List<Object> l = new ArrayList<>();
        if (stash.getList(u.toString()) != null) l.addAll(stash.getList(u.toString()));
        l.addAll(items);
        stash.set(u.toString(), l);
        write(stash, stashFile);
    }

    void give(Player p, List<ItemStack> items) {
        if (items.isEmpty()) return;
        Map<Integer, ItemStack> over = p.getInventory().addItem(items.toArray(ItemStack[]::new));
        for (ItemStack i : over.values()) p.getWorld().dropItem(p.getLocation(), i, e -> e.setOwner(p.getUniqueId()));
        p.sendMessage(msg(over.isEmpty() ? "collected" : "dropped"));
    }

    private void write(YamlConfiguration y, File f) {
        try {
            y.save(f);
        } catch (IOException e) {
            getLogger().severe("Couldn't save " + f.getName() + ": " + e);
        }
    }

    // ------------------------------------------------------------ command

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String sub = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        if (c.getName().equals("draw")) { // in a duel Guard takes it before it gets here
            if (s instanceof Player p) fail(p, "draw-not-now");
            return true;
        }
        if (sub.equals("admin") && s.hasPermission("chickensmp.duels.admin")) {
            admin(s, a);
            return true;
        }
        if (!(s instanceof Player p)) {
            s.sendMessage("Usage: /duel admin <status|cancel|tp <arena>|reload>");
            return true;
        }
        Duel d = duels.get(p.getUniqueId());
        if (d != null) {
            if (sub.equals("leave") && d.state == Duel.State.LOOT && p.getUniqueId().equals(d.winner)) d.leave();
            else fail(p, "in-duel");
            return true;
        }
        switch (sub) {
            case "" -> screens.main(p);
            case "queue", "join" -> join(p);
            case "leave" -> unqueue(p);
            case "accept", "deny", "decline" -> {
                if (a.length < 2) fail(p, "no-request");
                else if (sub.equals("accept")) accept(p, a[1]);
                else deny(p, a[1]);
            }
            case "top" -> screens.top(p);
            default -> challenge(p, a[0]);
        }
        return true;
    }

    private void admin(CommandSender s, String[] a) {
        String sub = a.length < 2 ? "status" : a[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                reloadConfig();
                s.sendMessage(color(raw("prefix") + "Config reloaded."));
            }
            case "cancel" -> {
                Set<Duel> l = new HashSet<>(duels.values());
                for (Duel d : l) if (d.state == Duel.State.LOOT) d.leave(); else d.cancel(d.state != Duel.State.LOADING);
                s.sendMessage(color(raw("prefix") + l.size() + " duels cancelled."));
            }
            case "tp" -> {
                Arena x = arenas.stream().filter(q -> a.length > 2 && q.id.equalsIgnoreCase(a[2])).findFirst().orElse(null);
                if (x == null || !(s instanceof Player p)) s.sendMessage(color("&cUsage: /duel admin tp <" + String.join("|", arenas.stream().map(q -> q.id).toList()) + ">"));
                else {
                    moving.add(p.getUniqueId());
                    p.teleportAsync(new Location(world, x.cx + 0.5, x.wallTop, x.cz + 0.5)).whenComplete((k, t) -> moving.remove(p.getUniqueId()));
                }
            }
            default -> {
                s.sendMessage(color(raw("prefix") + "Queue &#FCE300" + queue.size() + "&f, duels &#FCE300" + new HashSet<>(duels.values()).size()));
                for (Arena x : arenas) s.sendMessage(color("&f" + x.id + " &7" + x.state + " " + x.cx + " " + (x.floor + 8) + " " + x.cz + ", floor " + x.floor + ", wall " + x.wallTop + ", roof " + x.roof));
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> l = new ArrayList<>();
        if (c.getName().equals("draw")) return l;
        boolean admin = s.hasPermission("chickensmp.duels.admin");
        if (a.length == 1) {
            l.addAll(List.of("queue", "leave", "top"));
            if (admin) l.add("admin");
            for (Player p : Bukkit.getOnlinePlayers()) if (p != s && (!(s instanceof Player v) || v.canSee(p))) l.add(p.getName());
        } else if (a.length == 2 && admin && a[0].equalsIgnoreCase("admin")) l.addAll(List.of("status", "cancel", "tp", "reload"));
        else if (a.length == 3 && admin && a[1].equalsIgnoreCase("tp")) arenas.forEach(x -> l.add(x.id));
        String t = a[a.length - 1].toLowerCase(Locale.ROOT);
        l.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(t));
        return l;
    }
}
