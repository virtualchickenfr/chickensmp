package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Stray;
import org.bukkit.entity.WitherSkeleton;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Boss fight base: animated model, health bar, phases, leash, ability timer, laser beams. Two bosses below. */
abstract class Boss {
    static final double MAX_REAL_HP = 1000;

    final Run run;
    final World w;
    final Location center;
    final BossBar bar;
    LivingEntity e;
    Model model;
    double maxHp, dmgScale = 1, lastReal;
    int phase = 1, cd = 80, ticks;
    String last = "", forced;
    final List<BukkitTask> tasks = new ArrayList<>();
    final List<Entity> temp = new ArrayList<>();
    boolean stopped, respawned, enraged;
    // animation state
    int swingT, castT, aimT, crouchT, sweepT;
    float walk;
    Location lastLoc;
    Location lookAt;

    Boss(Run run, Location at, String name, BossBar.Color color) {
        this.run = run;
        this.w = run.w;
        this.center = run.loc(run.d.arenaCenter);
        this.bar = BossBar.bossBar(Txt.c(name), 1f, color, BossBar.Overlay.NOTCHED_20);
    }

    static Boss create(Run r, Location at) {
        String id = r.dc.boss().toLowerCase(java.util.Locale.ROOT);
        Boss b = id.startsWith("frost") ? new Frostfang(r, at) : id.startsWith("void") ? new VoidHerald(r, at) : new MoltenWarden(r, at);
        b.spawn(at);
        b.every(1, new BukkitRunnable() {
            @Override
            public void run() {
                b.tick1();
            }
        });
        return b;
    }

    abstract LivingEntity make(Location at);

    /** Picks and runs an ability; returns how many ticks it keeps the boss busy. */
    abstract int ability();

    abstract String name();

    /** Model id in bossmodels/ and the dungeon pack. */
    abstract String look();

    abstract void pose();

    void spawn(Location at) {
        run.pl.spawning = true;
        try {
            e = make(at);
        } finally {
            run.pl.spawning = false;
        }
        e.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
        e.getPersistentDataContainer().set(run.pl.keyBoss, PersistentDataType.BYTE, (byte) 1);
        Cfg c = run.pl.cfg;
        double want = run.diff.bossHealth() * c.bossHealthMult * (1 + c.partyScaling * Math.max(0, run.partySize - 1));
        maxHp = want;
        double real = Math.min(want, MAX_REAL_HP);
        dmgScale = real / want;
        AttributeInstance h = e.getAttribute(Attribute.MAX_HEALTH);
        if (h != null) h.setBaseValue(real);
        e.setHealth(real);
        set(Attribute.KNOCKBACK_RESISTANCE, 1.0);
        set(Attribute.FOLLOW_RANGE, 48);
        if (e instanceof Mob m) {
            m.setRemoveWhenFarAway(false);
            m.setPersistent(true);
            m.setCanPickupItems(false);
        }
        e.customName(Txt.c(name()));
        e.setCustomNameVisible(false);
        e.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false, false));
        EntityEquipment eq = e.getEquipment();
        if (eq != null) {
            eq.setHelmetDropChance(0f);
            eq.setChestplateDropChance(0f);
            eq.setLeggingsDropChance(0f);
            eq.setBootsDropChance(0f);
            eq.setItemInMainHandDropChance(0f);
            eq.setItemInOffHandDropChance(0f);
        }
        if (model != null) model.remove();
        model = new Model(run.pl, e, run.id, look());
        model.yaw = e.getLocation().getYaw();
        model.spawn();
        lastReal = real;
        if (!respawned) for (Player p : run.players()) Txt.title(p, name(), Txt.caps("phase") + " I", 200, 2200, 500);
        respawned = true;
    }

    void set(Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }

    void mul(Attribute a, double f) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(i.getBaseValue() * f);
    }

    void show(Player p) {
        p.showBossBar(bar);
    }

    void hide(Player p) {
        p.hideBossBar(bar);
    }

    double virtualHealth() {
        return e == null ? 0 : e.getHealth() / dmgScale;
    }

    // ------------------------------------------------------------------ model

    private static final Map<EquipmentSlot, ItemStack> EMPTY = new java.util.EnumMap<>(EquipmentSlot.class);

    static {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND})
            EMPTY.put(s, new ItemStack(Material.AIR));
    }

    List<Player> viewers() {
        List<Player> r = new ArrayList<>();
        if (e == null) return r;
        for (Player p : w.getPlayers()) if (p.getLocation().distanceSquared(e.getLocation()) < 96 * 96) r.add(p);
        return r;
    }

    /** Every tick: animation (sent every 2nd tick). */
    void tick1() {
        if (stopped || e == null || !e.isValid() || model == null) return;
        ticks++;
        if (swingT > 0) swingT--;
        if (castT > 0) castT--;
        if (aimT > 0) aimT--;
        if (crouchT > 0) crouchT--;
        if (ticks % 2 != 0) return;
        Location l = e.getLocation();
        double sp = lastLoc == null || lastLoc.getWorld() != l.getWorld() ? 0 : Math.hypot(l.getX() - lastLoc.getX(), l.getZ() - lastLoc.getZ()) / 2;
        lastLoc = l.clone();
        float amp = (float) Math.min(1, sp * 7);
        walk += (float) (sp * 2 * 2.4);
        for (Model.Part p : model.parts.values()) {
            p.rot.identity();
            p.off.set(0);
            p.scale = 1;
        }
        model.yaw = e.getBodyYaw();
        model.lift = crouchT > 0 ? -0.25f : 0;
        float breath = (float) Math.sin(ticks * 0.08) * 0.035f;
        rot("leg_l", (float) Math.sin(walk) * 0.65f * amp, 0, 0);
        rot("leg_r", (float) -Math.sin(walk) * 0.65f * amp, 0, 0);
        off("torso", 0, breath, 0);
        off("hip", 0, breath * 0.5f, 0);
        // head looks at the target
        Location tgt = lookAt;
        if (tgt == null && e instanceof Mob m && m.getTarget() != null) tgt = m.getTarget().getEyeLocation();
        if (tgt != null && model.part("head") != null) {
            Location eye = model.point("head", 0, 0.5f, 0);
            Vector d = tgt.toVector().subtract(eye.toVector());
            double ty = Math.toDegrees(Math.atan2(-d.getX(), d.getZ()));
            double dy = wrap(ty - model.yaw);
            dy = Math.max(-50, Math.min(50, dy));
            double pitch = -Math.atan2(d.getY(), Math.hypot(d.getX(), d.getZ()));
            pitch = Math.max(-0.6, Math.min(0.7, pitch));
            Model.Part h = model.part("head");
            h.rot.rotationY((float) Math.toRadians(-dy)).rotateX((float) pitch);
        }
        // arms
        float al = (float) -Math.sin(walk) * 0.45f * amp, ar = (float) Math.sin(walk) * 0.45f * amp;
        float alz = 0, arz = 0;
        if (castT > 0) {
            float tr = (float) Math.sin(ticks * 1.7) * 0.06f;
            al = -2.7f + tr;
            ar = -2.7f - tr;
            alz = 0.35f;
            arz = -0.35f;
        } else if (aimT > 0) {
            al = -1.45f;
            ar = -1.45f;
            alz = -0.12f;
            arz = 0.12f;
        } else if (swingT > 0) {
            // 14 ticks: raise (14..8), strike (7..4), recover
            float k = swingT >= 8 ? (14 - swingT) / 6f : swingT >= 4 ? 1 - (8 - swingT) / 4f * 1.35f : -0.35f * swingT / 4f;
            ar = -2.6f * k;
            off("torso", 0, 0, 0);
            rot("torso", 0, 0.25f * k, 0);
        }
        rot("arm_l", al, 0, alz);
        rot("arm_r", ar, 0, arz);
        if (crouchT > 0) {
            rot("torso", 0.35f, 0, 0);
            rot("arm_l", 0.6f, 0, 0.2f);
            rot("arm_r", 0.6f, 0, -0.2f);
        }
        pose();
        model.update(2);
    }

    static double wrap(double a) {
        a %= 360;
        if (a > 180) a -= 360;
        if (a < -180) a += 360;
        return a;
    }

    void rot(String part, float x, float y, float z) {
        Model.Part p = model.part(part);
        if (p != null) p.rot.rotationXYZ(x, y, z);
    }

    void off(String part, float x, float y, float z) {
        Model.Part p = model.part(part);
        if (p != null) p.off.set(x, y, z);
    }

    void swing() {
        if (swingT <= 0 && castT <= 0 && aimT <= 0) swingT = 14;
    }

    void hurtFlash() {
        if (model != null) model.flash = 2;
    }

    /** Turns the boss (body + model) to a direction and keeps it still. */
    void face(Vector dir) {
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.getX(), dir.getZ()));
        e.setRotation(yaw, 0);
        e.setBodyYaw(yaw);
    }

    void freeze(boolean on) {
        if (e instanceof Mob m) {
            m.setAware(!on);
            if (on) m.getPathfinder().stopPathfinding();
        }
        if (on) e.setVelocity(new Vector(0, Math.min(0, e.getVelocity().getY()), 0));
    }

    // ------------------------------------------------------------------ tick

    /** Called every 10 ticks by the run. */
    void tick10() {
        if (stopped || e == null) return;
        if (e.isDead()) return;
        if (!e.isValid()) {
            // removed by something else (clear-lag, chunk unload ...): bring him back with the same health
            double keep = lastReal;
            Location at = center.clone();
            spawn(at);
            e.setHealth(Math.max(1, Math.min(keep, e.getHealth())));
            run.pl.getLogger().warning("Boss of run #" + run.id + " vanished - respawned with " + (int) keep + " hp.");
            return;
        }
        List<Player> vs = viewers();
        model.viewers(vs);
        model.remount();
        try {
            for (Player p : vs) p.sendEquipmentChange(e, EMPTY);
        } catch (Throwable ignored) {
        }
        lastReal = e.getHealth();
        double hp = virtualHealth();
        bar.progress((float) Math.max(0, Math.min(1, hp / maxHp)));
        bar.name(Txt.c(name() + " &7┃ &f" + (int) Math.ceil(hp) + "&7/&f" + (int) maxHp + " ❤"));
        int ph = hp / maxHp <= 0.33 ? 3 : hp / maxHp <= 0.66 ? 2 : 1;
        if (ph > phase) {
            phase = ph;
            phaseChange();
        }
        if (e.getLocation().distanceSquared(center) > Math.pow(run.d.arenaRadius + 4, 2) || e.getLocation().getY() < center.getY() - 4) {
            e.teleport(center, io.papermc.paper.entity.TeleportFlag.EntityState.RETAIN_PASSENGERS);
            w.spawnParticle(Particle.PORTAL, center, 60, 0.6, 1.2, 0.6, 0.5);
        }
        if (e instanceof Mob m && m.isAware()) {
            LivingEntity t = m.getTarget();
            List<Player> ts = targets();
            if ((t == null || !(t instanceof Player tp) || !ts.contains(tp)) && !ts.isEmpty()) m.setTarget(nearest(ts));
        }
        cd -= 10;
        if (cd <= 0 && (!targets().isEmpty() || forced != null)) {
            int base = switch (phase) {
                case 1 -> 90;
                case 2 -> 70;
                default -> 50;
            };
            try {
                if (run.pl.debug) run.pl.getLogger().info("Boss #" + run.id + " ability (phase " + phase + ")");
                cd = base + Math.max(0, ability());
            } catch (Exception ex) {
                cd = base;
                run.pl.getLogger().warning("Boss ability failed: " + ex);
                freeze(false);
            }
        }
    }

    void phaseChange() {
        String roman = phase == 2 ? "II" : "III";
        for (Player p : run.players()) {
            Txt.title(p, Txt.RED + "&l" + Txt.caps("phase") + " " + roman, "&f" + Txt.plain(name()) + (phase == 3 ? " is ENRAGED" : " is getting angry"), 150, 1600, 400);
            p.playSound(p.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1f, 0.6f);
        }
        w.spawnParticle(Particle.EXPLOSION_EMITTER, e.getLocation(), 1);
        castT = 30;
        if (phase == 3 && !enraged) {
            enraged = true;
            mul(Attribute.MOVEMENT_SPEED, 1.15);
            mul(Attribute.ATTACK_DAMAGE, 1.25);
            e.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false, false));
        }
        summon(1 + phase);
    }

    abstract void summon(int n);

    void dbg(String a) {
        if (run.pl.debug) run.pl.getLogger().info("Boss #" + run.id + ": " + a);
    }

    /** Weighted pick among the abilities allowed in this phase, never the same twice in a row. */
    String pick(Object... spec) {
        if (forced != null) {
            String f = forced;
            forced = null;
            last = f;
            return f;
        }
        List<String> ids = new ArrayList<>();
        List<Integer> ws = new ArrayList<>();
        int tot = 0;
        for (int i = 0; i + 2 < spec.length; i += 3) {
            String id = (String) spec[i];
            int minPhase = (Integer) spec[i + 1], wt = (Integer) spec[i + 2];
            if (phase < minPhase || id.equals(last)) continue;
            ids.add(id);
            ws.add(wt);
            tot += wt;
        }
        if (ids.isEmpty()) return (String) spec[0];
        int r = run.rnd.nextInt(tot);
        for (int i = 0; i < ids.size(); i++) {
            r -= ws.get(i);
            if (r < 0) {
                last = ids.get(i);
                return last;
            }
        }
        return ids.get(0);
    }

    List<Player> targets() {
        List<Player> r = new ArrayList<>();
        double rr = Math.pow(run.d.arenaRadius + 6, 2);
        for (Player p : run.alivePlayers()) if (p.getLocation().distanceSquared(center) < rr) r.add(p);
        return r;
    }

    Player nearest(List<Player> ps) {
        Player best = null;
        double bd = Double.MAX_VALUE;
        for (Player p : ps) {
            double d = p.getLocation().distanceSquared(e.getLocation());
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    Player randomTarget() {
        List<Player> ts = targets();
        return ts.isEmpty() ? null : ts.get(run.rnd.nextInt(ts.size()));
    }

    void hurt(Player p, double base) {
        double amt = base * run.diff.bossDamage() * run.pl.cfg.bossDamageMult;
        p.damage(amt, DamageSource.builder(DamageType.MOB_ATTACK).withCausingEntity(e).withDirectEntity(e).build());
    }

    Mob minion(EntityType type, String name, Location at) {
        Cfg.MobSpec spec = new Cfg.MobSpec(type, name, null);
        Mob m = run.spawnMob(spec, at, 0.8);
        if (m != null) {
            run.extras.add(m);
            w.spawnParticle(Particle.LARGE_SMOKE, at.clone().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.02);
            List<Player> ts = targets();
            if (!ts.isEmpty()) m.setTarget(ts.get(run.rnd.nextInt(ts.size())));
        }
        return m;
    }

    Location ground(Location l) {
        Location g = l.clone();
        g.setY(center.getY());
        return g;
    }

    BukkitTask every(long period, BukkitRunnable r) {
        BukkitTask t = r.runTaskTimer(run.pl, 0L, period);
        tasks.add(t);
        return t;
    }

    void later(long ticks, Runnable r) {
        tasks.add(run.pl.getServer().getScheduler().runTaskLater(run.pl, () -> {
            if (!stopped) r.run();
        }, ticks));
    }

    BlockDisplay display(Location at, BlockData bd, float sx, float sy, float sz) {
        BlockDisplay d = w.spawn(at, BlockDisplay.class, x -> {
            x.setBlock(bd);
            x.setPersistent(false);
            x.setBrightness(new Display.Brightness(15, 15));
            x.setTransformation(new Transformation(new Vector3f(-sx / 2, 0, -sz / 2), new AxisAngle4f(), new Vector3f(sx, sy, sz), new AxisAngle4f()));
            x.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
        });
        temp.add(d);
        return d;
    }

    void ring(Location c, double r, Particle.DustOptions dust, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            w.spawnParticle(Particle.DUST, c.clone().add(Math.cos(a) * r, 0.15, Math.sin(a) * r), 1, 0, 0, 0, 0, dust);
        }
    }

    // ------------------------------------------------------------------ laser beams (block displays)

    /** A beam made of 3 stretched block displays (core, glow, halo); length stops at the first solid block. */
    final class Beam {
        final BlockDisplay[] layers;
        final float[] widths;
        Location origin;
        Vector dir = new Vector(0, 0, 1);
        double len, maxLen;
        float f;

        Beam(Location at, BlockData[] blocks, float[] widths, double maxLen) {
            this.widths = widths;
            this.maxLen = maxLen;
            layers = new BlockDisplay[blocks.length];
            origin = at.clone();
            for (int i = 0; i < blocks.length; i++) {
                BlockData bd = blocks[i];
                layers[i] = w.spawn(at, BlockDisplay.class, x -> {
                    x.setBlock(bd);
                    x.setPersistent(false);
                    x.setViewRange(3f);
                    x.setBrightness(new Display.Brightness(15, 15));
                    x.setTeleportDuration(1);
                    x.setInterpolationDuration(1);
                    x.setTransformationMatrix(new Matrix4f().scale(0.001f));
                    x.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
                });
                temp.add(layers[i]);
            }
        }

        /** f = width factor (0 = invisible, 1 = full). */
        void set(Location from, Vector d, float f) {
            origin = from.clone();
            dir = d.clone().normalize();
            this.f = f;
            RayTraceResult hit = w.rayTraceBlocks(origin, dir, maxLen, FluidCollisionMode.NEVER, true);
            len = hit == null ? maxLen : hit.getHitPosition().distance(origin.toVector());
            Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f((float) dir.getX(), (float) dir.getY(), (float) dir.getZ()));
            float pulse = 1 + (float) Math.sin(ticks * 0.9) * 0.08f;
            for (int i = 0; i < layers.length; i++) {
                BlockDisplay b = layers[i];
                if (!b.isValid()) continue;
                float wd = Math.max(0.001f, widths[i] * f * (i == 0 ? 1 : pulse));
                b.teleport(origin);
                b.setInterpolationDelay(0);
                b.setInterpolationDuration(1);
                b.setTransformationMatrix(new Matrix4f().rotate(q).translate(-wd / 2, -wd / 2, 0).scale(wd, wd, (float) len));
            }
        }

        Location end() {
            return origin.clone().add(dir.clone().multiply(len));
        }

        /** Shortest distance from a player's body (feet .. head) to the beam. */
        double dist(Player p) {
            double best = Double.MAX_VALUE;
            Vector a = origin.toVector(), ab = dir.clone().multiply(len);
            for (double hy : new double[]{0.2, 0.9, 1.6}) {
                Vector pt = p.getLocation().toVector().add(new Vector(0, hy, 0));
                double t = Math.max(0, Math.min(1, pt.clone().subtract(a).dot(ab) / Math.max(1e-6, ab.lengthSquared())));
                best = Math.min(best, pt.distance(a.clone().add(ab.clone().multiply(t))));
            }
            return best;
        }

        float radius() {
            return widths[widths.length - 1] * f / 2;
        }

        void remove() {
            for (BlockDisplay b : layers) if (b.isValid()) b.remove();
        }
    }

    /**
     * Charges (thin tracking line) then fires a beam that slowly turns toward its target.
     * origin/aim are re-read every tick; onHit is called at most every 4 ticks per player.
     */
    void laser(Supplier<Location> origin, Supplier<Location> aim, BlockData[] blocks, float[] widths, int charge, int fire,
               double turnCharge, double turnFire, double dmg, java.util.function.Consumer<Player> onHit, Particle impact, Sound loop) {
        Location o0 = origin.get();
        Location a0 = aim.get();
        if (o0 == null || a0 == null) return;
        Beam b = new Beam(o0, blocks, widths, run.d.arenaRadius * 2.6);
        Vector[] dir = {a0.toVector().subtract(o0.toVector()).normalize()};
        Map<UUID, Integer> lastHit = new HashMap<>();
        every(1, new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (stopped || !e.isValid()) {
                    b.remove();
                    cancel();
                    return;
                }
                t++;
                Location o = origin.get(), a = aim.get();
                if (o == null) o = b.origin;
                if (a != null) {
                    Vector want = a.toVector().subtract(o.toVector()).normalize();
                    dir[0] = turn(dir[0], want, t <= charge ? turnCharge : turnFire);
                }
                if (t <= charge) {
                    float f = 0.07f + 0.05f * (float) Math.sin(t * 0.8);
                    b.set(o, dir[0], f / widths[widths.length - 1] * 2);
                    if (t % 5 == 0) w.playSound(o, Sound.BLOCK_BEACON_AMBIENT, 1.2f, 0.6f + t / (float) charge);
                    if (t == charge - 6) w.playSound(o, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.6f, 1.3f);
                    w.spawnParticle(impact, b.end(), 2, 0.1, 0.1, 0.1, 0.01);
                    return;
                }
                int ft = t - charge;
                if (ft > fire) {
                    // fade out
                    float f = 1 - (ft - fire) / 5f;
                    if (f <= 0) {
                        b.remove();
                        cancel();
                        return;
                    }
                    b.set(o, dir[0], f);
                    return;
                }
                if (ft == 1) {
                    w.playSound(o, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.8f, 0.7f);
                    w.playSound(o, Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.6f);
                }
                if (ft % 6 == 0) w.playSound(o, loop, 1.0f, 0.7f);
                b.set(o, dir[0], Math.min(1f, ft / 4f));
                Location end = b.end();
                w.spawnParticle(impact, end, 8, 0.3, 0.3, 0.3, 0.05);
                if (ft % 3 == 0) w.spawnParticle(Particle.EXPLOSION, end, 1, 0.2, 0.2, 0.2, 0);
                for (Player p : targets()) {
                    if (b.dist(p) > b.radius() + 0.35) continue;
                    Integer lh = lastHit.get(p.getUniqueId());
                    if (lh != null && t - lh < 4) continue;
                    lastHit.put(p.getUniqueId(), t);
                    hurt(p, dmg);
                    if (onHit != null) onHit.accept(p);
                }
            }
        });
    }

    /** Direction with length 1; a random flat one for a player who stands exactly in the middle (normalize() would give NaN). */
    static Vector unit(Vector v) {
        if (v.lengthSquared() > 1e-6) return v.normalize();
        double a = java.util.concurrent.ThreadLocalRandom.current().nextDouble(Math.PI * 2);
        return new Vector(Math.cos(a), 0, Math.sin(a));
    }

    static Vector turn(Vector cur, Vector want, double maxRad) {
        double ang = cur.angle(want);
        if (Double.isNaN(ang) || ang <= maxRad) return want.clone();
        double k = maxRad / ang;
        return cur.clone().multiply(1 - k).add(want.clone().multiply(k)).normalize();
    }

    int sweepBeam(BlockData[] beamBlocks, Particle p1, Particle p2, Sound loop, java.util.function.Consumer<Player> onHit) {
        dbg("sweep");
        freeze(true);
        int tele = 26, turns = phase >= 3 ? 2 : 1, dur = turns * 72;
        sweepT = tele + dur + 4;
        crouchT = tele;
        Particle.DustOptions red = new Particle.DustOptions(Color.fromRGB(252, 40, 0), 1.5f);
        for (Player p : targets()) Txt.title(p, "", Txt.RED + "⚠ &fJUMP over the beam!", 100, 1800, 300);
        w.playSound(e.getLocation(), Sound.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.7f);
        double y0 = e.getLocation().getY();
        float start = e.getBodyYaw();
        Beam b = new Beam(e.getLocation(), beamBlocks, new float[]{0.2f, 0.45f, 0.7f}, run.d.arenaRadius * 2.2);
        Map<UUID, Integer> lastHit = new HashMap<>();
        every(1, new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (stopped || !e.isValid()) {
                    b.remove();
                    cancel();
                    return;
                }
                t++;
                if (t <= tele) {
                    if (t % 2 == 0) for (double r = 2; r < run.d.arenaRadius; r += 2.5) ring(e.getLocation(), r, red, (int) (r * 3));
                    return;
                }
                int st = t - tele;
                if (st > dur) {
                    b.remove();
                    freeze(false);
                    cancel();
                    return;
                }
                float ang = start + 360f * turns * st / dur;
                Vector d = new Vector(-Math.sin(Math.toRadians(ang)), 0, Math.cos(Math.toRadians(ang)));
                e.setRotation(ang, 0);
                e.setBodyYaw(ang);
                Location o = e.getLocation().add(d.clone().multiply(1.9));
                o.setY(y0 + 0.6);
                b.set(o, d, Math.min(1f, st / 4f));
                if (st % 4 == 0) w.playSound(o, loop, 1.5f, 0.6f);
                w.spawnParticle(p1, b.end(), 2, 0.2, 0.2, 0.2, 0);
                w.spawnParticle(p2, b.end(), 6, 0.2, 0.3, 0.2, 0.03);
                for (Player p : targets()) {
                    Location pl = p.getLocation();
                    if (pl.getY() - y0 > 0.95) continue; // jumped over it
                    Vector rel = pl.toVector().subtract(o.toVector()).setY(0);
                    double along = rel.dot(d);
                    if (along < -0.5 || along > b.len + 0.3) continue;
                    double side = rel.clone().subtract(d.clone().multiply(along)).length();
                    if (side > 0.7) continue;
                    Integer lh = lastHit.get(p.getUniqueId());
                    if (lh != null && st - lh < 12) continue;
                    lastHit.put(p.getUniqueId(), st);
                    hurt(p, 7);
                    if (onHit != null) onHit.accept(p);
                    Vector kb = new Vector(-d.getZ(), 0, d.getX()).multiply(0.9).setY(0.45);
                    p.setVelocity(kb);
                }
            }
        });
        return tele + dur + 12;
    }


    /** While a Void Herald crystal stands, he takes half damage (they used to heal him). */
    double shieldFactor() {
        if (!look().equals("void")) return 1;
        for (List<Entity> ps : crystalParts.values()) if (!ps.isEmpty() && ps.get(0) instanceof org.bukkit.entity.EnderCrystal ec && ec.isValid()) return 0.5;
        return 1;
    }

    // ------------------------------------------------------------------ crystals that can be smashed

    final Map<UUID, int[]> crystalHp = new HashMap<>();
    final Map<UUID, List<Entity>> crystalParts = new HashMap<>();

    /** Called from Guard when a player attacks one of our Interaction entities. */
    boolean crystalHit(Entity it, Player p) {
        int[] hp = crystalHp.get(it.getUniqueId());
        if (hp == null) return false;
        hp[0]--;
        w.playSound(it.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1.5f, 0.7f);
        w.spawnParticle(Particle.BLOCK, it.getLocation().add(0, 1, 0), 20, 0.4, 0.5, 0.4, (look().equals("void") ? Material.PURPLE_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS).createBlockData());
        if (hp[0] <= 0) {
            shatter(it.getUniqueId());
            Txt.bar(p, (look().equals("void") ? Txt.PURPLE + "✦" : Txt.BLUE + "❄") + " &fCrystal destroyed!");
        }
        return true;
    }

    void shatter(UUID id) {
        crystalHp.remove(id);
        List<Entity> ps = crystalParts.remove(id);
        if (ps == null) return;
        for (Entity x : ps) if (x.isValid()) {
            w.spawnParticle(Particle.BLOCK, x.getLocation().add(0, 1, 0), 40, 0.5, 0.6, 0.5, (look().equals("void") ? Material.OBSIDIAN : Material.PACKED_ICE).createBlockData());
            if (look().equals("void")) w.spawnParticle(Particle.EXPLOSION, x.getLocation(), 2, 0.3, 0.3, 0.3, 0);
            x.remove();
        }
        if (!ps.isEmpty()) w.playSound(ps.get(0).getLocation(), Sound.BLOCK_GLASS_BREAK, 1.6f, 0.6f);
    }

    void stop() {
        if (stopped) return;
        stopped = true;
        for (BukkitTask t : tasks) t.cancel();
        for (Entity x : temp) if (x.isValid()) x.remove();
        for (UUID id : new ArrayList<>(crystalParts.keySet())) shatter(id);
        if (model != null) {
            if (e != null && e.isDead()) model.die();
            else model.remove();
        }
        if (e != null && e.isValid() && !e.isDead()) e.remove();
        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
    }


    void grow(BlockDisplay d, float wd, float h, int ticks) {
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(new Transformation(new Vector3f(-wd / 2, 0, -wd / 2), new AxisAngle4f(), new Vector3f(wd, h, wd), new AxisAngle4f()));
    }

    // ======================================================================== Molten Warden

    static final class MoltenWarden extends Boss {
        MoltenWarden(Run r, Location at) {
            super(r, at, "", BossBar.Color.RED);
        }

        @Override String name() { return Txt.ORANGE + "&lTHE MOLTEN WARDEN"; }
        @Override String look() { return "molten"; }

        final BlockData[] beamBlocks = {Material.WHITE_CONCRETE.createBlockData(), Material.ORANGE_STAINED_GLASS.createBlockData(), Material.RED_STAINED_GLASS.createBlockData()};
        final float[] beamWidths = {0.28f, 0.62f, 1.05f};

        @Override
        LivingEntity make(Location at) {
            return w.spawn(at, WitherSkeleton.class, s -> {
                s.getEquipment().clear();
                AttributeInstance sc = s.getAttribute(Attribute.SCALE);
                if (sc != null) sc.setBaseValue(2.0);
                AttributeInstance sp = s.getAttribute(Attribute.MOVEMENT_SPEED);
                if (sp != null) sp.setBaseValue(0.28);
                AttributeInstance ad = s.getAttribute(Attribute.ATTACK_DAMAGE);
                if (ad != null) ad.setBaseValue(12 * run.diff.bossDamage() * run.pl.cfg.bossDamageMult);
                AttributeInstance ar = s.getAttribute(Attribute.ARMOR);
                if (ar != null) ar.setBaseValue(8);
                s.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false));
            });
        }

        @Override
        void pose() {
            Model.Part eyes = model.part("eyes");
            if (eyes != null) eyes.scale = aimT > 0 ? 1.25f + (float) Math.sin(ticks * 1.3) * 0.08f : 1f;
            Model.Part core = model.part("core");
            if (core != null) core.scale = 1f + (float) Math.sin(ticks * 0.15) * 0.06f;
            if (sweepT > 0) {
                sweepT--;
                rot("arm_r", -0.55f, 0, -0.25f);
                rot("arm_l", -0.3f, 0, 0.5f);
                rot("torso", 0.2f, 0, 0);
            }
        }

        @Override
        int ability() {
            String a = pick("slam", 1, 3, "fireRing", 1, 3, "beam", 1, 4, "dash", 1, 3,
                "pull", 2, 2, "summon", 2, 2, "eruption", 2, 4, "sweep", 2, 3, "meteors", 3, 3);
            return switch (a) {
                case "slam" -> slam();
                case "fireRing" -> fireRing();
                case "beam" -> beam();
                case "dash" -> dash();
                case "pull" -> pull();
                case "summon" -> {
                    summon(2);
                    yield 25;
                }
                case "eruption" -> eruption();
                case "sweep" -> sweep();
                default -> meteors();
            };
        }

        int beam() {
            Player tp = randomTarget();
            if (tp == null) return 0;
            dbg("beam");
            int charge = 30, fire = phase >= 3 ? 70 : 50;
            freeze(true);
            aimT = charge + fire + 6;
            w.playSound(e.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.6f, 1.2f);
            for (Player p : targets()) Txt.bar(p, Txt.ORANGE + "⚠ &fThe Warden charges an &lINFERNO BEAM&r&f - get behind cover!");
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped || t++ > charge + fire + 6 || !tp.isValid()) {
                        lookAt = null;
                        cancel();
                        return;
                    }
                    lookAt = tp.getEyeLocation();
                    face(tp.getLocation().toVector().subtract(e.getLocation().toVector()).setY(0));
                }
            });
            laser(() -> model.point("eyes", 0, 0, 0.1f), () -> tp.isValid() && !tp.isDead() ? tp.getLocation().add(0, 1.1, 0) : null,
                beamBlocks, beamWidths, charge, fire, 0.09, phase >= 2 ? 0.045 : 0.034, 4.5, p -> p.setFireTicks(80), Particle.LAVA, Sound.BLOCK_FIRE_AMBIENT);
            later(charge + fire + 8, () -> freeze(false));
            return charge + fire + 10;
        }

        int sweep() {
            return sweepBeam(beamBlocks, Particle.LAVA, Particle.FLAME, Sound.BLOCK_FIRE_AMBIENT, p -> p.setFireTicks(80));
        }

        int eruption() {
            dbg("eruption");
            List<Location> spots = new ArrayList<>();
            for (Player p : targets()) spots.add(ground(p.getLocation()));
            for (int i = 0; i < (phase >= 3 ? 3 : 1); i++) {
                double a = run.rnd.nextDouble() * Math.PI * 2, r = 3 + run.rnd.nextDouble() * (run.d.arenaRadius - 4);
                spots.add(center.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            }
            castT = 30;
            freeze(true);
            later(30, () -> freeze(false));
            w.playSound(e.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.8f, 0.5f);
            Particle.DustOptions or = new Particle.DustOptions(Color.fromRGB(249, 118, 3), 1.7f);
            BlockData magma = Material.MAGMA_BLOCK.createBlockData(), shroom = Material.SHROOMLIGHT.createBlockData();
            every(1, new BukkitRunnable() {
                int t;
                final List<BlockDisplay> cols = new ArrayList<>();

                @Override
                public void run() {
                    if (stopped) {
                        cancel();
                        return;
                    }
                    t++;
                    if (t < 28) {
                        for (Location s : spots) {
                            if (t % 2 == 0) ring(s, 1.7, or, 14);
                            w.spawnParticle(Particle.LAVA, s, 1, 0.6, 0, 0.6, 0);
                            if (t % 6 == 0) w.playSound(s, Sound.BLOCK_BASALT_BREAK, 1.2f, 0.5f);
                        }
                    } else if (t == 28) {
                        for (Location s : spots) {
                            BlockDisplay c = display(s, magma, 1.5f, 0.01f, 1.5f);
                            BlockDisplay k = display(s, shroom, 0.7f, 0.01f, 0.7f);
                            cols.add(c);
                            cols.add(k);
                            w.spawnParticle(Particle.EXPLOSION, s.clone().add(0, 1, 0), 2, 0.4, 0.6, 0.4, 0);
                            w.spawnParticle(Particle.LAVA, s, 20, 0.8, 0.4, 0.8, 0);
                            w.playSound(s, Sound.ENTITY_GENERIC_EXPLODE, 1.3f, 0.7f);
                            for (Player p : targets()) {
                                Location pl = p.getLocation();
                                if (Math.hypot(pl.getX() - s.getX(), pl.getZ() - s.getZ()) < 1.9 && Math.abs(pl.getY() - s.getY()) < 3) {
                                    hurt(p, 10);
                                    p.setFireTicks(80);
                                    p.setVelocity(new Vector(0, 1.25, 0));
                                }
                            }
                        }
                    } else if (t == 29) {
                        for (BlockDisplay c : cols) grow(c, c.getBlock().getMaterial() == Material.SHROOMLIGHT ? 0.7f : 1.5f, 5.5f, 3);
                    } else if (t == 50) {
                        for (BlockDisplay c : cols) grow(c, c.getBlock().getMaterial() == Material.SHROOMLIGHT ? 0.7f : 1.5f, 0.01f, 8);
                    } else if (t >= 60) {
                        for (BlockDisplay c : cols) if (c.isValid()) c.remove();
                        cancel();
                    }
                }
            });
            return 55;
        }

        int dash() {
            Player tp = randomTarget();
            if (tp == null) return 0;
            dbg("dash");
            freeze(true);
            crouchT = 20;
            Vector dir = tp.getLocation().toVector().subtract(e.getLocation().toVector()).setY(0);
            if (dir.lengthSquared() < 0.01) dir = new Vector(0, 0, 1);
            Vector d = dir.normalize();
            face(d);
            w.playSound(e.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.8f, 0.9f);
            Particle.DustOptions red = new Particle.DustOptions(Color.fromRGB(252, 0, 0), 1.4f);
            Set<UUID> hit = new HashSet<>();
            BlockData magma = Material.MAGMA_BLOCK.createBlockData();
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped || !e.isValid()) {
                        cancel();
                        return;
                    }
                    t++;
                    Location l = e.getLocation();
                    if (t <= 20) {
                        face(d);
                        if (t % 2 == 0) for (double k = 1; k < 18; k += 0.6)
                            w.spawnParticle(Particle.DUST, l.clone().add(d.clone().multiply(k)).add(0, 0.15, 0), 1, 0.15, 0, 0.15, 0, red);
                        return;
                    }
                    int dt = t - 20;
                    if (dt == 1) {
                        swingT = 14;
                        w.playSound(l, Sound.ENTITY_BLAZE_SHOOT, 2f, 0.5f);
                    }
                    if (dt > 11 || l.distanceSquared(center) > Math.pow(run.d.arenaRadius - 1.5, 2) && dt > 1) {
                        e.setVelocity(new Vector(0, e.getVelocity().getY(), 0));
                        w.spawnParticle(Particle.EXPLOSION_EMITTER, l, 1);
                        w.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 1.6f, 0.8f);
                        for (Player p : targets()) if (p.getLocation().distance(l) < 4.5) {
                            hurt(p, 6);
                            p.setVelocity(unit(p.getLocation().toVector().subtract(l.toVector()).setY(0)).multiply(1.0).setY(0.5));
                        }
                        freeze(false);
                        cancel();
                        return;
                    }
                    e.setVelocity(d.clone().multiply(1.55).setY(Math.min(0, e.getVelocity().getY())));
                    w.spawnParticle(Particle.FLAME, l.clone().add(0, 0.6, 0), 14, 0.5, 0.5, 0.5, 0.02);
                    if (dt % 2 == 0) {
                        BlockDisplay m = display(ground(l), magma, 0.9f, 0.12f, 0.9f);
                        later(30, () -> grow(m, 0.01f, 0.01f, 10));
                        later(42, () -> {
                            if (m.isValid()) m.remove();
                        });
                    }
                    for (Player p : targets()) {
                        if (hit.contains(p.getUniqueId()) || p.getLocation().distance(l) > 2.4) continue;
                        hit.add(p.getUniqueId());
                        hurt(p, 11);
                        p.setFireTicks(60);
                        p.setVelocity(d.clone().multiply(1.6).setY(0.6));
                    }
                }
            });
            return 40;
        }

        int slam() {
            dbg("slam");
            castT = 12;
            e.setVelocity(new Vector(0, 1.15, 0));
            w.playSound(e.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.5f, 0.8f);
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    t++;
                    if (stopped || !e.isValid()) {
                        cancel();
                        return;
                    }
                    if (t > 8 && (e.isOnGround() || t > 50)) {
                        cancel();
                        Location l = e.getLocation();
                        w.spawnParticle(Particle.EXPLOSION_EMITTER, l, 1);
                        w.spawnParticle(Particle.LAVA, l, 40, 3, 0.3, 3, 0);
                        w.spawnParticle(Particle.BLOCK, l, 120, 3.5, 0.2, 3.5, Material.MAGMA_BLOCK.createBlockData());
                        w.playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.7f);
                        for (Player p : targets()) {
                            double d = p.getLocation().distance(l);
                            if (d < 7.5) {
                                hurt(p, 9 - d * 0.6);
                                Vector v = p.getLocation().toVector().subtract(l.toVector()).setY(0);
                                if (v.lengthSquared() < 0.01) v = new Vector(1, 0, 0);
                                p.setVelocity(unit(v).multiply(1.1).setY(0.65));
                            }
                        }
                    }
                }
            });
            return 45;
        }

        int fireRing() {
            dbg("fireRing");
            castT = 14;
            Location c = ground(e.getLocation());
            w.playSound(c, Sound.ENTITY_BLAZE_SHOOT, 2f, 0.5f);
            Set<UUID> hit = new HashSet<>();
            every(1, new BukkitRunnable() {
                double r = 1;

                @Override
                public void run() {
                    if (stopped || r > 18) {
                        cancel();
                        return;
                    }
                    int n = (int) (r * 7);
                    for (int i = 0; i < n; i++) {
                        double a = i * 2 * Math.PI / n;
                        w.spawnParticle(Particle.FLAME, c.clone().add(Math.cos(a) * r, 0.25, Math.sin(a) * r), 1, 0, 0.05, 0, 0.005);
                    }
                    if ((int) (r * 2) % 3 == 0) w.spawnParticle(Particle.LAVA, c, 2, r * 0.5, 0, r * 0.5, 0);
                    for (Player p : targets()) {
                        if (hit.contains(p.getUniqueId())) continue;
                        Location l = p.getLocation();
                        double d = Math.hypot(l.getX() - c.getX(), l.getZ() - c.getZ());
                        if (Math.abs(d - r) < 0.9 && l.getY() - c.getY() < 0.9) {
                            hit.add(p.getUniqueId());
                            hurt(p, 6);
                            p.setFireTicks(60);
                            Txt.bar(p, Txt.ORANGE + "Jump over the fire ring!");
                        }
                    }
                    r += 0.45;
                }
            });
            return 45;
        }

        int pull() {
            dbg("pull");
            castT = 16;
            Location c = e.getLocation();
            w.playSound(c, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1.5f, 0.6f);
            for (Player p : targets()) {
                Vector v = c.toVector().subtract(p.getLocation().toVector());
                double d = v.length();
                if (d < 2 || d > 30) continue;
                p.setVelocity(unit(v).multiply(Math.min(1.8, 0.5 + d * 0.08)).setY(0.45));
                w.spawnParticle(Particle.SMOKE, p.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.02);
                Txt.bar(p, Txt.RED + "The Warden pulls you in!");
            }
            return 20;
        }

        int meteors() {
            dbg("meteors");
            List<Player> ts = targets();
            if (ts.isEmpty()) return 0;
            castT = 35;
            List<Location> spots = new ArrayList<>();
            for (int i = 0; i < 4 + phase * 2; i++) {
                Player p = ts.get(run.rnd.nextInt(ts.size()));
                spots.add(ground(p.getLocation()).add((run.rnd.nextDouble() - 0.5) * 6, 0, (run.rnd.nextDouble() - 0.5) * 6));
            }
            w.playSound(center, Sound.ENTITY_GHAST_WARN, 1.5f, 0.6f);
            Particle.DustOptions red = new Particle.DustOptions(Color.fromRGB(252, 60, 0), 1.6f);
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped) {
                        cancel();
                        return;
                    }
                    t++;
                    for (Location s : spots) {
                        if (t < 35) {
                            for (int i = 0; i < 12; i++) {
                                double a = i * Math.PI / 6;
                                w.spawnParticle(Particle.DUST, s.clone().add(Math.cos(a) * 2.2, 0.15, Math.sin(a) * 2.2), 1, 0, 0, 0, 0, red);
                            }
                            double h = (35 - t) * 0.8;
                            w.spawnParticle(Particle.FLAME, s.clone().add(0, h, 0), 6, 0.2, 0.2, 0.2, 0.01);
                            w.spawnParticle(Particle.LARGE_SMOKE, s.clone().add(0, h + 0.6, 0), 2, 0.2, 0.2, 0.2, 0.01);
                        } else if (t == 35) {
                            w.spawnParticle(Particle.EXPLOSION, s, 3, 0.8, 0.3, 0.8, 0);
                            w.spawnParticle(Particle.LAVA, s, 12, 1, 0.2, 1, 0);
                            w.playSound(s, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1f);
                            for (Player p : targets()) if (p.getLocation().distanceSquared(s) < 2.6 * 2.6) {
                                hurt(p, 9);
                                p.setFireTicks(80);
                            }
                        }
                    }
                    if (t >= 35) cancel();
                }
            });
            return 40;
        }

        @Override
        void summon(int n) {
            castT = 20;
            dbg("summon");
            for (int i = 0; i < n; i++) {
                double a = run.rnd.nextDouble() * Math.PI * 2;
                Location at = ground(e.getLocation()).add(Math.cos(a) * 4, 0.1, Math.sin(a) * 4);
                minion(i % 2 == 0 ? EntityType.WITHER_SKELETON : EntityType.BLAZE, i % 2 == 0 ? "Warden's Guard" : "Ember", at);
            }
            w.playSound(e.getLocation(), Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1.5f, 0.7f);
        }
    }

    // ======================================================================== The Void Herald

    static final class VoidHerald extends Boss {
        VoidHerald(Run r, Location at) {
            super(r, at, "", BossBar.Color.PURPLE);
        }

        @Override String name() { return Txt.PURPLE + "&lTHE VOID HERALD"; }
        @Override String look() { return "void"; }

        final BlockData[] beamBlocks = {Material.WHITE_CONCRETE.createBlockData(), Material.MAGENTA_STAINED_GLASS.createBlockData(), Material.PURPLE_STAINED_GLASS.createBlockData()};
        final float[] beamWidths = {0.26f, 0.6f, 1.0f};

        @Override
        LivingEntity make(Location at) {
            return w.spawn(at, WitherSkeleton.class, s -> {
                s.getEquipment().clear();
                AttributeInstance sc = s.getAttribute(Attribute.SCALE);
                if (sc != null) sc.setBaseValue(2.2);
                AttributeInstance sp = s.getAttribute(Attribute.MOVEMENT_SPEED);
                if (sp != null) sp.setBaseValue(0.3);
                AttributeInstance ad = s.getAttribute(Attribute.ATTACK_DAMAGE);
                if (ad != null) ad.setBaseValue(13 * run.diff.bossDamage() * run.pl.cfg.bossDamageMult);
                AttributeInstance ar = s.getAttribute(Attribute.ARMOR);
                if (ar != null) ar.setBaseValue(10);
                s.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false));
            });
        }

        @Override
        void pose() {
            for (int i = 0; i < 3; i++) {
                Model.Part s = model.part("orb" + i);
                if (s == null) continue;
                s.rot.rotationY(-ticks * 0.07f + i * 2.094f).rotateX((float) Math.sin(ticks * 0.04 + i) * 0.2f);
                s.off.set(0, (float) Math.sin(ticks * 0.11 + i * 2.1) * 0.22f, 0);
                s.scale = castT > 0 || aimT > 0 ? 1.35f : 1f;
            }
            Model.Part core = model.part("core");
            if (core != null) core.scale = 1f + (float) Math.sin(ticks * 0.2) * 0.1f;
            Model.Part eyes = model.part("eyes");
            if (eyes != null) eyes.scale = aimT > 0 ? 1.3f : 1f;
            if (sweepT > 0) {
                sweepT--;
                rot("arm_r", -0.5f, 0, -0.3f);
                rot("arm_l", -0.4f, 0, 0.5f);
            }
            if (ticks % 6 == 0) w.spawnParticle(Particle.REVERSE_PORTAL, e.getLocation().add(0, 2.5, 0), 3, 0.5, 1.2, 0.5, 0.02);
        }

        @Override
        int ability() {
            String a = pick("beam", 1, 4, "blink", 1, 4, "bullets", 1, 3, "breath", 1, 3,
                "rift", 2, 3, "summon", 2, 2, "crystals", 2, 3, "sweep", 3, 3);
            return switch (a) {
                case "beam" -> beam();
                case "blink" -> blink();
                case "bullets" -> bullets();
                case "breath" -> breath();
                case "rift" -> rift();
                case "summon" -> {
                    summon(2 + phase);
                    yield 25;
                }
                case "crystals" -> crystals();
                default -> sweepBeam(beamBlocks, Particle.REVERSE_PORTAL, Particle.END_ROD, Sound.BLOCK_BEACON_AMBIENT,
                    p -> p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0)));
            };
        }

        int beam() {
            Player tp = randomTarget();
            if (tp == null) return 0;
            dbg("beam");
            int charge = 28, fire = phase >= 3 ? 70 : 52;
            freeze(true);
            aimT = charge + fire + 6;
            w.playSound(e.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.6f, 1.3f);
            for (Player p : targets()) Txt.bar(p, Txt.PURPLE + "⚠ &fThe Herald channels a &lVOID BEAM&r&f - break line of sight!");
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped || t++ > charge + fire + 6 || !tp.isValid()) {
                        lookAt = null;
                        cancel();
                        return;
                    }
                    lookAt = tp.getEyeLocation();
                    face(tp.getLocation().toVector().subtract(e.getLocation().toVector()).setY(0));
                }
            });
            laser(() -> model.point("eyes", 0, 0, 0.1f), () -> tp.isValid() && !tp.isDead() ? tp.getLocation().add(0, 1.1, 0) : null,
                beamBlocks, beamWidths, charge, fire, 0.09, phase >= 2 ? 0.048 : 0.036, 4.5,
                p -> p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 50, 0)), Particle.REVERSE_PORTAL, Sound.BLOCK_BEACON_AMBIENT);
            later(charge + fire + 8, () -> freeze(false));
            return charge + fire + 10;
        }

        /** Vanishes, appears behind a player and slams. */
        int blink() {
            Player tp = randomTarget();
            if (tp == null) return 0;
            dbg("blink");
            freeze(true);
            castT = 14;
            Location from = e.getLocation();
            w.spawnParticle(Particle.PORTAL, from.clone().add(0, 2, 0), 120, 0.8, 2, 0.8, 1.2);
            w.playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
            Particle.DustOptions mag = new Particle.DustOptions(Color.fromRGB(220, 60, 255), 1.6f);
            int hits = phase >= 3 ? 3 : phase >= 2 ? 2 : 1;
            for (int k = 0; k < hits; k++) {
                int d0 = 14 + k * 26;
                later(d0, () -> {
                    Player t = tp.isValid() && !tp.isDead() ? tp : randomTarget();
                    if (t == null) return;
                    Vector back = t.getLocation().getDirection().setY(0);
                    if (back.lengthSquared() < 0.01) back = new Vector(0, 0, 1);
                    Location to = ground(t.getLocation().subtract(back.normalize().multiply(2.6)));
                    if (to.distanceSquared(center) > Math.pow(run.d.arenaRadius - 2, 2)) to = ground(t.getLocation());
                    to.add(0, 0.2, 0);
                    ring(to, 2.4, mag, 20);
                    Location fto = to;
                    later(8, () -> {
                        e.teleport(fto, io.papermc.paper.entity.TeleportFlag.EntityState.RETAIN_PASSENGERS);
                        face(t.getLocation().toVector().subtract(fto.toVector()).setY(0));
                        swingT = 14;
                        w.spawnParticle(Particle.REVERSE_PORTAL, fto.clone().add(0, 2, 0), 80, 0.6, 1.6, 0.6, 0.1);
                        w.playSound(fto, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.7f);
                        later(6, () -> {
                            w.spawnParticle(Particle.EXPLOSION, fto, 3, 1, 0.3, 1, 0);
                            w.playSound(fto, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.3f);
                            for (Player p : targets()) if (p.getLocation().distance(fto) < 3.6) {
                                hurt(p, 9);
                                p.setVelocity(unit(p.getLocation().toVector().subtract(fto.toVector()).setY(0)).multiply(1.1).setY(0.5));
                            }
                        });
                    });
                });
            }
            later(14 + hits * 26 + 10, () -> freeze(false));
            return 14 + hits * 26 + 14;
        }

        /** Homing shulker bullets (levitation). */
        int bullets() {
            List<Player> ts = targets();
            if (ts.isEmpty()) return 0;
            dbg("bullets");
            castT = 26;
            int per = phase >= 2 ? 3 : 2;
            w.playSound(e.getLocation(), Sound.ENTITY_SHULKER_SHOOT, 2f, 0.6f);
            for (int k = 0; k < per; k++) {
                later(6 + k * 8, () -> {
                    for (Player p : targets()) {
                        Location o = model.point("orb" + run.rnd.nextInt(3), 1.6f, 0, 0);
                        org.bukkit.entity.ShulkerBullet b = w.spawn(o, org.bukkit.entity.ShulkerBullet.class, x -> {
                            x.setShooter(e);
                            x.setTarget(p);
                            x.setPersistent(false);
                            x.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
                        });
                        temp.add(b);
                        w.playSound(o, Sound.ENTITY_SHULKER_SHOOT, 1f, 1.2f);
                    }
                });
            }
            return 40;
        }

        /** Dragon breath pools under every player. */
        int breath() {
            List<Player> ts = targets();
            if (ts.isEmpty()) return 0;
            dbg("breath");
            castT = 24;
            w.playSound(e.getLocation(), Sound.ENTITY_ENDER_DRAGON_SHOOT, 2f, 0.7f);
            Particle.DustOptions mag = new Particle.DustOptions(Color.fromRGB(200, 40, 255), 1.5f);
            List<Location> spots = new ArrayList<>();
            for (Player p : ts) spots.add(ground(p.getLocation()));
            if (phase >= 2) for (int i = 0; i < 2; i++) {
                double a = run.rnd.nextDouble() * Math.PI * 2, r = 4 + run.rnd.nextDouble() * (run.d.arenaRadius - 6);
                spots.add(center.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            }
            every(2, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped) {
                        cancel();
                        return;
                    }
                    t += 2;
                    if (t < 22) {
                        for (Location s : spots) ring(s, 2.8, mag, 16);
                        return;
                    }
                    for (Location s : spots) {
                        org.bukkit.entity.AreaEffectCloud c = w.spawn(s.clone().add(0, 0.1, 0), org.bukkit.entity.AreaEffectCloud.class, x -> {
                            x.setParticle(Particle.DRAGON_BREATH, 1.0f);
                            x.setRadius(3.0f);
                            x.setRadiusPerTick(0f);
                            x.setDuration(110);
                            x.setWaitTime(0);
                            x.setReapplicationDelay(18);
                            x.setSource(e);
                            x.setPersistent(false);
                            x.addCustomEffect(new PotionEffect(PotionEffectType.INSTANT_DAMAGE, 1, 0), true);
                            x.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
                        });
                        temp.add(c);
                        w.playSound(s, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 1f, 0.8f);
                    }
                    cancel();
                }
            });
            return 40;
        }

        /** Gravity well: pulls everyone to the centre, then detonates. */
        int rift() {
            dbg("rift");
            castT = 60;
            freeze(true);
            Location c = ground(center).add(0, 0.5, 0);
            for (Player p : targets()) Txt.title(p, "", Txt.PURPLE + "⚠ &fRun from the &lVOID RIFT&r&f!", 100, 1800, 300);
            w.playSound(c, Sound.BLOCK_END_PORTAL_SPAWN, 1.5f, 0.6f);
            BlockDisplay core = display(c.clone().add(0, 1, 0), Material.BLACK_CONCRETE.createBlockData(), 0.2f, 0.2f, 0.2f);
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped) {
                        cancel();
                        return;
                    }
                    t++;
                    float s = Math.min(2.6f, t * 0.05f);
                    if (t % 2 == 0 && core.isValid()) {
                        core.setInterpolationDelay(0);
                        core.setInterpolationDuration(2);
                        Quaternionf q = new Quaternionf().rotationXYZ(t * 0.08f, t * 0.11f, 0);
                        core.setTransformation(new Transformation(new Vector3f(-s / 2, -s / 2, -s / 2).rotate(q), q, new Vector3f(s), new Quaternionf()));
                    }
                    for (int i = 0; i < 4; i++) {
                        double a = t * 0.3 + i * Math.PI / 2, r = 9 - (t % 30) * 0.28;
                        w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(Math.cos(a) * r, 1, Math.sin(a) * r), 2, 0.1, 0.4, 0.1, 0);
                    }
                    if (t < 60) {
                        for (Player p : targets()) {
                            Vector d = c.toVector().subtract(p.getLocation().toVector()).setY(0);
                            double dist = d.length();
                            if (dist < 0.5 || dist > run.d.arenaRadius + 4) continue;
                            p.setVelocity(p.getVelocity().add(d.normalize().multiply(0.085)));
                        }
                        if (t % 10 == 0) w.playSound(c, Sound.BLOCK_PORTAL_AMBIENT, 1.4f, 0.5f + t / 120f);
                        return;
                    }
                    w.spawnParticle(Particle.EXPLOSION_EMITTER, c, 2);
                    w.spawnParticle(Particle.REVERSE_PORTAL, c, 300, 3, 2, 3, 0.4);
                    w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
                    for (Player p : targets()) {
                        double dist = p.getLocation().distance(c);
                        if (dist < 7) {
                            hurt(p, 13 * (1 - dist / 9));
                            p.setVelocity(unit(p.getLocation().toVector().subtract(c.toVector()).setY(0)).multiply(1.4).setY(0.6));
                        }
                    }
                    if (core.isValid()) core.remove();
                    freeze(false);
                    cancel();
                }
            });
            return 75;
        }

        /** End crystals that shield the Herald (half damage) until players smash them. He never heals. */
        int crystals() {
            dbg("crystals");
            int n = phase >= 3 ? 4 : 3, hp = phase >= 3 ? 4 : 3;
            castT = 30;
            w.playSound(e.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 2f, 0.6f);
            for (Player p : targets()) Txt.bar(p, Txt.PURPLE + "✦ &fEnd crystals shield the Herald! &7Break them to hurt him fully.");
            double base = run.rnd.nextDouble() * Math.PI * 2;
            for (int i = 0; i < n; i++) {
                double a = base + i * Math.PI * 2 / n, r = run.d.arenaRadius * 0.62;
                Location at = ground(center.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r)).add(0, 2.2, 0);
                org.bukkit.entity.EnderCrystal ec = w.spawn(at, org.bukkit.entity.EnderCrystal.class, x -> {
                    x.setShowingBottom(false);
                    x.setInvulnerable(true);
                    x.setPersistent(false);
                    x.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
                });
                temp.add(ec);
                crystalHp.put(ec.getUniqueId(), new int[]{hp});
                crystalParts.put(ec.getUniqueId(), new ArrayList<>(List.of(ec)));
                w.spawnParticle(Particle.END_ROD, at, 40, 0.5, 0.8, 0.5, 0.05);
                UUID id = ec.getUniqueId();
                every(1, new BukkitRunnable() {
                    int t;

                    @Override
                    public void run() {
                        if (stopped || !crystalHp.containsKey(id) || !ec.isValid()) {
                            cancel();
                            return;
                        }
                        t++;
                        if (t % 10 == 0) ec.setBeamTarget(e.getLocation().add(0, 3.5, 0));
                        if (t % 20 == 0 && e.isValid() && !e.isDead())
                            w.spawnParticle(Particle.END_ROD, e.getLocation().add(0, 3.5, 0), 6, 0.6, 0.9, 0.6, 0.01);
                        if (t > 600) {
                            shatter(id);
                            cancel();
                        }
                    }
                });
            }
            return 40;
        }

        @Override
        void summon(int n) {
            castT = 20;
            dbg("summon");
            for (int i = 0; i < n; i++) {
                double a = run.rnd.nextDouble() * Math.PI * 2;
                Location at = ground(e.getLocation()).add(Math.cos(a) * 4, 0.1, Math.sin(a) * 4);
                minion(i % 2 == 0 ? EntityType.ENDERMITE : EntityType.ZOMBIE, i % 2 == 0 ? "Void Mite" : "Void Walker", at);
                w.spawnParticle(Particle.REVERSE_PORTAL, at.clone().add(0, 1, 0), 30, 0.3, 0.6, 0.3, 0.05);
            }
        }
    }

    // ======================================================================== Frostfang

    static final class Frostfang extends Boss {
        Frostfang(Run r, Location at) {
            super(r, at, "", BossBar.Color.BLUE);
        }

        @Override String name() { return Txt.BLUE + "&lFROSTFANG, THE FROZEN KING"; }
        @Override String look() { return "frost"; }

        final BlockData[] beamBlocks = {Material.WHITE_CONCRETE.createBlockData(), Material.LIGHT_BLUE_STAINED_GLASS.createBlockData(), Material.CYAN_STAINED_GLASS.createBlockData()};
        final float[] beamWidths = {0.24f, 0.56f, 0.95f};

        @Override
        LivingEntity make(Location at) {
            return w.spawn(at, Stray.class, s -> {
                s.getEquipment().clear();
                ItemStack bow = new ItemStack(Material.BOW);
                bow.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.POWER, 4);
                s.getEquipment().setItemInMainHand(bow);
                AttributeInstance sc = s.getAttribute(Attribute.SCALE);
                if (sc != null) sc.setBaseValue(2.2);
                AttributeInstance sp = s.getAttribute(Attribute.MOVEMENT_SPEED);
                if (sp != null) sp.setBaseValue(0.29);
                AttributeInstance ar = s.getAttribute(Attribute.ARMOR);
                if (ar != null) ar.setBaseValue(8);
            });
        }

        @Override
        void pose() {
            for (int i = 0; i < 3; i++) {
                Model.Part s = model.part("shard" + i);
                if (s == null) continue;
                s.rot.rotationY(ticks * 0.06f + i * 2.094f).rotateZ((float) Math.sin(ticks * 0.05 + i) * 0.12f);
                s.off.set(0, (float) Math.sin(ticks * 0.09 + i * 1.7) * 0.18f, 0);
                if (castT > 0 || aimT > 0) s.scale = 1.25f;
            }
            Model.Part g = model.part("staff_gem");
            if (g != null) {
                g.rot.rotationY(ticks * 0.12f);
                g.scale = aimT > 0 ? 1.35f : 1f + (float) Math.sin(ticks * 0.2) * 0.07f;
            }
            Model.Part r = model.part("robe");
            if (r != null) r.rot.rotationZ((float) Math.sin(ticks * 0.05) * 0.035f);
            if (aimT > 0) rot("arm_l", -0.3f, 0, 0.3f); // only the staff arm points
        }

        @Override
        int ability() {
            String a = pick("spikes", 1, 3, "nova", 1, 3, "beam", 1, 4, "avalanche", 1, 3,
                "blizzard", 2, 2, "summon", 2, 2, "crystals", 2, 3, "prison", 2, 2, "twin", 3, 3);
            return switch (a) {
                case "spikes" -> spikes();
                case "nova" -> nova();
                case "beam" -> beam(false);
                case "twin" -> beam(true);
                case "avalanche" -> avalanche();
                case "blizzard" -> blizzard();
                case "summon" -> {
                    summon(2);
                    yield 25;
                }
                case "crystals" -> crystals();
                default -> prison();
            };
        }

        int beam(boolean twin) {
            Player tp = randomTarget();
            if (tp == null) return 0;
            dbg(twin ? "twin beam" : "beam");
            int charge = 28, fire = twin ? 60 : 50;
            freeze(true);
            aimT = charge + fire + 6;
            w.playSound(e.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 2f, 0.5f);
            for (Player p : targets()) Txt.bar(p, Txt.BLUE + "⚠ &fFrostfang charges a &lFROST BEAM&r&f - keep moving!");
            every(1, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped || t++ > charge + fire + 6 || !tp.isValid()) {
                        lookAt = null;
                        cancel();
                        return;
                    }
                    lookAt = tp.getEyeLocation();
                    face(tp.getLocation().toVector().subtract(e.getLocation().toVector()).setY(0));
                }
            });
            java.util.function.Consumer<Player> chill = p -> {
                p.setFreezeTicks(Math.min(300, p.getFreezeTicks() + 60));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1));
            };
            laser(() -> model.point("staff_gem", 0, 0, 0), () -> tp.isValid() && !tp.isDead() ? tp.getLocation().add(0, 1.1, 0) : null,
                beamBlocks, beamWidths, charge, fire, 0.09, phase >= 2 ? 0.045 : 0.034, 4.0, chill, Particle.SNOWFLAKE, Sound.BLOCK_POWDER_SNOW_STEP);
            if (twin) {
                List<Player> ts = targets();
                Player other = ts.size() > 1 ? ts.get((ts.indexOf(tp) + 1) % ts.size()) : tp;
                double off = other == tp ? 2.8 : 0;
                laser(() -> model.point("eyes", 0, 0, 0.1f), () -> other.isValid() && !other.isDead()
                        ? other.getLocation().add(Math.cos(ticks * 0.07) * off, 1.1, Math.sin(ticks * 0.07) * off) : null,
                    beamBlocks, new float[]{0.18f, 0.4f, 0.7f}, charge, fire, 0.09, 0.03, 3.0, chill, Particle.SNOWFLAKE, Sound.BLOCK_POWDER_SNOW_STEP);
            }
            later(charge + fire + 8, () -> freeze(false));
            return charge + fire + 10;
        }

        int avalanche() {
            dbg("avalanche");
            List<Player> ts = targets();
            if (ts.isEmpty()) return 0;
            List<Location> spots = new ArrayList<>();
            for (int i = 0; i < 6 + phase * 2; i++) {
                Player p = ts.get(run.rnd.nextInt(ts.size()));
                spots.add(ground(p.getLocation()).add((run.rnd.nextDouble() - 0.5) * 7, 0, (run.rnd.nextDouble() - 0.5) * 7));
            }
            castT = 26;
            w.playSound(center, Sound.BLOCK_POWDER_SNOW_BREAK, 2f, 0.4f);
            Particle.DustOptions white = new Particle.DustOptions(Color.fromRGB(230, 245, 255), 1.5f);
            BlockData ice = Material.PACKED_ICE.createBlockData(), tip = Material.BLUE_ICE.createBlockData();
            every(1, new BukkitRunnable() {
                int t;
                final List<BlockDisplay> ds = new ArrayList<>();

                @Override
                public void run() {
                    if (stopped) {
                        cancel();
                        return;
                    }
                    t++;
                    if (t < 24) {
                        for (Location s : spots) {
                            if (t % 2 == 0) ring(s, 1.4, white, 12);
                            w.spawnParticle(Particle.SNOWFLAKE, s.clone().add(0, 8, 0), 2, 0.5, 1, 0.5, 0.01);
                        }
                    } else if (t == 24) {
                        for (Location s : spots) {
                            BlockDisplay a = display(s, ice, 0.55f, 2.6f, 0.55f), b = display(s, tip, 0.3f, 0.9f, 0.3f);
                            a.setTransformation(new Transformation(new Vector3f(-0.275f, 16, -0.275f), new AxisAngle4f(), new Vector3f(0.55f, 2.6f, 0.55f), new AxisAngle4f()));
                            b.setTransformation(new Transformation(new Vector3f(-0.15f, 15.2f, -0.15f), new AxisAngle4f(), new Vector3f(0.3f, 0.9f, 0.3f), new AxisAngle4f()));
                            ds.add(a);
                            ds.add(b);
                        }
                    } else if (t == 25) {
                        for (int i = 0; i < ds.size(); i += 2) {
                            fall(ds.get(i), new Vector3f(-0.275f, 0.4f, -0.275f), new Vector3f(0.55f, 2.6f, 0.55f));
                            fall(ds.get(i + 1), new Vector3f(-0.15f, -0.4f, -0.15f), new Vector3f(0.3f, 0.9f, 0.3f));
                        }
                    } else if (t == 32) {
                        for (Location s : spots) {
                            w.spawnParticle(Particle.BLOCK, s.clone().add(0, 0.5, 0), 30, 0.5, 0.3, 0.5, ice);
                            w.spawnParticle(Particle.SNOWFLAKE, s.clone().add(0, 0.5, 0), 20, 0.6, 0.3, 0.6, 0.05);
                            w.playSound(s, Sound.BLOCK_GLASS_BREAK, 1.2f, 0.6f);
                            for (Player p : targets()) if (p.getLocation().distanceSquared(s) < 1.6 * 1.6) {
                                hurt(p, 8);
                                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 2));
                                p.setFreezeTicks(Math.min(300, p.getFreezeTicks() + 80));
                            }
                        }
                    } else if (t == 55) {
                        for (BlockDisplay d : ds) grow(d, 0.01f, 0.01f, 8);
                    } else if (t >= 65) {
                        for (BlockDisplay d : ds) if (d.isValid()) d.remove();
                        cancel();
                    }
                }
            });
            return 40;
        }

        void fall(BlockDisplay d, Vector3f to, Vector3f size) {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(7);
            d.setTransformation(new Transformation(to, new AxisAngle4f(), size, new AxisAngle4f()));
        }

        int crystals() {
            dbg("crystals");
            int n = phase >= 3 ? 4 : 3, hp = phase >= 3 ? 4 : 3;
            castT = 30;
            w.playSound(e.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 2f, 0.6f);
            for (Player p : targets()) Txt.bar(p, Txt.BLUE + "❄ &fIce crystals! &7Hit them to break them.");
            double base = run.rnd.nextDouble() * Math.PI * 2;
            BlockData shell = Material.LIGHT_BLUE_STAINED_GLASS.createBlockData(), core = Material.SEA_LANTERN.createBlockData();
            for (int i = 0; i < n; i++) {
                double a = base + i * Math.PI * 2 / n, r = run.d.arenaRadius * 0.55;
                Location at = center.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                Location mid = at.clone().add(0, 2.4, 0);
                BlockDisplay sh = display(mid, shell, 1, 1, 1), co = display(mid, core, 1, 1, 1);
                Interaction it = w.spawn(at.clone().add(0, 1.3, 0), Interaction.class, x -> {
                    x.setInteractionWidth(1.5f);
                    x.setInteractionHeight(2.2f);
                    x.setResponsive(true);
                    x.setPersistent(false);
                    x.getPersistentDataContainer().set(run.pl.keyRun, PersistentDataType.INTEGER, run.id);
                });
                temp.add(it);
                crystalHp.put(it.getUniqueId(), new int[]{hp});
                crystalParts.put(it.getUniqueId(), new ArrayList<>(List.of(sh, co, it)));
                w.spawnParticle(Particle.SNOWFLAKE, mid, 40, 0.5, 0.8, 0.5, 0.05);
                UUID id = it.getUniqueId();
                every(1, new BukkitRunnable() {
                    int t;

                    @Override
                    public void run() {
                        if (stopped || !crystalHp.containsKey(id)) {
                            cancel();
                            return;
                        }
                        t++;
                        if (t % 3 == 0) {
                            float sp = t * 0.07f;
                            spin(sh, 1.0f, sp);
                            spin(co, 0.48f, -sp * 1.5f);
                        }
                        if (t % 10 == 0) w.spawnParticle(Particle.SNOWFLAKE, mid, 4, 0.4, 0.4, 0.4, 0.01);
                        if (t % 70 == 35) {
                            Player tgt = null;
                            double bd = 1e9;
                            for (Player p : targets()) {
                                double d = p.getLocation().distanceSquared(mid);
                                if (d < bd) {
                                    bd = d;
                                    tgt = p;
                                }
                            }
                            Player fp = tgt;
                            if (fp != null) laser(() -> mid, () -> fp.isValid() && !fp.isDead() ? fp.getLocation().add(0, 1.0, 0) : null,
                                beamBlocks, new float[]{0.12f, 0.28f, 0.48f}, 18, 14, 0.08, 0.025, 3.0,
                                p -> p.setFreezeTicks(Math.min(300, p.getFreezeTicks() + 50)), Particle.SNOWFLAKE, Sound.BLOCK_POWDER_SNOW_STEP);
                        }
                        if (t > 330) {
                            shatter(id);
                            cancel();
                        }
                    }
                });
            }
            return 40;
        }

        void spin(BlockDisplay d, float size, float a) {
            if (!d.isValid()) return;
            Quaternionf q = new Quaternionf().rotationY(a).rotateX(0.6155f).rotateZ((float) Math.PI / 4);
            Vector3f t = new Vector3f(-size / 2, -size / 2, -size / 2).rotate(q);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(3);
            d.setTransformation(new Transformation(t, q, new Vector3f(size), new Quaternionf()));
        }

        int spikes() {
            dbg("spikes");
            List<Player> ts = targets();
            if (ts.isEmpty()) return 0;
            castT = 14;
            Player tp = ts.get(run.rnd.nextInt(ts.size()));
            Location s = ground(e.getLocation());
            Vector dir = ground(tp.getLocation()).toVector().subtract(s.toVector()).setY(0);
            if (dir.lengthSquared() < 0.01) dir = new Vector(1, 0, 0);
            Vector step = dir.normalize();
            w.playSound(s, Sound.BLOCK_GLASS_BREAK, 1.5f, 0.5f);
            BlockData ice = Material.PACKED_ICE.createBlockData(), blue = Material.BLUE_ICE.createBlockData();
            Set<UUID> hit = new HashSet<>();
            every(2, new BukkitRunnable() {
                int i = 1;

                @Override
                public void run() {
                    if (stopped || i > 16) {
                        cancel();
                        return;
                    }
                    for (int side = -1; side <= 1; side++) {
                        Vector off = new Vector(-step.getZ(), 0, step.getX()).multiply(side * 1.2);
                        Location at = s.clone().add(step.clone().multiply(i * 1.25)).add(off);
                        float h = 1.2f + run.rnd.nextFloat() * 1.6f;
                        BlockDisplay d = display(at, side == 0 ? blue : ice, 0.8f, 0.05f, 0.8f);
                        run.pl.getServer().getScheduler().runTaskLater(run.pl, () -> {
                            if (!d.isValid()) return;
                            d.setInterpolationDelay(0);
                            d.setInterpolationDuration(3);
                            d.setTransformation(new Transformation(new Vector3f(-0.4f, 0, -0.4f), new AxisAngle4f((float) (run.rnd.nextGaussian() * 0.15), 1, 0, 1), new Vector3f(0.8f, h, 0.8f), new AxisAngle4f()));
                        }, 1L);
                        run.pl.getServer().getScheduler().runTaskLater(run.pl, () -> {
                            if (d.isValid()) d.remove();
                        }, 30L);
                        w.spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 0.5, 0), 6, 0.3, 0.4, 0.3, 0.02);
                        for (Player p : targets()) {
                            if (hit.contains(p.getUniqueId())) continue;
                            if (p.getLocation().distanceSquared(at) < 1.4 * 1.4) {
                                hit.add(p.getUniqueId());
                                hurt(p, 7);
                                p.setVelocity(new Vector(0, 0.8, 0));
                                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 1));
                            }
                        }
                    }
                    w.playSound(s.clone().add(step.clone().multiply(i * 1.25)), Sound.BLOCK_GLASS_PLACE, 0.8f, 0.6f);
                    i++;
                }
            });
            return 40;
        }

        int nova() {
            dbg("nova");
            castT = 14;
            Location c = e.getLocation();
            w.playSound(c, Sound.ENTITY_PLAYER_HURT_FREEZE, 2f, 0.5f);
            w.spawnParticle(Particle.SNOWFLAKE, c.clone().add(0, 1.5, 0), 200, 4, 1, 4, 0.1);
            w.spawnParticle(Particle.ITEM_SNOWBALL, c.clone().add(0, 1, 0), 80, 3, 0.5, 3, 0.1);
            for (Player p : targets()) {
                double d = p.getLocation().distance(c);
                if (d > 8.5) continue;
                hurt(p, 8 - d * 0.5);
                p.setFreezeTicks(Math.min(300, p.getFreezeTicks() + 160));
                Vector v = p.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (v.lengthSquared() < 0.01) v = new Vector(0, 0, 1);
                p.setVelocity(unit(v).multiply(1.3).setY(0.5));
            }
            return 15;
        }

        int blizzard() {
            dbg("blizzard");
            castT = 25;
            w.playSound(center, Sound.WEATHER_RAIN_ABOVE, 2f, 0.5f);
            for (Player p : targets()) Txt.title(p, "", Txt.BLUE + "❄ &fBLIZZARD &7- keep moving!", 100, 1500, 300);
            every(5, new BukkitRunnable() {
                int t;

                @Override
                public void run() {
                    if (stopped || t++ > 24) {
                        cancel();
                        return;
                    }
                    for (Player p : targets()) {
                        w.spawnParticle(Particle.SNOWFLAKE, p.getLocation().add(0, 2.5, 0), 30, 2.5, 1, 2.5, 0.05);
                        p.setFreezeTicks(Math.min(300, p.getFreezeTicks() + 14));
                        if (t % 4 == 0) {
                            hurt(p, 1.5);
                            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 0));
                        }
                    }
                }
            });
            return 30;
        }

        int prison() {
            dbg("prison");
            List<Player> ts = targets();
            if (ts.isEmpty()) return 0;
            castT = 15;
            Player p = ts.get(run.rnd.nextInt(ts.size()));
            Location l = p.getLocation();
            BlockData ice = Material.ICE.createBlockData();
            List<BlockDisplay> cage = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                cage.add(display(l.clone().add(Math.cos(a) * 0.9, 0, Math.sin(a) * 0.9), ice, 0.5f, 2.4f, 0.5f));
            }
            cage.add(display(l.clone().add(0, 2.2, 0), ice, 1.8f, 0.4f, 1.8f));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 6));
            p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 200));
            p.setFreezeTicks(Math.min(300, p.getFreezeTicks() + 120));
            hurt(p, 4);
            w.playSound(l, Sound.BLOCK_GLASS_PLACE, 1.5f, 0.5f);
            Txt.title(p, "", Txt.BLUE + "❄ &fYou are frozen!", 50, 1500, 300);
            run.pl.getServer().getScheduler().runTaskLater(run.pl, () -> {
                for (BlockDisplay d : cage) if (d.isValid()) {
                    w.spawnParticle(Particle.BLOCK, d.getLocation().add(0, 1, 0), 20, 0.3, 0.6, 0.3, ice);
                    d.remove();
                }
                w.playSound(l, Sound.BLOCK_GLASS_BREAK, 1.5f, 0.8f);
            }, 60L);
            return 20;
        }

        @Override
        void summon(int n) {
            castT = 20;
            dbg("summon");
            for (int i = 0; i < n; i++) {
                double a = run.rnd.nextDouble() * Math.PI * 2;
                Location at = ground(e.getLocation()).add(Math.cos(a) * 4, 0.1, Math.sin(a) * 4);
                minion(i % 2 == 0 ? EntityType.STRAY : EntityType.ZOMBIE, i % 2 == 0 ? "Frost Archer" : "Frozen Ghoul", at);
            }
            w.playSound(e.getLocation(), Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1.5f, 1.2f);
        }
    }
}
