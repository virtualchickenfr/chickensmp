package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A relic weapon in the off hand hangs on the player's back. The item model itself is empty in the off hand (resource
 * pack), this class shows an item display on the back instead.
 * The display is never a real passenger (players with passengers can't be teleported): the server only keeps it near the
 * player, the clients get a mount packet ({@link BackPackets}), so it sticks to the body without any delay.
 */
final class BackWeapons {
    /** angle = turn on the back in degrees (0 = upright as drawn), scale, x = to the player's left, y = up, z = depth. */
    private record Fit(float angle, float scale, float x, float y, float z) {}

    private static Fit fit(Relic r) {
        return switch (r) {
            case EMBERREAPER, VOIDREAPER -> new Fit(35, .62f, 0f, .10f, .26f);
            case WARDENBREAKER -> new Fit(35, .56f, 0f, .08f, .33f);
            case ICEBREAKER -> new Fit(35, .56f, 0f, .08f, .27f);
            case BLIZZARD_STAFF, SINGULARITY -> new Fit(35, .58f, 0f, .08f, .30f);
            case WINTERPIERCER -> new Fit(35, .62f, 0f, .08f, .25f);
            case VOIDSTRING -> new Fit(35, .55f, 0f, .02f, .25f);
            case CINDER_FANG -> new Fit(215, .5f, 0f, 0f, .24f);
            case RIFTBLADE -> new Fit(215, .56f, 0f, .02f, .24f);
            case TRINITY -> new Fit(215, .56f, 0f, .02f, .26f);
            default -> null;
        };
    }

    private static final class Back {
        ItemDisplay d;
        Relic relic;
        double lx, lz;
        float body, sentBody = 999;
        boolean sneak, self = true;
    }

    private final Dungeons pl;
    private final Map<UUID, Back> backs = new HashMap<>();
    private final Map<Integer, Integer> byPlayer = new ConcurrentHashMap<>(); // player entity id -> display id
    private final Set<Integer> ids = ConcurrentHashMap.newKeySet();
    private final BackPackets packets;
    private final BukkitTask task;
    private long tick;

    BackWeapons(Dungeons pl) {
        this.pl = pl;
        packets = Bukkit.getPluginManager().isPluginEnabled("packetevents") ? new BackPackets(this) : null;
        task = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 20L, 1L);
    }

    boolean isDisplay(int id) {
        return ids.contains(id);
    }

    /** Display on the back of the player with this entity id, or null. */
    Integer displayOf(int playerId) {
        return byPlayer.get(playerId);
    }

    private Relic wanted(Player p) {
        if (!pl.relics.enabled || !pl.relics.onBack) return null;
        Relic r = Relic.of(p.getInventory().getItemInOffHand());
        if (r == null || r.helmet() || Relics.flying(p.getInventory().getItemInOffHand())) return null;
        if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR || p.hasPotionEffect(PotionEffectType.INVISIBILITY) || p.isInvisible()) return null;
        Pose s = p.getPose();
        return s == Pose.STANDING || s == Pose.SNEAKING ? r : null;
    }

    private void tick() {
        tick++;
        for (UUID u : new ArrayList<>(backs.keySet())) if (Bukkit.getPlayer(u) == null) remove(u);
        for (Player p : Bukkit.getOnlinePlayers()) {
            Relic r = wanted(p);
            Back b = backs.get(p.getUniqueId());
            if (r == null) {
                if (b != null) remove(p.getUniqueId());
                continue;
            }
            Location l = p.getLocation();
            if (b != null && (b.relic != r || !b.d.isValid() || b.d.getWorld() != p.getWorld() || b.d.getLocation().distanceSquared(l) > 400)) {
                remove(p.getUniqueId());
                b = null;
            }
            boolean fresh = b == null;
            if (fresh) {
                b = new Back();
                b.relic = r;
                b.lx = l.getX();
                b.lz = l.getZ();
                b.body = l.getYaw();
                b.d = spawn(p, r);
                ids.add(b.d.getEntityId());
                byPlayer.put(p.getEntityId(), b.d.getEntityId());
                backs.put(p.getUniqueId(), b);
            }
            body(p, b, l);
            if (fresh || Math.abs(wrap(b.body - b.sentBody)) > 0.7f || b.sneak != (p.getPose() == Pose.SNEAKING)) pose(p, b, fresh);
            Location at = l.clone().add(0, p.getHeight(), 0);
            at.setYaw(0);
            at.setPitch(0);
            if (b.d.getLocation().distanceSquared(at) > 1.0E-4) b.d.teleport(at);
            boolean self = l.getPitch() > -50 && l.getPitch() < 38; // not in his own view when he looks down or up
            if (fresh || tick % 10 == 0 || self != b.self) {
                b.self = self;
                for (Player v : Bukkit.getOnlinePlayers()) {
                    boolean see = v == p ? self : v.getWorld() == p.getWorld() && v.canSee(p);
                    if (see) v.showEntity(pl, b.d);
                    else v.hideEntity(pl, b.d);
                }
                if (packets != null) {
                    packets.send(p, b.d);
                    ItemDisplay d = b.d;
                    Bukkit.getScheduler().runTaskLater(pl, () -> { if (d.isValid() && p.isOnline()) packets.send(p, d); }, 2L);
                }
            } else if (packets != null && tick % 5 == 0) packets.send(p, b.d);
        }
    }

    /** The same body turn the clients work out for other players (LivingEntity#tickHeadTurn). */
    private void body(Player p, Back b, Location l) {
        double dx = l.getX() - b.lx, dz = l.getZ() - b.lz;
        b.lx = l.getX();
        b.lz = l.getZ();
        float yaw = l.getYaw(), to = b.body;
        if (p.isInsideVehicle()) {
            b.body = yaw;
            return;
        }
        double m = dx * dx + dz * dz;
        if (m > 0.0025 && m < 25) {
            float way = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f, off = Math.abs(wrap(yaw) - way);
            to = off > 95 && off < 265 ? way - 180 : way;
        }
        b.body += wrap(to - b.body) * 0.3f;
        float h = wrap(yaw - b.body);
        if (Math.abs(h) > 50) b.body += h - Math.signum(h) * 50;
    }

    private static float wrap(float a) {
        a %= 360;
        return a >= 180 ? a - 360 : a < -180 ? a + 360 : a;
    }

    private void pose(Player p, Back b, boolean fresh) {
        boolean sneak = p.getPose() == Pose.SNEAKING;
        b.sneak = sneak;
        b.sentBody = b.body;
        Fit f = fit(b.relic);
        // the mount point is the top of the hitbox; sneaking bends the body half a radian forward
        float lean = sneak ? .5f : 0f, y = sneak ? -.56f : -.72f, z = sneak ? -.13f : 0f;
        Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(-b.body)), rot = new Quaternionf(turn).rotateX(lean);
        Vector3f off = new Quaternionf().rotateX(lean).transform(new Vector3f(f.x, f.y, -f.z)).add(0, y, z);
        if (packets == null) off.y += 0;
        b.d.setInterpolationDelay(0);
        b.d.setInterpolationDuration(fresh ? 0 : 2);
        b.d.setTransformation(new Transformation(turn.transform(off), rot.rotateZ((float) Math.toRadians(f.angle)), new Vector3f(f.scale), new Quaternionf()));
    }

    private ItemDisplay spawn(Player p, Relic r) {
        Location l = p.getLocation().add(0, p.getHeight(), 0);
        l.setYaw(0);
        l.setPitch(0);
        boolean was = pl.spawning;
        pl.spawning = true;
        try {
            return p.getWorld().spawn(l, ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setVisibleByDefault(false);
                d.setItemStack(Relic.modelItem(r.id()));
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(packets == null ? 1 : 0);
                d.setViewRange(0.7f);
                d.addScoreboardTag("relic_back");
            });
        } finally {
            pl.spawning = was;
        }
    }

    private void remove(UUID u) {
        Back b = backs.remove(u);
        if (b == null) return;
        int id = b.d.getEntityId();
        byPlayer.values().removeIf(x -> x == id);
        b.d.remove();
        Bukkit.getScheduler().runTaskLater(pl, () -> ids.remove(id), 20L);
    }

    void stop() {
        task.cancel();
        for (Back b : backs.values()) b.d.remove();
        backs.clear();
        byPlayer.clear();
        if (packets != null) packets.close();
        for (org.bukkit.World w : Bukkit.getWorlds()) for (Entity e : w.getEntitiesByClass(ItemDisplay.class)) if (e.getScoreboardTags().contains("relic_back")) e.remove();
    }
}
