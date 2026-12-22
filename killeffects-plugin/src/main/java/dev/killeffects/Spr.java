package dev.killeffects;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** One sprite of the font chickensmp:kfx in the world: grows, turns and fades smoothly on the client. */
final class Spr {
    private static final Key FONT = Key.key("chickensmp", "kfx");

    final Fx fx;
    final Sheet sheet;
    final TextDisplay d;
    int rgb;
    double w = 1, h = 1, alpha = 1;
    Quaternionf rot = new Quaternionf();
    Location pos;
    private int frame;
    private boolean added, gone;

    Spr(Fx fx, Sheet sheet, Location at, int rgb, Display.Billboard bb) {
        this.fx = fx;
        this.sheet = sheet;
        this.rgb = rgb;
        this.pos = clean(at);
        // enters the world with its first apply(), so nobody sees it in a wrong pose
        TextDisplay t = this.d = fx.world.createEntity(this.pos, TextDisplay.class);
        t.text(text(0));
        t.setDefaultBackground(false);
        t.setBackgroundColor(Color.fromARGB(0));
        t.setShadowed(false);
        t.setLineWidth(4000);
        fx.prepareDisplay(t);
        t.setBillboard(bb);
        fx.trackEntity(d);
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
        for (int l = 0; l < sheet.layers; l++) {
            String s = (l > 0 ? back : "") + (char) (sheet.first + k * sheet.layers + l);
            c = c.append(Component.text(s).color(TextColor.color(l == sheet.tint ? rgb : 0xFFFFFF)));
        }
        return c.font(FONT);
    }

    /** Lies on the ground, picture towards the sky. */
    Spr flat() {
        rot = new Quaternionf().rotateY((float) Math.toRadians(fx.face())).rotateX((float) (-Math.PI / 2));
        return this;
    }

    /** Stands upright, looks at the killer (yaw = extra turn). */
    Spr face(double yaw, double pitch, double roll) {
        rot = new Quaternionf().rotateY((float) Math.toRadians(fx.face() + yaw)).rotateX((float) Math.toRadians(pitch)).rotateZ((float) Math.toRadians(roll));
        return this;
    }

    /** Turns the picture in its own plane. */
    Spr roll(double deg) {
        rot = new Quaternionf(rot).rotateZ((float) Math.toRadians(deg));
        return this;
    }

    Spr size(double s) { return size(s, s * 1.0); }
    Spr size(double w, double h) { this.w = w; this.h = h; return this; }
    Spr alpha(double a) { this.alpha = a; return this; }
    Spr color(int c) { this.rgb = c; d.text(text(frame)); return this; }

    Spr frame(int k) {
        frame = Math.max(0, Math.min(sheet.frames - 1, k));
        d.text(text(frame));
        return this;
    }

    /** Sends size, turn and opacity, the client blends them over dur ticks. */
    Spr apply(int dur) {
        if (added ? !d.isValid() : gone) return this;
        // a picture is 1 block high (40 font pixels) and wide/40 blocks wide at scale 1
        float sx = (float) Math.max(1e-3, w * 40.0 / sheet.wide), sy = (float) Math.max(1e-3, h);
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(Math.max(0, dur));
        Vector3f off = new Quaternionf(rot).transform(new Vector3f(-0.0125f * sx, 0, 0));
        d.setTransformation(new Transformation(off, new Quaternionf(rot), new Vector3f(sx, sy, 1f), new Quaternionf()));
        d.setTextOpacity((byte) (int) Math.max(6, Math.min(255, Math.round(alpha * 255))));
        if (!added) {
            added = true;
            fx.world.addEntity(d);
            for (org.bukkit.entity.Player p : fx.world.getPlayers()) if (p.getUniqueId().getMostSignificantBits() == 0) p.hideEntity(fx.plugin, d); // Bedrock has no picture font
        }
        return this;
    }

    Spr move(Location l, int dur) {
        if (!d.isValid()) return this;
        pos = clean(l);
        d.setTeleportDuration(Math.max(0, Math.min(59, dur)));
        d.teleport(pos);
        return this;
    }

    /** Plays all pictures once, then disappears. */
    Spr play(int delay, int every) {
        for (int k = 0; k < sheet.frames; k++) {
            int f = k;
            fx.later(delay + k * every, () -> frame(f));
        }
        fx.later(delay + sheet.frames * every, this::remove);
        return this;
    }

    /** Loops the pictures for `ticks`. */
    Spr loop(int ticks, int every) {
        int off = fx.rnd.nextInt(sheet.frames);
        for (int k = 0; k * every < ticks; k++) {
            int f = (k + off) % sheet.frames;
            fx.later(k * every, () -> frame(f));
        }
        return this;
    }

    /** After `delay` it fades out in `dur` ticks while growing by `grow`, then it is removed. */
    Spr fade(int delay, int dur, double grow) {
        fx.later(delay, () -> size(w * grow, h * grow).alpha(0).apply(dur));
        fx.later(delay + dur, this::remove);
        return this;
    }

    void remove() {
        gone = true;
        if (d.isValid()) d.remove();
    }
}
