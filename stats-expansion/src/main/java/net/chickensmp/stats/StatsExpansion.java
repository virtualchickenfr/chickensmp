package net.chickensmp.stats;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.ZoneId;

import java.util.Locale;

/**
 * PlaceholderAPI expansion (loaded from plugins/PlaceholderAPI/expansions, no restart):
 * %chickenstats_kd% = kills / deaths (2 decimals, deaths 0 counts as 1), from EconomyCore's
 * %economy_kills% and %economy_deaths%.
 * %chickenstats_peak% = most players ever online at once, %chickenstats_peak_date% = when (dd.MM.yyyy).
 * Stored in plugins/PlaceholderAPI/chickenstats-peak.txt as "count;date".
 */
public class StatsExpansion extends PlaceholderExpansion {
    @Override public String getIdentifier() { return "chickenstats"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.1.0"; }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer p, String params) {
        if (params.equalsIgnoreCase("peak") || params.equalsIgnoreCase("peak_date")) {
            update();
            return params.equalsIgnoreCase("peak") ? String.valueOf(peak) : peakDate;
        }
        if (p == null) return "";
        if (params.equalsIgnoreCase("kd")) {
            double k = num(PlaceholderAPI.setPlaceholders(p, "%economy_kills%"));
            double d = num(PlaceholderAPI.setPlaceholders(p, "%economy_deaths%"));
            return String.format(Locale.ROOT, "%.2f", k / Math.max(1, d));
        }
        return null;
    }

    private int peak = -1;
    private String peakDate = "";
    private long lastCheck;

    private File file() { return new File(Bukkit.getPluginsFolder(), "PlaceholderAPI/chickenstats-peak.txt"); }

    private synchronized void update() {
        if (peak < 0) {
            try {
                String[] a = Files.readString(file().toPath(), StandardCharsets.UTF_8).trim().split(";");
                peak = Integer.parseInt(a[0].trim());
                peakDate = a.length > 1 ? a[1].trim() : "";
            } catch (Exception e) { peak = 0; }
        }
        long now = System.currentTimeMillis();
        if (now - lastCheck < 1000) return;
        lastCheck = now;
        int online = Bukkit.getOnlinePlayers().size();
        if (online > peak) {
            peak = online;
            LocalDate d = LocalDate.now(ZoneId.of("Europe/Berlin"));
            peakDate = String.format(Locale.ROOT, "%02d.%02d.%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
            try { Files.writeString(file().toPath(), peak + ";" + peakDate, StandardCharsets.UTF_8); } catch (Exception ignored) {}
        }
    }

    private static double num(String s) {
        try { return Double.parseDouble(s.replaceAll("[^0-9.]", "")); } catch (Exception e) { return 0; }
    }
}
