package net.chickensmp.extras;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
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
    record Entry(String cat, String usage, String desc, String perm, Material icon) {}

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
        new Entry("punish", "/punish <player>", "Punishment menu with ready reasons", "chickensmpac.punish", Material.ANVIL),
        new Entry("punish", "/warn <player> <reason>", "Warn a player", "chickensmpac.warn", Material.YELLOW_DYE),
        new Entry("punish", "/mute <player> [time] <reason>", "Mute a player (time like 1h, 1d)", "chickensmpac.mute", Material.GRAY_DYE),
        new Entry("punish", "/tempmute <player> <time> <reason>", "Mute for a set time", "chickensmpac.tempmute", Material.CLOCK),
        new Entry("punish", "/kick <player> <reason>", "Kick a player", "chickensmpac.kick", Material.LEATHER_BOOTS),
        new Entry("punish", "/tempban <player> <time> <reason>", "Ban for a set time", "chickensmpac.tempban", Material.IRON_BARS),
        new Entry("punish", "/ban <player> [time] <reason>", "Ban a player", "chickensmpac.ban", Material.BARRIER),
        new Entry("punish", "/ipban <player|ip> <reason>", "Ban an IP address", "chickensmpac.ipban", Material.STRUCTURE_VOID),
        new Entry("punish", "/banhammer", "Get the Banhammer mace (right-click = mode)", "chickensmp.acplus.banhammer", Material.MACE),
        new Entry("punish", "/unmute <player>", "Unmute a player", "chickensmpac.unmute", Material.LIME_DYE),
        new Entry("punish", "/unban <player|ip>", "Unban a player or IP", "chickensmpac.unban", Material.EMERALD),
        new Entry("punish", "/unwarn <id>", "Remove a warning (ID from /warns)", "chickensmpac.unwarn", Material.MILK_BUCKET),
        new Entry("punish", "/unpunish <id>", "Revoke any punishment by its ID", "chickensmpac.unpunish", Material.TOTEM_OF_UNDYING),
        // look up
        new Entry("lookup", "/history <player>", "All punishments of a player", "chickensmpac.history", Material.BOOK),
        new Entry("lookup", "/check <player>", "Is the player banned or muted right now?", "chickensmpac.check", Material.SPYGLASS),
        new Entry("lookup", "/warns <player>", "Warnings of a player with their IDs", "chickensmpac.warns", Material.WRITABLE_BOOK),
        new Entry("lookup", "/alts <player>", "Accounts on the same IP", "chickensmpac.alts", Material.ARMOR_STAND),
        new Entry("lookup", "/banlist", "All active bans", "chickensmpac.banlist", Material.IRON_CHAIN),
        new Entry("lookup", "/staffhistory <staff>", "Punishments a staff member gave", "chickensmpac.staffhistory", Material.KNOWLEDGE_BOOK),
        new Entry("lookup", "/reports", "Open player reports", "chickensmpac.reports.review", Material.WRITTEN_BOOK),
        new Entry("lookup", "/sus", "Players the anticheat flags often", "chickensmp.acplus.sus", Material.OBSERVER),
        new Entry("lookup", "/realname <nick>", "Real name behind a nickname", "chickensmp.support.see", Material.NAME_TAG),
        // tools
        new Entry("tools", "/support", "Players call you with /support - click TP or CLAIM", "chickensmp.support.see", Material.BELL),
        new Entry("tools", "/staffchat [message]", "Staff chat (toggle or send)", "chickensmpac.staffchat", Material.OAK_HANGING_SIGN),
        new Entry("tools", "/staff", "Staff mode: spectator + hidden, back on exit", "chickensmp.acplus.staff", Material.ENDER_EYE),
        new Entry("tools", "/vanish", "Become invisible to players", "chickensmpac.vanish", Material.PHANTOM_MEMBRANE),
        new Entry("tools", "/freeze <player>", "Freeze a player for a screenshare", "chickensmpac.freeze", Material.BLUE_ICE),
        new Entry("tools", "/invsee <player>", "Look into a player's inventory", "chickensmpac.invsee.use", Material.CHEST),
        new Entry("tools", "/ecsee <player>", "Look into a player's ender chest", "chickensmp.enderchest.see", Material.ENDER_CHEST),
        new Entry("tools", "/spy <player>", "See a player's chat, messages and commands", "chickensmpac.spy", Material.SCULK_SENSOR),
        new Entry("tools", "/grim alerts", "Anticheat alerts on/off", "grim.alerts", Material.SHIELD),
        new Entry("tools", "/chat clear", "Clear the chat for everyone", "chickensmpac.chat.clear", Material.SPONGE),
        new Entry("tools", "/chat pause", "Pause the chat", "chickensmpac.chat.pause", Material.COBWEB),
        new Entry("tools", "/nick <player> <name|off>", "Change or remove someone's nickname", "chickensmp.nick.others", Material.NAME_TAG),
        new Entry("tools", "/refund <player>", "Give back items from a death/inventory snapshot", "chickensmpac.refund", Material.CHEST_MINECART),
        new Entry("tools", "/fakebase", "Spawn an x-ray trap base", "chickensmpac.fakebase", Material.DIAMOND_ORE),
        // teleport + utils
        new Entry("teleport", "/tp <player>", "Teleport to a player", "chickensmpac.tp", Material.ENDER_PEARL),
        new Entry("teleport", "/tphere <player>", "Teleport a player to you", "chickensmpac.tphere", Material.LEAD),
        new Entry("teleport", "/tppos <x> <y> <z>", "Teleport to coordinates", "chickensmpac.tppos", Material.COMPASS),
        new Entry("teleport", "/back", "Back to your last spot", "chickensmpac.back", Material.RECOVERY_COMPASS),
        new Entry("teleport", "/randomtp", "Teleport to a random online player", "chickensmpac.randomtp", Material.CHORUS_FRUIT),
        new Entry("teleport", "/near", "Players near you", "chickensmpac.near", Material.TARGET),
        new Entry("teleport", "/gmsp", "Spectator mode", "chickensmpac.gamemode.spectator", Material.GLASS),
        new Entry("teleport", "/gmc", "Creative mode", "chickensmpac.gamemode.creative", Material.GRASS_BLOCK),
        new Entry("teleport", "/gms", "Survival mode", "chickensmpac.gamemode.survival", Material.IRON_SWORD),
        new Entry("teleport", "/fly", "Flight on/off", "chickensmpac.fly", Material.ELYTRA),
        new Entry("teleport", "/speed <1-10>", "Walk/fly speed", "chickensmpac.speed", Material.SUGAR),
        new Entry("teleport", "/heal", "Heal fully", "chickensmpac.heal", Material.GOLDEN_APPLE),
        new Entry("teleport", "/feed", "Fill hunger", "chickensmpac.feed", Material.COOKED_BEEF),
        new Entry("teleport", "/repair", "Repair the item in your hand", "chickensmpac.repair", Material.SMITHING_TABLE),
        // server + events
        new Entry("server", "/event host", "Host an event (games, kits, prizes)", "chickensmp.events.host", Material.FIREWORK_ROCKET),
        new Entry("server", "/announce <text>", "Announcement with title + sound", "chickensmpac.announce", Material.GOAT_HORN),
        new Entry("server", "/broadcast <text>", "Message in chat for everyone", "chickensmpac.broadcast", Material.OAK_SIGN),
        new Entry("server", "/cutscene event [text]", "Event cutscene for everyone", "chickensmp.acplus.cutscene", Material.PAINTING),
        new Entry("server", "/claimkeys start <key> <amount>", "Key drop: players type W to claim", "chickensmp.extras.admin", Material.TRIPWIRE_HOOK),
        new Entry("server", "/chickentoken give <player>", "Give a Chicken Token", "chickensmp.extras.admin", Material.NETHER_STAR),
        new Entry("server", "/ke give <player> <effect>", "Give a kill effect", "killeffects.admin", Material.SKELETON_SKULL),
        new Entry("server", "/dungeon admin", "Dungeon admin tools", "chickensmp.dungeons.admin", Material.MOSSY_COBBLESTONE),
        // admin
        new Entry("admin", "/admin", "Admin menu: ranks, money, shards, tools, key all", "chickensmp.admin.use", Material.COMMAND_BLOCK),
        new Entry("admin", "/tabgroups reload", "Reload the tab rank groups", "chickensmp.tabgroups.admin", Material.LECTERN),
        new Entry("admin", "/cmdfilter dump", "Check which commands players see", "chickensmp.acplus.cmdfilter", Material.HOPPER),
        new Entry("admin", "/stockholo set", "Place the stock hologram", "chickensmp.acplus.stockholo", Material.GOLD_INGOT),
        new Entry("admin", "/guiclean status", "Glass pane remover on/off", "chickensmp.guiclean.admin", Material.BRUSH)
    );

    private static boolean can(Player p, Entry e) {
        String name = e.usage().substring(1).split(" ")[0];
        if (Bukkit.getCommandMap().getCommand(name) == null && !name.equals("support")) return false; // plugin not installed
        return p.hasPermission(e.perm());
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

    /** /staffhelp [category] = menu, /staffhelp chat [category] = list in chat. */
    static void open(Player p, String[] a) {
        if (a.length > 0 && a[0].equalsIgnoreCase("chat")) { show(p, java.util.Arrays.copyOfRange(a, 1, a.length)); return; }
        List<Entry> mine = visible(p);
        if (mine.isEmpty()) { p.sendMessage(c(PRE + "&cYou don't have any staff commands.")); return; }
        String want = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : null;
        Menu.open(p, mine, want);
    }

    static final Map<String, Material> CAT_ICON = Map.of(
        "punish", Material.MACE, "lookup", Material.SPYGLASS, "tools", Material.COMPASS,
        "teleport", Material.ENDER_PEARL, "server", Material.BEACON, "admin", Material.COMMAND_BLOCK);
    static final Map<String, String> CAT_COLOR = Map.of(
        "punish", "#FC0000", "lookup", "#FCE300", "tools", "#00A4FC",
        "teleport", "#00FC99", "server", "#00FC00", "admin", "#FC0000");
    static final int[] CAT_SLOTS = {1, 2, 3, 5, 6, 7};
    static final int[] CMD_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

    static String catName(String k) { return CATS.get(k); }

    /** The staff command menu. */
    static final class Menu implements org.bukkit.inventory.InventoryHolder {
        final org.bukkit.inventory.Inventory inv;
        final Map<Integer, String> catAt = new java.util.HashMap<>();
        final Map<Integer, Entry> cmdAt = new java.util.HashMap<>();
        Menu() { inv = Bukkit.createInventory(this, 54, c("&8ѕᴛᴀꜰꜰ ᴄᴏᴍᴍᴀɴᴅѕ")); }
        @Override public org.bukkit.inventory.Inventory getInventory() { return inv; }

        static void open(Player p, List<Entry> mine, String want) {
            Map<String, List<Entry>> by = new LinkedHashMap<>();
            for (String k : CATS.keySet()) by.put(k, new ArrayList<>());
            for (Entry e : mine) by.get(e.cat()).add(e);
            by.values().removeIf(List::isEmpty);
            if (want != null && !by.containsKey(want)) {
                String w = want; want = null;
                for (String k : by.keySet()) if (k.startsWith(w) || CATS.get(k).toLowerCase(Locale.ROOT).startsWith(w)) { want = k; break; }
            }
            if (want == null) want = by.keySet().iterator().next();
            Menu m = new Menu();
            // player info
            org.bukkit.inventory.ItemStack head = new org.bukkit.inventory.ItemStack(Material.PLAYER_HEAD);
            org.bukkit.inventory.meta.SkullMeta sm = (org.bukkit.inventory.meta.SkullMeta) head.getItemMeta();
            sm.setOwningPlayer(p);
            sm.displayName(c("&#00FC99&l" + p.getName()).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            List<Component> hl = new ArrayList<>();
            hl.add(c("&7Staff"));
            hl.add(Component.empty());
            hl.add(c("&#00A4FCInformation"));
            hl.add(c("&fYou can use &#FCE300" + mine.size() + " &fstaff commands."));
            if (p.hasPermission("chickensmpac.silent")) hl.add(c("&fAdd &#FCE300-s &fto a punishment to keep it silent."));
            hl.add(c("&fPlayers call you with &#FCE300/support&f."));
            sm.lore(noItalic(hl));
            head.setItemMeta(sm);
            m.inv.setItem(4, head);
            // categories
            int i = 0;
            for (Map.Entry<String, List<Entry>> en : by.entrySet()) {
                if (i >= CAT_SLOTS.length) break;
                String k = en.getKey(), col = CAT_COLOR.get(k);
                boolean on = k.equals(want);
                List<Component> lore = new ArrayList<>();
                lore.add(c("&7Category"));
                lore.add(Component.empty());
                lore.add(c("&" + col + "Information"));
                lore.add(c("&fCommands: &#FCE300" + en.getValue().size()));
                lore.add(Component.empty());
                lore.add(c(on ? "&" + col + "▶ &" + col + "&lSHOWN BELOW" : "&" + col + "▶ &" + col + "&l&nCLICK&r &" + col + "to Show"));
                org.bukkit.inventory.ItemStack it = item(CAT_ICON.get(k), "&" + col + "&l" + CATS.get(k).toUpperCase(Locale.ROOT), lore);
                if (on) { org.bukkit.inventory.meta.ItemMeta im = it.getItemMeta(); im.setEnchantmentGlintOverride(true); it.setItemMeta(im); }
                m.inv.setItem(CAT_SLOTS[i], it);
                m.catAt.put(CAT_SLOTS[i], k);
                i++;
            }
            // commands of the chosen category
            String col = CAT_COLOR.get(want);
            List<Entry> list = by.get(want);
            for (int j = 0; j < list.size() && j < CMD_SLOTS.length; j++) {
                Entry e = list.get(j);
                int sp = e.usage().indexOf(' ');
                String cmd = sp < 0 ? e.usage() : e.usage().substring(0, sp), args = sp < 0 ? "" : e.usage().substring(sp + 1);
                List<Component> lore = new ArrayList<>();
                lore.add(c("&7" + CATS.get(want)));
                lore.add(Component.empty());
                lore.add(c("&" + col + "Information"));
                lore.add(c("&f" + e.desc()));
                lore.add(c("&fUsage: &#FCE300" + e.usage()));
                lore.add(Component.empty());
                boolean runs = runsDirect(e);
                lore.add(c("&" + col + "▶ &" + col + "&l&nCLICK&r &" + col + (runs ? "to Run" : "to Type it")));
                if (runs) lore.add(c("&" + col + "▶ &" + col + "&l&nRIGHT-CLICK&r &" + col + "to Type it"));
                String name = "&" + col + "&l" + cmd.toUpperCase(Locale.ROOT) + (args.isEmpty() ? "" : " &7" + args);
                m.inv.setItem(CMD_SLOTS[j], item(e.icon(), name, lore));
                m.cmdAt.put(CMD_SLOTS[j], e);
            }
            // bottom row
            m.inv.setItem(48, item(Material.WRITABLE_BOOK, "&#00A4FC&lLIST IN CHAT", noItalic(List.of(c("&7Navigation"), Component.empty(), c("&#00A4FCInformation"), c("&fShows every command you can use"), c("&fas a clickable list in chat."), Component.empty(), c("&#00A4FC▶ &#00A4FC&l&nCLICK&r &#00A4FCto Show")))));
            m.inv.setItem(50, item(Material.BARRIER, "&#FC0000&lCLOSE", noItalic(List.of(c("&7Navigation"), Component.empty(), c("&#FC0000▶ &#FC0000&l&nCLICK&r &#FC0000to Close")))));
            p.openInventory(m.inv);
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
        }
    }

    /** Commands without arguments run straight from the menu. */
    static boolean runsDirect(Entry e) {
        return !e.usage().contains("<") && !e.usage().contains("[") && !e.usage().equals("/support");
    }

    static List<Component> noItalic(List<Component> l) {
        List<Component> out = new ArrayList<>();
        for (Component x : l) out.add(x.decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        return out;
    }

    static org.bukkit.inventory.ItemStack item(Material mat, String name, List<Component> lore) {
        org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack(mat);
        org.bukkit.inventory.meta.ItemMeta im = it.getItemMeta();
        im.displayName(c(name).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        im.lore(noItalic(lore));
        im.addItemFlags(org.bukkit.inventory.ItemFlag.values());
        it.setItemMeta(im);
        return it;
    }

    /** Clicks in the staff menu. */
    static void click(org.bukkit.event.inventory.InventoryClickEvent ev, Menu m, org.bukkit.plugin.Plugin plugin) {
        ev.setCancelled(true);
        if (!(ev.getWhoClicked() instanceof Player p) || ev.getClickedInventory() != m.inv) return;
        int slot = ev.getRawSlot();
        String cat = m.catAt.get(slot);
        if (cat != null) { Bukkit.getScheduler().runTask(plugin, () -> Menu.open(p, visible(p), cat)); return; }
        if (slot == 50) { p.closeInventory(); return; }
        if (slot == 48) { p.closeInventory(); show(p, new String[]{"all"}); return; }
        Entry e = m.cmdAt.get(slot);
        if (e == null || !can(p, e)) return;
        p.closeInventory();
        if (runsDirect(e) && !ev.isRightClick()) {
            Bukkit.getScheduler().runTask(plugin, () -> p.performCommand(e.usage().substring(1)));
            return;
        }
        int sp = e.usage().indexOf(' ');
        String cmd = sp < 0 ? e.usage() : e.usage().substring(0, sp);
        String suggest = e.usage().equals("/support") ? "/support " : (e.usage().contains("<") || e.usage().contains("[") ? cmd + " " : e.usage());
        p.sendMessage(c(PRE + "&#00A4FC&l&nCLICK HERE&r &fto type &#00A4FC" + e.usage())
            .hoverEvent(HoverEvent.showText(c("&f" + e.desc())))
            .clickEvent(ClickEvent.suggestCommand(suggest)));
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.4f);
    }

    static void show(Player p, String[] a) {
        List<Entry> mine = visible(p);
        if (mine.isEmpty()) { p.sendMessage(c(PRE + "&cYou don't have any staff commands.")); return; }
        Map<String, List<Entry>> by = new LinkedHashMap<>();
        for (String k : CATS.keySet()) by.put(k, new ArrayList<>());
        for (Entry e : mine) by.get(e.cat()).add(e);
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
                    .clickEvent(ClickEvent.runCommand("/staffhelp chat " + en.getKey())))
                .append(c(" "));
        }
        row = row.append(c(("all".equals(want) ? "&#00A4FC&l" : "&7") + "[All]")
            .hoverEvent(HoverEvent.showText(c("&fShow everything")))
            .clickEvent(ClickEvent.runCommand("/staffhelp chat all")));
        p.sendMessage(row);
        if (want == null) {
            p.sendMessage(c(" &7Click a category, or use &f/staffhelp &7for the menu."));
            if (p.hasPermission("chickensmpac.silent")) p.sendMessage(c(" &7Tip: add &f-s &7to a punishment to keep it silent."));
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
            return;
        }
        for (Map.Entry<String, List<Entry>> en : by.entrySet()) {
            if (!want.equals("all") && !want.equals(en.getKey())) continue;
            p.sendMessage(c(" &8&l" + CATS.get(en.getKey()).toUpperCase(Locale.ROOT)));
            for (Entry e : en.getValue()) {
                int sp = e.usage().indexOf(' ');
                String cmd = sp < 0 ? e.usage() : e.usage().substring(0, sp), args = sp < 0 ? "" : e.usage().substring(sp);
                String suggest = cmd + (args.isEmpty() ? "" : " ");
                if (cmd.equals("/support")) suggest = "/support ";
                p.sendMessage(c("  &#00A4FC" + cmd + "&7" + args + " &8» &f" + e.desc())
                    .hoverEvent(HoverEvent.showText(c("&f" + e.desc() + "\n&7Click to type &#00A4FC" + cmd)))
                    .clickEvent(ClickEvent.suggestCommand(suggest)));
            }
        }
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }
}
