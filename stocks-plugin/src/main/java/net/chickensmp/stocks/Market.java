package net.chickensmp.stocks;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;

/** The price of the share: price-per-player x players online. Keeps the history for the charts. */
final class Market {
    static final int SLOT_MINUTES = 5, SLOTS = 288; // 24 hours
    private static final int SLOT_SECONDS = SLOT_MINUTES * 60;

    private final StocksPlugin pl;
    final List<Double> history = new ArrayList<>(); // average price of every finished 5 minutes, oldest first
    double sum;
    int seconds;
    double record;
    private int players;
    private double price;
    private long opensAt, recordTold;

    Market(StocksPlugin pl) {
        this.pl = pl;
        opensAt = System.currentTimeMillis() + Math.max(0, pl.getConfig().getLong("open-delay-minutes", 5)) * 60_000L;
        count();
    }

    double price() { return price; }
    int players() { return players; }
    /** Milliseconds until trading starts, 0 = open. */
    long opensIn() { return Math.max(0, opensAt - System.currentTimeMillis()); }

    void openNow() { opensAt = 0; }

    /** Every second. Returns true if the price moved. */
    boolean tick() {
        double before = price;
        count();
        if (opensIn() > 0 || Bukkit.getOnlinePlayers().isEmpty()) return before != price; // no history while everyone is still coming back
        sum += price;
        if (++seconds >= SLOT_SECONDS) {
            history.add(Math.round(sum / seconds * 100) / 100.0);
            while (history.size() > SLOTS) history.removeFirst();
            sum = 0;
            seconds = 0;
        }
        if (price > record) {
            boolean first = record <= 0;
            record = price;
            long gap = pl.getConfig().getLong("record-broadcast-minutes", 10) * 60_000L, now = System.currentTimeMillis();
            if (!first && gap > 0 && now - recordTold >= gap) {
                recordTold = now;
                Bukkit.broadcast(Text.color(pl.msg("record").replace("%price%", Text.money(price)).replace("%players%", String.valueOf(players))));
            }
        }
        return before != price;
    }

    private void count() {
        boolean once = pl.getConfig().getBoolean("count-once-per-connection", true);
        List<String> ignored = pl.getConfig().getStringList("ignored-worlds");
        Set<InetAddress> seen = new HashSet<>();
        int n = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ignored.contains(p.getWorld().getName()) || vanished(p)) continue;
            InetAddress a = p.getAddress() == null ? null : p.getAddress().getAddress();
            // the local address belongs to proxies like Geyser, not to one player
            if (once && a != null && !a.isLoopbackAddress() && !seen.add(a)) continue;
            n++;
        }
        players = n;
        price = Math.max(1, n) * Math.max(1, pl.getConfig().getDouble("price-per-player", 1000));
    }

    private static boolean vanished(Player p) {
        for (MetadataValue v : p.getMetadata("vanished")) if (v.asBoolean()) return true;
        return false;
    }

    /** The last bars of the chart, the newest one is the live price. slots = how many 5-minute steps one bar covers. */
    List<Double> bars(int count, int slots) {
        List<Double> out = new ArrayList<>();
        for (int end = history.size(); end > 0 && out.size() < count - 1; end -= slots) {
            List<Double> part = history.subList(Math.max(0, end - slots), end);
            out.addFirst(part.stream().mapToDouble(d -> d).average().orElse(price));
        }
        out.add(price);
        return out;
    }
}
