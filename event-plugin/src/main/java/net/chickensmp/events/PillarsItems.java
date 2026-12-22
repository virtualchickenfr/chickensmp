package net.chickensmp.events;

import java.util.Comparator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** The custom power items of Pillars of Fortune. */
final class PillarsItems implements Listener {
    private final EventsPlugin plugin;
    private final NamespacedKey frostKey;

    PillarsItems(EventsPlugin plugin) {
        this.plugin = plugin;
        this.frostKey = new NamespacedKey(plugin, "frost");
    }

    private Participant playing(Player p) {
        EventGame g = plugin.current;
        if (g == null || g.state != EventGame.State.RUNNING || g.paused || !(g.mode instanceof PillarsMode)) return null;
        Participant pa = g.players.get(p.getUniqueId());
        return pa != null && !pa.left && pa.alive && p.getWorld().equals(g.world) ? pa : null;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        String id = Items.powerId(it);
        if (id == null || id.equals("slapfish")) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        Participant pa = playing(p);
        if (pa == null) return;
        EventGame g = plugin.current;
        if (p.hasCooldown(it)) return;
        boolean used = switch (id) {
            case "leap" -> leap(p);
            case "swap" -> swap(g, p);
            case "bridge" -> bridge(g, pa, p);
            case "wall" -> wall(g, pa, p);
            case "rescue" -> rescue(g, pa, p);
            case "tower" -> tower(g, pa, p);
            case "shockwave" -> shockwave(g, p);
            case "magnet" -> magnet(g, p);
            case "thunder" -> thunder(g, p);
            case "levitate" -> levitate(g, p);
            case "fireball" -> fireball(p);
            case "frost" -> frost(p);
            case "lucky" -> lucky(p);
            default -> false;
        };
        if (!used) return;
        p.setCooldown(it, 10);
        if (e.getHand() == EquipmentSlot.OFF_HAND) {
            ItemStack o = p.getInventory().getItemInOffHand();
            o.setAmount(o.getAmount() - 1);
            p.getInventory().setItemInOffHand(o.getAmount() > 0 ? o : null);
        } else {
            ItemStack m = p.getInventory().getItemInMainHand();
            m.setAmount(m.getAmount() - 1);
            p.getInventory().setItemInMainHand(m.getAmount() > 0 ? m : null);
        }
    }

    private static Vector flat(Player p) {
        Vector d = p.getLocation().getDirection().setY(0);
        return d.lengthSquared() < 1e-4 ? new Vector(0, 0, 1) : d.normalize();
    }

    private static boolean put(EventGame g, Participant pa, Block b, Material m) {
        if (!b.getType().isAir() || !g.mode.canPlace(pa, b)) return false;
        // never into another player
        org.bukkit.util.BoundingBox box = org.bukkit.util.BoundingBox.of(b);
        for (Participant o : g.alive()) {
            Player t = o == pa ? null : o.player();
            if (t != null && t.getWorld().equals(b.getWorld()) && t.getBoundingBox().overlaps(box)) return false;
        }
        b.setType(m, false);
        return true;
    }

    private boolean leap(Player p) {
        Vector v = p.getLocation().getDirection().multiply(1.6).setY(0.9);
        p.setVelocity(v);
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline()) p.setVelocity(v); });
        p.setFallDistance(0);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_BREEZE_JUMP, 1f, 1.2f);
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 12, 0.3, 0.1, 0.3, 0.05);
        return true;
    }

    private boolean swap(EventGame g, Player p) {
        Player t = g.alive().stream().map(Participant::player)
            .filter(o -> o != null && !o.equals(p) && o.getWorld().equals(p.getWorld()))
            .min(Comparator.comparingDouble(o -> o.getLocation().distanceSquared(p.getLocation()))).orElse(null);
        if (t == null) {
            p.sendActionBar(Text.c("&cNobody to swap with."));
            return false;
        }
        Location a = p.getLocation(), b = t.getLocation();
        p.teleport(b);
        t.teleport(a);
        g.credit(t, p);
        for (Player x : new Player[]{p, t}) {
            x.getWorld().playSound(x.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
            x.getWorld().spawnParticle(Particle.PORTAL, x.getLocation().add(0, 1, 0), 40, 0.4, 0.6, 0.4, 0.2);
        }
        t.sendActionBar(Text.c(Text.MINT + p.getName() + " &fswapped places with you."));
        return true;
    }

    private boolean bridge(EventGame g, Participant pa, Player p) {
        Vector d = flat(p);
        Location base = p.getLocation().subtract(0, 1, 0);
        int n = 0;
        for (int i = 1; i <= 14; i++) {
            Block b = base.clone().add(d.clone().multiply(i)).getBlock();
            if (put(g, pa, b, Material.ORANGE_WOOL)) n++;
        }
        if (n > 0) p.getWorld().playSound(p.getLocation(), Sound.BLOCK_WOOL_PLACE, 1f, 0.8f);
        return n > 0;
    }

    private boolean wall(EventGame g, Participant pa, Player p) {
        Vector d = flat(p), side = new Vector(-d.getZ(), 0, d.getX());
        Location c = p.getLocation().add(d.clone().multiply(2));
        int n = 0;
        for (int s = -2; s <= 2; s++) for (int y = 0; y < 3; y++) {
            Block b = c.clone().add(side.clone().multiply(s)).add(0, y, 0).getBlock();
            if (put(g, pa, b, Material.STONE_BRICKS)) n++;
        }
        if (n > 0) p.getWorld().playSound(p.getLocation(), Sound.BLOCK_STONE_PLACE, 1f, 0.7f);
        return n > 0;
    }

    private boolean rescue(EventGame g, Participant pa, Player p) {
        Block c = p.getLocation().getBlock().getRelative(BlockFace.DOWN);
        int n = 0;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
            if (put(g, pa, c.getRelative(x, 0, z), Material.LIGHT_BLUE_STAINED_GLASS)) n++;
        if (n == 0) return false;
        p.setVelocity(new Vector(0, 0, 0));
        p.setFallDistance(0);
        p.teleport(c.getLocation().add(0.5, 1, 0.5).setDirection(p.getLocation().getDirection()));
        p.getWorld().playSound(p.getLocation(), Sound.BLOCK_GLASS_PLACE, 1f, 1.2f);
        return true;
    }

    private boolean tower(EventGame g, Participant pa, Player p) {
        Block b = p.getLocation().getBlock();
        for (int y = 0; y < 6; y++) if (!b.getRelative(0, y + 1, 0).getType().isAir() || !g.mode.canPlace(pa, b.getRelative(0, y, 0))) return false;
        Location to = b.getLocation().add(0.5, 6, 0.5).setDirection(p.getLocation().getDirection());
        p.teleport(to);
        for (int y = 0; y < 6; y++) put(g, pa, b.getRelative(0, y, 0), Material.COBBLESTONE);
        p.setFallDistance(0);
        p.getWorld().playSound(to, Sound.BLOCK_PISTON_EXTEND, 1f, 1f);
        return true;
    }

    private boolean shockwave(EventGame g, Player p) {
        Location c = p.getLocation();
        for (Participant o : g.alive()) {
            Player t = o.player();
            if (t == null || t.equals(p) || !t.getWorld().equals(p.getWorld()) || t.getLocation().distance(c) > 6) continue;
            Vector v = t.getLocation().toVector().subtract(c.toVector()).setY(0);
            if (v.lengthSquared() < 1e-3) v = new Vector(1, 0, 0);
            t.setVelocity(v.normalize().multiply(1.8).setY(0.6));
            g.credit(t, p);
        }
        p.getWorld().spawnParticle(Particle.EXPLOSION, c, 3, 1, 0.2, 1);
        p.getWorld().playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.4f);
        return true;
    }

    private boolean magnet(EventGame g, Player p) {
        Location c = p.getLocation();
        int n = 0;
        for (Participant o : g.alive()) {
            Player t = o.player();
            if (t == null || t.equals(p) || !t.getWorld().equals(p.getWorld()) || t.getLocation().distance(c) > 12) continue;
            Vector v = c.toVector().subtract(t.getLocation().toVector());
            t.setVelocity(v.multiply(0.18).setY(0.45));
            g.credit(t, p);
            n++;
        }
        p.getWorld().spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 1, 0), 60, 3, 1, 3, 0.1);
        p.getWorld().playSound(c, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.6f);
        if (n == 0) p.sendActionBar(Text.c("&7Nobody close enough."));
        return true;
    }

    private boolean thunder(EventGame g, Player p) {
        RayTraceResult r = p.getWorld().rayTrace(p.getEyeLocation(), p.getLocation().getDirection(), 50,
            org.bukkit.FluidCollisionMode.NEVER, true, 0.6, e -> e instanceof Player && !e.equals(p));
        if (r == null) return false;
        Location at = r.getHitEntity() != null ? r.getHitEntity().getLocation() : r.getHitPosition().toLocation(p.getWorld());
        for (Participant o : g.alive()) {
            Player t = o.player();
            if (t != null && t.getWorld().equals(at.getWorld()) && t.getLocation().distanceSquared(at) < 16) g.credit(t, p);
        }
        p.getWorld().strikeLightning(at);
        return true;
    }

    private boolean levitate(EventGame g, Player p) {
        RayTraceResult r = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getLocation().getDirection(), 30, 0.8,
            e -> e instanceof Player o && !o.equals(p) && g.players.containsKey(o.getUniqueId()) && g.players.get(o.getUniqueId()).alive);
        Entity t = r == null ? null : r.getHitEntity();
        if (!(t instanceof Player tp)) {
            p.sendActionBar(Text.c("&cLook at a player."));
            return false;
        }
        tp.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 60, 1));
        g.credit(tp, p);
        tp.getWorld().spawnParticle(Particle.END_ROD, tp.getLocation().add(0, 1, 0), 30, 0.4, 0.8, 0.4, 0.03);
        tp.getWorld().playSound(tp.getLocation(), Sound.ENTITY_SHULKER_SHOOT, 1f, 1.2f);
        return true;
    }

    private boolean fireball(Player p) {
        LargeFireball f = p.launchProjectile(LargeFireball.class, p.getLocation().getDirection().multiply(1.2));
        f.setYield(2f);
        f.setIsIncendiary(false);
        f.setDisplayItem(Items.look(Material.FIRE_CHARGE, "fireball"));
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_GHAST_SHOOT, 1f, 1f);
        return true;
    }

    private boolean frost(Player p) {
        Snowball s = p.launchProjectile(Snowball.class, p.getLocation().getDirection().multiply(1.6));
        s.setItem(Items.look(Material.SNOWBALL, "frost"));
        s.getPersistentDataContainer().set(frostKey, PersistentDataType.BYTE, (byte) 1);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_SNOWBALL_THROW, 1f, 0.7f);
        return true;
    }

    private boolean lucky(Player p) {
        for (int i = 0; i < 3; i++) PillarsMode.give(p, PillarsMode.randomItem());
        p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, p.getLocation().add(0, 1, 0), 20, 0.5, 0.5, 0.5);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.6f);
        return true;
    }

    @EventHandler
    public void onHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof Snowball s) || !s.getPersistentDataContainer().has(frostKey, PersistentDataType.BYTE)) return;
        if (e.getHitEntity() instanceof Player t && playing(t) != null) {
            if (s.getShooter() instanceof Player by) plugin.current.credit(t, by);
            t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 3));
            t.setFreezeTicks(Math.max(t.getFreezeTicks(), 140));
            t.getWorld().spawnParticle(Particle.SNOWFLAKE, t.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4, 0.02);
            t.getWorld().playSound(t.getLocation(), Sound.BLOCK_GLASS_BREAK, 1f, 1.4f);
        }
    }
}
