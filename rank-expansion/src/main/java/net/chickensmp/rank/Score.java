package net.chickensmp.rank;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Up to 200 points each for kills, K/D, playtime, money and shards. Early steps are quick, later ones take longer (logarithm). */
record Score(int kills, int kd, int playtime, int money, int shards) {
    private static final String[] TIERS = {"COPPER", "IRON", "GOLD", "EMERALD", "DIAMOND", "NETHERITE", "CHAMPION"};
    private static final String[] COLORS = {"&#F97603", "&#AAAAAA", "&#FCE300", "&#00FC00", "&#00A4FC", "&#A303F9", "&#FC0000"};
    private static final int TIER = 150, STEP = 50;
    private static final Pattern TIME = Pattern.compile("(\\d+)\\s*([a-z]+)");

    static Score of(double kills, double deaths, double hours, double money, double shards, double fullKills, double fullKd, double fullHours, double fullMoney, double fullShards) {
        double kd = kills / Math.max(1, deaths);
        return new Score(log(kills, fullKills, 100), (int) Math.round(200 * Math.min(1, kd / fullKd) * Math.min(1, kills / 50)), // a few lucky kills are no K/D yet
            log(hours, fullHours, 240), log(money, fullMoney, 1000), log(shards, fullShards, 100));
    }

    /** steep = how much bigger "full" is than the value where the curve starts to flatten. */
    private static int log(double v, double full, double steep) {
        return v <= 0 ? 0 : (int) Math.round(200 * Math.min(1, Math.log1p(v / full * steep) / Math.log1p(steep)));
    }

    int points() { return kills + kd + playtime + money + shards; }
    private int tier() { return Math.min(TIERS.length - 1, points() / TIER); }
    String color() { return COLORS[tier()]; }
    String name() {
        int t = tier();
        return t == TIERS.length - 1 ? TIERS[t] : TIERS[t] + " " + "I".repeat(3 - points() % TIER / STEP);
    }
    String parts() { return "kills " + kills + ", kd " + kd + ", playtime " + playtime + ", money " + money + ", shards " + shards + " = " + points(); }

    /** EconomyCore's short numbers: 1.23M, 4.32K, $1.35B, 1,234 */
    static double number(String s) {
        String t = s.replaceAll("[^0-9.A-Za-z]", "").toUpperCase(Locale.ROOT);
        Matcher m = Pattern.compile("([0-9.]+)([A-Z]*)").matcher(t);
        if (!m.matches()) return 0;
        try {
            return Double.parseDouble(m.group(1)) * switch (m.group(2)) { case "K" -> 1e3; case "M" -> 1e6; case "B" -> 1e9; case "T" -> 1e12; case "Q", "QA" -> 1e15; default -> 1; };
        } catch (NumberFormatException e) { return 0; }
    }

    /** "20d 22h", "4m 32s" in hours, -1 when it is no time. */
    static double hours(String s) {
        Matcher m = TIME.matcher(s.toLowerCase(Locale.ROOT));
        double h = 0;
        boolean any = false;
        while (m.find()) {
            double n = Double.parseDouble(m.group(1));
            h += switch (m.group(2)) { case "y" -> n * 8760; case "mo" -> n * 720; case "w" -> n * 168; case "d" -> n * 24; case "h" -> n; case "m" -> n / 60; case "s" -> n / 3600; default -> 0; };
            any = true;
        }
        return any ? h : -1;
    }
}
