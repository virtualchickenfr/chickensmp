package net.chickensmp.stocks;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;

/** One line of a screen: pictures of the resource pack and text placed to the pixel. */
final class Line {
    private static final Key ART = Key.key("chickensmp", "stocks"), FONT = Key.key("chickensmp", "stocks_text");
    // width of the characters 32-126 in the text font
    private static final String WIDTHS = "42466662444626266666666666225656766666666466666666666666666464663666665662653666666646666664247";
    private final List<Component> parts = new ArrayList<>();
    private int w;

    Line text(String s) {
        parts.add(Text.color(s).font(FONT));
        w += width(s);
        return this;
    }

    Line art(char c, int advance) {
        parts.add(Component.text(String.valueOf(c)).font(ART).color(NamedTextColor.WHITE).shadowColor(ShadowColor.none()));
        w += advance;
        return this;
    }

    Line pad(int n) {
        if (n == 0) return this;
        StringBuilder s = new StringBuilder();
        for (int i = 7, left = Math.abs(n); i >= 0; i--) for (; left >= 1 << i; left -= 1 << i) s.append((char) ((n > 0 ? 0xE010 : 0xE018) + i));
        parts.add(Component.text(s.toString()).font(ART));
        w += n;
        return this;
    }

    /** Text in a box: align -1 left, 0 centre, 1 right. */
    Line cell(String s, int box, int align, int margin) {
        int free = box - width(s), left = align < 0 ? margin : align > 0 ? free - margin : free / 2;
        return pad(left).text(s).pad(free - left);
    }

    Line fill(int to) { return pad(to - w); }

    Component build() { return Component.empty().children(parts); }

    static int width(String s) {
        int n = 0;
        boolean bold = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < s.length()) {
                char d = s.charAt(i + 1);
                if (d == '#') {
                    i += 7;
                    bold = false;
                } else {
                    i++;
                    bold = d == 'l' || bold && "kmno".indexOf(d) >= 0;
                }
                continue;
            }
            n += (c >= ' ' && c < 127 ? WIDTHS.charAt(c - ' ') - '0' : 6) + (bold ? 1 : 0);
        }
        return n;
    }
}
