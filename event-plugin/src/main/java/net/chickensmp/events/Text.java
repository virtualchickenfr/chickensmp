package net.chickensmp.events;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;

/** Colours and text helpers in the EconomyCore style used everywhere on ChickenSMP. */
final class Text {
    static final LegacyComponentSerializer L = LegacyComponentSerializer.builder().character('&').hexColors().build();

    static final String ORANGE = "&#F97603";
    static final String YELLOW = "&#FCE300";
    static final String RED = "&#FC0000";
    static final String GREEN = "&#00FC00";
    static final String BLUE = "&#00A4FC";
    static final String PURPLE = "&#A303F9";
    static final String MINT = "&#00FC99";
    static final String PINK = "&#FC00E3";
    static final String PREFIX = BLUE + "&lEVENT &r&7» &f";

    private static final String FROM = "abcdefghijklmnopqrstuvwxyz";
    private static final String TO = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀѕᴛᴜᴠᴡxʏᴢ";

    private Text() {}

    static Component c(String legacy) {
        return L.deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }

    static void msg(CommandSender s, String m) {
        s.sendMessage(c(PREFIX + m));
    }

    static String plain(String legacy) {
        return PlainTextComponentSerializer.plainText().serialize(L.deserialize(legacy));
    }

    /** "events" → "ᴇᴠᴇɴᴛꜱ" for menu titles. */
    static String caps(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toLowerCase().toCharArray()) {
            int i = FROM.indexOf(ch);
            b.append(i < 0 ? ch : TO.charAt(i));
        }
        return b.toString();
    }

    private static final String CLICK = "\u0001";

    /** Click line of a menu item; house() puts it in the colour of the title. */
    static String click(String verb) {
        return click(verb, "CLICK");
    }

    static String click(String verb, String key) {
        return CLICK + "▶ " + CLICK + "&l&n" + key + "&r " + CLICK + "to " + verb;
    }

    /** Category, blank, "Information", white text, blank, click lines (EconomyCore layout). */
    static java.util.List<String> house(String name, String category, java.util.List<String> lore) {
        if (lore == null || lore.isEmpty()) return java.util.List.of();
        String color = name.startsWith("&#") && name.length() > 8 ? name.substring(0, 8) : BLUE;
        java.util.List<String> info = new java.util.ArrayList<>(), clicks = new java.util.ArrayList<>();
        for (String l : lore) {
            if (l.startsWith(CLICK)) { clicks.add(l.replace(CLICK, color)); continue; }
            String t = l.startsWith("&8• ") ? l.substring(4) : l;
            if (t.startsWith("&7") && !t.startsWith("&7▶")) t = "&f" + t.substring(2);
            int v = t.indexOf(": &f");
            if (t.startsWith("&f") && v > 0) t = t.substring(0, v) + ": " + YELLOW + t.substring(v + 4);
            if (t.isEmpty() && (info.isEmpty() || info.get(info.size() - 1).isEmpty())) continue;
            info.add(t);
        }
        while (!info.isEmpty() && info.get(info.size() - 1).isEmpty()) info.remove(info.size() - 1);
        java.util.List<String> out = new java.util.ArrayList<>(java.util.List.of("&7" + category, ""));
        if (!info.isEmpty()) { out.add(color + "Information"); out.addAll(info); }
        if (!clicks.isEmpty()) { if (!info.isEmpty()) out.add(""); out.addAll(clicks); }
        return out;
    }

    static String time(int seconds) {
        seconds = Math.max(0, seconds);
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    static String place(int n) {
        return switch (n) {
            case 1 -> YELLOW + "&l1ST";
            case 2 -> "&#D9D9D9&l2ND";
            case 3 -> "&#E3A06B&l3RD";
            default -> "&7" + n + "TH";
        };
    }
}
