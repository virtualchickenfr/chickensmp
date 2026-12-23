package net.chickensmp.stocks;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Shares of all players and the price history, in share.yml. Written off the main thread, always as a whole file. */
final class Store {
    static final class Account {
        String name = "?";
        int shares;
        double paid;       // what the current shares cost
        double earned;     // profit of everything sold so far
        long heldUntil;    // no selling before
        double oldStocks;  // money from the old stocks, the player still has to be told
    }

    private final StocksPlugin pl;
    private final Path file;
    private final Map<UUID, Account> accounts = new HashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> new Thread(r, "ChickenSMPStocks-save"));

    Store(StocksPlugin pl) {
        this.pl = pl;
        file = new File(pl.getDataFolder(), "share.yml").toPath();
    }

    void load(Market m) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file.toFile());
        m.history.addAll(y.getDoubleList("history"));
        m.record = y.getDouble("record");
        m.sum = y.getDouble("slot.sum");
        m.seconds = y.getInt("slot.seconds");
        ConfigurationSection ps = y.getConfigurationSection("players");
        if (ps == null) return;
        for (String k : ps.getKeys(false)) {
            Account a = new Account();
            a.name = ps.getString(k + ".name", "?");
            a.shares = Math.max(0, ps.getInt(k + ".shares"));
            a.paid = ps.getDouble(k + ".paid");
            a.earned = ps.getDouble(k + ".earned");
            a.heldUntil = ps.getLong(k + ".held-until");
            a.oldStocks = ps.getDouble(k + ".old-stocks");
            try {
                accounts.put(UUID.fromString(k), a);
            } catch (IllegalArgumentException e) {
                pl.getLogger().warning("share.yml: " + k + " is not a player id");
            }
        }
    }

    Account of(UUID u) { return accounts.computeIfAbsent(u, k -> new Account()); }

    List<Map.Entry<UUID, Account>> top() {
        return accounts.entrySet().stream().filter(e -> e.getValue().shares > 0)
            .sorted(Comparator.comparingInt((Map.Entry<UUID, Account> e) -> -e.getValue().shares).thenComparing(e -> e.getValue().paid)).toList();
    }

    int sharesOut() { return accounts.values().stream().mapToInt(a -> a.shares).sum(); }

    void save() {
        YamlConfiguration y = new YamlConfiguration();
        Market m = pl.market;
        y.set("record", m.record);
        y.set("slot.sum", m.sum);
        y.set("slot.seconds", m.seconds);
        y.set("history", List.copyOf(m.history));
        accounts.forEach((u, a) -> {
            if (a.shares == 0 && a.earned == 0 && a.oldStocks == 0) return;
            String k = "players." + u + ".";
            y.set(k + "name", a.name);
            y.set(k + "shares", a.shares);
            y.set(k + "paid", a.paid);
            y.set(k + "earned", a.earned);
            if (a.heldUntil > System.currentTimeMillis()) y.set(k + "held-until", a.heldUntil);
            if (a.oldStocks > 0) y.set(k + "old-stocks", a.oldStocks);
        });
        String text = y.saveToString();
        io.execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                Path tmp = file.resolveSibling("share.yml.tmp");
                Files.writeString(tmp, text, StandardCharsets.UTF_8);
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                pl.getLogger().severe("Couldn't save share.yml: " + e);
            }
        });
    }

    void log(String line) {
        String s = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " " + line + "\n";
        io.execute(() -> {
            try {
                Files.writeString(file.resolveSibling("trades.log"), s, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                pl.getLogger().warning("Couldn't write trades.log: " + e);
            }
        });
    }

    void close() {
        save();
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) pl.getLogger().severe("Saving took too long.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
