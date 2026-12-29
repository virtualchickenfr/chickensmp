package net.chickensmp.duels;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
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
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** /duel: 1v1, 2v2, 3v3 and FFA with your own items in a big natural arena, with no way out before it is decided. */
public final class DuelsPlugin extends JavaPlugin {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexColors().build();
    World world;
    Stats stats;
    Screens screens;
    Teams teams;
    Ffa ffa;
    Loot loot;
    private NamespacedKey dropKey;
    boolean stopping;
    final List<Arena> arenas = new ArrayList<>();
    final Map<UUID, Duel> duels = new HashMap<>();
    /** Players this plugin is teleporting right now. */
    final Set<UUID> moving = new HashSet<>();
    final Map<UUID, Long> combat = new HashMap<>();
    private File backFile, stashFile;
    private YamlConfiguration backs, stash;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        backs = YamlConfiguration.loadConfiguration(backFile = new File(getDataFolder(), "returns.yml"));
        stash = YamlConfiguration.loadConfiguration(stashFile = new File(getDataFolder(), "stash.yml"));
        stats = new Stats(this);
        screens = new Screens(this);
        teams = new Teams(this);
        ffa = new Ffa(this);
        loot = new Loot(this);
        getServer().getPluginManager().registerEvents(loot, this);
        dropKey = new NamespacedKey(this, "dropper");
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
        Bukkit.getScheduler().runTaskTimer(this, () -> new HashSet<>(duels.values()).forEach(Duel::marks), 4L, 4L);
        Bukkit.getScheduler().runTaskTimer(this, ffa::second, 20L, 20L);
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

    String noArena() { return arenas.stream().anyMatch(a -> a.state == Arena.State.USED || a.state == Arena.State.RESETTING) ? "no-arena" : "preparing"; }

    Component button(String text, String cmd, String hover) {
        return color(text).clickEvent(ClickEvent.runCommand(cmd)).hoverEvent(HoverEvent.showText(color(hover)));
    }

    void match() { teams.match(); }

    boolean begin(List<UUID> a, List<UUID> b) {
        Arena arena = freeArena();
        if (arena == null) return false;
        Duel d = new Duel(this, arena, false, List.of(a, b));
        List<UUID> all = new ArrayList<>(a);
        all.addAll(b);
        for (UUID u : all) {
            teams.drop(u);
            duels.put(u, d);
        }
        for (UUID u : all) {
            List<UUID> foe = a.contains(u) ? b : a, own = a.contains(u) ? a : b;
            String mates = String.join("&f, &#00FC99", own.stream().filter(x -> !x.equals(u)).map(this::name).toList()), foes = String.join("&f, &#00FC99", foe.stream().map(this::name).toList());
            Bukkit.getPlayer(u).sendMessage(own.size() == 1 ? msg("found", "%player%", foes) : msg("found-team", "%mode%", d.size() + "v" + d.size(), "%team%", mates, "%player%", foes));
        }
        getLogger().info("Duel " + String.join(", ", a.stream().map(this::name).toList()) + " vs " + String.join(", ", b.stream().map(this::name).toList()) + " in " + arena.id);
        d.begin();
        return true;
    }

    boolean beginFfa(List<UUID> l) {
        Arena arena = freeArena();
        if (arena == null) return false;
        Duel d = new Duel(this, arena, true, l.stream().map(List::of).toList());
        for (UUID u : l) {
            teams.drop(u);
            duels.put(u, d);
        }
        for (UUID u : l) Bukkit.getPlayer(u).sendMessage(msg("ffa-found", "%count%", String.valueOf(l.size()), "%team%", teams.names(l.stream().filter(x -> !x.equals(u)).toList())));
        getLogger().info("FFA " + String.join(", ", l.stream().map(this::name).toList()) + " in " + arena.id);
        d.begin();
        return true;
    }

    private void tidy() {
        long now = System.currentTimeMillis();
        teams.tidy(now);
        combat.values().removeIf(t -> now - t > 60_000);
        match();
        for (Player p : Bukkit.getOnlinePlayers()) if (stash.contains(p.getUniqueId().toString()) && !duels.containsKey(p.getUniqueId())) welcome(p);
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

    /** Items for somebody who is not in the duel any more. */
    void deliver(UUID u, List<ItemStack> items) {
        if (items == null || items.isEmpty()) return;
        Player p = Bukkit.getPlayer(u);
        if (p == null || p.isDead() || p.getWorld() == world || duels.containsKey(u) || blockedWorld(p)) stash(u, items);
        else give(p, items);
    }

    void mark(Item i, UUID who) { i.getPersistentDataContainer().set(dropKey, PersistentDataType.STRING, who.toString()); }

    /** Who dropped this when he died, or null. */
    UUID dropper(Item i) {
        String s = i.getPersistentDataContainer().get(dropKey, PersistentDataType.STRING);
        return s == null ? null : UUID.fromString(s);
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
            if (sub.equals("leave") && d.state == Duel.State.LOOT && d.in(p.getUniqueId())) d.leave(p);
            else fail(p, "in-duel");
            return true;
        }
        switch (sub) {
            case "" -> screens.main(p);
            case "ffa" -> ffa.toggle(p);
            case "loot" -> loot.open(p);
            case "queue" -> { if (a.length > 1 && a[1].equalsIgnoreCase("ffa")) ffa.toggle(p); else teams.queue(p, a.length > 1 ? Teams.mode(a[1]) : 0); }
            case "1v1", "2v2", "3v3" -> teams.queue(p, Teams.mode(sub));
            case "leave" -> teams.leave(p);
            case "accept" -> { if (a.length < 2) fail(p, "no-request"); else teams.accept(p, a[1]); }
            case "deny", "decline" -> { if (a.length < 2) fail(p, "no-request"); else teams.deny(p, a[1]); }
            case "team", "party" -> screens.team(p);
            case "invite" -> { if (a.length < 2) screens.team(p); else teams.invite(p, a[1]); }
            case "join" -> { if (a.length < 2) teams.queue(p, 0); else teams.join(p, a[1]); }
            case "kick" -> { if (a.length < 2) screens.team(p); else teams.kick(p, a[1]); }
            case "top" -> screens.top(p);
            default -> teams.challenge(p, a[0]);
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
                s.sendMessage(color(raw("prefix") + "Queue &#FCE300" + teams.waiting() + "&f, FFA &#FCE300" + ffa.status() + "&f, duels &#FCE300" + new HashSet<>(duels.values()).size()));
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
            l.addAll(List.of("queue", "2v2", "3v3", "ffa", "loot", "team", "invite", "leave", "top"));
            if (admin) l.add("admin");
            for (Player p : Bukkit.getOnlinePlayers()) if (p != s && (!(s instanceof Player v) || v.canSee(p))) l.add(p.getName());
        } else if (a.length == 2 && admin && a[0].equalsIgnoreCase("admin")) l.addAll(List.of("status", "cancel", "tp", "reload"));
        else if (a.length == 3 && admin && a[1].equalsIgnoreCase("tp")) arenas.forEach(x -> l.add(x.id));
        else if (a.length == 2 && a[0].equalsIgnoreCase("queue")) l.addAll(List.of("1v1", "2v2", "3v3", "ffa"));
        else if (a.length == 2 && a[0].equalsIgnoreCase("invite")) for (Player p : Bukkit.getOnlinePlayers()) if (p != s && (!(s instanceof Player v) || v.canSee(p))) l.add(p.getName());
        String t = a[a.length - 1].toLowerCase(Locale.ROOT);
        l.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(t));
        return l;
    }
}
