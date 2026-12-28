package net.chickensmp.duels;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/** Wins, losses and streaks in stats.yml. */
final class Stats {
    record Row(String name, int wins, int losses, int streak) {}
    private final DuelsPlugin pl;
    private final File file;
    private final YamlConfiguration y;

    Stats(DuelsPlugin pl) {
        this.pl = pl;
        file = new File(pl.getDataFolder(), "stats.yml");
        y = YamlConfiguration.loadConfiguration(file);
    }

    void result(List<UUID> winners, List<UUID> losers) {
        for (UUID w : winners) {
            y.set(w + ".name", pl.name(w));
            y.set(w + ".wins", y.getInt(w + ".wins") + 1);
            y.set(w + ".streak", y.getInt(w + ".streak") + 1);
        }
        for (UUID l : losers) {
            y.set(l + ".name", pl.name(l));
            y.set(l + ".losses", y.getInt(l + ".losses") + 1);
            y.set(l + ".streak", 0);
        }
        try {
            y.save(file);
        } catch (IOException e) {
            pl.getLogger().warning("Couldn't save stats.yml: " + e);
        }
    }

    Row of(UUID u) { return new Row(y.getString(u + ".name", "?"), y.getInt(u + ".wins"), y.getInt(u + ".losses"), y.getInt(u + ".streak")); }

    List<Row> top() {
        List<Row> l = new ArrayList<>();
        for (String k : y.getKeys(false)) l.add(new Row(y.getString(k + ".name", "?"), y.getInt(k + ".wins"), y.getInt(k + ".losses"), y.getInt(k + ".streak")));
        l.removeIf(r -> r.wins == 0);
        l.sort((p, q) -> q.wins != p.wins ? q.wins - p.wins : p.losses - q.losses);
        return l.subList(0, Math.min(10, l.size()));
    }
}
