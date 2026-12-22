package net.chickensmp.events;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

/** All /event menus: game picker, setup, live control panel, player lists and the player view. */
final class Menus implements Listener {
    private final EventsPlugin plugin;
    private final Map<UUID, Settings> drafts = new HashMap<>();
    private final Map<UUID, Long> confirm = new HashMap<>();

    Menus(EventsPlugin plugin) {
        this.plugin = plugin;
    }

    private static ItemStack icon(Material m, String name, String... lore) {
        return icon(m, name, java.util.Arrays.asList(lore));
    }

    /** Menu item in the EconomyCore lore layout: category, "Information", text, click lines - all in the colour of the title. */
    private static ItemStack icon(Material m, String name, List<String> lore) {
        return icon(m, "Events", name, lore);
    }

    private static ItemStack icon(Material m, String category, String name, List<String> lore) {
        return Items.icon(m, name, Text.house(name, category, lore));
    }

    private static void click(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    private static void deny(Player p, String msg) {
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
        Text.msg(p, msg);
    }

    // ------------------------------------------------------------ host: pick a game

    // pictures from the resource pack (server-config/pack/menus/build.py, ev_*)
    private static final char HOST = '\uEC10', KIT = '\uEC11', TEAMS = '\uEC12', FFA = '\uEC13', MINI = '\uEC14', COURSE = '\uEC15',
        OPEN = '\uEC16', RUN = '\uEC17', PLAYER = '\uEC18', PLAYERS = '\uEC19', PREVIEW = '\uEC1A';

    private static final GameType[] GAMES = {GameType.TEAMS, GameType.FFA, GameType.SPLEEF, GameType.SUMO, GameType.TNTRUN, GameType.PARKOUR,
        GameType.MACE, GameType.PILLARS, GameType.MURDER};

    /** Two cards per row: 0, 5, 9, 14, 18, 23 ... */
    private static int cardSlot(int i) {
        return i / 2 * 9 + i % 2 * 5;
    }

    void host(Player p) {
        Gui gui = new Gui(6, HOST, "Host an Event");
        gui.refresh = () -> renderHost(gui, p);
        renderHost(gui, p);
        gui.open(p);
        p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.5f, 1.3f);
    }

    private void renderHost(Gui gui, Player p) {
        EventGame g = plugin.current;
        for (int i = 0; i < GAMES.length; i++) gameCard(gui, p, cardSlot(i), GAMES[i], g);

        gui.set(45, icon(Material.ENDER_PEARL, "Navigation", Text.BLUE + "&lEVENT LOBBY", List.of("&7Teleport to the event lobby.", "", Text.click("Teleport"))), e -> {
            click(p);
            p.closeInventory();
            plugin.lobby.send(p);
        });
        if (g == null) {
            gui.set(49, icon(Material.GRAY_DYE, "Navigation", "&#AAAAAA&lNO EVENT RUNNING", List.of("&7Pick a game above to start one.")));
        } else {
            List<String> st = new ArrayList<>(List.of("&7Game: &f" + g.s.type.display, "&7Status: &f" + stateText(g), "&7Host: &f" + g.host));
            boolean mine = plugin.canManage(p, g);
            if (mine) { st.add(""); st.add(Text.click("Manage")); }
            gui.set(49, Items.glow(icon(Material.CLOCK, "Navigation", mine ? Text.BLUE + "&lMANAGE EVENT" : "&#AAAAAA&lEVENT RUNNING", st)),
                mine ? e -> { click(p); manage(p); } : null);
        }
        close(gui, p, 53);
    }

    private void gameCard(Gui gui, Player p, int slot, GameType t, EventGame g) {
        List<String> lore = new ArrayList<>();
        for (String a : t.about) lore.add("&7" + a);
        if (!plugin.host(p)) lore.add("&7Events left this month: &f" + plugin.quota.left(p) + "/" + plugin.quota.limit(p));
        lore.add("");
        lore.add(g == null ? Text.click("Choose") : "&#AAAAAAAn event is already running");
        gui.card(slot, icon(t.icon, t.pvp ? "PvP Battle" : "Minigame", t.title(), lore), e -> {
            if (plugin.current != null) { deny(p, "An event is already running."); return; }
            if (!plugin.host(p) && plugin.quota.left(p) <= 0) { deny(p, "You have no events left this month."); return; }
            click(p);
            Settings st = drafts.get(p.getUniqueId());
            if (st == null || st.type != t) {
                st = new Settings(t);
                st.join = plugin.getConfig().getInt("default-join-seconds", 60);
                drafts.put(p.getUniqueId(), st);
            }
            if (t.pvp) kits(p, st); else setup(p, st);
        });
    }

    private void close(Gui gui, Player p, int slot) {
        gui.set(slot, Items.model(icon(Material.PAPER, "Navigation", Text.RED + "&lCLOSE", List.of(Text.click("Close"))), "close"), e -> p.closeInventory());
    }

    private void back(Gui gui, Player p, int slot, Runnable to) {
        gui.set(slot, Items.model(icon(Material.PAPER, "Navigation", Text.RED + "&lBACK", List.of(Text.click("Go Back"))), "back"), e -> { click(p); to.run(); });
    }

    // ------------------------------------------------------------ host: pick a kit (PvP only)

    void kits(Player p, Settings st) {
        Gui gui = new Gui(6, KIT, st.type.display + " - Kit");
        Kit[] kits = Kit.values();
        for (int i = 0; i < kits.length; i++) {
            Kit k = kits[i];
            int idx = i;
            gui.card(cardSlot(i), icon(k.icon, "Kit", k.title(), List.of("&7" + String.join(" ", k.about), "", Text.click("Choose"), Text.click("See the Items", "RIGHT-CLICK"))), e -> {
                click(p);
                if (e.isRightClick()) { preview(p, k, st); return; }
                st.kit = idx;
                setup(p, st);
            });
        }
        back(gui, p, 45, () -> host(p));
        close(gui, p, 53);
        gui.open(p);
    }

    void preview(Player p, Kit k, Settings st) {
        Gui gui = new Gui(6, PREVIEW, k.display + " Kit");
        ItemStack[] c = k.contents();
        for (int i = 9; i < 36; i++) gui.set(i - 9, c[i] == null ? null : c[i].clone());
        for (int i = 0; i < 9; i++) gui.set(27 + i, c[i] == null ? null : c[i].clone());
        int[] armor = {Kit.HELMET, Kit.CHEST, Kit.LEGS, Kit.BOOTS};
        for (int i = 0; i < 4; i++) gui.set(38 + i, c[armor[i]] == null ? null : c[armor[i]].clone());
        gui.set(44, c[Kit.OFFHAND] == null ? null : c[Kit.OFFHAND].clone());
        back(gui, p, 45, () -> kits(p, st));
        gui.set(49, Items.model(icon(Material.PAPER, "Kit", Text.GREEN + "&lCHOOSE THIS KIT", List.of("&7Players can sort the items", "&7before the game starts.", "", Text.click("Choose"))), "confirm"), e -> {
            click(p);
            st.kit = k.ordinal();
            setup(p, st);
        });
        close(gui, p, 53);
        gui.open(p);
    }

    // ------------------------------------------------------------ host: settings

    void setup(Player p, Settings st) {
        GameType t = st.type;
        char pic = t == GameType.TEAMS ? TEAMS : t == GameType.FFA ? FFA : t == GameType.PARKOUR ? COURSE : MINI;
        Gui gui = new Gui(t.pvp ? 6 : 5, pic, t.pvp ? t.display + " - " + Kit.values()[st.kit].display.replace("Vanilla (Crystal)", "Crystal") : t.display);
        renderSetup(gui, p, st);
        gui.open(p);
    }

    private void renderSetup(Gui gui, Player p, Settings st) {
        gui.clearActions();
        GameType t = st.type;
        int row = 0;
        if (t.pvp) {
            option(gui, p, st, 3, 3, !st.arena, "Map", "Vanilla", () -> st.arena = false, "A fresh random world.", "Build and dig anywhere in the border.");
            option(gui, p, st, 6, 3, st.arena, "Map", "Arena", () -> st.arena = true, "The ChickenSMP colosseum.", "Only placed blocks can break.");
            row = 1;
        }
        String[] sizes = t == GameType.PARKOUR ? new String[]{"Short", "Medium", "Long"} : Settings.SIZES;
        String[] blocks = !t.pvp ? null : st.arena ? new String[]{"60", "80", "104"} : new String[]{"110", "170", "240"};
        for (int i = 0; i < 3; i++) {
            int v = i;
            option(gui, p, st, row * 9 + 3 + i * 2, 2, st.size == i, t == GameType.PARKOUR ? "Length" : "Size", sizes[i], () -> st.size = v,
                blocks == null ? new String[]{t == GameType.PARKOUR ? "How long the course is." : "How big the arena is."}
                    : new String[]{(st.arena ? "Arena: &f" : "Border: &f") + blocks[i] + " blocks", "Shrinks during the game."});
        }
        row++;
        for (int i = 0; i < Settings.JOIN_TIMES.length; i++) {
            int v = Settings.JOIN_TIMES[i];
            option(gui, p, st, row * 9 + 3 + i * 2, 2, st.join == v, "Join time", v + " seconds", () -> st.join = v, "Time to join" + (t.pvp ? " and sort the kit." : " before the start."));
        }
        row++;
        for (int i = 0; i < Settings.MAX_PLAYERS.length; i++) {
            int v = Settings.MAX_PLAYERS[i];
            option(gui, p, st, row * 9 + 3 + i, 1, st.maxPlayers == v, "Max players", v == 0 ? "No limit" : v + " players", () -> st.maxPlayers = v, "Joining closes when it is full.");
        }
        row++;
        boolean teams = t == GameType.TEAMS, staff = plugin.host(p);
        if (teams) for (int i = 2; i <= 4; i++) {
            int v = i;
            option(gui, p, st, row * 9 + i, 1, st.teams == v, "Teams", v + " teams", () -> st.teams = v, "Players are split evenly.");
        }
        if (!staff) st.prize = false;
        String prize = plugin.getConfig().getString("prize-text", "&fyes");
        option(gui, p, st, row * 9 + (teams ? 7 : 3), teams ? 1 : 3, st.prize, "Prize", "Prize on", () -> { if (staff) st.prize = true; else deny(p, "Only staff events have prizes."); },
            staff ? prize : "Only staff events have prizes.");
        option(gui, p, st, row * 9 + (teams ? 8 : 6), teams ? 1 : 3, !st.prize, "Prize", "Prize off", () -> st.prize = false, "Just for fun.");
        row++;

        List<String> sum = new ArrayList<>();
        if (t.pvp) sum.add("&7Kit: &f" + Kit.values()[st.kit].display);
        if (t.pvp) sum.add("&7Map: &f" + (st.arena ? "Arena" : "Vanilla"));
        sum.add("&7" + (t == GameType.PARKOUR ? "Length" : "Size") + ": &f" + sizes[st.size]);
        sum.add("&7Join time: &f" + st.join + " seconds");
        sum.add("&7Max players: &f" + (st.maxPlayers == 0 ? "No limit" : st.maxPlayers));
        if (teams) sum.add("&7Teams: &f" + st.teams);
        sum.add("&7Prize: &f" + (st.prize ? "On" : "Off"));
        if (!staff) sum.add("&7Events left this month: &f" + plugin.quota.left(p));
        sum.add("");
        sum.add(Text.click("Start"));
        ItemStack start = Items.model(icon(Material.PAPER, t.display, Text.GREEN + "&lSTART EVENT", sum), "none");
        for (int i = 2; i < 7; i++) gui.set(row * 9 + i, start, e -> {
            if (plugin.current != null) { deny(p, "An event is already running."); return; }
            if (!staff && plugin.quota.left(p) <= 0) { deny(p, "You have no events left this month."); return; }
            p.closeInventory();
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.4f);
            plugin.create(p, st);
        });
        back(gui, p, row * 9, () -> { if (t.pvp) kits(p, st); else host(p); });
        close(gui, p, row * 9 + 8);
    }

    private void option(Gui gui, Player p, Settings st, int slot, int width, boolean chosen, String setting, String value, Runnable pick, String... info) {
        List<String> lore = new ArrayList<>();
        for (String i : info) lore.add("&7" + i);
        lore.add("");
        lore.add(chosen ? Text.GREEN + "✔ &fSelected" : Text.click("Select"));
        gui.option(slot, width, chosen, icon(Material.PAPER, setting, (chosen ? Text.GREEN : Text.BLUE) + "&l" + value.toUpperCase(java.util.Locale.ROOT), lore), e -> {
            click(p);
            pick.run();
            renderSetup(gui, p, st);
        });
    }

    // ------------------------------------------------------------ host: control panel

    static String stateText(EventGame g) {
        return switch (g.state) {
            case BUILDING -> "preparing the map";
            case OPEN -> "joining (" + g.joinLeft + "s, " + g.countPlaying() + " players)";
            case COUNTDOWN -> "starting";
            case RUNNING -> (g.paused ? "paused" : "running") + " (" + g.alive().size() + " alive, " + Text.time(g.secondsLeft()) + " left)";
            case ENDING -> "finished";
            case DONE -> "closed";
        };
    }

    private static boolean fighting(EventGame g) {
        return g.state == EventGame.State.RUNNING || g.state == EventGame.State.ENDING;
    }

    void manage(Player p) {
        EventGame g = plugin.current;
        if (!plugin.canManage(p, g)) { deny(p, "Only the host can manage this event."); return; }
        boolean run = fighting(g);
        Gui gui = new Gui(5, run ? RUN : OPEN, "Manage " + g.s.type.display);
        gui.refresh = () -> {
            EventGame now = plugin.current;
            if (now == null) { p.closeInventory(); return; }
            if (now != g || fighting(now) != run) { manage(p); return; } // other buttons once the game runs
            renderManage(gui, p, now, run);
        };
        renderManage(gui, p, g, run);
        gui.open(p);
    }

    private void renderManage(Gui gui, Player p, EventGame g, boolean run) {
        boolean open = g.state == EventGame.State.OPEN, running = g.state == EventGame.State.RUNNING, staff = plugin.host(p);
        if (!run) {
            gui.card(0, button(Material.LIME_DYE, Text.GREEN + "&lSTART NOW", open, "&7Skips the rest of the join time."), e -> {
                if (!open(p, g)) return;
                if (g.countPlaying() < g.minPlayers()) { deny(p, "At least " + g.minPlayers() + " players are needed."); return; }
                click(p);
                g.startCountdown();
            });
            gui.card(5, button(Material.CLOCK, Text.YELLOW + "&l+30 SECONDS", open, "&7More time to join.", "&7Time left: &f" + g.joinLeft + "s"), e -> {
                if (!open(p, g)) return;
                click(p);
                g.joinLeft += 30;
            });
            gui.card(9, button(g.locked ? Material.IRON_DOOR : Material.OAK_DOOR, Text.BLUE + "&lJOINING", open,
                "&7Joining: " + (g.locked ? Text.RED + "Closed" : Text.GREEN + "Open"), g.locked ? "&7Click to let players join again." : "&7Click so nobody else can join."), e -> {
                click(p);
                g.locked = !g.locked;
                renderManage(gui, p, g, run);
            });
            gui.card(14, button(Material.BELL, Text.BLUE + "&lANNOUNCE", open, "&7Sends the join message again."), e -> {
                if (!open(p, g)) return;
                click(p);
                g.announce(false);
            });
        } else {
            gui.card(0, staffButton(staff, g.paused ? Material.MAGMA_CREAM : Material.BLUE_ICE, Text.BLUE + (g.paused ? "&lRESUME" : "&lPAUSE"), running,
                g.paused ? "&7Continues the game." : "&7Freezes all players and the timer."), e -> {
                if (!running(p, g, staff)) return;
                click(p);
                g.setPaused(!g.paused);
                renderManage(gui, p, g, run);
            });
            gui.card(5, staffButton(staff, Material.GOLDEN_APPLE, Text.GREEN + "&lHEAL ALL", running, "&7Full health for everyone alive."), e -> {
                if (!running(p, g, staff)) return;
                click(p);
                g.healAll();
            });
            gui.card(9, staffButton(staff, Material.CHEST, Text.BLUE + "&lREKIT ALL", running, "&7Fresh kit for everyone alive."), e -> {
                if (!running(p, g, staff)) return;
                click(p);
                int n = 0;
                for (Participant pa : g.alive()) if (g.rekit(pa)) n++;
                Text.msg(p, "Gave " + n + " players a new kit.");
            });
            gui.card(14, staffButton(staff, Material.TOTEM_OF_UNDYING, Text.GREEN + "&lREVIVE ALL", running && !g.mode.race(), "&7Everyone who is out comes back."), e -> {
                if (!running(p, g, staff)) return;
                if (g.mode.race()) { deny(p, "Nobody can be out in this game."); return; }
                click(p);
                int n = 0;
                for (Participant pa : new ArrayList<>(g.players.values())) if (g.revive(pa)) n++;
                Text.msg(p, "Revived " + n + " players.");
            });
            gui.card(27, button(Material.GOLD_BLOCK, Text.YELLOW + "&lEND NOW", running, "&7Ends the game now.", "&7The best players win and get the prize.", "&fNeeds a second click."), e -> {
                if (g.state != EventGame.State.RUNNING) { deny(p, "The game is not running."); return; }
                if (!confirmed(p, "end")) { deny(p, "Click again to end the game now."); return; }
                click(p);
                g.timeUp();
            });
        }
        boolean inside = g.inSession(p.getUniqueId());
        gui.card(18, button(inside ? Material.RED_DYE : Material.ENDER_EYE, inside ? Text.RED + "&lLEAVE EVENT" : Text.BLUE + "&lSPECTATE",
            g.state != EventGame.State.BUILDING, inside ? "&7Brings you back with your items." : "&7Fly around the arena.", "&7Your items are saved."), e -> {
            click(p);
            p.closeInventory();
            if (g.inSession(p.getUniqueId())) g.leave(p, false, false);
            else {
                String err = g.spectate(p);
                if (err != null) Text.msg(p, err);
            }
        });
        int out = 0;
        for (Participant pa : g.players.values()) if (!pa.alive && !pa.left) out++;
        gui.card(23, button(Material.PLAYER_HEAD, Text.MINT + "&lPLAYERS", true, "&7Playing: &f" + g.countPlaying() + (g.s.maxPlayers > 0 ? "/" + g.s.maxPlayers : ""),
            "&7Alive: &f" + g.alive().size(), "&7Out: &f" + out, "&7Watching: &f" + g.watchers.size(), staff ? "&7Revive, rekit, knock out or kick someone." : "&7Kick someone from your event."), e -> { click(p); list(p); });
        gui.card(32, button(Material.TNT, Text.RED + "&lCANCEL EVENT", true, "&7Stops everything without a prize.", "&7Everyone gets their items back.", "&fNeeds a second click."), e -> {
            if (!confirmed(p, "cancel")) { deny(p, "Click again to cancel the event."); return; }
            p.closeInventory();
            g.cancel("Cancelled by " + p.getName() + ".");
        });
        back(gui, p, 36, () -> host(p));
        List<String> head = new ArrayList<>(List.of("&7Status: &f" + stateText(g)));
        if (g.mode != null && g.mode.kit() != null) head.add("&7Kit: &f" + g.mode.kit().display);
        head.add("&7Host: &f" + g.host);
        gui.set(40, Items.glow(icon(g.s.type.icon, "Event", g.s.type.title(), head)));
        close(gui, p, 44);
    }

    private boolean open(Player p, EventGame g) {
        if (g.state == EventGame.State.OPEN) return true;
        deny(p, "Only while players are joining.");
        return false;
    }

    private boolean running(Player p, EventGame g, boolean staff) {
        if (!staff) { deny(p, "Only staff can use this."); return false; }
        if (g.state == EventGame.State.RUNNING) return true;
        deny(p, "The game is not running.");
        return false;
    }

    private boolean confirmed(Player p, String what) {
        String key = p.getUniqueId() + what;
        Long t = confirm.get(UUID.nameUUIDFromBytes(key.getBytes()));
        long now = System.currentTimeMillis();
        if (t != null && now - t < 5000) {
            confirm.remove(UUID.nameUUIDFromBytes(key.getBytes()));
            return true;
        }
        confirm.put(UUID.nameUUIDFromBytes(key.getBytes()), now);
        return false;
    }

    private static ItemStack button(Material m, String name, boolean available, String... info) {
        List<String> lore = new ArrayList<>(java.util.Arrays.asList(info));
        lore.add("");
        lore.add(available ? Text.click("Use") : "&#AAAAAANot available right now");
        return icon(available ? m : Material.GRAY_DYE, "Event", available ? name : "&#AAAAAA&l" + Text.plain(name), lore);
    }

    /** Rank hosts run their own event but can't change the fight itself. */
    private static ItemStack staffButton(boolean staff, Material m, String name, boolean available, String... info) {
        return staff ? button(m, name, available, info)
            : icon(Material.GRAY_DYE, "Event", "&#AAAAAA&l" + Text.plain(name), List.of("&7Only staff can use this.", "", "&#AAAAAASTAFF ONLY"));
    }

    // ------------------------------------------------------------ host: players

    /** Everyone in the event; a click opens what can be done with that player. */
    void list(Player p) {
        Gui gui = new Gui(6, PLAYERS, "Event Players");
        gui.refresh = () -> renderList(gui, p);
        renderList(gui, p);
        gui.open(p);
    }

    private void renderList(Gui gui, Player p) {
        gui.clearActions();
        for (int i = 0; i < 45; i++) gui.set(i, null);
        EventGame g = plugin.current;
        int slot = 0;
        if (g != null) for (Participant pa : g.players.values()) {
            if (pa.left) continue;
            if (slot >= 45) break;
            List<String> lore = playerInfo(g, pa);
            lore.add("");
            lore.add(Text.click("Manage"));
            gui.set(slot++, playerHead(pa, lore), e -> { click(p); player(p, pa); });
        }
        if (slot == 0) gui.set(22, icon(Material.GRAY_DYE, "Event", "&#AAAAAA&lNOBODY HERE", List.of("&7No player is in the event right now.")));
        back(gui, p, 45, () -> { if (plugin.current == null) host(p); else manage(p); });
        close(gui, p, 53);
    }

    private static List<String> playerInfo(EventGame g, Participant pa) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Status: " + (pa.alive ? Text.GREEN + "Playing" : Text.RED + "Out"));
        if (pa.team >= 0) lore.add("&7Team: " + FightMode.teamName(pa.team));
        if (g.s.type.pvp) lore.add("&7Kills: &f" + pa.kills);
        if (g.s.type == GameType.PARKOUR) lore.add("&7Checkpoint: &f" + pa.checkpoint);
        return lore;
    }

    private static ItemStack playerHead(Participant pa, List<String> lore) {
        Player online = pa.player();
        String name = Text.MINT + "&l" + pa.name;
        return Items.head(online != null ? online : Bukkit.getOfflinePlayer(pa.id), name, Text.house(name, "Event Player", lore));
    }

    private void player(Player p, Participant pa) {
        EventGame g = plugin.current;
        if (g == null) { host(p); return; }
        Gui gui = new Gui(3, PLAYER, pa.name);
        gui.refresh = () -> {
            if (plugin.current != g || pa.left) { if (plugin.current == null) p.closeInventory(); else list(p); return; }
            renderPlayerActions(gui, p, g, pa);
        };
        renderPlayerActions(gui, p, g, pa);
        gui.open(p);
    }

    private void renderPlayerActions(Gui gui, Player p, EventGame g, Participant pa) {
        boolean running = g.state == EventGame.State.RUNNING, staff = plugin.host(p);
        gui.card(0, staffButton(staff, Material.TOTEM_OF_UNDYING, Text.GREEN + "&lREVIVE", running && !pa.alive && !g.mode.race(), "&7Brings the player back into the game."), e -> {
            if (!running(p, g, staff)) return;
            if (g.revive(pa)) { click(p); Text.msg(p, "Revived " + Text.MINT + pa.name + "&f."); } else deny(p, pa.name + " can't be revived.");
            renderPlayerActions(gui, p, g, pa);
        });
        gui.card(5, staffButton(staff, Material.CHEST, Text.BLUE + "&lREKIT", running && pa.alive, "&7Gives the player a fresh kit."), e -> {
            if (!running(p, g, staff)) return;
            if (g.rekit(pa)) { click(p); Text.msg(p, "New kit for " + Text.MINT + pa.name + "&f."); } else deny(p, pa.name + " is not playing.");
        });
        gui.card(9, staffButton(staff, Material.WITHER_ROSE, Text.RED + "&lKNOCK OUT", running && pa.alive, "&7Puts the player out of the game.", "&7They can still watch."), e -> {
            if (!running(p, g, staff)) return;
            if (!pa.alive) { deny(p, pa.name + " is already out."); return; }
            click(p);
            g.eliminate(pa, null, "removed by staff");
            if (plugin.current == g) renderPlayerActions(gui, p, g, pa);
        });
        gui.card(14, button(Material.IRON_BOOTS, Text.RED + "&lKICK", true, "&7Removes the player from the event.", "&7They get their items back."), e -> {
            Player t = pa.player();
            if (t == null) { deny(p, pa.name + " is offline."); return; }
            click(p);
            g.kick(t);
            Text.msg(p, "Removed " + Text.MINT + pa.name + "&f.");
            list(p);
        });
        back(gui, p, 18, () -> list(p));
        gui.set(22, playerHead(pa, playerInfo(g, pa)));
        close(gui, p, 26);
    }

    // ------------------------------------------------------------ players

    void player(Player p) {
        Gui gui = new Gui(3, "Events");
        gui.refresh = () -> renderPlayer(gui, p);
        renderPlayer(gui, p);
        gui.open(p);
    }

    private void renderPlayer(Gui gui, Player p) {
        gui.clearActions();
        for (int i = 0; i < gui.size(); i++) gui.set(i, null);
        gui.frame();
        EventGame g = plugin.current;
        if (g == null) {
            gui.set(13, icon(Material.BARRIER, Text.RED + "&lNO EVENT RIGHT NOW", "&7Events are announced in chat.", "&7Check back later."));
            gui.fill();
            return;
        }
        List<String> lore = new ArrayList<>();
        for (String a : g.s.type.about) lore.add("&7" + a);
        lore.add("");
        lore.add("&7Status: &f" + stateText(g));
        if (g.s.prize) lore.add("&7Prize: " + plugin.getConfig().getString("prize-text", "&fyes"));
        gui.set(4, Items.glow(icon(g.s.type.icon, g.s.type.title(), lore)));
        boolean inside = g.inSession(p.getUniqueId());
        if (inside) {
            gui.set(13, icon(Material.RED_DYE, Text.RED + "&lLEAVE EVENT", "&7You get your items back.", "", Text.click("Leave")), e -> {
                p.closeInventory();
                g.leave(p, false, false);
            });
        } else if (g.state == EventGame.State.OPEN) {
            gui.set(11, Items.glow(icon(Material.EMERALD, Text.GREEN + "&lJOIN", "&7Your items are kept safe", "&7and come back after the event.", "", Text.click("Join"))), e -> {
                p.closeInventory();
                String err = g.join(p);
                if (err != null) deny(p, err);
            });
            gui.set(15, icon(Material.ENDER_EYE, Text.BLUE + "&lSPECTATE", "&7Watch without playing.", "", Text.click("Watch")), e -> {
                p.closeInventory();
                String err = g.spectate(p);
                if (err != null) deny(p, err);
            });
        } else {
            gui.set(13, icon(Material.ENDER_EYE, Text.BLUE + "&lSPECTATE", "&7The game has started -", "&7you can still watch.", "", Text.click("Watch")), e -> {
                p.closeInventory();
                String err = g.spectate(p);
                if (err != null) deny(p, err);
            });
        }
        gui.fill();
    }

    // ------------------------------------------------------------ plumbing

    void refreshOpen() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Gui gui && gui.refresh != null) {
                try {
                    gui.refresh.run();
                } catch (Throwable t) {
                    plugin.getLogger().warning("Menu refresh failed: " + t);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Gui gui)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        if (!(e.getWhoClicked() instanceof Player)) return;
        try {
            gui.click(e);
        } catch (Throwable t) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "Menu click failed", t);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Gui) e.setCancelled(true);
    }
}
