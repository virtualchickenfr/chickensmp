package dev.killeffects;

import java.util.function.DoubleConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Ready-made pieces every v5 effect is put together from (positions in the killer frame, see {@link Kit}). */
final class Show {
    private Show() {}

    static final int FIRE = 0xFF7A1A, ICE = 0x7FD8FF, SOUL = 0x2FE6E0, VOID = 0xB43CFF, GOLD = 0xFFD23A, BLOOD = 0xFF2A1A, HOLY = 0xFFE9A0, WHITE = 0xFFFFFF, GREEN = 0x5BFF6A, PINK = 0xFF5FD2, BLUE = 0x3AA0FF;

    static Location L(Fx fx, double x, double y, double z) { return Kit.at(fx, x, y, z); }

    // ------------------------------------------------------------------ sprites

    /** Always looks at the viewer. */
    static Spr spr(Fx fx, Sheet s, double x, double y, double z, int rgb) { return new Spr(fx, s, L(fx, x, y, z), rgb, Display.Billboard.CENTER); }
    static Spr spr(Fx fx, Sheet s, Location l, int rgb) { return new Spr(fx, s, l, rgb, Display.Billboard.CENTER); }
    /** Stands upright and turns to the viewer (beams, lightning, fire). */
    static Spr up(Fx fx, Sheet s, Location l, int rgb) { return new Spr(fx, s, l, rgb, Display.Billboard.VERTICAL); }
    /** Lies on the ground. */
    static Spr ground(Fx fx, Sheet s, double x, double y, double z, int rgb) { return new Spr(fx, s, L(fx, x, y, z), rgb, Display.Billboard.FIXED).flat(); }
    /** Fixed in the world, facing the killer. */
    static Spr fixed(Fx fx, Sheet s, double x, double y, double z, int rgb) { return new Spr(fx, s, L(fx, x, y, z), rgb, Display.Billboard.FIXED).face(0, 0, 0); }

    /** Bright flash of light: big glow and a star flare. */
    static void flash(Fx fx, Location l, int rgb, double size) {
        Spr g = spr(fx, Sheet.GLOW, l, rgb).size(size * .35).apply(0), f = spr(fx, Sheet.FLARE, l, rgb).size(size * .4).apply(0);
        fx.later(1, () -> { g.size(size).apply(2); f.size(size * 1.35).roll(20).apply(2); });
        fx.later(4, () -> { g.size(size * 1.15).alpha(0).apply(7); f.size(size * .5).alpha(0).roll(25).apply(5); });
        fx.later(12, () -> { g.remove(); f.remove(); });
    }

    /** Glow that stays: returns the sprite (fade it out yourself). */
    static Spr glow(Fx fx, Location l, int rgb, double size, int in) {
        Spr g = spr(fx, Sheet.GLOW, l, rgb).size(.01).alpha(0).apply(0);
        fx.later(1, () -> g.size(size).alpha(1).apply(in));
        return g;
    }

    /** Shock wave on the ground, runs out to `radius`. */
    static void shock(Fx fx, double x, double y, double z, int rgb, double radius, int ticks) { shock(fx, ground(fx, Sheet.RING, x, y, z, rgb), radius, ticks); }
    /** Shock wave that faces the viewer. */
    static void shockUp(Fx fx, Location l, int rgb, double radius, int ticks) { shock(fx, spr(fx, Sheet.RING, l, rgb), radius, ticks); }

    private static void shock(Fx fx, Spr r, double radius, int ticks) {
        double full = radius * 2.1;
        r.size(full * .08).apply(0);
        int a = Math.max(2, ticks / 4), b = Math.max(2, ticks / 3), c = Math.max(3, ticks - a - b);
        fx.later(1, () -> r.size(full * .56).apply(a));
        fx.later(1 + a, () -> r.size(full * .84).alpha(.75).apply(b));
        fx.later(1 + a + b, () -> r.size(full).alpha(0).apply(c));
        fx.later(2 + a + b + c, r::remove);
    }

    /** Broken, glowing ground that opens quickly and closes slowly. */
    static void crack(Fx fx, double x, double z, int rgb, double size, int stay) {
        Spr c = ground(fx, Sheet.CRACK, x, .025, z, rgb).size(size).roll(fx.rand(180)).apply(0);
        for (int k = 1; k < 5; k++) { int f = k; fx.later(k, () -> c.frame(f)); }
        c.fade(5 + stay, 16, 1.0);
    }

    /** Magic circle on the ground: grows, keeps turning, fades. Returns it. */
    static Spr circle(Fx fx, Sheet s, double x, double y, double z, int rgb, double size, int ticks, double degPerTick) {
        Spr c = ground(fx, s, x, y, z, rgb).size(.05).alpha(0).apply(0);
        fx.later(1, () -> c.size(size).alpha(1).roll(60).apply(9));
        for (int t = 10; t < ticks; t += 5) fx.later(t, () -> c.roll(degPerTick * 5).apply(5));
        fx.later(ticks, () -> c.size(size * 1.25).alpha(0).roll(40).apply(9));
        fx.later(ticks + 10, c::remove);
        return c;
    }

    /** Fire ball with light, sparks, shock wave and smoke. */
    static void boom(Fx fx, Location l, Sheet style, double size) {
        int rgb = style == Sheet.BOOM_SOUL ? SOUL : style == Sheet.BOOM_VOID ? VOID : FIRE;
        flash(fx, l, rgb, size * 1.5);
        spr(fx, style, l, WHITE).size(size).roll(fx.rand(180)).apply(0).play(0, 1);
        fx.later(2, () -> {
            for (int i = 0; i < 3; i++) spr(fx, style, l.clone().add(fx.rand(size * .28), fx.rand(size * .2), fx.rand(size * .28)), WHITE).size(size * (.45 + fx.rnd.nextDouble() * .3)).roll(fx.rand(180)).apply(0).play(i, 1);
        });
        fx.later(7, () -> puffs(fx, l, 5, size * .32, 0x54504E, size * .55));
        Kit.burst(fx, l, size * .95, 16, rgb, 9);
    }

    /** Fire ball without the smoke that follows. */
    static void blast(Fx fx, Location l, Sheet style, double size) {
        Spr s = spr(fx, style, l, WHITE).size(size * .7).roll(fx.rand(180)).apply(0);
        for (int k = 0; k < 10; k++) { int f = k; fx.later(k, () -> s.frame(f)); }
        fx.later(1, () -> s.size(size).apply(5));
        s.fade(6, 5, 1.15);
    }

    /** One puff of smoke. */
    static void puff(Fx fx, Location l, int rgb, double size) {
        Spr s = spr(fx, Sheet.SMOKE, l, rgb).size(size * .7).roll(fx.rand(180)).apply(0).play(0, 2);
        fx.later(1, () -> s.size(size * 1.25).roll(fx.rand(25)).apply(22));
        fx.later(2, () -> s.move(l.clone().add(fx.rand(.15), size * .35, fx.rand(.15)), 22));
    }
    static void puffs(Fx fx, Location l, int n, double spread, int rgb, double size) {
        for (int i = 0; i < n; i++) fx.later(i / 2, () -> puff(fx, l.clone().add(fx.rand(spread), fx.rand(spread * .5), fx.rand(spread)), rgb, size * (.7 + fx.rnd.nextDouble() * .5)));
    }
    /** Dust that is pushed outwards along the ground after something heavy landed. */
    static void dust(Fx fx, double x, double z, double radius, int rgb) {
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + fx.rand(.2), c = Math.cos(a), s = Math.sin(a);
            Spr p = spr(fx, Sheet.SMOKE, x + c * radius * .3, .25, z + s * radius * .3, rgb).size(radius * .35).roll(fx.rand(180)).alpha(.85).apply(0).play(2, 2);
            fx.later(1, () -> p.size(radius * .6).apply(18).move(L(fx, x + c * radius, .4, z + s * radius), 16));
        }
        fx.particle(Particle.BLOCK, L(fx, x, .1, z), 50, radius * .35, .1, radius * .35, .25, fx.groundBlock().createBlockData());
    }

    /** Lightning from the sky with light, sparks and burnt ground. */
    static void bolt(Fx fx, double x, double z, int rgb, double height) {
        for (int i = 0; i < 2; i++) {
            Spr b = up(fx, Sheet.BOLT, L(fx, x, height / 2, z), rgb).size(height * .55, height).frame(fx.rnd.nextInt(6)).apply(0);
            fx.later(2, () -> b.frame(fx.rnd.nextInt(6)));
            fx.later(4, () -> b.frame(fx.rnd.nextInt(6)).alpha(.0).apply(5));
            fx.later(10, b::remove);
        }
        flash(fx, L(fx, x, .6, z), rgb, height * .55);
        shock(fx, x, .05, z, rgb, height * .3, 9);
        fx.p(Particle.ELECTRIC_SPARK, L(fx, x, .5, z), 25, .4, .25);
    }

    /** Pillar of light, returns it (fade it yourself). */
    static Spr column(Fx fx, double x, double z, int rgb, double width, double height, int in) {
        Spr b = up(fx, Sheet.BEAM, L(fx, x, height / 2, z), rgb).size(.02, height).alpha(.6).apply(0);
        fx.later(1, () -> b.size(width, height).alpha(1).apply(in));
        return b;
    }

    /** Flames that burn in place for `ticks`. */
    static void fire(Fx fx, double x, double y, double z, double size, int ticks) {
        Spr f = up(fx, Sheet.FLAME, L(fx, x, y + size * .55, z), WHITE).size(size * .1, size * .2).apply(0).loop(ticks, 1);
        fx.later(1, () -> f.size(size * .9, size * 1.25).apply(5));
        fx.later(Math.max(6, ticks - 8), () -> f.size(size * .3, size * .1).alpha(.2).apply(8));
        fx.later(ticks, f::remove);
    }

    /** Blade light: the arc of a cut, tilted by roll. */
    static void slash(Fx fx, double x, double y, double z, int rgb, double size, double yaw, double pitch, double roll) {
        for (int side = 0; side < 2; side++) {   // text is only visible from one side
            Spr s = fixed(fx, Sheet.ARC, x, y, z, rgb).face(yaw, pitch, roll);
            if (side == 1) s.rot = new Quaternionf(s.rot).rotateY((float) Math.PI);
            s.size(size).apply(0).play(0, 1);
        }
    }

    /** Floating text that fades in; returns it. */
    static TextDisplay label(Fx fx, String legacy, double x, double y, double z, double scale, int fadeIn) {
        Location l = L(fx, x, y, z);
        l.setYaw(0);
        l.setPitch(0);
        TextDisplay t = fx.world.spawn(l, TextDisplay.class, d -> {
            d.text(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.builder().character('&').hexColors().build().deserialize(legacy));
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0));
            fx.prepareDisplay(d);
            d.setTextOpacity((byte) 8);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) Math.toRadians(fx.face())), new Vector3f((float) scale), new Quaternionf()));
        });
        fx.trackEntity(t);
        fx.later(2, () -> {
            t.setInterpolationDelay(0);
            t.setInterpolationDuration(fadeIn);
            t.setTextOpacity((byte) -1);
        });
        return t;
    }

    static String name(Fx fx) {
        Player p = fx.victim != null ? fx.victim : fx.viewer;
        return p == null ? "Steve" : p.getName();
    }

    // ------------------------------------------------------------------ props and motion

    /** 3D model of the resource pack (chickensmp:kfx/name); pivot = middle of its bottom, front to the killer. */
    static Model prop(Fx fx, String name, double x, double y, double z, double size) { return prop(Kit.root(fx), "kfx/" + name, x, y, z, size, false); }
    /** The same with the pivot in the middle of the model. */
    static Model propC(Fx fx, String name, double x, double y, double z, double size) { return prop(Kit.root(fx), "kfx/" + name, x, y, z, size, true); }
    /** One of the dungeon relics as a prop (pivot in the middle). */
    static Model relic(Fx fx, String name, double x, double y, double z, double size) { return prop(Kit.root(fx), "relic/" + name, x, y, z, size, true); }

    static Model prop(Model parent, String model, double x, double y, double z, double size, boolean centre) {
        Model m = parent.child(x, y, z);
        m.pack(model, centre);
        m.size(size);
        m.apply(0);
        return m;
    }

    /** t runs from 0 to 1 during `ticks`, one call every `every` ticks. */
    static void tw(Fx fx, int delay, int ticks, int every, DoubleConsumer step) { fx.anim(delay, Math.max(1, ticks / every), every, step); }

    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double hop(double t) { return 4 * t * (1 - t); }

    static void hurt(Fx fx) {
        fx.sound("minecraft:entity.player.hurt", 1f, .8f);
        fx.sound("minecraft:entity.player.attack.crit", .8f, .7f);
    }

    /** The victim is gone in a puff. */
    static void gone(Fx fx, Doll d, int rgb) {
        Location l = d.loc().add(0, .9 * d.scaleNow(), 0);
        puffs(fx, l, 5, .35, rgb, .9);
        d.remove();
    }

    /** The victim lies on the ground, centred on x/z; deg 0 = across, -90 = head away from the killer. */
    static void lie(Fx fx, Doll d, double x, double z, double deg) {
        double a = Math.toRadians(deg);
        d.look((float) (-fx.face() + deg), 0);
        Kit.dollAt(fx, d, x + .9 * Math.cos(a), 0, z - .9 * Math.sin(a));
        d.pose(org.bukkit.entity.Pose.SLEEPING);
    }

    /** Sprite that can be seen from both sides (two layers back to back). */
    static java.util.List<Spr> both(Fx fx, Sheet sh, double x, double y, double z, int rgb, double yaw, double pitch, double roll) {
        Spr a = fixed(fx, sh, x, y, z, rgb).face(yaw, pitch, roll), b = fixed(fx, sh, x, y, z, rgb).face(yaw, pitch, roll);
        b.rot = new Quaternionf(b.rot).rotateY((float) Math.PI);
        return java.util.List.of(a, b);
    }

    /** Upright oval portal that opens, turns and closes again. */
    static void gate(Fx fx, double x, double y, double z, double yaw, int rgb, double w, double h, int delay, int stay) {
        fx.later(delay, () -> {
            java.util.List<Spr> all = new java.util.ArrayList<>(both(fx, Sheet.HOLE, x, y, z, WHITE, yaw, 0, 0)), sw = both(fx, Sheet.SWIRL, x, y, z, rgb, yaw, 0, 0), ri = both(fx, Sheet.HALO, x, y, z, rgb, yaw, 0, 0);
            all.addAll(sw);
            all.addAll(ri);
            for (Spr s : all) s.size(.05).apply(0);
            fx.later(1, () -> { for (Spr s : all) s.size(w * (ri.contains(s) ? 1.18 : sw.contains(s) ? .9 : 1), h * (ri.contains(s) ? 1.12 : sw.contains(s) ? .92 : 1)).apply(6); });
            fx.later(stay, () -> { for (Spr s : all) s.size(.02, h * .8).alpha(.3).apply(6); });
            fx.later(stay + 7, () -> all.forEach(Spr::remove));
        });
    }

    static void impact(Fx fx, double x, double z, int rgb, double size) {
        crack(fx, x, z, rgb, size, 34);
        shock(fx, x, .06, z, rgb, size * .8, 12);
        dust(fx, x, z, size * .55, 0xB8AEA2);
    }

    /** Things thrown off the ground: blocks of the ground itself. */
    static void rubble(Fx fx, double x, double y, double z, int n, double power) { Kit.debris(fx, L(fx, x, y, z), fx.groundBlock(), n, power, power * 2.2, .34, 34); }
    static void bits(Fx fx, double x, double y, double z, Material m, int n, double power, double up, double size) { Kit.debris(fx, L(fx, x, y, z), m, n, power, up, size, 36); }
    static void block(Fx fx, double x, double y, double z, Material m, int n, double spread) { fx.block(L(fx, x, y, z), m, n, spread, .12); }
    static void trail(Fx fx, Location a, Location b, int rgb, int n) { for (int i = 0; i < n; i++) Kit.streak(fx, a.clone().add(fx.rand(.15), fx.rand(.15), fx.rand(.15)), b, rgb, 8); }
    static Vector dir(Fx fx, double x, double y, double z) { return Kit.dir(fx, x, y, z); }
}
