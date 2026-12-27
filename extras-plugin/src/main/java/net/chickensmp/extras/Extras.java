package net.chickensmp.extras;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class Extras extends JavaPlugin implements Listener {
    static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexCharacter('#').hexColors().build();
    static Component c(String s) { return LEGACY.deserialize(s == null ? "" : s); }

    private final Map<UUID, Long> supportCooldown = new HashMap<>();
    private NamespacedKey tokenKey;
    private Updates updates;

    // key all claim window
    private volatile boolean claimOpen;
    private String claimKey, claimName;
    private int claimAmount, claimTask = -1;
    private final Set<UUID> claimed = Collections.synchronizedSet(new HashSet<>());

    @Override public void onEnable() {
        saveDefaultConfig();
        try (java.io.Reader r = new java.io.InputStreamReader(getResource("config.yml"), java.nio.charset.StandardCharsets.UTF_8)) {
            getConfig().setDefaults(org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(r));
        } catch (Exception ex) { getLogger().warning("No default config: " + ex); }
        tokenKey = new NamespacedKey(this, "chicken_token");
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new BannedItems(this), this);
        getServer().getPluginManager().registerEvents(new Rewards(this), this);
        getServer().getPluginManager().registerEvents(new DeathDrops(this), this);
        updates = new Updates(this);
        getServer().getPluginManager().registerEvents(updates, this);
        if (getServer().getPluginManager().getPlugin("voicechat") != null) {
            try { VoiceMute.register(this); } catch (Throwable t) { getLogger().warning("Voice mute failed: " + t); }
        }
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler(priority = EventPriority.HIGHEST)
            public void onClick(org.bukkit.event.inventory.InventoryClickEvent e) {
                if (e.getView().getTopInventory().getHolder() instanceof StaffHelp.Menu m) StaffHelp.click(e, m, Extras.this);
            }
            @EventHandler(priority = EventPriority.HIGHEST)
            public void onDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
                if (e.getView().getTopInventory().getHolder() instanceof StaffHelp.Menu) e.setCancelled(true);
            }
        }, this);
        getLogger().info("ChickenSMPExtras ready (/support, /staffhelp, key claim, Chicken Token).");
    }

    private String p(String k) { return getConfig().getString(k, ""); }

    // ------------------------------------------------------------------ commands
    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "support" -> support(s, a);
            case "claimkeys" -> claimKeys(s, a);
            case "chickentoken" -> tokenCmd(s, a);
            case "updates" -> updates.command(s, a);
            case "staffhelp" -> {
                if (s instanceof Player pl) StaffHelp.open(pl, a);
                else s.sendMessage(c(StaffHelp.PRE + "&cOnly players can do that."));
            }
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        if (cmd.getName().equalsIgnoreCase("staffhelp") && a.length == 1) {
            List<String> out = new ArrayList<>();
            List<String> opts = new ArrayList<>(StaffHelp.cats());
            opts.add("chat");
            for (String k : opts) if (k.startsWith(a[0].toLowerCase(Locale.ROOT))) out.add(k);
            return out;
        }
        return null;
    }

    // ------------------------------------------------------------------ /support
    private void support(CommandSender s, String[] a) {
        String pre = p("prefix-support");
        if (!(s instanceof Player pl)) { s.sendMessage(c(pre + "&cOnly players can do that.")); return; }
        if (a.length >= 2 && a[0].equalsIgnoreCase("claim") && pl.hasPermission("chickensmp.support.see")) { claim(pl, a[1]); return; }
        String msg = String.join(" ", a).replace('&', ' ').trim();
        int min = getConfig().getInt("support.min-length", 3), max = getConfig().getInt("support.max-length", 120);
        if (msg.length() < min) { pl.sendMessage(c(pre + "&cUsage: /support <what do you need help with?>")); return; }
        if (msg.length() > max) msg = msg.substring(0, max);
        long now = System.currentTimeMillis(), cd = getConfig().getLong("support.cooldown-seconds", 60) * 1000L;
        Long last = supportCooldown.get(pl.getUniqueId());
        if (last != null && now - last < cd && !pl.hasPermission("chickensmp.support.bypass")) {
            pl.sendMessage(c(pre + "&cPlease wait &#FCE300" + ((cd - (now - last)) / 1000 + 1) + "s &cbefore calling staff again."));
            return;
        }
        List<Player> staff = new ArrayList<>();
        for (Player o : Bukkit.getOnlinePlayers()) if (o.hasPermission("chickensmp.support.see") && !o.equals(pl)) staff.add(o);
        if (staff.isEmpty()) { pl.sendMessage(c(pre + p("support.no-staff"))); return; }
        supportCooldown.put(pl.getUniqueId(), now);
        String name = pl.getName(), world = pl.getWorld().getName();
        String tp = p("support.tp-command").replace("{player}", name);
        Component line = c(pre + "&#00FC99" + name + " &fneeds help &7(" + world + ")&f: &#FCE300" + msg);
        Component buttons = c("   ")
                .append(c("&#00FC00&l[TP]").clickEvent(ClickEvent.runCommand("/" + tp)).hoverEvent(HoverEvent.showText(c("&fTeleport to &#00FC99" + name))))
                .append(c("  "))
                .append(c("&#00A4FC&l[CLAIM]").clickEvent(ClickEvent.runCommand("/support claim " + name)).hoverEvent(HoverEvent.showText(c("&fTell &#00FC99" + name + " &fyou are coming"))));
        Sound snd = soundOf(p("support.sound"));
        for (Player o : staff) {
            o.sendMessage(c(""));
            o.sendMessage(line);
            o.sendMessage(buttons);
            o.sendMessage(c(""));
            if (snd != null) o.playSound(o.getLocation(), snd, 1f, 1.4f);
        }
        getLogger().info("[SUPPORT] " + name + " (" + world + "): " + msg);
        pl.sendMessage(c(pre + "&#00FC00Your call was sent to &#FCE300" + staff.size() + " &#00FC00staff member" + (staff.size() == 1 ? "" : "s") + "&f."));
    }

    private void claim(Player staff, String target) {
        String pre = p("prefix-support");
        Player t = Bukkit.getPlayerExact(target);
        if (t == null) { staff.sendMessage(c(pre + "&#FC0000Player not found.")); return; }
        t.sendMessage(c(pre + "&#00FC99" + staff.getName() + " &fis coming to help you&f."));
        t.playSound(t.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        for (Player o : Bukkit.getOnlinePlayers())
            if (o.hasPermission("chickensmp.support.see"))
                o.sendMessage(c(pre + "&#00FC99" + staff.getName() + " &ftook the call from &#00FC99" + t.getName() + "&f."));
    }

    // ------------------------------------------------------------------ key all claim
    // /claimkeys start <key> <amount> [seconds] [display name...] | stop
    private void claimKeys(CommandSender s, String[] a) {
        String pre = p("prefix-keyall");
        if (a.length >= 1 && a[0].equalsIgnoreCase("stop")) { closeClaim(); s.sendMessage(c(pre + "Claim window closed.")); return; }
        if (a.length < 3 || !a[0].equalsIgnoreCase("start")) { s.sendMessage(c("&cUsage: /claimkeys start <key> <amount> [seconds] [name...]")); return; }
        int amount, seconds = getConfig().getInt("keyall-claim.default-seconds", 60);
        try { amount = Integer.parseInt(a[2]); } catch (NumberFormatException e) { s.sendMessage(c("&cAmount must be a number.")); return; }
        int nameFrom = 3;
        if (a.length > 3) { try { seconds = Integer.parseInt(a[3]); nameFrom = 4; } catch (NumberFormatException ignored) { } }
        String name = a.length > nameFrom ? String.join(" ", Arrays.copyOfRange(a, nameFrom, a.length)) : a[1];
        if (claimOpen) closeClaim();
        claimKey = a[1]; claimAmount = amount; claimName = name; claimed.clear(); claimOpen = true;
        String word = p("keyall-claim.word").toUpperCase(Locale.ROOT);
        Bukkit.broadcast(c(""));
        Bukkit.broadcast(c(pre + "Type &#FCE300&l" + word + " &fin chat to claim &#FCE300" + amount + "x " + name + "&f! &7(" + seconds + "s)"));
        Bukkit.broadcast(c(""));
        Title title = Title.title(c("&#FCE300&lTYPE " + word), c("&fin chat to claim &#FCE300" + amount + "x " + name),
                Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(3), Duration.ofMillis(500)));
        for (Player o : Bukkit.getOnlinePlayers()) { o.showTitle(title); o.playSound(o.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.6f); }
        if (claimTask != -1) Bukkit.getScheduler().cancelTask(claimTask);
        claimTask = Bukkit.getScheduler().runTaskLater(this, this::closeClaim, seconds * 20L).getTaskId();
        getLogger().info("Key claim open: " + amount + "x " + claimKey + " for " + seconds + "s");
    }

    private void closeClaim() {
        if (!claimOpen) return;
        claimOpen = false;
        if (claimTask != -1) { Bukkit.getScheduler().cancelTask(claimTask); claimTask = -1; }
        Bukkit.broadcast(c(p("prefix-keyall") + "The claim is over. &#FCE300" + claimed.size() + " &fplayer" + (claimed.size() == 1 ? "" : "s") + " claimed &#FCE300" + claimName + "&f."));
        getLogger().info("Key claim closed: " + claimed.size() + " claimed " + claimKey);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        if (!claimOpen) return;
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        if (!msg.equalsIgnoreCase(getConfig().getString("keyall-claim.word", "w"))) return;
        if (getConfig().getBoolean("keyall-claim.hide-word", false)) e.setCancelled(true);
        Player pl = e.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            String pre = p("prefix-keyall");
            if (!claimOpen) { pl.sendMessage(c(pre + "&cThe claim is already over.")); return; }
            if (!claimed.add(pl.getUniqueId())) { pl.sendMessage(c(pre + "&cYou already claimed this key.")); return; }
            String cmd = p("keyall-claim.give-command").replace("{player}", pl.getName()).replace("{key}", claimKey).replace("{amount}", String.valueOf(claimAmount));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            pl.sendMessage(c(pre + "&#00FC00You claimed &#FCE300" + claimAmount + "x " + claimName + "&#00FC00!"));
            pl.playSound(pl.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        });
    }

    // ------------------------------------------------------------------ Chicken Token
    ItemStack token(int n) {
        Material m = Material.matchMaterial(getConfig().getString("token.material", "NETHER_STAR"));
        ItemStack it = new ItemStack(m == null ? Material.NETHER_STAR : m, n);
        ItemMeta meta = it.getItemMeta();
        int days = getConfig().getInt("token.days", 7);
        meta.displayName(c("&#FCE300&lChicken Token").decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        for (String l : List.of("&7Rare fishing drop", "", "&#FCE300Information", "&fGives you the " + p("token.rank-name") + " &frank", "&ffor &#FCE300" + days + " days&f.", "", "&#FCE300▶ &#FCE300&l&nRIGHT-CLICK&r &#FCE300to redeem"))
            lore.add(c(l).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(tokenKey, PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(meta);
        return it;
    }

    boolean isToken(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(tokenKey, PersistentDataType.BYTE);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        double chance = getConfig().getDouble("token.chance", 0.003);
        if (ThreadLocalRandom.current().nextDouble() >= chance) return;
        Player pl = e.getPlayer();
        HashMap<Integer, ItemStack> left = pl.getInventory().addItem(token(1));
        left.values().forEach(it -> pl.getWorld().dropItemNaturally(pl.getLocation(), it));
        pl.showTitle(Title.title(c("&#FCE300&lCHICKEN TOKEN"), c("&fRight-click it to get the " + p("token.rank-name") + " &frank!"),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(4), Duration.ofMillis(700))));
        pl.playSound(pl.getLocation(), Sound.ITEM_TOTEM_USE, 0.8f, 1.2f);
        Bukkit.broadcast(c(p("prefix-token") + "&#00FC99" + pl.getName() + " &ffished a rare &#FCE300&lChicken Token&f!"));
        getLogger().info(pl.getName() + " fished a Chicken Token");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        ItemStack it = e.getItem();
        if (!isToken(it)) return;
        e.setCancelled(true);
        Player pl = e.getPlayer();
        it.setAmount(it.getAmount() - 1);
        for (String cmd : getConfig().getStringList("token.redeem-commands"))
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("{player}", pl.getName()));
        int days = getConfig().getInt("token.days", 7);
        pl.showTitle(Title.title(c(p("token.rank-name")), c("&ffor &#FCE300" + days + " days&f!"),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(4), Duration.ofMillis(700))));
        pl.playSound(pl.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        Bukkit.broadcast(c(p("prefix-token") + "&#00FC99" + pl.getName() + " &fredeemed a Chicken Token and got " + p("token.rank-name") + " &ffor &#FCE300" + days + " days&f!"));
        getLogger().info(pl.getName() + " redeemed a Chicken Token");
    }

    // the token must never turn into something else
    @EventHandler public void onCraft(PrepareItemCraftEvent e) {
        for (ItemStack it : e.getInventory().getMatrix()) if (isToken(it)) { e.getInventory().setResult(null); return; }
    }
    @EventHandler public void onAnvil(PrepareAnvilEvent e) {
        if (isToken(e.getInventory().getFirstItem()) || isToken(e.getInventory().getSecondItem())) e.setResult(null);
    }
    @EventHandler public void onSmith(PrepareSmithingEvent e) {
        for (ItemStack it : e.getInventory().getContents()) if (isToken(it)) { e.setResult(null); return; }
    }

    // EconomyCore gives every item a sell price, so tokens are kept out of sell commands and plugin menus.
    private static final java.util.regex.Pattern SELL = java.util.regex.Pattern.compile("^/(economycore:)?(sell|sellall|sellhand|sellgui|sellmulti|multisell)( |$)", java.util.regex.Pattern.CASE_INSENSITIVE);

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSellCommand(org.bukkit.event.player.PlayerCommandPreprocessEvent e) {
        if (!SELL.matcher(e.getMessage()).find()) return;
        Player pl = e.getPlayer();
        org.bukkit.inventory.PlayerInventory inv = pl.getInventory();
        List<ItemStack> kept = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (isToken(it)) { kept.add(it.clone()); inv.setItem(i, null); }
        }
        if (kept.isEmpty()) return;
        Runnable back = () -> kept.forEach(it -> pl.getInventory().addItem(it).values().forEach(r -> pl.getWorld().dropItemNaturally(pl.getLocation(), r)));
        Bukkit.getScheduler().runTaskLater(this, back, 2L);
        pl.sendMessage(c(p("prefix-token") + "&fYour &#FCE300Chicken Token &fwas not sold."));
    }

    @EventHandler(ignoreCancelled = true)
    public void onMenuClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        org.bukkit.inventory.Inventory top = e.getView().getTopInventory();
        if (storageAllowed(top)) return;
        boolean moving = (e.getClickedInventory() == top && isToken(e.getCursor()))
                || (e.isShiftClick() && e.getClickedInventory() != top && isToken(e.getCurrentItem()))
                || (e.getClick() == org.bukkit.event.inventory.ClickType.NUMBER_KEY && e.getClickedInventory() == top && isToken(e.getWhoClicked().getInventory().getItem(e.getHotbarButton())));
        if (moving) { e.setCancelled(true); e.getWhoClicked().sendMessage(c(p("prefix-token") + "&cYou can't put a Chicken Token in here.")); }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMenuDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        org.bukkit.inventory.Inventory top = e.getView().getTopInventory();
        if (storageAllowed(top) || !isToken(e.getOldCursor())) return;
        int size = top.getSize();
        for (int slot : e.getRawSlots()) if (slot < size) { e.setCancelled(true); return; }
    }

    // real storage blocks, the vanilla ender chest and our 54-slot ender chest are fine; plugin menus (sell, shop) are not
    private boolean storageAllowed(org.bukkit.inventory.Inventory top) {
        if (top == null) return true;
        switch (top.getType()) { case PLAYER, CRAFTING, CREATIVE, ENDER_CHEST -> { return true; } default -> { } }
        org.bukkit.inventory.InventoryHolder h = top.getHolder(false);
        if (h instanceof org.bukkit.block.Container || h instanceof org.bukkit.block.DoubleChest || (h instanceof org.bukkit.entity.Entity && !(h instanceof org.bukkit.entity.HumanEntity))) return true;
        return h != null && h.getClass().getName().toLowerCase(Locale.ROOT).contains("enderchest");
    }

    // /chickentoken give <player> [amount] | chance
    private void tokenCmd(CommandSender s, String[] a) {
        String pre = p("prefix-token");
        if (a.length >= 2 && a[0].equalsIgnoreCase("give")) {
            Player t = Bukkit.getPlayerExact(a[1]);
            if (t == null) { s.sendMessage(c(pre + "&#FC0000Player not found.")); return; }
            int n = 1;
            if (a.length >= 3) try { n = Math.max(1, Math.min(64, Integer.parseInt(a[2]))); } catch (NumberFormatException ignored) { }
            t.getInventory().addItem(token(n)).values().forEach(it -> t.getWorld().dropItemNaturally(t.getLocation(), it));
            s.sendMessage(c(pre + "&fGave &#FCE300" + n + "x &fChicken Token to &#00FC99" + t.getName() + "&f."));
            return;
        }
        if (a.length >= 1 && a[0].equalsIgnoreCase("reload")) { reloadConfig(); s.sendMessage(c(pre + "&#00FC00Reloaded.")); return; }
        s.sendMessage(c(pre + "Chance per fish: &#FCE300" + (getConfig().getDouble("token.chance") * 100) + "%"));
        s.sendMessage(c("&cUsage: /chickentoken give <player> [amount] | reload"));
    }

    private static Sound soundOf(String key) {
        try { return org.bukkit.Registry.SOUNDS.get(NamespacedKey.fromString(key)); } catch (Exception e) { return null; }
    }
}
