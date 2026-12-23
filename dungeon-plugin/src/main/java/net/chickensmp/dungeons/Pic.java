package net.chickensmp.dungeons;

import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One picture of the font chickensmp:kfx (made for the kill effects, server-config/pack/killfx) in the world.
 * It grows, turns and fades smoothly on the client. Used by the relic abilities; hidden from Bedrock players.
 */
final class Pic {
    static final int FIRE = 0xFF7A1A, ICE = 0x7FD8FF, VOID = 0xB43CFF, WHITE = 0xFFFFFF;

    /** first character, pictures, layers per picture, layer that takes the colour (-1 = none), width at height 40 (see Sheet.java of the kill effects) */
    enum Sheet {
        GLOW(0xE000, 1, 2, 0, 40), FLARE(0xE002, 1, 2, 0, 40), RING(0xE004, 1, 2, 0, 40), ARC(0xE012, 10, 2, 0, 40),
        BOOM(0xE026, 16, 1, -1, 40), BOOM_SOUL(0xE036, 16, 1, -1, 40), BOOM_VOID(0xE046, 16, 1, -1, 40), SPLASH(0xE086, 10, 2, 0, 40),
        CRACK(0xE09A, 5, 3, 1, 40), ARCANE(0xE0A9, 1, 2, 0, 40), SWIRL(0xE0B3, 1, 2, 0, 40), GALAXY(0xE0B5, 1, 2, -1, 40), SCRATCH(0xE0C4, 1, 2, 0, 40);

        final int first, frames, layers, tint, wide;

        Sheet(int first, int frames, int layers, int tint, int wide) {
            this.first = first;
            this.frames = frames;
            this.layers = layers;
            this.tint = tint;
            this.wide = wide;
        }
    }

    private static final Key FONT = Key.key("chickensmp", "kfx");
    private final Relics rs;
    private final Sheet sheet;
    private final TextDisplay d;
    private final int rgb;
    private double size = 1, alpha = 1;
    private Quaternionf rot = new Quaternionf();
    private boolean added;

    private Pic(Relics rs, Sheet sheet, Location at, int rgb, Display.Billboard bb) {
        this.rs = rs;
        this.sheet = sheet;
        this.rgb = rgb;
        d = at.getWorld().createEntity(clean(at), TextDisplay.class); // enters the world with its first apply()
        d.text(text(0));
        d.setDefaultBackground(false);
        d.setBackgroundColor(Color.fromARGB(0));
        d.setShadowed(false);
        d.setLineWidth(4000);
        d.setPersistent(false);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setViewRange(2.5f);
        d.setBillboard(bb);
        d.getPersistentDataContainer().set(Relic.THROWN, PersistentDataType.STRING, "fx");
        rs.track(d);
    }

    /** Always looks at the viewer. */
    static Pic of(Relics rs, Sheet s, Location at, int rgb) {
        return new Pic(rs, s, at, rgb, Display.Billboard.CENTER);
    }

    /** Lies on the ground. */
    static Pic flat(Relics rs, Sheet s, Location at, int rgb) {
        Pic p = new Pic(rs, s, at, rgb, Display.Billboard.FIXED);
        p.rot = new Quaternionf().rotateX((float) (-Math.PI / 2));
        return p;
    }

    /** Like flat, but seen from below. */
    static Pic under(Relics rs, Sheet s, Location at, int rgb) {
        Pic p = new Pic(rs, s, at, rgb, Display.Billboard.FIXED);
        p.rot = new Quaternionf().rotateX((float) (Math.PI / 2));
        return p;
    }

    /** Fixed in the world, turned like the player looks (pitch 90 = flat like a sword swing). */
    static Pic facing(Relics rs, Sheet s, Location at, int rgb, float yaw, float pitch) {
        Pic p = new Pic(rs, s, at, rgb, Display.Billboard.FIXED);
        p.rot = new Quaternionf().rotateY((float) Math.toRadians(180 - yaw)).rotateX((float) Math.toRadians(-pitch));
        return p;
    }

    private static Location clean(Location l) {
        l = l.clone();
        l.setYaw(0);
        l.setPitch(0);
        return l;
    }

    private Component text(int k) {
        Component c = Component.empty();
        String back = String.valueOf((char) (0xF000 + sheet.wide));
        for (int l = 0; l < sheet.layers; l++)
            c = c.append(Component.text((l > 0 ? back : "") + (char) (sheet.first + k * sheet.layers + l)).color(TextColor.color(l == sheet.tint ? rgb : WHITE)));
        return c.font(FONT);
    }

    Pic size(double s) {
        size = s;
        return this;
    }

    Pic alpha(double a) {
        alpha = a;
        return this;
    }

    /** Turns the picture in its own plane. */
    Pic roll(double deg) {
        rot = new Quaternionf(rot).rotateZ((float) Math.toRadians(deg));
        return this;
    }

    Pic frame(int k) {
        d.text(text(Math.max(0, Math.min(sheet.frames - 1, k))));
        return this;
    }

    /** Sends size, turn and opacity, the client blends them over dur ticks. */
    Pic apply(int dur) {
        if (added && !d.isValid()) return this;
        float sx = (float) Math.max(1e-3, size * 40.0 / sheet.wide), sy = (float) Math.max(1e-3, size); // 1 block high at scale 1
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(Math.max(0, dur));
        d.setTransformation(new Transformation(new Quaternionf(rot).transform(new Vector3f(-0.0125f * sx, 0, 0)), new Quaternionf(rot), new Vector3f(sx, sy, 1f), new Quaternionf()));
        d.setTextOpacity((byte) (int) Math.max(6, Math.min(255, Math.round(alpha * 255))));
        if (!added) {
            added = true;
            d.getWorld().addEntity(d);
            for (Player p : d.getWorld().getPlayers()) if (p.getUniqueId().getMostSignificantBits() == 0) p.hideEntity(rs.pl, d);
        }
        return this;
    }

    Pic move(Location l, int dur) {
        if (!d.isValid()) return this;
        d.setTeleportDuration(Math.max(0, Math.min(59, dur)));
        d.teleport(clean(l));
        return this;
    }

    /** Plays all pictures once, then disappears. */
    Pic play(int every) {
        for (int k = 1; k < sheet.frames; k++) {
            int f = k;
            later(k * every, () -> frame(f));
        }
        later(sheet.frames * every, this::remove);
        return this;
    }

    /** After delay it fades out in dur ticks while growing by grow, then it is removed. */
    Pic fade(int delay, int dur, double grow) {
        later(delay, () -> size(size * grow).alpha(0).apply(dur));
        later(delay + dur, this::remove);
        return this;
    }

    void remove() {
        rs.drop(d);
    }

    private void later(int t, Runnable r) {
        Bukkit.getScheduler().runTaskLater(rs.pl, r, Math.max(1, t));
    }

    // ------------------------------------------------------------------ ready-made pieces

    private static double rand(double r) {
        return (ThreadLocalRandom.current().nextDouble() * 2 - 1) * r;
    }

    /** Short bright light with a star. */
    static void flash(Relics rs, Location l, int rgb, double size) {
        Pic g = of(rs, Sheet.GLOW, l, rgb).size(size * 0.35).apply(0), f = of(rs, Sheet.FLARE, l, rgb).size(size * 0.4).apply(0);
        g.later(1, () -> {
            g.size(size).apply(2);
            f.size(size * 1.3).roll(20).apply(2);
        });
        g.later(4, () -> {
            g.size(size * 1.15).alpha(0).apply(6);
            f.size(size * 0.5).alpha(0).roll(25).apply(5);
        });
        g.later(11, () -> {
            g.remove();
            f.remove();
        });
    }

    /** Shock wave that runs out over the ground. */
    static void shock(Relics rs, Location ground, int rgb, double radius, int ticks) {
        double full = radius * 2.1;
        int a = Math.max(2, ticks / 4), b = Math.max(2, ticks / 3), c = Math.max(3, ticks - a - b);
        Pic r = flat(rs, Sheet.RING, ground.clone().add(0, 0.06, 0), rgb).size(full * 0.08).apply(0);
        r.later(1, () -> r.size(full * 0.56).apply(a));
        r.later(1 + a, () -> r.size(full * 0.84).alpha(0.75).apply(b));
        r.later(1 + a + b, () -> r.size(full).alpha(0).apply(c));
        r.later(2 + a + b + c, r::remove);
    }

    /** Broken, glowing ground. */
    static void crack(Relics rs, Location ground, int rgb, double size, int stay) {
        Pic c = flat(rs, Sheet.CRACK, ground.clone().add(0, 0.04, 0), rgb).size(size).roll(rand(180)).apply(0);
        for (int k = 1; k < 5; k++) {
            int f = k;
            c.later(k, () -> c.frame(f));
        }
        c.fade(5 + stay, 14, 1);
    }

    /** Ball of fire (or soul fire, or void). */
    static void blast(Relics rs, Location l, Sheet style, double size) {
        Pic s = of(rs, style, l, WHITE).size(size * 0.7).roll(rand(180)).apply(0);
        for (int k = 1; k < 10; k++) {
            int f = k;
            s.later(k, () -> s.frame(f));
        }
        s.later(1, () -> s.size(size).apply(5));
        s.fade(7, 5, 1.15);
    }

    /** Swing of a blade in front of the viewer. */
    static void slash(Relics rs, Location l, int rgb, double size) {
        of(rs, Sheet.ARC, l, rgb).size(size).roll(rand(180)).apply(0).play(1);
    }

    /** Magic circle that turns and fades. */
    Pic spin(int ticks, double degPerTick) {
        double full = size;
        size(0.05).alpha(0).apply(0);
        later(1, () -> size(full).alpha(1).roll(50).apply(6));
        for (int t = 7; t < ticks; t += 5) later(t, () -> roll(degPerTick * 5).apply(5));
        later(ticks, () -> size(full * 1.2).alpha(0).roll(30).apply(7));
        later(ticks + 8, this::remove);
        return this;
    }
}
