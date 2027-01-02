package net.chickensmp.westyle;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** The server's palette: blue prefix, white text, yellow values, errors plain red without a prefix. */
final class Style {
    static final TextColor BLUE = TextColor.color(0x00A4FC), GREEN = TextColor.color(0x00FC00), YELLOW = TextColor.color(0xFCE300);
    private static final TextReplacementConfig VALUES = TextReplacementConfig.builder()
        .match(Pattern.compile("(?<![\\w#])-?\\d[\\d.,]*\\d%?|(?<![\\w#])-?\\d%?")).replacement((m, b) -> b.color(YELLOW)).build();
    private static final TextReplacementConfig CALM = TextReplacementConfig.builder().match(Pattern.compile("!(?=\\s|$)")).replacement(".").build();

    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    private Style() {}

    static Component prefix(boolean guard) {
        return Component.text().append(Component.text(guard ? "WORLDGUARD " : "WORLDEDIT ", BLUE, TextDecoration.BOLD))
            .append(Component.text("» ", NamedTextColor.GRAY)).build();
    }

    /** Several lines in one go (//size, /rg define): only the first one has the prefix. */
    static boolean first(UUID player) {
        long now = System.currentTimeMillis();
        LAST.values().removeIf(t -> now - t > 1000);
        Long before = LAST.put(player, now);
        return before == null || now - before > 75;
    }

    static Component restyle(String json, boolean guard, boolean first) {
        Component c = GsonComponentSerializer.gson().deserialize(json);
        TextColor main = mainColor(c);
        if (NamedTextColor.LIGHT_PURPLE.equals(main)) return info(c, guard, first);
        if (NamedTextColor.RED.equals(main)) return c.replaceText(CALM);
        return recolor(c);
    }

    static Component info(Component c, boolean guard, boolean first) {
        return Component.text().append(first ? prefix(guard) : Component.empty())
            .append(Component.text().color(NamedTextColor.WHITE).append(recolor(c).replaceText(VALUES).replaceText(CALM))).build();
    }

    /** The colour of the first visible text. */
    static TextColor mainColor(Component c) {
        if (c instanceof TextComponent t && !t.content().isEmpty()) return c.color();
        if (c.color() != null) return c.color();
        for (Component k : c.children()) return mainColor(k);
        return null;
    }

    static Component recolor(Component c) {
        List<Component> kids = new ArrayList<>(c.children().size());
        for (Component k : c.children()) kids.add(recolor(k));
        return c.children(kids).color(map(c.color()));
    }

    private static TextColor map(TextColor c) {
        if (!(c instanceof NamedTextColor n)) return c;
        if (n == NamedTextColor.LIGHT_PURPLE || n == NamedTextColor.DARK_PURPLE) return NamedTextColor.WHITE;
        if (n == NamedTextColor.GOLD || n == NamedTextColor.YELLOW) return YELLOW;
        if (n == NamedTextColor.AQUA || n == NamedTextColor.DARK_AQUA || n == NamedTextColor.BLUE || n == NamedTextColor.DARK_BLUE) return BLUE;
        if (n == NamedTextColor.GREEN || n == NamedTextColor.DARK_GREEN) return GREEN;
        if (n == NamedTextColor.DARK_GRAY) return NamedTextColor.GRAY;
        return c;
    }
}
