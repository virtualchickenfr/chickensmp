package net.chickensmp.stats;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Locale;

/**
 * PlaceholderAPI expansion (loaded from plugins/PlaceholderAPI/expansions, no restart):
 * %chickenstats_kd% = kills / deaths (2 decimals, deaths 0 counts as 1), from EconomyCore's
 * %economy_kills% and %economy_deaths%.
 */
public class StatsExpansion extends PlaceholderExpansion {
    @Override public String getIdentifier() { return "chickenstats"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer p, String params) {
        if (p == null) return "";
        if (params.equalsIgnoreCase("kd")) {
            double k = num(PlaceholderAPI.setPlaceholders(p, "%economy_kills%"));
            double d = num(PlaceholderAPI.setPlaceholders(p, "%economy_deaths%"));
            return String.format(Locale.ROOT, "%.2f", k / Math.max(1, d));
        }
        return null;
    }

    private static double num(String s) {
        try { return Double.parseDouble(s.replaceAll("[^0-9.]", "")); } catch (Exception e) { return 0; }
    }
}
