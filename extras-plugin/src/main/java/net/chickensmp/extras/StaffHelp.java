package net.chickensmp.extras;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static net.chickensmp.extras.Extras.c;

/** /staffhelp: every staff command the player is allowed to use, grouped, clickable. */
final class StaffHelp {
    private record Entry(String cat, String usage, String desc, String perm) {}

    static final String PRE = "&#00A4FC&lSTAFF &r&7» &f";
    private static final Map<String, String> CATS = new LinkedHashMap<>();
    static {
        CATS.put("punish", "Punish");
        CATS.put("lookup", "Look up");
        CATS.put("tools", "Staff tools");
        CATS.put("teleport", "Teleport");
        CATS.put("server", "Server & events");
        CATS.put("admin", "Admin");
    }

    private static final List<Entry> ALL = List.of(
        // punish (ChickenSMPAC checks chickensmpac.<command>)
        new Entry("punish", "/punish <player>", "Punishment menu with ready reasons", "chickensmpac.punish"),
        new Entry("punish", "/warn <player> <reason>", "Warn a player", "chickensmpac.warn"),
        new Entry("punish", "/mute <player> [time] <reason>", "Mute a player (time like 1h, 1d)", "chickensmpac.mute"),
        new Entry("punish", "/tempmute <player> <time> <reason>", "Mute for a set time", "chickensmpac.tempmute"),
        new Entry("punish", "/kick <player> <reason>", "Kick a player", "chickensmpac.kick"),
        new Entry("punish", "/tempban <player> <time> <reason>", "Ban for a set time", "chickensmpac.tempban"),
        new Entry("punish", "/ban <player> [time] <reason>", "Ban a player", "chickensmpac.ban"),
        new Entry("punish", "/ipban <player|ip> <reason>", "Ban an IP address", "chickensmpac.ipban"),
        new Entry("punish", "/banhammer", "Get the Banhammer mace (right-click = mode)", "chickensmp.acplus.banhammer"),
        new Entry("punish", "/unmute <player>", "Unmute a player", "chickensmpac.unmute"),
        new Entry("punish", "/unban <player|ip>", "Unban a player or IP", "chickensmpac.unban"),
        new Entry("punish", "/unwarn <id>", "Remove a warning (ID from /warns)", "chickensmpac.unwarn"),
        new Entry("punish", "/unpunish <id>", "Revoke any punishment by its ID", "chickensmpac.unpunish"),
        // look up
        new Entry("lookup", "/history <player>", "All punishments of a player", "chickensmpac.history"),
        new Entry("lookup", "/check <player>", "Is the player banned or muted right now?", "chickensmpac.check"),
        new Entry("lookup", "/warns <player>", "Warnings of a player with their IDs", "chickensmpac.warns"),
        new Entry("lookup", "/alts <player>", "Accounts on the same IP", "chickensmpac.alts"),
        new Entry("lookup", "/banlist", "All active bans", "chickensmpac.banlist"),
        new Entry("lookup", "/staffhistory <staff>", "Punishments a staff member gave", "chickensmpac.staffhistory"),
        new Entry("lookup", "/reports", "Open player reports", "chickensmpac.reports.review"),
        new Entry("lookup", "/sus", "Players the anticheat flags often", "chickensmp.acplus.sus"),
        new Entry("lookup", "/realname <nick>", "Real name behind a nickname", "chickensmp.support.see"),
        // tools
        new Entry("tools", "/support", "Players call you with /support - click TP or CLAIM", "chickensmp.support.see"),
        new Entry("tools", "/staffchat [message]", "Staff chat (toggle or send)", "chickensmpac.staffchat"),
        new Entry("tools", "/staff", "Staff mode: spectator + hidden, back on exit", "chickensmp.acplus.staff"),
        new Entry("tools", "/vanish", "Become invisible to players", "chickensmpac.vanish"),
        new Entry("tools", "/freeze <player>", "Freeze a player for a screenshare", "chickensmpac.freeze"),
        new Entry("tools", "/invsee <player>", "Look into a player's inventory", "chickensmpac.invsee.use"),
        new Entry("tools", "/ecsee <player>", "Look into a player's ender chest", "chickensmp.enderchest.see"),
        new Entry("tools", "/spy <player>", "See a player's chat, messages and commands", "chickensmpac.spy"),
        new Entry("tools", "/grim alerts", "Anticheat alerts on/off", "grim.alerts"),
        new Entry("tools", "/chat clear", "Clear the chat for everyone", "chickensmpac.chat.clear"),
        new Entry("tools", "/chat pause", "Pause the chat", "chickensmpac.chat.pause"),
        new Entry("tools", "/nick <player> <name|off>", "Change or remove someone's nickname", "chickensmp.nick.others"),
        new Entry("tools", "/refund <player>", "Give back items from a death/inventory snapshot", "chickensmpac.refund"),
        new Entry("tools", "/fakebase", "Spawn an x-ray trap base", "chickensmpac.fakebase"),
        // teleport + utils
        new Entry("teleport", "/tp <player>", "Teleport to a player", "chickensmpac.tp"),
        new Entry("teleport", "/tphere <player>", "Teleport a player to you", "chickensmpac.tphere"),
        new Entry("teleport", "/tppos <x> <y> <z>", "Teleport to coordinates", "chickensmpac.tppos"),
        new Entry("teleport", "/back", "Back to your last spot", "chickensmpac.back"),
        new Entry("teleport", "/randomtp", "Teleport to a random online player", "chickensmpac.randomtp"),
        new Entry("teleport", "/near", "Players near you", "chickensmpac.near"),
        new Entry("teleport", "/gmsp", "Spectator mode", "chickensmpac.gamemode.spectator"),
        new Entry("teleport", "/gmc", "Creative mode", "chickensmpac.gamemode.creative"),
        new Entry("teleport", "/gms", "Survival mode", "chickensmpac.gamemode.survival"),
        new Entry("teleport", "/fly", "Flight on/off", "chickensmpac.fly"),
        new Entry("teleport", "/speed <1-10>", "Walk/fly speed", "chickensmpac.speed"),
        new Entry("teleport", "/heal", "Heal fully", "chickensmpac.heal"),
        new Entry("teleport", "/feed", "Fill hunger", "chickensmpac.feed"),
        new Entry("teleport", "/repair", "Repair the item in your hand", "chickensmpac.repair"),
        // server + events
        new Entry("server", "/event host", "Host an event (games, kits, prizes)", "chickensmp.events.host"),
        new Entry("server", "/announce <text>", "Announcement with title + sound", "chickensmpac.announce"),
        new Entry("server", "/broadcast <text>", "Message in chat for everyone", "chickensmpac.broadcast"),
        new Entry("server", "/cutscene event [text]", "Event cutscene for everyone", "chickensmp.acplus.cutscene"),
        new Entry("server", "/claimkeys start <key> <amount>", "Key drop: players type W to claim", "chickensmp.extras.admin"),
        new Entry("server", "/chickentoken give <player>", "Give a Chicken Token", "chickensmp.extras.admin"),
        new Entry("server", "/ke give <player> <effect>", "Give a kill effect", "killeffects.admin"),
        new Entry("server", "/dungeon admin", "Dungeon admin tools", "chickensmp.dungeons.admin"),
        // admin
        new Entry("admin", "/admin", "Admin menu: ranks, money, shards, tools, key all", "chickensmp.admin.use"),
        new Entry("admin", "/tabgroups reload", "Reload the tab rank groups", "chickensmp.tabgroups.admin"),
        new Entry("admin", "/cmdfilter dump", "Check which commands players see", "chickensmp.acplus.cmdfilter"),
        new Entry("admin", "/stockholo set", "Place the stock hologram", "chickensmp.acplus.stockholo"),
        new Entry("admin", "/guiclean status", "Glass pane remover on/off", "chickensmp.guiclean.admin")
    );

    private static boolean can(Player p, Entry e) {
        String name = e.usage.substring(1).split(" ")[0];
        if (Bukkit.getCommandMap().getCommand(name) == null && !name.equals("support")) return false; // plugin not installed
        return p.hasPermission(e.perm);
    }

    static List<Entry> visible(Player p) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ALL) if (can(p, e)) out.add(e);
        return out;
    }

    static List<String> cats() {
        List<String> l = new ArrayList<>(CATS.keySet());
        l.add("all");
        return l;
    }

    static void show(Player p, String[] a) {
        List<Entry> mine = visible(p);
        if (mine.isEmpty()) { p.sendMessage(c(PRE + "&cYou don't have any staff commands.")); return; }
        Map<String, List<Entry>> by = new LinkedHashMap<>();
        for (String k : CATS.keySet()) by.put(k, new ArrayList<>());
        for (Entry e : mine) by.get(e.cat).add(e);
        by.values().removeIf(List::isEmpty);

        String want = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : null;
        if (want != null && !want.equals("all") && !by.containsKey(want)) {
            for (String k : by.keySet()) if (CATS.get(k).toLowerCase(Locale.ROOT).startsWith(want)) { want = k; break; }
        }
        if (want != null && !want.equals("all") && !by.containsKey(want)) want = null;

        p.sendMessage(Component.empty());
        p.sendMessage(c(PRE + "You can use &#FCE300" + mine.size() + " &fstaff commands."));
        // category buttons
        Component row = c(" ");
        for (Map.Entry<String, List<Entry>> en : by.entrySet()) {
            boolean on = en.getKey().equals(want);
            row = row.append(c((on ? "&#00A4FC&l" : "&7") + "[" + CATS.get(en.getKey()) + " &#FCE300" + en.getValue().size() + (on ? "&#00A4FC&l" : "&7") + "]")
                    .hoverEvent(HoverEvent.showText(c("&fShow &#00A4FC" + CATS.get(en.getKey()))))
                    .clickEvent(ClickEvent.runCommand("/staffhelp " + en.getKey())))
                .append(c(" "));
        }
        row = row.append(c(("all".equals(want) ? "&#00A4FC&l" : "&7") + "[All]")
            .hoverEvent(HoverEvent.showText(c("&fShow everything")))
            .clickEvent(ClickEvent.runCommand("/staffhelp all")));
        p.sendMessage(row);
        if (want == null) {
            p.sendMessage(c(" &7Click a category, or use &f/staffhelp <category>&7."));
            if (p.hasPermission("chickensmpac.silent")) p.sendMessage(c(" &7Tip: add &f-s &7to a punishment to keep it silent."));
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
            return;
        }
        for (Map.Entry<String, List<Entry>> en : by.entrySet()) {
            if (!want.equals("all") && !want.equals(en.getKey())) continue;
            p.sendMessage(c(" &8&l" + CATS.get(en.getKey()).toUpperCase(Locale.ROOT)));
            for (Entry e : en.getValue()) {
                int sp = e.usage.indexOf(' ');
                String cmd = sp < 0 ? e.usage : e.usage.substring(0, sp), args = sp < 0 ? "" : e.usage.substring(sp);
                String suggest = cmd + (args.isEmpty() ? "" : " ");
                if (cmd.equals("/support")) suggest = "/support ";
                p.sendMessage(c("  &#00A4FC" + cmd + "&7" + args + " &8» &f" + e.desc)
                    .hoverEvent(HoverEvent.showText(c("&f" + e.desc + "\n&7Click to type &#00A4FC" + cmd)))
                    .clickEvent(ClickEvent.suggestCommand(suggest)));
            }
        }
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }
}
