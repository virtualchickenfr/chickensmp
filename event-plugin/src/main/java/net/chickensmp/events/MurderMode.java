package net.chickensmp.events;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    private static final int GRACE_TICKS = 10 * 20;
    /** A new gold ingot every 4 s: the manor is big. */
    private static final int GOLD_TICKS = 80;
    private Participant murderer, detective;
    private final Map<UUID, Integer> gold = new HashMap<>();
    private final List<ItemDisplay> goldDrops = new ArrayList<>();
    private ItemDisplay bowDrop;
    private boolean swordGiven, compassGiven;
    private int goldTicks;
    private final List<int[]> spots = new ArrayList<>();

    MurderMode(EventGame g) {
        super(g);
        voidY = 48;
    }

    // ------------------------------------------------------------------ map

    /**
     * Blackwood Manor, made by server-config/murder-map/gen.py: blocks, Christmas extras and every spot a player can reach.
     * A file maps/blackwood.gz in the plugin folder is used instead of the one in the jar (to try out changes).
     */
    @Override
    void build(Build b) {
        java.io.File own = new java.io.File(g.plugin.getDataFolder(), "maps/blackwood.gz");
        try (java.io.InputStream raw = own.isFile() ? new java.io.FileInputStream(own) : g.plugin.getResource("maps/blackwood.gz");
             java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(raw, 1 << 16), 1 << 16))) {
            org.bukkit.block.data.BlockData[] pal = new org.bukkit.block.data.BlockData[in.readInt()];
            int blocks = in.readInt(), extras = in.readInt(), n = in.readInt();
            for (int i = 0; i < pal.length; i++) pal[i] = Bukkit.createBlockData("minecraft:" + in.readUTF());
            boolean xmas = christmas();
            for (int i = 0; i < blocks + extras; i++) {
                int x = in.readShort(), y = in.readShort(), z = in.readShort();
                org.bukkit.block.data.BlockData d = pal[in.readUnsignedShort()];
                if (i < blocks || xmas) b.data(x, y, z, d);
            }
            for (int i = 0; i < n; i++) spots.add(new int[]{in.readShort(), in.readShort(), in.readShort()});
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Murder Mystery map: " + e.getMessage(), e);
        }
        g.world.setTime(13100); // last light of the day, the lamps already glow
        b.label(0.5, 74.6, 26.5, Text.RED + "&lBLACKWOOD MANOR\n&7Trust nobody", 2f);
        spectate = look(0.5, 86, 34.5, 0.5, 70, 2.5);
    }

    /** 1 December to 6 January: the manor gets its Christmas tree. */
    private static boolean christmas() {
        java.time.LocalDate d = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Berlin"));
        return d.getMonthValue() == 12 || (d.getMonthValue() == 1 && d.getDayOfMonth() <= 6);
    }

    /** Right clicks only open doors. Pots, shelves, candles and beds would change the map (or swallow the sword). */
    static boolean usable(org.bukkit.block.Block b) {
        return b != null && org.bukkit.Tag.WOODEN_DOORS.isTagged(b.getType());
    }

    private Location randomSpot() {
        for (int tries = 0; tries < 60 && !spots.isEmpty(); tries++) {
            int[] s = spots.get(ThreadLocalRandom.current().nextInt(spots.size()));
            org.bukkit.block.Block feet = g.world.getBlockAt(s[0], s[1], s[2]);
            if (feet.isPassable() && feet.getRelative(0, 1, 0).isPassable()) return at(s[0] + 0.5, s[1], s[2] + 0.5);
        }
        return at(0.5, 66, 5.5);
    }

    // ------------------------------------------------------------------ flow

    @Override
    void place(List<Participant> alive) {
        List<Location> used = new ArrayList<>();
        for (Participant pa : alive) {
            Player p = pa.player();
            if (p == null) continue;
            Location l = randomSpot();
            for (int t = 0; t < 40; t++) { // not next to someone else
                Location near = l;
                if (used.stream().noneMatch(o -> o.distanceSquared(near) < 100)) break;
                l = randomSpot();
            }
            used.add(l.clone());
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
        goldTicks = GOLD_TICKS;
        for (int i = 0; i < 12; i++) gold();
        for (Participant pa : list) {
            Player p = pa.player();
            if (p == null) continue;
            String role = pa == murderer ? Text.RED + "&lMURDERER" : pa == detective ? Text.BLUE + "&lDETECTIVE" : Text.GREEN + "&lINNOCENT";
            String sub = pa == murderer ? "&fKill everyone. Your sword comes in 10s." : pa == detective ? "&fFind and shoot the murderer." : "&fSurvive and help find the murderer.";
            p.showTitle(Title.title(Text.c(role), Text.c(sub), Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(4), Duration.ofMillis(600))));
            p.playSound(p.getLocation(), pa == murderer ? Sound.ENTITY_WITHER_SPAWN : Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, pa == murderer ? 1.6f : 1f);
            if (pa == detective) giveBow(p);
            p.sendMessage(Text.c(Text.PREFIX + "Map: " + Text.YELLOW + "Blackwood Manor&f. Two floors, an attic, a cellar and one secret way out."));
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
        if (g.tick % 20 == 0) compass();
        if (g.tick % 10 == 0) g.toEvent(p -> { // a few snowflakes outside
            Location l = p.getLocation();
            if (l.getBlockY() >= 64 && l.getBlock().getLightFromSky() > 9) p.spawnParticle(Particle.WHITE_ASH, l.add(0, 5, 0), 60, 12, 5, 12, 0);
        });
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
            goldTicks = GOLD_TICKS;
            if (goldDrops.size() < 28) gold();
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
                    p.sendActionBar(Text.c(Text.YELLOW + "10 gold &f= " + Text.YELLOW + (hasBow(p) ? "a bow." : "an arrow.")));
                } else p.sendActionBar(Text.c(Text.YELLOW + "⛁ &fGold: " + Text.YELLOW + n + "&7/10"));
                return true;
            });
            if (bowDrop != null && bowDrop.isValid() && pa != murderer && !hasBow(p) && bowDrop.getLocation().distanceSquared(l) < 2.5) {
                bowDrop.remove();
                bowDrop = null;
                giveBow(p);
                p.showTitle(Title.title(Text.c(Text.BLUE + "&lYOU HAVE THE BOW"), Text.c("&fFind the murderer.")));
                g.toEvent(o -> o.sendMessage(Text.c(Text.BLUE + "➳ &fSomeone picked up the detective's bow.")));
            }
        }
        if (bowDrop != null && bowDrop.isValid() && g.tick % 2 == 0) {
            Location l = bowDrop.getLocation();
            l.setYaw(l.getYaw() + 8);
            bowDrop.teleport(l);
            g.world.spawnParticle(Particle.END_ROD, l.clone().add(0, 0.4, 0), 1, 0.1, 0.2, 0.1, 0);
        }
    }

    private void gold() {
        goldDrops.add(floating(randomSpot().add(0, 0.6, 0), new ItemStack(Material.GOLD_INGOT), 0.6f));
    }

    /** When only two are left to find, the murderer gets a compass to the nearest one. */
    private void compass() {
        Player m = murderer.player();
        if (m == null || !murderer.alive || !swordGiven) return;
        List<Participant> others = new ArrayList<>(g.alive());
        others.remove(murderer);
        if (others.isEmpty() || others.size() > 2 || g.players.size() < 4) return;
        Player best = null;
        for (Participant o : others) {
            Player p = o.player();
            if (p != null && p.getWorld().equals(m.getWorld()) && (best == null || p.getLocation().distanceSquared(m.getLocation()) < best.getLocation().distanceSquared(m.getLocation()))) best = p;
        }
        if (best == null) return;
        m.setCompassTarget(best.getLocation());
        if (!compassGiven) {
            compassGiven = true;
            m.getInventory().setItem(4, Items.kit(Material.COMPASS, 1));
            m.sendActionBar(Text.c("&fYour compass points to the " + Text.YELLOW + "nearest player&f."));
            m.playSound(m.getLocation(), Sound.ITEM_LODESTONE_COMPASS_LOCK, 1f, 1f);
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
                    if (sp != null) sp.sendMessage(Text.c(Text.RED + "You shot an innocent player."));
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
                if (victim == detective) g.toEvent(o -> o.sendMessage(Text.c(Text.BLUE + "➳ &fThe detective is dead - the bow is on the ground.")));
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
            g.finishGame(win, win, Text.GREEN + "The innocents won. &7(" + Text.RED + murderer.name + " &7was the murderer)");
            return true;
        }
        boolean othersLeft = false;
        for (Participant p : alive) if (p != murderer) othersLeft = true;
        if (!othersLeft) {
            reveal();
            g.finishGame(List.of(murderer), List.of(murderer), Text.RED + murderer.name + " &fthe murderer won.");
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
        g.finishGame(win, win, Text.GREEN + "Time is up - the innocents survived. &7(" + Text.RED + murderer.name + " &7was the murderer)");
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
