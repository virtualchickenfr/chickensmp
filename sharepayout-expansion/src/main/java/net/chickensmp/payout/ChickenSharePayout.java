package net.chickensmp.payout;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * /stocks is gone: pays every open share once. Price = the last one or the average of the last day, whichever is higher, and never less than
 * the player paid. Starts only when ChickenSMPStocks is switched off. Every player is marked in the file before the money is paid, so a crash
 * can never pay twice. Needed until everybody in payout.yml has been told ("tell").
 */
public final class ChickenSharePayout extends PlaceholderExpansion implements Listener, Taskable {
    private final File dir = new File(Bukkit.getPluginsFolder(), "ChickenSMPStocks"), out = new File(dir, "payout.yml");
    private YamlConfiguration y;
    private BukkitTask task;
    private String state = "waiting";

    @Override public String getIdentifier() { return "chickensharepayout"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("state") ? state : null; }

    @Override public void start() {
        y = YamlConfiguration.loadConfiguration(out);
        task = Bukkit.getScheduler().runTaskLater(getPlaceholderAPI(), this::payOut, 200);
    }

    @Override public void stop() { if (task != null) task.cancel(); }

    private void payOut() {
        if (Bukkit.getPluginManager().getPlugin("ChickenSMPStocks") != null) { state = "stocks are still on"; return; }
        var r = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (r == null) { state = "no economy"; task = Bukkit.getScheduler().runTaskLater(getPlaceholderAPI(), this::payOut, 200); return; }
        Economy eco = r.getProvider();
        YamlConfiguration s = YamlConfiguration.loadConfiguration(new File(dir, "share.yml"));
        List<Double> h = s.getDoubleList("history");
        ConfigurationSection ps = s.getConfigurationSection("players");
        if (ps == null || h.isEmpty()) { state = "nothing to pay"; return; }
        if (!y.contains("price")) y.set("price", Math.round(Math.max(h.getLast(), h.stream().mapToDouble(d -> d).average().orElse(0)) * 100) / 100.0);
        double price = y.getDouble("price");
        int n = 0, failed = 0;
        double total = 0;
        try {
            for (String id : new ArrayList<>(ps.getKeys(false))) {
                int shares = ps.getInt(id + ".shares");
                String name = ps.getString(id + ".name", "?");
                if (shares <= 0 || y.contains("paid." + id)) continue;
                double money = Math.round(Math.max(shares * price, ps.getDouble(id + ".paid")) * 100) / 100.0;
                y.set("paid." + id + ".name", name);
                y.set("paid." + id + ".shares", shares);
                y.set("paid." + id + ".money", money);
                y.set("paid." + id + ".tell", true);
                y.save(out);
                if (eco.depositPlayer(Bukkit.getOfflinePlayer(UUID.fromString(id)), money).transactionSuccess()) {
                    n++;
                    total += money;
                    log(name + " " + shares + " shares, paid " + money(money));
                } else {
                    failed++;
                    y.set("paid." + id + ".tell", false);
                    y.save(out);
                    log("NOT PAID " + name + " " + id + " " + money(money));
                }
            }
        } catch (IOException e) { log("stopped: " + e); failed++; }
        state = "paid " + n + " players, " + money(total) + ", failed " + failed;
        Bukkit.getLogger().info("[SharePayout] " + state);
        Bukkit.getOnlinePlayers().forEach(this::tell);
    }

    @EventHandler public void onJoin(PlayerJoinEvent e) { Bukkit.getScheduler().runTaskLater(getPlaceholderAPI(), () -> tell(e.getPlayer()), 120); }

    private void tell(Player p) {
        String k = "paid." + p.getUniqueId();
        if (!p.isOnline() || !y.getBoolean(k + ".tell")) return;
        if (p.getWorld().getName().equals("chickenauth_limbo")) { Bukkit.getScheduler().runTaskLater(getPlaceholderAPI(), () -> tell(p), 100); return; }
        y.set(k + ".tell", false);
        try { y.save(out); } catch (IOException e) { log("save: " + e); }
        int n = y.getInt(k + ".shares");
        p.sendMessage(LegacyComponentSerializer.builder().character('&').hexCharacter('#').hexColors().build().deserialize(
            "&#00A4FC&lSTOCKS &r&7» &fStocks are gone. Your &#FCE300" + n + " &f" + (n == 1 ? "share was" : "shares were") + " sold for &#00FC00" + money(y.getDouble(k + ".money")) + "&f."));
    }

    private static String money(double d) { return String.format(Locale.ROOT, "$%,.0f", d); }

    private void log(String s) {
        try {
            Files.writeString(new File(dir, "payout.log").toPath(), LocalDateTime.now().withNano(0) + " " + s + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) { Bukkit.getLogger().warning("[SharePayout] " + e); }
    }
}
