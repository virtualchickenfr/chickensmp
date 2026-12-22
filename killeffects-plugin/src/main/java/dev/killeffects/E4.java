package dev.killeffects;

import static dev.killeffects.Show.*;

import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Pose;

/** v5 effects: EZ and the exclusive BANNED. */
final class E4 {
    private E4() {}

    static void ez(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        Spr sh = ground(fx, Sheet.DARK, 0, .03, -1.6, 0).size(.6, .4).alpha(.2).apply(0);
        fx.later(1, () -> sh.size(5.4, 2.4).alpha(.9).apply(12));
        fx.sound(1, "minecraft:entity.firework_rocket.launch", 1.4f, .5f);
        fx.sound(4, "minecraft:block.note_block.pling", 1.6f, .6f);
        fx.sound(8, "minecraft:block.note_block.pling", 1.6f, .9f);
        fx.later(4, () -> d.look((float) -fx.face(), -55));
        Model w = prop(fx, "word_ez", 0, 11, -1.6, 1.7);
        tw(fx, 2, 12, 1, t -> w.at(0, 11 - 11 * t * t, -1.6).rot(0, 0, 9 * (1 - t)).squash(.95, 1.08).apply(1));
        fx.later(14, () -> {
            w.squash(1.12, .8).rot(0, 0, 0).apply(1);
            sh.remove();
            impact(fx, 0, -1.6, 0xFFB81A, 6);
            flash(fx, L(fx, 0, 1.2, -.9), GOLD, 7);
            shockUp(fx, L(fx, 0, 1.6, -1.4), GOLD, 4, 10);
            Kit.wave(fx, 1.2, 4.2, 9, 4, .5);
            rubble(fx, 0, .3, -1.6, 14, .2);
            fx.sound("minecraft:item.mace.smash_ground_heavy", 2f, .8f);
            fx.sound("minecraft:entity.generic.explode", 1.2f, 1.1f);
            fx.sound("minecraft:block.anvil.land", 1f, 1.3f);
        });
        fx.later(16, () -> w.squash(.97, 1.07).apply(2));
        fx.later(18, () -> w.squash(1, 1).apply(3));
        // the crowd laughs, the victim gets smaller and smaller
        fx.sound(22, "minecraft:entity.villager.no", 1.8f, 1.4f);
        fx.sound(28, "minecraft:entity.goat.screaming.ambient", 1.2f, 1.6f);
        fx.sound(36, "minecraft:entity.villager.no", 1.8f, 1.7f);
        tw(fx, 22, 34, 1, t -> w.rot(0, 0, 6 * Math.sin(t * 25)).at(0, .22 * Math.abs(Math.sin(t * 25)), -1.6).apply(1));
        for (int i = 0; i < 12; i++) fx.later(20 + i * 3, () -> { Spr s = spr(fx, Sheet.FLARE, fx.rand(2.6), .4 + fx.rnd.nextDouble() * 3.2, -1.2, 0xFFF3B0).size(.05).apply(0); fx.later(1, () -> s.size(1.1).roll(40).apply(4)); s.fade(6, 5, .1); });
        tw(fx, 22, 22, 1, t -> { d.scale(1 - .7 * t); d.look((float) (-fx.face() + Math.sin(t * 24) * 35), 35); Kit.dollAt(fx, d, 0, 0, .3 * t); });
        // flicked away
        fx.later(47, () -> { fx.sound("minecraft:entity.player.attack.knockback", 1.8f, 1.3f); slash(fx, 0, .5, .5, GOLD, 1.8, 0, 0, 40); flash(fx, L(fx, 0, .4, .4), GOLD, 1.8); });
        tw(fx, 47, 14, 1, t -> { Kit.dollAt(fx, d, -6 * t, 4 * t - 1.2 * t * t, -4 * t); d.look((float) (t * 1500), 0); puff(fx, d.loc().add(0, .2, 0), WHITE, .35); });
        fx.later(61, () -> { Location l = d.loc(); d.remove(); Spr s = spr(fx, Sheet.FLARE, l, GOLD).size(.1).apply(0); fx.later(1, () -> s.size(2.6).roll(45).apply(4)); s.fade(6, 6, .1); fx.sound("minecraft:block.amethyst_block.chime", 1.6f, 1.8f); });
        fx.later(64, () -> w.at(0, 0, -1.6).rot(0, 0, 0).squash(1.14, .84).apply(4));
        fx.later(69, () -> {
            Location c = L(fx, 0, 1.8, -1.4);
            w.remove();
            flash(fx, c, GOLD, 8);
            shockUp(fx, c, 0xFFE680, 4.4, 10);
            for (int s = -1; s <= 1; s++) Kit.firework(fx, c.clone().add(dir(fx, s * 1.6, .3 - Math.abs(s) * .5, 0)), s == 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR, true, true, Kit.Y, Kit.O);
            bits(fx, -1.2, 1.4, -1.6, Material.GOLD_BLOCK, 10, .14, .36, .3);
            bits(fx, 1.2, 1.4, -1.6, Material.ORANGE_CONCRETE, 10, .14, .36, .3);
            fx.sound("minecraft:entity.firework_rocket.large_blast", 2f, 1f);
            fx.sound("minecraft:entity.firework_rocket.twinkle", 1.6f, 1.2f);
        });
    }

    static void banned(Fx fx) {
        Doll d = Kit.doll(fx);
        hurt(fx);
        fx.sound(1, "minecraft:block.beacon.activate", 2f, .5f);
        fx.sound(1, "minecraft:entity.elder_guardian.curse", 1.2f, .7f);
        fx.sound(3, "minecraft:event.raid.horn", 2.5f, .6f);
        Spr b = column(fx, 0, -1.3, BLOOD, 4.2, 9, 12), in = column(fx, 0, -1.2, 0xFFD0C0, 1.2, 9, 12);
        circle(fx, Sheet.DEMON, 0, .05, 0, BLOOD, 6.4, 70, 4);
        circle(fx, Sheet.RETICLE, 0, .06, 0, 0xFF6A4A, 3.6, 70, -7);
        // held in the air by four chains
        Model root = Kit.root(fx);
        Model[] ch = new Model[4];
        for (int i = 0; i < 4; i++) {
            Model c = ch[i] = root.child(0, 0, 0);
            for (int k = 0; k < 4; k++) c.boxC("minecraft:iron_chain[axis=y]", 0, k + .5, 0, 1.1, 1, 1.1);
            c.squash(1, .02).apply(0);
        }
        double[] y = {0};
        java.util.function.DoubleConsumer pose = reach -> { for (int i = 0; i < 4; i++) { double a = i * 1.5708 + .785, r = 2.6, hy = y[0] + 1.1, len = Math.hypot(r, hy) * reach; ch[i].at(Math.cos(a) * r, 0, Math.sin(a) * r).rot(Math.toDegrees(Math.atan2(-Math.cos(a), -Math.sin(a))), Math.toDegrees(Math.atan2(r, hy)), 0).squash(1, Math.max(.02, len / 4)).apply(2); } };
        tw(fx, 6, 6, 1, pose);
        fx.sound(6, "minecraft:block.chain.break", 2f, .5f);
        fx.sound(11, "minecraft:item.trident.hit", 1.8f, .6f);
        tw(fx, 13, 50, 1, t -> { y[0] = 1.1 * Kit.easeOut(Math.min(1, t * 3)); Kit.dollAt(fx, d, fx.rand(.05), y[0], fx.rand(.05)); d.look((float) (-fx.face() + fx.rand(6)), -35); pose.accept(1); if ((int) (t * 50) % 7 == 0) fx.p(Particle.ELECTRIC_SPARK, d.loc().add(0, 1, 0), 8, .4, .1); });
        for (int i = 0; i < 7; i++) fx.sound(16 + i * 6, "minecraft:entity.warden.heartbeat", 2f, .7f + i * .1f);
        // the verdict
        Model w = prop(fx, "word_banned", 0, 3.7, -1.0, .01);
        fx.later(18, () -> { w.size(2.1).apply(3); flash(fx, L(fx, 0, 4.4, -.6), BLOOD, 6); fx.sound("minecraft:block.anvil.land", 1.6f, .6f); fx.sound("minecraft:block.bell.use", 1.8f, .5f); });
        fx.later(21, () -> w.size(1.8).apply(3));
        tw(fx, 25, 40, 1, t -> w.rot(0, 0, 1.6 * Math.sin(t * 30)).size(1.8 + .06 * Math.sin(t * 50)).apply(1));
        // the hammer
        Model h = prop(fx, "banhammer", 0, 6.4, .2, .01);
        fx.later(40, () -> { h.size(2).apply(8); fx.sound("minecraft:block.respawn_anchor.charge", 2f, .5f); Kit.converge(fx, L(fx, 0, 7, 0), 4, 24, BLOOD, 10); });
        fx.later(56, () -> { h.at(0, 7.6, .2).rot(0, -14, 0).apply(8); fx.sound("minecraft:item.mace.smash_air", 2f, .5f); });
        tw(fx, 65, 4, 1, t -> h.at(0, lerp(7.6, -.1, t * t), .2).rot(0, -14 * (1 - t), 0).apply(1));
        fx.later(69, () -> {
            d.remove();
            root.remove();
            w.remove();
            h.squash(1.12, .86).apply(1);
            b.size(8, 9).alpha(0).apply(12);
            in.size(3, 9).alpha(0).apply(9);
            Location c = L(fx, 0, 1.2, 0);
            boom(fx, c, Sheet.BOOM, 6);
            flash(fx, c, 0xFF8A6A, 12);
            impact(fx, 0, 0, BLOOD, 9);
            shock(fx, 0, .4, 0, 0xFFB0A0, 8, 16);
            shockUp(fx, c, BLOOD, 6, 12);
            Kit.wave(fx, 1.8, 6, 12, 7, .9);
            rubble(fx, 0, .4, 0, 30, .3);
            Kit.burst(fx, c, 6, 50, BLOOD, 14);
            for (int i = 0; i < 4; i++) { double a = i * 1.57 + .4; fx.later(1 + i * 2, () -> bolt(fx, Math.cos(a) * 3, Math.sin(a) * 3, 0xFF5A4A, 7)); }
            bits(fx, 0, 3.6, -1, Material.RED_CONCRETE, 16, .2, .3, .26);
            fx.sound("minecraft:item.mace.smash_ground_heavy", 3f, .5f);
            fx.sound("minecraft:entity.generic.explode", 2.4f, .5f);
            fx.sound("minecraft:entity.lightning_bolt.thunder", 2.4f, .6f);
            fx.sound("minecraft:block.anvil.land", 2f, .5f);
        });
        fx.later(71, () -> h.squash(.97, 1.04).apply(2));
        fx.later(73, () -> h.squash(1, 1).apply(3));
        fx.later(82, () -> { b.remove(); in.remove(); });
        for (int i = 0; i < 8; i++) fx.later(76 + i * 3, () -> puff(fx, L(fx, fx.rand(2.2), .4, fx.rand(2)), 0x6A5A58, 1.7));
        fx.later(108, () -> { h.size(.01).at(0, 3, .2).apply(8); for (int k = 0; k < 8; k++) fx.p(Particle.FLAME, L(fx, 0, .5 + k * .7, 0), 3, .3, .02); fx.sound("minecraft:block.beacon.deactivate", 1.8f, .7f); });
        fx.later(117, h::remove);
    }
}
