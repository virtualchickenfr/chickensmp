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
        int every = fast ? 50 : 80;
        if (!fast && g.runTicks > g.maxTicks / 2) {
            fast = true;
            g.toEvent(o -> o.sendMessage(Text.c(Text.YELLOW + "⚡ &fItems come faster now.")));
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
                give(p, it);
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

    private static Loot v(int w, Material m, int n, Object... ench) {
        return new Loot(w, () -> Items.kit(m, n, ench));
    }

    private static final String Y = Text.YELLOW, G = "&7";
    private static final List<Loot> LOOT = List.of(
        // blocks
        v(10, Material.OAK_PLANKS, 16), v(8, Material.WHITE_WOOL, 16), v(7, Material.COBBLESTONE, 16),
        v(5, Material.SANDSTONE, 16), v(4, Material.END_STONE, 12), v(4, Material.OAK_LOG, 8),
        v(4, Material.GLASS, 12), v(3, Material.TERRACOTTA, 16), v(3, Material.BLUE_CONCRETE, 16),
        v(3, Material.SCAFFOLDING, 8), v(4, Material.LADDER, 8), v(2, Material.SLIME_BLOCK, 4),
        v(2, Material.HONEY_BLOCK, 4), v(2, Material.OBSIDIAN, 4), v(2, Material.SAND, 8),
        v(2, Material.MAGMA_BLOCK, 4), v(2, Material.COBWEB, 3), v(1, Material.ANVIL, 1),
        v(2, Material.POINTED_DRIPSTONE, 4), v(2, Material.POWDER_SNOW_BUCKET, 1), v(2, Material.SOUL_SAND, 6),
        // weapons + tools
        v(5, Material.WOODEN_SWORD, 1), v(5, Material.STONE_SWORD, 1), v(3, Material.IRON_SWORD, 1),
        v(1, Material.DIAMOND_SWORD, 1, Enchantment.SHARPNESS, 1), v(1, Material.NETHERITE_SWORD, 1),
        v(3, Material.STONE_AXE, 1), v(2, Material.IRON_AXE, 1), v(1, Material.DIAMOND_AXE, 1),
        v(3, Material.IRON_PICKAXE, 1, Enchantment.EFFICIENCY, 3), v(2, Material.SHEARS, 1),
        v(2, Material.IRON_SPEAR, 1), v(1, Material.DIAMOND_SPEAR, 1),
        v(1, Material.MACE, 1), v(1, Material.TRIDENT, 1, Enchantment.LOYALTY, 3),
        v(1, Material.TRIDENT, 1, Enchantment.RIPTIDE, 2),
        v(3, Material.BOW, 1), v(1, Material.BOW, 1, Enchantment.PUNCH, 2), v(1, Material.BOW, 1, Enchantment.POWER, 3),
        v(5, Material.ARROW, 8), v(1, Material.SPECTRAL_ARROW, 6), v(2, Material.CROSSBOW, 1),
        v(1, Material.CROSSBOW, 1, Enchantment.MULTISHOT, 1), v(1, Material.CROSSBOW, 1, Enchantment.QUICK_CHARGE, 3),
        v(4, Material.SNOWBALL, 12), v(4, Material.EGG, 12), v(3, Material.FISHING_ROD, 1),
        v(3, Material.ENDER_PEARL, 1), v(1, Material.ENDER_PEARL, 3), v(3, Material.WIND_CHARGE, 3),
        v(2, Material.STICK, 1, Enchantment.KNOCKBACK, 2), v(2, Material.TNT, 2), v(2, Material.FLINT_AND_STEEL, 1),
        v(2, Material.FIRE_CHARGE, 2), v(2, Material.WATER_BUCKET, 1), v(1, Material.LAVA_BUCKET, 1),
        v(1, Material.END_CRYSTAL, 1), v(2, Material.CHORUS_FRUIT, 3),
        // armour
        v(3, Material.SHIELD, 1), v(3, Material.CHAINMAIL_HELMET, 1), v(3, Material.CHAINMAIL_CHESTPLATE, 1),
        v(3, Material.CHAINMAIL_LEGGINGS, 1), v(3, Material.CHAINMAIL_BOOTS, 1),
        v(2, Material.IRON_HELMET, 1), v(2, Material.IRON_CHESTPLATE, 1), v(2, Material.IRON_LEGGINGS, 1), v(2, Material.IRON_BOOTS, 1),
        v(1, Material.DIAMOND_HELMET, 1), v(1, Material.DIAMOND_CHESTPLATE, 1), v(1, Material.DIAMOND_LEGGINGS, 1), v(1, Material.DIAMOND_BOOTS, 1),
        v(1, Material.IRON_BOOTS, 1, Enchantment.FEATHER_FALLING, 4), v(1, Material.TURTLE_HELMET, 1),
        // food + potions
        v(3, Material.GOLDEN_APPLE, 1), v(1, Material.GOLDEN_APPLE, 3), new Loot(1, () -> Items.kit(Material.ENCHANTED_GOLDEN_APPLE, 1)),
        v(3, Material.COOKED_BEEF, 6), v(2, Material.BREAD, 8), v(1, Material.TOTEM_OF_UNDYING, 1),
        new Loot(2, () -> potion(Material.SPLASH_POTION, PotionType.SWIFTNESS)),
        new Loot(2, () -> potion(Material.SPLASH_POTION, PotionType.LEAPING)),
        new Loot(1, () -> potion(Material.SPLASH_POTION, PotionType.SLOW_FALLING)),
        new Loot(2, () -> potion(Material.SPLASH_POTION, PotionType.HEALING)),
        new Loot(2, () -> potion(Material.SPLASH_POTION, PotionType.HARMING)),
        new Loot(2, () -> potion(Material.SPLASH_POTION, PotionType.POISON)),
        new Loot(2, () -> potion(Material.SPLASH_POTION, PotionType.SLOWNESS)),
        new Loot(1, () -> potion(Material.SPLASH_POTION, PotionType.WEAKNESS)),
        new Loot(2, () -> potion(Material.POTION, PotionType.STRENGTH)),
        new Loot(2, () -> potion(Material.POTION, PotionType.REGENERATION)),
        new Loot(1, () -> potion(Material.POTION, PotionType.INVISIBILITY)),
        new Loot(1, () -> potion(Material.POTION, PotionType.FIRE_RESISTANCE)),
        new Loot(1, () -> potion(Material.LINGERING_POTION, PotionType.HARMING)),
        // custom power items (see PillarsItems)
        new Loot(3, () -> Items.power(Material.FEATHER, 2, "leap", Y + "&lLeap Feather", G + "Right-click to jump far forward.")),
        new Loot(2, () -> Items.power(Material.HEART_OF_THE_SEA, 1, "swap", "&#A303F9&lSwap Orb", G + "Right-click to swap places", G + "with the nearest player.")),
        new Loot(3, () -> Items.power(Material.BRICK, 1, "bridge", "&#F97603&lInstant Bridge", G + "Right-click to build a bridge", G + "in front of you.")),
        new Loot(2, () -> Items.power(Material.NETHER_BRICK, 1, "wall", "&#F97603&lInstant Wall", G + "Right-click to build a wall", G + "in front of you.")),
        new Loot(3, () -> Items.power(Material.PRISMARINE_SHARD, 1, "rescue", "&#00A4FC&lRescue Platform", G + "Right-click to make a platform", G + "under you - even while falling.")),
        new Loot(2, () -> Items.power(Material.ECHO_SHARD, 1, "tower", "&#00FC99&lSky Tower", G + "Right-click to shoot up", G + "on a 6 block tower.")),
        new Loot(2, () -> Items.power(Material.BLAZE_POWDER, 1, "shockwave", "&#FC0000&lShockwave", G + "Right-click to knock away", G + "everyone close to you.")),
        new Loot(2, () -> Items.power(Material.FIREWORK_STAR, 1, "magnet", "&#FC00E3&lMagnet", G + "Right-click to pull nearby", G + "players to you.")),
        new Loot(1, () -> Items.power(Material.BLAZE_ROD, 1, "thunder", Y + "&lThunder Staff", G + "Right-click to strike lightning", G + "where you look.")),
        new Loot(2, () -> Items.power(Material.AMETHYST_SHARD, 1, "levitate", "&#A303F9&lLevitation Wand", G + "Right-click a player to make", G + "them float for a few seconds.")),
        new Loot(2, () -> Items.power(Material.MAGMA_CREAM, 2, "fireball", "&#F97603&lFireball", G + "Right-click to shoot an", G + "exploding fireball.")),
        new Loot(2, () -> Items.power(Material.SNOWBALL, 4, "frost", "&#00A4FC&lFrost Ball", G + "Freezes the player you hit.")),
        new Loot(2, () -> { ItemStack f = Items.power(Material.COD, 1, "slapfish", "&#1EB8E9&lSlap Fish", G + "Knocks players flying."); f.addUnsafeEnchantment(Enchantment.KNOCKBACK, 4); return f; }),
        new Loot(2, () -> Items.power(Material.NAUTILUS_SHELL, 1, "lucky", "&#00FC00&lLucky Shell", G + "Right-click for 3 random items."))
    );
    private static final int TOTAL = LOOT.stream().mapToInt(Loot::weight).sum();

    private static ItemStack potion(Material m, PotionType t) {
        ItemStack it = Items.kit(m, 1);
        PotionMeta pm = (PotionMeta) it.getItemMeta();
        pm.setBasePotionType(t);
        it.setItemMeta(pm);
        return it;
    }

    static ItemStack randomItem() {
        int r = ThreadLocalRandom.current().nextInt(TOTAL);
        for (Loot l : LOOT) {
            r -= l.weight();
            if (r < 0) return l.make().get();
        }
        return Items.kit(Material.OAK_PLANKS, 16);
    }

    // --------------------------------------------------------------- rules

    /** Gives an item, drops it at the player's feet if the inventory is full. */
    static void give(Player p, ItemStack it) {
        for (ItemStack rest : p.getInventory().addItem(it).values()) p.getWorld().dropItem(p.getLocation(), rest);
    }

    @Override
    boolean itemDrops() {
        return true;
    }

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
