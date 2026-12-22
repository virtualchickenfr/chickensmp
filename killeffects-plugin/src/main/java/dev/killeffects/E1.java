package dev.killeffects;

import static dev.killeffects.Show.*;

import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Pose;
import org.bukkit.entity.Spider;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

/** v5 effects: common and uncommon. */
final class E1 {
    private E1() {}

    // ================================================================== common

    static void tombstone(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.later(3, () -> { lie(fx, d, 0, .1, 0); block(fx, 0, .1, 0, fx.groundBlock(), 25, .5); });
        fx.sound(3, "minecraft:entity.player.big_fall", 1f, .8f);
        Spr hole = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.1).apply(0);
        fx.later(8, () -> hole.size(3.6, 2.6).apply(8));
        tw(fx, 14, 16, 2, t -> Kit.dollAt(fx, d, .9, -1.3 * Kit.easeIn(t), .1));
        fx.sound(12, "minecraft:block.rooted_dirt.break", 1f, .6f);
        fx.sound(18, "minecraft:block.gravel.break", 1f, .5f);
        fx.later(31, () -> { d.remove(); hole.fade(0, 12, .7); });
        Model s = prop(fx, "gravestone", 0, -2.4, -1.0, .8);
        fx.sound(20, "minecraft:block.grindstone.use", .9f, .5f);
        tw(fx, 18, 14, 2, t -> {
            s.at(0, lerp(-2.3, 0, Kit.back(t)), -1.0).rot(fx.rand(3) * (1 - t), 0, fx.rand(4) * (1 - t)).apply(2);
            block(fx, 0, .1, -1.0, fx.groundBlock(), 10, .5);
        });
        String n = name(fx);
        fx.later(33, () -> {
            shock(fx, 0, .05, -1.0, 0xBFD8C8, 2.2, 10);
            dust(fx, 0, -1.0, 1.3, 0x9A9488);
            fx.sound("minecraft:block.bell.use", 1f, .5f);
            fx.sound("minecraft:block.stone.place", 1f, .5f);
            double sc = Math.min(.5, 4.6 / Math.max(6, n.length()));
            org.bukkit.entity.TextDisplay a = label(fx, "&#E8E2D0R.I.P", 0, .98, -.835, .6, 8), b = label(fx, "&#E8E2D0" + n, 0, .8, -.835, sc, 8);
            fx.later(68, () -> { a.remove(); b.remove(); });
        });
        for (int i = 0; i < 9; i++) fx.later(20 + i * 7, () -> puff(fx, L(fx, fx.rand(1.6), .15, -.6 + fx.rand(1)), 0x8FA89C, .9));
        fx.later(38, () -> {
            Spr soul = glow(fx, L(fx, 0, .8, -.6), SOUL, 1.1, 6), star = spr(fx, Sheet.FLARE, 0, .8, -.6, SOUL).size(.1).apply(0);
            fx.sound("minecraft:particle.soul_escape", 1.4f, 1f);
            fx.later(1, () -> star.size(.8).apply(6));
            tw(fx, 4, 40, 2, t -> {
                Location l = L(fx, Math.sin(t * 9) * .35, .8 + 2.6 * t, -.6 + Math.cos(t * 9) * .2);
                soul.move(l, 2);
                star.move(l, 2);
                fx.p(Particle.SOUL, l, 1, .05, .01);
            });
            soul.fade(38, 8, .4);
            star.fade(38, 8, 1.8);
        });
        fx.later(100, () -> s.at(0, -2.4, -1.0).apply(12));
        fx.later(114, s::remove);
    }

    static void anvil(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.later(2, () -> d.look((float) -fx.face(), -75f));
        Spr shadow = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.3).alpha(.2).apply(0);
        fx.later(1, () -> shadow.size(2.2).alpha(.9).apply(17));
        Model root = Kit.root(fx), a = root.child(0, 11, 0);
        a.boxC(Material.ANVIL, 0, .5, 0, 1, 1, 1).size(1.7).apply(0);
        fx.sound(1, "minecraft:entity.arrow.shoot", .7f, .5f);
        tw(fx, 1, 17, 1, t -> a.at(0, 11 - 11 * t * t, 0).rot(t * 40, 14 * Math.sin(t * 6), 0).apply(1));
        fx.later(18, () -> {
            a.at(0, 0, 0).rot(40, 0, 0).squash(1.1, .82).apply(1);
            d.remove();
            shadow.remove();
            fx.sound("minecraft:block.anvil.land", 1.3f, .7f);
            fx.sound("minecraft:entity.generic.explode", .5f, 1.7f);
            impact(fx, 0, 0, 0xFFB35A, 4.2);
            flash(fx, L(fx, 0, .4, .4), 0xFFD9A0, 3.2);
            Kit.wave(fx, 1.3, 2.9, 6, 3, .4);
            rubble(fx, 0, .2, 0, 10, .16);
            fx.p(Particle.CRIT, L(fx, 0, .6, 0), 40, .8, .6);
        });
        fx.later(20, () -> a.squash(.96, 1.08).apply(2));
        fx.later(22, () -> a.squash(1, 1).apply(2));
        for (int i = 0; i < 3; i++) {
            double o = i * Math.PI * 2 / 3;
            Spr s = spr(fx, Sheet.FLARE, 0, 2.2, 0, GOLD).size(.01).apply(0);
            fx.later(26, () -> s.size(.7).apply(3));
            tw(fx, 26, 32, 2, t -> s.move(L(fx, Math.cos(o + t * 11) * .85, 2.15 + .12 * Math.sin(t * 20 + o), Math.sin(o + t * 11) * .85), 2).roll(15).apply(2));
            s.fade(58, 6, .2);
        }
        fx.sound(28, "minecraft:block.note_block.chime", .7f, 1.6f);
        fx.later(66, () -> { a.at(0, -1.9, 0).apply(12); block(fx, 0, .1, 0, fx.groundBlock(), 20, .6); });
        fx.later(80, root::remove);
    }

    static void bonePile(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.sound(2, "minecraft:entity.skeleton.ambient", 1.3f, .7f);
        Spr in = glow(fx, L(fx, 0, 1, .35), SOUL, 1.4, 12);
        tw(fx, 2, 16, 1, t -> {
            double j = .02 + .1 * t;
            Kit.dollAt(fx, d, fx.rand(j), 0, fx.rand(j));
            d.look((float) (-fx.face() + fx.rand(16 * t)), (float) fx.rand(12 * t));
            if ((int) (t * 16) % 3 == 0) fx.sound("minecraft:entity.skeleton.step", 1f, (float) (1.1 + t));
        });
        fx.later(18, () -> {
            d.remove();
            in.remove();
            flash(fx, L(fx, 0, 1, 0), SOUL, 3.4);
            shock(fx, 0, .05, 0, SOUL, 2.6, 11);
            puffs(fx, L(fx, 0, .9, 0), 5, .4, 0xE8E2CC, 1.0);
            fx.sound("minecraft:entity.skeleton.death", 1.2f, .8f);
            fx.sound("minecraft:block.bone_block.break", 1.3f, .7f);
            for (int i = 0; i < 15; i++) {
                Model b = fx.model(fx.rand(.25), .5 + fx.rnd.nextDouble() * 1.2, fx.rand(.25));
                b.item(Material.BONE, 0, 0, 0, .6 + fx.rnd.nextDouble() * .35);
                double a = fx.rnd.nextDouble() * 6.28, sp = .05 + fx.rnd.nextDouble() * .1;
                Kit.fly(fx, b, new Vector(Math.cos(a) * sp, .24 + fx.rnd.nextDouble() * .22, Math.sin(a) * sp), 74, .12);
            }
            bits(fx, 0, .8, 0, Material.BONE_BLOCK, 5, .07, .25, .34);
        });
        Model root = Kit.root(fx), skull = root.child(0, 1.5, 0);
        fx.later(18, () -> {
            skull.item(Material.SKELETON_SKULL, 0, 0, 0, 1.7);
            skull.apply(0);
            tw(fx, 1, 17, 1, t -> skull.at(0, Math.max(.42, 1.5 + 2.0 * hop(t) - 1.08 * t), .1).rot(t * 720, 0, 0).apply(1));
        });
        fx.later(37, () -> {
            skull.at(0, .42, .1).rot(0, -10, 0).apply(1);
            fx.sound("minecraft:block.bone_block.place", 1.2f, .8f);
            dust(fx, 0, .1, .9, 0xBDB59E);
            for (int s = -1; s <= 1; s += 2) {
                Spr e = spr(fx, Sheet.FLARE, s * .19, .5, .55, SOUL).size(.05).apply(0);
                fx.later(3, () -> e.size(.55).apply(4));
                e.fade(42, 8, .2);
            }
            fx.sound(3, "minecraft:entity.wither_skeleton.ambient", 1f, .7f);
        });
        tw(fx, 44, 24, 2, t -> skull.rot(12 * Math.sin(t * 12), -10 - 8 * Math.abs(Math.sin(t * 25)), 0).apply(2));
        fx.later(84, () -> { skull.size(.001).apply(6); puff(fx, L(fx, 0, .4, .1), 0xE8E2CC, 1.1); });
        fx.later(92, root::remove);
    }

    static void partyPopper(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model p = prop(fx, "popper", 0, -2.2, 0, 1.05);
        fx.sound(2, "minecraft:block.piston.extend", .8f, 1.4f);
        tw(fx, 2, 10, 2, t -> { p.at(0, lerp(-2.2, 0, Kit.back(t)), 0).apply(2); Kit.dollAt(fx, d, 0, 1.15 * Kit.easeOut(t), 0); });
        tw(fx, 14, 16, 2, t -> { p.rot(0, fx.rand(5 * t), fx.rand(7 * t)).squash(1 + .12 * t, 1 - .16 * t).apply(2); Kit.dollAt(fx, d, 0, 1.15 - .3 * t, 0); });
        fx.sound(14, "minecraft:entity.creeper.primed", .9f, 1.7f);
        fx.later(31, () -> {
            p.rot(0, 0, 0).squash(.86, 1.25).apply(1);
            Location m = L(fx, 0, 2.4, 0);
            flash(fx, m, PINK, 5);
            shockUp(fx, m, GOLD, 2.6, 10);
            fx.sound("minecraft:entity.firework_rocket.large_blast", 1.3f, 1f);
            fx.sound("minecraft:entity.generic.explode", .6f, 1.8f);
            int[] c = {Kit.G, Kit.B, Kit.Y, Kit.P, Kit.O, Kit.PU};
            for (int i = 0; i < 46; i++) {
                double a = fx.rnd.nextDouble() * 6.28, r = 1 + fx.rnd.nextDouble() * 2.2;
                Kit.streak(fx, m, L(fx, Math.cos(a) * r, 3.6 + fx.rnd.nextDouble() * 2.6, Math.sin(a) * r), c[i % 6], 12 + fx.rnd.nextInt(8));
            }
            Material[] k = {Material.LIME_CONCRETE, Material.LIGHT_BLUE_CONCRETE, Material.YELLOW_CONCRETE, Material.MAGENTA_CONCRETE};
            for (Material x : k) Kit.debris(fx, m, x, 7, .13, .5, .13, 56);
        });
        fx.later(33, () -> p.squash(1.06, .92).apply(2));
        fx.later(35, () -> p.squash(1, 1).apply(2));
        tw(fx, 31, 14, 1, t -> { Kit.dollAt(fx, d, 0, .9 + 6 * Kit.easeOut(t), 0); d.look((float) (t * 900), 0); });
        fx.later(45, () -> {
            Location l = d.loc().add(0, 1, 0);
            Kit.firework(fx, l, FireworkEffect.Type.BALL_LARGE, true, true, Kit.G, Kit.B, Kit.Y, Kit.P);
            Kit.firework(fx, l.clone().add(dir(fx, 1.2, .5, 0)), FireworkEffect.Type.STAR, true, false, Kit.O, Kit.M);
            Kit.firework(fx, l.clone().add(dir(fx, -1.2, .4, 0)), FireworkEffect.Type.BURST, false, true, Kit.PU, Kit.C);
            flash(fx, l, GOLD, 4);
            d.remove();
        });
        fx.sound(52, "minecraft:entity.firework_rocket.twinkle", 1.1f, 1.2f);
        fx.repeat(18, 2, i -> fx.later(33, () -> Kit.confetti(fx, L(fx, 0, 4.4, 0), 9, 2.4)));
        fx.later(82, () -> p.at(0, -2.4, 0).apply(10));
        fx.later(93, p::remove);
    }

    static void rubberDuck(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.later(3, () -> d.look((float) -fx.face(), -80f));
        Spr sh = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.4).alpha(.2).apply(0);
        fx.later(1, () -> sh.size(4).alpha(.85).apply(20));
        Model k = prop(fx, "duck", 0, 14, 0, 1.55);
        fx.sound(2, "minecraft:entity.arrow.shoot", .7f, .6f);
        tw(fx, 1, 20, 1, t -> k.at(0, 14 - 14 * t * t, 0).rot(26 * (1 - t), 0, 10 * Math.sin(t * 7)).squash(.95, 1.08).apply(1));
        java.util.function.IntConsumer squeak = i -> { fx.sound("minecraft:entity.puffer_fish.blow_out", 1.4f, 1.5f + i * .2f); fx.sound("minecraft:entity.bat.ambient", .6f, .8f + i * .15f); fx.sound("minecraft:block.slime_block.fall", 1.2f, .9f); };
        fx.later(21, () -> {
            k.at(0, 0, 0).rot(0, 0, 0).squash(1.28, .55).apply(1);
            d.remove();
            sh.remove();
            squeak.accept(0);
            shock(fx, 0, .05, 0, GOLD, 3.6, 12);
            dust(fx, 0, 0, 2.2, 0xD8CFC0);
            Kit.wave(fx, 1.6, 3.0, 6, 3, .3);
            flash(fx, L(fx, 0, .4, 1), GOLD, 3);
            for (int i = 0; i < 12; i++) {
                double a = fx.rnd.nextDouble() * 6.28, r = 1.4 + fx.rnd.nextDouble() * 1.2, s = .25 + fx.rnd.nextDouble() * .5;
                Spr b = spr(fx, Sheet.DOME, Math.cos(a) * 1.2, .5, Math.sin(a) * 1.2, 0xA8E4FF).size(.05).apply(0);
                int w = fx.rnd.nextInt(18);
                fx.later(2, () -> b.size(s).move(L(fx, Math.cos(a) * r, 1.4 + fx.rnd.nextDouble() * 2.4, Math.sin(a) * r), 40 + w).apply(8));
                fx.later(40 + w, () -> { fx.p(Particle.BUBBLE_POP, b.pos, 3, .1, .02); b.remove(); });
            }
        });
        double[] sq = {.8, 1.35, 1.16, .84, .93, 1.09, 1, 1};
        for (int i = 0; i < 4; i++) { int j = i; fx.later(23 + i * 3, () -> k.squash(sq[j * 2], sq[j * 2 + 1]).apply(3)); }
        // one happy hop towards the killer, then off to the side
        fx.later(42, () -> { k.squash(1.15, .8).apply(3); });
        fx.later(45, () -> squeak.accept(1));
        tw(fx, 45, 12, 1, t -> k.at(0, 1.7 * hop(t), .6 * t).rot(0, -14 * Math.sin(t * 6.28), 0).squash(.95, 1.08).apply(1));
        fx.later(57, () -> { k.squash(1.25, .65).apply(1); dust(fx, 0, .6, 1.5, 0xD8CFC0); squeak.accept(2); });
        fx.later(60, () -> k.squash(1, 1).apply(4));
        tw(fx, 66, 22, 1, t -> { double q = t * 3 % 1; k.at(3.6 * t, .9 * hop(q), .6).rot(70 * Math.min(1, t * 4), 0, 0).size(1.55 * (1 - .9 * Kit.easeIn(t))).apply(1); if (q < .05) squeak.accept(3); });
        fx.later(89, () -> { puff(fx, L(fx, 3.6, .4, .6), 0xFFF3C0, 1); k.remove(); });
    }

    static void toilet(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model t0 = prop(fx, "toilet", 0, -2.9, -.45, .95);
        fx.sound(3, "minecraft:block.stone.place", 1f, .6f);
        tw(fx, 2, 14, 2, t -> { t0.at(0, lerp(-2.9, 0, Kit.back(t)), -.45).apply(2); Kit.dollAt(fx, d, 0, 1.15 * Kit.easeOut(t), -.05); });
        fx.later(16, () -> dust(fx, 0, -.4, 1.4, 0xC8C8C8));
        Spr sw = ground(fx, Sheet.SWIRL, 0, 1.22, -.02, 0x37A8FF).size(.05).apply(0);
        fx.later(20, () -> sw.size(1.15).apply(6));
        tw(fx, 22, 46, 2, t -> sw.roll(-(14 + 60 * t)).apply(2));
        fx.sound(20, "minecraft:block.lever.click", 1f, .9f);
        fx.sound(22, "minecraft:item.bucket.empty", 1.4f, .6f);
        fx.sound(30, "minecraft:block.bubble_column.whirlpool_inside", 1.6f, .8f);
        fx.sound(44, "minecraft:block.bubble_column.whirlpool_inside", 1.6f, 1.1f);
        tw(fx, 24, 38, 1, t -> {
            Kit.dollAt(fx, d, .12 * Math.cos(t * 40) * (1 - t), lerp(1.15, .55, Kit.easeIn(t)), -.05 + .12 * Math.sin(t * 40) * (1 - t));
            d.look((float) (t * t * 2600), (float) (-60 * t));
            d.scale(1 - .93 * Kit.easeIn(t));
            if ((int) (t * 38) % 4 == 0) fx.p(Particle.SPLASH, L(fx, 0, 1.3, 0), 12, .4, .1);
        });
        fx.later(63, () -> {
            d.remove();
            fx.sound("minecraft:entity.generic.splash", 1.4f, .8f);
            fx.sound("minecraft:entity.player.burp", 1.4f, .7f);
            up(fx, Sheet.SPLASH, L(fx, 0, 2.1, 0), 0x5EC4FF).size(2.2).apply(0).play(0, 2);
            shockUp(fx, L(fx, 0, 1.6, .2), 0x8FDCFF, 1.6, 9);
            t0.squash(1.12, .86).apply(2);
        });
        fx.later(66, () -> t0.squash(.95, 1.07).apply(3));
        fx.later(70, () -> { t0.squash(1, 1).apply(3); sw.fade(0, 6, .3); });
        for (int i = 0; i < 5; i++) fx.later(66 + i * 3, () -> puff(fx, L(fx, fx.rand(.4), 1.6, .1), 0x9BE08A, .8));
        fx.later(90, () -> t0.at(0, -3, -.45).apply(12));
        fx.later(103, t0::remove);
    }

    static void pie(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model p = propC(fx, "pie", 1.1, 1.0, 3.1, .5);
        fx.sound(1, "minecraft:entity.snowball.throw", 1.2f, .6f);
        tw(fx, 1, 11, 1, t -> p.at(1.1 * (1 - t), lerp(1.0, 1.75, t) + .5 * hop(t), lerp(3.1, .42, t)).rot(20 * (1 - t), -90, t * 620).size(lerp(.5, .9, t)).apply(1));
        fx.later(12, () -> {
            fx.sound("minecraft:block.slime_block.break", 1.5f, .8f);
            fx.sound("minecraft:entity.generic.eat", 1.2f, .6f);
            fx.sound("minecraft:block.honey_block.fall", 1.4f, .8f);
            flash(fx, L(fx, 0, 1.65, .5), 0xFFF6DC, 2.4);
            spr(fx, Sheet.SPLASH, 0, 1.9, .55, 0xFFF1D0).size(2.8).apply(0).play(0, 1);
            Kit.burst(fx, L(fx, 0, 1.6, .4), 1.8, 22, 0xFFF1D0, 12);
            d.look((float) -fx.face(), -35f);
            Kit.debris(fx, L(fx, 0, 1.6, .4), Material.WHITE_CONCRETE_POWDER, 12, .12, .22, .16, 40);
        });
        Spr splat = fixed(fx, Sheet.SPLAT, 0, 1.62, .34, 0xFFF6E2).size(.1).alpha(0).apply(0);
        fx.later(12, () -> splat.size(1.25).alpha(1).apply(1));
        tw(fx, 13, 16, 2, t -> p.at(0, lerp(1.7, .2, Kit.easeIn(t)), .5 + .12 * t).rot(0, -90 + 100 * Kit.easeIn(t), 0).apply(2));
        // staggers, then falls over
        tw(fx, 16, 18, 2, t -> { Kit.dollAt(fx, d, .22 * Math.sin(t * 12), 0, -.35 * t); splat.move(L(fx, .22 * Math.sin(t * 12), 1.62, .34 - .35 * t), 2); d.look((float) (-fx.face() + 25 * Math.sin(t * 12)), -20); });
        fx.later(36, () -> { lie(fx, d, 0, -.55, 0); splat.remove(); fx.sound("minecraft:entity.player.big_fall", 1f, .8f); dust(fx, 0, -.6, 1.2, 0xF4EAD6); });
        for (int i = 0; i < 6; i++) {
            double a = fx.rnd.nextDouble() * 6.28, r = .5 + fx.rnd.nextDouble() * 1.3;
            Spr g = ground(fx, Sheet.SPLAT, Math.cos(a) * r, .03 + i * .003, Math.sin(a) * r, i % 3 == 0 ? 0xF2C77A : 0xFFF6E2).size(.05).alpha(0).roll(fx.rand(180)).apply(0);
            fx.later(15 + i, () -> g.size(.5 + fx.rnd.nextDouble() * .7).alpha(1).apply(2));
            g.fade(78, 10, 1);
        }
        fx.later(56, () -> { gone(fx, d, 0xFFF6E2); fx.sound("minecraft:entity.chicken.egg", 1f, .7f); });
        fx.later(74, () -> p.size(.001).apply(6));
        fx.later(82, p::remove);
    }

    static void coffin(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model root = Kit.root(fx), c = root.child(0, -2.7, -.1);
        Model base = prop(c, "kfx/coffin_base", 0, 0, 0, .92, false), lid = prop(c, "kfx/coffin_lid", 3.4, .6, 1.6, .92, false);
        fx.sound(2, "minecraft:block.wood.place", 1.2f, .5f);
        tw(fx, 2, 14, 2, t -> { c.at(0, lerp(-2.7, 0, Kit.back(t)), -.1).apply(2); Kit.dollAt(fx, d, 0, .14 * t, -.12 * t); });
        fx.later(16, () -> dust(fx, 0, 0, 1.4, 0x8A7D6E));
        tw(fx, 18, 10, 1, t -> lid.at(3.4 * (1 - Kit.easeInOut(t)), .6 * (1 - t), lerp(1.6, .42, t)).rot(0, 0, 40 * (1 - t)).apply(1));
        fx.later(28, () -> {
            lid.at(0, 0, .3).rot(0, 0, 0).apply(1);
            fx.sound("minecraft:block.wooden_door.close", 1.4f, .5f);
            fx.sound("minecraft:block.anvil.land", .4f, 1.4f);
            flash(fx, L(fx, 0, 1.4, .7), GOLD, 2.6);
            puffs(fx, L(fx, 0, 1.2, .6), 4, .7, 0x9C8E7C, .7);
            d.remove();
        });
        for (int i = 0; i < 4; i++) {
            int j = i;
            fx.later(32 + i * 4, () -> {
                Location l = L(fx, j % 2 == 0 ? -.55 : .55, j < 2 ? 1.95 : .55, .62);
                fx.sound("minecraft:block.anvil.place", .5f, 1.6f + j * .1f);
                spr(fx, Sheet.FLARE, l, GOLD).size(.8).apply(0).fade(1, 6, .3);
                fx.p(Particle.CRIT, l, 6, .05, .3);
                c.rot(0, 0, j % 2 == 0 ? 2 : -2).apply(1);
            });
        }
        fx.later(48, () -> c.rot(0, 0, 0).apply(2));
        Spr hole = ground(fx, Sheet.DARK, 0, .03, -1.1, 0).size(.1).apply(0);
        fx.later(46, () -> hole.size(3.2, 5.2).apply(10));
        tw(fx, 52, 14, 1, t -> c.rot(0, -88 * Kit.easeIn(t), 0).apply(1));
        fx.sound(64, "minecraft:entity.generic.big_fall", 1.4f, .6f);
        fx.sound(66, "minecraft:block.bell.use", 1.2f, .5f);
        fx.later(66, () -> dust(fx, 0, -1.2, 1.7, 0x8A7D6E));
        tw(fx, 70, 20, 2, t -> { c.at(0, -1.6 * Kit.easeIn(t), -.1).apply(2); block(fx, 0, .1, -1.2, fx.groundBlock(), 8, .7); });
        fx.sound(72, "minecraft:block.gravel.break", 1.2f, .5f);
        fx.later(90, () -> { hole.fade(0, 10, .6); root.remove(); });
        Spr cross = spr(fx, Sheet.HOLY, 0, 1.4, -1.1, 0xE8F2FF).size(.05).alpha(0).apply(0);
        fx.later(86, () -> cross.size(2.2).alpha(.9).apply(8));
        cross.fade(98, 14, 1.3);
    }

    static void gift(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model root = Kit.root(fx), g = root.child(0, -2.4, 0);
        Model box = prop(g, "kfx/gift_box", 0, 0, 0, 1.4, false), lid = prop(g, "kfx/gift_lid", 0, 7, 0, 1.36, false);
        tw(fx, 2, 12, 2, t -> g.at(0, lerp(-2.4, 0, Kit.back(t)), 0).apply(2));
        fx.sound(3, "minecraft:item.armor.equip_leather", 1.2f, .7f);
        tw(fx, 12, 9, 1, t -> lid.at(0, lerp(7, 2.02, Kit.easeIn(t)), 0).rot(180 * (1 - t), 0, 0).apply(1));
        fx.later(21, () -> { d.remove(); g.squash(1, 1); box.squash(1.1, .88).apply(1); fx.sound("minecraft:block.wool.place", 1.4f, .7f); shock(fx, 0, .05, 0, BLUE, 2.4, 9); });
        fx.later(24, () -> box.squash(1, 1).apply(3));
        for (int h = 0; h < 3; h++) {
            int j = h;
            tw(fx, 28 + h * 10, 8, 1, t -> { g.at(0, (.35 + .25 * j) * hop(t), 0).rot((j % 2 == 0 ? 9 : -9) * Math.sin(t * 3.14), 0, (j % 2 == 0 ? 7 : -7) * Math.sin(t * 3.14)).apply(1); });
            fx.later(36 + h * 10, () -> { box.squash(1.08 + .04 * j, .9 - .04 * j).apply(1); fx.sound("minecraft:block.note_block.basedrum", 1.2f, .8f + j * .2f); dust(fx, 0, 0, 1.3, 0xD8D0C4); });
            fx.later(38 + h * 10, () -> box.squash(1, 1).apply(2));
        }
        Model spring = root.child(0, .3, 0), head = root.child(0, .8, 0);
        fx.later(60, () -> {
            fx.sound("minecraft:entity.firework_rocket.large_blast", 1.2f, 1.1f);
            fx.sound("minecraft:block.note_block.bell", 1.2f, 1.4f);
            fx.sound("minecraft:entity.villager.celebrate", 1.2f, 1.2f);
            Spr c = column(fx, 0, 0, GOLD, 1.7, 8, 3);
            c.fade(16, 12, .6);
            flash(fx, L(fx, 0, 2.2, 0), GOLD, 5);
            Kit.firework(fx, L(fx, 0, 3.2, 0), FireworkEffect.Type.BURST, true, true, Kit.B, Kit.Y);
            for (Material m : new Material[] {Material.LIGHT_BLUE_CONCRETE, Material.YELLOW_CONCRETE, Material.MAGENTA_CONCRETE}) Kit.debris(fx, L(fx, 0, 2.2, 0), m, 8, .13, .42, .13, 50);
            spring.pack("kfx/spring", false).size(1.0).apply(0);
            head.head(0, .45, 0, .95).apply(0);
        });
        tw(fx, 60, 16, 1, t -> lid.at(2.6 * t, 2.02 + 3.4 * hop(t) - 2 * t, -1.6 * t).rot(400 * t, 260 * t, 90 * t).apply(1));
        tw(fx, 60, 40, 1, t -> {
            double q = 1 + 1.35 * (1 - Math.exp(-t * 9)) + .7 * Math.exp(-t * 5) * Math.sin(t * 34), sw = 12 * Math.sin(t * 15) * (1 - t);
            spring.squash(1, q).rot(0, 0, sw).apply(1);
            double y = .3 + 1.12 * q;
            head.at(-Math.sin(Math.toRadians(sw)) * 1.12 * q, y, 0).rot(20 * Math.sin(t * 9), 0, sw * 1.4).apply(1);
        });
        fx.sound(62, "minecraft:block.slime_block.fall", 1.2f, 1.6f);
        fx.sound(68, "minecraft:block.slime_block.fall", 1f, 1.9f);
        fx.later(102, () -> { puffs(fx, L(fx, 0, 1.3, 0), 7, .7, 0xBFE4FF, 1.4); root.remove(); fx.sound("minecraft:entity.chicken.egg", 1f, .6f); });
    }

    // ================================================================== uncommon

    static void frozen(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        circle(fx, Sheet.ARCANE, 0, .05, 0, ICE, 3.8, 50, -3);
        fx.sound(1, "minecraft:entity.player.hurt_freeze", 1.2f, .7f);
        fx.sound(3, "minecraft:block.powder_snow.place", 1.4f, .6f);
        for (int i = 0; i < 8; i++) fx.later(i, () -> puff(fx, L(fx, fx.rand(1), .3, fx.rand(1)), 0xD6F0FF, .9));
        Model root = Kit.root(fx);
        for (int i = 0; i < 7; i++) {
            double a = i * 6.283 / 7 + .3, r = 1.05 + .25 * (i % 2);
            Model s = prop(root, "relic/fx_spike", Math.cos(a) * r, -.6, Math.sin(a) * r, .01, true);
            s.rot(Math.toDegrees(-a) + 90, 0, 0);
            int w = 6 + i;
            fx.later(w, () -> { s.size(1.0 + .35 * (i7(w))).at(Math.cos(a) * r, 0, Math.sin(a) * r).apply(3); fx.sound("minecraft:block.glass.place", .8f, .7f + w * .06f); });
        }
        Model ice = root.child(0, 0, 0);
        fx.later(13, () -> {
            ice.boxC("minecraft:ice", 0, 1.08, 0, 1.25, 2.16, 1.25).boxC("minecraft:light_blue_stained_glass", 0, 1.0, 0, 1.45, 1.7, 1.02).boxC("minecraft:light_blue_stained_glass", 0, 1.1, 0, 1.0, 1.9, 1.42);
            ice.size(.2).apply(0);
            fx.later(1, () -> ice.size(1).apply(4));
            flash(fx, L(fx, 0, 1.1, .6), ICE, 3.6);
            fx.sound("minecraft:block.glass.place", 1.4f, .5f);
        });
        fx.repeat(12, 3, i -> fx.p(Particle.SNOWFLAKE, L(fx, 0, 1.6, 0), 5, .8, .01));
        for (int i = 0; i < 3; i++) {
            int j = i;
            fx.later(32 + i * 5, () -> {
                Spr c = fixed(fx, Sheet.SCRATCH, fx.rand(.2), .8 + j * .4, .74, 0xFFFFFF).size(.9 + j * .3).roll(fx.rand(180)).apply(0);
                c.fade(16 - j * 5, 1, 1);
                ice.rot(fx.rand(5), 0, fx.rand(3)).apply(1);
                fx.sound("minecraft:block.glass.hit", 1.4f, .6f + j * .2f);
                fx.sound("minecraft:entity.turtle.egg_crack", 1.4f, .7f);
            });
        }
        fx.later(48, () -> {
            d.remove();
            root.remove();
            flash(fx, L(fx, 0, 1.1, 0), ICE, 6);
            shock(fx, 0, .06, 0, ICE, 4, 12);
            shockUp(fx, L(fx, 0, 1.1, 0), 0xD8F4FF, 2.6, 9);
            fx.sound("minecraft:block.glass.break", 1.6f, .7f);
            fx.sound("minecraft:entity.player.hurt_freeze", 1.2f, 1.4f);
            bits(fx, 0, 1.1, 0, Material.PACKED_ICE, 14, .17, .3, .34);
            bits(fx, 0, 1.3, 0, Material.BLUE_ICE, 8, .14, .34, .26);
            bits(fx, 0, 1.0, 0, Material.ICE, 10, .2, .22, .3);
            puffs(fx, L(fx, 0, .8, 0), 7, .8, 0xE2F5FF, 1.2);
            fx.p(Particle.SNOWFLAKE, L(fx, 0, 1.2, 0), 60, .6, .18);
        });
    }
    private static double i7(int w) { return (w * 5 % 7) / 6.0; }

    static void tnt(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model root = Kit.root(fx);
        double[][] at = {{-.95, .15}, {.95, .2}, {0, -.9}, {0, 0}};
        Model[] b = new Model[4];
        for (int i = 0; i < 4; i++) {
            Model m = b[i] = root.child(at[i][0], 9 + i * 2, at[i][1]);
            m.boxC(Material.TNT, 0, .5, 0, 1, 1, 1).size(.92).apply(0);
            int j = i, land = 9 + i * 2;
            double y = i == 3 ? 1.86 : 0;
            tw(fx, 1 + i * 2, 8, 1, t -> m.at(at[j][0], lerp(9 + j * 2, y, t * t), at[j][1]).rot(fx.rand(1), 0, 0).apply(1));
            fx.later(land, () -> { m.squash(1.15, .8).apply(1); fx.sound("minecraft:block.grass.place", 1.2f, .7f + j * .1f); if (j < 3) dust(fx, at[j][0], at[j][1], .8, 0xB8AEA2); });
            fx.later(land + 2, () -> m.squash(1, 1).apply(2));
        }
        fx.sound(16, "minecraft:entity.tnt.primed", 1.6f, 1f);
        tw(fx, 18, 26, 2, t -> {
            for (int i = 0; i < 4; i++) {
                Location l = L(fx, at[i][0], (i == 3 ? 2.9 : 1.0), at[i][1]);
                spr(fx, Sheet.FLARE, l, FIRE).size(.7 + fx.rnd.nextDouble() * .4).roll(fx.rand(90)).apply(0).fade(1, 2, .5);
                fx.p(Particle.SMOKE, l, 2, .03, .02);
                b[i].size(.92 + .14 * Math.max(0, Math.sin(t * 40)) * t).apply(2);
            }
        });
        fx.later(45, () -> {
            root.remove();
            Location c = L(fx, 0, 1.1, 0);
            boom(fx, c, Sheet.BOOM, 5.4);
            impact(fx, 0, 0, FIRE, 6);
            Kit.wave(fx, 1.2, 4.2, 9, 5, .6);
            rubble(fx, 0, .4, 0, 22, .26);
            fx.sound("minecraft:entity.generic.explode", 1.8f, .8f);
            fx.sound("minecraft:entity.lightning_bolt.impact", 1.2f, .6f);
            for (int i = 0; i < 4; i++) fire(fx, fx.rand(2), 0, fx.rand(2), .7 + fx.rnd.nextDouble() * .5, 46);
        });
        // blasting off
        double vx = fx.rnd.nextBoolean() ? 1 : -1;
        tw(fx, 45, 26, 1, t -> {
            Kit.dollAt(fx, d, vx * 9 * t, 11 * t - 2.5 * t * t, -11 * t);
            d.look((float) (t * 1400), (float) (Math.sin(t * 30) * 60));
            d.scale(1 - .55 * t);
            if ((int) (t * 26) % 2 == 0) puff(fx, d.loc().add(0, .8, 0), 0x6A6460, .7);
        });
        fx.later(71, () -> { Location l = d.loc(); d.remove(); Spr s = spr(fx, Sheet.FLARE, l, 0xFFFFFF).size(.1).apply(0); fx.later(1, () -> s.size(3.4).roll(45).apply(4)); s.fade(6, 7, .1); fx.sound("minecraft:block.amethyst_block.chime", 1.6f, 1.8f); });
    }

    static void groundSlam(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr sw = ground(fx, Sheet.SWIRL, 0, .06, 0, 0xCFF4FF).size(.1).alpha(0).apply(0);
        fx.later(1, () -> sw.size(4.6).alpha(.9).apply(6));
        tw(fx, 2, 26, 2, t -> sw.roll(-38).apply(2));
        fx.sound(1, "minecraft:entity.breeze.inhale", 1.6f, .8f);
        fx.sound(6, "minecraft:entity.breeze.wind_burst", 1.2f, .7f);
        for (int i = 0; i < 3; i++) {
            Spr h = ground(fx, Sheet.HALO, 0, .3, 0, 0xCFF4FF).size(2.6 - i * .4).alpha(.8).apply(0);
            fx.later(4 + i * 6, () -> h.move(L(fx, 0, 4.4, 0), 16).size(1.2).alpha(0).apply(16));
            fx.later(22 + i * 6, h::remove);
        }
        tw(fx, 4, 18, 1, t -> { Kit.dollAt(fx, d, 0, 4 * Kit.easeOut(t), 0); d.look((float) (-fx.face() + 420 * t), (float) (-40 * t)); });
        fx.later(22, () -> { sw.fade(0, 6, .4); d.pose(Pose.SWIMMING); d.look((float) -fx.face(), 90); flash(fx, d.loc().add(0, .6, 0), 0xE8FBFF, 2.6); fx.sound("minecraft:item.mace.smash_air", 1.4f, .7f); });
        tw(fx, 26, 4, 1, t -> { Kit.dollAt(fx, d, 0, 4 - 4 * t * t, 0); for (int i = 0; i < 4; i++) Kit.streak(fx, d.loc().add(fx.rand(.4), 2, fx.rand(.4)), d.loc(), 0xDDF7FF, 6); });
        fx.later(30, () -> {
            impact(fx, 0, 0, 0x9FE8FF, 7);
            shock(fx, 0, .3, 0, 0xFFFFFF, 5.5, 14);
            flash(fx, L(fx, 0, .5, 0), 0xDFF8FF, 5.5);
            Kit.wave(fx, 1.0, 4.4, 9, 5, .75);
            rubble(fx, 0, .3, 0, 20, .22);
            fx.sound("minecraft:item.mace.smash_ground_heavy", 1.8f, .7f);
            fx.sound("minecraft:entity.generic.explode", 1f, .8f);
            Kit.dollAt(fx, d, 0, -.35, 0);
        });
        fx.later(56, () -> gone(fx, d, 0xD8E8EE));
    }

    static void bearTrap(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Model root = Kit.root(fx), t0 = root.child(0, -.9, 0);
        prop(t0, "kfx/trap_base", 0, 0, 0, .95, false);
        Model a = prop(t0, "kfx/trap_jaw", 0, .12, 0, .95, false), b = prop(t0, "kfx/trap_jaw", 0, .12, 0, .95, false);
        a.rot(0, 84, 0).apply(0);
        b.rot(0, -84, 0).apply(0);
        fx.sound(2, "minecraft:block.chain.place", 1.4f, .6f);
        tw(fx, 2, 8, 2, t -> { t0.at(0, lerp(-.9, 0, Kit.back(t)), 0).apply(2); Kit.dollAt(fx, d, 0, .22 * t, 0); });
        fx.sound(14, "minecraft:block.stone_pressure_plate.click_on", 1.4f, .8f);
        fx.later(14, () -> spr(fx, Sheet.FLARE, 0, .5, .3, BLOOD).size(1.1).apply(0).fade(2, 5, .2));
        fx.later(20, () -> { a.rot(0, 9, 0).apply(2); b.rot(0, -9, 0).apply(2); });
        fx.later(22, () -> {
            fx.sound("minecraft:block.anvil.land", 1.2f, 1.2f);
            fx.sound("minecraft:entity.evoker_fangs.attack", 1.6f, .7f);
            fx.sound("minecraft:entity.player.hurt", 1.2f, .6f);
            slash(fx, 0, 1.0, .5, BLOOD, 2.8, 0, 0, 20);
            slash(fx, 0, 1.0, .5, BLOOD, 2.8, 0, 0, 200);
            flash(fx, L(fx, 0, .9, .5), 0xFFC9A0, 3.4);
            shock(fx, 0, .06, 0, BLOOD, 3.2, 10);
            dust(fx, 0, 0, 1.7, 0xB8AEA2);
            fx.p(Particle.CRIT, L(fx, 0, 1, 0), 40, .5, .6);
        });
        tw(fx, 23, 14, 1, t -> { t0.rot(fx.rand(5 * (1 - t)), fx.rand(3 * (1 - t)), 0).apply(1); d.look((float) (-fx.face() + fx.rand(30 * (1 - t))), (float) (-25 * t)); });
        Model[] ch = new Model[4];
        for (int i = 0; i < 4; i++) {
            double an = Math.PI / 4 + i * Math.PI / 2;
            Model c = ch[i] = root.child(Math.cos(an) * 1.5, 0, Math.sin(an) * 1.5);
            for (int k = 0; k < 3; k++) c.boxC("minecraft:iron_chain[axis=y]", 0, -.5 - k, 0, 1, 1, 1);
            c.rot(Math.toDegrees(-an) + 90, 0, 0).size(.8).apply(0);
        }
        fx.sound(40, "minecraft:block.chain.break", 1.4f, .6f);
        Spr hole = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.1).apply(0);
        fx.later(38, () -> hole.size(4.4).apply(8));
        tw(fx, 44, 24, 1, t -> {
            double y = -2.6 * Kit.easeIn(t);
            t0.at(0, y, 0).rot(fx.rand(3), 0, fx.rand(3)).apply(1);
            Kit.dollAt(fx, d, 0, .22 + y, 0);
            if ((int) (t * 24) % 5 == 0) { fx.sound("minecraft:block.chain.step", 1.4f, .5f); block(fx, 0, .1, 0, fx.groundBlock(), 14, .8); }
        });
        fx.later(68, () -> { d.remove(); root.remove(); hole.fade(0, 9, .4); fx.sound("minecraft:block.rooted_dirt.place", 1.4f, .5f); dust(fx, 0, 0, 1.4, 0x9A8C7C); });
    }

    static void cannon(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        double side = fx.rnd.nextBoolean() ? 1 : -1;
        Model c = prop(fx, "cannon", -side * .3, -2.4, 0, 1.0);
        c.rot(90 * side, 0, 0).apply(0);
        fx.sound(2, "minecraft:entity.minecart.riding", .8f, .6f);
        tw(fx, 2, 12, 2, t -> { c.at(-side * .3, lerp(-2.4, 0, Kit.back(t)), 0).apply(2); Kit.dollAt(fx, d, side * lerp(0, .95, t), lerp(0, .72, t) + .9 * hop(t), 0); d.pose(Pose.SWIMMING); d.look((float) (-fx.face() - 90 * side), -30); d.scale(1 - .3 * t); });
        // aims up
        tw(fx, 15, 10, 2, t -> { c.rot(90 * side, -32 * Kit.easeInOut(t), 0).apply(2); Kit.dollAt(fx, d, side * lerp(.95, .92, t), lerp(.72, 1.3, t), 0); });
        fx.sound(15, "minecraft:block.piston.extend", .9f, .6f);
        Location fuse = L(fx, -side * 1.75, 1.0, 0);
        fx.sound(24, "minecraft:entity.creeper.primed", 1.4f, 1.1f);
        tw(fx, 24, 16, 2, t -> { spr(fx, Sheet.FLARE, fuse, FIRE).size(.8 + .4 * fx.rnd.nextDouble()).roll(fx.rand(90)).apply(0).fade(1, 2, .4); fx.p(Particle.LAVA, fuse, 1, 0, 0); c.squash(1 + .06 * t, 1 + .06 * t).apply(2); });
        fx.later(41, () -> {
            Location m = L(fx, side * 1.7, 2.3, 0);
            boom(fx, m, Sheet.BOOM, 3.2);
            shockUp(fx, m, 0xFFE0A8, 2.6, 9);
            fx.sound("minecraft:entity.generic.explode", 1.8f, .9f);
            fx.sound("minecraft:entity.firework_rocket.launch", 1.4f, .6f);
            c.squash(1, 1).at(-side * 1.25, 0, 0).rot(90 * side, -44, 0).apply(2);
            dust(fx, -side * .4, 0, 1.8, 0xB8AEA2);
        });
        tw(fx, 45, 10, 2, t -> c.at(-side * lerp(1.25, .5, t), 0, 0).rot(90 * side, lerp(-44, -20, Kit.easeInOut(t)), 0).apply(2));
        tw(fx, 41, 24, 1, t -> {
            Kit.dollAt(fx, d, side * (1.7 + 15 * t), 2.3 + 11 * t - 9 * t * t, -3 * t);
            d.look((float) (t * 1500), (float) (t * 700 % 180 - 90));
            if ((int) (t * 24) % 2 == 0) puff(fx, d.loc().add(0, .4, 0), 0xE6E0D6, .7);
        });
        fx.later(65, () -> { Location l = d.loc().add(0, .5, 0); d.remove(); flash(fx, l, GOLD, 3); puffs(fx, l, 4, .4, 0xE6E0D6, 1); fx.sound("minecraft:block.amethyst_block.chime", 1.4f, 1.6f); });
        fx.later(76, () -> c.at(-side * .5, -2.6, 0).apply(12));
        fx.later(89, c::remove);
    }

    static void arrowRain(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        circle(fx, Sheet.RETICLE, 0, .05, 0, BLOOD, 5, 40, 4);
        fx.sound(1, "minecraft:item.crossbow.loading_middle", 1.4f, .7f);
        fx.sound(8, "minecraft:event.raid.horn", 2.5f, 1.3f);
        fx.later(3, () -> d.look((float) -fx.face(), -70f));
        Model root = Kit.root(fx);
        fx.sound(12, "minecraft:item.crossbow.shoot", 1.4f, .6f);
        for (int i = 0; i < 34; i++) {
            double a = fx.rnd.nextDouble() * 6.283, r = i < 8 ? .28 * fx.rnd.nextDouble() : .7 + fx.rnd.nextDouble() * 1.8, x = Math.cos(a) * r, z = Math.sin(a) * r, y = i < 8 ? .75 + fx.rnd.nextDouble() * .9 : .42;
            int w = 14 + fx.rnd.nextInt(22);
            boolean in = i < 8;
            fx.later(w, () -> {
                Model m = root.child(x - 2.2, 12, z - 1);
                m.item(Material.ARROW, 0, 0, 0, 1.15);
                double yaw = 25 + fx.rand(25);
                m.rot(yaw, 0, -135 + 12).apply(0);
                tw(fx, 1, 5, 1, t -> m.at(x - 2.2 * (1 - t), lerp(12, y, t), z - 1 * (1 - t)).apply(1));
                fx.later(6, () -> {
                    fx.sound("minecraft:entity.arrow.hit", .9f, .8f + fx.rnd.nextFloat() * .4f);
                    if (in) { d.look((float) (-fx.face() + fx.rand(25)), (float) fx.rand(25)); fx.p(Particle.CRIT, L(fx, x, y, z), 5, .1, .2); }
                    else { block(fx, x, .1, z, fx.groundBlock(), 5, .1); Spr s = ground(fx, Sheet.HALO, x, .06, z, 0xFFD9B0).size(.1).apply(0); fx.later(1, () -> s.size(.9).alpha(0).apply(6)); fx.later(8, s::remove); }
                });
                fx.later(8, () -> m.rot(yaw, 0, -135 + 17).apply(1));
                fx.later(10, () -> m.rot(yaw, 0, -135 + 12).apply(2));
            });
        }
        fx.later(46, () -> { lie(fx, d, 0, 0, 0); fx.sound("minecraft:entity.player.big_fall", 1.2f, .7f); dust(fx, 0, 0, 1.6, 0xB8AEA2); });
        fx.later(64, () -> { gone(fx, d, 0xC9BFB2); root.size(1); });
        fx.later(78, () -> { for (Model k : root.kids) k.size(.001).apply(6); });
        fx.later(86, root::remove);
    }

    static void spider(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr web = fixed(fx, Sheet.WEB, 0, 1.9, -.75, 0xF2F4F8).size(.1).alpha(0).apply(0);
        fx.later(1, () -> web.size(5).alpha(.95).apply(5));
        fx.sound(1, "minecraft:entity.spider.ambient", 1.6f, .6f);
        Spider s = Kit.mob(fx, Spider.class, L(fx, 0, 11, .1), 1.5);
        Model line = Kit.root(fx);
        line.boxC(Material.WHITE_CONCRETE, 0, 6, 0, .035, 12, .035);
        line.at(0, 11, .1).apply(0);
        float yaw = (float) -fx.face();
        tw(fx, 2, 18, 1, t -> { double y = lerp(11, 2.5, Kit.easeOut(t)); Location l = L(fx, 0, y, .1); l.setYaw(yaw); Kit.move(s, l); line.at(0, y + .6, .1).apply(1); });
        fx.sound(14, "minecraft:entity.spider.step", 1.4f, .6f);
        fx.later(12, () -> d.look(yaw, -75));
        // wraps the victim: layer after layer of silk
        Model co = Kit.root(fx);
        fx.sound(22, "minecraft:block.cobweb.place", 1.6f, .7f);
        for (int i = 0; i < 9; i++) {
            int j = i;
            fx.later(22 + i * 2, () -> {
                Model b = co.child(0, .22 + j * .21, 0);
                double r = .56 + .3 * Math.sin((j + 1) / 10.0 * 3.14);
                b.boxC(Material.WHITE_WOOL, 0, 0, 0, r, .3, r * .72).boxC(Material.WHITE_CONCRETE_POWDER, 0, .01, 0, r * .72, .3, r).boxC(Material.WHITE_WOOL, 0, -.02, 0, r * .9, .26, r * .9);
                b.rot(j * 22.5, 0, fx.rand(5)).size(.2).apply(0);
                fx.later(1, () -> b.size(1.12).apply(2));
                Location l = L(fx, 0, 2.5, .1);
                l.setYaw(yaw + j * 40);
                Kit.move(s, l);
                fx.sound("minecraft:block.cobweb.step", 1.2f, .8f + j * .05f);
                Kit.streak(fx, L(fx, 0, 2.3, .1), L(fx, Math.cos(j) * .4, .22 + j * .21, Math.sin(j) * .4), 0xFFFFFF, 6);
            });
        }
        fx.later(41, d::remove);
        tw(fx, 46, 30, 1, t -> {
            double y = 11 * Kit.easeIn(t), sway = .15 * Math.sin(t * 20);
            co.at(sway, y, 0).apply(1);
            line.at(sway, 2.6 + y, .1).apply(1);
            Location l = L(fx, sway, 2.5 + y, .1);
            l.setYaw(yaw);
            Kit.move(s, l);
        });
        fx.sound(46, "minecraft:entity.spider.hurt", 1.2f, .5f);
        fx.later(56, () -> web.fade(0, 14, 1.1));
        fx.later(77, () -> { co.remove(); line.remove(); s.remove(); });
    }

    static void bees(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Bee[] b = new Bee[7];
        for (int i = 0; i < 7; i++) { b[i] = Kit.mob(fx, Bee.class, L(fx, Math.cos(i * .9) * 7, 4, Math.sin(i * .9) * 7), 1.25); b[i].setAnger(100); }
        fx.sound(1, "minecraft:entity.bee.loop_aggressive", 1.8f, 1f);
        fx.sound(6, "minecraft:entity.bee.loop_aggressive", 1.6f, 1.3f);
        double[] h = {0};
        tw(fx, 1, 84, 1, t -> {
            double k = Math.min(1, t * 5), lift = Kit.easeIn(Math.max(0, (t - .42) / .58)) * 9;
            h[0] = lift;
            for (int i = 0; i < 7; i++) {
                double a = i * 6.283 / 7 + t * (t < .42 ? 26 : 13), r = lerp(7, t < .42 ? 1.5 - .35 * Math.sin(t * 60 + i * 2)   : 1.0, k), y = (t < .42 ? 1.1 + .6 * Math.sin(t * 30 + i) : 1.55 + .12 * Math.sin(t * 60 + i)) + lift;
                Location l = L(fx, Math.cos(a) * r, y, Math.sin(a) * r);
                l.setYaw((float) (Math.toDegrees(-a) - fx.face() + (t < .42 ? 0 : 90)));
                Kit.move(b[i], l);
            }
            if (t < .42) { d.look((float) (-fx.face() + fx.rand(30)), (float) fx.rand(20)); Kit.dollAt(fx, d, fx.rand(.05), 0, fx.rand(.05)); if ((int) (t * 84) % 5 == 0) { fx.sound("minecraft:entity.bee.sting", 1f, 1f + (float) t); spr(fx, Sheet.FLARE, fx.rand(.4), .5 + fx.rnd.nextDouble() * 1.3, .4, GOLD).size(.9).apply(0).fade(1, 5, .2); } }
            else { Kit.dollAt(fx, d, 0, lift, 0); if ((int) (t * 84) % 3 == 0) fx.p(Particle.FALLING_HONEY, d.loc().add(0, .4, 0), 3, .3, 0); }
        });
        fx.later(36, () -> { d.pose(Pose.SWIMMING); fx.sound("minecraft:entity.bee.loop", 1.8f, .8f); shock(fx, 0, .05, 0, GOLD, 2.4, 10); });
        for (int i = 0; i < 8; i++) { double a = i * .785; Material m = new Material[] {Material.POPPY, Material.DANDELION, Material.BLUE_ORCHID, Material.OXEYE_DAISY}[i % 4]; fx.later(4 + i, () -> { Model f = Kit.root(fx).child(Math.cos(a) * 1.7, 0, Math.sin(a) * 1.7); f.boxC(m, 0, .5, 0, 1, 1, 1).size(.05).apply(0); fx.later(1, () -> f.size(.95).apply(5)); fx.later(74, () -> f.size(.001).apply(5)); fx.later(80, f::remove); }); }
        fx.later(85, () -> { Location l = d.loc().add(0, .8, 0); d.remove(); for (Bee x : b) x.remove(); flash(fx, l, GOLD, 4); Kit.burst(fx, l, 2.4, 26, GOLD, 12); fx.sound("minecraft:block.beehive.exit", 1.6f, .8f); });
    }

    static void uppercut(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr hole = ground(fx, Sheet.DARK, 0, .03, 0, 0).size(.1).apply(0), rim = ground(fx, Sheet.HALO, 0, .05, 0, BLOOD).size(.1).apply(0);
        fx.later(1, () -> { hole.size(2.7).apply(5); rim.size(2.5).apply(5); });
        fx.sound(1, "minecraft:block.iron_trapdoor.open", 1.4f, .7f);
        fx.sound(6, "minecraft:block.tripwire.click_on", 1.4f, .8f);
        Model root = Kit.root(fx), sp = root.child(0, -3.4, 0), g = root.child(0, -2.4, 0);
        sp.pack("kfx/spring", false).size(1.15).apply(0);
        g.pack("kfx/glove", false).size(.95).rot(180, 0, 0).apply(0);
        tw(fx, 8, 8, 1, t -> { sp.squash(1, 1 - .5 * t).apply(1); g.at(0, -2.4 - .35 * t + fx.rand(.03), 0).apply(1); Kit.dollAt(fx, d, fx.rand(.03), 0, fx.rand(.03)); });
        tw(fx, 16, 4, 1, t -> { double y = lerp(-2.7, 1.25, Kit.easeOut(t)); g.at(0, y, 0).squash(.93, 1.12).apply(1); sp.at(0, -3.4, 0).squash(1, (y + 3.5) / 1.29).apply(1); });
        fx.later(17, () -> {
            Location l = L(fx, 0, 1.4, .5);
            fx.sound("minecraft:entity.player.attack.knockback", 1.8f, .6f);
            fx.sound("minecraft:entity.generic.explode", 1f, 1.6f);
            fx.sound("minecraft:block.slime_block.fall", 1.4f, .6f);
            flash(fx, l, 0xFFF0C0, 5);
            Spr s = spr(fx, Sheet.SPEED, l, 0xFFF3D0).size(1.6).apply(0);
            fx.later(1, () -> s.size(6).alpha(0).apply(8));
            fx.later(10, s::remove);
            shock(fx, 0, .06, 0, BLOOD, 3.2, 10);
            dust(fx, 0, 0, 1.8, 0xB8AEA2);
        });
        fx.later(20, () -> g.squash(1.1, .9).apply(2));
        fx.later(23, () -> g.squash(1, 1).apply(2));
        tw(fx, 17, 22, 1, t -> { Kit.dollAt(fx, d, 0, 1.4 + 13 * Kit.easeOut(t), 0); d.look((float) (t * 1100), (float) (Math.sin(t * 20) * 70)); d.scale(1 - .4 * t); if ((int) (t * 22) % 2 == 0) puff(fx, d.loc(), 0xF2EDE4, .7); });
        fx.later(39, () -> { Location l = d.loc(); d.remove(); Spr s = spr(fx, Sheet.FLARE, l, GOLD).size(.1).apply(0); fx.later(1, () -> s.size(3.6).roll(45).apply(4)); s.fade(6, 7, .1); fx.sound("minecraft:block.amethyst_block.chime", 1.6f, 1.7f); });
        tw(fx, 24, 30, 1, t -> { double y = 1.25 + .4 * Math.exp(-t * 4) * Math.sin(t * 34), r = 9 * Math.exp(-t * 3) * Math.sin(t * 24); g.at(0, y, 0).rot(180, 0, r).apply(1); sp.squash(1, (y + 3.5) / 1.29).rot(0, 0, r * .3).apply(1); });
        tw(fx, 58, 10, 1, t -> { double y = lerp(1.25, -2.6, Kit.easeIn(t)); g.at(0, y, 0).apply(1); sp.squash(1, Math.max(.2, (y + 3.5) / 1.29)).apply(1); });
        fx.later(69, () -> { root.remove(); hole.fade(0, 6, .1); rim.fade(0, 6, .1); fx.sound("minecraft:block.iron_trapdoor.close", 1.4f, .7f); });
    }

    static void bubble(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr b = spr(fx, Sheet.DOME, 0, 1, 0, 0x8FE0FF).size(.2).alpha(.4).apply(0), in = spr(fx, Sheet.DOME, 0, 1, 0, 0xF7A8FF).size(.2).alpha(.3).apply(0);
        fx.sound(1, "minecraft:block.bubble_column.upwards_inside", 1.6f, 1.2f);
        fx.later(1, () -> { b.size(3.1).alpha(1).apply(8); in.size(2.8).alpha(.6).apply(8); });
        fx.sound(9, "minecraft:entity.puffer_fish.blow_up", 1.2f, 1.4f);
        fx.later(8, () -> shock(fx, 0, .05, 0, 0x8FE0FF, 2.6, 10));
        double[] y = {0};
        tw(fx, 10, 60, 2, t -> {
            y[0] = 3.3 * Kit.easeInOut(t);
            double x = .35 * Math.sin(t * 9), w = 1 + .07 * Math.sin(t * 36);
            b.size(3.1 * w, 3.1 / w).move(L(fx, x, 1 + y[0], 0), 2).apply(2);
            in.size(2.8 / w, 2.8 * w).roll(9).move(L(fx, x, 1 + y[0], 0), 2).apply(2);
            Kit.dollAt(fx, d, x, y[0] + .1, 0);
            d.look((float) (-fx.face() + 420 * t), (float) (30 * Math.sin(t * 14)));
            if ((int) (t * 30) % 3 == 0) { Spr s = spr(fx, Sheet.DOME, x + fx.rand(1.2), .2 + y[0], fx.rand(1.2), 0xBFF0FF).size(.1).apply(0); double q = .2 + fx.rnd.nextDouble() * .35; fx.later(1, () -> s.size(q).move(s.pos.clone().add(fx.rand(.6), 1.6, fx.rand(.6)), 24).apply(6)); fx.later(24, s::remove); }
        });
        for (int i = 0; i < 4; i++) fx.sound(14 + i * 13, "minecraft:block.bubble_column.bubble_pop", 1.4f, .7f + i * .15f);
        fx.later(72, () -> {
            Location l = d.loc().add(0, 1, 0);
            d.remove(); b.remove(); in.remove();
            fx.sound("minecraft:block.bubble_column.bubble_pop", 2f, .5f);
            fx.sound("minecraft:entity.generic.splash", 1.4f, 1.2f);
            spr(fx, Sheet.SPLASH, l, 0x9FE6FF).size(4).apply(0).play(0, 1);
            shockUp(fx, l, 0xC8F2FF, 2.6, 9);
            flash(fx, l, 0xBFEFFF, 4);
            Kit.burst(fx, l, 2.6, 24, 0xBFF0FF, 11);
            fx.p(Particle.BUBBLE_POP, l, 40, 1, .05);
            fx.p(Particle.SPLASH, l, 60, .8, .3);
        });
    }
}
