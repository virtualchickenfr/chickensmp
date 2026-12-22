package dev.killeffects;

import static dev.killeffects.Show.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Pose;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;

/** v5 effects: rare and epic. */
final class E2 {
    private E2() {}

    // ================================================================== rare

    static void rocket(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model r = prop(fx, "rocketship", 0, -3.6, 0, 1.15);
        fx.sound(2, "minecraft:block.piston.extend", 1.2f, .5f);
        tw(fx, 2, 14, 1, t -> r.at(0, lerp(-3.6, 0, Kit.easeOut(t)), 0).rot(fx.rand(2), 0, 0).apply(1));
        fx.later(3, () -> dust(fx, 0, 0, 1.7, 0xB8AEA2));
        fx.later(13, () -> { d.remove(); fx.sound("minecraft:block.iron_door.close", 1.4f, .7f); });
        String[] n = {"&#FC0000&l3", "&#FCE300&l2", "&#00FC00&l1"};
        for (int i = 0; i < 3; i++) {
            int j = i;
            fx.later(17 + i * 9, () -> {
                TextDisplay t = label(fx, n[j], 0, 3.6, .3, 4, 2);
                fx.sound("minecraft:block.note_block.pling", 1.6f, .8f + j * .2f);
                fx.later(8, t::remove);
            });
        }
        tw(fx, 30, 14, 1, t -> { r.at(fx.rand(.05 * t), 0, fx.rand(.05 * t)).apply(1); if ((int) (t * 14) % 3 == 0) puff(fx, L(fx, fx.rand(.8), .3, fx.rand(.8)), 0xD9D4CC, 1.2); });
        fx.sound(32, "minecraft:entity.blaze.burn", 1.6f, .5f);
        Spr[] fl = new Spr[3];
        fx.later(40, () -> { for (int i = 0; i < 3; i++) fl[i] = up(fx, Sheet.FLAME, L(fx, 0, 0, 0), WHITE).size(1.2, 2).roll(180).apply(0).loop(40, 1); });
        fx.later(44, () -> {
            fx.sound("minecraft:entity.firework_rocket.launch", 2f, .5f);
            fx.sound("minecraft:entity.generic.explode", 1.2f, .6f);
            flash(fx, L(fx, 0, .4, 0), FIRE, 5);
            impact(fx, 0, 0, FIRE, 4.5);
            for (int i = 0; i < 10; i++) { double a = i * .628; puff(fx, L(fx, Math.cos(a) * 1.4, .4, Math.sin(a) * 1.4), 0xE4DFD6, 1.9); }
        });
        tw(fx, 44, 34, 1, t -> {
            double y = 15 * t * t * (1.2 - .2 * t);
            r.at(.3 * Math.sin(t * 9), y, 0).rot(t * 260, 0, 4 * Math.sin(t * 12)).apply(1);
            for (int i = 0; i < 3; i++) if (fl[i] != null) fl[i].size(1.1 - i * .2, 1.6 + i * .7).move(L(fx, .3 * Math.sin(t * 9), y - .5 - i * .35, .02 * i), 1);
            puff(fx, L(fx, .3 * Math.sin(t * 9) + fx.rand(.2), y - 1, fx.rand(.2)), 0xD9D4CC, 1.1);
            fx.p(Particle.FLAME, L(fx, 0, y - .6, 0), 4, .15, .05);
        });
        fx.later(78, () -> {
            Location l = L(fx, 0, 15, 0);
            r.remove();
            for (Spr f : fl) if (f != null) f.remove();
            boom(fx, l, Sheet.BOOM, 5);
            Kit.firework(fx, l, FireworkEffect.Type.BALL_LARGE, true, true, Kit.B, Kit.C, Kit.W);
            Kit.firework(fx, l, FireworkEffect.Type.STAR, true, true, Kit.Y, Kit.O);
            fx.sound("minecraft:entity.firework_rocket.large_blast_far", 3f, 1f);
        });
    }

    static void vortex(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr hole = ground(fx, Sheet.HOLE, 0, .03, 0, VOID).size(.1).apply(0), a = ground(fx, Sheet.SWIRL, 0, .05, 0, VOID).size(.1).apply(0), b = ground(fx, Sheet.SWIRL, 0, .3, 0, 0x7A5CFF).size(.1).alpha(.7).apply(0), c = ground(fx, Sheet.ARCANE, 0, .07, 0, 0xD9A0FF).size(.1).apply(0);
        fx.later(1, () -> { hole.size(3.6).apply(10); a.size(4.4).apply(10); b.size(3.2).apply(10); c.size(5.4).apply(10); });
        fx.sound(1, "minecraft:block.portal.trigger", .7f, 1.4f);
        fx.sound(4, "minecraft:block.beacon.activate", 1.4f, .5f);
        tw(fx, 11, 60, 2, t -> { double k = 1 + 2.2 * t; a.roll(-13 * k).apply(2); b.roll(-19 * k).apply(2); c.roll(5).apply(2); });
        // funnel: rings that rise and widen
        for (int i = 0; i < 11; i++) {
            int w = 8 + i * 5;
            fx.later(w, () -> {
                Spr s = ground(fx, Sheet.SWIRL, 0, .3, 0, fx.rnd.nextBoolean() ? VOID : 0x7A5CFF).size(1.2).alpha(.85).roll(fx.rand(180)).apply(0);
                fx.later(1, () -> s.move(L(fx, 0, 3.4, 0), 20).size(3.8).alpha(0).roll(-170).apply(20));
                fx.later(22, s::remove);
            });
        }
        Material g = fx.groundBlock();
        for (int i = 0; i < 9; i++) {
            double a0 = i * .7, sz = .28 + fx.rnd.nextDouble() * .22, h = .4 + fx.rnd.nextDouble() * 2.4;
            Model m = Kit.root(fx).child(Math.cos(a0) * 2.4, -.4, Math.sin(a0) * 2.4);
            m.boxC(g, 0, 0, 0, sz, sz, sz).apply(0);
            tw(fx, 6, 58, 1, t -> { double q = a0 + t * 22 * (.6 + t), r = 2.4 * (1 - .92 * Kit.easeIn(t)), y = t < .8 ? h * Math.min(1, t * 4) : h * (1 - t) / .2; m.at(Math.cos(q) * r, y, Math.sin(q) * r).rot(t * 700, t * 500, 0).size(1 - .5 * t).apply(1); });
            fx.later(66, m::remove);
        }
        tw(fx, 6, 60, 1, t -> {
            double y = t < .7 ? 1.5 * Kit.easeInOut(t / .7) : 1.5 - 2.6 * Kit.easeIn((t - .7) / .3), r = .35 * Math.sin(t * 3.14);
            Kit.dollAt(fx, d, Math.cos(t * 26) * r, y, Math.sin(t * 26) * r);
            d.look((float) (t * t * 3800), (float) (30 * Math.sin(t * 9)));
            d.scale(t < .7 ? 1 : 1 - .9 * (t - .7) / .3);
        });
        for (int i = 0; i < 5; i++) fx.sound(10 + i * 10, "minecraft:entity.breeze.wind_burst", 1.1f, .6f + i * .15f);
        fx.later(67, () -> {
            d.remove();
            hole.size(.05).apply(5); a.size(.05).apply(5); b.size(.05).apply(5); c.size(7).alpha(0).apply(6);
            fx.sound("minecraft:block.portal.travel", .35f, 1.9f);
        });
        fx.later(72, () -> {
            hole.remove(); a.remove(); b.remove(); c.remove();
            flash(fx, L(fx, 0, .5, 0), VOID, 6);
            shock(fx, 0, .05, 0, VOID, 4.6, 14);
            shockUp(fx, L(fx, 0, .8, 0), 0xD9A0FF, 2.6, 9);
            Kit.burst(fx, L(fx, 0, .4, 0), 4, 34, VOID, 14);
            rubble(fx, 0, .3, 0, 9, .2);
            fx.sound("minecraft:entity.generic.explode", 1.2f, 1.4f);
            fx.sound("minecraft:entity.illusioner.mirror_move", 1.4f, .6f);
        });
    }

    static void balloon(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model h = Kit.root(fx).child(0, 1.48, 0);
        h.head(0, .24, 0, .52).apply(0);
        double[] sz = {1.35, 1.9, 2.6, 3.5};
        for (int i = 0; i < 4; i++) {
            int j = i, w = 6 + i * 9;
            fx.sound(w, "minecraft:entity.puffer_fish.blow_up", 1.5f, .8f + i * .12f);
            fx.later(w, () -> h.size(sz[j] * 1.14).squash(1.08, .9).apply(3));
            fx.later(w + 3, () -> h.size(sz[j]).squash(1, 1).apply(3));
            fx.later(w, () -> { Spr s = spr(fx, Sheet.HALO, 0, 1.7 + .12 * sz[j], 0, WHITE).size(sz[j] * .5).alpha(.8).apply(0); fx.later(1, () -> s.size(sz[j] * 1.1).alpha(0).apply(6)); fx.later(8, s::remove); });
        }
        fx.sound(42, "minecraft:entity.happy_ghast.ambient", 1.2f, 1.5f);
        tw(fx, 40, 34, 1, t -> {
            double y = 2.1 * Kit.easeInOut(t), x = .5 * Math.sin(t * 7);
            Kit.dollAt(fx, d, x, y, 0);
            d.look((float) (-fx.face() + 18 * Math.sin(t * 7)), 0);
            h.at(x, 1.48 + y, 0).rot(18 * Math.sin(t * 7), 0, 7 * Math.sin(t * 9)).squash(1 + .04 * Math.sin(t * 40), 1 - .04 * Math.sin(t * 40)).apply(1);
        });
        tw(fx, 74, 7, 1, t -> h.size(3.5 + .9 * t).rot(fx.rand(6), 0, fx.rand(6)).apply(1));
        fx.sound(74, "minecraft:entity.creeper.primed", 1.2f, 2f);
        fx.later(82, () -> {
            Location l = d.loc().add(0, 2.4, 0);
            h.remove();
            d.remove();
            fx.sound("minecraft:entity.firework_rocket.large_blast", 1.8f, 1.6f);
            fx.sound("minecraft:entity.item.break", 1.6f, .6f);
            flash(fx, l, WHITE, 6);
            shockUp(fx, l, PINK, 3, 9);
            Spr s = spr(fx, Sheet.SPEED, l, WHITE).size(2).apply(0);
            fx.later(1, () -> s.size(7).alpha(0).apply(7));
            fx.later(9, s::remove);
            for (Material m : new Material[] {Material.RED_CONCRETE, Material.YELLOW_CONCRETE, Material.LIME_CONCRETE, Material.LIGHT_BLUE_CONCRETE}) Kit.debris(fx, l, m, 7, .17, .3, .12, 40);
            Kit.confetti(fx, l, 60, 1.6);
        });
    }

    static void train(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        double s = fx.rnd.nextBoolean() ? 1 : -1;
        gate(fx, -8 * s, 1.7, 0, 90, 0xFF9A3A, 3.8, 4.4, 1, 54);
        gate(fx, 8 * s, 1.7, 0, 90, 0x3AA0FF, 3.8, 4.4, 1, 62);
        Model rails = Kit.root(fx);
        for (int i = -7; i <= 7; i++) { int j = i; Model k = rails.child(i, -.1, 0); k.boxC("minecraft:rail[shape=east_west]", 0, .5, 0, 1, 1, 1).size(.01).apply(0); fx.later(3 + Math.abs(i), () -> k.at(j, .02, 0).size(1).apply(3)); }
        for (int i = 0; i < 8; i++) fx.sound(3 + i, "minecraft:block.metal.place", .7f, .9f + i * .08f);
        fx.sound(10, "minecraft:item.goat_horn.sound.2", 2f, 1.1f);
        fx.sound(16, "minecraft:entity.minecart.riding", 1.6f, .9f);
        fx.later(14, () -> d.look((float) (-fx.face() + 90 * s), 0));
        for (int i = 0; i < 3; i++) fx.later(12 + i * 6, () -> spr(fx, Sheet.FLARE, -6.8 * s, 1.6, 0, 0xFFE9A8).size(2.6).apply(0).fade(2, 5, .5));
        Model tr = prop(fx, "train", -8 * s, .08, 0, .01);
        tr.rot(90 * s, 0, 0).apply(0);
        fx.later(29, () -> tr.size(1.12).apply(2));
        double[] last = {-8};
        tw(fx, 30, 26, 1, t -> {
            double x = lerp(-8, 8, t);
            tr.at(x * s, .08 + Math.abs(fx.rand(.04)), 0).rot(90 * s, 0, fx.rand(1)).apply(1);
            puff(fx, L(fx, (x + .8) * s, 3.1, 0), 0x6B6662, 1.5);
            fx.p(Particle.ELECTRIC_SPARK, L(fx, x * s, .2, .6), 5, .3, .1);
            if (x > -1.6) { Kit.dollAt(fx, d, Math.min((x + 1.95) * s * 1, 9), .55, 0); }
            last[0] = x;
        });
        for (int i = 0; i < 6; i++) fx.sound(31 + i * 4, "minecraft:entity.iron_golem.step", 1.6f, .7f);
        fx.later(41, () -> {
            fx.sound("minecraft:entity.generic.explode", 1.2f, 1.2f);
            fx.sound("minecraft:block.anvil.land", 1.2f, .7f);
            fx.sound("minecraft:entity.player.hurt", 1.4f, .6f);
            d.pose(Pose.SWIMMING);
            flash(fx, L(fx, 0, 1.2, .4), 0xFFE9A8, 5.5);
            Spr v = spr(fx, Sheet.SPEED, 0, 1.2, .4, WHITE).size(2).apply(0);
            fx.later(1, () -> v.size(7).alpha(0).apply(7));
            fx.later(9, v::remove);
            shock(fx, 0, .06, 0, GOLD, 3.6, 10);
            fx.p(Particle.CRIT, L(fx, 0, 1.2, 0), 40, .5, .8);
        });
        fx.later(56, () -> { tr.remove(); d.remove(); fx.sound("minecraft:entity.illusioner.mirror_move", 1.4f, .8f); flash(fx, L(fx, 7.8 * s, 1.7, 0), 0x3AA0FF, 5); });
        fx.sound(60, "minecraft:item.goat_horn.sound.2", .7f, 1.3f);
        for (int i = -7; i <= 7; i++) { int j = i + 7; Model k = rails.kids.get(j); fx.later(62 + j, () -> { k.size(.01).apply(4); fx.p(Particle.POOF, L(fx, j - 7, .2, 0), 1, .1, .01); }); }
        fx.later(84, rails::remove);
    }

    static void piano(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr sh = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.6).alpha(.2).apply(0);
        fx.later(1, () -> sh.size(5).alpha(.95).apply(26));
        for (int i = 0; i < 7; i++) fx.sound(1 + i * 4, "minecraft:block.note_block.harp", 1.4f, (float) Math.pow(2, (7 - i * 2) / 12.0));
        fx.later(8, () -> d.look((float) -fx.face(), -80));
        Model p = prop(fx, "piano", 0, 15, 0, 1.25);
        tw(fx, 4, 23, 1, t -> p.at(.15 * Math.sin(t * 8), 15 - 15 * t * t, 0).rot(20 * (1 - t), 0, 12 * Math.sin(t * 6) * (1 - t * .4)).apply(1));
        fx.later(27, () -> {
            d.remove();
            sh.remove();
            p.at(0, -.12, 0).rot(0, 0, -7).squash(1.12, .78).apply(1);
            fx.sound("minecraft:entity.generic.explode", 1.1f, 1.1f);
            fx.sound("minecraft:block.anvil.land", .8f, .5f);
            for (float f : new float[] {.53f, .6f, .75f, .94f, 1.12f, 1.41f, 1.7f}) { fx.sound("minecraft:block.note_block.harp", 2f, f); fx.sound(1, "minecraft:block.note_block.bass", 2f, f); }
            impact(fx, 0, 0, 0xC9A0FF, 5);
            flash(fx, L(fx, 0, 1, 1), 0xFFF2D8, 5);
            Kit.wave(fx, 1.7, 3.6, 7, 3, .4);
            bits(fx, 0, 1.2, .8, Material.QUARTZ_BLOCK, 13, .14, .36, .2);
            bits(fx, 0, 1.2, .8, Material.BLACK_CONCRETE, 10, .16, .4, .2);
            bits(fx, 0, 1.0, 0, Material.DARK_OAK_PLANKS, 8, .18, .32, .3);
        });
        fx.later(29, () -> p.squash(.97, 1.06).apply(2));
        fx.later(31, () -> p.squash(1, .95).apply(3));
        int[] col = {Kit.G, Kit.B, Kit.Y, Kit.P, Kit.O, Kit.C};
        for (int i = 0; i < 16; i++) {
            int j = i;
            fx.later(28 + i * 2, () -> {
                double a = fx.rnd.nextDouble() * 6.28, r = 1.2 + fx.rnd.nextDouble() * 1.7;
                Spr n = spr(fx, Sheet.NOTE, 0, 1.4, .3, col[j % 6]).size(.2).apply(0);
                fx.later(1, () -> n.size(.7 + fx.rnd.nextDouble() * .5).roll(fx.rand(25)).move(L(fx, Math.cos(a) * r, 2.6 + fx.rnd.nextDouble() * 1.7, Math.sin(a) * r), 18).apply(5));
                n.fade(14, 9, 1.2);
                if (j % 2 == 0) fx.sound("minecraft:block.note_block.harp", .8f, (float) Math.pow(2, (fx.rnd.nextInt(24) - 12) / 12.0));
            });
        }
        // a last key press, then it falls apart
        fx.later(72, () -> { p.rot(0, 0, -7).squash(1.06, .84).apply(2); fx.sound("minecraft:block.note_block.harp", 2f, .5f); fx.sound("minecraft:block.wood.break", 1.4f, .6f); });
        fx.later(76, () -> { p.remove(); puffs(fx, L(fx, 0, 1, 0), 9, 1.1, 0x6A5444, 1.6); bits(fx, 0, 1, 0, Material.DARK_OAK_PLANKS, 14, .15, .28, .34); fx.sound("minecraft:entity.zombie.break_wooden_door", .8f, 1.1f); });
    }

    static void ufo(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model u = propC(fx, "ufo", -14, 9, -8, 1.25);
        fx.sound(1, "minecraft:block.beacon.ambient", 2f, 1.8f);
        fx.sound(4, "minecraft:entity.vex.charge", .7f, .5f);
        tw(fx, 1, 18, 1, t -> { double e = Kit.easeOut(t); u.at(lerp(-14, 0, e), lerp(9, 4.7, e), lerp(-8, 0, e)).rot(t * 500, 0, -22 * (1 - e)).apply(1); });
        Spr[] beam = new Spr[2];
        fx.later(20, () -> {
            beam[0] = column(fx, 0, 0, GREEN, 3.0, 4.5, 6);
            beam[1] = column(fx, 0, 0, 0xE4FFE0, 1.3, 4.5, 6);
            circle(fx, Sheet.HALO, 0, .05, 0, GREEN, 3.4, 48, 0);
            circle(fx, Sheet.ARCANE, 0, .04, 0, GREEN, 4.6, 74, 3);
            flash(fx, L(fx, 0, .3, 0), GREEN, 4);
            fx.sound("minecraft:block.beacon.activate", 1.6f, 1.6f);
            fx.sound("minecraft:entity.guardian.attack", 1.2f, .6f);
        });
        tw(fx, 19, 54, 1, t -> u.at(.12 * Math.sin(t * 11), 4.7 + .1 * Math.sin(t * 17), 0).rot(500 + t * 900, 0, 3 * Math.sin(t * 13)).apply(1));
        for (int i = 0; i < 9; i++) fx.later(24 + i * 5, () -> { Spr r = ground(fx, Sheet.HALO, 0, .1, 0, GREEN).size(2.9).apply(0); fx.later(1, () -> r.move(L(fx, 0, 4.0, 0), 14).size(1.3).alpha(.1).apply(14)); fx.later(16, r::remove); });
        tw(fx, 28, 38, 1, t -> { double e = Kit.easeInOut(t); Kit.dollAt(fx, d, .1 * Math.sin(t * 20), 3.9 * e, 0); d.look((float) (-fx.face() + t * 700), (float) (-30 + 20 * Math.sin(t * 9))); d.scale(1 - .8 * Kit.easeIn(t)); });
        // the ground comes along
        for (int i = 0; i < 4; i++) { double a = i * 1.57 + .5; Model m = Kit.root(fx).child(Math.cos(a) * .9, -.3, Math.sin(a) * .9); m.boxC(fx.groundBlock(), 0, 0, 0, .3, .3, .3).apply(0); tw(fx, 30 + i * 4, 28, 1, t -> m.at(Math.cos(a + t * 3) * .9 * (1 - t), -.3 + 4.3 * Kit.easeIn(t), Math.sin(a + t * 3) * .9 * (1 - t)).rot(t * 300, t * 200, 0).size(1 - .6 * t).apply(1)); fx.later(59 + i * 4, m::remove); }
        fx.later(67, () -> { d.remove(); beam[0].size(.02, 4.5).alpha(0).apply(5); beam[1].size(.02, 4.5).alpha(0).apply(5); fx.sound("minecraft:entity.item.pickup", 1.8f, .5f); fx.sound("minecraft:block.beacon.deactivate", 1.4f, 1.6f); flash(fx, L(fx, 0, 4.1, 0), GREEN, 3.5); });
        fx.later(74, () -> { beam[0].remove(); beam[1].remove(); fx.sound("minecraft:entity.firework_rocket.launch", 1.6f, .6f); fx.sound("minecraft:entity.breeze.shoot", 1.6f, .6f); });
        tw(fx, 74, 12, 1, t -> { double e = Kit.easeIn(t); u.at(16 * e, 4.7 - .7 * hop(Math.min(1, t * 3)) + 11 * e, -9 * e).rot(1400 + t * 400, 0, -25 * t).size(1.25 * (1 - .6 * e)).apply(1); });
        fx.later(87, () -> { u.remove(); Spr s = spr(fx, Sheet.FLARE, 16, 15.7, -9, 0xD8FFE0).size(.1).apply(0); fx.later(1, () -> s.size(6).roll(45).apply(4)); s.fade(6, 7, .1); });
    }

    static void shark(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr sea = ground(fx, Sheet.DOME, 0, .03, 0, 0x2C8CFF).size(.1).alpha(.2).apply(0), deep = ground(fx, Sheet.DARK, 0, .025, 0, 0).size(.1).alpha(.2).apply(0);
        fx.later(1, () -> { sea.size(6.2).alpha(1).apply(8); deep.size(7.2).alpha(.5).apply(8); });
        fx.sound(1, "minecraft:entity.generic.splash", 1.4f, .7f);
        fx.sound(8, "minecraft:block.note_block.bass", 2f, .53f);
        fx.sound(14, "minecraft:block.note_block.bass", 2f, .56f);
        for (int i = 0; i < 8; i++) { fx.sound(22 + i * 3, "minecraft:block.note_block.bass", 2f, i % 2 == 0 ? .53f : .56f); }
        for (int i = 0; i < 6; i++) fx.later(6 + i * 6, () -> { Spr r = ground(fx, Sheet.HALO, 0, .06, 0, 0xBFE8FF).size(.8).alpha(.8).apply(0); fx.later(1, () -> r.size(5.4).alpha(0).apply(16)); fx.later(18, r::remove); });
        Model f = prop(fx, "fin", 2, -1.4, 0, .9);
        tw(fx, 6, 40, 1, t -> {
            double a = t * 13, r = 2.2 * (1 - .35 * t), y = -1.4 + 1.3 * Math.min(1, t * 6) - (t > .9 ? (t - .9) * 14 : 0);
            f.at(Math.cos(a) * r, y, Math.sin(a) * r).rot(-Math.toDegrees(a), 0, 0).apply(1);
            if ((int) (t * 40) % 2 == 0) fx.p(Particle.SPLASH, L(fx, Math.cos(a) * r, .15, Math.sin(a) * r), 6, .15, .1);
            d.look((float) (-fx.face() - Math.toDegrees(a) - 90 + 180), 25);
        });
        fx.later(47, () -> { f.remove(); fx.sound("minecraft:entity.dolphin.jump", 1.6f, .5f); });
        Model s = prop(fx, "shark", 0, -4.6, 0, 1.5);
        tw(fx, 50, 7, 1, t -> s.at(0, lerp(-4.4, .3, Kit.easeOut(t)), 0).rot(t * 30, 0, 0).apply(1));
        fx.later(52, () -> {
            fx.sound("minecraft:entity.generic.splash", 2f, .5f);
            fx.sound("minecraft:entity.ravager.attack", 1.8f, .6f);
            fx.sound("minecraft:entity.evoker_fangs.attack", 1.6f, .6f);
            for (int i = 0; i < 3; i++) up(fx, Sheet.SPLASH, L(fx, (i - 1) * 1.2, 1.7, .6), 0xA8E2FF).size(3.4).apply(0).play(i, 1);
            shock(fx, 0, .08, 0, 0xBFE8FF, 4.6, 13);
            flash(fx, L(fx, 0, 1.4, .8), 0xD8F2FF, 4.5);
            fx.p(Particle.SPLASH, L(fx, 0, 1, 0), 90, 1.1, .4);
            fx.p(Particle.FALLING_WATER, L(fx, 0, 3, 0), 60, 1.4, .1);
        });
        tw(fx, 52, 6, 1, t -> { Kit.dollAt(fx, d, 0, 3.0 * t, 0); d.look((float) (t * 300), 40); d.scale(1 - .35 * t); });
        fx.later(58, () -> { d.remove(); s.squash(1.12, .92).apply(2); fx.sound("minecraft:entity.generic.eat", 2f, .5f); slash(fx, 0, 3.6, 1.0, BLOOD, 2.6, 0, 0, 10); });
        fx.later(61, () -> s.squash(1, 1).apply(2));
        tw(fx, 66, 14, 1, t -> s.at(.3 * Math.sin(t * 9), .3 - 5.4 * Kit.easeIn(t), 0).rot(30 + t * 60, 0, 8 * Math.sin(t * 7)).apply(1));
        fx.sound(72, "minecraft:entity.generic.splash", 1.6f, .7f);
        fx.later(74, () -> up(fx, Sheet.SPLASH, L(fx, 0, 1.2, .4), 0xA8E2FF).size(2.6).apply(0).play(0, 1));
        fx.later(82, () -> { s.remove(); sea.fade(0, 12, .1); deep.fade(0, 12, .1); fx.sound("minecraft:entity.player.burp", 1.4f, .5f); fx.p(Particle.BUBBLE_POP, L(fx, 0, .2, 0), 20, .6, .05); });
    }

    static void infiniteFall(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        int o = 0xFF8A1E, b = 0x2E9BFF;
        double top = 4.6;
        Spr[] p = new Spr[8];
        fx.later(1, () -> {
            for (int k = 0; k < 2; k++) {
                double y = k == 0 ? .04 : top;
                int c = k == 0 ? o : b;
                p[k * 4] = ground(fx, Sheet.HOLE, 0, y, 0, c);
                p[k * 4 + 1] = ground(fx, Sheet.SWIRL, 0, y + .02, 0, c);
                p[k * 4 + 2] = ground(fx, Sheet.HALO, 0, y + .03, 0, c);
                p[k * 4 + 3] = ground(fx, k == 0 ? Sheet.GLOW : Sheet.SWIRL, 0, y - .02, 0, c);
                if (k == 1) for (int i = 4; i < 8; i++) p[i].rot = new org.joml.Quaternionf(p[i].rot).rotateY((float) Math.PI);
                for (int i = 0; i < 4; i++) { p[k * 4 + i].size(.1).apply(0); }
            }
        });
        fx.later(2, () -> { double[] z = {2.6, 2.4, 3.0, 3.8}; for (int i = 0; i < 8; i++) p[i].size(i == 7 ? 2.4 : z[i % 4]).alpha(i == 3 ? .5 : 1).apply(6); });
        fx.sound(1, "minecraft:entity.illusioner.mirror_move", 1.4f, .8f);
        fx.sound(4, "minecraft:entity.illusioner.mirror_move", 1.4f, 1.3f);
        tw(fx, 8, 74, 2, t -> { p[1].roll(-16).apply(2); p[5].roll(-16).apply(2); p[7].roll(16).apply(2); });
        // falls round and round, faster every time
        double[] y = {0}, v = {0};
        int[] n = {0};
        tw(fx, 10, 70, 1, t -> {
            v[0] = Math.min(1.7, v[0] + .035);
            y[0] -= v[0];
            boolean wrap = false;
            while (y[0] < -1.9) { y[0] += top + 1.0; wrap = true; }
            Kit.dollAt(fx, d, 0, y[0], 0);
            d.look((float) (-fx.face() + t * 900), 20);
            if (wrap) {
                n[0]++;
                fx.sound("minecraft:entity.enderman.teleport", .7f, (float) Math.min(2, .7 + n[0] * .08));
                p[2].size(3.5).apply(0); p[6].size(3.5).apply(0);
                fx.later(1, () -> { p[2].size(3).apply(4); p[6].size(3).apply(4); });
            }
            if (v[0] > .5) for (int i = 0; i < 3; i++) Kit.streak(fx, L(fx, fx.rand(.4), top - .2, fx.rand(.4)), L(fx, fx.rand(.4), .1, fx.rand(.4)), i == 0 ? o : b, 7);
        });
        // the lower portal closes
        fx.later(80, () -> { for (int i = 0; i < 4; i++) p[i].size(.02).apply(3); Kit.dollAt(fx, d, 0, top - .8, 0); fx.sound("minecraft:block.beacon.deactivate", 1.4f, 1.8f); });
        fx.later(84, () -> {
            d.remove();
            for (int i = 0; i < 8; i++) p[i].fade(0, 6, .1);
            impact(fx, 0, 0, o, 6);
            flash(fx, L(fx, 0, .6, 0), o, 6);
            shockUp(fx, L(fx, 0, .8, 0), b, 3, 9);
            Kit.wave(fx, 1, 3.8, 8, 4, .5);
            rubble(fx, 0, .3, 0, 14, .2);
            puffs(fx, L(fx, 0, .6, 0), 6, .8, 0xD9CFC4, 1.4);
            fx.sound("minecraft:entity.player.big_fall", 1.8f, .6f);
            fx.sound("minecraft:entity.generic.explode", 1.4f, .9f);
        });
    }

    static void snowGlobe(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model g = prop(fx, "globe_base", 0, -1.2, 0, 1.0);
        fx.sound(1, "minecraft:block.wood.place", 1.2f, .7f);
        tw(fx, 1, 12, 1, t -> { double y = lerp(-1.2, 0, Kit.back(t)); g.at(0, y, 0).apply(1); Kit.dollAt(fx, d, 0, Math.max(0, y + .84), 0); });
        Spr a = spr(fx, Sheet.DOME, 0, 2.1, 0, 0xCFEFFF).size(.1).apply(0), halo = spr(fx, Sheet.DOME, 0, 2.1, 0, WHITE).size(.1).alpha(.5).apply(0);
        fx.later(12, () -> { a.size(3.5).apply(6); halo.size(3.7).alpha(.6).apply(6); fx.sound("minecraft:block.glass.place", 1.6f, .7f); fx.sound("minecraft:block.amethyst_block.chime", 1.6f, .9f); });
        // little trees and snow inside
        Model in = Kit.root(fx).child(0, .84, 0);
        fx.later(14, () -> {
                        for (int i = 0; i < 3; i++) { double x = new double[] {-.95, .95, -.35}[i], z = new double[] {-.35, -.2, -.95}[i], s = new double[] {.8, 1, .9}[i]; in.boxC(Material.SPRUCE_LOG, x, .2 * s, z, .1, .4 * s, .1).boxC(Material.SPRUCE_LEAVES, x, .5 * s, z, .55 * s, .3 * s, .55 * s).boxC(Material.SPRUCE_LEAVES, x, .78 * s, z, .36 * s, .28 * s, .36 * s).boxC(Material.SNOW_BLOCK, x, .97 * s, z, .2 * s, .1 * s, .2 * s); }
            in.size(.1).apply(0);
            fx.later(1, () -> in.size(1).apply(5));
        });
        float[] song = {1.19f, 1.19f, 1.19f, 0, 1.19f, 1.19f, 1.19f, 0, 1.19f, 1.41f, .94f, 1.06f, 1.19f};
        for (int i = 0; i < song.length; i++) if (song[i] > 0) fx.sound(20 + i * 4, "minecraft:block.note_block.bell", 1.4f, song[i]);
        List<Spr> snow = new ArrayList<>();
        fx.later(18, () -> { for (int i = 0; i < 26; i++) { double q = fx.rnd.nextDouble() * 6.28, r = Math.sqrt(fx.rnd.nextDouble()) * 1.3; Spr s = spr(fx, Sheet.GLOW, Math.cos(q) * r, 1.1 + fx.rnd.nextDouble() * 2.3, Math.sin(q) * r, WHITE).size(.16 + fx.rnd.nextDouble() * .12).apply(0); snow.add(s); } });
        tw(fx, 20, 58, 2, t -> {
            boolean shake = t > .45 && t < .7;
            double x = shake ? .28 * Math.sin(t * 190) : 0, ro = shake ? 9 * Math.sin(t * 190) : 0;
            g.at(x, 0, 0).rot(0, 0, ro).apply(2);
            in.at(x, .84, 0).rot(0, 0, ro).apply(2);
            a.move(L(fx, x, 2.1, 0), 2); halo.move(L(fx, x, 2.1, 0), 2);
            Kit.dollAt(fx, d, x * 1.1, .84 + (shake ? .5 * Math.abs(Math.sin(t * 120)) : 0), 0);
            d.look((float) (-fx.face() + (shake ? fx.rand(80) : t * 120)), 0);
            for (Spr s : snow) { Location l = s.pos.clone(); l.add(fx.rand(shake ? .6 : .05), shake ? fx.rand(.7) : -.09, fx.rand(shake ? .6 : .05)); Vector o = l.toVector().subtract(L(fx, 0, 2.1, 0).toVector()); if (o.length() > 1.45 || l.getY() < fx.base.getY() + 1) { o = new Vector(fx.rand(.9), shake ? fx.rand(1) : 1.15, fx.rand(.9)); l = L(fx, 0, 2.1, 0).add(o); s.move(l, 0); } else s.move(l, 2); }
        });
        fx.sound(46, "minecraft:block.glass.hit", 1.4f, .6f);
        fx.sound(52, "minecraft:block.glass.hit", 1.4f, .7f);
        fx.sound(58, "minecraft:block.glass.hit", 1.4f, .8f);
        fx.later(80, () -> {
            Location l = L(fx, 0, 1.9, 0);
            a.remove(); halo.remove(); d.remove(); g.remove(); in.remove(); snow.forEach(Spr::remove);
            flash(fx, l, 0xDFF4FF, 6);
            shockUp(fx, l, WHITE, 3, 10);
            shock(fx, 0, .05, 0, 0xBFE8FF, 4, 12);
            bits(fx, 0, 2, 0, Material.LIGHT_BLUE_STAINED_GLASS, 14, .18, .3, .28);
            bits(fx, 0, .8, 0, Material.SPRUCE_PLANKS, 7, .16, .26, .3);
            puffs(fx, l, 6, .8, WHITE, 1.5);
            fx.p(Particle.SNOWFLAKE, l, 90, .7, .2);
            fx.sound("minecraft:block.glass.break", 2f, .8f);
            fx.sound("minecraft:block.amethyst_cluster.break", 1.6f, 1.2f);
        });
    }

    static void bladeDance(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        circle(fx, Sheet.ARCANE, 0, .05, 0, 0xFF5A5A, 5, 74, 5);
        String[] sw = {"emberreaper", "winterpiercer", "riftblade"};
        Model root = Kit.root(fx);
        Model[] b = new Model[8];
        for (int i = 0; i < 8; i++) { b[i] = root.child(0, 1.2, 0); Model m = prop(b[i], "relic/" + sw[i % 3], 0, 0, 2.4, .01, true); m.rot(0, 90, 0); b[i].rot(i * 45, 0, 0).apply(0); int j = i; fx.later(3 + i * 2, () -> { m.size(.85).apply(3); fx.sound("minecraft:item.armor.equip_netherite", 1.2f, 1.1f + j * .07f); fx.sound("minecraft:item.trident.return", .8f, 1f + j * .08f); }); }
        double[] sp = {0};
        tw(fx, 6, 34, 1, t -> { sp[0] += 5 + 16 * t; for (int i = 0; i < 8; i++) b[i].at(0, 1.2 + .25 * Math.sin(t * 14 + i), 0).rot(i * 45 + sp[0], 0, 0).apply(1); Kit.dollAt(fx, d, 0, .5 * Kit.easeOut(t), 0); });
        fx.sound(30, "minecraft:item.trident.riptide_1", 1.4f, 1.2f);
        int[] c = {FIRE, ICE, VOID};
        for (int i = 0; i < 8; i++) {
            int j = i, w = 42 + i * 3;
            fx.later(w - 2, () -> b[j].kids.get(0).at(0, 0, 3.0).apply(2));
            fx.later(w, () -> {
                b[j].kids.get(0).at(0, 0, -3.6).apply(3);
                slash(fx, 0, 1.4 + fx.rand(.3), .3, c[j % 3], 3.2 + fx.rnd.nextDouble(), fx.rand(40), fx.rand(35), fx.rand(180));
                flash(fx, L(fx, fx.rand(.3), 1.4, .4), c[j % 3], 2.6);
                fx.sound("minecraft:entity.player.attack.sweep", 1.4f, .8f + j * .1f);
                fx.sound("minecraft:item.trident.hit", 1.2f, .9f + j * .08f);
                d.look((float) (-fx.face() + fx.rand(60)), (float) fx.rand(30));
                Kit.dollAt(fx, d, fx.rand(.12), .5, fx.rand(.12));
            });
            fx.later(w + 4, () -> b[j].kids.get(0).size(.01).apply(4));
        }
        fx.later(72, () -> {
            root.remove();
            d.remove();
            Location l = L(fx, 0, 1.4, .3);
            for (int i = 0; i < 4; i++) slash(fx, 0, 1.4, .3, c[i % 3], 5.5, 0, 0, i * 47);
            flash(fx, l, WHITE, 7);
            shockUp(fx, l, 0xFFD0D0, 3.4, 9);
            shock(fx, 0, .06, 0, 0xFF5A5A, 4.6, 12);
            Kit.burst(fx, l, 3.6, 40, 0xFFB0A0, 12);
            puffs(fx, l, 5, .5, 0x8A7A7A, 1.2);
            fx.sound("minecraft:entity.player.attack.crit", 2f, .6f);
            fx.sound("minecraft:item.mace.smash_ground", 1.4f, 1.2f);
        });
    }

    // ================================================================== epic

    static void explode(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr core = glow(fx, L(fx, 0, 1.1, .1), FIRE, .8, 6), fl = spr(fx, Sheet.FLARE, 0, 1.1, .2, 0xFFE0A0).size(.1).alpha(.2).apply(0);
        circle(fx, Sheet.RETICLE, 0, .05, 0, FIRE, 4.4, 32, 8);
        fx.sound(1, "minecraft:entity.creeper.primed", 1.6f, .6f);
        for (int i = 0; i < 6; i++) fx.sound(4 + i * 6 - i * i / 2, "minecraft:entity.warden.heartbeat", 2f, .8f + i * .15f);
        tw(fx, 2, 34, 1, t -> {
            double p = .5 + .5 * Math.sin(t * t * 60), j = .02 + .09 * t;
            core.size(.8 + 2.6 * t * (.7 + .3 * p)).color(t > .7 ? 0xFFF0C0 : t > .35 ? 0xFFB040 : FIRE).apply(1);
            fl.size(3.4 * t * p).alpha(t).roll(6).apply(1);
            Kit.dollAt(fx, d, fx.rand(j), .7 * Kit.easeIn(t), fx.rand(j));
            d.scale(1 + .28 * t * (.6 + .4 * p));
            Kit.converge(fx, L(fx, 0, 1.2, 0), 3.2, 2 + (int) (t * 4), t < .5 ? FIRE : GOLD, 7);
            if ((int) (t * 34) % 3 == 0) { double a = fx.rnd.nextDouble() * 6.28; Spr r = spr(fx, Sheet.HALO, 0, 1.2, 0, FIRE).size(4.5 * (1 - t * .3)).alpha(.1).apply(0); fx.later(1, () -> r.size(.3).alpha(1).apply(7)); fx.later(9, r::remove); }
        });
        fx.later(37, () -> {
            core.remove(); fl.remove();
            Rig rig = fx.rig(0, .7, 0);
            rig.show(0);
            d.remove();
            rig.root.shatter(1, 22, 3.8, 1.1);
            Location c = L(fx, 0, 1.6, 0);
            boom(fx, c, Sheet.BOOM, 5.6);
            for (int i = 0; i < 5; i++) { double a = i * 1.2566; fx.later(2 + i % 3, () -> spr(fx, Sheet.BOOM, Math.cos(a) * 1.9, 1.2 + fx.rand(.8), Math.sin(a) * 1.9 - .8, WHITE).size(2.1).roll(fx.rand(180)).apply(0).play(0, 1)); }
            shockUp(fx, c, 0xFFE9C0, 5.5, 12);
            impact(fx, 0, 0, FIRE, 8);
            shock(fx, 0, .4, 0, 0xFFD9A0, 7.5, 16);
            Kit.wave(fx, 1.0, 5, 10, 6, .7);
            rubble(fx, 0, .4, 0, 24, .26);
            for (int i = 0; i < 6; i++) fire(fx, fx.rand(3), 0, fx.rand(3), .7 + fx.rnd.nextDouble() * .7, 56 + fx.rnd.nextInt(12));
            fx.sound("minecraft:entity.generic.explode", 2f, .6f);
            fx.sound("minecraft:entity.dragon_fireball.explode", 1.4f, .7f);
            fx.sound("minecraft:entity.lightning_bolt.thunder", 1f, .6f);
        });
        for (int i = 0; i < 8; i++) fx.later(50 + i * 5, () -> puff(fx, L(fx, fx.rand(1.6), .4, fx.rand(1.6)), 0x4A4644, 1.7));
    }

    static void smite(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        // storm cloud
        for (int i = 0; i < 16; i++) {
            double a = i * 2.4, r = .5 + .18 * i;
            fx.later(i / 2, () -> { Spr s = spr(fx, Sheet.SMOKE, Math.cos(a) * r, 6.4 + fx.rand(.5), Math.sin(a) * r, 0x4C5468).frame(3).size(.4).roll(fx.rand(180)).apply(0); fx.later(1, () -> s.size(3 + fx.rnd.nextDouble()).alpha(.95).apply(12)); fx.later(14, () -> s.roll(25).apply(60)); s.fade(84, 14, 1.2); });
        }
        circle(fx, Sheet.ARCANE, 0, .05, 0, 0x8FC8FF, 5, 60, 4);
        circle(fx, Sheet.ARCANE, 0, 5.4, 0, 0x8FC8FF, 4, 64, -5);
        fx.sound(2, "minecraft:entity.lightning_bolt.thunder", 1.2f, .5f);
        fx.sound(8, "minecraft:block.beacon.activate", 1.4f, .5f);
        for (int i = 0; i < 4; i++) fx.later(8 + i * 4, () -> { Spr s = spr(fx, Sheet.GLOW, fx.rand(2), 6.3, fx.rand(2), 0xBFE0FF).size(3).apply(0); s.fade(1, 5, 1.2); });
        tw(fx, 6, 52, 1, t -> { Kit.dollAt(fx, d, fx.rand(.04), 1.5 * Kit.easeOut(t), fx.rand(.04)); d.look((float) (-fx.face() + 90 * t), -50); if ((int) (t * 52) % 4 == 0) fx.p(Particle.ELECTRIC_SPARK, d.loc().add(0, 1, 0), 8, .4, .2); });
        double[][] at = {{-1.7, .8}, {1.8, .2}, {-.6, -1.7}, {1.1, 1.6}};
        for (int i = 0; i < 4; i++) { int j = i; fx.later(24 + i * 6, () -> { bolt(fx, at[j][0], at[j][1], 0x9FD8FF, 7); crack(fx, at[j][0], at[j][1], 0x7FC4FF, 2.4, 26); fx.sound("minecraft:entity.lightning_bolt.impact", 1.4f, .8f + j * .1f); fx.sound("minecraft:entity.lightning_bolt.thunder", .8f, 1.1f + j * .1f); }); }
        fx.sound(48, "minecraft:item.trident.thunder", 1.6f, .8f);
        fx.later(60, () -> {
            Location l = L(fx, 0, 1.4, 0);
            for (int i = 0; i < 3; i++) bolt(fx, 0, fx.rand(.1), i == 0 ? 0x5FB4FF : 0xBFE6FF, 8);
            Spr c = column(fx, 0, 0, 0xBFE0FF, 2.4, 8, 1);
            c.fade(5, 8, .3);
            flash(fx, l, 0xDDF0FF, 9);
            impact(fx, 0, 0, 0x7FC4FF, 7);
            shockUp(fx, l, 0xBFE6FF, 4.2, 10);
            Kit.wave(fx, 1, 4.4, 9, 5, .6);
            rubble(fx, 0, .4, 0, 16, .24);
            Kit.burst(fx, l, 4, 36, 0x9FD8FF, 11);
            d.remove();
            Rig rig = fx.rig(0, 1.5, 0);
            for (Material m : new Material[] {Material.BLACK_CONCRETE_POWDER}) rig.recolor(m);
            rig.show(0);
            fx.later(9, () -> { rig.root.vanish(0, 1); fx.particle(Particle.FALLING_DUST, l, 70, .35, .8, .3, 0, Material.BLACK_CONCRETE_POWDER.createBlockData()); puffs(fx, l, 6, .5, 0x2E2C30, 1.1); fx.sound("minecraft:block.fire.extinguish", 1.4f, .7f); });
            fx.sound("minecraft:entity.lightning_bolt.thunder", 2f, .7f);
            fx.sound("minecraft:entity.lightning_bolt.impact", 2f, .6f);
            fx.sound("minecraft:entity.generic.explode", 1.4f, .8f);
        });
    }

    static void phantom(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Phantom ph = Kit.mob(fx, Phantom.class, L(fx, -10, 9, -9), 2.6);
        ph.setSize(1);
        ph.setShouldBurnInDay(false);
        Spr sh = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.6).alpha(.2).apply(0);
        fx.later(1, () -> sh.size(4.6).alpha(.8).apply(14));
        sh.fade(18, 10, 1);
        fx.sound(1, "minecraft:entity.phantom.ambient", 1.8f, .5f);
        fx.sound(14, "minecraft:entity.phantom.swoop", 1.8f, .7f);
        java.util.function.Consumer<Location> tr = l -> { for (int s = -1; s <= 1; s += 2) { Spr g = spr(fx, Sheet.GLOW, l.clone().add(dir(fx, s * 1.4, .4, 0)), SOUL).size(.8).apply(0); g.fade(1, 12, .1); } fx.p(Particle.SOUL_FIRE_FLAME, l, 3, .5, .01); };
        fx.later(10, () -> d.look((float) (-fx.face() + 135), -35));
        // one low pass that rips at the victim ...
        tw(fx, 2, 20, 1, t -> { Location l = L(fx, lerp(-10, 7, t), 9 - 6.6 * Math.sin(Math.min(1, t * 1.55) * 1.57) + (t > .65 ? (t - .65) * 12 : 0), lerp(-9, 5, t) * (t < .64 ? 1 : 1) - 0); l.setDirection(dir(fx, 17, t < .5 ? -6 : 4, 14)); Kit.move(ph, l); tr.accept(l); });
        fx.later(14, () -> { slash(fx, 0, 1.3, .4, SOUL, 3.6, 0, 0, 30); fixed(fx, Sheet.SCRATCH, 0, 1.2, .5, SOUL).size(2.2).roll(20).apply(0).fade(3, 9, 1.2); fx.sound("minecraft:entity.phantom.bite", 1.8f, .8f); fx.sound("minecraft:entity.player.hurt", 1.2f, .7f); flash(fx, L(fx, 0, 1.3, .4), SOUL, 3.2); });
        tw(fx, 14, 12, 1, t -> { Kit.dollAt(fx, d, .8 * t, .5 * hop(t), .4 * t); d.look((float) (-fx.face() + 360 * t), 10); });
        // ... then it comes back and takes them
        fx.sound(28, "minecraft:entity.phantom.swoop", 1.8f, .5f);
        tw(fx, 26, 18, 1, t -> { double e = Kit.easeInOut(t); Location l = L(fx, lerp(8, .8, e), lerp(9, 2.7, e), lerp(-9, .4, e)); l.setDirection(dir(fx, -7, -4, 9)); Kit.move(ph, l); tr.accept(l); });
        fx.later(44, () -> { fx.sound("minecraft:entity.phantom.bite", 2f, .6f); flash(fx, L(fx, .8, 2.2, .6), SOUL, 4.4); shock(fx, .8, .05, .4, SOUL, 3.6, 11); dust(fx, .8, .4, 1.7, 0x6F8088); d.pose(Pose.SWIMMING); });
        tw(fx, 45, 36, 1, t -> {
            double e = Kit.easeIn(t), x = .8 - 10 * e, z = .4 - 9 * e, y = 2.7 + 11 * e + .25 * Math.sin(t * 12.5);
            Location l = L(fx, x, y, z);
            l.setDirection(dir(fx, -10, 9, -9));
            Kit.move(ph, l);
            Kit.dollAt(fx, d, x, y - 1.35, z);
            d.look((float) (-fx.face() + 135 + Math.sin(t * 24) * 20), 25);
            tr.accept(l);
            if ((int) (t * 36) % 6 == 0) fx.sound("minecraft:entity.phantom.flap", 1.8f, .7f);
        });
        fx.later(82, () -> { Location l = d.loc(); d.remove(); ph.remove(); flash(fx, l, SOUL, 5); Kit.burst(fx, l, 3, 24, SOUL, 12); fx.sound("minecraft:particle.soul_escape", 2f, .8f); });
    }

    /** A bending arm: `n` segments chained to each other, tip on top. */
    private static Model[] arm(Fx fx, Model root, double x, double z, double yaw, double size, int n) {
        Model[] s = new Model[n + 1];
        Model base = root.child(x, 0, z);
        base.rot(yaw, 0, 0).size(size);
        s[0] = base.child(0, 0, 0);
        s[0].pack("kfx/tentacle", false);
        for (int i = 1; i <= n; i++) { s[i] = s[i - 1].child(0, .95, 0); s[i].size(.86); s[i].pack(i == n ? "kfx/tentacle_tip" : "kfx/tentacle", false); }
        s[0].at(0, -7, 0);
        base.apply(0);
        return s;
    }

    static void kraken(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr sea = ground(fx, Sheet.HOLE, 0, .03, 0, 0x1FB6A8).size(.1).apply(0), sw = ground(fx, Sheet.SWIRL, 0, .05, 0, 0x1FB6A8).size(.1).alpha(.8).apply(0), rim = ground(fx, Sheet.RING, 0, .06, 0, 0x5FFFE0).size(.1).apply(0);
        fx.later(1, () -> { sea.size(6.4).apply(10); sw.size(6.6).apply(10); rim.size(7).apply(10); });
        tw(fx, 11, 78, 2, t -> sw.roll(-7).apply(2));
        fx.sound(1, "minecraft:entity.elder_guardian.ambient", 2f, .5f);
        fx.sound(6, "minecraft:entity.generic.splash", 1.6f, .5f);
        for (int i = 0; i < 9; i++) fx.later(3 + i * 3, () -> fx.p(Particle.BUBBLE_POP, L(fx, fx.rand(2), .1, fx.rand(2)), 8, .3, .05));
        Model root = Kit.root(fx);
        int n = 5;
        Model[][] a = new Model[n][];
        for (int i = 0; i < n; i++) { double q = i * 6.2832 / n + .35; a[i] = arm(fx, root, Math.cos(q) * 2.0, Math.sin(q) * 2.0, Math.toDegrees(-q) - 90, .74, 5); }
        double[] up = {0}, curl = {0};
        for (int i = 0; i < n; i++) { double q = i * 6.2832 / n + .35; fx.later(14 + i * 2, () -> { up(fx, Sheet.SPLASH, L(fx, Math.cos(q) * 2.1, 1, Math.sin(q) * 2.1), 0x8FF0E0).size(2.2).apply(0).play(0, 1); fx.sound("minecraft:entity.generic.splash", 1.4f, .6f); }); }
        fx.sound(20, "minecraft:entity.elder_guardian.curse", .8f, .5f);
        tw(fx, 12, 78, 2, t -> {
            double rise = Kit.easeOut(Math.min(1, t * 4.2)), grab = Kit.easeInOut(Math.max(0, Math.min(1, (t - .34) / .16))), down = Kit.easeIn(Math.max(0, (t - .68) / .32));
            for (int i = 0; i < n; i++) {
                a[i][0].at(0, -6.4 * (1 - rise) - 6 * down, 0);
                for (int k = 0; k <= 5; k++) { double w = Math.sin(t * 24 + i * 1.7 - k * .8); a[i][k].rot(8 * Math.cos(t * 17 + i + k), lerp(-9 + 11 * w, k == 0 ? -4 : k < 3 ? 15 + 3 * w : 34 + 4 * w, grab), lerp(9 * w, 3 * w, grab)); }
                a[i][0].apply(2);
            }
            double lift = 1.2 * Kit.easeInOut(Math.max(0, Math.min(1, (t - .42) / .2)));
            Kit.dollAt(fx, d, .12 * Math.sin(t * 40) * grab, lift - 6 * down, .1 * Math.cos(t * 33) * grab);
            if (grab > .1) d.look((float) (-fx.face() + 40 * Math.sin(t * 40)), (float) (-30 + 20 * Math.sin(t * 31)));
        });
        fx.later(48, () -> { fx.sound("minecraft:entity.squid.squirt", 2f, .5f); fx.sound("minecraft:entity.player.hurt", 1.2f, .6f); flash(fx, L(fx, 0, 1.6, 0), 0x5FFFE0, 4); });
        fx.sound(62, "minecraft:entity.elder_guardian.ambient", 2f, .4f);
        fx.later(78, () -> { for (int i = 0; i < 3; i++) up(fx, Sheet.SPLASH, L(fx, (i - 1) * 1.3, 1.5, .5), 0x8FF0E0).size(3.2).apply(0).play(i, 1); fx.sound("minecraft:entity.generic.splash", 2f, .4f); fx.p(Particle.SPLASH, L(fx, 0, .6, 0), 100, 1.4, .4); shock(fx, 0, .07, 0, 0x5FFFE0, 5, 13); });
        fx.later(91, () -> { d.remove(); root.remove(); sea.fade(0, 10, .05); sw.fade(0, 10, .05); rim.fade(0, 10, .05); });
    }

    static void reaper(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr dem = circle(fx, Sheet.DEMON, 0, .05, -1.2, 0x9A5CFF, 5, 88, 2);
        for (int i = 0; i < 16; i++) fx.later(i, () -> puff(fx, L(fx, fx.rand(1.3), .3 + fx.rnd.nextDouble() * 2, -1.8 + fx.rand(.7)), 0x2B1F3D, 1.8));
        fx.sound(1, "minecraft:block.bell.resonate", 1.6f, .5f);
        fx.sound(3, "minecraft:entity.wither.ambient", 1f, .5f);
        fx.sound(8, "minecraft:ambient.soul_sand_valley.mood", 1.6f, 1f);
        Model r = prop(fx, "reaper", 0, -1.2, -1.7, 1.4);
        r.size(.01).apply(0);
        fx.later(5, () -> r.size(1.4).at(0, .2, -1.7).apply(12));
        tw(fx, 18, 26, 2, t -> r.at(0, .2 + .12 * Math.sin(t * 9), -1.7).rot(0, -4, 3 * Math.sin(t * 6)).apply(2));
        fx.later(18, () -> { d.look((float) (-fx.face() + 180), -35); fx.sound("minecraft:entity.wither_skeleton.ambient", 1.8f, .5f); });
        // winds up, one cut
        fx.later(42, () -> { r.rot(55, -8, 12).apply(6); fx.sound("minecraft:item.trident.return", 1.2f, .5f); });
        fx.later(49, () -> { r.rot(-60, 14, -10).at(0, 0, -1.35).apply(3); });
        fx.later(50, () -> {
            for (int i = 0; i < 2; i++) slash(fx, 0, 1.25 + i * .12, .1, i == 0 ? VOID : WHITE, 6.4 - i * 1.4, 0, 82, 180);
            slash(fx, 0, 1.3, .3, VOID, 5.6, 0, 20, 12);
            flash(fx, L(fx, 0, 1.3, .3), 0xD9A8FF, 6);
            fx.sound("minecraft:entity.player.attack.sweep", 2f, .5f);
            fx.sound("minecraft:item.trident.hit", 1.6f, .5f);
            fx.sound("minecraft:entity.wither.break_block", .8f, 1.3f);
            shock(fx, 0, .06, 0, VOID, 5, 12);
        });
        fx.later(53, () -> { lie(fx, d, 0, .2, 0); fx.sound("minecraft:entity.player.big_fall", 1.4f, .7f); dust(fx, 0, .2, 1.5, 0x6D6478); });
        fx.later(56, () -> r.rot(0, 0, 0).at(0, .2, -1.7).apply(8));
        // the soul is pulled out
        fx.later(58, () -> {
            Doll soul = Kit.doll(fx);
            soul.scale(.8);
            Spr g = glow(fx, L(fx, 0, .9, 0), SOUL, 2.4, 6), g2 = spr(fx, Sheet.HALO, 0, .9, 0, SOUL).size(1.8).apply(0);
            fx.sound("minecraft:particle.soul_escape", 2f, .8f);
            tw(fx, 1, 26, 1, t -> { double e = Kit.easeIn(t), x = .5 * Math.sin(t * 9) * (1 - t), y = lerp(.2, 2.3, t), z = -1.3 * e; Kit.dollAt(fx, soul, x, y, z); soul.scale(.8 - .65 * e); soul.look((float) (t * 500), -20); g.move(L(fx, x, y + .6 * (1 - e), z + .1), 1); g2.size(1.8 - 1.4 * e).move(L(fx, x, y + .6 * (1 - e), z), 1).apply(1); fx.p(Particle.SOUL_FIRE_FLAME, L(fx, x, y + .3, z), 2, .15, .01); fx.p(Particle.SOUL, L(fx, x, y + .3, z), 1, .1, .01); });
            fx.later(28, () -> { soul.remove(); g.remove(); g2.remove(); flash(fx, L(fx, 0, 2.4, -1.2), SOUL, 4); fx.sound("minecraft:entity.warden.sonic_charge", 1f, 1.8f); fx.sound("minecraft:entity.evoker.cast_spell", 1.4f, .5f); });
        });
        fx.later(76, () -> gone(fx, d, 0x4A3A5C));
        fx.later(90, () -> { r.at(0, 1.4, -2.4).size(.01).apply(10); puffs(fx, L(fx, 0, 1.6, -1.7), 10, 1, 0x2B1F3D, 1.9); fx.sound("minecraft:entity.wither.ambient", .8f, .6f); });
        fx.later(102, r::remove);
    }

    static void orbitalLaser(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model s = propC(fx, "satellite", 0, 13, -1, .01);
        fx.later(1, () -> s.size(1.25).at(0, 6.6, 0).apply(14));
        Spr r = ground(fx, Sheet.RETICLE, 0, .05, 0, BLOOD).size(9).alpha(0).apply(0);
        fx.later(3, () -> r.size(3.2).alpha(1).roll(90).apply(18));
        for (int i = 0; i < 6; i++) { fx.sound(4 + i * 6 - i * i / 2, "minecraft:block.note_block.bit", 1.8f, 1.6f); fx.later(22 + i * 4, () -> r.roll(30).size(3.2).apply(4)); }
        Spr[] thin = new Spr[1];
        fx.later(20, () -> { thin[0] = column(fx, 0, 0, BLOOD, .28, 6.2, 2); fx.sound("minecraft:entity.guardian.attack", 1.8f, 1f); });
        fx.later(22, () -> d.look((float) -fx.face(), -85));
        fx.sound(26, "minecraft:block.beacon.power_select", 1.8f, .6f);
        fx.sound(30, "minecraft:entity.warden.sonic_charge", 1.8f, 1.2f);
        Spr[] ch = new Spr[1];
        fx.later(24, () -> ch[0] = glow(fx, L(fx, 0, 6.0, 0), 0xFF5A3A, 3.4, 20));
        tw(fx, 24, 20, 1, t -> { Kit.converge(fx, L(fx, 0, 6.0, 0), 3.5, 3, BLOOD, 7); Kit.dollAt(fx, d, fx.rand(.03 + .05 * t), 0, fx.rand(.03 + .05 * t)); });
        fx.later(45, () -> {
            thin[0].remove();
            Spr[] b = {column(fx, 0, 0, 0xFF2A12, 5.4, 6.4, 2), column(fx, 0, 0, 0xFF8A3A, 3.2, 6.4, 2), column(fx, 0, 0, 0xFFF2DC, 1.7, 6.4, 1)};
            Spr gl = ground(fx, Sheet.GLOW, 0, .1, 0, 0xFF6A2A).size(9).apply(0);
            flash(fx, L(fx, 0, 1, 0), 0xFFD0A0, 10);
            impact(fx, 0, 0, 0xFF4A1A, 8);
            Kit.wave(fx, 1.2, 5, 10, 5, .6);
            fx.sound("minecraft:entity.generic.explode", 2f, .5f);
            fx.sound("minecraft:entity.warden.sonic_boom", 2f, .6f);
            fx.sound("minecraft:entity.lightning_bolt.thunder", 1.6f, .6f);
            tw(fx, 1, 26, 1, t -> { double p = 1 + .14 * Math.sin(t * 70); b[0].size(5.4 * p, 6.4).apply(1); b[1].size(3.2 / p, 6.4).apply(1); b[2].size(1.7 * p, 6.4).apply(1); gl.size(9 * p).apply(1); fx.p(Particle.LAVA, L(fx, fx.rand(1), .3, fx.rand(1)), 2, .2, 0); });
            for (int i = 0; i < 5; i++) fx.later(1 + i * 5, () -> { shock(fx, 0, .1, 0, 0xFF7A3A, 5.5, 12); rubble(fx, 0, .3, 0, 6, .26); fx.sound("minecraft:entity.generic.explode", .8f, .7f); });
            fx.later(3, () -> { Rig rig = fx.rig(0, 0, 0); rig.recolor(Material.BLACK_CONCRETE_POWDER); d.remove(); rig.show(0); tw(fx, 2, 18, 2, t -> rig.root.at(0, .5 * t, 0).apply(2)); rig.root.shatter(20, 14, 1.6, 1.6); });
            fx.later(28, () -> { for (Spr x : b) x.size(.02, 6.4).alpha(.4).apply(5); gl.fade(0, 14, 1); r.fade(0, 8, 1.4); ch[0].fade(0, 6, .2); fx.sound("minecraft:block.beacon.deactivate", 1.8f, .8f); });
            fx.later(34, () -> { for (Spr x : b) x.remove(); });
        });
        for (int i = 0; i < 6; i++) fx.later(76 + i * 3, () -> { puff(fx, L(fx, fx.rand(1.4), .4, fx.rand(1.4)), 0x4A4442, 1.8); });
        for (int i = 0; i < 4; i++) fx.later(74, () -> fire(fx, fx.rand(1.8), 0, fx.rand(1.8), .8, 30));
        fx.later(82, () -> s.at(0, 11, 0).size(.01).apply(16));
        fx.later(99, s::remove);
    }

    static void fireTornado(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr sw = ground(fx, Sheet.SWIRL, 0, .06, 0, FIRE).size(.1).apply(0), gl = ground(fx, Sheet.GLOW, 0, .04, 0, FIRE).size(.1).apply(0);
        fx.later(1, () -> { sw.size(5).apply(10); gl.size(6).apply(10); });
        fx.sound(1, "minecraft:item.firecharge.use", 1.8f, .6f);
        fx.sound(6, "minecraft:entity.blaze.burn", 1.8f, .5f);
        for (int i = 0; i < 7; i++) fx.sound(8 + i * 10, "minecraft:entity.breeze.wind_burst", 1.2f, .5f + i * .07f);
        for (int i = 0; i < 7; i++) fx.sound(12 + i * 10, "minecraft:block.fire.ambient", 2f, .7f);
        tw(fx, 11, 72, 2, t -> sw.roll(-24).apply(2));
        int n = 34;
        Spr[] f = new Spr[n];
        fx.later(3, () -> { for (int i = 0; i < n; i++) f[i] = up(fx, Sheet.FLAME, L(fx, 0, .4, 0), WHITE).size(.1).frame(i % 12).apply(0).loop(80, 1); });
        tw(fx, 4, 78, 2, t -> {
            double g = Kit.easeOut(Math.min(1, t * 3)), end = Math.max(0, (t - .88) / .12);
            for (int i = 0; i < n; i++) {
                double h = (i + .5) / n, y = h * 3.7 * g, r = (.45 + 1.5 * h * h + .5 * h) * g * (1 - .8 * end) + .12 * Math.sin(t * 30 + i), q = i * 2.399 + t * (34 - 13 * h), z = (.75 + .55 * h) * g * (1 - end);
                f[i].size(z * 1.1, z * 1.5).move(L(fx, Math.cos(q) * r + .25 * Math.sin(t * 8 + h * 3) * h, y + .5, Math.sin(q) * r), 2).apply(2);
            }
            double q = t * 34, r = .5 * Math.min(1, t * 3);
            Kit.dollAt(fx, d, Math.cos(q) * r, 2.5 * Kit.easeInOut(Math.min(1, t * 1.4)) + .2 * Math.sin(t * 20), Math.sin(q) * r);
            d.look((float) (t * 4200), (float) (40 * Math.sin(t * 13)));
            for (int k = 0; k < 3; k++) { double a = fx.rnd.nextDouble() * 6.28; Kit.streak(fx, L(fx, Math.cos(a) * 3, .2, Math.sin(a) * 3), L(fx, Math.cos(a + 1.4) * .5, 1.5, Math.sin(a + 1.4) * .5), k == 0 ? GOLD : FIRE, 9); }
            fx.p(Particle.FLAME, L(fx, 0, 2, 0), 4, .8, .06);
        });
        fx.later(83, () -> {
            for (Spr s : f) if (s != null) s.remove();
            sw.fade(0, 8, 1.4); gl.fade(0, 14, 1);
            Location c = d.loc().add(0, 1, 0);
            d.remove();
            boom(fx, c, Sheet.BOOM, 5.6);
            shockUp(fx, c, 0xFFE0B0, 4, 10);
            shock(fx, 0, .06, 0, FIRE, 6, 14);
            crack(fx, 0, 0, FIRE, 6, 24);
            for (int i = 0; i < 5; i++) fire(fx, fx.rand(2.4), 0, fx.rand(2.4), .8, 38);
            fx.sound("minecraft:entity.generic.explode", 1.8f, .7f);
            fx.sound("minecraft:entity.blaze.death", 1.4f, .6f);
        });
    }

    static void crystalPrison(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        circle(fx, Sheet.ARCANE, 0, .05, 0, VOID, 6, 72, 3);
        circle(fx, Sheet.HALO, 0, .06, 0, 0xE6A8FF, 6.6, 72, 0);
        fx.sound(1, "minecraft:block.amethyst_block.resonate", 2f, .6f);
        Model root = Kit.root(fx);
        List<Model> cr = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            double a = i * 6.283 / 9 + .2, r = i % 2 == 0 ? 1.35 : 1.75, tilt = i % 2 == 0 ? -17 : 10, z = i % 2 == 0 ? (Math.sin(a) > .5 ? .55 : .95) : .5;
            Model h = root.child(Math.cos(a) * r, -3.2, Math.sin(a) * r);
            h.rot(Math.toDegrees(-a) + 90, 0, 0);
            Model c = prop(h, "kfx/crystal", 0, 0, 0, z, false);
            c.rot(i * 40, 0, 0);
            h.rot(Math.toDegrees(-a) + 90, tilt, 0).apply(0);
            cr.add(h);
            int w = 7 + i * 2;
            fx.later(w, () -> { h.at(Math.cos(a) * r, -.1, Math.sin(a) * r).apply(4); block(fx, Math.cos(a) * r, .1, Math.sin(a) * r, fx.groundBlock(), 14, .3); fx.sound("minecraft:block.amethyst_cluster.place", 2f, .5f + w * .02f); fx.sound("minecraft:block.deepslate.break", 1.2f, .6f); });
        }
        tw(fx, 10, 56, 1, t -> { Kit.dollAt(fx, d, fx.rand(.02), .9 * Kit.easeOut(Math.min(1, t * 2)), fx.rand(.02)); d.look((float) (-fx.face() + 25 * Math.sin(t * 10)), -25); });
        // energy jumps from crystal to crystal and builds up
        Spr core = glow(fx, L(fx, 0, 2, 0), VOID, 2, 30);
        for (int i = 0; i < 9; i++) {
            double a = i * 6.283 / 9 + .2, r = 1.4;
            int w = 28 + i * 3, j = i;
            fx.later(w, () -> { Location l = L(fx, Math.cos(a) * r, 2.7, Math.sin(a) * r); flash(fx, l, 0xE6A8FF, 2); trail(fx, l, L(fx, 0, 2, 0), VOID, 7); fx.sound("minecraft:block.amethyst_block.chime", 2f, .6f + j * .14f); core.size(2 + .4 * j).apply(3); });
        }
        fx.sound(54, "minecraft:entity.evoker.prepare_attack", 1.6f, .8f);
        tw(fx, 55, 11, 1, t -> { core.size(5.4 - 4.6 * t).color(t > .5 ? 0xFFE6FF : 0xE08AFF).apply(1); root.rot(fx.face() + fx.rand(2.5 * t), 0, 0).apply(1); Kit.converge(fx, L(fx, 0, 2, 0), 4, 5, VOID, 6); });
        fx.later(67, () -> {
            d.remove(); core.remove(); root.remove();
            Location c = L(fx, 0, 1.8, 0);
            boom(fx, c, Sheet.BOOM_VOID, 6.4);
            shockUp(fx, c, 0xF0C8FF, 4.6, 11);
            impact(fx, 0, 0, VOID, 7);
            for (int i = 0; i < 16; i++) {
                double a = i * .3927 + fx.rand(.2), sp = .14 + fx.rnd.nextDouble() * .16;
                Model s = Kit.root(fx).child(Math.cos(a) * .8, 1.2 + fx.rnd.nextDouble() * 1.4, Math.sin(a) * .8);
                s.pack("kfx/crystal", true).size(.18 + fx.rnd.nextDouble() * .16).apply(0);
                Kit.fly(fx, s, dir(fx, Math.cos(a) * sp, .22 + fx.rnd.nextDouble() * .24, Math.sin(a) * sp), 42, .3);
            }
            bits(fx, 0, 1.4, 0, Material.AMETHYST_BLOCK, 12, .2, .36, .26);
            fx.sound("minecraft:block.amethyst_block.break", 2f, .5f);
            fx.sound("minecraft:block.glass.break", 2f, .6f);
            fx.sound("minecraft:entity.generic.explode", 1.6f, 1f);
        });
    }

    static void hellChains(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr hole = ground(fx, Sheet.HOLE, 0, .03, 0, BLOOD).size(.1).apply(0), sw = ground(fx, Sheet.SWIRL, 0, .045, 0, 0xFF5A1A).size(.1).apply(0);
        circle(fx, Sheet.DEMON, 0, .06, 0, BLOOD, 6, 92, 4);
        fx.later(1, () -> { hole.size(3.4).apply(10); sw.size(3.6).apply(10); });
        tw(fx, 11, 82, 2, t -> sw.roll(-12).apply(2));
        fx.sound(1, "minecraft:entity.wither.spawn", .5f, .6f);
        fx.sound(4, "minecraft:block.portal.ambient", 1.6f, .5f);
        fx.sound(5, "minecraft:entity.ghast.scream", 1f, .5f);
        for (int i = 0; i < 8; i++) { double a = i * .785; fx.later(6 + i, () -> fire(fx, Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6, .85, 84 - fx.rnd.nextInt(6))); }
        // chains: from the ring of fire to the victim
        int n = 6, len = 5;
        Model root = Kit.root(fx);
        Model[] ch = new Model[n], hk = new Model[n];
        double[] y = {1.15};
        java.util.function.BiConsumer<Integer, Double> pose = (i, reach) -> {
            double a = i * 6.2832 / n + .3, r0 = 2.6, dx = Math.cos(a), dz = Math.sin(a), hy = y[0] * (i % 2 == 0 ? 1 : .55), full = Math.sqrt(r0 * r0 + (hy + .3) * (hy + .3)), L = full * reach, pitch = Math.toDegrees(Math.atan2(r0, hy + .3));
            ch[i].at(dx * r0, -.3, dz * r0).rot(Math.toDegrees(Math.atan2(-dx, -dz)), pitch, 0).squash(1, Math.max(.02, L / len)).apply(2);
        };
        for (int i = 0; i < n; i++) {
            ch[i] = root.child(0, -.3, 0);
            for (int k = 0; k < len; k++) ch[i].boxC("minecraft:iron_chain[axis=y]", 0, k + .5, 0, 1.1, 1, 1.1);
            ch[i].squash(1, .02).apply(0);
            int j = i, w = 20 + i * 3;
            tw(fx, w, 5, 1, t -> pose.accept(j, t));
            fx.later(w, () -> { fx.sound("minecraft:block.chain.break", 2f, .5f + j * .06f); double a = j * 6.2832 / n + .3; flash(fx, L(fx, Math.cos(a) * 2.6, .2, Math.sin(a) * 2.6), FIRE, 1.8); });
            fx.later(w + 5, () -> { fx.sound("minecraft:item.trident.hit", 1.6f, .7f); spr(fx, Sheet.FLARE, fx.rand(.3), y[0] * (j % 2 == 0 ? 1 : .55), .3, FIRE).size(1.5).apply(0).fade(1, 5, .2); d.look((float) (-fx.face() + fx.rand(50)), (float) fx.rand(20)); });
        }
        tw(fx, 42, 16, 1, t -> { y[0] = 1.15 + .9 * Kit.easeOut(t); Kit.dollAt(fx, d, fx.rand(.05), y[0] - 1.15, fx.rand(.05)); d.look((float) (-fx.face() + fx.rand(20)), -40); for (int i = 0; i < n; i++) pose.accept(i, 1.0); });
        fx.sound(44, "minecraft:entity.player.hurt_on_fire", 1.4f, .6f);
        fx.sound(48, "minecraft:block.chain.step", 2f, .5f);
        tw(fx, 62, 22, 1, t -> { double e = Kit.easeIn(t); y[0] = 2.05 - 4.2 * e; Kit.dollAt(fx, d, fx.rand(.06), y[0] - 1.15, fx.rand(.06)); for (int i = 0; i < n; i++) pose.accept(i, Math.max(.05, 1.0 - e * .5)); if ((int) (t * 22) % 4 == 0) fx.sound("minecraft:block.chain.fall", 2f, .5f); });
        fx.later(84, () -> {
            d.remove(); root.remove();
            Spr c = column(fx, 0, 0, 0xFF5A1A, 3.0, 7, 2);
            c.fade(8, 10, .4);
            boom(fx, L(fx, 0, .8, 0), Sheet.BOOM, 4.2);
            shock(fx, 0, .07, 0, BLOOD, 6, 14);
            fx.sound("minecraft:entity.generic.explode", 1.8f, .6f);
            fx.sound("minecraft:entity.wither.death", .5f, 1.4f);
            hole.fade(6, 10, .05); sw.fade(6, 10, .05);
        });
    }
}
