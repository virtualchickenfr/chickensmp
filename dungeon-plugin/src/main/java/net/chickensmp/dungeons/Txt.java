package net.chickensmp.dungeons;

import java.time.Duration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Colours and text helpers in the EconomyCore style used everywhere on ChickenSMP. */
final class Txt {
    static final LegacyComponentSerializer L = LegacyComponentSerializer.builder().character('&').hexColors().build();

    static final String ORANGE = "&#F97603";
    static final String YELLOW = "&#FCE300";
    static final String RED = "&#FC0000";
    static final String GREEN = "&#00FC00";
    static final String BLUE = "&#00A4FC";
    static final String PURPLE = "&#A303F9";
    static final String PINK = "&#FC00E3";
    static String prefix = ORANGE + "&lDUNGEONS &r&7» &f";

    private static final String FROM = "abcdefghijklmnopqrstuvwxyz";
    private static final String TO = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀѕᴛᴜᴠᴡxʏᴢ";

    private Txt() {}

    static Component c(String legacy) {
        return L.deserialize(legacy == null ? "" : legacy).decoration(TextDecoration.ITALIC, false);
    }

    static void msg(CommandSender s, String m) {
        if (s != null) s.sendMessage(c(prefix + m));
    }

    static void bar(Player p, String m) {
        p.sendActionBar(c(m));
    }

    static void title(Player p, String t, String sub, int inMs, int stayMs, int outMs) {
        p.showTitle(Title.title(c(t), c(sub), Title.Times.times(Duration.ofMillis(inMs), Duration.ofMillis(stayMs), Duration.ofMillis(outMs))));
    }

    static String caps(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toLowerCase().toCharArray()) {
            int i = FROM.indexOf(ch);
            b.append(i < 0 ? ch : TO.charAt(i));
        }
        return b.toString();
    }

    static String time(long seconds) {
        seconds = Math.max(0, seconds);
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    static String plain(Component c) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(c);
    }

    static String plain(String legacy) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(L.deserialize(legacy));
    }
}
