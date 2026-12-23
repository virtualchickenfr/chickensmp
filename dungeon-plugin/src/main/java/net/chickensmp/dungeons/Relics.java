package net.chickensmp.dungeons;

import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Abilities of the relics. They work in every world except the blocked ones. All damage is dealt as an attack of the player,
 * so claims, safe zones, PvP rules and kill credit work like for a normal hit; knockback, fire and freezing are only
 * applied when that hit was allowed.
 */
@SuppressWarnings("UnstableApiUsage")
final class Relics implements Listener {
    static final Key BLANK = Key.key("chickensmp", "blank");

    final Dungeons pl;
    final Random rnd = new Random();
    private final Map<UUID, Map<Relic, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, Throw> thrown = new HashMap<>();
    private final Map<UUID, Integer> trinity = new HashMap<>();
    private final Set<Entity> fx = new HashSet<>();
    private final Map<UUID, Boolean> stars = new HashMap<>();
    // config
    boolean enabled, enchanted = true;
    double damageMult, pvpMult, meleeMult = 1;
    boolean onBack = true;
    List<String> blockedWorlds = List.of();
    final Map<Relic, Integer> cooldownCfg = new EnumMap<>(Relic.class);
    final Map<Relic, Integer> weights = new EnumMap<>(Relic.class);
    final Map<String, Double> chance = new HashMap<>();
    Relic.Rarity broadcastFrom = Relic.Rarity.LEGENDARY;

    Relics(Dungeons pl) {
        this.pl = pl;
        load(pl.getConfig());
        Bukkit.getScheduler().runTaskTimer(pl, this::passives, 40L, 20L);
    }

    void load(FileConfiguration c) {
        enabled = c.getBoolean("relics.enabled", true);
        damageMult = Math.max(0, c.getDouble("relics.ability-damage", 1.0));
        pvpMult = Math.max(0, c.getDouble("relics.ability-damage-players", 1.0));
        meleeMult = Math.max(0.1, c.getDouble("relics.weapon-damage", 1.0));
        enchanted = c.getBoolean("relics.enchanted", true);
        onBack = c.getBoolean("relics.offhand-on-back", true);
        blockedWorlds = c.getStringList("relics.blocked-worlds");
        cooldownCfg.clear();
        weights.clear();
        chance.clear();
        for (Relic r : Relic.values()) {
            cooldownCfg.put(r, Math.max(1, c.getInt("relics.items." + r.id() + ".cooldown", r.cooldown)));
            weights.put(r, Math.max(0, c.getInt("relics.items." + r.id() + ".weight", switch (r.rarity) {
                case RARE -> 50;
                case EPIC -> 20;
                case LEGENDARY -> 8;
                case MYTHIC -> 2;
            })));
        }
        ConfigurationSection s = c.getConfigurationSection("relics.chance");
        if (s != null) for (String k : s.getKeys(false)) chance.put(k, Math.max(0, Math.min(1, s.getDouble(k))));
        try {
            broadcastFrom = Relic.Rarity.valueOf(c.getString("relics.broadcast-from", "LEGENDARY").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            pl.getLogger().warning("relics.broadcast-from must be RARE, EPIC, LEGENDARY or MYTHIC.");
        }
    }

    int cooldown(Relic r) {
        return cooldownCfg.getOrDefault(r, r.cooldown);
    }

    /** What the boss chest gives one player: a relic of this dungeon or null (then he gets bonus loot). */
    Relic roll(String theme, String diff) {
        if (!enabled || rnd.nextDouble() >= chance.getOrDefault(diff, 0.5)) return null;
        int sum = 0;
        List<Relic> pool = new ArrayList<>();
        for (Relic r : Relic.values()) if (r.theme.equals(theme) || r.theme.equals("any")) {
            pool.add(r);
            sum += weights.get(r);
        }
        if (sum <= 0) return null;
        int x = rnd.nextInt(sum);
        for (Relic r : pool) {
            x -= weights.get(r);
            if (x < 0) return r;
        }
        return null;
    }

    /** Chance to get exactly this relic from one boss chest. */
    String percent(Relic r, String diff) {
        String theme = r.theme.equals("any") ? "molten" : r.theme;
        double sum = 0;
        for (Relic x : Relic.values()) if (x.theme.equals(theme) || x.theme.equals("any")) sum += weights.get(x);
        double v = sum <= 0 ? 0 : 100 * chance.getOrDefault(diff, 0.5) * weights.get(r) / sum;
        return String.format(java.util.Locale.ROOT, v < 10 ? "%.1f" : "%.0f", v) + " %";
    }

    // ------------------------------------------------------------------ rules

    /** Is this player allowed to use relic abilities where he is right now? */
    boolean canUse(Player p) {
        if (!enabled || p.getGameMode() == GameMode.SPECTATOR || p.isDead()) return false;
        String wn = p.getWorld().getName();
        for (String b : blockedWorlds) if (wn.equals(b) || (b.endsWith("*") && wn.startsWith(b.substring(0, b.length() - 1)))) return false;
        if (p.getWorld() == pl.world) return pl.runOf.containsKey(p.getUniqueId()) || p.hasPermission("chickensmp.dungeons.build");
        return true;
    }

    private boolean victim(Player p, Entity e) {
        if (e == p || !(e instanceof LivingEntity le) || le.isDead() || !le.isValid() || le.isInvulnerable()) return false;
        if (e instanceof ArmorStand || e instanceof Mannequin || e instanceof Villager) return false;
        if (e instanceof Tameable t && t.isTamed() && p.getUniqueId().equals(t.getOwnerUniqueId())) return false;
        if (e instanceof Player o) return o.getGameMode() != GameMode.CREATIVE && o.getGameMode() != GameMode.SPECTATOR && p.canSee(o);
        return !e.hasMetadata("NPC");
    }

    private LivingEntity hitTarget;
    private boolean hitAllowed;

    /** Hits a target as an attack of the player; false when a plugin or rule forbids it. */
    private boolean hit(Player p, LivingEntity t, double dmg) {
        if (!victim(p, t)) return false;
        dmg *= damageMult * (t instanceof Player ? pvpMult : 1);
        hitTarget = t;
        hitAllowed = false;
        try {
            t.setNoDamageTicks(0);
            t.damage(dmg, p);
        } finally {
            hitTarget = null;
        }
        return hitAllowed;
    }

    /** An ability hit must not look like a normal melee swing to other handlers of ours. */
    boolean abilityHit() {
        return hitTarget != null;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onHitResult(EntityDamageByEntityEvent e) {
        if (hitTarget != null && e.getEntity() == hitTarget) hitAllowed = !e.isCancelled();
    }

    private Collection<LivingEntity> near(Location l, double r) {
        Collection<LivingEntity> c = l.getWorld().getNearbyLivingEntities(l, r + 0.6, r + 1.2, r + 0.6);
        c.removeIf(e -> e.getBoundingBox().getCenter().distance(l.toVector()) > r + e.getWidth() / 2 + 0.9);
        return c;
    }

    private long left(Player p, Relic r) {
        Long u = cooldowns.getOrDefault(p.getUniqueId(), Map.of()).get(r);
        return u == null ? 0 : u - System.currentTimeMillis();
    }

    private void cool(Player p, Relic r, double sec) {
        cooldowns.computeIfAbsent(p.getUniqueId(), k -> new EnumMap<>(Relic.class)).put(r, System.currentTimeMillis() + (long) (sec * 1000));
        p.setCooldown(r.cooldownKey(), (int) (sec * 20));
    }

    // ------------------------------------------------------------------ right click

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Relic r = Relic.of(e.getItem());
        Throw t = thrown.get(p.getUniqueId());
        if (t != null && r != null && r == t.relic) {
            e.setUseItemInHand(Event.Result.DENY);
            t.clickAgain();
            return;
        }
        if (r == null || r.verb == null) return;
        Block b = e.getClickedBlock();
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && b != null && !p.isSneaking() && b.getType().isInteractable() && e.useInteractedBlock() != Event.Result.DENY) return;
        e.setUseItemInHand(Event.Result.DENY); // no log stripping etc.
        if (!canUse(p)) {
            Txt.bar(p, Txt.RED + "✖ &fRelic abilities don't work here.");
            return;
        }
        long left = left(p, r);
        if (left > 0) {
            if (left > 400) Txt.bar(p, r.rarity.col + r.title + " &fis ready in " + Txt.YELLOW + String.format(java.util.Locale.ROOT, "%.1f", left / 1000.0) + "s");
            if (!p.hasCooldown(e.getItem())) p.setCooldown(r.cooldownKey(), (int) (left / 50));
            return;
        }
        use(p, r, e.getItem());
    }

    void use(Player p, Relic r, ItemStack it) {
        cool(p, r, cooldown(r));
        p.swingMainHand();
        switch (r) {
            case EMBERREAPER, VOIDREAPER, WINTERPIERCER -> new Throw(p, r).begin();
            case WARDENBREAKER -> slam(p);
            case CINDER_FANG -> dash(p);
            case ICEBREAKER -> spikes(p, p.getLocation(), 15, 7);
            case BLIZZARD_STAFF -> shards(p);
            case RIFTBLADE -> blink(p);
            case SINGULARITY -> hole(p);
            case TRINITY -> trinity(p);
            default -> {
            }
        }
        if (p.getGameMode() != GameMode.CREATIVE) p.damageItemStack(EquipmentSlot.HAND, 2);
    }

    // ------------------------------------------------------------------ helpers for the show

    ItemDisplay show(Location at, String model, float scale, Quaternionf rot) {
        Location l = at.clone();
        l.setYaw(0);
        l.setPitch(0);
        ItemDisplay d = l.getWorld().spawn(l, ItemDisplay.class, x -> {
            x.setItemStack(Relic.modelItem(model));
            x.setPersistent(false);
            x.setBrightness(new Display.Brightness(15, 15));
            x.setViewRange(2.5f);
            x.setTeleportDuration(1);
            x.setInterpolationDuration(1);
            x.setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(scale), new Quaternionf()));
            x.getPersistentDataContainer().set(Relic.THROWN, PersistentDataType.STRING, "fx");
        });
        fx.add(d);
        return d;
    }

    static void pose(Display d, Vector3f off, Quaternionf rot, float scale, int ticks) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(new Transformation(off, rot, new Vector3f(scale), new Quaternionf()));
    }

    void track(Entity d) {
        fx.add(d);
    }

    void drop(Entity d) {
        fx.remove(d);
        if (d.isValid()) d.remove();
    }

    /** Points the model's up axis along a direction. */
    static Quaternionf along(Vector v) {
        return new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) v.getX(), (float) v.getY(), (float) v.getZ()));
    }

    static void dust(Location l, int rgb, float size, int n, double spread) {
        l.getWorld().spawnParticle(Particle.DUST, l, n, spread, spread, spread, 0, new Particle.DustOptions(Color.fromRGB(rgb), size));
    }

    /** The ground below this spot (5 down), or on top of the block it is in (3 up), or null. Never a ceiling above it. */
    static Location ground(Location l) {
        Block x = l.getBlock();
        boolean open = x.isPassable();
        for (int i = 0; i <= (open ? 5 : 3); i++) {
            Block b = x.getRelative(0, open ? -i : i, 0);
            if (!b.isPassable() && b.getRelative(0, 1, 0).isPassable()) return new Location(l.getWorld(), l.getX(), b.getY() + Math.max(0.1, Math.min(1, b.getBoundingBox().getHeight())), l.getZ());
        }
        return null;
    }

    private void wave(Location c, double r, String style) {
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20;
            Location l = c.clone().add(Math.cos(a) * r, 0.25, Math.sin(a) * r);
            switch (style) {
                case "frost" -> {
                    l.getWorld().spawnParticle(Particle.SNOWFLAKE, l, 2, 0.1, 0.1, 0.1, 0.02);
                    dust(l, 0x7CD0FF, 1.4f, 1, 0.1);
                }
                case "void" -> {
                    l.getWorld().spawnParticle(Particle.REVERSE_PORTAL, l, 2, 0.1, 0.1, 0.1, 0.02);
                    dust(l, 0xC840FF, 1.4f, 1, 0.1);
                }
                default -> l.getWorld().spawnParticle(Particle.FLAME, l, 2, 0.1, 0.1, 0.1, 0.02);
            }
        }
    }

    /** Hits everybody around a spot who is not in `done` yet. */
    private void around(Player p, Location c, double r, double dmg, Set<UUID> done, java.util.function.Consumer<LivingEntity> then) {
        for (LivingEntity e : near(c, r)) if (done.add(e.getUniqueId()) && victim(p, e) && hit(p, e, dmg)) then.accept(e);
    }

    private static void burn(LivingEntity e, int ticks) {
        e.setFireTicks(Math.max(e.getFireTicks(), ticks));
    }

    private static void slow(LivingEntity t, int level, int ticks) {
        t.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, ticks, level - 1, false, true, true));
        t.setFreezeTicks(Math.min(t.getMaxFreezeTicks() + 40, t.getFreezeTicks() + ticks));
    }

    // ------------------------------------------------------------------ throwing (both scythes, the spear)

    /** A thrown weapon: flies out, comes back; the item in the inventory is invisible and locked meanwhile. */
    final class Throw extends BukkitRunnable {
        final Player p;
        final Relic relic;
        final World w;
        final boolean spear;
        final Set<UUID> hitOut = new HashSet<>(), hitBack = new HashSet<>();
        Location at;
        Vector dir;
        ItemDisplay d;
        int t, stuck;
        double flown, spin;
        boolean back, done;

        Throw(Player p, Relic relic) {
            this.p = p;
            this.relic = relic;
            w = p.getWorld();
            spear = relic == Relic.WINTERPIERCER;
        }

        void begin() {
            thrown.put(p.getUniqueId(), this);
            ItemStack it = p.getInventory().getItemInMainHand();
            it.editPersistentDataContainer(c -> c.set(Relic.THROWN, PersistentDataType.BYTE, (byte) 1));
            it.setData(DataComponentTypes.ITEM_MODEL, BLANK);
            p.getInventory().setItemInMainHand(it);
            dir = p.getEyeLocation().getDirection();
            at = p.getEyeLocation().add(dir.clone().multiply(0.8)).add(0, -0.25, 0);
            d = show(at, relic.id(), spear ? 0.9f : 0.85f, rot());
            w.playSound(at, spear ? Sound.ITEM_TRIDENT_THROW : Sound.ENTITY_BREEZE_SHOOT, 1.2f, spear ? 1.1f : 0.7f);
            w.playSound(at, relic == Relic.EMBERREAPER ? Sound.ITEM_FIRECHARGE_USE : relic == Relic.VOIDREAPER ? Sound.ENTITY_ENDERMAN_SCREAM : Sound.BLOCK_GLASS_BREAK, 0.6f, 1.4f);
            runTaskTimer(pl, 1L, 1L);
        }

        private Quaternionf rot() {
            if (spear) return along(back ? dir.clone().multiply(-1) : dir);
            // the scythe spins like a saw blade, tilted back so the thrower sees its face
            Vector o = back ? dir.clone().multiply(-1) : dir;
            float yaw = (float) Math.atan2(o.getX(), o.getZ());
            return new Quaternionf().rotateY(yaw).rotateX(-0.62f).rotateZ(0.2f).rotateY((float) spin).rotateX((float) Math.PI / 2);
        }

        @Override
        public void run() {
            t++;
            if (!p.isOnline() || p.isDead() || p.getWorld() != w || t > 140) {
                end(false);
                return;
            }
            if (stuck > 0) {
                if (--stuck == 0) {
                    back = true;
                    w.playSound(at, Sound.ITEM_TRIDENT_RETURN, 1f, 1.2f);
                }
                return;
            }
            double speed = spear ? (back ? 1.9 : 2.0) : back ? Math.min(1.7, 0.5 + (t - 10) * 0.08) : Math.max(0.45, 1.5 - flown * 0.062);
            if (back) {
                Vector home = p.getEyeLocation().add(0, -0.4, 0).toVector().subtract(at.toVector());
                if (home.length() < speed + 0.6) {
                    end(true);
                    return;
                }
                dir = home.normalize();
            } else {
                RayTraceResult rt = w.rayTraceBlocks(at, dir, speed + 0.4, FluidCollisionMode.NEVER, true);
                if (rt != null && rt.getHitBlock() != null) {
                    at = rt.getHitPosition().toLocation(w).subtract(dir.clone().multiply(spear ? 0.3 : 0.7));
                    if (spear) burst(null);
                    else {
                        w.playSound(at, Sound.BLOCK_ANVIL_LAND, 0.5f, 1.7f);
                        w.spawnParticle(Particle.CRIT, at, 14, 0.2, 0.2, 0.2, 0.3);
                        turn();
                    }
                    move();
                    return;
                }
            }
            for (int i = 0; i < 2; i++) { // two steps per tick, so nothing is skipped
                at.add(dir.clone().multiply(speed / 2));
                if (cut()) return;
            }
            if (!back) {
                flown += speed;
                if (flown >= (spear ? 46 : 22)) turn();
            }
            spin += 0.95;
            trail();
            move();
        }

        private void move() {
            Location l = at.clone();
            l.setYaw(0);
            l.setPitch(0);
            d.teleport(l);
            pose(d, new Vector3f(), rot(), spear ? 0.9f : 0.85f, 1);
        }

        private boolean cut() {
            for (LivingEntity e : near(at, spear ? 0.65 : 1.5)) {
                if (!(back ? hitBack : hitOut).add(e.getUniqueId()) || !victim(p, e)) continue;
                if (spear && back) continue;
                if (!hit(p, e, spear ? 10 : 7)) continue;
                if (spear) {
                    at = e.getLocation().add(0, e.getHeight() * 0.6, 0);
                    burst(e);
                    move();
                    return true;
                }
                Pic.slash(Relics.this, e.getLocation().add(0, e.getHeight() / 2, 0), relic == Relic.EMBERREAPER ? Pic.FIRE : Pic.VOID, 2.6);
                w.playSound(e.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
                if (relic == Relic.EMBERREAPER) e.setFireTicks(Math.max(e.getFireTicks(), 80));
                else e.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 40, 0, false, false, false));
            }
            return false;
        }

        private void trail() {
            switch (relic) {
                case EMBERREAPER -> {
                    for (int i = 0; i < 2; i++) {
                        double a = spin + i * Math.PI;
                        w.spawnParticle(Particle.FLAME, at.clone().add(Math.cos(a) * 1.2, 0, Math.sin(a) * 1.2), 2, 0.05, 0.05, 0.05, 0.01);
                    }
                    w.spawnParticle(Particle.SMALL_FLAME, at, 3, 0.3, 0.1, 0.3, 0.01);
                    if (t % 6 == 0) w.spawnParticle(Particle.LAVA, at, 1);
                }
                case VOIDREAPER -> {
                    for (int i = 0; i < 2; i++) {
                        double a = spin + i * Math.PI;
                        dust(at.clone().add(Math.cos(a) * 1.2, 0, Math.sin(a) * 1.2), 0xDC4DFF, 1.1f, 2, 0.04);
                    }
                    w.spawnParticle(Particle.REVERSE_PORTAL, at, 4, 0.3, 0.1, 0.3, 0.02);
                }
                default -> {
                    w.spawnParticle(Particle.SNOWFLAKE, at, 3, 0.1, 0.1, 0.1, 0.02);
                    dust(at, 0x9ADCFF, 1f, 2, 0.08);
                }
            }
            if (!spear && t % 3 == 0) w.playSound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.55f, 0.6f);
        }

        /** The farthest point: the Emberreaper explodes there, then both scythes come back. */
        private void turn() {
            back = true;
            if (spear) return;
            boolean fire = relic == Relic.EMBERREAPER;
            Pic.flash(Relics.this, at, fire ? Pic.FIRE : Pic.VOID, 3);
            if (!fire) return;
            Pic.blast(Relics.this, at, Pic.Sheet.BOOM, 4.2);
            w.spawnParticle(Particle.LAVA, at, 10, 0.4, 0.3, 0.4);
            w.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.3f);
            around(p, at, 2.6, 4, new HashSet<>(), e -> burn(e, 100));
        }

        /** The spear hit something: ice burst, stays there for a moment. */
        private void burst(LivingEntity target) {
            stuck = 14;
            w.playSound(at, Sound.BLOCK_GLASS_BREAK, 1.4f, 0.6f);
            w.playSound(at, Sound.ITEM_TRIDENT_HIT_GROUND, 1f, 0.8f);
            w.spawnParticle(Particle.BLOCK, at, 40, 0.6, 0.5, 0.6, Material.PACKED_ICE.createBlockData());
            w.spawnParticle(Particle.SNOWFLAKE, at, 40, 0.8, 0.8, 0.8, 0.08);
            if (target != null) slow(target, 4, 70);
            Set<UUID> hurt = new HashSet<>();
            if (target != null) hurt.add(target.getUniqueId());
            around(p, at, 3.8, 5, hurt, e -> slow(e, 2, 70));
            Pic.flash(Relics.this, at, Pic.ICE, 4);
            Location g = ground(at);
            if (g != null && g.distance(at) < 3.5) {
                spike(g, 1f, 26);
                Pic.shock(Relics.this, g, Pic.ICE, 4.2, 12);
                for (int i = 0; i < 5; i++) {
                    double a = i * Math.PI * 2 / 5 + rnd.nextDouble() * 0.5;
                    Location o = ground(g.clone().add(Math.cos(a) * 1.9, 0, Math.sin(a) * 1.9));
                    if (o != null) Bukkit.getScheduler().runTaskLater(pl, () -> spike(o, 0.55f + rnd.nextFloat() * 0.25f, 22), 1 + i);
                }
            }
        }

        void clickAgain() {
            if (relic != Relic.VOIDREAPER || t < 4 || done || at == null) return;
            Location to = safe(at, dir);
            if (to == null) {
                Txt.bar(p, Txt.RED + "✖ &fNo room to teleport there.");
                return;
            }
            if (!jump(p, to)) return;
            end(true);
            Location c = p.getLocation();
            Pic.blast(Relics.this, c.clone().add(0, 1, 0), Pic.Sheet.BOOM_VOID, 3.6);
            Pic.shock(Relics.this, c, Pic.VOID, 3.8, 11);
            w.playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.45f, 1.7f);
            around(p, c.clone().add(0, 0.9, 0), 3.4, 5, new HashSet<>(), e -> {
                Vector v = e.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (v.lengthSquared() > 0.01) e.setVelocity(v.normalize().multiply(0.45).setY(0.35));
            });
        }

        void end(boolean caught) {
            if (done) return;
            done = true;
            try {
                cancel();
            } catch (IllegalStateException ignored) {
            }
            thrown.remove(p.getUniqueId(), this);
            if (d != null) drop(d);
            restore(p);
            if (caught) {
                p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1f, 1.3f);
                p.playSound(p.getLocation(), Sound.ITEM_TRIDENT_RETURN, 0.7f, 1.4f);
                p.swingMainHand();
            }
        }
    }

    /** Gives every relic that was in the air its normal look back. */
    void restore(Player p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (fix(it)) inv.setItem(i, it);
        }
        ItemStack cur = p.getItemOnCursor();
        if (fix(cur)) p.setItemOnCursor(cur);
    }

    private static boolean fix(ItemStack it) {
        Relic r = Relic.of(it);
        if (r == null || !it.getPersistentDataContainer().has(Relic.THROWN)) return false;
        it.editPersistentDataContainer(c -> c.remove(Relic.THROWN));
        it.setData(DataComponentTypes.ITEM_MODEL, r.model());
        return true;
    }

    static boolean flying(ItemStack it) {
        return it != null && !it.isEmpty() && it.getPersistentDataContainer().has(Relic.THROWN);
    }

    // ------------------------------------------------------------------ teleport helpers

    private static boolean room(Location l) {
        return l.getBlock().isPassable() && l.getBlock().getRelative(0, 1, 0).isPassable();
    }

    private static Location safe(Location at, Vector dir) {
        for (double back = 0; back <= 2.5; back += 0.5) for (double dy : new double[]{-1, 0, -0.5, 0.5, 1}) {
            Location l = at.clone().subtract(dir.clone().multiply(back)).add(0, dy, 0);
            if (room(l) && l.getY() > l.getWorld().getMinHeight() + 1) return l;
        }
        return null;
    }

    /** Teleports like an ender pearl would (so regions that forbid pearls forbid this too). */
    private boolean jump(Player p, Location to) {
        Location from = p.getLocation();
        to = to.clone();
        to.setYaw(from.getYaw());
        to.setPitch(from.getPitch());
        Run run = pl.runOf.get(p.getUniqueId());
        boolean dungeon = run != null && p.getWorld() == pl.world;
        if (dungeon && !run.canStand(to)) return false;
        if (dungeon) pl.allowTeleport(p.getUniqueId());
        // our own guard blocks pearl teleports in the dungeon world, so runs use the plugin cause
        if (!p.teleport(to, dungeon ? PlayerTeleportEvent.TeleportCause.PLUGIN : PlayerTeleportEvent.TeleportCause.ENDER_PEARL)) {
            Txt.bar(p, Txt.RED + "✖ &fYou can't teleport here.");
            return false;
        }
        p.setFallDistance(0);
        for (Location l : List.of(from, to)) {
            l.getWorld().spawnParticle(Particle.REVERSE_PORTAL, l.clone().add(0, 1, 0), 50, 0.3, 0.7, 0.3, 0.06);
            l.getWorld().playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
        }
        return true;
    }

    // ------------------------------------------------------------------ Wardenbreaker

    private void slam(Player p) {
        World w = p.getWorld();
        Location g0 = ground(p.getLocation());
        double height = g0 == null ? 0 : Math.max(0, p.getLocation().getY() - g0.getY());
        Location c = g0 == null ? p.getLocation() : g0;
        double dmg = 8 + Math.min(6, height * 1.5);
        w.playSound(c, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.4f, 0.7f);
        w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 0.7f, 0.8f);
        w.playSound(c, Sound.BLOCK_ANVIL_LAND, 0.5f, 0.5f);
        w.spawnParticle(Particle.LAVA, c.clone().add(0, 0.3, 0), 24, 0.8, 0.2, 0.8);
        w.spawnParticle(Particle.EXPLOSION, c.clone().add(0, 0.4, 0), 2, 0.6, 0.1, 0.6);
        Pic.crack(this, c, Pic.FIRE, 8.5, 26);
        Pic.shock(this, c, Pic.FIRE, 7.5, 13);
        Pic.blast(this, c.clone().add(0, 1, 0), Pic.Sheet.BOOM, 4.5);
        Set<UUID> done = new HashSet<>();
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                double r = 1.2 + t * 1.15;
                if (t++ > 5) {
                    cancel();
                    return;
                }
                int n = 5 + t * 3;
                for (int i = 0; i < n; i++) {
                    double a = 2 * Math.PI * i / n + t * 0.4;
                    Location l = ground(c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r));
                    if (l == null) continue;
                    chunk(l, a);
                    w.spawnParticle(Particle.BLOCK, l, 6, 0.3, 0.1, 0.3, l.clone().add(0, -0.5, 0).getBlock().getBlockData());
                }
                wave(c, r, "molten");
                if (!p.isOnline()) return;
                for (LivingEntity e : near(c.clone().add(0, 0.8, 0), r + 0.6)) {
                    if (!done.add(e.getUniqueId()) || !victim(p, e) || !hit(p, e, dmg)) continue;
                    Vector v = e.getLocation().toVector().subtract(c.toVector()).setY(0);
                    if (v.lengthSquared() < 0.01) v = new Vector(0.01, 0, 0);
                    e.setVelocity(v.normalize().multiply(0.45).setY(0.8));
                    burn(e, 40);
                }
            }
        }.runTaskTimer(pl, 0L, 2L);
    }

    /** A glowing rock jumps out of the ground and falls back. */
    private void chunk(Location l, double yaw) {
        float sc = 0.35f + rnd.nextFloat() * 0.3f;
        Quaternionf q = new Quaternionf().rotateXYZ(rnd.nextFloat() * 3, (float) yaw, rnd.nextFloat() * 3);
        ItemDisplay d = show(l, "fx_magma", 0.05f, q);
        float up = 0.5f + rnd.nextFloat() * 0.7f;
        Bukkit.getScheduler().runTaskLater(pl, () -> pose(d, new Vector3f(0, up, 0), new Quaternionf(q).rotateX(1.2f), sc, 5), 2L);
        Bukkit.getScheduler().runTaskLater(pl, () -> pose(d, new Vector3f(0, -0.4f, 0), new Quaternionf(q).rotateX(2.2f), sc * 0.8f, 7), 8L);
        Bukkit.getScheduler().runTaskLater(pl, () -> drop(d), 16L);
    }

    /** Stuff that jumps out of the ground when the boss chest lands. */
    void debris(Location l, double yaw, String style) {
        if (style.equals("frost")) {
            spike(l, 0.55f + rnd.nextFloat() * 0.35f, 14);
            return;
        }
        if (style.equals("molten")) {
            chunk(l, yaw);
            return;
        }
        Quaternionf q = new Quaternionf().rotateXYZ(rnd.nextFloat() * 3, (float) yaw, rnd.nextFloat() * 3);
        ItemDisplay d = show(l, "fx_magma", 0.05f, q);
        d.setItemStack(new ItemStack(rnd.nextBoolean() ? Material.CRYING_OBSIDIAN : Material.PURPUR_BLOCK));
        float sc = 0.4f + rnd.nextFloat() * 0.4f, up = 0.6f + rnd.nextFloat() * 0.8f;
        Bukkit.getScheduler().runTaskLater(pl, () -> pose(d, new Vector3f(0, up, 0), new Quaternionf(q).rotateX(1.2f), sc, 5), 2L);
        Bukkit.getScheduler().runTaskLater(pl, () -> pose(d, new Vector3f(0, -0.4f, 0), new Quaternionf(q).rotateX(2.2f), sc * 0.8f, 7), 8L);
        Bukkit.getScheduler().runTaskLater(pl, () -> drop(d), 16L);
    }

    // ------------------------------------------------------------------ Cinder Fang

    private void dash(Player p) {
        World w = p.getWorld();
        Vector dir = p.getEyeLocation().getDirection();
        dir.setY(Math.max(-0.35, Math.min(0.45, dir.getY()))).normalize();
        p.setVelocity(dir.clone().multiply(1.45).add(new Vector(0, 0.28, 0)));
        p.setFallDistance(0);
        w.playSound(p.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1f, 0.8f);
        w.playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.8f, 1.3f);
        Set<UUID> done = new HashSet<>();
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (++t > 10 || !p.isOnline() || p.isDead() || p.getWorld() != w) {
                    cancel();
                    if (t <= 10 || !p.isOnline()) return;
                    p.setVelocity(dir.clone().multiply(0.12)); // stop after about 10 blocks, with a burst of fire
                    Location c = p.getLocation();
                    Pic.blast(Relics.this, c.clone().add(0, 1, 0), Pic.Sheet.BOOM, 3.6);
                    Pic.shock(Relics.this, c, Pic.FIRE, 3.4, 10);
                    w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 0.7f, 1.5f);
                    around(p, c.clone().add(0, 0.9, 0), 3, 4, new HashSet<>(), e -> burn(e, 80));
                    return;
                }
                p.setFallDistance(0);
                Location c = p.getLocation().add(0, 0.9, 0);
                w.spawnParticle(Particle.FLAME, c, 14, 0.3, 0.45, 0.3, 0.03);
                w.spawnParticle(Particle.LAVA, c, 1);
                dust(c, 0xFF7A08, 1.6f, 6, 0.3);
                for (LivingEntity e : near(c, 1.5)) {
                    if (!done.add(e.getUniqueId()) || !victim(p, e) || !hit(p, e, 6)) continue;
                    e.setFireTicks(Math.max(e.getFireTicks(), 80));
                    Pic.slash(Relics.this, e.getLocation().add(0, e.getHeight() / 2, 0), Pic.FIRE, 2.4);
                    w.playSound(e.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 0.8f);
                }
            }
        }.runTaskTimer(pl, 0L, 1L);
    }

    // ------------------------------------------------------------------ Icebreaker + spikes

    private void spike(Location ground, float scale, int stay) {
        Quaternionf q = new Quaternionf().rotateY(rnd.nextFloat() * 6.28f);
        ItemDisplay d = show(ground, "fx_spike", scale, q);
        d.setTransformation(new Transformation(new Vector3f(0, -1.5f * scale, 0), q, new Vector3f(scale * 0.6f, 0.1f, scale * 0.6f), new Quaternionf()));
        Bukkit.getScheduler().runTaskLater(pl, () -> pose(d, new Vector3f(0, 0, 0), q, scale, 3), 2L);
        Bukkit.getScheduler().runTaskLater(pl, () -> pose(d, new Vector3f(0, -1.6f * scale, 0), q, scale * 0.8f, 8), stay);
        Bukkit.getScheduler().runTaskLater(pl, () -> drop(d), stay + 9L);
        ground.getWorld().spawnParticle(Particle.BLOCK, ground, 14, 0.35, 0.3, 0.35, Material.PACKED_ICE.createBlockData());
        ground.getWorld().spawnParticle(Particle.SNOWFLAKE, ground.clone().add(0, 0.6, 0), 6, 0.3, 0.5, 0.3, 0.03);
    }

    private void spikes(Player p, Location from, int len, double dmg) {
        World w = p.getWorld();
        Vector dir = from.getDirection().setY(0);
        if (dir.lengthSquared() < 0.01) dir = new Vector(0, 0, 1);
        final Vector dd = dir.normalize();
        Set<UUID> done = new HashSet<>();
        w.playSound(from, Sound.ITEM_MACE_SMASH_GROUND, 1f, 1.2f);
        new BukkitRunnable() {
            int i;
            Location last = from.clone();

            @Override
            public void run() {
                if (++i > len || !p.isOnline()) {
                    cancel();
                    if (p.isOnline()) finish(last);
                    return;
                }
                Location next = last.clone().add(dd);
                Location g = ground(next);
                if (g == null || Math.abs(g.getY() - last.getY()) > 2.1) { // wall or cliff
                    cancel();
                    if (i > 2) finish(last);
                    return;
                }
                last = g.clone();
                last.setDirection(dd);
                Location at = g.clone().add((rnd.nextDouble() - 0.5) * 0.5, 0, (rnd.nextDouble() - 0.5) * 0.5);
                spike(at, 0.75f + i * 0.045f, 24);
                if (i % 3 == 1) Pic.crack(Relics.this, g, Pic.ICE, 3, 18);
                w.playSound(g, Sound.BLOCK_GLASS_BREAK, 0.8f, 0.6f + i * 0.05f);
                for (LivingEntity e : near(g.clone().add(0, 0.9, 0), 1.5)) {
                    if (!done.add(e.getUniqueId()) || !victim(p, e) || !hit(p, e, dmg)) continue;
                    e.setVelocity(dd.clone().multiply(0.2).setY(0.62));
                    slow(e, 2, 60);
                }
            }

            /** The end of the line breaks open. */
            void finish(Location c) {
                w.playSound(c, Sound.BLOCK_GLASS_BREAK, 1.4f, 0.5f);
                Pic.shock(Relics.this, c, Pic.ICE, 3.8, 11);
                Pic.flash(Relics.this, c.clone().add(0, 1, 0), Pic.ICE, 3.5);
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3;
                    Location o = ground(c.clone().add(Math.cos(a) * 1.7, 0, Math.sin(a) * 1.7));
                    if (o != null) spike(o, 1f, 24);
                }
                around(p, c.clone().add(0, 0.9, 0), 3.2, 5, done, e -> {
                    e.setVelocity(new Vector(0, 0.6, 0));
                    slow(e, 3, 70);
                });
            }
        }.runTaskTimer(pl, 0L, 1L);
    }

    // ------------------------------------------------------------------ Blizzard Staff

    private void shards(Player p) {
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 1.4f);
        w.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.2f, 1.2f);
        Location m = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(1.6));
        Pic.facing(this, Pic.Sheet.ARCANE, m, Pic.ICE, p.getYaw(), p.getPitch()).size(2.6).spin(18, 7);
        for (int i = 0; i < 7; i++) {
            final double side = (i - 3) * 0.5;
            final int wait = i * 2;
            new BukkitRunnable() {
                Location at;
                Vector v;
                ItemDisplay d;
                int t = -wait;

                @Override
                public void run() {
                    if (!p.isOnline() || p.getWorld() != w || ++t > 60) {
                        stop();
                        return;
                    }
                    if (t < 1) return;
                    if (d == null) {
                        Vector look = p.getEyeLocation().getDirection();
                        Vector right = new Vector(-look.getZ(), 0, look.getX());
                        if (right.lengthSquared() > 0.001) right.normalize();
                        at = p.getEyeLocation().add(right.multiply(side)).add(0, 0.35 - Math.abs(side) * 0.3, 0).add(look.clone().multiply(0.6));
                        v = look.multiply(0.85);
                        d = show(at, "fx_shard", 0.85f, along(v));
                        w.playSound(at, Sound.ITEM_TRIDENT_THROW, 0.5f, 1.8f);
                        return;
                    }
                    LivingEntity best = null;
                    double bd = 14 * 14;
                    if (t > 3) for (LivingEntity e : w.getNearbyLivingEntities(at, 14)) {
                        if (!victim(p, e)) continue;
                        Vector to = e.getBoundingBox().getCenter().subtract(at.toVector());
                        double ds = to.lengthSquared();
                        if (ds < bd && (ds < 4 || to.angle(v) < 1.15)) {
                            bd = ds;
                            best = e;
                        }
                    }
                    if (best != null) {
                        Vector want = best.getBoundingBox().getCenter().subtract(at.toVector()).normalize();
                        v = v.normalize().multiply(0.72).add(want.multiply(0.4)).normalize().multiply(0.95);
                    }
                    if (w.rayTraceBlocks(at, v, v.length(), FluidCollisionMode.NEVER, true) != null) {
                        pop();
                        return;
                    }
                    at.add(v);
                    Location l = at.clone();
                    l.setYaw(0);
                    l.setPitch(0);
                    d.teleport(l);
                    pose(d, new Vector3f(), along(v).rotateY(t * 0.5f), 0.85f, 1);
                    dust(at, 0x9ADCFF, 0.8f, 2, 0.05);
                    for (LivingEntity e : near(at, 0.6)) if (victim(p, e)) {
                        if (hit(p, e, 2.5)) slow(e, 1, 50);
                        pop();
                        return;
                    }
                }

                void pop() {
                    w.spawnParticle(Particle.BLOCK, at, 14, 0.15, 0.15, 0.15, Material.ICE.createBlockData());
                    w.playSound(at, Sound.BLOCK_GLASS_BREAK, 0.7f, 1.6f);
                    Pic.flash(Relics.this, at, Pic.ICE, 1.6);
                    stop();
                }

                void stop() {
                    cancel();
                    if (d != null) drop(d);
                }
            }.runTaskTimer(pl, 0L, 1L);
        }
    }

    // ------------------------------------------------------------------ Riftblade

    private void blink(Player p) {
        World w = p.getWorld();
        Location from = p.getLocation();
        Vector dir = p.getEyeLocation().getDirection();
        dir.setY(Math.max(-0.4, Math.min(0.4, dir.getY()))).normalize();
        Location best = null;
        for (double s = 0.5; s <= 9; s += 0.5) {
            Location l = from.clone().add(dir.clone().multiply(s));
            if (!room(l)) {
                Location up = l.clone().add(0, 1, 0);
                if (dir.getY() > -0.2 && room(up) && room(l.clone().add(0, 1, 0))) l = up;
                else break;
            }
            best = l;
        }
        if (best == null || !jump(p, best)) {
            cool(p, Relic.RIFTBLADE, 1);
            return;
        }
        Location to = best;
        double len = Math.max(0.1, from.distance(to));
        Set<UUID> done = new HashSet<>();
        List<LivingEntity> cut = new ArrayList<>();
        for (int i = 0; i < 3; i++) Pic.facing(this, Pic.Sheet.ARC, from.clone().add(to.toVector().subtract(from.toVector()).multiply((i + 0.5) / 3)).add(0, 1, 0), Pic.VOID, from.getYaw(), 90).size(4.4).roll(i % 2 * 180).apply(0).play(1);
        for (double s = 0; s <= len; s += 0.4) {
            Location l = from.clone().add(to.toVector().subtract(from.toVector()).multiply(s / len)).add(0, 1, 0);
            dust(l, 0xDC4DFF, 1.5f, 2, 0.08);
            w.spawnParticle(Particle.DUST, l.clone().add(0, 0.15, 0), 1, 0, 0, 0, 0, new Particle.DustOptions(Color.WHITE, 0.9f));
            for (LivingEntity e : near(l, 1.2)) {
                if (!done.add(e.getUniqueId()) || !victim(p, e) || !hit(p, e, 8)) continue;
                cut.add(e);
                Pic.slash(this, e.getLocation().add(0, e.getHeight() / 2, 0), Pic.VOID, 2.6);
                w.playSound(e.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 0.7f);
            }
        }
        w.playSound(to, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.6f);
        w.playSound(to, Sound.ENTITY_BREEZE_SLIDE, 0.6f, 1.6f);
        if (cut.isEmpty()) return;
        Bukkit.getScheduler().runTaskLater(pl, () -> { // the rift closes: a second cut
            if (p.isOnline()) for (LivingEntity e : cut) {
                if (!e.isValid() || e.getWorld() != w || !hit(p, e, 4)) continue;
                Location c = e.getLocation().add(0, e.getHeight() / 2, 0);
                Pic.of(this, Pic.Sheet.SCRATCH, c, Pic.VOID).size(2.4).roll(rnd.nextInt(180)).apply(0).fade(4, 6, 1.1);
                Pic.flash(this, c, Pic.VOID, 2.2);
                w.playSound(c, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 0.5f);
            }
        }, 9L);
    }

    // ------------------------------------------------------------------ Singularity

    private void hole(Player p) {
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection();
        RayTraceResult rt = w.rayTraceBlocks(eye, dir, 14, FluidCollisionMode.NEVER, true);
        double dist = rt == null ? 14 : Math.max(1.5, rt.getHitPosition().distance(eye.toVector()) - 1.2);
        Location c = eye.clone().add(dir.clone().multiply(dist));
        Location floor = ground(c);
        if (floor != null && c.getY() < floor.getY() + 2.8) { // floats above the ground
            Location up = c.clone();
            up.setY(floor.getY() + 2.8);
            if (up.getBlock().isPassable()) c = up;
        }
        hole(p, w, eye, dir, c);
    }

    private void hole(Player p, World w, Location eye, Vector dir, Location c) {
        ItemDisplay d = show(eye.clone().add(dir.clone().multiply(1)), "fx_hole", 0.15f, new Quaternionf().rotateX(0.35f));
        d.setTeleportDuration(8);
        w.playSound(eye, Sound.BLOCK_PORTAL_TRIGGER, 0.35f, 1.9f);
        w.playSound(c, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1f, 0.7f);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            Location l = c.clone();
            l.setYaw(0);
            l.setPitch(0);
            d.teleport(l);
        }, 1L);
        Set<UUID> pull = new HashSet<>();
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                t++;
                if (!p.isOnline() || p.getWorld() != w) {
                    cancel();
                    drop(d);
                    return;
                }
                if (t < 9) return;
                float sc = t < 20 ? 0.15f + (t - 8) * 0.075f : 1f + (float) Math.sin(t * 0.4) * 0.06f;
                pose(d, new Vector3f(), new Quaternionf().rotateX(0.35f).rotateY(t * 0.32f), sc * 3.6f, 2);
                for (int i = 0; i < 8; i++) {
                    double a = rnd.nextDouble() * 6.283, r = 3 + rnd.nextDouble() * 3;
                    Location l = c.clone().add(Math.cos(a) * r, (rnd.nextDouble() - 0.5) * 2, Math.sin(a) * r);
                    Vector in = c.toVector().subtract(l.toVector()).multiply(0.13);
                    w.spawnParticle(Particle.REVERSE_PORTAL, l, 0, in.getX(), in.getY(), in.getZ(), 1);
                }
                if (t % 10 == 0) w.playSound(c, Sound.BLOCK_BEACON_AMBIENT, 1f, 0.5f);
                boolean tick = t % 10 == 0;
                if (t == 20) {
                    Pic.flat(Relics.this, Pic.Sheet.GALAXY, c, Pic.VOID).size(8.5).spin(48, 9);
                    Pic.under(Relics.this, Pic.Sheet.GALAXY, c, Pic.VOID).size(8.5).spin(48, -9);
                }
                for (LivingEntity e : near(c, 7.5)) {
                    if (!victim(p, e)) continue;
                    if (tick) {
                        if (hit(p, e, 1.5)) pull.add(e.getUniqueId());
                        else pull.remove(e.getUniqueId());
                    }
                    if (!pull.contains(e.getUniqueId()) || e.getPersistentDataContainer().has(pl.keyBoss, PersistentDataType.BYTE)) continue;
                    Vector v = c.toVector().subtract(e.getBoundingBox().getCenter());
                    double l = v.length();
                    if (l > 0.6 && t % 2 == 0) e.setVelocity(e.getVelocity().multiply(0.6).add(v.multiply(0.22 / Math.max(1, l) * (e instanceof Player ? 0.8 : 1.2))));
                    e.setFallDistance(0);
                }
                if (t >= 70) {
                    cancel();
                    w.spawnParticle(Particle.FLASH, c, 1, 0, 0, 0, 0, Color.fromRGB(0xDC4DFF));
                    Pic.blast(Relics.this, c, Pic.Sheet.BOOM_VOID, 6.5);
                    Pic.flash(Relics.this, c, Pic.VOID, 6);
                    Location g = ground(c);
                    if (g != null) Pic.shock(Relics.this, g, Pic.VOID, 5.5, 12);
                    w.spawnParticle(Particle.REVERSE_PORTAL, c, 160, 0.3, 0.3, 0.3, 0.5);
                    w.playSound(c, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.4f);
                    w.playSound(c, Sound.ENTITY_WARDEN_SONIC_BOOM, 0.6f, 1.5f);
                    for (LivingEntity e : near(c, 4.6)) if (victim(p, e) && hit(p, e, 7)) {
                        Vector v = e.getBoundingBox().getCenter().subtract(c.toVector());
                        if (v.lengthSquared() > 0.01) e.setVelocity(v.normalize().multiply(0.5).setY(0.4));
                    }
                    pose(d, new Vector3f(), new Quaternionf(), 0.01f, 3);
                    Bukkit.getScheduler().runTaskLater(pl, () -> drop(d), 4L);
                }
            }
        }.runTaskTimer(pl, 1L, 1L);
    }

    // ------------------------------------------------------------------ Trinity

    private void trinity(Player p) {
        int k = trinity.merge(p.getUniqueId(), 1, Integer::sum) % 3;
        World w = p.getWorld();
        String st = k == 1 ? "molten" : k == 2 ? "frost" : "void";
        Txt.bar(p, k == 1 ? Txt.ORANGE + "&lFIRE" : k == 2 ? Txt.BLUE + "&lICE" : Txt.PURPLE + "&lVOID");
        w.playSound(p.getLocation(), k == 1 ? Sound.ENTITY_BLAZE_SHOOT : k == 2 ? Sound.ENTITY_PLAYER_HURT_FREEZE : Sound.ENTITY_ENDERMAN_SCREAM, 1f, 0.9f);
        w.playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.5f);
        Location o = p.getLocation().add(0, 0.9, 0);
        Vector dir = p.getEyeLocation().getDirection();
        dir.setY(Math.max(-0.5, Math.min(0.5, dir.getY()))).normalize();
        Vector right = new Vector(-dir.getZ(), 0, dir.getX()).normalize();
        final int rgb = k == 1 ? Pic.FIRE : k == 2 ? Pic.ICE : Pic.VOID;
        Pic.facing(this, Pic.Sheet.ARC, o.clone().add(dir.clone().multiply(1.2)), rgb, p.getYaw(), 90).size(5).apply(0).play(1);
        Pic.shock(this, p.getLocation(), rgb, 2.6, 8);
        Set<UUID> done = new HashSet<>();
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (++t > 14 || !p.isOnline()) {
                    cancel();
                    return;
                }
                Location mid = o.clone().add(dir.clone().multiply(t * 1.1));
                if (!mid.getBlock().isPassable()) {
                    cancel();
                    return;
                }
                double half = 0.8 + t * 0.18;
                for (double s = -half; s <= half; s += 0.22) {
                    Location l = mid.clone().add(right.clone().multiply(s)).subtract(dir.clone().multiply(s * s * 0.28));
                    switch (st) {
                        case "molten" -> {
                            w.spawnParticle(Particle.FLAME, l, 1, 0.03, 0.12, 0.03, 0.005);
                            dust(l, 0xFF8A10, 1.7f, 1, 0.05);
                        }
                        case "frost" -> {
                            w.spawnParticle(Particle.SNOWFLAKE, l, 1, 0.03, 0.12, 0.03, 0.005);
                            dust(l, 0x8AD8FF, 1.7f, 1, 0.05);
                        }
                        default -> {
                            w.spawnParticle(Particle.REVERSE_PORTAL, l, 1, 0.03, 0.12, 0.03, 0.005);
                            dust(l, 0xC840FF, 1.7f, 1, 0.05);
                        }
                    }
                }
                for (LivingEntity e : near(mid, half + 0.5)) {
                    if (!done.add(e.getUniqueId()) || !victim(p, e) || !hit(p, e, 8)) continue;
                    switch (st) {
                        case "molten" -> {
                            burn(e, 100);
                            Pic.blast(Relics.this, e.getLocation().add(0, 1, 0), Pic.Sheet.BOOM, 2.8);
                        }
                        case "frost" -> {
                            slow(e, 3, 70);
                            Location g = ground(e.getLocation());
                            if (g != null) spike(g, 1f, 22);
                            Pic.flash(Relics.this, e.getLocation().add(0, 1, 0), Pic.ICE, 2.6);
                        }
                        default -> {
                            Pic.blast(Relics.this, e.getLocation().add(0, 1, 0), Pic.Sheet.BOOM_VOID, 2.8);
                            Vector v = p.getLocation().toVector().subtract(e.getLocation().toVector());
                            if (v.lengthSquared() > 1) e.setVelocity(v.normalize().multiply(0.9).setY(0.35));
                        }
                    }
                }
            }
        }.runTaskTimer(pl, 0L, 1L);
    }

    // ------------------------------------------------------------------ Voidstring

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p) || Relic.of(e.getBow()) != Relic.VOIDSTRING || !(e.getProjectile() instanceof AbstractArrow a)) return;
        if (!canUse(p)) return;
        a.setDamage(a.getDamage() * meleeMult);
        if (e.getForce() < 0.95f) return;
        boolean rain = p.isSneaking();
        if (rain && left(p, Relic.VOIDSTRING) > 0) {
            Txt.bar(p, Relic.VOIDSTRING.rarity.col + "Star rain &fis ready in " + Txt.YELLOW + (left(p, Relic.VOIDSTRING) / 1000 + 1) + "s");
            rain = false;
        }
        if (rain) cool(p, Relic.VOIDSTRING, cooldown(Relic.VOIDSTRING));
        a.setGravity(false);
        a.setDamage(a.getDamage() * 1.25);
        stars.put(a.getUniqueId(), rain);
        World w = p.getWorld();
        w.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.5f);
        w.playSound(p.getLocation(), Sound.ENTITY_ENDER_EYE_LAUNCH, 0.8f, 1.6f);
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (++t > 60 || !a.isValid() || a.isInBlock()) {
                    if (a.isValid()) a.setGravity(true);
                    if (t > 60) stars.remove(a.getUniqueId());
                    cancel();
                    return;
                }
                Location l = a.getLocation();
                Vector v = a.getVelocity().multiply(0.25);
                for (int i = 0; i < 4; i++) dust(l.clone().subtract(v.clone().multiply(i)), i % 2 == 0 ? 0xDC4DFF : 0xFFFFFF, 1f, 1, 0.02);
            }
        }.runTaskTimer(pl, 1L, 1L);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onStarHit(ProjectileHitEvent e) {
        Boolean rain = stars.remove(e.getEntity().getUniqueId());
        if (rain == null || !(e.getEntity().getShooter() instanceof Player p)) return;
        e.getEntity().setGravity(true);
        Location c = e.getHitEntity() != null ? e.getHitEntity().getLocation() : e.getEntity().getLocation();
        World w = c.getWorld();
        w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 0.6, 0), 30, 0.2, 0.3, 0.2, 0.12);
        if (!rain || !canUse(p)) return;
        w.playSound(c, Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.7f);
        Location low = ground(c);
        if (low != null) Pic.flat(this, Pic.Sheet.ARCANE, low.clone().add(0, 0.06, 0), Pic.VOID).size(8.5).spin(46, 4);
        new BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (++t > 18 || !p.isOnline()) {
                    cancel();
                    return;
                }
                double a = rnd.nextDouble() * 6.283, r = Math.sqrt(rnd.nextDouble()) * 4;
                Location top = c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                Location g = ground(top);
                Location hitAt = g == null ? top : g;
                star(p, hitAt);
            }
        }.runTaskTimer(pl, 8L, 2L);
    }

    private void star(Player p, Location to) {
        World w = to.getWorld();
        RayTraceResult up = w.rayTraceBlocks(to.clone().add(0, 0.2, 0), new Vector(0, 1, 0), 11, FluidCollisionMode.NEVER, true);
        double h = up == null ? 11 : Math.max(1, up.getHitPosition().getY() - to.getY() - 0.3);
        ItemDisplay d = show(to.clone().add(0, h, 0), "fx_shard", 0.5f, new Quaternionf());
        d.setItemStack(new ItemStack(Material.NETHER_STAR));
        d.setGlowColorOverride(Color.fromRGB(0xDC4DFF));
        d.setGlowing(true);
        d.setBillboard(Display.Billboard.CENTER);
        int fall = (int) Math.max(3, h * 0.6);
        d.setTeleportDuration(fall);
        Bukkit.getScheduler().runTaskLater(pl, () -> d.teleport(to), 1L);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            drop(d);
            w.spawnParticle(Particle.FIREWORK, to, 14, 0.1, 0.1, 0.1, 0.12);
            for (int i = 0; i < 6; i++) dust(to.clone().add(0, i * 0.4, 0), 0xDC4DFF, 1.2f, 2, 0.05);
            Pic.flash(this, to.clone().add(0, 0.4, 0), Pic.VOID, 2.2);
            w.playSound(to, Sound.BLOCK_AMETHYST_BLOCK_BREAK, 1f, 1.5f);
            for (LivingEntity e : near(to.clone().add(0, 0.8, 0), 1.4)) if (victim(p, e)) hit(p, e, 3);
        }, fall + 1L);
    }

    // ------------------------------------------------------------------ helmets

    private void passives() {
        if (!enabled) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            for (ItemStack it : p.getInventory().getContents()) {
                Relic x = Relic.of(it);
                if (x != null) x.refresh(it, this);
            }
            Relic r = Relic.of(p.getInventory().getHelmet());
            if (r == null || !canUse(p)) continue;
            if (r == Relic.WARDEN_HORNS) {
                p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 60, 0, true, false, true));
                if (p.getFireTicks() > 20) p.setFireTicks(0);
            } else if (r == Relic.FROSTFANG_CROWN) p.setFreezeTicks(0);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onLowHealth(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Relic r = Relic.of(p.getInventory().getHelmet());
        if (r == null || !canUse(p)) return;
        double after = p.getHealth() - e.getFinalDamage();
        if (after <= 0 || after >= 8 || left(p, r) > 0) return;
        cool(p, r, cooldown(r));
        World w = p.getWorld();
        Location c = p.getLocation();
        if (r == Relic.WARDEN_HORNS) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 120, 0, false, true, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 120, 0, false, true, true));
            w.playSound(c, Sound.ENTITY_WARDEN_ROAR, 1f, 1.3f);
            w.spawnParticle(Particle.LAVA, c.clone().add(0, 1, 0), 24, 0.5, 0.6, 0.5);
            wave(c, 2, "molten");
            Pic.shock(this, c, Pic.FIRE, 3.4, 11);
            Txt.bar(p, Txt.ORANGE + "&lWARDEN'S RAGE");
        } else if (r == Relic.FROSTFANG_CROWN) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 160, 1, false, true, true));
            p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 60, 0, false, true, true));
            w.playSound(c, Sound.BLOCK_GLASS_BREAK, 1.4f, 0.5f);
            wave(c, 2.5, "frost");
            Pic.shock(this, c, Pic.ICE, 4, 11);
            Txt.bar(p, Txt.BLUE + "&lICE SHIELD");
            Bukkit.getScheduler().runTask(pl, () -> {
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    Location g = ground(p.getLocation().add(Math.cos(a) * 2, 0, Math.sin(a) * 2));
                    if (g != null) spike(g, 0.7f, 30);
                }
                for (LivingEntity x : near(p.getLocation().add(0, 1, 0), 4)) if (victim(p, x) && hit(p, x, 2)) slow(x, 3, 80);
            });
        }
    }

    // ------------------------------------------------------------------ keep a thrown weapon in its slot, never lose it

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onDropItem(PlayerDropItemEvent e) {
        if (flying(e.getItemDrop().getItemStack())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (flying(e.getMainHandItem()) || flying(e.getOffHandItem())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onInv(InventoryClickEvent e) {
        if (flying(e.getCurrentItem()) || flying(e.getCursor())
            || e.getClick() == ClickType.NUMBER_KEY && flying(e.getWhoClicked().getInventory().getItem(e.getHotbarButton()))) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent e) {
        if (flying(e.getOldCursor())) e.setCancelled(true);
    }

    /** You can't hit with a weapon that is in the air. */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void onMelee(EntityDamageByEntityEvent e) {
        if (hitTarget == null && e.getDamager() instanceof Player p && flying(p.getInventory().getItemInMainHand())) e.setCancelled(true);
    }

    private void land(Player p) {
        Throw t = thrown.get(p.getUniqueId());
        if (t != null) t.end(false);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent e) {
        land(e.getPlayer());
        for (ItemStack it : e.getDrops()) fix(it);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent e) {
        land(e.getPlayer());
        trinity.remove(e.getPlayer().getUniqueId());
        Map<Relic, Long> m = cooldowns.get(e.getPlayer().getUniqueId());
        if (m != null) {
            m.values().removeIf(v -> v < System.currentTimeMillis());
            if (m.isEmpty()) cooldowns.remove(e.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWorld(PlayerChangedWorldEvent e) {
        land(e.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        restore(e.getPlayer()); // after a crash
        Bukkit.getScheduler().runTaskLater(pl, () -> givePending(e.getPlayer()), 60L);
    }

    @EventHandler
    public void onHeld(org.bukkit.event.player.PlayerItemHeldEvent e) {
        if (thrown.containsKey(e.getPlayer().getUniqueId())) return;
        ItemStack it = e.getPlayer().getInventory().getItem(e.getNewSlot());
        if (fix(it)) e.getPlayer().getInventory().setItem(e.getNewSlot(), it);
    }

    /** Relics get their enchantments back, so a grindstone would be endless XP. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGrindstone(org.bukkit.event.inventory.PrepareGrindstoneEvent e) {
        for (ItemStack it : e.getInventory().getContents()) if (Relic.of(it) != null) {
            e.setResult(null);
            return;
        }
    }

    // EconomyCore gives every item a sell price: relics are taken out of the inventory while a sell command runs
    private static final Pattern SELL = Pattern.compile("^/(economycore:)?(sell|sellall|sellhand|sellgui|sellmulti|multisell)( |$)", Pattern.CASE_INSENSITIVE);

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSell(PlayerCommandPreprocessEvent e) {
        if (!SELL.matcher(e.getMessage()).find()) return;
        Player p = e.getPlayer();
        land(p);
        PlayerInventory inv = p.getInventory();
        Map<Integer, ItemStack> kept = new HashMap<>();
        for (int i = 0; i < 36; i++) if (Relic.of(inv.getItem(i)) != null) {
            kept.put(i, inv.getItem(i).clone());
            inv.setItem(i, null);
        }
        if (kept.isEmpty()) return;
        Bukkit.getScheduler().runTaskLater(pl, () -> kept.forEach((i, it) -> {
            if (inv.getItem(i) == null || inv.getItem(i).isEmpty()) inv.setItem(i, it);
            else give(p, it);
        }), 2L);
        Txt.msg(p, "&fYour relics were not sold.");
    }

    @EventHandler(ignoreCancelled = true)
    public void onSellMenu(InventoryClickEvent e) {
        var top = e.getView().getTopInventory();
        if (top.getLocation() != null || top.getHolder() == null && top.getType() != org.bukkit.event.inventory.InventoryType.CHEST) return;
        String title = Txt.plain(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().serialize(e.getView().title())).toLowerCase(java.util.Locale.ROOT);
        if (!title.contains("sell") && !title.contains("ѕᴇʟʟ") && !title.contains("ꜱᴇʟʟ")) return;
        boolean moving = e.getClickedInventory() == top && Relic.of(e.getCursor()) != null
            || e.isShiftClick() && e.getClickedInventory() != top && Relic.of(e.getCurrentItem()) != null
            || e.getClick() == ClickType.NUMBER_KEY && e.getClickedInventory() == top && Relic.of(e.getWhoClicked().getInventory().getItem(e.getHotbarButton())) != null;
        if (!moving) return;
        e.setCancelled(true);
        Txt.msg(e.getWhoClicked(), Txt.RED + "You can't sell relics.");
    }

    // ------------------------------------------------------------------ giving

    private static void give(Player p, ItemStack it) {
        for (ItemStack rest : p.getInventory().addItem(it).values()) p.getWorld().dropItem(p.getLocation(), rest, d -> {
            d.setOwner(p.getUniqueId());
            d.setCanMobPickup(false);
            d.setUnlimitedLifetime(true);
        });
    }

    /** Hands out what the boss chest still owes this player (kept on disk until he really has it). */
    void givePending(Player p) {
        if (!p.isOnline() || p.isDead()) return;
        List<ItemStack> l = pl.store.pending(p.getUniqueId());
        if (l.isEmpty()) return;
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack it : l) rest.addAll(p.getInventory().addItem(it.clone()).values());
        pl.store.setPending(p.getUniqueId(), rest);
        if (!rest.isEmpty()) Txt.msg(p, "&fYour inventory is full. Make room and type " + Txt.YELLOW + "/dungeon claim &fto get your boss chest item.");
    }

    // ------------------------------------------------------------------ end

    void stop() {
        for (Throw t : new ArrayList<>(thrown.values())) t.end(false);
        for (Entity d : new ArrayList<>(fx)) if (d.isValid()) d.remove();
        fx.clear();
    }
}
