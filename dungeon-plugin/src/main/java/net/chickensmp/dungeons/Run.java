package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Slime;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

/** One running dungeon instance (one slot of one dungeon) and its party. */
final class Run {
    enum State { STARTING, RUNNING, BOSS, ENDING }

    final Dungeons pl;
    final int id;
    final DungeonData d;
    final Cfg.Dungeon dc;
    final Cfg.Diff diff;
    final int slot;
    final World w;
    final Location origin;
    final Set<UUID> members = new LinkedHashSet<>();
    final Set<UUID> active = new LinkedHashSet<>();
    final Map<UUID, Integer> lives = new HashMap<>();
    final Map<UUID, String> names = new HashMap<>();
    final Map<String, Boolean> triggered = new LinkedHashMap<>();
    final List<Mob> mobs = new ArrayList<>();
    final List<Entity> extras = new ArrayList<>();
    final Map<String, Inventory> loot = new HashMap<>();
    final Set<String> secretsFound = new HashSet<>();
    final Random rnd = new Random();
    final BossBar bar;
    State state = State.STARTING;
    int spawned;
    boolean gateOpen, glowing;
    Boss boss;
    long startMs;
    Location checkpoint;
    BukkitTask task;
    int partySize;

    Run(Dungeons pl, int id, DungeonData d, Cfg.Dungeon dc, Cfg.Diff diff, int slot, World w) {
        this.pl = pl;
        this.id = id;
        this.d = d;
        this.dc = dc;
        this.diff = diff;
        this.slot = slot;
        this.w = w;
        this.origin = Gen.origin(w, d, slot);
        for (String r : d.regions.keySet()) triggered.put(r, false);
        bar = BossBar.bossBar(Txt.c("&fClear the caves"), 0f, BossBar.Color.YELLOW, BossBar.Overlay.NOTCHED_10);
    }

    Location loc(int[] p) {
        return origin.clone().add(p[0] + 0.5, p[1], p[2] + 0.5);
    }

    /** May a relic teleport put a player here? Not past a closed gate, not out of the dungeon. */
    boolean canStand(Location l) {
        if (!contains(l) || l.getY() < origin.getY() - 4) return false;
        if (gateOpen || state != State.RUNNING) return true;
        Location a = loc(d.arenaCenter);
        double dx = l.getX() - a.getX(), dz = l.getZ() - a.getZ();
        return l.getZ() - origin.getZ() < d.gateZ - 0.5 || dx * dx + dz * dz > (d.arenaRadius + 6) * (d.arenaRadius + 6);
    }

    boolean contains(Location l) {
        if (l == null || l.getWorld() != w) return false;
        double x = l.getX() - origin.getX(), z = l.getZ() - origin.getZ();
        return x >= -16 && z >= -16 && x < d.w + 16 && z < d.l + 16;
    }

    List<Player> players() {
        List<Player> r = new ArrayList<>();
        for (UUID u : active) {
            Player p = Bukkit.getPlayer(u);
            if (p != null && p.getWorld() == w) r.add(p);
        }
        return r;
    }

    List<Player> alivePlayers() {
        List<Player> r = players();
        r.removeIf(p -> p.isDead() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR);
        return r;
    }

    void broadcast(String m) {
        for (Player p : players()) Txt.msg(p, m);
    }

    void sound(Sound s, float vol, float pitch) {
        for (Player p : players()) p.playSound(p.getLocation(), s, vol, pitch);
    }

    // ------------------------------------------------------------------ start

    private CompletableFuture<Void> preload;

    /** Starts generating/loading the chunks around the spawn (called when the countdown begins). */
    void preload() {
        if (preload != null) return;
        Location spawn = loc(d.spawn);
        List<CompletableFuture<?>> loads = new ArrayList<>();
        int cx = spawn.getBlockX() >> 4, cz = spawn.getBlockZ() >> 4;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) loads.add(w.getChunkAtAsync(cx + x, cz + z, true));
        preload = CompletableFuture.allOf(loads.toArray(new CompletableFuture[0]));
    }

    void start(List<Player> party) {
        partySize = party.size();
        Location spawn = loc(d.spawn);
        checkpoint = spawn;
        for (Player p : party) {
            members.add(p.getUniqueId());
            active.add(p.getUniqueId());
            names.put(p.getUniqueId(), p.getName());
            lives.put(p.getUniqueId(), diff.lives());
            pl.store.setReturn(p.getUniqueId(), p.getLocation());
            pl.store.recordRun(p.getUniqueId(), p.getName());
            pl.runOf.put(p.getUniqueId(), this);
        }
        preload();
        preload.whenComplete((v, err) -> Bukkit.getScheduler().runTask(pl, () -> enter(spawn)));
    }

    private int[] firstRegionPoint() {
        for (List<int[]> pts : d.regions.values()) if (!pts.isEmpty()) return pts.get(0);
        return d.bossSpawn;
    }

    private void enter(Location spawn) {
        if (state != State.STARTING) return;
        state = State.RUNNING;
        startMs = System.currentTimeMillis();
        for (UUID u : new ArrayList<>(active)) {
            Player p = Bukkit.getPlayer(u);
            if (p == null) {
                remove(u, false, null);
                continue;
            }
            pl.allowTeleport(u);
            p.teleportAsync(spawn).thenAccept(ok -> {
                if (!ok) {
                    Txt.msg(p, Txt.RED + "Couldn't teleport you into the dungeon.");
                    remove(u, false, null);
                    return;
                }
                p.setFallDistance(0);
                p.showBossBar(bar);
                Txt.title(p, dc.name(), diff.name() + " &7• &f" + Txt.caps("good luck"), 300, 3200, 800);
                p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, 1f, 0.8f);
                p.playSound(p.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.5f, 1.4f);
            });
        }
        broadcast("&fFind the way through the caves, clear the mobs and defeat the boss. Lives: " + Txt.YELLOW + diff.lives()
            + "&f. Time limit: " + Txt.YELLOW + pl.cfg.timeLimitMin + " min&f.");
        task = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 20L, 10L);
    }

    // ------------------------------------------------------------------ tick

    private void tick() {
        if (state == State.ENDING) return;
        for (UUID u : new ArrayList<>(active)) {
            Player p = Bukkit.getPlayer(u);
            if (p == null || (p.getWorld() != w && !p.isDead())) remove(u, false, null);
        }
        if (active.isEmpty()) {
            fail("No one is left in the dungeon.");
            return;
        }
        long sec = (System.currentTimeMillis() - startMs) / 1000;
        if (sec >= pl.cfg.timeLimitMin * 60L) {
            fail("Time's up!");
            return;
        }
        List<Player> alive = alivePlayers();
        hazards(alive);
        if (state == State.RUNNING) {
            triggers(alive);
            mobsTick(alive);
            if (gateOpen) {
                Location c = loc(d.arenaCenter);
                for (Player p : alive) {
                    Location l = p.getLocation();
                    double dx = l.getX() - c.getX(), dz = l.getZ() - c.getZ();
                    if (dx * dx + dz * dz < (d.arenaRadius - 3) * (d.arenaRadius - 3) && Math.abs(l.getY() - c.getY()) < 8) {
                        startBoss();
                        break;
                    }
                }
            }
            updateBar(sec);
        } else if (state == State.BOSS) {
            mobsTick(alive);
            if (boss != null) boss.tick10();
        }
        eliteLooks();
    }

    private void updateBar(long sec) {
        int alive = aliveMobs();
        int killed = spawned - alive;
        String time = Txt.time(pl.cfg.timeLimitMin * 60L - sec);
        if (gateOpen) {
            bar.name(Txt.c(Txt.GREEN + "&lGATE OPEN &7» &fEnter the arena &7┃ &f" + time));
            bar.progress(1f);
            bar.color(BossBar.Color.GREEN);
        } else {
            int reg = 0;
            for (boolean b : triggered.values()) if (b) reg++;
            bar.name(Txt.c("&fMobs " + Txt.YELLOW + killed + "&7/" + Txt.YELLOW + spawned + " &7┃ &fAreas " + Txt.YELLOW + reg + "&7/"
                + Txt.YELLOW + triggered.size() + " &7┃ &f" + time));
            float prog = spawned == 0 ? 0f : Math.min(1f, killed / (float) spawned);
            bar.progress(Math.max(0f, Math.min(1f, (prog + reg / (float) Math.max(1, triggered.size())) / 2f)));
        }
    }

    private void hazards(List<Player> alive) {
        for (Player p : alive) {
            Location l = p.getLocation();
            double ly = l.getY() - origin.getY();
            if (ly < -8) {
                rescue(p, checkpoint, "&fThe void spits you back out.");
                continue;
            }
            if (d.pitCenter != null && ly < d.pitResetY) {
                double dx = l.getX() - origin.getX() - d.pitCenter[0], dz = l.getZ() - origin.getZ() - d.pitCenter[2];
                if (dx * dx + dz * dz < 30 * 30) rescue(p, loc(d.pitCheckpoint), "&fThe abyss spits you back out. " + Txt.RED + "-2 ❤");
            }
        }
    }

    private void rescue(Player p, Location to, String msg) {
        pl.allowTeleport(p.getUniqueId());
        p.teleportAsync(to).thenAccept(ok -> {
            p.setFallDistance(0);
            p.setFreezeTicks(0);
            if (p.getHealth() > 4.5) p.damage(4.0);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 0.8f);
            Txt.bar(p, msg);
        });
    }

    private void triggers(List<Player> alive) {
        double r2 = pl.cfg.triggerRadius * (double) pl.cfg.triggerRadius;
        for (Map.Entry<String, Boolean> e : triggered.entrySet()) {
            if (e.getValue()) continue;
            List<int[]> pts = d.regions.get(e.getKey());
            if (pts == null || pts.isEmpty()) {
                e.setValue(true);
                continue;
            }
            boolean hit = false;
            outer:
            for (Player p : alive) for (int[] pt : pts) if (p.getLocation().distanceSquared(loc(pt)) < r2) {
                hit = true;
                break outer;
            }
            if (hit) {
                e.setValue(true);
                spawnRegion(e.getKey(), pts);
            }
        }
    }

    private void spawnRegion(String key, List<int[]> pts) {
        Cfg.Region rc = dc.region(key);
        if (rc == null || rc.mobs().isEmpty()) return;
        // big parties: never more than party-mob-cap times the mobs, above that the mobs get more health instead
        double scale = 1 + pl.cfg.partyScaling * Math.max(0, partySize - 1), more = Math.min(scale, pl.cfg.partyMobCap), tough = scale / more;
        double per = diff.mobsPerPoint() * more;
        int count = 0, left = pts.size();
        for (int[] pt : pts) {
            int k = (int) Math.floor(per) + (rnd.nextDouble() < per - Math.floor(per) ? 1 : 0);
            left--;
            if (per >= 1 || (count == 0 && left == 0)) k = Math.max(1, k); // below 1 some points stay empty, but never the whole region
            if (k == 0) continue;
            Location base = loc(pt);
            w.spawnParticle(Particle.SOUL, base.clone().add(0, 1, 0), 18, 0.4, 0.6, 0.4, 0.02);
            for (int i = 0; i < k; i++) {
                Cfg.MobSpec spec = rc.mobs().get(rnd.nextInt(rc.mobs().size()));
                Location at = base.clone().add((rnd.nextDouble() - 0.5) * 0.8, 0.05, (rnd.nextDouble() - 0.5) * 0.8);
                Mob m = spawnMob(spec, at, tough);
                if (m != null) {
                    mobs.add(m);
                    spawned++;
                    count++;
                }
            }
        }
        for (Player p : players()) {
            Txt.title(p, "", Txt.RED + "⚔ &f" + rc.name() + " &7• " + Txt.YELLOW + count + " &fenemies", 150, 1600, 500);
            p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_AMBIENT, 0.6f, 1.3f);
        }
    }

    Mob spawnMob(Cfg.MobSpec spec, Location at, double healthExtra) {
        Class<? extends Entity> cls = spec.type().getEntityClass();
        if (cls == null) return null;
        pl.spawning = true;
        Entity e;
        try {
            e = w.spawn(at, cls, ent -> setup(ent, spec, healthExtra));
        } catch (Exception ex) {
            pl.getLogger().warning("Couldn't spawn " + spec.type() + ": " + ex.getMessage());
            return null;
        } finally {
            pl.spawning = false;
        }
        if (!(e instanceof Mob m) || !e.isValid()) return null;
        if (m.getVehicle() != null) m.getVehicle().remove();
        for (Entity pas : m.getPassengers()) pas.remove();
        return m;
    }

    private void setup(Entity ent, Cfg.MobSpec spec, double healthExtra) {
        ent.getPersistentDataContainer().set(pl.keyRun, PersistentDataType.INTEGER, id);
        ent.getPersistentDataContainer().set(pl.keyMult, PersistentDataType.DOUBLE, diff.mobDamage());
        if (!(ent instanceof Mob m)) return;
        m.setRemoveWhenFarAway(false);
        m.setPersistent(true);
        m.setCanPickupItems(false);
        m.customName(Txt.c(Txt.RED + spec.name()));
        m.setCustomNameVisible(false);
        if (m instanceof Ageable a) a.setAdult();
        if (m instanceof Slime s) s.setSize(2 + rnd.nextInt(2));
        double hpMult = diff.mobHealth() * healthExtra * pl.cfg.mobHealthMult;
        boolean elite = humanoid(m) && healthExtra >= 1 && rnd.nextDouble() < diff.eliteChance();
        if (elite) {
            hpMult *= pl.cfg.eliteHealth;
            m.getPersistentDataContainer().set(pl.keyElite, PersistentDataType.BYTE, (byte) 1);
            String st = style();
            m.customName(Txt.c((st.equals("frost") ? Txt.BLUE : st.equals("void") ? Txt.PURPLE : Txt.ORANGE) + "&l✦ ELITE &r" + Txt.RED + spec.name()));
            m.setCustomNameVisible(true);
            AttributeInstance sc = m.getAttribute(Attribute.SCALE);
            if (sc != null) sc.setBaseValue(1.15);
        }
        AttributeInstance hp = m.getAttribute(Attribute.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(Math.max(1, hp.getBaseValue() * hpMult));
            m.setHealth(hp.getValue());
        }
        if (pl.cfg.mobsGlow) m.setGlowing(true);
        int str = elite ? Math.max(diff.mobStrength(), pl.cfg.eliteStrength) : diff.mobStrength();
        if (str > 0)
            m.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.STRENGTH, org.bukkit.potion.PotionEffect.INFINITE_DURATION, str - 1, false, false, true));
        AttributeInstance fr = m.getAttribute(Attribute.FOLLOW_RANGE);
        if (fr != null) fr.setBaseValue(Math.max(fr.getBaseValue(), 28));
        EntityEquipment eq = m.getEquipment();
        if (eq != null && humanoid(m)) {
            String tier = spec.tint() != null ? "LEATHER" : diff.armor();
            if (!tier.equals("NONE")) {
                eq.setHelmet(armor(tier, "HELMET", spec.tint()));
                eq.setChestplate(armor(tier, "CHESTPLATE", spec.tint()));
                eq.setLeggings(armor(tier, "LEGGINGS", spec.tint()));
                eq.setBoots(armor(tier, "BOOTS", spec.tint()));
            }
            if (elite && !(m instanceof org.bukkit.entity.AbstractSkeleton))
                eq.setItemInMainHand(new org.bukkit.inventory.ItemStack(style().equals("molten") ? Material.NETHERITE_AXE : Material.DIAMOND_SWORD));
            eq.setHelmetDropChance(0f);
            eq.setChestplateDropChance(0f);
            eq.setLeggingsDropChance(0f);
            eq.setBootsDropChance(0f);
            eq.setItemInMainHandDropChance(0f);
            eq.setItemInOffHandDropChance(0f);
        }
    }

    private java.util.Map<org.bukkit.inventory.EquipmentSlot, org.bukkit.inventory.ItemStack> eliteLook;

    /** Players with the dungeon pack see elite mobs with the custom helm, armour and weapon (client side only). */
    @SuppressWarnings("UnstableApiUsage")
    void eliteLooks() {
        List<Mob> el = new ArrayList<>();
        for (Mob m : mobs) if (m.isValid() && !m.isDead() && m.getPersistentDataContainer().has(pl.keyElite, PersistentDataType.BYTE)) el.add(m);
        for (Entity x : extras) if (x instanceof Mob m && m.isValid() && !m.isDead() && m.getPersistentDataContainer().has(pl.keyElite, PersistentDataType.BYTE)) el.add(m);
        if (el.isEmpty()) return;
        String st = style();
        boolean frost = st.equals("frost"), voidS = st.equals("void");
        if (eliteLook == null) {
            var mp = new java.util.EnumMap<org.bukkit.inventory.EquipmentSlot, org.bukkit.inventory.ItemStack>(org.bukkit.inventory.EquipmentSlot.class);
            org.bukkit.inventory.ItemStack helm = new org.bukkit.inventory.ItemStack(Material.PAPER);
            helm.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, net.kyori.adventure.key.Key.key("chickensmp", frost ? "elite_frost_hood" : voidS ? "elite_void_helm" : "elite_magma_helm"));
            mp.put(org.bukkit.inventory.EquipmentSlot.HEAD, helm);
            Object[][] parts = {{org.bukkit.inventory.EquipmentSlot.CHEST, Material.NETHERITE_CHESTPLATE},
                {org.bukkit.inventory.EquipmentSlot.LEGS, Material.NETHERITE_LEGGINGS}, {org.bukkit.inventory.EquipmentSlot.FEET, Material.NETHERITE_BOOTS}};
            for (Object[] pt : parts) {
                org.bukkit.inventory.EquipmentSlot slot = (org.bukkit.inventory.EquipmentSlot) pt[0];
                org.bukkit.inventory.ItemStack it = new org.bukkit.inventory.ItemStack((Material) pt[1]);
                it.setData(io.papermc.paper.datacomponent.DataComponentTypes.EQUIPPABLE,
                    io.papermc.paper.datacomponent.item.Equippable.equippable(slot).assetId(net.kyori.adventure.key.Key.key("chickensmp", st)).build());
                mp.put(slot, it);
            }
            eliteLook = mp;
        }
        org.bukkit.inventory.ItemStack weapon = new org.bukkit.inventory.ItemStack(frost || voidS ? Material.DIAMOND_SWORD : Material.NETHERITE_AXE);
        weapon.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, net.kyori.adventure.key.Key.key("chickensmp", frost ? "elite_ice_spear" : voidS ? "elite_void_scythe" : "elite_ember_axe"));
        for (Mob m : el) {
            Location ml = m.getLocation();
            w.spawnParticle(frost ? org.bukkit.Particle.SNOWFLAKE : voidS ? org.bukkit.Particle.PORTAL : org.bukkit.Particle.FLAME, ml.clone().add(0, 1.1, 0), voidS ? 6 : 3, 0.3, 0.5, 0.3, 0.01);
            var look = new java.util.EnumMap<>(eliteLook);
            if (!(m instanceof org.bukkit.entity.AbstractSkeleton)) look.put(org.bukkit.inventory.EquipmentSlot.HAND, weapon);
            for (Player p : w.getPlayers()) {
                if (!pl.screens.has(p) || p.getLocation().distanceSquared(ml) > 48 * 48) continue;
                try {
                    p.sendEquipmentChange(m, look);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** Look/theme of this dungeon: molten, frost or void (from the boss id). */
    String style() {
        String b = dc.boss().toLowerCase(java.util.Locale.ROOT);
        return b.startsWith("frost") ? "frost" : b.startsWith("void") ? "void" : "molten";
    }

    private static boolean humanoid(Mob m) {
        return m instanceof org.bukkit.entity.Zombie || m instanceof org.bukkit.entity.AbstractSkeleton;
    }

    private static ItemStack armor(String tier, String part, Color tint) {
        Material mt = Material.matchMaterial(tier + "_" + part);
        if (mt == null) return null;
        ItemStack it = new ItemStack(mt);
        if (tint != null && it.getItemMeta() instanceof LeatherArmorMeta lm) {
            lm.setColor(tint);
            it.setItemMeta(lm);
        }
        return it;
    }

    int aliveMobs() {
        int n = 0;
        for (Mob m : mobs) if (m.isValid() && !m.isDead()) n++;
        return n;
    }

    private void mobsTick(List<Player> alive) {
        int aliveCount = 0;
        for (Iterator<Mob> it = mobs.iterator(); it.hasNext(); ) {
            Mob m = it.next();
            if (!m.isValid() || m.isDead()) continue;
            aliveCount++;
            retarget(m, alive);
            if (!contains(m.getLocation()) || m.getLocation().getY() < origin.getY() - 5) m.remove();
        }
        for (Entity e : extras) if (e instanceof Mob m && m.isValid() && !m.isDead()) retarget(m, alive);
        if (state != State.RUNNING) return;
        int killed = spawned - aliveCount;
        double pct = spawned == 0 ? 100 : killed * 100.0 / spawned;
        if (!glowing && spawned > 0 && pct >= pl.cfg.glowPercent && allTriggered()) {
            glowing = true;
            for (Mob m : mobs) if (m.isValid()) m.setGlowing(true);
            if (!pl.cfg.mobsGlow) broadcast("&fThe last enemies are glowing now.");
        }
        if (!gateOpen && allTriggered() && pct >= pl.cfg.gatePercent) openGate();
    }

    private void retarget(Mob m, List<Player> alive) {
        LivingEntity t = m.getTarget();
        if (t instanceof Player tp && alive.contains(tp)) return;
        Player best = null;
        double bd = 24 * 24;
        for (Player p : alive) {
            double dd = p.getLocation().distanceSquared(m.getLocation());
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        if (best != null) m.setTarget(best);
    }

    boolean allTriggered() {
        for (boolean b : triggered.values()) if (!b) return false;
        return true;
    }

    // ------------------------------------------------------------------ gate + boss

    void openGate() {
        if (gateOpen) return;
        gateOpen = true;
        for (int x = d.gateX0; x <= d.gateX1; x++) for (int y = d.gateY0; y <= d.gateY1; y++) {
            Block b = origin.clone().add(x, y, d.gateZ).getBlock();
            if (b.getType() == Material.IRON_BARS) {
                w.spawnParticle(Particle.BLOCK, b.getLocation().add(0.5, 0.5, 0.5), 12, 0.3, 0.3, 0.3, b.getBlockData());
                b.setType(Material.AIR, false);
            }
        }
        Location g = origin.clone().add((d.gateX0 + d.gateX1) / 2.0 + 0.5, d.gateY0 + 1, d.gateZ + 0.5);
        w.playSound(g, Sound.BLOCK_IRON_DOOR_OPEN, 2f, 0.6f);
        w.playSound(g, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.6f, 0.7f);
        for (Player p : players()) {
            Txt.title(p, Txt.GREEN + "&lTHE GATE IS OPEN", "&fThe boss is waiting in the arena", 300, 2500, 700);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.2f);
        }
        for (Mob m : mobs) if (m.isValid()) m.setGlowing(true);
    }

    void restoreGate() {
        for (int x = d.gateX0; x <= d.gateX1; x++) for (int y = d.gateY0; y <= d.gateY1; y++) {
            BlockData bd = d.at(x, y, d.gateZ);
            if (bd == null) continue;
            Block b = origin.clone().add(x, y, d.gateZ).getBlock();
            if (!b.getBlockData().matches(bd)) b.setBlockData(bd, false);
        }
    }

    void startBoss() {
        if (state != State.RUNNING) return;
        state = State.BOSS;
        Location entry = loc(d.arenaEntry);
        entry.setYaw(0f);
        checkpoint = entry;
        for (Mob m : mobs) if (m.isValid()) m.remove();
        for (Player p : players()) {
            p.hideBossBar(bar);
            Txt.title(p, Txt.RED + "&l⚠ BOSS ⚠", "&fSomething wakes up...", 200, 2600, 400);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.7f, 0.6f);
        }
        Location c = loc(d.bossSpawn);
        new org.bukkit.scheduler.BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (state != State.BOSS) {
                    cancel();
                    return;
                }
                t++;
                double r = 3.5 - t * 0.05;
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12 + t * 0.2;
                    w.spawnParticle(style().equals("frost") ? Particle.SNOWFLAKE : style().equals("void") ? Particle.REVERSE_PORTAL : Particle.FLAME,
                        c.clone().add(Math.cos(a) * r, 0.2 + t * 0.05, Math.sin(a) * r), 1, 0, 0, 0, 0);
                }
                if (t >= 60) {
                    cancel();
                    w.strikeLightningEffect(c);
                    boss = Boss.create(Run.this, c);
                    for (Player p : players()) boss.show(p);
                }
            }
        }.runTaskTimer(pl, 0L, 1L);
    }

    // ------------------------------------------------------------------ players

    /** Player died inside the run. Returns true if he is out of lives. */
    boolean died(Player p) {
        UUID u = p.getUniqueId();
        int left = lives.getOrDefault(u, 1) - 1;
        lives.put(u, left);
        if (left > 0) {
            Txt.msg(p, "&fYou died. Lives left: " + Txt.YELLOW + left + "&f.");
            return false;
        }
        Txt.msg(p, Txt.RED + "You are out of lives! " + "&fYou'll be sent back.");
        active.remove(u);
        pl.runOf.remove(u);
        p.hideBossBar(bar);
        if (boss != null) boss.hide(p);
        broadcast(Txt.YELLOW + p.getName() + " &fis out of lives.");
        if (active.isEmpty()) Bukkit.getScheduler().runTask(pl, () -> fail("Your party was wiped out."));
        return true;
    }

    void remove(UUID u, boolean sendBack, String msg) {
        boolean was = active.remove(u);
        pl.runOf.remove(u);
        Player p = Bukkit.getPlayer(u);
        if (p != null) {
            p.hideBossBar(bar);
            if (boss != null) boss.hide(p);
            if (msg != null) Txt.msg(p, msg);
            if (sendBack) sendBack(p);
            else if (p.getWorld() != w) pl.store.clearReturn(u);
        }
        if (was && state != State.ENDING) {
            String n = names.getOrDefault(u, "?");
            broadcast(Txt.YELLOW + n + " &fleft the dungeon.");
            if (active.isEmpty()) fail("No one is left in the dungeon.");
        }
    }

    void sendBack(Player p) {
        UUID u = p.getUniqueId();
        Location r = pl.store.getReturn(u);
        if (r == null) r = Bukkit.getWorlds().get(0).getSpawnLocation();
        p.hideBossBar(bar);
        if (boss != null) boss.hide(p);
        p.setFreezeTicks(0);
        p.setFireTicks(0);
        p.removePotionEffect(PotionEffectType.SLOWNESS);
        p.removePotionEffect(PotionEffectType.JUMP_BOOST);
        p.setGlowing(false);
        if (p.isDead()) return; // respawn event sends him back
        pl.allowTeleport(u);
        p.teleportAsync(r).thenAccept(ok -> {
            if (ok) pl.store.clearReturn(u);
        });
    }

    // ------------------------------------------------------------------ chests

    void openChest(Player p, Block b) {
        int lx = b.getX() - origin.getBlockX(), ly = b.getY() - origin.getBlockY(), lz = b.getZ() - origin.getBlockZ();
        boolean secret = false;
        for (int[] s : d.secrets) if (s[0] == lx && s[1] == ly && s[2] == lz) secret = true;
        String key = p.getUniqueId() + ":" + lx + "," + ly + "," + lz;
        final boolean sec = secret;
        Inventory inv = loot.computeIfAbsent(key, k -> fill(sec, p));
        if (secret && secretsFound.add(key)) {
            Txt.title(p, "", Txt.PURPLE + "&l✦ SECRET FOUND ✦", 100, 1500, 400);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.6f);
        }
        p.playSound(b.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1f);
        p.openInventory(inv);
    }

    private Inventory fill(boolean secret, Player p) {
        Inventory inv = Bukkit.createInventory(new LootHolder(id), 27, Txt.c(pl.screens.title(p, secret ? Screens.SECRET : Screens.LOOT,
            "&8" + Txt.caps(secret ? "secret chest" : "dungeon chest") + " &7(" + Txt.caps("only yours") + ")")));
        int n = diff.lootMin() + rnd.nextInt(Math.max(1, diff.lootMax() - diff.lootMin() + 1));
        if (secret) n += 1;
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 27; i++) slots.add(i);
        java.util.Collections.shuffle(slots, rnd);
        for (int i = 0; i < n && i < slots.size(); i++) {
            ItemStack it = pl.cfg.roll(secret ? "secret" : "chest", rnd);
            if (it != null) inv.setItem(slots.get(i), it);
        }
        return inv;
    }

    static final class LootHolder implements InventoryHolder {
        final int run;

        LootHolder(int run) {
            this.run = run;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    // ------------------------------------------------------------------ end

    void bossDied() {
        if (state != State.BOSS) return;
        state = State.ENDING;
        long secs = (System.currentTimeMillis() - startMs) / 1000;
        if (boss != null) boss.stop();
        for (Mob m : mobs) if (m.isValid()) m.remove();
        for (Entity e : extras) if (e.isValid()) e.remove();
        List<String> winners = new ArrayList<>();
        int endDelay = pl.relics.enabled ? Math.max(pl.cfg.endDelay, (40 + BossChest.TOTAL) / 20 + 6) : pl.cfg.endDelay;
        long until = System.currentTimeMillis() + diff.cooldownMin() * 60_000L;
        for (Player p : players()) {
            winners.add(p.getName());
            for (String cmd : diff.rewards()) {
                String c = cmd.replace("{player}", p.getName()).replace("{uuid}", p.getUniqueId().toString());
                pl.getLogger().info("Reward: " + c);
                try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c);
                } catch (Exception ex) {
                    pl.getLogger().warning("Reward command failed: " + c + " (" + ex.getMessage() + ")");
                }
            }
            pl.store.recordClear(p.getUniqueId(), p.getName(), d.id, diff.id(), secs);
            pl.store.setCooldown(p.getUniqueId(), d.id, diff.id(), until);
            Txt.title(p, Txt.YELLOW + "&lVICTORY", "&fCleared in " + Txt.YELLOW + Txt.time(secs) + " &7• " + diff.name(), 200, 1700, 400);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.8f);
            StringBuilder r = new StringBuilder("&fRewards: ");
            for (int i = 0; i < diff.rewardText().size(); i++) r.append(i == 0 ? "" : "&7, ").append(diff.rewardText().get(i));
            Txt.msg(p, r.toString());
            Txt.msg(p, "&fYou'll be sent back in " + Txt.YELLOW + endDelay + "s&f. Loot your chests now.");
        }
        String who = String.join("&7, " + Txt.YELLOW, winners);
        Bukkit.broadcast(Txt.c(Txt.prefix + Txt.YELLOW + who + " &fcleared " + dc.name() + " &r&7(" + diff.name() + "&r&7) &fin " + Txt.YELLOW + Txt.time(secs) + "&f!"));
        Location c = loc(d.arenaCenter);
        new org.bukkit.scheduler.BukkitRunnable() {
            int t;

            @Override
            public void run() {
                if (++t > (pl.relics.enabled ? 4 : pl.cfg.endDelay * 2)) {
                    cancel();
                    return;
                }
                for (int i = 0; i < 3; i++) {
                    Location l = c.clone().add((rnd.nextDouble() - 0.5) * 30, 4 + rnd.nextDouble() * 8, (rnd.nextDouble() - 0.5) * 30);
                    w.spawnParticle(Particle.FIREWORK, l, 40, 0.2, 0.2, 0.2, 0.18);
                    w.spawnParticle(Particle.TOTEM_OF_UNDYING, l, 20, 0.5, 0.5, 0.5, 0.4);
                    w.playSound(l, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.5f, 0.9f + rnd.nextFloat() * 0.3f);
                }
            }
        }.runTaskTimer(pl, 5L, 10L);
        if (pl.relics.enabled) dropChest(c);
        Bukkit.getScheduler().runTaskLater(pl, this::finish, endDelay * 20L);
    }

    /** Everyone's prize is decided and written to disk now; the show only hands it over. */
    private void dropChest(Location c) {
        List<BossChest.Prize> prizes = new ArrayList<>();
        org.bukkit.util.Vector mid = new org.bukkit.util.Vector();
        for (Player p : players()) {
            Relic r = pl.relics.roll(style(), diff.id());
            ItemStack it = r != null ? r.item(pl.relics) : pl.cfg.roll("secret", rnd);
            if (it == null) it = new ItemStack(Material.DIAMOND, 4);
            pl.store.addPending(p.getUniqueId(), it);
            prizes.add(new BossChest.Prize(p.getUniqueId(), p.getName(), r, it));
            mid.add(p.getLocation().toVector().subtract(c.toVector()));
            pl.getLogger().info("Boss chest: " + p.getName() + " gets " + (r != null ? r.id() : it.getAmount() + "x " + it.getType()) + " (" + d.id + " " + diff.id() + ")");
        }
        if (prizes.isEmpty()) return;
        Bukkit.getScheduler().runTaskLater(pl, () -> new BossChest(pl, c, mid, style(), prizes, id, null).begin(), 40L);
    }

    void fail(String reason) {
        if (state == State.ENDING) return;
        boolean started = state != State.STARTING;
        state = State.ENDING;
        if (boss != null) boss.stop();
        for (Player p : players()) {
            Txt.title(p, Txt.RED + "&lDEFEAT", "&f" + reason, 300, 3500, 800);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.6f, 1.2f);
            Txt.msg(p, Txt.RED + "Run failed: &f" + reason);
        }
        Bukkit.getScheduler().runTaskLater(pl, this::finish, started && !players().isEmpty() ? 80L : 1L);
    }

    void finish() {
        if (task != null) task.cancel();
        for (UUID u : new ArrayList<>(active)) {
            Player p = Bukkit.getPlayer(u);
            pl.runOf.remove(u);
            if (p != null) {
                p.closeInventory();
                sendBack(p);
                Bukkit.getScheduler().runTaskLater(pl, () -> pl.relics.givePending(p), 40L);
            }
        }
        active.clear();
        cleanup();
        pl.ended(this);
    }

    /** Removes everything this run left in its slot and restores the gate. */
    void cleanup() {
        if (boss != null) boss.stop();
        for (Mob m : mobs) if (m.isValid()) m.remove();
        for (Entity e : extras) if (e.isValid()) e.remove();
        for (Entity e : w.getEntities()) {
            if (e instanceof Player) continue;
            Integer tag = e.getPersistentDataContainer().get(pl.keyRun, PersistentDataType.INTEGER);
            if ((tag != null && tag == id) || ((e instanceof Item || e instanceof Projectile || e instanceof ExperienceOrb || e instanceof Mob) && contains(e.getLocation())))
                e.remove();
        }
        restoreGate();
        for (Inventory inv : loot.values()) for (org.bukkit.entity.HumanEntity h : new ArrayList<>(inv.getViewers())) h.closeInventory();
        loot.clear();
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
    }
}
