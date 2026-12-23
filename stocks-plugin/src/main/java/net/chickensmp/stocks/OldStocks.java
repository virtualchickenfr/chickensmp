package net.chickensmp.stocks;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Pays out the shares of the old ore stocks (data.yml) once, at their last price. Every player is taken out of the file
 * before the money is paid, so a crash can never pay twice.
 */
final class OldStocks {
    private OldStocks() {}

    static void payOut(StocksPlugin pl) {
        File f = new File(pl.getDataFolder(), "data.yml");
        if (!f.isFile()) return;
        if (pl.trades.economy() == null) {
            Bukkit.getScheduler().runTaskLater(pl, () -> payOut(pl), 200L);
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection ps = y.getConfigurationSection("players");
        int n = 0, failed = 0;
        double total = 0;
        try {
            if (ps != null) for (String k : new ArrayList<>(ps.getKeys(false))) {
                ConfigurationSection h = ps.getConfigurationSection(k + ".holdings");
                double money = 0;
                if (h != null) for (String id : h.getKeys(false)) money += h.getInt(id + ".shares") * y.getDouble("prices." + id + ".price");
                money = Trades.round(money);
                String name = ps.getString(k + ".name", "?");
                if (money <= 0) continue;
                ps.set(k + ".holdings", null);
                y.save(f);
                pl.store.log("old stocks " + name + " gets $" + Text.money(money));
                OfflinePlayer p = Bukkit.getOfflinePlayer(UUID.fromString(k));
                double before = pl.trades.economy().getBalance(p);
                if (!pl.trades.economy().depositPlayer(p, money).transactionSuccess()) {
                    failed++;
                    pl.getLogger().severe("Old stocks: couldn't pay $" + Text.money(money) + " to " + name + " (" + k + "), please pay by hand.");
                    pl.store.log("OLD STOCKS NOT PAID " + name + " " + k + " $" + Text.money(money));
                    continue;
                }
                Store.Account a = pl.store.of(p.getUniqueId());
                a.name = name;
                a.oldStocks += money;
                pl.store.save();
                pl.store.log("old stocks " + name + " paid, balance $" + Text.money(before) + " -> $" + Text.money(pl.trades.economy().getBalance(p)));
                n++;
                total += money;
            }
            Files.move(f.toPath(), new File(pl.getDataFolder(), "data.yml.old-stocks").toPath());
            pl.getLogger().info("Old stocks paid out: " + n + " players, $" + Text.money(total) + (failed > 0 ? ", " + failed + " FAILED" : ""));
        } catch (IOException e) {
            pl.getLogger().severe("Old stocks: " + e + " - stopped after " + n + " players.");
        }
        for (var p : Bukkit.getOnlinePlayers()) pl.greet(p);
    }
}
