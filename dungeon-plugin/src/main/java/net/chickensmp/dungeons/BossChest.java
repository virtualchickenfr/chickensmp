package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The boss chest: falls from the ceiling into the arena, shakes, bursts open, and one item per player rises out of it,
 * spins through the relics of the dungeon like a slot machine and stops on what the player gets. Everyone around sees it.
 */
final class BossChest extends BukkitRunnable {
    /** relic == null: bonus loot */
    record Prize(UUID player, String name, Relic relic, ItemStack item) {}

    static final int FALL = 16, SHAKE = 44, OPEN = 10, RISE = 14, REEL = 62, HOLD = 56, FLY = 9;
    static final int TOTAL = FALL + SHAKE + OPEN + RISE + REEL + HOLD + FLY + 6;
    private static final float SC = 1.7f, DROP = 20f;

    private final Dungeons pl;
    private final World w;
    private final Location c;
    private final String style;
    private final List<Prize> prizes;
    private final int runId;
    private final Runnable onDone;
    private final Random rnd = new Random();
    private final List<Entity> all = new ArrayList<>();
    private final List<Slot> slots = new ArrayList<>();
    private final List<Relic> pool = new ArrayList<>();
    private ItemDisplay base, lid;
    private final List<BlockDisplay> beam = new ArrayList<>();
    private int t;

    private final class Slot {
        final Prize z;
        final double side;
        ItemDisplay d;
        TextDisplay label;
        int next, step;
        boolean shown;
        float spin;

        Slot(Prize z, double side) {
            this.z = z;
            this.side = side;
        }
    }

    BossChest(Dungeons pl, Location center, Vector front, String style, List<Prize> prizes, int runId, Runnable onDone) {
        this.pl = pl;
        this.w = center.getWorld();
        this.style = style;
        this.prizes = prizes;
        this.runId = runId;
        this.onDone = onDone;
        Vector f = front.clone().setY(0);
        if (f.lengthSquared() < 0.01) f = new Vector(0, 0, -1);
        c = center.clone();
        c.setDirection(f.normalize().multiply(-1)); // item displays show their front against the view direction
        c.setPitch(0);
        for (Relic r : Relic.values()) if (r.theme.equals(style) || r.theme.equals("any")) pool.add(r);
    }

    void begin() {
        runTaskTimer(pl, 0L, 1L);
    }

    // ------------------------------------------------------------------ parts

    private int rgb() {
        return style.equals("frost") ? 0x7CD0FF : style.equals("void") ? 0xDC4DFF : 0xFF8A10;
    }

    private Particle particle() {
        return style.equals("frost") ? Particle.SNOWFLAKE : style.equals("void") ? Particle.REVERSE_PORTAL : Particle.FLAME;
    }

    private <T extends Display> T own(T d) {
        d.setPersistent(false);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setViewRange(3f);
        d.getPersistentDataContainer().set(pl.keyRun, PersistentDataType.INTEGER, runId);
        all.add(d);
        return d;
    }

    private ItemDisplay item(Location at, ItemStack it) {
        ItemDisplay d = w.spawn(at, ItemDisplay.class, x -> {
            x.setItemStack(it);
            x.setTeleportDuration(1);
            x.setTransformationMatrix(new Matrix4f().scale(0.01f));
        });
        return own(d);
    }

    /** Poses the whole chest: tilt around z, squash (1 = normal), lid angle in degrees. */
    private void chest(float tilt, float squash, float open, int ticks) {
        float sx = SC * (2 - squash), sy = SC * squash;
        for (ItemDisplay d : List.of(base, lid)) {
            Matrix4f m = new Matrix4f().rotateZ(tilt);
            if (d == base) m.translate(0, 2.4f / 16 * sy, 0).scale(sx, sy, sx);
            else m.translate(0, 13.4f / 16 * sy, 8.5f / 16 * sx).rotateX((float) Math.toRadians(open)).scale(sx, sy, sx);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(ticks);
            d.setTransformationMatrix(m);
        }
    }

    private void light(float width, float height, int ticks) {
        float[] k = {0.35f, 0.7f, 1f};
        for (int i = 0; i < beam.size(); i++) {
            BlockDisplay b = beam.get(i);
            float wd = Math.max(0.001f, width * k[i]);
            b.setInterpolationDelay(0);
            b.setInterpolationDuration(ticks);
            b.setTransformation(new Transformation(new Vector3f(-wd / 2, 0, -wd / 2), new AxisAngle4f(), new Vector3f(wd, Math.max(0.001f, height), wd), new AxisAngle4f()));
        }
    }

    private void sound(Sound s, float vol, float pitch) {
        w.playSound(c, s, vol, pitch);
    }

    // ------------------------------------------------------------------ time line

    @Override
    public void run() {
        if (w.getPlayers().isEmpty()) {
            finish();
            return;
        }
        if (t == 0) start();
        if (t <= FALL) fall();
        else if (t < FALL + SHAKE) shake(t - FALL);
        else if (t == FALL + SHAKE) open();
        int r = t - FALL - SHAKE;
        if (r > 0) glow(r);
        if (r >= 4) for (Slot s : slots) reel(s, r - 4);
        if (++t > TOTAL) finish();
    }

    private void start() {
        Location top = c.clone().add(0, DROP, 0);
        base = item(top, Relic.modelItem("chest_" + style + "_base"));
        lid = item(top, Relic.modelItem("chest_" + style + "_lid"));
        chest(0.25f, 1f, 0, 0);
        sound(Sound.ENTITY_WITHER_SHOOT, 1.4f, 0.5f);
        sound(Sound.ITEM_TRIDENT_RIPTIDE_3, 1.2f, 0.6f);
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            Relics.dust(c.clone().add(Math.cos(a) * 3, 0.15, Math.sin(a) * 3), rgb(), 1.6f, 1, 0);
        }
    }

    private void fall() {
        float k = t / (float) FALL;
        double y = DROP * (1 - k * k);
        Location l = c.clone().add(0, y, 0);
        base.teleport(l);
        lid.teleport(l);
        chest(0.25f * (1 - k), 1.08f, 0, 1);
        w.spawnParticle(particle(), l.clone().add(0, 1.6, 0), 12, 0.7, 0.6, 0.7, 0.03);
        Relics.dust(l.clone().add(0, 2, 0), rgb(), 2f, 6, 0.6);
        if (t < FALL) return;
        // impact
        chest(0, 0.72f, 0, 1);
        sound(Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.6f, 0.6f);
        sound(Sound.BLOCK_ANVIL_LAND, 0.8f, 0.5f);
        sound(Sound.ENTITY_GENERIC_EXPLODE, 0.9f, 0.7f);
        w.spawnParticle(Particle.EXPLOSION, c.clone().add(0, 0.5, 0), 4, 1.2, 0.2, 1.2, 0);
        w.spawnParticle(Particle.BLOCK, c.clone().add(0, 0.2, 0), 120, 1.6, 0.2, 1.6, c.clone().add(0, -0.5, 0).getBlock().getBlockData());
        for (int ring = 0; ring < 3; ring++) {
            int g = ring;
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                for (int i = 0; i < 6 + g * 4; i++) {
                    double a = 2 * Math.PI * i / (6 + g * 4) + g * 0.5, rr = 2.2 + g * 1.3;
                    Location at = Relics.ground(c.clone().add(Math.cos(a) * rr, 0, Math.sin(a) * rr));
                    if (at != null) pl.relics.debris(at, a, style);
                }
            }, g * 2L);
        }
        for (Player p : w.getPlayers()) {
            Vector v = p.getLocation().toVector().subtract(c.toVector()).setY(0);
            if (v.length() < 4) p.setVelocity((v.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : v.normalize()).multiply(0.7).setY(0.38));
        }
    }

    private void shake(int s) {
        if (s == 2) chest(0, 1.14f, 0, 3);
        if (s == 5) chest(0, 1f, 0, 3);
        for (int k = 0; k < 3; k++) {
            int at = 14 + k * 10;
            float a = 0.05f + k * 0.03f;
            if (s == at) {
                chest(a, 1f, 3 + k * 4, 2);
                sound(Sound.BLOCK_CHEST_LOCKED, 1.4f, 0.6f + k * 0.15f);
                sound(style.equals("frost") ? Sound.BLOCK_GLASS_HIT : style.equals("void") ? Sound.BLOCK_AMETHYST_BLOCK_RESONATE : Sound.BLOCK_BASALT_BREAK, 1.4f, 0.6f + k * 0.2f);
                w.spawnParticle(particle(), c.clone().add(0, 1.9, 0), 20 + k * 20, 0.9, 0.2, 0.6, 0.05);
            } else if (s == at + 2) chest(-a, 1f, 3 + k * 4, 2);
            else if (s == at + 4) chest(a * 0.6f, 1f, 1, 2);
            else if (s == at + 6) chest(0, 1f, 0, 2);
        }
        for (int i = 0; i < 2; i++) {
            double a = s * 0.32 + i * Math.PI, r = 2.4 - s * 0.02;
            Location l = c.clone().add(Math.cos(a) * r, 0.2 + s * 0.05, Math.sin(a) * r);
            Relics.dust(l, rgb(), 1.4f, 2, 0.03);
            w.spawnParticle(particle(), l, 1, 0, 0, 0, 0);
        }
    }

    private void open() {
        chest(0, 1f, 118, 6);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (lid.isValid()) chest(0, 1f, 102, 5);
        }, 7L);
        sound(Sound.BLOCK_ENDER_CHEST_OPEN, 1.6f, 0.7f);
        sound(Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.4f, 0.8f);
        sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
        w.spawnParticle(Particle.FLASH, c.clone().add(0, 2.2, 0), 1, 0, 0, 0, 0, Color.fromRGB(rgb()));
        w.spawnParticle(particle(), c.clone().add(0, 2.2, 0), 120, 0.7, 0.3, 0.4, 0.22);
        Material[] glass = style.equals("frost") ? new Material[]{Material.WHITE_STAINED_GLASS, Material.LIGHT_BLUE_STAINED_GLASS, Material.LIGHT_BLUE_STAINED_GLASS}
            : style.equals("void") ? new Material[]{Material.PINK_STAINED_GLASS, Material.MAGENTA_STAINED_GLASS, Material.PURPLE_STAINED_GLASS}
            : new Material[]{Material.YELLOW_STAINED_GLASS, Material.ORANGE_STAINED_GLASS, Material.ORANGE_STAINED_GLASS};
        Location at = c.clone().add(0, 2, 0);
        at.setYaw(0);
        for (Material m : glass) beam.add(own(w.spawn(at, BlockDisplay.class, x -> {
            x.setBlock(m.createBlockData());
            x.setTransformationMatrix(new Matrix4f().scale(0.001f));
        })));
        Bukkit.getScheduler().runTaskLater(pl, () -> light(1.3f, 16f, 6), 1L);
        // one floating slot per player, side by side above the chest
        Vector look = c.getDirection(), right = new Vector(-look.getZ(), 0, look.getX());
        int n = prizes.size();
        for (int i = 0; i < n; i++) {
            Slot s = new Slot(prizes.get(i), (i - (n - 1) / 2.0) * 2.5);
            Location l = c.clone().add(0, 1.8, 0);
            l.setYaw(0);
            s.d = item(l, Relic.modelItem(pool.get(rnd.nextInt(pool.size())).id()));
            s.d.setTeleportDuration(RISE);
            slots.add(s);
            Vector off = right.clone().multiply(s.side).add(look.clone().multiply(-0.9));
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                if (s.d.isValid()) s.d.teleport(l.clone().add(off).add(0, 1.35, 0));
            }, 3L);
        }
    }

    private void glow(int r) {
        if (r == 12) light(0.9f, 14f, 10);
        if (r == TOTAL - FALL - SHAKE - 20) light(0f, 14f, 12);
        if (r % 2 == 0 && r < TOTAL - FALL - SHAKE - 20) w.spawnParticle(particle(), c.clone().add(0, 2, 0), 4, 0.8, 0.2, 0.4, 0.04);
    }

    private static Quaternionf turn(float a) {
        return new Quaternionf().rotateY(a);
    }

    private float size(ItemStack it, Relic r) {
        return r == null ? 1f : r.helmet() ? 0.75f : 0.72f;
    }

    private void reel(Slot s, int r) {
        if (s.d == null || !s.d.isValid()) return;
        s.spin += s.shown ? 0.09f : 0.2f;
        int end = RISE + REEL;
        if (r < end) {
            float grow = Math.min(1, r / (float) RISE);
            if (r >= s.next) {
                Relic show = pool.get(s.step++ % pool.size());
                s.d.setItemStack(Relic.modelItem(show.id()));
                float k = r / (float) end;
                s.next = r + 2 + (int) (k * k * k * 11);
                Player p = Bukkit.getPlayer(s.z.player());
                if (p != null && p.getWorld() == w) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, 0.8f + k);
            }
            Relics.pose(s.d, new Vector3f(), turn(s.spin), 0.68f * grow, 1);
            return;
        }
        if (!s.shown) {
            reveal(s);
            return;
        }
        int h = r - end;
        if (h < HOLD) {
            float punch = h < 4 ? 1.45f : h < 8 ? 0.92f : 1f + (float) Math.sin(h * 0.18) * 0.03f;
            Relics.pose(s.d, new Vector3f(0, (float) Math.sin(h * 0.12) * 0.08f, 0), turn(s.spin), size(s.z.item(), s.z.relic()) * punch, h < 8 ? 3 : 1);
            if (h == 12) s.d.setGlowing(false); // the outline is only a flash, after that you see the model itself
            if (s.z.relic() != null && h % 2 == 0) {
                double a = h * 0.35;
                for (int i = 0; i < 2; i++) w.spawnParticle(Particle.DUST, s.d.getLocation().add(Math.cos(a + i * Math.PI) * 0.95, -0.7 + (h % 28) * 0.055, Math.sin(a + i * Math.PI) * 0.95), 1, 0, 0, 0, 0,
                    new Particle.DustOptions(s.z.relic().rarity.rgb, 1.1f));
            }
            return;
        }
        if (h == HOLD) {
            if (s.label != null) s.label.remove();
            Player p = Bukkit.getPlayer(s.z.player());
            s.d.setTeleportDuration(FLY - 1);
            if (p != null && p.getWorld() == w) {
                Location to = p.getLocation().add(0, 1, 0);
                to.setYaw(0);
                to.setPitch(0);
                s.d.teleport(to);
            }
            Relics.pose(s.d, new Vector3f(), turn(s.spin + 2.5f), 0.12f, FLY - 1);
        } else if (h == HOLD + FLY) {
            s.d.remove();
            Player p = Bukkit.getPlayer(s.z.player());
            if (p != null) {
                p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 0.8f);
                p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1f, 1.2f);
                if (runId >= 0) pl.relics.givePending(p);
            }
        }
    }

    private void reveal(Slot s) {
        s.shown = true;
        Relic rel = s.z.relic();
        Location l = s.d.getLocation();
        s.d.setItemStack(rel != null ? Relic.modelItem(rel.id()) : s.z.item().asQuantity(1));
        String name = rel != null ? rel.display() : "&f&l" + (s.z.item().getAmount() > 1 ? s.z.item().getAmount() + "x " : "") + pretty(s.z.item());
        s.label = own(w.spawn(l.clone().add(0, rel == null ? 0.8 : 1.2, 0), TextDisplay.class, x -> {
            x.setBillboard(Display.Billboard.CENTER);
            x.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            x.setShadowed(true);
            x.text(Txt.c(name + "\n" + (rel != null ? rel.rarity.col + rel.rarity.title + " relic" : "&7Bonus loot") + "\n&f" + s.z.name()));
            x.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.85f), new AxisAngle4f()));
        }));
        Player p = Bukkit.getPlayer(s.z.player());
        if (rel == null) {
            w.playSound(l, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
            w.spawnParticle(Particle.CRIT, l, 30, 0.3, 0.3, 0.3, 0.3);
            return;
        }
        s.d.setGlowing(true);
        s.d.setGlowColorOverride(rel.rarity.rgb);
        w.spawnParticle(Particle.FLASH, l, 1, 0, 0, 0, 0, rel.rarity.rgb);
        w.spawnParticle(Particle.FIREWORK, l, 70, 0.1, 0.1, 0.1, 0.22);
        w.spawnParticle(Particle.DUST, l, 60, 0.7, 0.9, 0.7, 0, new Particle.DustOptions(rel.rarity.rgb, 1.8f));
        w.playSound(l, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.4f, 1f);
        w.playSound(l, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.4f, 1f);
        if (rel.rarity.ordinal() >= Relic.Rarity.LEGENDARY.ordinal()) {
            w.strikeLightningEffect(c.clone().add(0, 0.2, 0));
            w.playSound(l, Sound.ITEM_TOTEM_USE, 0.8f, 1f);
            w.spawnParticle(Particle.TOTEM_OF_UNDYING, l, 90, 0.4, 0.6, 0.4, 0.5);
        }
        if (p != null && p.getWorld() == w) Txt.title(p, "", rel.display() + " &7┃ " + rel.rarity.col + rel.rarity.title, 100, 2600, 600);
        if (runId >= 0 && rel.rarity.ordinal() >= pl.relics.broadcastFrom.ordinal())
            Bukkit.broadcast(Txt.c(Txt.prefix + "&#00FC99" + s.z.name() + " &fgot the " + rel.rarity.col + rel.title + " &ffrom a boss chest."));
    }

    static String pretty(ItemStack it) {
        StringBuilder b = new StringBuilder();
        for (String s : it.getType().name().toLowerCase(java.util.Locale.ROOT).split("_")) b.append(b.isEmpty() ? "" : " ").append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        return b.toString();
    }

    void finish() {
        try {
            cancel();
        } catch (IllegalStateException ignored) {
        }
        for (Entity e : all) if (e.isValid()) e.remove();
        all.clear();
        if (onDone != null) onDone.run();
    }
}
