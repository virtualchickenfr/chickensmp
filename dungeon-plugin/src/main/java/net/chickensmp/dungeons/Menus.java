package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

/** /dungeon menus (EconomyCore look). */
final class Menus {
    static final class Holder implements InventoryHolder {
        final String kind, dungeon;
        final String[] slots = new String[54];

        Holder(String kind, String dungeon) {
            this.kind = kind;
            this.dungeon = dungeon;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private final Dungeons pl;

    Menus(Dungeons pl) {
        this.pl = pl;
    }

    static ItemStack item(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta im = it.getItemMeta();
        im.displayName(Txt.c(name));
        List<net.kyori.adventure.text.Component> l = new ArrayList<>();
        for (String s : lore) l.add(Txt.c(s));
        im.lore(l);
        im.addItemFlags(ItemFlag.values());
        it.setItemMeta(im);
        return it;
    }

    void main(Player p) {
        Holder h = new Holder("main", null);
        Inventory inv = Bukkit.createInventory(h, 27, Txt.c(pl.screens.title(p, Screens.MAIN, "&8" + Txt.caps("dungeons"))));
        int n = 0;
        for (Cfg.Dungeon dc : pl.cfg.dungeons.values()) if (pl.data(dc.id()) != null) n++;
        int[] pos = n <= 2 ? new int[] {10, 16} : n == 3 ? new int[] {10, 13, 16} : new int[] {10, 12, 14, 16};
        int partySlot = n == 3 ? 18 : 13;
        int i = 0;
        for (Cfg.Dungeon dc : pl.cfg.dungeons.values()) {
            if (pl.data(dc.id()) == null || i >= pos.length) continue;
            List<String> lore = new ArrayList<>(dc.description());
            lore.add("");
            lore.add("&7Your clears: " + Txt.YELLOW + clears(p.getUniqueId(), dc.id()));
            lore.add("&7Instances running: " + Txt.YELLOW + pl.running(dc.id()) + "&7/" + Txt.YELLOW + pl.cfg.maxSlots);
            lore.add("");
            lore.add(Txt.ORANGE + "&l▶ &f&lCLICK &7to choose a difficulty");
            inv.setItem(pos[i], item(dc.icon(), dc.name(), lore));
            h.slots[pos[i]] = "dungeon:" + dc.id();
            i++;
        }
        inv.setItem(partySlot, partyItem(p));
        h.slots[partySlot] = "party";
        if (pl.relics.enabled) {
            ItemStack ri = item(Material.STICK, Txt.YELLOW + "&lRELICS", List.of("&7Boss chests", "", Txt.YELLOW + "Information", "&fEvery boss drops a chest.", "&fIt can hold one of 13 relics", "&fwith their own abilities.", "",
                Txt.YELLOW + "▶ " + Txt.YELLOW + "&l&nCLICK&r " + Txt.YELLOW + "to View"));
            ri.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, Screens.bedrock(p) ? Material.NETHERITE_SWORD.getKey() : Relic.TRINITY.model());
            inv.setItem(20, ri);
            h.slots[20] = "relics";
        }
        inv.setItem(22, statsItem(p));
        h.slots[22] = "stats";
        inv.setItem(26, item(Material.BARRIER, Txt.RED + "&lCLOSE", List.of("&7Close this menu.")));
        h.slots[26] = "close";
        p.openInventory(inv);
    }

    private int clears(UUID u, String dungeon) {
        int n = 0;
        for (String d : pl.cfg.diffs.keySet()) n += pl.store.clears(u, dungeon, d);
        return n;
    }

    ItemStack partyItem(Player p) {
        Party party = pl.parties.of(p.getUniqueId());
        List<String> lore = new ArrayList<>();
        if (party == null || party.members.size() <= 1) {
            lore.add("&7You are playing " + Txt.YELLOW + "solo&7.");
        } else {
            lore.add("&7Members &8(" + pl.cfg.partySize(party.members.size()) + ")&7:");
            for (UUID u : party.members) {
                OfflinePlayer op = Bukkit.getOfflinePlayer(u);
                lore.add((u.equals(party.leader) ? Txt.YELLOW + "♛ " : "&7• ") + "&f" + op.getName() + (op.isOnline() ? "" : " &8(offline)"));
            }
        }
        lore.add("");
        lore.add("&7Invite: " + Txt.YELLOW + "/dungeon invite <player>");
        lore.add("&7Leave: " + Txt.YELLOW + "/dungeon leave");
        ItemStack it = item(Material.PLAYER_HEAD, Txt.BLUE + "&lYOUR PARTY", lore);
        if (it.getItemMeta() instanceof SkullMeta sm) {
            sm.setOwningPlayer(p);
            it.setItemMeta(sm);
        }
        return it;
    }

    ItemStack statsItem(Player p) {
        UUID u = p.getUniqueId();
        List<String> lore = new ArrayList<>();
        lore.add("&7Runs started: " + Txt.YELLOW + pl.store.runs(u));
        lore.add("&7Dungeons cleared: " + Txt.YELLOW + pl.store.clears(u));
        for (Cfg.Dungeon dc : pl.cfg.dungeons.values()) {
            long best = -1;
            for (String d : pl.cfg.diffs.keySet()) {
                long b = pl.store.best(u, dc.id(), d);
                if (b > 0 && (best < 0 || b < best)) best = b;
            }
            lore.add("&7Best " + Txt.plain(dc.name()).toLowerCase() + ": " + Txt.YELLOW + (best > 0 ? Txt.time(best) : "-"));
        }
        lore.add("");
        lore.add("&7Fastest clears: " + Txt.YELLOW + "/dungeon top");
        return item(Material.BOOK, Txt.YELLOW + "&lYOUR STATS", lore);
    }

    void difficulty(Player p, String dungeon) {
        Cfg.Dungeon dc = pl.cfg.dungeons.get(dungeon);
        if (dc == null) return;
        Holder h = new Holder("diff", dungeon);
        String glyph = dungeon.startsWith("frost") ? Screens.DIFF_FROST : dungeon.startsWith("void") ? Screens.DIFF_VOID : Screens.DIFF_HOLLOW;
        Inventory inv = Bukkit.createInventory(h, 27, Txt.c(pl.screens.title(p, glyph, "&8" + Txt.caps(Txt.plain(dc.name())))));
        int[] pos = pl.cfg.diffs.size() <= 3 ? new int[] {10, 13, 16} : new int[] {9, 11, 13, 16, 22}; // the frames in the texture (NIGHTMARE needs more room)
        int i = 0;
        Party party = pl.parties.of(p.getUniqueId());
        boolean leader = party == null || party.leader.equals(p.getUniqueId());
        for (Cfg.Diff df : pl.cfg.diffs.values()) {
            if (i >= pos.length) break;
            List<String> lore = new ArrayList<>();
            lore.add("&7Mob health: " + Txt.YELLOW + "x" + fmt(df.mobHealth()));
            lore.add("&7Mob damage: " + Txt.YELLOW + "x" + fmt(df.mobDamage()));
            lore.add("&7Mobs: " + Txt.YELLOW + "x" + fmt(df.mobsPerPoint()));
            lore.add("&7Boss health: " + Txt.YELLOW + (int) df.bossHealth() + " ❤ &8(+" + (int) (pl.cfg.partyScaling * 100) + "% per extra player)");
            lore.add("&7Lives: " + Txt.YELLOW + df.lives() + " &7┃ Time: " + Txt.YELLOW + pl.cfg.timeLimitMin + " min");
            lore.add("");
            lore.add("&fRewards:");
            for (String r : df.rewardText()) lore.add("&7• " + r);
            lore.add("&7• &fYour own loot in every chest");
            lore.add("");
            long left = pl.store.cooldownUntil(p.getUniqueId(), dungeon, df.id()) - System.currentTimeMillis();
            if (left > 0 && !p.hasPermission("chickensmp.dungeons.bypass")) lore.add(Txt.RED + "⌚ Cooldown: " + Txt.time(left / 1000));
            else if (!leader) lore.add("&7Only your party leader can start.");
            else lore.add(Txt.ORANGE + "&l▶ &f&lCLICK &7to start " + (party != null && party.members.size() > 1 ? "with your party" : "solo"));
            inv.setItem(pos[i], item(df.icon(), df.name(), lore));
            h.slots[pos[i]] = "start:" + df.id();
            i++;
        }
        inv.setItem(18, item(Material.ARROW, "&f&lBACK", List.of("&7Back to all dungeons.")));
        h.slots[18] = "back";
        inv.setItem(26, partyItem(p));
        h.slots[26] = "party";
        p.openInventory(inv);
    }

    /** All 13 relics with their drop chances (only to look at). */
    void relics(Player p) {
        Holder h = new Holder("relics", null);
        Inventory inv = Bukkit.createInventory(h, 54, Txt.c("&8" + Txt.caps("relics")));
        int[][] rows = {{10, 12, 14, 16}, {19, 21, 23, 25}, {28, 30, 32, 34}};
        List<String> themes = List.of("molten", "frost", "void");
        int[] n = new int[3];
        for (Relic r : Relic.values()) {
            int k = themes.indexOf(r.theme);
            int slot = k < 0 ? 40 : n[k] < 4 ? rows[k][n[k]++] : -1;
            if (slot < 0) continue;
            ItemStack it = r.item(pl.relics);
            it.editPersistentDataContainer(c -> c.remove(Relic.KEY));
            ItemMeta im = it.getItemMeta();
            List<net.kyori.adventure.text.Component> l = new ArrayList<>();
            l.add(Txt.c("&7" + r.rarity.title + " relic"));
            l.add(net.kyori.adventure.text.Component.empty());
            l.add(Txt.c(r.rarity.col + "Information"));
            for (String s : r.text) l.add(Txt.c("&f" + s));
            l.add(net.kyori.adventure.text.Component.empty());
            l.add(Txt.c("&fSource: " + r.source()));
            for (Cfg.Diff df : pl.cfg.diffs.values()) l.add(Txt.c("&f" + Txt.plain(df.name()).charAt(0) + Txt.plain(df.name()).substring(1).toLowerCase(java.util.Locale.ROOT) + ": " + Txt.YELLOW + pl.relics.percent(r, df.id())));
            im.lore(l);
            im.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            it.setItemMeta(im);
            inv.setItem(slot, it);
        }
        inv.setItem(45, item(Material.ARROW, "&f&lBACK", List.of("&7Back to all dungeons.")));
        h.slots[45] = "back";
        inv.setItem(53, item(Material.BARRIER, Txt.RED + "&lCLOSE", List.of("&7Close this menu.")));
        h.slots[53] = "close";
        p.openInventory(inv);
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.format(java.util.Locale.ROOT, "%.1f", d);
    }

    void click(Player p, Holder h, int slot) {
        if (slot < 0 || slot >= h.slots.length || h.slots[slot] == null) return;
        String a = h.slots[slot];
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
        if (a.equals("close")) p.closeInventory();
        else if (a.equals("back")) main(p);
        else if (a.equals("relics")) relics(p);
        else if (a.equals("party")) {
            p.closeInventory();
            pl.partyInfo(p);
        } else if (a.equals("stats")) {
            p.closeInventory();
            pl.top(p, null);
        } else if (a.startsWith("dungeon:")) difficulty(p, a.substring(8));
        else if (a.startsWith("start:")) {
            p.closeInventory();
            pl.tryStart(p, h.dungeon, a.substring(6));
        }
    }
}
