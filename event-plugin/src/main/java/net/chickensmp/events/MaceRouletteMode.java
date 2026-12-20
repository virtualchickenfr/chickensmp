package net.chickensmp.events;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Mace Roulette: one random player gets the mace. Land a smash attack (hit while falling) to knock someone out.
 * No kill before the timer runs out = the mace goes to someone else. Only the mace can knock players out.
 * After two minutes the arena starts shrinking from the edge.
 */
final class MaceRouletteMode extends Mode {
    private static final int FLOOR_Y = 64;
    private static final int TURN_TICKS = 12 * 20;
    private static final Material[] FLOOR = {Material.POLISHED_BLACKSTONE_BRICKS, Material.POLISHED_BLACKSTONE, Material.CHISELED_POLISHED_BLACKSTONE};
    private final double r;
    private Participant macer;
    private int turnLeft;
    private int waitTicks = 60;
    private int chargeTicks;
    private double shrinkR;
    private long nextShrink;

    MaceRouletteMode(EventGame g) {
        super(g);
        r = new double[]{11, 14, 18}[g.s.size];
        voidY = FLOOR_Y - 10;
        shrinkR = r;
    }

    @Override
    void build(Build b) {
        b.disk(FLOOR_Y, r + 0.5, (p, d) -> {
            if (d < 2.2) return Material.GOLD_BLOCK;
            if (Math.abs(d - r * 0.5) < 0.6) return Material.ORANGE_GLAZED_TERRACOTTA;
            return FLOOR[Math.floorMod(p[0] * 7 + p[1] * 13, FLOOR.length)];
        });
        b.underside(FLOOR_Y, r + 0.5, Material.BLACKSTONE, Material.BASALT, Material.MAGMA_BLOCK);
        b.lights(FLOOR_Y, r - 2, 6);
        b.ring(0, 0, r + 0.5, r + 1.6, FLOOR_Y + 1, FLOOR_Y + 3, Material.ORANGE_STAINED_GLASS);
        b.ring(0, 0, r + 0.5, r + 1.6, FLOOR_Y + 4, FLOOR_Y + 40, Material.BARRIER);
        b.disk(FLOOR_Y + 41, r + 1.6, (p, d) -> Material.BARRIER);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3;
            int px = (int) Math.round(Math.cos(ang) * (r + 4)), pz = (int) Math.round(Math.sin(ang) * (r + 4));
            Deco.pylon(b, px, pz, FLOOR_Y - 4, FLOOR_Y + 8, Material.POLISHED_BLACKSTONE_BRICKS, Material.GOLD_BLOCK, Material.SHROOMLIGHT, Material.ORANGE_STAINED_GLASS);
            Deco.island(b, px, FLOOR_Y - 4, pz, 2.2, 4, Deco.DARK_ROCK, null, Deco.seed(g) + i);
        }
        b.label(0.5, FLOOR_Y + 12, 0.5, Text.ORANGE + "&lMACE ROULETTE\n&7Will you be chosen?", 2.4f);
        spectate = look(0.5, FLOOR_Y + 16, -r - 3, 0.5, FLOOR_Y, 0.5);
    }

    @Override
    void place(List<Participant> alive) {
        List<Location> spots = circle(alive.size(), r * 0.65, FLOOR_Y + 1, Math.random() * Math.PI * 2);
        for (int i = 0; i < alive.size(); i++) {
            Player p = alive.get(i).player();
            if (p == null) continue;
            g.toGame(p, spots.get(i));
            kit(p, alive.get(i));
        }
    }

    @Override
    void begin() {
        waitTicks = 60;
        nextShrink = 120 * 20;
    }

    @Override
    void kit(Player p, Participant pa) {
        p.getInventory().clear();
        if (pa == macer) giveMace(p);
    }

    private void giveMace(Player p) {
        ItemStack mace = Items.kit(Material.MACE, 1, Enchantment.DENSITY, 3);
        p.getInventory().setItem(0, mace);
        p.getInventory().setItem(1, Items.kit(Material.WIND_CHARGE, 2));
        p.getInventory().setHeldItemSlot(0);
        p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, TURN_TICKS + 40, 0, false, false));
    }

    private void takeMace(Participant pa) {
        if (pa == null) return;
        Player p = pa.player();
        if (p == null) return;
        p.getInventory().clear();
        p.removePotionEffect(PotionEffectType.GLOWING);
    }

    private void pick() {
        List<Participant> alive = new ArrayList<>(g.alive());
        if (alive.isEmpty()) return;
        if (alive.size() > 1 && macer != null) alive.remove(macer);
        Participant old = macer;
        macer = alive.get(ThreadLocalRandom.current().nextInt(alive.size()));
        if (old != null && old != macer) takeMace(old);
        turnLeft = TURN_TICKS;
        chargeTicks = 0;
        Player p = macer.player();
        if (p == null) { macer = null; waitTicks = 10; return; }
        giveMace(p);
        p.showTitle(Title.title(Text.c(Text.ORANGE + "&lYOU HAVE THE MACE"), Text.c("&fJump with wind charges and smash someone!"),
            Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1800), Duration.ofMillis(400))));
        p.playSound(p.getLocation(), Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1f, 1f);
        g.world.spawnParticle(Particle.FLAME, p.getLocation().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.05);
        String name = macer.name;
        g.toEvent(o -> {
            if (o.equals(p)) return;
            o.showTitle(Title.title(Text.c(""), Text.c(Text.ORANGE + "⚒ &f" + name + " &fhas the mace!"),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1500), Duration.ofMillis(300))));
            o.playSound(o.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1f, 0.7f);
        });
    }

    @Override
    void tick() {
        if (macer == null || !macer.alive || macer.left) {
            macer = null;
            if (--waitTicks <= 0) { pick(); waitTicks = 40; }
            return;
        }
        Player mp = macer.player();
        if (mp == null) { macer = null; return; }
        if (--turnLeft <= 0) {
            String name = macer.name;
            g.toEvent(o -> o.sendMessage(Text.c(Text.ORANGE + "⚒ &f" + name + " &7missed - the mace moves on!")));
            pick();
            return;
        }
        // a new wind charge every 3 s (max 2)
        if (++chargeTicks >= 60) {
            chargeTicks = 0;
            if (count(mp, Material.WIND_CHARGE) < 2) mp.getInventory().addItem(Items.kit(Material.WIND_CHARGE, 1));
        }
        if (g.tick % 10 == 0) {
            int s = (turnLeft + 19) / 20;
            String line = Text.ORANGE + "⚒ &f" + macer.name + " &7• " + (s <= 3 ? Text.RED : Text.YELLOW) + s + "s";
            g.toEvent(o -> o.sendActionBar(Text.c(line)));
            if (s <= 3 && turnLeft % 20 == 0) mp.playSound(mp.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1f, 1.6f);
        }
        if (g.runTicks >= nextShrink && shrinkR > 4) {
            nextShrink = g.runTicks + 200;
            shrink();
        }
    }

    /** Removes the outer ring of the floor. */
    private void shrink() {
        double outer = shrinkR + 0.5, inner = shrinkR - 0.5;
        int n = (int) Math.ceil(outer);
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > outer || d <= inner) continue;
            Block b = g.world.getBlockAt(x, FLOOR_Y, z);
            if (b.getType().isAir()) continue;
            b.setType(Material.AIR, false);
            if ((x + z) % 3 == 0) g.world.spawnParticle(Particle.LAVA, x + 0.5, FLOOR_Y + 0.6, z + 0.5, 2);
        }
        shrinkR -= 1;
        g.toEvent(o -> o.playSound(o.getLocation(), Sound.BLOCK_BASALT_BREAK, 0.6f, 0.6f));
        if (shrinkR == r - 1) g.toEvent(o -> o.sendMessage(Text.c(Text.RED + "⚠ &fThe arena is shrinking!")));
    }

    private static int count(Player p, Material m) {
        int n = 0;
        for (ItemStack it : p.getInventory().getContents()) if (it != null && it.getType() == m) n += it.getAmount();
        return n;
    }

    @Override
    boolean damage(Participant victim, Participant attacker, EntityDamageEvent e) {
        if (attacker == null || attacker != macer || victim == attacker) return false;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return false;
        Player ap = attacker.player();
        if (ap == null || ap.getInventory().getItemInMainHand().getType() != Material.MACE) return false;
        if (ap.getFallDistance() < 1.5f) {
            ap.sendActionBar(Text.c(Text.RED + "Jump first - only smash attacks count!"));
            return false;
        }
        e.setDamage(1000);
        turnLeft = TURN_TICKS; // a kill gives a fresh timer
        g.world.spawnParticle(Particle.EXPLOSION, victim.player() != null ? victim.player().getLocation() : ap.getLocation(), 2);
        ap.playSound(ap.getLocation(), Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1f, 0.8f);
        return true;
    }

    @Override
    void out(Participant pa) {
        if (pa == macer) { macer = null; waitTicks = 40; }
    }

    @Override
    Location revivePoint(Participant pa) {
        double a = Math.random() * Math.PI * 2, rr = Math.random() * Math.max(1, shrinkR - 2);
        return look(Math.floor(Math.cos(a) * rr) + 0.5, FLOOR_Y + 1, Math.floor(Math.sin(a) * rr) + 0.5, 0.5, FLOOR_Y + 1, 0.5);
    }

    @Override
    String bar(Participant pa) {
        String m = macer == null ? "&7choosing..." : (pa == macer ? Text.ORANGE + "&lYOU" : "&f" + macer.name);
        return g.s.type.title() + " &7• ⚒ " + m + " &7• &f" + g.alive().size() + " alive &7• " + Text.YELLOW + Text.time(g.secondsLeft());
    }
}
