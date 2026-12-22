package net.chickensmp.dungeons;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.util.TriState;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public final class Dungeons extends JavaPlugin {
    static final String WORLD = "chickensmp_dungeons";
    static final String MARKER = "chickensmp-dungeons.marker";
    static final List<String> LAYOUTS = List.of("hollow_depths", "frostfang_caverns", "void_rift");

    Cfg cfg;
    Store store;
    Menus menus;
    Screens screens;
    Relics relics;
    Music music;
    private BackWeapons backs;
    final Party.Manager parties = new Party.Manager();
    final List<DungeonData> data = new ArrayList<>();
    final List<Run> runs = new ArrayList<>();
    final Map<UUID, Run> runOf = new HashMap<>();
    final Map<UUID, Long> allowTp = new HashMap<>();
    final Set<UUID> outPending = new HashSet<>();
    final Map<UUID, BukkitTask> countdowns = new HashMap<>();
    boolean[][] busy;
    World world;
    boolean spawning, debug;
    int nextId = 1;
    NamespacedKey keyRun, keyMult, keyBoss, keyElite;
    Lobby lobby;
    LobbyEdits edits;
    private DungeonData.Vol lobbyVol;
    private com.google.gson.JsonObject lobbyMarkers;

    @Override
    public void onEnable() {
        keyRun = new NamespacedKey(this, "run");
        keyMult = new NamespacedKey(this, "mult");
        keyBoss = new NamespacedKey(this, "boss");
        keyElite = new NamespacedKey(this, "elite");
        saveDefaultConfig();
        getConfig().options().copyDefaults(true); // add keys from newer versions to an existing config
        saveConfig();
        reloadConfig(); // parse the merged file, so explicit getString defaults never hide new default keys
        cfg = new Cfg(getConfig());
        for (String w : cfg.warnings) getLogger().warning(w);
        store = new Store(getDataFolder());
        menus = new Menus(this);
        screens = new Screens(this);
        long t0 = System.currentTimeMillis();
        for (String id : LAYOUTS) {
            try {
                data.add(DungeonData.load(this, id, data.size()));
            } catch (Exception e) {
                getLogger().severe("Couldn't load dungeon " + id + ": " + e);
            }
        }
        try {
            lobbyVol = DungeonData.read(this, "dungeon_lobby");
            lobbyMarkers = DungeonData.markers(this, "dungeon_lobby");
        } catch (Exception e) {
            getLogger().severe("Couldn't load the dungeon lobby: " + e);
        }
        busy = new boolean[data.size()][cfg.maxSlots];
        if (lobbyVol != null) edits = new LobbyEdits(this, lobbyVol);
        File prevLeft = new File(Bukkit.getWorldContainer(), WORLD + "_prev");
        if (prevLeft.isDirectory() && !new File(prevLeft, "level.dat").isFile()) deleteFolder(prevLeft);
        world = createWorld();
        if (world == null) {
            getLogger().severe("Couldn't create the dungeon world - disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(new Guard(this), this);
        getServer().getPluginManager().registerEvents(screens, this);
        relics = new Relics(this);
        getServer().getPluginManager().registerEvents(relics, this);
        if (edits != null) {
            int n = edits.apply(world);
            if (n > 0) getLogger().info("Placed " + n + " hall edits.");
            getServer().getScheduler().runTaskTimer(this, () -> {
                if (!world.getPlayers().isEmpty()) edits.save(world);
            }, 6000L, 6000L);
        }
        if (lobbyVol != null && lobbyMarkers != null) {
            lobby = new Lobby(this, lobbyMarkers);
            getServer().getPluginManager().registerEvents(lobby, this);
            lobby.start();
        }
        music = new Music(this);
        backs = new BackWeapons(this);
        getServer().getPluginManager().registerEvents(music, this);
        getLogger().info("ChickenSMPDungeons ready: " + data.size() + " dungeons, " + cfg.maxSlots + " slots each ("
            + (System.currentTimeMillis() - t0) + " ms).");
    }

    @Override
    public void onDisable() {
        if (music != null) music.shutdown();
        if (backs != null) backs.stop();
        if (relics != null) relics.stop();
        if (edits != null && world != null) edits.save(world);
        if (lobby != null) lobby.stop();
        for (Run r : new ArrayList<>(runs)) {
            for (UUID u : new ArrayList<>(r.active)) {
                Player p = Bukkit.getPlayer(u);
                if (p == null) continue;
                Location back = store.getReturn(u);
                if (back == null) back = Bukkit.getWorlds().get(0).getSpawnLocation();
                p.hideBossBar(r.bar);
                if (r.boss != null) r.boss.hide(p);
                allowTeleport(u);
                if (p.teleport(back)) store.clearReturn(u);
                Txt.msg(p, Txt.RED + "The dungeon was closed (server restart).");
            }
            try {
                r.cleanup();
            } catch (Exception ignored) {
            }
        }
        runs.clear();
        if (world != null && lobby != null) {
            for (Player p : world.getPlayers()) {
                allowTeleport(p.getUniqueId());
                p.teleport(lobby.outside());
            }
        }
    }

    // ------------------------------------------------------------------ world

    private World createWorld() {
        World old = Bukkit.getWorld(WORLD);
        if (old != null) Bukkit.unloadWorld(old, false);
        File dir = new File(Bukkit.getWorldContainer(), WORLD);
        if (dir.isDirectory()) {
            if (new File(dir, MARKER).isFile()) {
                if (edits != null) {
                    File prev = new File(Bukkit.getWorldContainer(), WORLD + "_prev");
                    if (prev.isDirectory()) deleteFolder(prev);
                    if (dir.renameTo(prev)) {
                        new File(prev, MARKER).delete();
                        edits.importFrom(prev, MARKER);
                        deleteFolder(prev);
                    }
                }
                if (dir.isDirectory()) deleteFolder(dir);
            }
            else {
                getLogger().severe("A folder '" + WORLD + "' exists without our marker - not touching it.");
                return null;
            }
        }
        World w = new WorldCreator(WORLD)
            .generator(new Gen(data, cfg.maxSlots, lobbyVol))
            .biomeProvider(new Gen.Biomes())
            .environment(World.Environment.NORMAL)
            .generateStructures(false)
            .keepSpawnLoaded(TriState.FALSE)
            .createWorld();
        if (w == null) return null;
        try {
            Files.writeString(new File(w.getWorldFolder(), MARKER).toPath(), "Temporary ChickenSMP dungeon world - recreated at every start.\n");
        } catch (IOException ignored) {
        }
        w.setAutoSave(false);
        w.setDifficulty(Difficulty.HARD);
        w.setPVP(false);
        w.setTime(18000);
        w.setStorm(false);
        w.setThundering(false);
        w.setClearWeatherDuration(Integer.MAX_VALUE / 2);
        rule(w, GameRules.ADVANCE_TIME, false);
        rule(w, GameRules.ADVANCE_WEATHER, false);
        rule(w, GameRules.KEEP_INVENTORY, true);
        rule(w, GameRules.IMMEDIATE_RESPAWN, true);
        rule(w, GameRules.SHOW_ADVANCEMENT_MESSAGES, false);
        rule(w, GameRules.SPAWN_MOBS, false);
        rule(w, GameRules.SPAWN_MONSTERS, false);
        rule(w, GameRules.SPAWN_PHANTOMS, false);
        rule(w, GameRules.SPAWN_PATROLS, false);
        rule(w, GameRules.SPAWN_WANDERING_TRADERS, false);
        rule(w, GameRules.SPAWN_WARDENS, false);
        rule(w, GameRules.MOB_GRIEFING, false);
        rule(w, GameRules.BLOCK_DROPS, false);
        rule(w, GameRules.PROJECTILES_CAN_BREAK_BLOCKS, false);
        rule(w, GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 0);
        rule(w, GameRules.RANDOM_TICK_SPEED, 0);
        return w;
    }

    private static <T> void rule(World w, org.bukkit.GameRule<T> r, T v) {
        try {
            w.setGameRule(r, v);
        } catch (Throwable ignored) {
        }
    }

    private void deleteFolder(File dir) {
        Path root = dir.toPath().toAbsolutePath().normalize();
        String fn = root.getFileName().toString();
        if (!fn.equals(WORLD) && !fn.equals(WORLD + "_prev")) return;
        try (Stream<Path> s = Files.walk(root)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException e) {
            getLogger().warning("Couldn't delete the old dungeon world: " + e);
        }
    }

    // ------------------------------------------------------------------ helpers

    DungeonData data(String id) {
        for (DungeonData d : data) if (d.id.equals(id)) return d;
        return null;
    }

    int running(String id) {
        int n = 0;
        for (Run r : runs) if (r.d.id.equals(id)) n++;
        return n;
    }

    void allowTeleport(UUID u) {
        allowTp.put(u, System.currentTimeMillis() + 10_000);
    }

    boolean teleportAllowed(UUID u) {
        Long t = allowTp.get(u);
        return t != null && t > System.currentTimeMillis();
    }

    Run runById(int id) {
        for (Run r : runs) if (r.id == id) return r;
        return null;
    }

    void ended(Run r) {
        runs.remove(r);
        if (r.d.index < busy.length && r.slot < busy[r.d.index].length) busy[r.d.index][r.slot] = false;
    }

    private int freeSlot(DungeonData d) {
        for (int i = 0; i < busy[d.index].length; i++) if (!busy[d.index][i]) return i;
        return -1;
    }

    // ------------------------------------------------------------------ start

    void tryStart(Player p, String dungeon, String diffId) {
        DungeonData d = data(dungeon);
        Cfg.Dungeon dc = cfg.dungeons.get(dungeon);
        Cfg.Diff df = cfg.diffs.get(diffId);
        if (d == null || dc == null || df == null) {
            Txt.msg(p, Txt.RED + "Unknown dungeon or difficulty.");
            return;
        }
        if (runOf.containsKey(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "You are already in a dungeon.");
            return;
        }
        Party party = parties.ensure(p.getUniqueId());
        if (!party.leader.equals(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "Only your party leader can start a dungeon.");
            return;
        }
        if (countdowns.containsKey(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "Your dungeon is already starting.");
            return;
        }
        String problem = check(party, d, df);
        if (problem != null) {
            for (Player m : party.online()) Txt.msg(m, Txt.RED + problem);
            return;
        }
        if (freeSlot(d) < 0) {
            Txt.msg(p, Txt.RED + "All " + cfg.maxSlots + " instances of this dungeon are busy. Try again in a moment.");
            return;
        }
        UUID leader = p.getUniqueId();
        int slot0 = freeSlot(d);
        busy[d.index][slot0] = true;
        Run run = new Run(this, nextId++, d, dc, df, slot0, world);
        runs.add(run);
        run.preload();
        BukkitTask t = new BukkitRunnable() {
            int n = cfg.countdown;

            @Override
            public void run() {
                Party pt = parties.of(leader);
                List<Player> ps = pt == null ? List.of() : pt.online();
                String err = pt == null ? "Your party was disbanded." : check(pt, d, df);
                if (err != null) {
                    for (Player m : ps) Txt.msg(m, Txt.RED + "Start cancelled: " + err);
                    countdowns.remove(leader);
                    ended(run);
                    cancel();
                    return;
                }
                if (n > 0) {
                    for (Player m : ps) {
                        Txt.title(m, Txt.ORANGE + "&l" + n, "&fEntering " + dc.name(), 0, 1100, 0);
                        m.playSound(m.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1f);
                    }
                    n--;
                    return;
                }
                countdowns.remove(leader);
                cancel();
                getLogger().info("Run #" + run.id + ": " + d.id + " " + df.id() + " slot " + run.slot + " for " + ps.stream().map(Player::getName).toList());
                run.start(ps);
            }
        }.runTaskTimer(this, 0L, 20L);
        countdowns.put(leader, t);
    }

    /** Null if the party may start, else the reason. */
    private String check(Party party, DungeonData d, Cfg.Diff df) {
        List<Player> ps = party.online();
        if (ps.size() != party.members.size()) return "Every party member must be online.";
        if (ps.size() > cfg.partyMax) return "Parties can have at most " + cfg.partyMax + " players.";
        List<String> cool = new ArrayList<>();
        for (Player m : ps) {
            if (runOf.containsKey(m.getUniqueId())) return m.getName() + " is already in a dungeon.";
            String wn = m.getWorld().getName();
            if (m.getWorld() == world && (lobby == null || !lobby.inHall(m.getLocation()))) return m.getName() + " is in the dungeon world.";
            for (String b : cfg.blockedWorlds) if (wn.startsWith(b)) return m.getName() + " can't join from here (event/lobby).";
            if (m.isDead()) return m.getName() + " is dead.";
            long left = store.cooldownUntil(m.getUniqueId(), d.id, df.id()) - System.currentTimeMillis();
            if (left > 0 && !m.hasPermission("chickensmp.dungeons.bypass")) cool.add(m.getName() + " (" + Txt.time(left / 1000) + ")");
        }
        if (!cool.isEmpty()) return "Cooldown: " + String.join(", ", cool);
        return null;
    }

    // ------------------------------------------------------------------ party

    void partyInfo(Player p) {
        Party party = parties.of(p.getUniqueId());
        if (party == null || party.members.size() <= 1) {
            Txt.msg(p, "&fYou are not in a party. Invite friends with " + Txt.YELLOW + "/dungeon invite <player>&f.");
            return;
        }
        List<String> names = new ArrayList<>();
        for (UUID u : party.members) {
            Player m = Bukkit.getPlayer(u);
            String n = m != null ? m.getName() : Bukkit.getOfflinePlayer(u).getName();
            names.add((u.equals(party.leader) ? Txt.YELLOW + "♛ " : "&f") + n);
        }
        Txt.msg(p, "&fParty " + "&8(" + party.members.size() + "/" + cfg.partyMax + ")&f: " + String.join("&7, ", names));
    }

    private void invite(Player p, String name) {
        Player t = Bukkit.getPlayerExact(name);
        if (t == null || !p.canSee(t)) {
            Txt.msg(p, Txt.RED + "That player is not online.");
            return;
        }
        if (t.equals(p)) {
            Txt.msg(p, Txt.RED + "You can't invite yourself.");
            return;
        }
        if (runOf.containsKey(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "You can't invite while you are in a dungeon.");
            return;
        }
        Party party = parties.ensure(p.getUniqueId());
        if (!party.leader.equals(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "Only the party leader can invite.");
            return;
        }
        if (party.members.contains(t.getUniqueId())) {
            Txt.msg(p, Txt.RED + t.getName() + " is already in your party.");
            return;
        }
        if (party.members.size() >= cfg.partyMax) {
            Txt.msg(p, Txt.RED + "Your party is full (" + cfg.partyMax + ").");
            return;
        }
        parties.invite(p.getUniqueId(), t.getUniqueId());
        Txt.msg(p, "&fInvited " + Txt.YELLOW + t.getName() + " &fto your dungeon party.");
        Component accept = Txt.c(Txt.GREEN + "&l[ACCEPT]").clickEvent(ClickEvent.runCommand("/dungeon accept " + p.getName()))
            .hoverEvent(HoverEvent.showText(Txt.c("&fJoin " + p.getName() + "'s party")));
        Component deny = Txt.c(Txt.RED + "&l[DENY]").clickEvent(ClickEvent.runCommand("/dungeon deny " + p.getName()));
        t.sendMessage(Txt.c(Txt.prefix + Txt.YELLOW + p.getName() + " &finvited you to a dungeon party. ").append(accept).append(Txt.c(" ")).append(deny));
        t.playSound(t.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
    }

    private void accept(Player p, String leaderName) {
        UUID leaderId = null;
        if (leaderName != null) {
            Player l = Bukkit.getPlayerExact(leaderName);
            if (l != null) leaderId = l.getUniqueId();
        }
        if (runOf.containsKey(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "You are in a dungeon right now.");
            return;
        }
        UUID lid = parties.accept(p.getUniqueId(), leaderId);
        Party party = lid == null ? null : parties.of(lid);
        if (party == null || !party.leader.equals(lid)) {
            Txt.msg(p, Txt.RED + "You have no open invite" + (leaderName != null ? " from " + leaderName : "") + ".");
            return;
        }
        if (party.members.size() >= cfg.partyMax) {
            Txt.msg(p, Txt.RED + "That party is full.");
            return;
        }
        if (countdowns.containsKey(lid) || runOf.containsKey(lid)) {
            Txt.msg(p, Txt.RED + "That party is already in a dungeon.");
            return;
        }
        parties.join(party, p.getUniqueId());
        for (Player m : party.online()) Txt.msg(m, Txt.YELLOW + p.getName() + " &fjoined the party &8(" + party.members.size() + "/" + cfg.partyMax + ")");
    }

    void leaveParty(Player p, boolean quiet) {
        Party party = parties.leave(p.getUniqueId());
        if (party == null) {
            if (!quiet) Txt.msg(p, Txt.RED + "You are not in a party.");
            return;
        }
        BukkitTask cd = countdowns.remove(party.leader);
        if (cd != null) cd.cancel();
        if (party.leader.equals(p.getUniqueId())) {
            for (UUID u : new ArrayList<>(party.members)) {
                Player m = Bukkit.getPlayer(u);
                if (m != null) Txt.msg(m, Txt.YELLOW + p.getName() + " &fdisbanded the party.");
            }
            party.members.clear();
            if (!quiet) Txt.msg(p, "&fParty disbanded.");
        } else {
            for (Player m : party.online()) Txt.msg(m, Txt.YELLOW + p.getName() + " &fleft the party.");
            if (!quiet) Txt.msg(p, "&fYou left the party.");
        }
    }

    // ------------------------------------------------------------------ top

    void top(CommandSender s, String dungeon) {
        List<String> ids = new ArrayList<>();
        if (dungeon != null && cfg.dungeons.containsKey(dungeon)) ids.add(dungeon);
        else ids.addAll(cfg.dungeons.keySet());
        List<String> diffs = new ArrayList<>(cfg.diffs.keySet());
        for (String id : ids) {
            Cfg.Dungeon dc = cfg.dungeons.get(id);
            Txt.msg(s, "&fFastest clears of " + dc.name() + "&r&f:");
            List<Store.Entry> top = store.top(id, diffs);
            if (top.isEmpty()) s.sendMessage(Txt.c("  &7No clears yet."));
            for (int i = 0; i < Math.min(5, top.size()); i++) {
                Store.Entry e = top.get(i);
                Cfg.Diff df = cfg.diffs.get(e.diff());
                s.sendMessage(Txt.c("  " + Txt.YELLOW + "#" + (i + 1) + " &f" + e.name() + " &7- " + Txt.YELLOW + Txt.time(e.seconds()) + " &7(" + (df == null ? e.diff() : df.name()) + "&r&7)"));
            }
        }
    }

    // ------------------------------------------------------------------ commands

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        String sub = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        if (sub.equals("admin")) return admin(s, a);
        if (sub.equals("top")) {
            top(s, a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : null);
            return true;
        }
        if (!(s instanceof Player p)) {
            Txt.msg(s, "Players only. Admin: /dungeon admin <status|stop|reload|opengate|cooldown|start>");
            return true;
        }
        switch (sub) {
            case "" -> {
                if (runOf.containsKey(p.getUniqueId())) {
                    Run r = runOf.get(p.getUniqueId());
                    Txt.msg(p, "&fYou are in " + r.dc.name() + "&r&f. Use " + Txt.YELLOW + "/dungeon leave &fto give up.");
                } else if (lobby == null || lobby.inHall(p.getLocation())) menus.main(p);
                else lobby.toHall(p, false);
            }
            case "claim" -> {
                if (store.pending(p.getUniqueId()).isEmpty()) Txt.msg(p, "&fThere is nothing to claim.");
                else relics.givePending(p);
            }
            case "relics", "relic", "items" -> menus.relics(p);
            case "music", "sound" -> music.toggle(p, a.length > 1 && (a[1].equalsIgnoreCase("on") || a[1].equalsIgnoreCase("off")) ? a[1] : null);
            case "menu", "gui" -> {
                if (!runOf.containsKey(p.getUniqueId())) menus.main(p);
            }
            case "lobby", "hall", "warp", "tp" -> {
                if (lobby != null) lobby.toHall(p, false);
                else menus.main(p);
            }
            case "play", "start" -> {
                if (a.length < 3) Txt.msg(p, "&fUsage: " + Txt.YELLOW + "/dungeon play <" + String.join("|", cfg.dungeons.keySet()) + "> <" + String.join("|", cfg.diffs.keySet()) + ">");
                else tryStart(p, a[1].toLowerCase(Locale.ROOT), a[2].toLowerCase(Locale.ROOT));
            }
            case "invite" -> {
                if (a.length < 2) Txt.msg(p, "&fUsage: " + Txt.YELLOW + "/dungeon invite <player>");
                else invite(p, a[1]);
            }
            case "accept", "join" -> accept(p, a.length > 1 ? a[1] : null);
            case "deny" -> {
                parties.accept(p.getUniqueId(), a.length > 1 && Bukkit.getPlayerExact(a[1]) != null ? Bukkit.getPlayerExact(a[1]).getUniqueId() : null);
                Txt.msg(p, "&fInvite declined.");
            }
            case "party", "list" -> partyInfo(p);
            case "kick" -> {
                Party party = parties.of(p.getUniqueId());
                Player t = a.length > 1 ? Bukkit.getPlayerExact(a[1]) : null;
                UUID tu = t != null ? t.getUniqueId() : null;
                if (tu == null && a.length > 1 && party != null) {
                    for (UUID u : party.members) if (a[1].equalsIgnoreCase(Bukkit.getOfflinePlayer(u).getName())) tu = u;
                }
                if (party == null || !party.leader.equals(p.getUniqueId())) Txt.msg(p, Txt.RED + "Only the party leader can kick.");
                else if (tu == null || !party.members.contains(tu) || tu.equals(p.getUniqueId())) Txt.msg(p, Txt.RED + "That player is not in your party.");
                else if (runOf.containsKey(tu)) Txt.msg(p, Txt.RED + "You can't kick during a run.");
                else {
                    parties.leave(tu);
                    for (Player m : party.online()) Txt.msg(m, Txt.YELLOW + a[1] + " &fwas kicked from the party.");
                    if (t != null) Txt.msg(t, "&fYou were kicked from the party.");
                }
            }
            case "leave", "quit" -> {
                Run r = runOf.get(p.getUniqueId());
                if (r != null) {
                    r.remove(p.getUniqueId(), true, "&fYou left the dungeon.");
                } else leaveParty(p, false);
            }
            case "stats" -> {
                Txt.msg(p, "&fRuns: " + Txt.YELLOW + store.runs(p.getUniqueId()) + " &7┃ &fCleared: " + Txt.YELLOW + store.clears(p.getUniqueId()));
            }
            default -> Txt.msg(p, "&f/dungeon " + Txt.YELLOW + "&7[menu|lobby|relics|claim|music|play|invite|accept|leave|kick|party|top|stats]");
        }
        return true;
    }

    private boolean admin(CommandSender s, String[] a) {
        if (!s.hasPermission("chickensmp.dungeons.admin")) {
            Txt.msg(s, Txt.RED + "No permission.");
            return true;
        }
        String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "status";
        switch (sub) {
            case "status" -> {
                Txt.msg(s, "&fScreens: " + (screens.enabled() ? Txt.GREEN + "on" : Txt.RED + "off") + " &7(" + screens.count() + " players with the GUI pack, sha " + screens.shaHex.substring(0, Math.min(8, screens.shaHex.length())) + ")");
                Txt.msg(s, "&fDungeons: " + Txt.YELLOW + data.size() + " &f┃ runs: " + Txt.YELLOW + runs.size() + " &f┃ world: " + Txt.YELLOW + (world == null ? "-" : world.getName()));
                for (Run r : runs) {
                    List<String> n = new ArrayList<>();
                    for (UUID u : r.active) n.add(r.names.getOrDefault(u, "?") + "(" + r.lives.getOrDefault(u, 0) + ")");
                    long sec = r.startMs == 0 ? 0 : (System.currentTimeMillis() - r.startMs) / 1000;
                    s.sendMessage(Txt.c("  " + Txt.YELLOW + "#" + r.id + " &f" + r.d.id + " " + r.diff.id() + " slot " + r.slot + " &7" + r.state + " " + Txt.time(sec)
                        + " mobs " + r.aliveMobs() + "/" + r.spawned + " gate " + r.gateOpen + (r.boss != null ? " boss " + (int) r.boss.virtualHealth() + "/" + (int) r.boss.maxHp : "") + " &f" + n));
                }
            }
            case "stop" -> {
                String what = a.length > 2 ? a[2] : "all";
                for (Run r : new ArrayList<>(runs)) if (what.equals("all") || what.equals(String.valueOf(r.id))) r.fail("Stopped by staff.");
                Txt.msg(s, "&fStopped " + what + ".");
            }
            case "reload" -> {
                reloadConfig();
                getConfig().options().copyDefaults(true);
                saveConfig();
                reloadConfig();
                cfg = new Cfg(getConfig());
                relics.load(getConfig());
                music.load(getConfig());
                if (lobby != null) lobby.reloadPortals();
                for (String w : cfg.warnings) Txt.msg(s, Txt.RED + w);
                Txt.msg(s, "&fConfig reloaded (max-slots needs a restart).");
            }
            case "music" -> {
                if (s instanceof Player p) music.preview(p, a.length > 2 ? a[2].toLowerCase(Locale.ROOT) : "stop");
            }
            case "opengate" -> {
                for (Run r : runs) if (a.length < 3 || a[2].equals(String.valueOf(r.id))) {
                    for (String k : r.triggered.keySet()) r.triggered.put(k, true);
                    r.openGate();
                }
                Txt.msg(s, "&fGate opened.");
            }
            case "pack" -> {
                Player t = a.length > 2 ? Bukkit.getPlayerExact(a[2]) : (s instanceof Player sp ? sp : null);
                if (t != null) {
                    screens.send(t);
                    Txt.msg(s, "&fGUI pack sent to " + Txt.YELLOW + t.getName() + "&f.");
                }
            }
            case "hallsave" -> {
                if (edits == null) return true;
                edits.save(world);
                Txt.msg(s, "&fSaved " + Txt.YELLOW + edits.count() + " &fhall edits (they come back after every restart).");
            }
            case "portal" -> {
                if (!(s instanceof Player sp) || lobby == null) return true;
                if (a.length < 3) {
                    Txt.msg(s, "&fStand inside the portal opening: " + Txt.YELLOW + "/dungeon admin portal <dungeon>|remove <dungeon>");
                    return true;
                }
                if (a[2].equalsIgnoreCase("remove") && a.length > 3) {
                    getConfig().set("lobby-portals." + a[3], null);
                    saveConfig();
                    lobby.reloadPortals();
                    Txt.msg(s, "&fPortal for " + Txt.YELLOW + a[3] + " &fremoved.");
                    return true;
                }
                if (!cfg.dungeons.containsKey(a[2])) {
                    Txt.msg(s, Txt.RED + "Unknown dungeon. " + "&f" + String.join(", ", cfg.dungeons.keySet()));
                    return true;
                }
                String res = lobby.addPortal(sp, a[2]);
                Txt.msg(s, res == null ? "&fPortal for " + Txt.YELLOW + a[2] + " &fset. Walk in to test it." : Txt.RED + res);
            }
            case "debug" -> {
                debug = !debug;
                Txt.msg(s, "&fDebug log " + (debug ? Txt.GREEN + "on" : Txt.RED + "off"));
            }
            case "killboss" -> {
                for (Run r : runs) if (r.boss != null && r.boss.e != null && r.boss.e.isValid() && (a.length < 3 || a[2].equals(String.valueOf(r.id)))) r.boss.e.setHealth(0);
                Txt.msg(s, "&fDone.");
            }
            case "ability" -> {
                if (a.length < 3) {
                    Txt.msg(s, "&f/dungeon admin ability <id> &7(molten: slam fireRing beam dash pull summon eruption sweep meteors; frost: spikes nova beam twin avalanche blizzard summon crystals prison; void: beam blink bullets breath rift summon crystals sweep)");
                    return true;
                }
                int n = 0;
                for (Run r : runs) if (r.boss != null && r.boss.e != null && r.boss.e.isValid()) {
                    r.boss.forced = a[2];
                    r.boss.cd = 0;
                    n++;
                }
                Txt.msg(s, "&fForced " + Txt.YELLOW + a[2] + " &fon " + n + " boss(es).");
            }
            case "relic" -> {
                Relic r = a.length > 2 ? Relic.byId(a[2]) : null;
                Player t = a.length > 3 ? Bukkit.getPlayerExact(a[3]) : s instanceof Player sp ? sp : null;
                if (r == null && !(a.length > 2 && a[2].equalsIgnoreCase("all")) || t == null) {
                    Txt.msg(s, "&f/dungeon admin relic <id|all> [player] &7(" + String.join(", ", java.util.Arrays.stream(Relic.values()).map(Relic::id).toList()) + ")");
                    return true;
                }
                for (Relic x : r == null ? Relic.values() : new Relic[]{r}) {
                    getLogger().info(s.getName() + " gave " + t.getName() + " the relic " + x.id());
                    for (org.bukkit.inventory.ItemStack rest : t.getInventory().addItem(x.item(relics)).values()) t.getWorld().dropItem(t.getLocation(), rest);
                }
                Txt.msg(s, "&fGave " + Txt.YELLOW + (r == null ? "all relics" : r.title) + " &fto " + "&#00FC99" + t.getName() + "&f.");
            }
            case "chest" -> {
                // /dungeon admin chest <molten|frost|void> [relic|loot] [n]  (only the show, nobody gets anything)
                if (!(s instanceof Player sp)) return true;
                String st = a.length > 2 ? a[2].toLowerCase(Locale.ROOT) : "molten";
                if (!List.of("molten", "frost", "void").contains(st)) st = "molten";
                Relic r = a.length > 3 ? Relic.byId(a[3]) : null;
                int n = a.length > 4 ? Math.max(1, Math.min(4, Integer.parseInt(a[4]))) : 1;
                List<BossChest.Prize> pr = new ArrayList<>();
                List<Relic> pool = java.util.Arrays.stream(Relic.values()).filter(x -> x.theme.equals("any") || a.length < 3 || x.theme.equals(a[2].toLowerCase(Locale.ROOT))).toList();
                for (int i = 0; i < n; i++) {
                    Relic x = i == 0 && r != null ? r : a.length > 3 && a[3].equals("loot") ? null : pool.get(new java.util.Random().nextInt(pool.size()));
                    org.bukkit.inventory.ItemStack it = x == null ? cfg.roll("secret", new java.util.Random()) : x.item(relics);
                    pr.add(new BossChest.Prize(sp.getUniqueId(), sp.getName(), x, it));
                }
                org.bukkit.util.Vector dir = sp.getLocation().getDirection().setY(0).normalize();
                Location at = sp.getLocation().add(dir.clone().multiply(6));
                Location g = Relics.ground(at);
                new BossChest(this, g == null ? at : g, dir.multiply(-1), st, pr, -1, null).begin();
            }
            case "cooldown" -> {
                if (a.length < 3) {
                    Txt.msg(s, "&f/dungeon admin cooldown <player>");
                    return true;
                }
                org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(a[2]);
                store.resetCooldowns(op.getUniqueId());
                Txt.msg(s, "&fCooldowns of " + Txt.YELLOW + a[2] + " &freset.");
            }
            case "view" -> {
                if (!(s instanceof Player p) || a.length < 3) {
                    Txt.msg(s, "&f/dungeon admin view <dungeon> [slot]");
                    return true;
                }
                DungeonData d = data(a[2].toLowerCase(Locale.ROOT));
                if (d == null) {
                    Txt.msg(s, Txt.RED + "Unknown dungeon.");
                    return true;
                }
                int slot = a.length > 3 ? Integer.parseInt(a[3]) : cfg.maxSlots - 1;
                Location l = Gen.origin(world, d, slot).add(d.spawn[0] + 0.5, d.spawn[1], d.spawn[2] + 0.5);
                allowTeleport(p.getUniqueId());
                world.getChunkAtAsync(l).thenRun(() -> p.teleportAsync(l));
                Txt.msg(s, "&fTeleporting to " + d.id + " slot " + slot + " &7(not a run - no mobs)");
            }
            case "start" -> {
                // /dungeon admin start <dungeon> <difficulty> <player...>  (forced party, for tests)
                if (a.length < 5) {
                    Txt.msg(s, "&f/dungeon admin start <dungeon> <difficulty> <players...>");
                    return true;
                }
                List<Player> ps = new ArrayList<>();
                for (int i = 4; i < a.length; i++) {
                    Player p = Bukkit.getPlayerExact(a[i]);
                    if (p != null) ps.add(p);
                }
                if (ps.isEmpty()) {
                    Txt.msg(s, Txt.RED + "No players.");
                    return true;
                }
                Player lead = ps.get(0);
                parties.leave(lead.getUniqueId());
                Party party = parties.ensure(lead.getUniqueId());
                for (Player p : ps.subList(1, ps.size())) parties.join(party, p.getUniqueId());
                tryStart(lead, a[2].toLowerCase(Locale.ROOT), a[3].toLowerCase(Locale.ROOT));
            }
            default -> Txt.msg(s, "&f/dungeon admin <status|stop [id]|reload|opengate [id]|killboss [id]|ability <id>|relic <id|all> [player]|chest <style> [relic] [n]|cooldown <player>|view <dungeon> [slot]|start ...>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            out.addAll(List.of("menu", "lobby", "relics", "claim", "music", "play", "invite", "accept", "deny", "leave", "kick", "party", "top", "stats"));
            if (s.hasPermission("chickensmp.dungeons.admin")) out.add("admin");
        } else if (a.length == 2 && (a[0].equalsIgnoreCase("play") || a[0].equalsIgnoreCase("top"))) out.addAll(cfg.dungeons.keySet());
        else if (a.length == 3 && a[0].equalsIgnoreCase("play")) out.addAll(cfg.diffs.keySet());
        else if (a.length == 2 && (a[0].equalsIgnoreCase("invite") || a[0].equalsIgnoreCase("kick") || a[0].equalsIgnoreCase("accept"))) {
            for (Player p : Bukkit.getOnlinePlayers()) if (!(s instanceof Player sp) || sp.canSee(p)) out.add(p.getName());
        } else if (a.length == 2 && a[0].equalsIgnoreCase("admin") && s.hasPermission("chickensmp.dungeons.admin"))
            out.addAll(List.of("status", "stop", "reload", "opengate", "killboss", "ability", "cooldown", "view", "start", "relic", "chest", "music"));
        else if (a.length == 2 && a[0].equalsIgnoreCase("music")) out.addAll(List.of("on", "off"));
        else if (a.length == 3 && a[0].equalsIgnoreCase("admin") && a[1].equalsIgnoreCase("music")) out.addAll(List.of("lobby", "molten", "frost", "void", "stop"));
        else if (a.length == 3 && a[0].equalsIgnoreCase("admin") && a[1].equalsIgnoreCase("relic")) {
            out.add("all");
            for (Relic r : Relic.values()) out.add(r.id());
        } else if (a.length == 3 && a[0].equalsIgnoreCase("admin") && a[1].equalsIgnoreCase("chest")) out.addAll(List.of("molten", "frost", "void"));
        else if (a.length == 4 && a[0].equalsIgnoreCase("admin") && a[1].equalsIgnoreCase("relic")) for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
