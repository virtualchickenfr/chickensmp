package net.chickensmp.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

/**
 * Pillars of Fortune: every player stands on a tall bedrock pillar over the void and gets a random item
 * every few seconds. Build, fight, knock the others off - the last one standing wins.
 */
final class PillarsMode extends Mode {
    private static final int TOP = 80, BOTTOM = 40;
    private final List<int[]> pillars = new ArrayList<>();
    private int itemTicks;
    private boolean fast;

    PillarsMode(EventGame g) {
        super(g);
        voidY = BOTTOM - 12;
    }

    @Override
    void build(Build b) {
        // middle: a small floating gold island with a label, the pillars are added when players are known
        Deco.island(b, 0, BOTTOM - 4, 0, 4.5, 6, Deco.DARK_ROCK, null, Deco.seed(g));
        b.disk(BOTTOM - 4, 3.5, (p, d) -> d < 1.5 ? Material.GOLD_BLOCK : Material.GILDED_BLACKSTONE);
        b.label(0.5, TOP + 8, 0.5, Text.YELLOW + "&lPILLARS OF FORTUNE\n&7A random item every few seconds", 2.4f);
        spectate = look(0.5, TOP + 14, -24, 0.5, TOP, 0.5);
    }

    @Override
    void place(List<Participant> alive) {
        int n = Math.max(2, alive.size());
        double r = Math.max(7, n * 1.7);
        double start = Math.random() * Math.PI * 2;
        pillars.clear();
        for (int i = 0; i < n; i++) {
            double a = start + i * Math.PI * 2 / n;
            int x = (int) Math.floor(Math.cos(a) * r), z = (int) Math.floor(Math.sin(a) * r);
            pillars.add(new int[]{x, z});
            for (int y = BOTTOM; y <= TOP; y++) g.world.getBlockAt(x, y, z).setType(Material.BEDROCK, false);
            g.world.getBlockAt(x, BOTTOM - 1, z).setType(Material.SEA_LANTERN, false);
        }
        List<Participant> list = new ArrayList<>(alive);
        Collections.shuffle(list);
        for (int i = 0; i < list.size(); i++) {
            Player p = list.get(i).player();
            if (p == null) continue;
            int[] c = pillars.get(i);
            g.toGame(p, look(c[0] + 0.5, TOP + 1, c[1] + 0.5, 0.5, TOP + 1, 0.5));
            kit(p, list.get(i));
        }
    }

    @Override
    void begin() {
        itemTicks = 40;
    }

    @Override
    GameMode gameMode() {
        return GameMode.SURVIVAL;
    }

    @Override
    void tick() {
        int every = fast ? 60 : 100;
        if (!fast && g.runTicks > g.maxTicks / 2) {
            fast = true;
            g.toEvent(o -> o.sendMessage(Text.c(Text.YELLOW + "⚡ &fItems come faster now!")));
            for (Participant pa : g.alive()) {
                Player p = pa.player();
                if (p != null) p.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 20 * 3600, 0, false, false));
            }
        }
        if (--itemTicks <= 0) {
            itemTicks = every;
            for (Participant pa : g.alive()) {
                Player p = pa.player();
                if (p == null) continue;
                ItemStack it = randomItem();
                p.getInventory().addItem(it).values().forEach(rest -> { }); // full inventory: the item is lost
                p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.6f, 1.4f);
            }
        }
        if (g.tick % 10 == 0) {
            int s = (itemTicks + 19) / 20;
            g.toEvent(o -> o.sendActionBar(Text.c(Text.YELLOW + "✦ &fNext item in " + Text.YELLOW + s + "s")));
        }
    }

    // --------------------------------------------------------------- items

    private record Loot(int weight, java.util.function.Supplier<ItemStack> make) { }

    private static final List<Loot> LOOT = List.of(
        new Loot(12, () -> Items.kit(Material.OAK_PLANKS, 16)),
        new Loot(10, () -> Items.kit(Material.WHITE_WOOL, 16)),
        new Loot(8, () -> Items.kit(Material.COBBLESTONE, 16)),
        new Loot(5, () -> Items.kit(Material.GLASS, 8)),
        new Loot(4, () -> Items.kit(Material.LADDER, 8)),
        new Loot(3, () -> Items.kit(Material.COBWEB, 2)),
        new Loot(6, () -> Items.kit(Material.STONE_SWORD, 1)),
        new Loot(3, () -> Items.kit(Material.IRON_SWORD, 1)),
        new Loot(1, () -> Items.kit(Material.DIAMOND_SWORD, 1, Enchantment.SHARPNESS, 1)),
        new Loot(3, () -> Items.kit(Material.STONE_AXE, 1)),
        new Loot(3, () -> Items.kit(Material.BOW, 1)),
        new Loot(5, () -> Items.kit(Material.ARROW, 6)),
        new Loot(2, () -> Items.kit(Material.CROSSBOW, 1)),
        new Loot(5, () -> Items.kit(Material.SNOWBALL, 8)),
        new Loot(5, () -> Items.kit(Material.EGG, 8)),
        new Loot(3, () -> Items.kit(Material.FISHING_ROD, 1)),
        new Loot(3, () -> Items.kit(Material.ENDER_PEARL, 1)),
        new Loot(3, () -> Items.kit(Material.WIND_CHARGE, 2)),
        new Loot(2, () -> Items.kit(Material.STICK, 1, Enchantment.KNOCKBACK, 2)),
        new Loot(2, () -> Items.kit(Material.TNT, 1)),
        new Loot(2, () -> Items.kit(Material.FLINT_AND_STEEL, 1)),
        new Loot(2, () -> Items.kit(Material.WATER_BUCKET, 1)),
        new Loot(1, () -> Items.kit(Material.LAVA_BUCKET, 1)),
        new Loot(3, () -> Items.kit(Material.SHIELD, 1)),
        new Loot(3, () -> Items.kit(Material.IRON_HELMET, 1)),
        new Loot(3, () -> Items.kit(Material.IRON_CHESTPLATE, 1)),
        new Loot(3, () -> Items.kit(Material.IRON_LEGGINGS, 1)),
        new Loot(3, () -> Items.kit(Material.IRON_BOOTS, 1)),
        new Loot(4, () -> Items.kit(Material.GOLDEN_APPLE, 1)),
        new Loot(4, () -> Items.kit(Material.COOKED_BEEF, 4)),
        new Loot(1, () -> Items.kit(Material.TOTEM_OF_UNDYING, 1)),
        new Loot(2, () -> potion(PotionType.SWIFTNESS)),
        new Loot(2, () -> potion(PotionType.LEAPING)),
        new Loot(1, () -> potion(PotionType.SLOW_FALLING))
    );
    private static final int TOTAL = LOOT.stream().mapToInt(Loot::weight).sum();

    private static ItemStack potion(PotionType t) {
        ItemStack it = Items.kit(Material.SPLASH_POTION, 1);
        PotionMeta m = (PotionMeta) it.getItemMeta();
        m.setBasePotionType(t);
        it.setItemMeta(m);
        return it;
    }

    private static ItemStack randomItem() {
        int r = ThreadLocalRandom.current().nextInt(TOTAL);
        for (Loot l : LOOT) {
            r -= l.weight();
            if (r < 0) return l.make().get();
        }
        return Items.kit(Material.OAK_PLANKS, 16);
    }

    // --------------------------------------------------------------- rules

    @Override
    boolean damage(Participant victim, Participant attacker, EntityDamageEvent e) {
        return true; // normal PvP, fall damage counts too
    }

    @Override
    boolean canPlace(Participant p, Block b) {
        return b.getY() > voidY && b.getY() < TOP + 40;
    }

    @Override
    boolean canBreak(Participant p, Block b) {
        return b.getType() != Material.BEDROCK && b.getType() != Material.SEA_LANTERN && b.getY() > BOTTOM && b.getY() < TOP + 40;
    }

    @Override
    boolean explodable(Block b) {
        return canBreak(null, b);
    }

    @Override
    Location revivePoint(Participant pa) {
        if (pillars.isEmpty()) return at(0.5, TOP + 1, 0.5);
        int[] c = pillars.get(ThreadLocalRandom.current().nextInt(pillars.size()));
        g.world.getBlockAt(c[0], TOP, c[1]).setType(Material.BEDROCK, false);
        g.world.spawnParticle(Particle.HAPPY_VILLAGER, c[0] + 0.5, TOP + 1.2, c[1] + 0.5, 10, 0.3, 0.3, 0.3);
        return look(c[0] + 0.5, TOP + 1, c[1] + 0.5, 0.5, TOP + 1, 0.5);
    }

    @Override
    String bar(Participant pa) {
        return g.s.type.title() + " &7• &f" + g.alive().size() + " alive &7• " + Text.YELLOW + Text.time(g.secondsLeft());
    }
}
