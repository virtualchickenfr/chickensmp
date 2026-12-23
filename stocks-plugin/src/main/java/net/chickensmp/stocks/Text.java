package net.chickensmp.stocks;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** Colours and number formats. */
final class Text {
    static final String BLUE = "&#00A4FC", GREEN = "&#00FC00", RED = "&#FC0000", YELLOW = "&#FCE300";
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexColors().build();
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat PERCENT = new DecimalFormat("#,##0.0", DecimalFormatSymbols.getInstance(Locale.US));

    private Text() {}

    static Component color(String s) {
        return LEGACY.deserialize(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    static String money(double d) {
        return MONEY.format(Math.round(d));
    }

    /** +$1,200 in green, -$1,200 in red */
    static String profit(double d) {
        long r = Math.round(d);
        return r == 0 ? "&7$0" : (r > 0 ? GREEN + "+$" : RED + "-$") + MONEY.format(Math.abs(r));
    }

    static String percent(double from, double to) {
        double p = from <= 0 ? 0 : (to - from) / from * 100;
        return Math.abs(p) < 0.05 ? "&70.0%" : (p > 0 ? GREEN + "+" : RED + "-") + PERCENT.format(Math.abs(p)) + "%";
    }

    /** 4m 30s, 25s */
    static String time(long ms) {
        long s = Math.max(1, (ms + 999) / 1000);
        return s < 60 ? s + "s" : s % 60 == 0 ? s / 60 + "m" : s / 60 + "m " + s % 60 + "s";
    }
}
