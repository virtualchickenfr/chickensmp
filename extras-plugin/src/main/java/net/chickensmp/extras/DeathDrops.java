package net.chickensmp.extras;

import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Items of a dead player stay inside a small square around the place of death and explosions neither destroy nor move them. */
final class DeathDrops implements Listener {
    private static final class Spot {
        final double x, z;
        double y;
        Spot(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    }

    private final Extras pl;
    private final NamespacedKey key; // "x;z" = middle of the square
    private final Map<Item, Spot> items = new HashMap<>();

    DeathDrops(Extras pl) {
        this.pl = pl;
        key = new NamespacedKey(pl, "death_drop");
        for (World w : Bukkit.getWorlds()) for (Item i : w.getEntitiesByClass(Item.class)) load(i);
        Bukkit.getScheduler().runTaskTimer(pl, this::hold, 1L, 1L);
    }

    private boolean on() { return pl.getConfig().getBoolean("death-drops.enabled", true); }
    private double half() { return Math.max(0.5, pl.getConfig().getDouble("death-drops.size", 2) / 2); }
    private boolean ours(Entity e) { return e instanceof Item && e.getPersistentDataContainer().has(key, PersistentDataType.STRING); }

    private void track(Item i, double x, double z) {
        i.getPersistentDataContainer().set(key, PersistentDataType.STRING, x + ";" + z);
        items.put(i, new Spot(x, i.getY(), z));
    }

    private void load(Item i) {
        String s = i.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (s == null) return;
        try {
            String[] a = s.split(";");
            items.put(i, new Spot(Double.parseDouble(a[0]), i.getY(), Double.parseDouble(a[1])));
        } catch (RuntimeException ex) { i.getPersistentDataContainer().remove(key); }
    }

    /** Last one: other plugins have decided what drops. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        if (!on() || e.getDrops().isEmpty()) return;
        Player p = e.getEntity();
        Location at = p.getLocation().add(0, 0.3, 0);
        World w = at.getWorld();
        List<ItemStack> drops = new ArrayList<>(e.getDrops());
        List<Vector> places = places(at, half());
        e.getDrops().clear();
        Collections.shuffle(places);
        int n = 0;
        for (ItemStack it : drops) {
            if (it == null || it.isEmpty()) continue;
            Vector v = places.get(n++ % places.size());
            w.dropItem(new Location(w, v.getX(), v.getY(), v.getZ()), it, i -> {
                i.setVelocity(new Vector());
                i.setPickupDelay(40);
                track(i, at.getX(), at.getZ());
            });
        }
    }

    /** Places inside the square that can be reached from the middle and are not over a deeper hole than the others. */
    private List<Vector> places(Location at, double half) {
        World w = at.getWorld();
        Map<Vector, Double> depth = new LinkedHashMap<>();
        double best = Double.MAX_VALUE;
        List<double[]> tries = new ArrayList<>();
        tries.add(new double[]{0, 0});
        for (double a : new double[]{-0.75, -0.25, 0.25, 0.75}) for (double b : new double[]{-0.75, -0.25, 0.25, 0.75})
            tries.add(new double[]{(a + rnd()) * half, (b + rnd()) * half});
        for (double[] o : tries) {
            Vector dir = new Vector(o[0], 0, o[1]);
            double len = dir.length();
            if (len > 0.01 && w.rayTraceBlocks(at, dir.clone().normalize(), len + 0.13, FluidCollisionMode.NEVER, true) != null) continue;
            Location l = at.clone().add(dir);
            RayTraceResult down = w.rayTraceBlocks(l, new Vector(0, -1, 0), 400, FluidCollisionMode.ALWAYS, true);
            double d = down == null ? 1000 : l.getY() - down.getHitPosition().getY();
            depth.put(l.toVector(), d);
            best = Math.min(best, d);
        }
        List<Vector> out = new ArrayList<>();
        for (Map.Entry<Vector, Double> en : depth.entrySet()) if (en.getValue() <= best + 1.01) out.add(en.getKey());
        if (out.isEmpty()) out.add(at.toVector());
        return out;
    }

    private static double rnd() { return ThreadLocalRandom.current().nextDouble(-0.12, 0.12); }

    /** Whatever pushes them (explosion, wind charge, water): they stay in the square and don't fly up. */
    private void hold() {
        if (items.isEmpty()) return;
        double half = half();
        for (Iterator<Map.Entry<Item, Spot>> it = items.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Item, Spot> en = it.next();
            Item i = en.getKey();
            Spot s = en.getValue();
            if (!i.isValid()) { it.remove(); continue; }
            Location l = i.getLocation();
            double x = Math.clamp(l.getX(), s.x - half, s.x + half), z = Math.clamp(l.getZ(), s.z - half, s.z + half);
            double y = l.getY() > s.y + 0.3 ? s.y : l.getY();
            Vector v = i.getVelocity();
            boolean fast = v.getY() > 0.12 || v.getX() * v.getX() + v.getZ() * v.getZ() > 0.04;
            if (x != l.getX() || z != l.getZ() || y != l.getY()) {
                Location to = new Location(l.getWorld(), x, y, z);
                Vector dir = to.toVector().subtract(l.toVector());
                // a piston has put a block between: leave it where it is
                if (dir.length() < 0.001 || l.getWorld().rayTraceBlocks(l.clone().add(0, 0.05, 0), dir.clone().normalize(), dir.length(), FluidCollisionMode.NEVER, true) == null) {
                    i.teleport(to);
                    i.setVelocity(new Vector(0, Math.min(0, v.getY()), 0));
                    s.y = y;
                    continue;
                }
                s.y = l.getY();
            }
            if (fast) i.setVelocity(new Vector(0, Math.min(0, v.getY()), 0));
            s.y = Math.min(s.y + 0.3, l.getY());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Item)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION && e.getCause() != EntityDamageEvent.DamageCause.ENTITY_EXPLOSION) return;
        if (on() && ours(e.getEntity())) e.setCancelled(true);
    }

    /** A stack that takes in a death drop is one from now on. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMerge(ItemMergeEvent e) {
        if (!ours(e.getEntity()) || ours(e.getTarget())) return;
        Spot s = items.get(e.getEntity());
        if (s != null) track(e.getTarget(), s.x, s.z);
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent e) {
        for (Entity en : e.getEntities()) if (en instanceof Item i) load(i);
    }
}
