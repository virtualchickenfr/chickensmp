package dev.killeffects;

import static dev.killeffects.Show.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Pose;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

/** v5 effects: legendary and mythic. */
final class E3 {
    private E3() {}

    // ================================================================== legendary

    static void meteor(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        circle(fx, Sheet.DEMON, 0, .05, 0, FIRE, 7, 44, 5);
        circle(fx, Sheet.RETICLE, 0, .06, 0, BLOOD, 3.4, 44, -8);
        Spr sky = spr(fx, Sheet.GLOW, -9, 15, -9, FIRE).size(.5).alpha(.3).apply(0);
        fx.later(1, () -> sky.size(9).alpha(1).apply(16));
        sky.fade(22, 12, 1);
        fx.sound(1, "minecraft:entity.wither.spawn", .5f, .6f);
        fx.sound(8, "minecraft:entity.ghast.shoot", 1.6f, .4f);
        fx.sound(16, "minecraft:item.elytra.flying", 1.2f, 1.2f);
        fx.later(4, () -> d.look((float) (-fx.face() + 135), -55));
        Model m = propC(fx, "meteor", -10, 17, -10, 1.6);
        Spr[] tail = new Spr[6];
        fx.later(8, () -> { for (int i = 0; i < 6; i++) tail[i] = spr(fx, Sheet.FLAME, -10, 17, -10, WHITE).size(3.8 - i * .45).apply(0).loop(46, 1); });
        tw(fx, 10, 34, 1, t -> {
            double e = t * t * .55 + t * .45, x = lerp(-10, 0, e), y = lerp(17, 1.1, e), z = lerp(-10, 0, e);
            m.at(x, y, z).rot(t * 500, t * 380, 0).apply(1);
            for (int i = 0; i < 6; i++) if (tail[i] != null) tail[i].move(L(fx, x - (i + .3) * .62, y + (i + .3) * .95, z - (i + .3) * .62 + .1), 1);
            puff(fx, L(fx, x - 2.4, y + 3.4, z - 2.4), 0x4A4442, 2.4);
            fx.p(Particle.LAVA, L(fx, x, y, z), 2, .5, 0);
            fx.p(Particle.FLAME, L(fx, x, y, z), 6, .7, .05);
        });
        fx.later(44, () -> {
            for (Spr s : tail) if (s != null) s.remove();
            d.remove();
            m.at(0, .35, 0).rot(20, 14, 9).squash(1.08, .88).apply(1);
            Location c = L(fx, 0, 1.4, 0);
            boom(fx, c, Sheet.BOOM, 6.6);
            for (int i = 0; i < 6; i++) { double a = i * 1.047; fx.later(1 + i % 3, () -> spr(fx, Sheet.BOOM, Math.cos(a) * 2.8, .9, Math.sin(a) * 2.8 - .6, WHITE).size(2.5).roll(fx.rand(180)).apply(0).play(0, 1)); }
            Spr p = column(fx, 0, 0, FIRE, 4.4, 9, 3);
            p.fade(6, 10, .4);
            impact(fx, 0, 0, FIRE, 9.5);
            shock(fx, 0, .5, 0, 0xFFE0B0, 9, 18);
            shockUp(fx, c, 0xFFE9C0, 6, 12);
            Kit.wave(fx, 1.4, 6, 12, 7, .9);
            rubble(fx, 0, .5, 0, 30, .32);
            for (int i = 0; i < 8; i++) { double a = i * .785, r = 2 + fx.rnd.nextDouble() * 1.8; fire(fx, Math.cos(a) * r, 0, Math.sin(a) * r, .8 + fx.rnd.nextDouble() * .9, 64 + fx.rnd.nextInt(20)); }
            fx.sound("minecraft:entity.generic.explode", 3f, .5f);
            fx.sound("minecraft:entity.dragon_fireball.explode", 2f, .5f);
            fx.sound("minecraft:entity.lightning_bolt.thunder", 2f, .5f);
            fx.sound("minecraft:item.mace.smash_ground_heavy", 2f, .5f);
        });
        fx.later(46, () -> m.squash(1, 1).apply(2));
        Spr heat = spr(fx, Sheet.GLOW, 0, .8, .2, FIRE).size(.1).alpha(0).apply(0);
        fx.later(48, () -> heat.size(5).alpha(.9).apply(2));
        fx.later(60, () -> heat.size(3.4).alpha(.35).apply(26));
        for (int i = 0; i < 12; i++) fx.later(52 + i * 3, () -> puff(fx, L(fx, fx.rand(1), 1.4, fx.rand(1)), 0x57504C, 1.6));
        fx.sound(70, "minecraft:block.lava.extinguish", 1.4f, .6f);
        fx.later(98, () -> { m.remove(); heat.remove(); bits(fx, 0, .9, 0, Material.BLACKSTONE, 14, .12, .26, .4); bits(fx, 0, .9, 0, Material.MAGMA_BLOCK, 7, .1, .28, .3); puffs(fx, L(fx, 0, .8, 0), 8, 1, 0x57504C, 1.7); fx.sound("minecraft:block.deepslate.break", 2f, .5f); });
    }

    static void dragonBreath(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        // rift in the sky behind the victim, the dragon looks through it
        double hy = 4.2, hz = -4.4;
        gate(fx, 0, hy + .2, hz - .9, 0, VOID, 6.4, 5.4, 1, 82);
        fx.sound(1, "minecraft:block.end_portal.spawn", .7f, 1.2f);
        Model head = Kit.root(fx).child(0, hy, hz - 2);
        head.item(Material.DRAGON_HEAD, 0, 0, 0, 4.4).rot(0, 22, 0).size(.01).apply(0);
        fx.later(8, () -> { head.at(0, hy, hz + .6).size(1).apply(9); fx.sound("minecraft:entity.ender_dragon.growl", 1.8f, .8f); });
        fx.later(10, () -> d.look((float) (-fx.face() + 180), -35));
        for (int s = -1; s <= 1; s += 2) { Spr e = spr(fx, Sheet.FLARE, s * .62, hy + .55, hz + 2.2, 0xE070FF).size(.05).apply(0); fx.later(18, () -> e.size(1.5).apply(4)); e.fade(26, 6, .3); }
        fx.sound(22, "minecraft:entity.ender_dragon.shoot", 1.8f, .6f);
        Spr charge = spr(fx, Sheet.GLOW, 0, hy - .7, hz + 2.6, VOID).size(.1).apply(0);
        fx.later(18, () -> charge.size(2.6).apply(8));
        charge.fade(66, 6, .3);
        tw(fx, 18, 9, 1, t -> Kit.converge(fx, L(fx, 0, hy - .7, hz + 2.6), 2.4, 4, VOID, 6));
        Location mouth = L(fx, 0, hy - .7, hz + 2.4), goal = L(fx, 0, .9, 0);
        circle(fx, Sheet.DEMON, 0, .05, 0, VOID, 5.6, 78, 4);
        // the breath: burning clouds that grow on their way
        for (int i = 0; i < 44; i++) {
            int w = 27 + i;
            fx.later(w, () -> {
                Spr b = spr(fx, Sheet.BOOM_VOID, mouth.clone().add(fx.rand(.15), fx.rand(.15), fx.rand(.15)), WHITE).size(.7).roll(fx.rand(180)).apply(0).play(0, 1);
                fx.later(1, () -> b.size(2.0 + fx.rnd.nextDouble()).roll(60).move(goal.clone().add(fx.rand(1.0), fx.rand(.5), fx.rand(1.0)), 9).apply(9));
                fx.particle(Particle.DRAGON_BREATH, goal, 3, .8, .4, .8, .02, 1f);
            });
        }
        tw(fx, 27, 44, 1, t -> {
            head.at(fx.rand(.05), hy + fx.rand(.05), hz + .6).rot(fx.rand(2), 22 + fx.rand(2), 0).apply(1);
            Kit.dollAt(fx, d, fx.rand(.06), .3 * t, fx.rand(.06) + .35 * t);
            d.scale(1 - .9 * Kit.easeIn(t));
            if ((int) (t * 44) % 5 == 0) { fx.sound("minecraft:entity.blaze.shoot", 1f, .5f); shock(fx, 0, .06, 0, VOID, 2.6, 9); }
        });
        for (int i = 0; i < 10; i++) { double a = i * .628, r = 1.2 + fx.rnd.nextDouble() * 1.5; fx.later(34 + i * 2, () -> { Spr f = spr(fx, Sheet.BOOM_VOID, Math.cos(a) * r, .4, Math.sin(a) * r, WHITE).size(1.1).apply(0).loop(44 - 2 * fx.rnd.nextInt(6), 3); f.fade(40, 6, .3); }); }
        fx.later(71, () -> {
            d.remove();
            boom(fx, L(fx, 0, 1, 0), Sheet.BOOM_VOID, 5.4);
            impact(fx, 0, 0, VOID, 7);
            shockUp(fx, L(fx, 0, 1, 0), 0xE8B8FF, 4, 10);
            fx.sound("minecraft:entity.dragon_fireball.explode", 2f, .6f);
            fx.sound("minecraft:entity.ender_dragon.growl", 1.6f, .6f);
        });
        fx.later(76, () -> head.at(0, hy, hz - 2).size(.01).apply(8));
        fx.later(86, head::remove);
    }

    /** Wings on both sides of x/y/z that beat; returns the sprites (left, right ×2 sides). */
    private static List<Spr> wings(Fx fx, int rgb) {
        List<Spr> w = new ArrayList<>();
        w.addAll(both(fx, Sheet.WING, 0, 1.4, -.3, rgb, 0, 0, 0));
        w.addAll(both(fx, Sheet.WING, 0, 1.4, -.3, rgb, 180, 0, 0));
        for (Spr s : w) s.size(.01).apply(0);
        return w;
    }
    private static void beat(Fx fx, List<Spr> w, double x, double y, double z, double size, double deg, int dur) {
        for (int i = 0; i < w.size(); i++) {
            Spr s = w.get(i);
            boolean right = i >= 2;
            double yaw = right ? 180 - deg : deg, c = Math.cos(Math.toRadians(deg)), sn = Math.sin(Math.toRadians(deg)), dx = (right ? 1 : -1) * size * .5 * c;
            s.face(yaw, 0, 0);
            if (i % 2 == 1) s.rot = new Quaternionf(s.rot).rotateY((float) Math.PI);
            s.size(size).move(L(fx, x + dx, y, z - size * .5 * sn), dur).apply(dur);
        }
    }

    static void ascension(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr big = column(fx, 0, -1.3, HOLY, 4.4, 10, 12), thin = column(fx, 0, -1.2, WHITE, 1.5, 10, 12);
        circle(fx, Sheet.HOLY, 0, .05, 0, HOLY, 5.6, 86, 2.5);
        circle(fx, Sheet.HALO, 0, .06, 0, GOLD, 6.4, 86, 0);
        fx.sound(1, "minecraft:block.beacon.activate", 1.8f, 1.2f);
        fx.sound(6, "minecraft:block.amethyst_block.resonate", 2f, 1.2f);
        int[] ch = {0, 4, 7, 12, 16, 19, 24};
        for (int i = 0; i < ch.length; i++) fx.sound(14 + i * 7, "minecraft:block.note_block.chime", 1.6f, (float) Math.pow(2, (ch[i] - 12) / 12.0));
        List<Spr> w = wings(fx, 0xFFF6DA);
        Spr halo = ground(fx, Sheet.HALO, 0, 2.3, 0, GOLD).size(.05).apply(0), star = spr(fx, Sheet.GLOW, 0, 1.2, -1.0, HOLY).size(.1).apply(0);
        fx.later(14, () -> { fx.sound("minecraft:entity.ender_dragon.flap", 1.4f, 1.3f); flash(fx, L(fx, 0, 1.4, 0), HOLY, 4.5); });
        tw(fx, 12, 66, 2, t -> {
            double y = t < .72 ? 2.0 * Kit.easeInOut(t / .72) : 2.0 + 6.5 * Kit.easeIn((t - .72) / .28), open = Kit.back(Math.min(1, t * 5)), fl = 16 + 22 * Math.sin(t * 34);
            Kit.dollAt(fx, d, 0, y, 0);
            d.look((float) -fx.face(), -28);
            beat(fx, w, 0, y + 1.55, -.22, 2.5 * Math.max(.02, open), fl, 2);
            halo.size(1.1 * Math.max(.02, open)).move(L(fx, 0, y + 2.35, 0), 2).roll(8).apply(2);
            star.size(3.6 * Math.max(.02, open)).alpha(.6).move(L(fx, 0, y + 1.2, -1.0), 2).apply(2);
        });
        for (int i = 0; i < 5; i++) fx.sound(20 + i * 11, "minecraft:entity.ender_dragon.flap", .8f, 1.5f);
        for (int i = 0; i < 26; i++) fx.later(16 + i * 2, () -> { double a = fx.rnd.nextDouble() * 6.28, r = .5 + fx.rnd.nextDouble() * 1.8; Spr f = spr(fx, Sheet.FEATHER, Math.cos(a) * r, 4.4, Math.sin(a) * r, 0xFFFBEE).size(.45 + fx.rnd.nextDouble() * .3).roll(fx.rand(180)).apply(0); fx.later(1, () -> f.move(L(fx, Math.cos(a) * r + fx.rand(.8), .1, Math.sin(a) * r + fx.rand(.8)), 34).roll(fx.rand(170)).apply(34)); f.fade(32, 8, .8); fx.p(Particle.END_ROD, L(fx, Math.cos(a) * r, .2 + fx.rnd.nextDouble() * 3, Math.sin(a) * r), 1, .1, .01); });
        fx.later(79, () -> {
            Location l = L(fx, 0, 8.6, 0);
            d.remove(); w.forEach(Spr::remove); halo.remove(); star.remove();
            flash(fx, l, WHITE, 11);
            shockUp(fx, l, HOLY, 5, 12);
            big.size(6, 10).alpha(0).apply(10); thin.size(.02, 10).alpha(0).apply(10);
            Kit.firework(fx, l, FireworkEffect.Type.BALL_LARGE, true, true, Kit.Y, Kit.W);
            fx.sound("minecraft:ui.toast.challenge_complete", 1f, 1.2f);
            fx.sound("minecraft:item.totem.use", .8f, 1.3f);
        });
        fx.later(90, () -> { big.remove(); thin.remove(); });
    }

    static void shattered(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        // reality itself breaks: cracks hang in the air
        fx.later(1, () -> d.look((float) -fx.face(), -10));
        circle(fx, Sheet.HALO, 0, .05, 0, 0x9FF0FF, 4.6, 58, 0);
        fx.sound(1, "minecraft:block.amethyst_block.resonate", 2f, .5f);
        List<Spr> cr = new ArrayList<>();
        double[][] at = {{.1, 1.35, 3.2, 0}, {-1.2, 2.2, 2.4, 1}, {1.25, .9, 2.6, 2}, {-.9, .5, 2.2, 3}, {1.0, 2.6, 2.4, 4}, {0, 1.5, 5.6, 5}};
        for (int i = 0; i < at.length; i++) {
            double[] q = at[i];
            int w = 6 + i * 7;
            fx.later(w, () -> {
                double yaw = fx.rand(14), roll = fx.rand(180);
                List<Spr> two = both(fx, Sheet.CRACK, q[0], q[1], .55 - .12 * q[3], 0xBFF4FF, yaw, 0, roll);
                for (Spr s : two) { s.size(q[2]).apply(0); for (int k = 1; k < 5; k++) { int f = k; fx.later(k, () -> s.frame(f)); } cr.add(s); }
                flash(fx, L(fx, q[0], q[1], .7), 0xDFFBFF, 1.8 + q[2] * .3);
                fx.sound("minecraft:block.glass.break", 1.4f, .6f + (float) q[3] * .1f);
                fx.sound("minecraft:entity.turtle.egg_crack", 2f, .5f);
                Kit.dollAt(fx, d, fx.rand(.05), 0, fx.rand(.05));
                fx.particle(Particle.ITEM, L(fx, q[0], q[1], .6), 14, .4, .4, .1, .08, new org.bukkit.inventory.ItemStack(Material.LIGHT_BLUE_STAINED_GLASS));
            });
        }
        fx.sound(48, "minecraft:entity.warden.sonic_charge", 1.4f, 1.6f);
        tw(fx, 48, 10, 1, t -> { for (Spr s : cr) s.alpha(.6 + .4 * Math.abs(Math.sin(t * 20))).apply(1); Kit.dollAt(fx, d, fx.rand(.04), 0, fx.rand(.04)); });
        fx.later(58, () -> {
            cr.forEach(Spr::remove);
            Rig rig = fx.rig(0, 0, 0);
            Material[] g = {Material.LIGHT_BLUE_STAINED_GLASS};
            rig.show(0);
            d.remove();
            rig.root.shatter(1, 26, 3.6, .8);
            Location c = L(fx, 0, 1.3, 0);
            flash(fx, c, 0xDFFBFF, 9);
            shockUp(fx, c, 0xBFF4FF, 5, 12);
            shock(fx, 0, .06, 0, 0x9FF0FF, 6, 14);
            spr(fx, Sheet.SPEED, c, WHITE).size(3).apply(0).fade(1, 8, 2.6);
            for (int i = 0; i < 26; i++) {
                double a = fx.rnd.nextDouble() * 6.283, u = fx.rand(.6), sp = .16 + fx.rnd.nextDouble() * .26, z = .35 + fx.rnd.nextDouble() * .6;
                Model s = Kit.root(fx).child(fx.rand(.8), .5 + fx.rnd.nextDouble() * 1.8, fx.rand(.4));
                s.boxC(i % 3 == 0 ? Material.WHITE_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS, 0, 0, 0, z, z * 1.5, .05);
                s.rot(fx.rand(180), fx.rand(180), fx.rand(180)).apply(0);
                Kit.fly(fx, s, dir(fx, Math.cos(a) * sp, .12 + u * .3 + .12, Math.sin(a) * sp), 40, .1);
            }
            Kit.burst(fx, c, 4.4, 36, 0xDFFBFF, 12);
            fx.sound("minecraft:block.glass.break", 2f, .5f);
            fx.sound("minecraft:block.glass.break", 2f, .8f);
            fx.sound("minecraft:block.amethyst_cluster.break", 2f, .6f);
            fx.sound("minecraft:entity.generic.explode", 1.2f, 1.6f);
        });
    }

    static void phoenix(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model b = propC(fx, "bird", -9, 8, -9, 1.3);
        fx.sound(1, "minecraft:entity.phantom.ambient", 1.8f, 1.5f);
        fx.sound(3, "minecraft:entity.blaze.ambient", 1.6f, .6f);
        circle(fx, Sheet.HOLY, 0, .05, 0, FIRE, 5.4, 60, 4);
        java.util.function.BiConsumer<Location, Double> tr = (l, s) -> { Spr f = spr(fx, Sheet.FLAME, l.clone().add(fx.rand(.2), .1, fx.rand(.2)), WHITE).size(1.5 * s).apply(0).play(0, 1); fx.later(1, () -> f.size(.5 * s).apply(10)); fx.p(Particle.FLAME, l, 4, .3, .02); };
        double[] last = {-9, 8, -9};
        java.util.function.BiConsumer<double[], Double> fly = (p, roll) -> { double dx = p[0] - last[0], dy = p[1] - last[1], dz = p[2] - last[2]; b.at(p[0], p[1], p[2]).rot(Math.toDegrees(Math.atan2(dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), roll).apply(1); last[0] = p[0]; last[1] = p[1]; last[2] = p[2]; };
        // circles, then dives right through the victim
        tw(fx, 1, 40, 1, t -> { double a = -2.36 + t * 9.4, r = 9 * (1 - t) + 2.6 * t, y = 8 - 4.6 * Kit.easeInOut(t) + .3 * Math.sin(t * 20); double[] p = {Math.cos(a) * r, y, Math.sin(a) * r}; fly.accept(p, 26.0); tr.accept(L(fx, p[0], p[1], p[2]), 1.0); d.look((float) (-fx.face() - Math.toDegrees(a) + 90 + 180), -30); });
        for (int i = 0; i < 4; i++) fx.sound(6 + i * 9, "minecraft:entity.phantom.flap", 1.6f, .8f);
        fx.sound(40, "minecraft:entity.phantom.swoop", 2f, 1.2f);
        double[] from = new double[3];
        fx.later(41, () -> { from[0] = last[0]; from[1] = last[1]; from[2] = last[2]; });
        tw(fx, 42, 8, 1, t -> { double[] p = {lerp(from[0], 0, t), lerp(from[1], .8, t * t), lerp(from[2], 0, t)}; fly.accept(p, 0.0); tr.accept(L(fx, p[0], p[1], p[2]), 1.5); });
        fx.later(50, () -> {
            b.size(.01).apply(1);
            Rig rig = fx.rig(0, 0, 0);
            rig.recolor(Material.BLACK_CONCRETE_POWDER);
            rig.show(0);
            d.remove();
            Location c = L(fx, 0, 1.2, 0);
            boom(fx, c, Sheet.BOOM, 6);
            impact(fx, 0, 0, FIRE, 7);
            shockUp(fx, c, GOLD, 4.6, 11);
            for (int i = 0; i < 7; i++) { double a = i * .9; fire(fx, Math.cos(a) * 1.9, 0, Math.sin(a) * 1.9, .9, 60); }
            fx.sound("minecraft:entity.generic.explode", 1.8f, .7f);
            fx.sound("minecraft:item.firecharge.use", 2f, .5f);
            fx.later(6, () -> { rig.root.vanish(0, 2); fx.particle(Particle.FALLING_DUST, c, 60, .3, .6, .3, 0, Material.BLACK_CONCRETE_POWDER.createBlockData()); });
        });
        Model ash = Kit.root(fx).child(0, 0, 0);
        fx.later(56, () -> { ash.boxC(Material.GRAY_CONCRETE_POWDER, 0, .06, 0, 1.4, .14, 1.2).boxC(Material.BLACK_CONCRETE_POWDER, .1, .16, 0, .9, .16, .8).boxC(Material.GRAY_CONCRETE_POWDER, 0, .27, 0, .45, .14, .5); ash.size(.2).apply(0); fx.later(1, () -> ash.size(1).apply(5)); });
        // rises from the ashes
        Spr glow = glow(fx, L(fx, 0, .4, 0), FIRE, .1, 1);
        tw(fx, 60, 14, 1, t -> { glow.size(3.2 * t).alpha(1).color(t > .5 ? GOLD : FIRE).apply(1); Kit.converge(fx, L(fx, 0, .5, 0), 2.4, 3, GOLD, 7); });
        fx.sound(60, "minecraft:block.beacon.power_select", 1.6f, 1.2f);
        List<Spr> w = wings(fx, 0xFF9A2A);
        fx.later(74, () -> {
            ash.remove();
            b.at(0, .6, 0).rot(0, -80, 0).apply(0);
            fx.later(1, () -> b.size(1.5).apply(3));
            last[0] = 0; last[1] = .2; last[2] = 0;
            Spr c = column(fx, 0, 0, FIRE, 3, 9, 3);
            c.fade(14, 12, .4);
            flash(fx, L(fx, 0, 1, 0), GOLD, 8);
            shock(fx, 0, .06, 0, GOLD, 6, 14);
            fx.sound("minecraft:item.totem.use", 1f, .8f);
            fx.sound("minecraft:entity.phantom.ambient", 2f, 1.7f);
        });
        tw(fx, 76, 26, 1, t -> { double a = t * 10, r = 1.6 * Math.sin(t * 3.14), y = .6 + 9.5 * Kit.easeIn(t) + 1.4 * t; double[] p = {Math.cos(a) * r, y, Math.sin(a) * r}; fly.accept(p, 0.0); tr.accept(L(fx, p[0], p[1] - .4, p[2]), 1.3); beat(fx, w, p[0], y + .5, p[2] - .2, 3.2 * Math.min(1, t * 5), 15 + 30 * Math.sin(t * 26), 1); glow.move(L(fx, p[0], y, p[2]), 1); });
        fx.later(103, () -> { Location l = L(fx, 0, 11, 0); b.remove(); w.forEach(Spr::remove); glow.remove(); flash(fx, l, GOLD, 8); Kit.firework(fx, l, FireworkEffect.Type.BURST, true, true, Kit.O, Kit.Y, Kit.R); });
    }

    static void swordRain(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        String[] sw = {"winterpiercer", "riftblade", "trinity"};
        int[] col = {ICE, VOID, GOLD};
        double[][] at = {{-1.5, .7}, {1.5, .5}, {-.9, -1.4}, {1.1, -1.3}, {0, 1.7}};
        circle(fx, Sheet.HOLY, 0, .05, 0, GOLD, 5.6, 86, 3);
        fx.sound(1, "minecraft:block.beacon.activate", 1.6f, .7f);
        Model root = Kit.root(fx);
        List<Model> all = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            boolean boss = i == 5;
            double x = boss ? 0 : at[i][0], z = boss ? 0 : at[i][1], size = boss ? 3.6 : 1.7, len = size * 1.05;
            int c = boss ? GOLD : col[i % 2], w = boss ? 52 : 6 + i * 6, j = i;
            double top = boss ? 6.6 : 4.8 + .3 * (i % 2);
            fx.later(w, () -> {
                Spr p = ground(fx, Sheet.HOLY, x, top, z, c).size(.05).apply(0), q = ground(fx, Sheet.HOLY, x, top, z, c).size(.05).apply(0);
                q.rot = new Quaternionf(q.rot).rotateY((float) Math.PI);
                double s = boss ? 4.4 : 1.9;
                fx.later(1, () -> { p.size(s).roll(50).apply(6); q.size(s).roll(-50).apply(6); });
                p.fade(boss ? 26 : 18, 6, .1); q.fade(boss ? 26 : 18, 6, .1);
                fx.sound("minecraft:block.beacon.power_select", 1.2f, boss ? .7f : 1.2f + j * .1f);
            });
            Model m = prop(root, "relic/" + (boss ? sw[2] : sw[i % 2]), x, top + len, z, .01, true);
            m.rot(boss ? 0 : i * 50, 180, 0);
            fx.later(w + 6, () -> m.size(size).at(x, top + .1, z).apply(5));
            int hit = w + (boss ? 18 : 14);
            tw(fx, hit - 2, 2, 1, t -> m.at(x, lerp(top, len * .72, t), z).apply(1));
            all.add(m);
            fx.later(hit, () -> {
                if (!boss) {
                    fx.sound("minecraft:item.trident.hit_ground", 2f, .7f + j * .06f);
                    fx.sound("minecraft:entity.iron_golem.damage", 1.2f, .8f);
                    shock(fx, x, .06, z, c, 1.8, 9);
                    crack(fx, x, z, c, 2.2, 40);
                    flash(fx, L(fx, x, .4, z), c, 2.6);
                    rubble(fx, x, .2, z, 4, .12);
                    d.look((float) (-fx.face() + fx.rand(60)), (float) fx.rand(20));
                } else {
                    d.remove();
                    Location l = L(fx, 0, 1, 0);
                    Spr cc = column(fx, 0, 0, GOLD, 3.4, 8, 1);
                    cc.fade(6, 12, .3);
                    flash(fx, l, HOLY, 9);
                    impact(fx, 0, 0, GOLD, 8);
                    shockUp(fx, l, HOLY, 4.6, 11);
                    Kit.wave(fx, 1.1, 5, 10, 6, .7);
                    rubble(fx, 0, .4, 0, 20, .26);
                    Kit.burst(fx, l, 4.6, 40, GOLD, 12);
                    fx.sound("minecraft:item.mace.smash_ground_heavy", 2f, .6f);
                    fx.sound("minecraft:entity.generic.explode", 1.6f, .7f);
                    fx.sound("minecraft:block.anvil.land", 1.2f, .5f);
                    fx.sound("minecraft:entity.lightning_bolt.thunder", 1f, 1f);
                }
            });
        }
        fx.later(44, () -> d.look((float) -fx.face(), -80));
        for (int i = 0; i < 6; i++) { Model m = all.get(i); int w = 92 + i * 2; double x = m.lpos.x, z = m.lpos.z; fx.later(w, () -> { for (int k = 0; k < 6; k++) fx.p(Particle.END_ROD, L(fx, x, .3 + k * .35, z), 2, .1, .02); m.size(.01).apply(6); }); }
        fx.sound(92, "minecraft:block.amethyst_block.chime", 2f, .7f);
        fx.later(110, root::remove);
    }

    static void titanFist(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        double top = 6.4;
        // magic gate in the sky, seen from below
        Spr[] g = new Spr[3];
        fx.later(1, () -> { Sheet[] s = {Sheet.HOLE, Sheet.ARCANE, Sheet.HALO}; for (int i = 0; i < 3; i++) { g[i] = ground(fx, s[i], 0, top - i * .03, 0, 0xFF9A3A); g[i].rot = new Quaternionf(g[i].rot).rotateY((float) Math.PI); g[i].size(.1).apply(0); } });
        fx.later(2, () -> { g[0].size(4.6).apply(8); g[1].size(6.4).apply(8); g[2].size(5.2).apply(8); });
        tw(fx, 11, 76, 2, t -> g[1].roll(8).apply(2));
        circle(fx, Sheet.RETICLE, 0, .05, 0, FIRE, 5, 50, 6);
        Spr sh = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.5).alpha(.3).apply(0);
        fx.later(6, () -> sh.size(4.4).alpha(.9).apply(18));
        fx.sound(1, "minecraft:block.end_portal.spawn", .8f, .7f);
        fx.sound(10, "minecraft:entity.warden.emerge", 1.4f, .7f);
        fx.later(8, () -> d.look((float) -fx.face(), -85));
        Model f = prop(fx, "fist", 0, top + 1, 0, 1.35);
        double[] y = {top + 1};
        // three blows, each one deeper
        double[] rest = {3.4, 3.0, 4.4};
        int[] w = {26, 42, 62};
        fx.later(14, () -> f.at(0, 4.2, 0).apply(8));
        for (int k = 0; k < 3; k++) {
            int j = k;
            fx.later(w[k] - 9, () -> { f.at(0, rest[j] + .8, 0).rot(j * 12 - 12, 0, 0).apply(6); fx.sound("minecraft:item.mace.smash_air", 1.6f, .5f + j * .1f); });
            tw(fx, w[k] - 3, 3, 1, t -> f.at(0, lerp(rest[j] + .8, j == 2 ? -.25 : .05, t * t), 0).apply(1));
            fx.later(w[k], () -> {
                f.squash(1.14, .84).apply(1);
                double s = 4.6 + j * 2;
                impact(fx, 0, 0, FIRE, s);
                flash(fx, L(fx, 0, .5, 1), 0xFFD9A0, 4.5 + j * 1.6);
                Kit.wave(fx, 1.6, 3 + j * 1.3, 7 + j * 2, 3 + j, .45 + .2 * j);
                rubble(fx, 0, .3, 0, 9 + j * 8, .2 + .05 * j);
                fx.sound("minecraft:item.mace.smash_ground_heavy", 2f, .7f - j * .1f);
                fx.sound("minecraft:entity.generic.explode", 1.2f + .4f * j, .9f - j * .15f);
                fx.sound("minecraft:entity.iron_golem.attack", 2f, .5f);
                if (j == 0) { d.pose(Pose.SWIMMING); Kit.dollAt(fx, d, 0, -.3, 0); fx.sound("minecraft:entity.player.hurt", 1.4f, .6f); }
                if (j == 1) { d.remove(); puffs(fx, L(fx, 0, .4, 0), 5, .8, 0xB8AEA2, 1.6); }
                if (j == 2) { sh.fade(0, 8, 1); shockUp(fx, L(fx, 0, .8, 0), FIRE, 5, 12); fx.sound("minecraft:entity.lightning_bolt.thunder", 1.6f, .6f); for (int i = 0; i < 6; i++) { double a = i * 1.047; fire(fx, Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6, .8, 34); } }
            });
            fx.later(w[k] + 2, () -> f.squash(.97, 1.05).apply(2));
            fx.later(w[k] + 4, () -> f.squash(1, 1).apply(2));
        }
        fx.later(80, () -> f.at(0, top + 1.5, 0).apply(12));
        fx.later(90, () -> { for (Spr s : g) s.size(.05).apply(6); fx.sound("minecraft:block.beacon.deactivate", 1.6f, .7f); f.size(.01).apply(5); });
        fx.later(97, () -> { f.remove(); for (Spr s : g) s.remove(); });
    }

    // ================================================================== mythic

    static void blackHole(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        double cy = 2.9;
        Location c = L(fx, 0, cy, 0);
        Spr aura = spr(fx, Sheet.GLOW, c, 0x7A2CFF).size(.1).apply(0), ring = spr(fx, Sheet.HALO, c.clone().add(dir(fx, 0, 0, .05)), 0xFFC27A).size(.1).apply(0), hole = spr(fx, Sheet.HOLE, c.clone().add(dir(fx, 0, 0, .1)), 0xFF9A4A).size(.1).apply(0);
        // the disc around it, tilted, seen from above and below
        List<Spr> disc = new ArrayList<>();
        for (int k = 0; k < 2; k++) for (int s = 0; s < 2; s++) { Spr q = ground(fx, k == 0 ? Sheet.GALAXY : Sheet.SWIRL, 0, cy, 0, k == 0 ? 0xFFB060 : 0xC070FF); q.rot = new Quaternionf().rotateY((float) Math.toRadians(fx.face())).rotateX((float) Math.toRadians(-90 + 24)).rotateY(s * (float) Math.PI); q.size(.1).apply(0); disc.add(q); }
        Spr gr = ground(fx, Sheet.SWIRL, 0, .05, 0, 0x8A3CFF).size(.1).alpha(.7).apply(0);
        fx.sound(1, "minecraft:block.respawn_anchor.charge", 1.6f, .5f);
        fx.sound(3, "minecraft:entity.warden.sonic_charge", 1.8f, .5f);
        fx.sound(8, "minecraft:block.portal.ambient", 2f, .5f);
        fx.sound(34, "minecraft:entity.warden.sonic_charge", 1.8f, .7f);
        for (int i = 0; i < 6; i++) fx.sound(12 + i * 10, "minecraft:entity.breeze.inhale", 2f, .5f);
        tw(fx, 2, 82, 2, t -> {
            double o = Math.min(1, t * 4), e = Kit.back(o), z = t > .93 ? Math.max(.02, (1 - t) / .07) : 1, g = 1 + .35 * t;
            aura.size(7 * e * g * z).alpha(.75).apply(2);
            hole.size(2.1 * e * g * z).apply(2);
            ring.size(2.35 * e * g * z).apply(2);
            for (int i = 0; i < 4; i++) disc.get(i).size((i < 2 ? 5.8 : 4.2) * e * g * z).alpha(i < 2 ? 1 : .7).roll((i % 2 == 0 ? -1 : 1) * (i < 2 ? 13 : 22)).apply(2);
            gr.size(6.4 * o * z).roll(-18).apply(2);
        });
        tw(fx, 6, 74, 1, t -> { for (int i = 0; i < 2; i++) { double a = fx.rnd.nextDouble() * 6.28, r = 4 + fx.rnd.nextDouble() * 1.6; Kit.streak(fx, L(fx, Math.cos(a) * r, cy + fx.rand(2.4), Math.sin(a) * r), c, i == 0 ? 0xFFB060 : 0x9A5CFF, 11); } });
        Material g = fx.groundBlock();
        for (int i = 0; i < 16; i++) {
            double a0 = i * 2.4, r0 = 1.8 + (i % 5) * .55, sz = .3 + fx.rnd.nextDouble() * .34;
            int w = 8 + i * 3;
            Model m = Kit.root(fx).child(Math.cos(a0) * r0, -sz / 2, Math.sin(a0) * r0);
            m.boxC(g, 0, 0, 0, sz, sz, sz).apply(0);
            fx.later(w, () -> block(fx, Math.cos(a0) * r0, .1, Math.sin(a0) * r0, g, 8, .2));
            tw(fx, w, 30, 1, t -> { double e = Kit.easeIn(t), a = a0 + t * 7 * (.4 + t), r = lerp(r0 + .5 * hop(t), .15, e); m.at(Math.cos(a) * r, lerp(-sz / 2, cy, Kit.easeInOut(t)), Math.sin(a) * r).rot(t * 700, t * 480, 0).size(1 - .85 * e).apply(1); });
            fx.later(w + 31, m::remove);
        }
        tw(fx, 10, 60, 1, t -> {
            double e = Kit.easeInOut(t), a = t * 15, r = 1.5 * Math.sin(t * 3.14) * (1 - .5 * t);
            Kit.dollAt(fx, d, Math.cos(a) * r, e * (cy - .2), Math.sin(a) * r);
            d.look((float) (t * 1500), (float) (50 * Math.sin(t * 9)));
            d.scale(1 - .93 * Kit.easeIn(t));
        });
        fx.later(70, () -> { d.remove(); flash(fx, c, 0xE0B0FF, 3); fx.sound("minecraft:entity.enderman.teleport", 1.6f, .4f); });
        fx.later(86, () -> {
            aura.remove(); ring.remove(); hole.remove(); disc.forEach(Spr::remove); gr.remove();
            Spr dot = spr(fx, Sheet.FLARE, c, WHITE).size(2.4).apply(0);
            fx.later(1, () -> dot.size(.1).apply(4));
            fx.later(6, dot::remove);
            fx.sound("minecraft:block.beacon.deactivate", 2f, 2f);
        });
        fx.later(94, () -> {
            boom(fx, c, Sheet.BOOM_VOID, 9);
            for (int i = 0; i < 3; i++) { int j = i; fx.later(i * 3, () -> shockUp(fx, c, j == 1 ? 0xFFC27A : 0xC08CFF, 6 + j * 1.6, 14)); }
            Spr h = ground(fx, Sheet.RING, 0, cy, 0, 0xFFD9A8);
            h.rot = new Quaternionf().rotateY((float) Math.toRadians(fx.face())).rotateX((float) Math.toRadians(-66));
            h.size(1).apply(0);
            fx.later(1, () -> h.size(15).alpha(0).apply(15));
            fx.later(17, h::remove);
            impact(fx, 0, 0, VOID, 9);
            Kit.wave(fx, 1, 6, 12, 7, .8);
            rubble(fx, 0, .5, 0, 26, .3);
            Kit.burst(fx, c, 7, 60, 0xC08CFF, 16);
            fx.sound("minecraft:entity.generic.explode", 3f, .5f);
            fx.sound("minecraft:entity.warden.sonic_boom", 3f, .5f);
            fx.sound("minecraft:entity.wither.death", .7f, 1.2f);
        });
    }

    static void judgement(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.sound(1, "minecraft:event.raid.horn", 2.5f, .7f);
        fx.sound(2, "minecraft:block.beacon.activate", 2f, .6f);
        fx.sound(6, "minecraft:block.bell.resonate", 2f, .7f);
        Spr beam = column(fx, 0, -1.3, GOLD, 3.2, 9, 14), in = column(fx, 0, -1.2, WHITE, 1.0, 9, 14);
        circle(fx, Sheet.HOLY, 0, .05, 0, GOLD, 6.4, 56, 3);
        circle(fx, Sheet.HALO, 0, .06, 0, HOLY, 7.4, 56, 0);
        // seals stacked in the sky
        List<Spr> seal = new ArrayList<>();
        for (int k = 0; k < 3; k++) { double y = 4.3 + k * 1.15, s = 2.6 + k * 1.1; int w = 6 + k * 5, j = k; for (int side = 0; side < 2; side++) { Spr q = ground(fx, k == 1 ? Sheet.ARCANE : Sheet.HOLY, 0, y, 0, GOLD); if (side == 0) q.rot = new Quaternionf(q.rot).rotateY((float) Math.PI); q.size(.05).apply(0); seal.add(q); double dir = (side == 0 ? 1 : -1) * (j % 2 == 0 ? 1 : -1); fx.later(w, () -> q.size(s).roll(70 * dir).apply(8)); tw(fx, w + 8, 48 - w - 8 + 4, 2, t -> q.roll(6 * dir).apply(2)); } fx.sound(w, "minecraft:block.beacon.power_select", 1.8f, .7f + k * .25f); }
        Model mace = Kit.root(fx).child(0, 9.5, 0);
        mace.item(Material.MACE, 0, 0, 0, 5.4).rot(0, 0, -135).size(.01).apply(0);
        fx.later(14, () -> { mace.size(1).at(0, 7.6, 0).apply(12); mace.parts.forEach(p -> { p.d.setGlowing(true); p.d.setGlowColorOverride(Kit.col(Kit.Y)); }); });
        tw(fx, 4, 48, 1, t -> { Kit.dollAt(fx, d, fx.rand(.03), .5 * Kit.easeOut(t), fx.rand(.03)); d.look((float) -fx.face(), -75); if ((int) (t * 48) % 3 == 0) fx.p(Particle.END_ROD, L(fx, fx.rand(1.5), fx.rnd.nextDouble() * 4, fx.rand(1.5)), 1, .1, .02); });
        fx.later(42, () -> { mace.at(0, 9.2, 0).apply(8); fx.sound("minecraft:item.mace.smash_air", 2f, .5f); fx.sound("minecraft:entity.ender_dragon.flap", 1.6f, .5f); });
        tw(fx, 52, 4, 1, t -> mace.at(0, lerp(9.2, 2.1, t * t), 0).apply(1));
        for (int k = 0; k < 3; k++) { int j = k; fx.later(52 + 3 - k, () -> { flash(fx, L(fx, 0, 4.3 + j * 1.15, 0), GOLD, 4 + j); seal.get(j * 2).remove(); seal.get(j * 2 + 1).remove(); fx.sound("minecraft:block.glass.break", 1.6f, .8f + j * .2f); }); }
        fx.later(56, () -> {
            d.remove();
            beam.size(7, 9).alpha(0).apply(12); in.size(3.4, 9).alpha(0).apply(9);
            Location c = L(fx, 0, 1, 0);
            boom(fx, c, Sheet.BOOM, 6);
            flash(fx, c, HOLY, 13);
            impact(fx, 0, 0, GOLD, 10);
            shock(fx, 0, .5, 0, HOLY, 9, 18);
            shockUp(fx, c, HOLY, 7, 13);
            Kit.wave(fx, 1.2, 6.6, 14, 8, .95);
            rubble(fx, 0, .5, 0, 34, .32);
            Kit.burst(fx, c, 7, 60, GOLD, 15);
            for (int i = 0; i < 4; i++) { double a = i * 1.57 + .78; fx.later(2 + i * 2, () -> bolt(fx, Math.cos(a) * 3.2, Math.sin(a) * 3.2, 0xFFE48A, 7)); }
            fx.sound("minecraft:item.mace.smash_ground_heavy", 3f, .5f);
            fx.sound("minecraft:entity.generic.explode", 2.4f, .5f);
            fx.sound("minecraft:entity.lightning_bolt.thunder", 2.4f, .6f);
            fx.sound("minecraft:block.bell.use", 2.4f, .5f);
        });
        fx.later(68, () -> { beam.remove(); in.remove(); });
        for (int i = 0; i < 10; i++) fx.later(62 + i * 3, () -> puff(fx, L(fx, fx.rand(2), .4, fx.rand(2)), 0xC9BFA8, 1.8));
        fx.later(92, () -> { for (int k = 0; k < 10; k++) fx.p(Particle.END_ROD, L(fx, fx.rand(.7), .5 + k * .4, fx.rand(.7)), 2, .15, .03); mace.size(.01).at(0, 4, 0).apply(8); fx.sound("minecraft:block.beacon.deactivate", 1.8f, 1.2f); });
        fx.later(102, mace::remove);
    }

    static void chickenGod(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr beam = column(fx, 0, -2.6, GOLD, 4.6, 10, 12);
        circle(fx, Sheet.HOLY, 0, .05, 0, GOLD, 6.6, 88, 2.5);
        fx.sound(1, "minecraft:block.beacon.activate", 2f, 1.4f);
        fx.sound(4, "minecraft:entity.chicken.ambient", 3f, .5f);
        fx.sound(18, "minecraft:entity.chicken.ambient", 3f, .4f);
        for (int i = 0; i < 6; i++) fx.sound(6 + i * 4, "minecraft:block.note_block.chime", 1.6f, (float) Math.pow(2, (new int[] {0, 4, 7, 12, 7, 12}[i] - 6) / 12.0));
        fx.later(6, () -> d.look((float) -fx.face(), -80));
        Location st = L(fx, 0, 13, -.6);
        st.setDirection(dir(fx, 0, 0, 1));
        Chicken ch = Kit.mob(fx, Chicken.class, st, 3.8);
        ch.setVariant(Chicken.Variant.TEMPERATE);
        Spr halo = ground(fx, Sheet.HALO, 0, 13, -.4, GOLD).size(.1), aura = spr(fx, Sheet.GLOW, 0, 13, -1.6, GOLD).size(.1).alpha(.7).apply(0), rays = spr(fx, Sheet.HOLY, 0, 13, -1.9, HOLY).size(.1).apply(0);
        halo.rot = new Quaternionf(halo.rot).rotateY((float) Math.PI);
        halo.apply(0);
        List<Spr> w = wings(fx, 0xFFF3C4);
        double[] y = {13};
        java.util.function.BiConsumer<Double, Double> at = (yy, flap) -> { y[0] = yy; Location l = L(fx, 0, yy, -.6); l.setDirection(dir(fx, 0, 0, 1)); Kit.move(ch, l); beat(fx, w, 0, yy + 2.4, -1.0, 4.2, flap, 1); halo.size(1.9).move(L(fx, 0, yy + 4.1, .3), 1).roll(6).apply(1); aura.size(8).move(L(fx, 0, yy + 1.8, -1.8), 1).apply(1); rays.size(6.4).move(L(fx, 0, yy + 2.0, -2.0), 1).roll(1.5).apply(1); };
        tw(fx, 6, 30, 1, t -> { at.accept(13 - 11.6 * Kit.easeInOut(t), 12 + 26 * Math.sin(t * 24)); if ((int) (t * 30) % 2 == 0) { double a = fx.rnd.nextDouble() * 6.28; Spr f = spr(fx, Sheet.FEATHER, Math.cos(a) * 2, y[0] + 1, Math.sin(a) * 2, 0xFFFBEE).size(.6).roll(fx.rand(180)).apply(0); fx.later(1, () -> f.move(L(fx, Math.cos(a) * 2.6, .1, Math.sin(a) * 2.6), 36).roll(fx.rand(170)).apply(36)); f.fade(38, 8, .8); } });
        tw(fx, 38, 3, 1, t -> at.accept(lerp(1.4, -.85, t), 5.0));
        fx.later(41, () -> {
            d.remove();
            fx.sound("minecraft:entity.chicken.hurt", 3f, .4f);
            fx.sound("minecraft:item.mace.smash_ground_heavy", 2f, .7f);
            fx.sound("minecraft:block.wool.fall", 2f, .5f);
            impact(fx, 0, 0, GOLD, 7);
            flash(fx, L(fx, 0, 1, 1.4), HOLY, 7);
            Kit.wave(fx, 1.8, 5, 10, 5, .55);
            fx.item(L(fx, 0, 1.2, 0), Material.FEATHER, 40, 1.6, .15);
            beam.fade(4, 12, 1.4);
        });
        tw(fx, 44, 20, 1, t -> { Location l = L(fx, .12 * Math.sin(t * 38), -.85 + .06 * Math.abs(Math.sin(t * 38)), -.6); l.setDirection(dir(fx, .15 * Math.sin(t * 38), 0, 1)); Kit.move(ch, l); if ((int) (t * 20) % 5 == 0) fx.sound("minecraft:entity.chicken.ambient", 2f, .6f + (float) t * .4f); });
        // the golden egg
        Model egg = prop(fx, "egg", 0, .2, .9, .01);
        fx.later(64, () -> { fx.sound("minecraft:entity.chicken.egg", 3f, .5f); fx.sound("minecraft:entity.player.levelup", 1f, 1.4f); flash(fx, L(fx, 0, .9, 2.0), GOLD, 4); });
        tw(fx, 64, 9, 1, t -> egg.at(0, .5 * hop(t), lerp(.9, 2.1, t)).rot(0, 40 * hop(t), 0).size(.75 * Math.min(1, t * 2)).apply(1));
        for (int i = 0; i < 3; i++) { int j = i; tw(fx, 78 + i * 6, 4, 1, t -> egg.rot(0, 0, (j % 2 == 0 ? 11 : -11) * Math.sin(t * 3.14)).apply(1)); fx.sound(78 + i * 6, "minecraft:entity.turtle.egg_crack", 2f, .8f + i * .15f); }
        fx.later(97, () -> {
            egg.remove();
            fx.sound("minecraft:entity.turtle.egg_hatch", 2f, 1f);
            fx.sound("minecraft:entity.chicken.ambient", 2f, 1.8f);
            flash(fx, L(fx, 0, .8, 2.1), GOLD, 5);
            bits(fx, 0, .7, 2.1, Material.GOLD_BLOCK, 10, .1, .26, .2);
            // it hatches: the victim, as a chick
            Location l = L(fx, 0, 0, 2.1);
            l.setDirection(dir(fx, 0, 0, 1));
            Chicken baby = Kit.mob(fx, Chicken.class, l, 1.1);
            baby.setAge(-24000);
            Model h = Kit.root(fx).child(0, .62, 2.25);
            h.head(0, 0, 0, .42).size(.2).apply(0);
            fx.later(1, () -> h.size(1).apply(3));
            tw(fx, 4, 26, 1, t -> { double q = .3 * Math.abs(Math.sin(t * 15)); Location b = L(fx, 0, q, 2.1); b.setDirection(dir(fx, .5 * Math.sin(t * 9), 0, 1)); Kit.move(baby, b); h.at(0, .62 + q, 2.25).rot(25 * Math.sin(t * 9), 0, 0).apply(1); });
            for (int i = 0; i < 3; i++) fx.sound(6 + i * 8, "minecraft:entity.chicken.ambient", 1.4f, 1.8f);
            fx.later(34, () -> { baby.remove(); h.remove(); puffs(fx, L(fx, 0, .4, 2.1), 4, .3, 0xFFF3C4, .9); });
        });
        tw(fx, 106, 24, 1, t -> at.accept(lerp(-.85, 13, Kit.easeIn(t)), 12 + 28 * Math.sin(t * 22)));
        for (int i = 0; i < 3; i++) fx.sound(106 + i * 6, "minecraft:entity.ender_dragon.flap", 1.4f, 1.1f);
        fx.later(131, () -> { flash(fx, L(fx, 0, 14.5, -.6), GOLD, 9); ch.remove(); w.forEach(Spr::remove); halo.remove(); aura.remove(); rays.remove(); });
    }

    static void timeStop(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.later(1, () -> d.pose(Pose.STANDING));
        // knocked into the air ... and everything stops
        tw(fx, 1, 9, 1, t -> { Kit.dollAt(fx, d, 0, 1.3 * Kit.easeOut(t), -.2 * t); d.look((float) (-fx.face() + 30 * t), (float) (-35 * t)); });
        Spr clock = fixed(fx, Sheet.CLOCK, 0, 2.7, -1.6, 0xFFDFA0).size(.1).apply(0), hh = fixed(fx, Sheet.HAND_H, 0, 2.7, -1.56, WHITE).size(.1).apply(0), mm = fixed(fx, Sheet.HAND_M, 0, 2.7, -1.53, WHITE).size(.1).apply(0), aura = fixed(fx, Sheet.GLOW, 0, 2.7, -1.8, 0x6F8CFF).size(.1).apply(0);
        fx.sound(8, "minecraft:block.beacon.deactivate", 2f, .5f);
        fx.sound(10, "minecraft:block.bell.use", 2f, .5f);
        fx.later(10, () -> {
            clock.size(6.4).apply(5); hh.size(6.4).apply(5); mm.size(6.4).apply(5); aura.size(9).alpha(.8).apply(6);
            Spr wave = spr(fx, Sheet.DOME, 0, 1.6, 0, 0x9FB4FF).size(.4).apply(0);
            fx.later(1, () -> wave.size(15).alpha(.05).apply(14));
            fx.later(16, wave::remove);
            shock(fx, 0, .06, 0, 0x9FB4FF, 7, 16);
            fx.p(Particle.END_ROD, L(fx, 0, 1.8, 0), 50, 2.2, 0);
        });
        for (int i = 0; i < 9; i++) { int j = i; fx.later(17 + i * 6, () -> { mm.roll(-30).apply(2); hh.roll(-6).apply(2); fx.sound(j % 2 == 0 ? "minecraft:block.note_block.hat" : "minecraft:block.note_block.snare", 2f, j % 2 == 0 ? 1.6f : 1.9f); }); }
        // blades appear one after another and hang in the air
        int n = 16;
        Model root = Kit.root(fx);
        Model[] k = new Model[n];
        double[][] p = new double[n][];
        for (int i = 0; i < n; i++) {
            double a = i * 2.39996, h = 1.0 - 1.7 * (i + .5) / n, r = Math.sqrt(Math.max(.05, 1 - h * h * .6));
            p[i] = new double[] {Math.cos(a) * r, h, Math.sin(a) * r};
            Model m = k[i] = root.child(p[i][0] * 3.1, 2.3 + p[i][1] * 2.2, p[i][2] * 3.1);
            Model it = m.child(0, 0, 0);
            it.item(i % 3 == 0 ? Material.DIAMOND_SWORD : i % 3 == 1 ? Material.IRON_SWORD : Material.GOLDEN_SWORD, 0, 0, 0, 1.15);
            // a sword item points to its upper right corner: turn that towards the victim
            Vector v = new Vector(-p[i][0] * 3.1, 2.1 - m.lpos.y, -p[i][2] * 3.1).normalize();
            m.lrot = new Quaternionf().rotationTo(new org.joml.Vector3f(1, 1, 0).normalize(), new org.joml.Vector3f((float) v.getX(), (float) v.getY(), (float) v.getZ()));
            m.size(.01).apply(0);
            int w = 20 + i * 2;
            fx.later(w, () -> { m.size(1).apply(2); Location l = L(fx, m.lpos.x, m.lpos.y, m.lpos.z); spr(fx, Sheet.FLARE, l, 0xCFE0FF).size(1.1).apply(0).fade(1, 5, .2); fx.sound("minecraft:item.trident.return", .9f, 1.2f + (w % 7) * .1f); });
        }
        fx.sound(66, "minecraft:block.note_block.bell", 2f, 1.8f);
        // time goes on
        fx.later(72, () -> { mm.roll(-300).apply(5); fx.sound("minecraft:block.beacon.activate", 2f, 2f); fx.sound("minecraft:block.bell.use", 2f, 1f); });
        for (int i = 0; i < n; i++) { Model m = k[i]; int j = i; fx.later(73 + i / 4, () -> m.at(p[j][0] * .3, 2.1 + p[j][1] * .4, p[j][2] * .3).apply(2)); fx.later(75 + i / 4, () -> { fx.sound("minecraft:item.trident.hit", 1.4f, .7f + j * .04f); slash(fx, fx.rand(.4), 2.1 + fx.rand(.5), .3, j % 2 == 0 ? 0xCFE0FF : GOLD, 2.6 + fx.rnd.nextDouble() * 1.4, fx.rand(30), fx.rand(30), fx.rand(180)); }); }
        fx.later(80, () -> {
            root.remove();
            d.remove();
            Location c = L(fx, 0, 2.1, 0);
            boom(fx, c, Sheet.BOOM_SOUL, 6.4);
            flash(fx, c, WHITE, 11);
            shockUp(fx, c, 0xCFE0FF, 6, 13);
            shock(fx, 0, .06, 0, 0x9FB4FF, 7, 15);
            Kit.wave(fx, 1, 4.6, 10, 5, .6);
            clock.size(8.4).alpha(0).apply(9); hh.size(8.4).alpha(0).apply(9); mm.size(8.4).alpha(0).apply(9); aura.size(12).alpha(0).apply(9);
            for (int i = 0; i < 14; i++) { double a = i * .45, sp = .16 + fx.rnd.nextDouble() * .16; Model g = Kit.root(fx).child(0, 2.6, -1.4); g.boxC(Material.GOLD_BLOCK, 0, 0, 0, .34, .34, .08).boxC(Material.GOLD_BLOCK, 0, 0, 0, .48, .12, .08).boxC(Material.GOLD_BLOCK, 0, 0, 0, .12, .48, .08); g.apply(0); Kit.fly(fx, g, dir(fx, Math.cos(a) * sp, .2 + fx.rnd.nextDouble() * .22, Math.sin(a) * sp), 40, .2); }
            fx.sound("minecraft:entity.generic.explode", 2f, .9f);
            fx.sound("minecraft:block.glass.break", 2f, .6f);
            fx.sound("minecraft:entity.warden.sonic_boom", 1.6f, 1.2f);
        });
        fx.later(91, () -> { clock.remove(); hh.remove(); mm.remove(); aura.remove(); });
    }

    static void supernova(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        double cy = 3.0;
        Location c = L(fx, 0, cy, 0);
        Spr sky = spr(fx, Sheet.GALAXY, 0, cy, -1.4, 0x7C6CFF).size(.1).apply(0), glow = spr(fx, Sheet.GLOW, c, 0xFFC060).size(.1).apply(0), core = spr(fx, Sheet.GLOW, 0, cy, .1, WHITE).size(.1).apply(0), fl = spr(fx, Sheet.FLARE, 0, cy, .2, 0xFFF0D0).size(.1).apply(0);
        fx.sound(1, "minecraft:block.beacon.activate", 2f, .7f);
        fx.sound(4, "minecraft:block.amethyst_block.resonate", 2f, .6f);
        fx.sound(30, "minecraft:block.conduit.ambient", 2f, .6f);
        tw(fx, 1, 22, 1, t -> { Kit.dollAt(fx, d, 0, (cy - 1) * Kit.easeInOut(t), 0); d.look((float) (-fx.face() + 540 * t), -20); });
        // stars around it
        List<Spr> st = new ArrayList<>();
        fx.later(3, () -> { for (int i = 0; i < 26; i++) { double a = i * 2.4, h = fx.rand(1), r = 2.4 + fx.rnd.nextDouble() * 1.6; Spr s = spr(fx, Sheet.FLARE, Math.cos(a) * r, cy + h * 2.1, Math.sin(a) * r, i % 3 == 0 ? 0xFFD9A0 : i % 3 == 1 ? 0xA8C8FF : WHITE).size(.02).apply(0); fx.later(1 + i / 2, () -> s.size(.25 + fx.rnd.nextDouble() * .4).apply(5)); st.add(s); } });
        // the victim turns into a star with planets
        fx.later(24, () -> { flash(fx, c, 0xFFE0A0, 5); fx.sound("minecraft:item.totem.use", .8f, .8f); });
        tw(fx, 22, 10, 1, t -> d.scale(1 - .9 * t));
        fx.later(32, d::remove);
        tw(fx, 4, 72, 2, t -> {
            double s = Math.max(0, Math.min(1, (t - .25) * 4)), pulse = 1 + .07 * Math.sin(t * 50), end = Math.max(0, (t - .86) / .14), k = 1 + .5 * t - 1.35 * end * end;
            sky.size(8.6 * Math.min(1, t * 4) * (1 - .8 * end)).roll(-5 - 22 * end).apply(2);
            glow.size(Math.max(.02, 5.6 * s * pulse * k)).color(t < .55 ? 0xFFB84A : t < .75 ? 0xFF7A3A : 0xFF4A3A).apply(2);
            core.size(Math.max(.02, 2.3 * s * k / pulse)).apply(2);
            fl.size(Math.max(.02, 4.6 * s * pulse * k)).roll(4).apply(2);
        });
        Object[][] pl = {{Material.TERRACOTTA, 1.7, .3, 0.}, {Material.PACKED_ICE, 2.3, .42, 2.}, {Material.MOSS_BLOCK, 2.9, .38, 4.}, {Material.CRYING_OBSIDIAN, 3.5, .5, 5.2}};
        Model[] pm = new Model[4];
        for (int i = 0; i < 4; i++) { double z = (double) pl[i][2]; Model m = pm[i] = Kit.root(fx).child(0, cy, 0); m.boxC(pl[i][0], 0, 0, 0, z, z * .66, z * .66).boxC(pl[i][0], 0, 0, 0, z * .66, z, z * .66).boxC(pl[i][0], 0, 0, 0, z * .66, z * .66, z); if (i == 3) m.boxC(Material.GOLD_BLOCK, 0, 0, 0, z * 2, .03, z * .5).boxC(Material.GOLD_BLOCK, 0, 0, 0, z * .5, .03, z * 2); m.size(.01).apply(0); }
        tw(fx, 26, 50, 1, t -> { double end = Math.max(0, (t - .8) / .2); for (int i = 0; i < 4; i++) { double r = (double) pl[i][1] * (1 - end * end) * Math.min(1, t * 5), a = (double) pl[i][3] + t * (15 - i * 2.4); pm[i].at(Math.cos(a) * r, cy + .28 * r * Math.sin(a + .6), Math.sin(a) * r).rot(t * 400, 20, 0).size(Math.min(1, t * 5) * (1 - .8 * end)).apply(1); } });
        for (int i = 0; i < 5; i++) fx.sound(30 + i * 9 - i * i / 2, "minecraft:entity.warden.heartbeat", 2f, .7f + i * .15f);
        // collapse
        tw(fx, 62, 15, 1, t -> Kit.converge(fx, c, 5, 7, t < .5 ? 0xFFB84A : 0xA8C8FF, 7));
        fx.sound(62, "minecraft:entity.warden.sonic_charge", 2f, .9f);
        fx.later(77, () -> { for (Spr s : st) s.size(.02).move(c, 4).apply(4); sky.size(.02).apply(3); glow.size(.02).apply(3); core.size(.5).apply(3); fl.size(.8).apply(3); for (Model m : pm) m.remove(); });
        fx.later(83, () -> {
            for (Spr s : st) s.remove();
            sky.remove(); glow.remove(); core.remove(); fl.remove();
            flash(fx, c, WHITE, 16);
            blast(fx, c, Sheet.BOOM, 6);
            fx.later(3, () -> blast(fx, c.clone().add(0, .3, 0), Sheet.BOOM_SOUL, 7.5));
            fx.later(6, () -> blast(fx, c, Sheet.BOOM_VOID, 9));
            int[] rc = {0xFFE0A0, 0x8FE6FF, 0xD090FF};
            for (int i = 0; i < 3; i++) {
                int j = i;
                fx.later(i * 3, () -> {
                    shockUp(fx, c, rc[j], 7 + j, 15);
                    Spr h = ground(fx, Sheet.RING, 0, cy, 0, rc[j]);
                    h.rot = new Quaternionf().rotateY((float) Math.toRadians(fx.face())).rotateX((float) Math.toRadians(-60 - j * 12)).rotateY((float) Math.toRadians(j * 22 - 22));
                    h.size(1).apply(0);
                    fx.later(1, () -> h.size(17).alpha(0).apply(17));
                    fx.later(19, h::remove);
                });
            }
            impact(fx, 0, 0, 0xFFC060, 9);
            Kit.wave(fx, 1, 6, 12, 7, .7);
            Kit.burst(fx, c, 8, 50, 0xFFE0A0, 17);
            Kit.burst(fx, c, 7, 40, 0x8FC8FF, 20);
            Kit.firework(fx, c, FireworkEffect.Type.BALL_LARGE, true, true, Kit.Y, Kit.O, Kit.B, Kit.PU);
            fx.sound("minecraft:entity.generic.explode", 3f, .5f);
            fx.sound("minecraft:entity.lightning_bolt.thunder", 3f, .5f);
            fx.sound("minecraft:entity.warden.sonic_boom", 2.4f, .6f);
            fx.sound("minecraft:entity.firework_rocket.large_blast_far", 3f, .6f);
        });
        // nebula that slowly drifts apart
        for (int i = 0; i < 12; i++) { int j = i; double a = i * .5236; fx.later(90 + i / 3, () -> { Spr s = spr(fx, Sheet.SMOKE, Math.cos(a) * 1.4, cy + fx.rand(.9), Math.sin(a) * 1.4, new int[] {0xC070FF, 0x5FA8FF, 0xFF8AC0, 0xFFC070}[j % 4]).frame(2).size(1.4).alpha(.8).roll(fx.rand(180)).apply(0); fx.later(1, () -> s.size(3.4).alpha(.0).roll(fx.rand(40)).move(L(fx, Math.cos(a) * 3.4, cy + fx.rand(1.6), Math.sin(a) * 3.4), 34).apply(34)); fx.later(36, s::remove); }); }
        for (int i = 0; i < 16; i++) fx.later(92 + i, () -> { Spr s = spr(fx, Sheet.FLARE, fx.rand(3.4), cy + fx.rand(2.2), fx.rand(3), WHITE).size(.05).apply(0); fx.later(1, () -> s.size(.5).apply(4)); s.fade(8, 10, .1); });
    }
}
