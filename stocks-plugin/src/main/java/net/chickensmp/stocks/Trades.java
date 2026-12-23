package net.chickensmp.stocks;

import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Buying and selling. Main thread only. */
final class Trades {
    static final int ALL = Integer.MAX_VALUE;
    private final StocksPlugin pl;
    private Economy eco;

    Trades(StocksPlugin pl) { this.pl = pl; }

    Economy economy() {
        if (eco == null || !eco.isEnabled()) {
            RegisteredServiceProvider<Economy> r = Bukkit.getServicesManager().getRegistration(Economy.class);
            eco = r == null ? null : r.getProvider();
        }
        return eco;
    }

    double balance(Player p) { return economy() == null ? 0 : eco.getBalance(p); }
    int max() { return Math.max(1, pl.getConfig().getInt("max-shares", 100)); }
    double feeRate() { return Math.min(50, Math.max(0, pl.getConfig().getDouble("fee-percent", 1.5))) / 100; }
    double cost(int n, double price) { return round(n * price * (1 + feeRate())); }
    double payout(int n, double price) { return round(n * price * (1 - feeRate())); }

    /** How many shares the player can buy right now. */
    int affordable(Player p) {
        double one = pl.market.price() * (1 + feeRate());
        return (int) Math.max(0, Math.min(max() - pl.store.of(p.getUniqueId()).shares, Math.floor(balance(p) / one + 1e-9)));
    }

    /** seen = the price the player saw when clicking, 0 = no check */
    boolean buy(Player p, int n, double seen) {
        double price = pl.market.price();
        if (!ready(p)) return false;
        if (seen > 0 && price > seen) return fail(p, pl.msg("price-changed").replace("%price%", Text.money(price)));
        UUID u = p.getUniqueId();
        Store.Account a = pl.store.of(u);
        int room = max() - a.shares;
        if (room <= 0) return fail(p, pl.msg("max-shares").replace("%max%", String.valueOf(max())));
        if (n == ALL) n = Math.max(1, affordable(p));
        if (n < 1) return fail(p, pl.msg("usage"));
        n = Math.min(n, room);
        double cost = cost(n, price);
        if (!eco.has(p, cost)) return fail(p, pl.msg("not-enough-money").replace("%money%", Text.money(cost)));
        if (!eco.withdrawPlayer(p, cost).transactionSuccess()) return fail(p, pl.msg("no-economy"));
        a.name = p.getName();
        a.shares += n;
        a.paid = round(a.paid + cost);
        a.heldUntil = System.currentTimeMillis() + Math.max(0, pl.getConfig().getLong("hold-minutes", 10)) * 60_000L;
        pl.store.save();
        pl.store.log(p.getName() + " buy " + n + " x $" + Text.money(price) + " = $" + Text.money(cost) + ", owns " + a.shares);
        p.sendMessage(Text.color(pl.msg("bought").replace("%amount%", String.valueOf(n)).replace("%money%", Text.money(cost)).replace("%fee%", Text.money(cost - n * price))));
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
        return true;
    }

    boolean sell(Player p, int n, double seen) {
        double price = pl.market.price();
        if (!ready(p)) return false;
        Store.Account a = pl.store.of(p.getUniqueId());
        if (n == ALL) n = a.shares;
        if (n < 1 || n > a.shares) return fail(p, pl.msg("no-shares"));
        long wait = a.heldUntil - System.currentTimeMillis();
        if (wait > 0) return fail(p, pl.msg("hold").replace("%time%", Text.time(wait)));
        if (seen > 0 && price < seen) return fail(p, pl.msg("price-changed").replace("%price%", Text.money(price)));
        double money = payout(n, price), paid = round(a.paid * n / a.shares), profit = money - paid;
        // the shares go first: if the deposit fails they come back
        a.shares -= n;
        a.paid = a.shares == 0 ? 0 : round(a.paid - paid);
        if (!eco.depositPlayer(p, money).transactionSuccess()) {
            a.shares += n;
            a.paid = round(a.paid + paid);
            return fail(p, pl.msg("no-economy"));
        }
        a.name = p.getName();
        a.earned = round(a.earned + profit);
        pl.store.save();
        pl.store.log(p.getName() + " sell " + n + " x $" + Text.money(price) + " = $" + Text.money(money) + ", profit $" + Text.money(profit) + ", owns " + a.shares);
        p.sendMessage(Text.color(pl.msg("sold").replace("%amount%", String.valueOf(n)).replace("%money%", Text.money(money)).replace("%profit%", Text.profit(profit))));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.6f);
        return true;
    }

    private boolean ready(Player p) {
        if (economy() == null) return fail(p, pl.msg("no-economy"));
        long wait = pl.market.opensIn();
        return wait <= 0 || fail(p, pl.msg("closed").replace("%time%", Text.time(wait)));
    }

    private boolean fail(Player p, String m) {
        p.sendMessage(Text.color(m));
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
        return false;
    }

    static double round(double d) { return Math.round(d * 100) / 100.0; }
}
