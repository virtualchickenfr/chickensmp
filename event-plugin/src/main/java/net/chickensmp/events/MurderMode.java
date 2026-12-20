package net.chickensmp.events;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Murder Mystery: one secret murderer (sword), one detective (bow), everyone else is innocent.
 * The murderer wins when everyone else is dead, the others win when the murderer dies or the time runs out.
 * Kills don't say who did it. Shooting an innocent kills the shooter too. The detective's bow drops when he dies,
 * any innocent can pick it up. Gold lies around: 10 gold = a bow (or an arrow).
 */
final class MurderMode extends Mode {
    private static final int Y = 64, HALF = 22;
    private static final int GRACE_TICKS = 10 * 20;
    private Participant murderer, detective;
    private final Map<UUID, Integer> gold = new HashMap<>();
    private final List<ItemDisplay> goldDrops = new ArrayList<>();
    private ItemDisplay bowDrop;
    private boolean swordGiven;
    private int goldTicks;
    private final List<int[]> spots = new ArrayList<>();

    MurderMode(EventGame g) {
        super(g);
        voidY = Y - 10;
    }

    // ------------------------------------------------------------------ map

    @Override
    void build(Build b) {
        Random rnd = new Random(Deco.seed(g));
        // ground: grass with paths
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
            boolean path = Math.abs(x) <= 1 || Math.abs(z) <= 1 || Math.abs(x) == 12 || Math.abs(z) == 12;
            b.set(x, Y, z, path ? (rnd.nextInt(5) == 0 ? Material.COARSE_DIRT : Material.DIRT_PATH) : (rnd.nextInt(9) == 0 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK));
            b.set(x, Y - 1, z, Material.DIRT);
            b.set(x, Y - 2, z, Material.STONE);
        }
        // outer wall + invisible roof
        for (int i = -HALF - 1; i <= HALF + 1; i++) for (int y = Y; y <= Y + 5; y++) {
            Material m = y == Y + 5 ? Material.STONE_BRICK_SLAB : (y == Y + 1 && i % 6 == 0 ? Material.CHISELED_STONE_BRICKS : Material.STONE_BRICKS);
            b.set(i, y, -HALF - 1, m);
            b.set(i, y, HALF + 1, m);
            b.set(-HALF - 1, y, i, m);
            b.set(HALF + 1, y, i, m);
        }
        for (int x = -HALF - 1; x <= HALF + 1; x++) for (int z = -HALF - 1; z <= HALF + 1; z++) b.set(x, Y + 14, z, Material.BARRIER);
        for (int i = -HALF - 1; i <= HALF + 1; i++) for (int y = Y + 6; y <= Y + 13; y++) {
            b.set(i, y, -HALF - 1, Material.BARRIER);
            b.set(i, y, HALF + 1, Material.BARRIER);
            b.set(-HALF - 1, y, i, Material.BARRIER);
            b.set(HALF + 1, y, i, Material.BARRIER);
        }
        // fountain in the middle
        b.set(0, Y + 1, 0, Material.CHISELED_STONE_BRICKS);
        b.set(0, Y + 2, 0, Material.SEA_LANTERN);
        for (int[] d : new int[][]{{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) b.set(d[0], Y + 1, d[1], Material.STONE_BRICK_WALL);
        // houses in the four quarters (two per quarter)
        int[][] houses = {{-18, -18}, {-6, -18}, {6, -18}, {16, -18}, {-18, 6}, {-6, 6}, {6, 6}, {16, 6}};
        Material[] walls = {Material.OAK_PLANKS, Material.SPRUCE_PLANKS, Material.BIRCH_PLANKS, Material.STRIPPED_OAK_LOG};
        for (int i = 0; i < houses.length; i++) {
            int hx = houses[i][0], hz = houses[i][1];
            house(b, hx, hz, walls[i % walls.length], i % 2 == 0);
        }
        // cover: hay, barrels, bushes, lamp posts
        for (int i = 0; i < 26; i++) {
            int x = rnd.nextInt(HALF * 2 - 3) - HALF + 2, z = rnd.nextInt(HALF * 2 - 3) - HALF + 2;
            if (b.at(x, Y + 1, z) != null || Math.abs(x) <= 1 || Math.abs(z) <= 1) continue;
            Material m = switch (rnd.nextInt(4)) { case 0 -> Material.HAY_BLOCK; case 1 -> Material.BARREL; case 2 -> Material.OAK_LEAVES; default -> Material.AZALEA_LEAVES; };
            b.set(x, Y + 1, z, m);
            if (rnd.nextInt(3) == 0 && m != Material.HAY_BLOCK) b.set(x, Y + 2, z, Material.OAK_LEAVES);
        }
        for (int[] l : new int[][]{{-12, -3}, {12, 3}, {-3, 12}, {3, -12}, {-12, 12}, {12, -12}}) {
            b.set(l[0], Y + 1, l[1], Material.SPRUCE_FENCE);
            b.set(l[0], Y + 2, l[1], Material.SPRUCE_FENCE);
            b.set(l[0], Y + 3, l[1], Material.LANTERN);
        }
        b.label(0.5, Y + 6, 0.5, Text.RED + "&lMURDER MYSTERY\n&7Trust nobody", 2f);
        spectate = look(0.5, Y + 12, -HALF + 2, 0.5, Y, 4.5);
        // free ground spots for spawns and gold (decided after the build, checked again when used)
        for (int x = -HALF + 1; x <= HALF - 1; x++) for (int z = -HALF + 1; z <= HALF - 1; z++)
            if (b.at(x, Y + 1, z) == null && b.at(x, Y + 2, z) == null) spots.add(new int[]{x, z});
    }

    /** 7x7 house with door, windows, roof; open inside. */
    private void house(Build b, int x0, int z0, Material wall, boolean doorNorth) {
        int s = 6;
        for (int x = x0; x <= x0 + s; x++) for (int z = z0; z <= z0 + s; z++) {
            boolean edge = x == x0 || x == x0 + s || z == z0 || z == z0 + s;
            b.set(x, Y, z, Material.SPRUCE_PLANKS);
            for (int y = Y + 1; y <= Y + 3; y++) {
                if (!edge) continue;
                boolean corner = (x == x0 || x == x0 + s) && (z == z0 || z == z0 + s);
                boolean window = y == Y + 2 && !corner && ((x - x0) % 3 == 1 || (z - z0) % 3 == 1);
                b.set(x, y, z, corner ? Material.OAK_LOG : window ? Material.GLASS_PANE : wall);
            }
            b.set(x, Y + 4, z, edge ? Material.DARK_OAK_PLANKS : Material.DARK_OAK_SLAB);
        }
        int dz = doorNorth ? z0 : z0 + s, dx = x0 + 3;
        b.set(dx, Y + 1, dz, Material.AIR);
        b.set(dx, Y + 2, dz, Material.AIR);
        b.set(x0 + s, Y + 1, z0 + 3, Material.AIR); // back door so nobody gets trapped
        b.set(x0 + s, Y + 2, z0 + 3, Material.AIR);
        b.set(x0 + 1, Y + 1, z0 + 1, Material.CRAFTING_TABLE);
        b.set(x0 + 5, Y + 1, z0 + 5, Material.BOOKSHELF);
        b.set(x0 + 3, Y + 3, z0 + 3, Material.LANTERN);
    }

    private Location randomSpot() {
        for (int tries = 0; tries < 60 && !spots.isEmpty(); tries++) {
            int[] s = spots.get(ThreadLocalRandom.current().nextInt(spots.size()));
            if (g.world.getBlockAt(s[0], Y + 1, s[1]).getType().isAir() && g.world.getBlockAt(s[0], Y + 2, s[1]).getType().isAir())
                return at(s[0] + 0.5, Y + 1, s[1] + 0.5);
        }
        return at(0.5, Y + 1, 3.5);
    }

    // ------------------------------------------------------------------ flow

    @Override
    void place(List<Participant> alive) {
        for (Participant pa : alive) {
            Player p = pa.player();
            if (p == null) continue;
            Location l = randomSpot();
            l.setYaw(ThreadLocalRandom.current().nextFloat() * 360f);
            g.toGame(p, l);
            kit(p, pa);
        }
    }

    @Override
    void begin() {
        List<Participant> list = new ArrayList<>(g.alive());
        Collections.shuffle(list);
        murderer = list.get(0);
        detective = list.size() >= 3 || list.size() == 2 ? list.get(1) : null;
        goldTicks = 200;
        for (Participant pa : list) {
            Player p = pa.player();
            if (p == null) continue;
            String role = pa == murderer ? Text.RED + "&lMURDERER" : pa == detective ? Text.BLUE + "&lDETECTIVE" : Text.GREEN + "&lINNOCENT";
            String sub = pa == murderer ? "&fKill everyone. Your sword comes in 10s." : pa == detective ? "&fFind and shoot the murderer." : "&fSurvive and help find the murderer.";
            p.showTitle(Title.title(Text.c(role), Text.c(sub), Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(4), Duration.ofMillis(600))));
            p.playSound(p.getLocation(), pa == murderer ? Sound.ENTITY_WITHER_SPAWN : Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, pa == murderer ? 1.6f : 1f);
            if (pa == detective) giveBow(p);
        }
        g.plugin.getLogger().info("Murder Mystery roles: murderer=" + murderer.name + ", detective=" + (detective == null ? "-" : detective.name));
    }

    private static ItemStack sword() {
        return Items.kit(Material.IRON_SWORD, 1);
    }

    private static void giveBow(Player p) {
        p.getInventory().setItem(1, Items.kit(Material.BOW, 1));
        p.getInventory().setItem(8, Items.kit(Material.ARROW, 1));
    }

    private static boolean hasBow(Player p) {
        for (ItemStack it : p.getInventory().getContents()) if (it != null && it.getType() == Material.BOW) return true;
        return false;
    }

    private static int arrows(Player p) {
        int n = 0;
        for (ItemStack it : p.getInventory().getContents()) if (it != null && it.getType() == Material.ARROW) n += it.getAmount();
        return n;
    }

    @Override
    void kit(Player p, Participant pa) {
        p.getInventory().clear();
        if (pa == murderer && swordGiven) p.getInventory().setItem(1, sword());
        if (pa == detective) giveBow(p);
    }

    @Override
    void tick() {
        if (murderer == null) return;
        if (!swordGiven && g.runTicks >= GRACE_TICKS) {
            swordGiven = true;
            Player m = murderer.player();
            if (m != null) {
                m.getInventory().setItem(1, sword());
                m.sendActionBar(Text.c(Text.RED + "You have your sword. Hit someone to kill them."));
                m.playSound(m.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 1f, 0.7f);
            }
            g.toEvent(o -> o.playSound(o.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 1f));
        }
        // bow owners get an arrow back every 5 s
        if (g.tick % 100 == 0) {
            for (Participant pa : g.alive()) {
                if (pa == murderer) continue;
                Player p = pa.player();
                if (p != null && hasBow(p) && arrows(p) == 0) p.getInventory().setItem(8, Items.kit(Material.ARROW, 1));
            }
        }
        // gold
        if (--goldTicks <= 0) {
            goldTicks = 200;
            if (goldDrops.size() < 10) goldDrops.add(floating(randomSpot().add(0, 0.6, 0), new ItemStack(Material.GOLD_INGOT), 0.6f));
        }
        for (Participant pa : g.alive()) {
            Player p = pa.player();
            if (p == null) continue;
            Location l = p.getLocation();
            goldDrops.removeIf(d -> {
                if (!d.isValid()) return true;
                if (pa == murderer || d.getLocation().distanceSquared(l) > 2.2) return false;
                d.remove();
                int n = gold.merge(pa.id, 1, Integer::sum);
                p.playSound(l, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
                if (n >= 10) {
                    gold.put(pa.id, 0);
                    if (hasBow(p)) p.getInventory().addItem(Items.kit(Material.ARROW, 1));
                    else giveBow(p);
                    p.sendActionBar(Text.c(Text.YELLOW + "10 gold &f= " + Text.YELLOW + (hasBow(p) ? "a bow!" : "an arrow!")));
                } else p.sendActionBar(Text.c(Text.YELLOW + "⛁ &fGold: " + Text.YELLOW + n + "&7/10"));
                return true;
            });
            if (bowDrop != null && bowDrop.isValid() && pa != murderer && !hasBow(p) && bowDrop.getLocation().distanceSquared(l) < 2.5) {
                bowDrop.remove();
                bowDrop = null;
                giveBow(p);
                p.showTitle(Title.title(Text.c(Text.BLUE + "&lYOU HAVE THE BOW"), Text.c("&fFind the murderer!")));
                g.toEvent(o -> o.sendMessage(Text.c(Text.BLUE + "🏹 &fSomeone picked up the detective's bow!")));
            }
        }
        if (bowDrop != null && bowDrop.isValid() && g.tick % 2 == 0) {
            Location l = bowDrop.getLocation();
            l.setYaw(l.getYaw() + 8);
            bowDrop.teleport(l);
            g.world.spawnParticle(Particle.END_ROD, l.clone().add(0, 0.4, 0), 1, 0.1, 0.2, 0.1, 0);
        }
    }

    private ItemDisplay floating(Location l, ItemStack item, float scale) {
        return g.world.spawn(l, ItemDisplay.class, d -> {
            d.setItemStack(item);
            d.setBillboard(Display.Billboard.VERTICAL);
            d.setPersistent(false);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
            d.setGlowing(true);
        });
    }

    @Override
    boolean damage(Participant victim, Participant attacker, EntityDamageEvent e) {
        if (attacker == null || attacker == victim || murderer == null) return false;
        boolean arrow = e instanceof EntityDamageByEntityEvent ee && ee.getDamager() instanceof AbstractArrow;
        if (arrow) {
            if (e instanceof EntityDamageByEntityEvent ee) ee.getDamager().remove();
            kill(victim, "was shot");
            if (victim != murderer && attacker != murderer) {
                Participant shooter = attacker;
                Bukkit.getScheduler().runTask(g.plugin, () -> {
                    Player sp = shooter.player();
                    if (sp != null) sp.sendMessage(Text.c(Text.RED + "You shot an innocent player!"));
                    kill(shooter, "shot an innocent");
                });
            }
            return false;
        }
        if (attacker == murderer && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            Player ap = attacker.player();
            if (ap != null && ap.getInventory().getItemInMainHand().getType() == Material.IRON_SWORD) {
                kill(victim, "was killed");
            }
        }
        return false;
    }

    /** Knock out without telling who did it. */
    private void kill(Participant victim, String how) {
        if (!victim.alive) return;
        Player vp = victim.player();
        if (vp != null) {
            g.world.spawnParticle(Particle.BLOCK, vp.getLocation().add(0, 1, 0), 40, 0.3, 0.6, 0.3, Material.REDSTONE_BLOCK.createBlockData());
            g.world.playSound(vp.getLocation(), Sound.ENTITY_PLAYER_DEATH, 1f, 1f);
            if (victim == detective || hasBow(vp)) {
                if (bowDrop == null || !bowDrop.isValid()) bowDrop = floating(vp.getLocation().add(0, 0.8, 0), new ItemStack(Material.BOW), 0.9f);
                if (victim == detective) g.toEvent(o -> o.sendMessage(Text.c(Text.BLUE + "🏹 &fThe detective is dead - the bow is on the ground!")));
            }
        }
        g.eliminate(victim, null, how);
    }

    @Override
    void out(Participant pa) {
        if (pa == murderer || pa == detective) {
            Player p = pa.player();
            if (p != null) p.removePotionEffect(PotionEffectType.GLOWING);
        }
    }

    // ------------------------------------------------------------------ end

    @Override
    boolean decideEnd() {
        if (murderer == null) return false;
        List<Participant> alive = g.alive();
        if (!murderer.alive || murderer.left) {
            List<Participant> win = new ArrayList<>();
            for (Participant p : g.players.values()) if (p != murderer && !p.left) win.add(p);
            reveal();
            g.finishGame(win, win, Text.GREEN + "The innocents won! &7(" + Text.RED + murderer.name + " &7was the murderer)");
            return true;
        }
        boolean othersLeft = false;
        for (Participant p : alive) if (p != murderer) othersLeft = true;
        if (!othersLeft) {
            reveal();
            g.finishGame(List.of(murderer), List.of(murderer), Text.RED + murderer.name + " &fthe murderer won!");
            return true;
        }
        return true; // otherwise keep playing (the default "last one standing" rule doesn't apply)
    }

    @Override
    boolean timeUpEnd() {
        if (murderer == null) return false;
        List<Participant> win = new ArrayList<>();
        for (Participant p : g.alive()) if (p != murderer) win.add(p);
        reveal();
        g.finishGame(win, win, Text.GREEN + "Time is up - the innocents survived! &7(" + Text.RED + murderer.name + " &7was the murderer)");
        return true;
    }

    private void reveal() {
        for (ItemDisplay d : goldDrops) if (d.isValid()) d.remove();
        goldDrops.clear();
        if (bowDrop != null && bowDrop.isValid()) bowDrop.remove();
        String m = murderer == null ? "-" : murderer.name, d = detective == null ? "-" : detective.name;
        g.toEvent(o -> o.sendMessage(Text.c(Text.PREFIX + "Murderer: " + Text.RED + m + " &7• &fDetective: " + Text.BLUE + d)));
    }

    @Override
    Location revivePoint(Participant pa) {
        return randomSpot();
    }

    @Override
    String bar(Participant pa) {
        String role = murderer == null ? "&7..." : pa == murderer ? Text.RED + "&lMURDERER" : pa == detective ? Text.BLUE + "&lDETECTIVE" : Text.GREEN + "&lINNOCENT";
        int n = gold.getOrDefault(pa.id, 0);
        return Text.RED + "&lMURDER MYSTERY &7• " + role + (pa != murderer ? " &7• " + Text.YELLOW + "⛁ " + n : "") + " &7• &f" + g.alive().size() + " alive &7• " + Text.YELLOW + Text.time(g.secondsLeft());
    }
}
