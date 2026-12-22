package net.chickensmp.dungeons;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Delvers' Hall: dungeon lobby cave (generated in the dungeon world), its Dungeon Master
 * NPC, the two dungeon gates and the portals between the spawn cave and the hall.
 * Every entity here is non-persistent and re-created while players are around.
 */
final class Lobby implements Listener {
    private final Dungeons pl;
    final JsonObject m;
    final org.bukkit.NamespacedKey key;
    private final List<Gate> gates = new ArrayList<>();
    private final List<Entity> hall = new ArrayList<>();
    private Mannequin npc;
    private org.bukkit.entity.Display crystal;
    /** relic models that float over their pedestals */
    private final java.util.Map<org.bukkit.entity.ItemDisplay, Float> gallery = new java.util.LinkedHashMap<>();
    private final java.util.Set<String> pedestals = new java.util.HashSet<>();
    private final Map<UUID, Long> cooldown = new HashMap<>(), gateCd = new HashMap<>();
    private BukkitTask task;
    private long tick;
    private float spin;

    Lobby(Dungeons pl, JsonObject markers) {
        this.pl = pl;
        this.m = markers;
        this.key = new org.bukkit.NamespacedKey(pl, "lobbyfx");
    }

    // ------------------------------------------------------------------ geometry

    Location origin() {
        return Gen.lobbyOrigin(pl.world);
    }

    Location at(JsonArray a) {
        Location o = origin();
        Location l = new Location(pl.world, o.getX() + a.get(0).getAsDouble(), o.getY() + a.get(1).getAsDouble(), o.getZ() + a.get(2).getAsDouble());
        if (a.size() > 3) l.setYaw(a.get(3).getAsFloat());
        return l;
    }

    Location spawn() {
        return at(m.getAsJsonArray("player_spawn"));
    }

    boolean inHall(Location l) {
        if (l == null || l.getWorld() != pl.world) return false;
        double z = l.getZ();
        return z < 0 && z >= -Gen.BAND && l.getX() >= 0 && l.getX() < Gen.SLOT;
    }

    // ------------------------------------------------------------------ setup

    void start() {
        // hall gates
        JsonObject g = m.getAsJsonObject("gates");
        for (String id : g.keySet()) {
            JsonObject o = g.getAsJsonObject(id);
            Cfg.Dungeon dc = pl.cfg.dungeons.get(id);
            String name = dc != null ? Txt.plain(dc.name()) : id;
            String stl = o.get("style").getAsString();
            String col = stl.equals("fire") ? Txt.ORANGE : stl.equals("end") ? Txt.PURPLE : Txt.BLUE;
            gates.add(new Gate(id, () -> pl.world, box(o), o.get("axis").getAsString().charAt(0), o.get("style").getAsString(),
                at(m.getAsJsonObject("labels").getAsJsonArray(id)),
                new String[] {col + "&l" + name.toUpperCase(java.util.Locale.ROOT), "&7" + Txt.caps("dungeon gate"), "", "&fWalk in to choose", "&fa difficulty"},
                p -> {
                    pushBack(p, o);
                    pl.menus.difficulty(p, id);
                    p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 0.8f);
                }));
        }
        JsonObject r = m.getAsJsonObject("return_portal");
        gates.add(new Gate("return", () -> pl.world, box(r), r.get("axis").getAsString().charAt(0), "void",
            at(m.getAsJsonObject("labels").getAsJsonArray("return")),
            new String[] {Txt.PURPLE + "&lBACK TO SPAWN", "&7" + Txt.caps("portal")},
            this::toSpawn));
        // spawn portal (ChickenSMP spawn world)
        ConfigurationSection sp = pl.getConfig().getConfigurationSection("spawn-portal");
        if (sp != null && sp.getBoolean("enabled", true)) {
            String wn = sp.getString("world", "Spawn1");
            List<Integer> mn = sp.getIntegerList("min"), mx = sp.getIntegerList("max");
            List<Double> lb = sp.getDoubleList("label");
            if (mn.size() == 3 && mx.size() == 3) {
                BoundingBox b = new BoundingBox(mn.get(0), mn.get(1), mn.get(2), mx.get(0), mx.get(1), mx.get(2));
                Location label = lb.size() == 3 ? new Location(null, lb.get(0), lb.get(1), lb.get(2)) : null;
                gates.add(new Gate("spawn", () -> Bukkit.getWorld(wn), b, sp.getString("axis", "z").charAt(0), "void", label,
                    new String[] {Txt.ORANGE + "&l⚔ DUNGEONS ⚔", "&7" + Txt.caps("server feature"), "", "&fTake the stairs down", "&fand walk into the portal"},
                    p -> toHall(p, true)));
            }
        }
        reloadPortals();
        task = Bukkit.getScheduler().runTaskTimer(pl, this::tick, 20L, 2L);
        // leftovers from a crash (entities are non-persistent, but be safe)
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) if (e.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) e.remove();
    }

    private final List<Gate> portals = new ArrayList<>();

    /** Portals built by staff in the hall (config lobby-portals.<dungeon>, local coords). */
    void reloadPortals() {
        for (Gate g : portals) {
            g.clear();
            gates.remove(g);
        }
        portals.clear();
        ConfigurationSection cs = pl.getConfig().getConfigurationSection("lobby-portals");
        if (cs == null) return;
        Location o = origin();
        for (String id : cs.getKeys(false)) {
            List<Integer> mn = cs.getIntegerList(id + ".min"), mx = cs.getIntegerList(id + ".max");
            if (mn.size() != 3 || mx.size() != 3) continue;
            BoundingBox b = new BoundingBox(o.getX() + mn.get(0), o.getY() + mn.get(1), o.getZ() + mn.get(2),
                o.getX() + mx.get(0) + 1, o.getY() + mx.get(1) + 1, o.getZ() + mx.get(2) + 1);
            char axis = cs.getString(id + ".axis", "x").charAt(0);
            Cfg.Dungeon dc = pl.cfg.dungeons.get(id);
            String name = dc != null ? Txt.plain(dc.name()) : id;
            String stl = cs.getString(id + ".style", id.startsWith("void") ? "end" : id.startsWith("frost") ? "ice" : "fire");
            String col = stl.equals("fire") ? Txt.ORANGE : stl.equals("end") ? Txt.PURPLE : Txt.BLUE;
            Location label = cs.getBoolean(id + ".label", true) ? new Location(null, b.getCenterX(), b.getMaxY() + 1.2, b.getCenterZ()) : null;
            Gate g = new Gate(id, () -> pl.world, b, axis, stl, label,
                new String[] {col + "&l" + name.toUpperCase(java.util.Locale.ROOT), "&7" + Txt.caps("dungeon gate"), "", "&fWalk in to choose", "&fa difficulty"},
                p -> {
                    org.bukkit.util.Vector back = p.getLocation().getDirection().setY(0);
                    if (back.lengthSquared() > 0.01) {
                        Location l = p.getLocation().subtract(back.normalize().multiply(1.6));
                        pl.allowTeleport(p.getUniqueId());
                        p.teleport(l);
                    }
                    pl.menus.difficulty(p, id);
                    p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 0.8f);
                });
            portals.add(g);
            gates.add(g);
        }
    }

    /** Finds the opening the player stands in (flood fill of passable blocks in a vertical plane) and stores it. */
    String addPortal(Player p, String id) {
        if (!inHall(p.getLocation())) return "Stand inside the portal in the Delvers' Hall.";
        org.bukkit.block.Block start = p.getLocation().getBlock();
        int[] best = null;
        char bestAxis = 0;
        for (char axis : new char[] {'x', 'z'}) {
            int[] r = fill(start, axis);
            if (r != null && (best == null || r[6] < best[6])) {
                best = r;
                bestAxis = axis;
            }
        }
        if (best == null) return "No closed portal opening found here. Stand inside the frame (max 12x12).";
        Location o = origin();
        String k = "lobby-portals." + id;
        pl.getConfig().set(k + ".min", List.of(best[0] - o.getBlockX(), best[1] - o.getBlockY(), best[2] - o.getBlockZ()));
        pl.getConfig().set(k + ".max", List.of(best[3] - o.getBlockX(), best[4] - o.getBlockY(), best[5] - o.getBlockZ()));
        pl.getConfig().set(k + ".axis", String.valueOf(bestAxis));
        pl.saveConfig();
        reloadPortals();
        return null;
    }

    private static boolean open(org.bukkit.block.Block b) {
        Material m = b.getType();
        return b.isPassable() || m == Material.NETHER_PORTAL || m == Material.END_PORTAL || m == Material.END_GATEWAY;
    }

    /** {minX,minY,minZ,maxX,maxY,maxZ,count} of the passable area in the plane, or null if it is not closed. */
    private static int[] fill(org.bukkit.block.Block s, char axis) {
        java.util.ArrayDeque<org.bukkit.block.Block> q = new java.util.ArrayDeque<>();
        java.util.Set<org.bukkit.block.Block> seen = new java.util.HashSet<>();
        if (!open(s)) s = s.getRelative(0, 1, 0);
        if (!open(s)) return null;
        q.add(s);
        seen.add(s);
        int[] r = {s.getX(), s.getY(), s.getZ(), s.getX(), s.getY(), s.getZ(), 0};
        int[][] dirs = axis == 'x' ? new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}} : new int[][] {{0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
        while (!q.isEmpty()) {
            org.bukkit.block.Block b = q.poll();
            r[6]++;
            if (r[6] > 144 || Math.abs(b.getX() - s.getX()) > 12 || Math.abs(b.getY() - s.getY()) > 12 || Math.abs(b.getZ() - s.getZ()) > 12) return null;
            r[0] = Math.min(r[0], b.getX()); r[1] = Math.min(r[1], b.getY()); r[2] = Math.min(r[2], b.getZ());
            r[3] = Math.max(r[3], b.getX()); r[4] = Math.max(r[4], b.getY()); r[5] = Math.max(r[5], b.getZ());
            for (int[] d : dirs) {
                org.bukkit.block.Block n = b.getRelative(d[0], d[1], d[2]);
                if (open(n) && seen.add(n)) q.add(n);
            }
        }
        return r[6] >= 2 ? r : null;
    }

    void stop() {
        if (task != null) task.cancel();
        for (Gate g : gates) g.clear();
        clearHall();
    }

    private BoundingBox box(JsonObject o) {
        Location a = at(o.getAsJsonArray("min")), b = at(o.getAsJsonArray("max"));
        return new BoundingBox(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
    }

    private void pushBack(Player p, JsonObject gate) {
        String f = gate.get("facing").getAsString();
        double dx = f.equals("east") ? 1 : f.equals("west") ? -1 : 0, dz = f.equals("south") ? 1 : f.equals("north") ? -1 : 0;
        Location l = p.getLocation().add(dx * 1.6, 0, dz * 1.6);
        pl.allowTeleport(p.getUniqueId());
        p.teleport(l);
    }

    // ------------------------------------------------------------------ teleports

    void toHall(Player p, boolean portal) {
        if (pl.runOf.containsKey(p.getUniqueId())) {
            Txt.msg(p, Txt.RED + "You are in a dungeon run. " + "&fUse " + Txt.YELLOW + "/dungeon leave&f.");
            return;
        }
        Location to = spawn();
        pl.allowTeleport(p.getUniqueId());
        p.teleportAsync(to).thenAccept(ok -> {
            if (!ok) return;
            p.playSound(to, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.9f, 0.7f);
            p.playSound(to, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 0.6f, 1.4f);
            p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 30, 0, false, false, false));
            Txt.title(p, Txt.ORANGE + "&lTHE DELVERS' HALL", "&fTalk to the " + Txt.YELLOW + "Dungeon Master &fto start", 200, 2600, 600);
            pl.world.spawnParticle(Particle.REVERSE_PORTAL, to.clone().add(0, 1, 0), 80, 0.4, 0.9, 0.4, 0.05);
        });
    }

    /** Where players outside a run should be put when they can't stay in the dungeon world. */
    Location outside() {
        ConfigurationSection sp = pl.getConfig().getConfigurationSection("spawn-portal");
        if (sp != null) {
            World w = Bukkit.getWorld(sp.getString("world", "Spawn1"));
            List<Double> a = sp.getDoubleList("arrival");
            if (w != null && a.size() >= 3) {
                Location l = new Location(w, a.get(0), a.get(1), a.get(2));
                if (a.size() > 3) l.setYaw(a.get(3).floatValue());
                return l;
            }
        }
        return Bukkit.getWorlds().get(0).getSpawnLocation();
    }

    void toSpawn(Player p) {
        ConfigurationSection sp = pl.getConfig().getConfigurationSection("spawn-portal");
        Location to = null;
        if (sp != null) {
            World w = Bukkit.getWorld(sp.getString("world", "Spawn1"));
            List<Double> a = sp.getDoubleList("arrival");
            if (w != null && a.size() >= 3) {
                to = new Location(w, a.get(0), a.get(1), a.get(2));
                if (a.size() > 3) to.setYaw(a.get(3).floatValue());
            }
        }
        if (to == null) to = Bukkit.getWorlds().get(0).getSpawnLocation();
        Location dest = to;
        pl.allowTeleport(p.getUniqueId());
        p.teleportAsync(dest).thenAccept(ok -> {
            if (!ok) return;
            p.playSound(dest, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.9f, 1.2f);
            dest.getWorld().spawnParticle(Particle.REVERSE_PORTAL, dest.clone().add(0, 1, 0), 60, 0.4, 0.9, 0.4, 0.05);
        });
    }

    // ------------------------------------------------------------------ ticking

    private void tick() {
        tick++;
        for (Gate g : gates) g.tick();
        boolean anyone = false;
        if (pl.world != null) for (Player p : pl.world.getPlayers()) if (inHall(p.getLocation())) anyone = true;
        Location c = at(m.getAsJsonArray("center"));
        if (!anyone || !pl.world.isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4)) {
            if (!anyone && tick % 100 == 0) clearHall();
            return;
        }
        boolean wantNpc = pl.getConfig().getBoolean("lobby.npc", true);
        if (crystal == null || !crystal.isValid() || (wantNpc ? npc == null || !npc.isValid() : npc != null)) spawnHall();
        // crystal spin + sparkle
        if (crystal != null && crystal.isValid() && tick % 10 == 0) {
            spin += (float) Math.toRadians(36);
            crystal.setInterpolationDelay(0);
            crystal.setInterpolationDuration(20);
            crystal.setTransformation(crystalTf(spin));
            float bob = (float) Math.sin(tick * 0.06) * 0.06f;
            gallery.forEach((d, a) -> {
                if (!d.isValid()) return;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(20);
                d.setTransformation(relicTf(a + spin * 0.7f, bob, ((org.bukkit.entity.ItemDisplay) d).getItemStack()));
            });
        }
        if (tick % 6 == 0) ambient();
        Location cr = at(m.getAsJsonObject("labels").getAsJsonArray("crystal"));
        if (tick % 4 == 0) {
            pl.world.spawnParticle(Particle.END_ROD, cr.clone().add(0, 0.6, 0), 1, 0.5, 0.5, 0.5, 0.01);
            pl.world.spawnParticle(Particle.DUST_COLOR_TRANSITION, cr.clone().add(0, 0.6, 0), 2, 0.7, 0.7, 0.7, 0,
                new Particle.DustTransition(Color.fromRGB(0xA303F9), Color.fromRGB(0x00A4FC), 1.1f));
        }
        // the NPC looks at the nearest player
        if (npc != null && npc.isValid() && tick % 5 == 0) {
            Player near = null;
            double best = 100;
            for (Player p : pl.world.getPlayers()) {
                double d = p.getLocation().distanceSquared(npc.getLocation());
                if (d < best) {
                    best = d;
                    near = p;
                }
            }
            Location nl = npc.getLocation();
            float yaw = near == null ? at(m.getAsJsonArray("npc")).getYaw()
                : (float) Math.toDegrees(Math.atan2(-(near.getLocation().getX() - nl.getX()), near.getLocation().getZ() - nl.getZ()));
            npc.setRotation(yaw, 0f);
            npc.setBodyYaw(yaw);
        }
    }

    private static Transformation relicTf(float a, float bob, ItemStack it) {
        float s = it != null && String.valueOf(it.getData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL)).matches(".*(horns|crown)") ? 0.8f : 0.72f;
        return new Transformation(new Vector3f(0, bob, 0), new Quaternionf().rotateY(a), new Vector3f(s, s, s), new Quaternionf());
    }

    private final java.util.Random rnd = new java.util.Random();

    /** Embers over the lava side, snow over the ice side, a few sparks in the middle. */
    private void ambient() {
        Location c = at(m.getAsJsonArray("center"));
        for (int i = 0; i < 3; i++) {
            double r = 14 + rnd.nextDouble() * 24, a = (rnd.nextDouble() - 0.5) * 2.2;
            pl.world.spawnParticle(Particle.SMALL_FLAME, c.clone().add(-Math.cos(a) * r, rnd.nextDouble() * 5, Math.sin(a) * r), 0, 0, 0.6 + rnd.nextDouble(), 0, 0.05);
            pl.world.spawnParticle(Particle.SNOWFLAKE, c.clone().add(Math.cos(a) * r, 5 + rnd.nextDouble() * 9, Math.sin(a) * r), 0, 0, -1, 0, 0.06);
        }
        pl.world.spawnParticle(Particle.LAVA, c.clone().add(-27.2, -0.2, (rnd.nextDouble() - 0.5) * 30), 1);
    }

    private Transformation crystalTf(float a) {
        if (crystal instanceof org.bukkit.entity.ItemDisplay) // the sword hangs tip down over the stone
            return new Transformation(new Vector3f(0, 0.35f + (float) Math.sin(a) * 0.08f, 0), new Quaternionf().rotateY(a * 0.5f).rotateX((float) Math.PI), new Vector3f(1.45f, 1.45f, 1.45f), new Quaternionf());
        Quaternionf q = new Quaternionf().rotateY(a).rotateX((float) Math.toRadians(35)).rotateZ((float) Math.toRadians(45));
        float s = 1.15f;
        Vector3f t = new Quaternionf(q).transform(new Vector3f(-s / 2, -s / 2, -s / 2));
        return new Transformation(t, q, new Vector3f(s, s, s), new Quaternionf());
    }

    private <T extends Entity> T tag(T e) {
        e.setPersistent(false);
        e.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        hall.add(e);
        return e;
    }

    private void spawnHall() {
        clearHall();
        Location nl = at(m.getAsJsonArray("npc"));
        String skin = pl.getConfig().getString("lobby.npc-skin", "ChickenSMP_");
        boolean was = pl.spawning;
        pl.spawning = true;
        if (pl.getConfig().getBoolean("lobby.npc", true)) try {
        npc = tag(pl.world.spawn(nl, Mannequin.class, mq -> {
            mq.setInvulnerable(true);
            mq.setSilent(true);
            mq.setGravity(false);
            mq.setCollidable(false);
            mq.setImmovable(true);
            mq.setAI(false);
            mq.setRemoveWhenFarAway(false);
            mq.setCustomNameVisible(false);
            try {
                mq.setDescription(null);
            } catch (Exception ignored) {
            }
            if (skin != null && !skin.isBlank()) {
                try {
                    mq.setProfile(ResolvableProfile.resolvableProfile().name(skin).build());
                } catch (Exception ignored) {
                }
            }
            mq.getEquipment().setItemInMainHand(new ItemStack(Material.MACE));
        }));
        } finally {
            pl.spawning = was;
        }
        if (npc != null) label(at(m.getAsJsonObject("labels").getAsJsonArray("npc")), new String[] {
            Txt.ORANGE + "&lDUNGEON MASTER", "&7" + Txt.caps("server npc"), "", "&#FFB066&lInformation",
            "&f⚑ Command: " + Txt.ORANGE + "/dungeon", "", Txt.ORANGE + "&l▶ &n&lCLICK&r " + Txt.ORANGE + "&l◀"}, 1.0f);
        Location cr = at(m.getAsJsonObject("labels").getAsJsonArray("crystal"));
        cr.setYaw(0);
        if (pl.relics.enabled) {
            crystal = tag(pl.world.spawn(cr, org.bukkit.entity.ItemDisplay.class, d -> {
                d.setItemStack(Relic.modelItem("trinity"));
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(3f);
            }));
            crystal.setTransformation(crystalTf(0));
            if (m.has("pedestals")) for (var e : m.getAsJsonObject("pedestals").entrySet()) {
                Relic r = Relic.byId(e.getKey());
                if (r == null) continue;
                JsonArray b = e.getValue().getAsJsonArray();
                Location l = at(b).add(0.5, 2.75, 0.5);
                l.setYaw(0);
                org.bukkit.entity.ItemDisplay d = tag(pl.world.spawn(l, org.bukkit.entity.ItemDisplay.class, x -> {
                    x.setItemStack(Relic.modelItem(r.id()));
                    x.setBrightness(new Display.Brightness(15, 15));
                    x.setViewRange(2f);
                }));
                float start = (float) (gallery.size() * 0.8);
                d.setTransformation(relicTf(start, 0, d.getItemStack()));
                gallery.put(d, start);
                label(l.clone().add(0, 1.45, 0), new String[] {r.display(), "&7" + Txt.caps(r.rarity.title + " relic")}, 0.7f);
                Location bl = at(b);
                pedestals.add(bl.getBlockX() + "," + bl.getBlockZ());
            }
        } else crystal = tag(pl.world.spawn(cr, BlockDisplay.class, d -> {
            d.setBlock(Material.AMETHYST_BLOCK.createBlockData());
            d.setTransformation(crystalTf(0));
            d.setBrightness(new Display.Brightness(15, 15));
            d.setGlowing(true);
            d.setGlowColorOverride(Color.fromRGB(0xA303F9));
            d.setTeleportDuration(0);
            d.setViewRange(2.5f);
        }));
        label(cr.clone().add(0, pl.relics.enabled ? 2.9 : 1.6, 0), new String[] {Txt.PURPLE + "&lTHE DELVERS' HALL", "&7" + Txt.caps("dungeon lobby")}, 1.3f);
    }

    private void clearHall() {
        for (Entity e : hall) e.remove();
        hall.clear();
        npc = null;
        crystal = null;
        gallery.clear();
    }

    private TextDisplay label(Location l, String[] lines, float scale) {
        return tag(l.getWorld().spawn(l, TextDisplay.class, t -> {
            t.text(Txt.c(String.join("\n", lines)));
            t.setBillboard(Display.Billboard.CENTER);
            t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            t.setShadowed(true);
            t.setLineWidth(240);
            t.setViewRange(2.5f);
            t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
        }));
    }

    // ------------------------------------------------------------------ NPC + gates

    /** Right-click a pedestal: all relics with their drop chances. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPedestal(org.bukkit.event.player.PlayerInteractEvent e) {
        org.bukkit.block.Block b = e.getClickedBlock();
        if (b == null || b.getWorld() != pl.world || e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK || e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        if (!pedestals.contains(b.getX() + "," + b.getZ()) || !inHall(b.getLocation()) || pl.runOf.containsKey(e.getPlayer().getUniqueId())) return;
        if (e.getPlayer().isSneaking() && e.getItem() != null && e.getPlayer().hasPermission("chickensmp.dungeons.build")) return; // staff builds here
        e.setCancelled(true);
        pl.menus.relics(e.getPlayer());
    }

    private boolean isNpc(Entity e) {
        return e instanceof Mannequin && e.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onNpc(PlayerInteractEntityEvent e) {
        if (!isNpc(e.getRightClicked())) return;
        e.setCancelled(true);
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        openFromNpc(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onNpcAt(PlayerInteractAtEntityEvent e) {
        if (isNpc(e.getRightClicked())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onNpcAttack(io.papermc.paper.event.player.PrePlayerAttackEntityEvent e) {
        if (!isNpc(e.getAttacked())) return;
        e.setCancelled(true);
        openFromNpc(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onNpcHit(EntityDamageByEntityEvent e) {
        if (!isNpc(e.getEntity())) return;
        e.setCancelled(true);
        if (e.getDamager() instanceof Player p) openFromNpc(p);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onNpcDamage(EntityDamageEvent e) {
        if (isNpc(e.getEntity())) e.setCancelled(true);
    }

    private void openFromNpc(Player p) {
        Long t = cooldown.get(p.getUniqueId());
        long now = System.currentTimeMillis();
        if (t != null && now - t < 400) return;
        cooldown.put(p.getUniqueId(), now);
        if (pl.runOf.containsKey(p.getUniqueId())) return;
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_TRADE, 0.6f, 0.8f);
        pl.menus.main(p);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent e) {
        Location to = e.getTo();
        if (e.getFrom().getBlockX() == to.getBlockX() && e.getFrom().getBlockY() == to.getBlockY() && e.getFrom().getBlockZ() == to.getBlockZ()
            && e.getFrom().distanceSquared(to) < 0.04) return;
        Player p = e.getPlayer();
        for (Gate g : gates) {
            if (!g.hit(to)) continue;
            Long t = gateCd.get(p.getUniqueId());
            long now = System.currentTimeMillis();
            if (t != null && now - t < 1500) return;
            gateCd.put(p.getUniqueId(), now);
            Bukkit.getScheduler().runTask(pl, () -> g.action.accept(p));
            return;
        }
    }

    /** A portal plane: animated membrane, particles, label and a walk-in trigger. */
    final class Gate {
        final String id;
        final java.util.function.Supplier<World> world;
        final BoundingBox box;
        final char axis;
        final String style;
        final Location labelAt;
        final String[] label;
        final Consumer<Player> action;
        final List<Entity> ents = new ArrayList<>();
        boolean pulse;

        Gate(String id, java.util.function.Supplier<World> world, BoundingBox box, char axis, String style, Location labelAt, String[] label, Consumer<Player> action) {
            this.id = id;
            this.world = world;
            this.box = box;
            this.axis = axis;
            this.style = style;
            this.labelAt = labelAt;
            this.label = label;
            this.action = action;
        }

        boolean hit(Location l) {
            World w = world.get();
            if (w == null || l.getWorld() != w) return false;
            double pad = 0.35;
            return l.getX() > box.getMinX() - pad && l.getX() < box.getMaxX() + pad && l.getY() >= box.getMinY() - 0.5 && l.getY() < box.getMaxY() - 1
                && l.getZ() > box.getMinZ() - pad && l.getZ() < box.getMaxZ() + pad
                && (axis == 'z' ? l.getZ() > box.getMinZ() && l.getZ() < box.getMaxZ() : l.getX() > box.getMinX() && l.getX() < box.getMaxX());
        }

        void clear() {
            for (Entity e : ents) e.remove();
            ents.clear();
        }

        void tick() {
            World w = world.get();
            if (w == null) {
                clear();
                return;
            }
            Location c = new Location(w, box.getCenterX(), box.getCenterY(), box.getCenterZ());
            if (!w.isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4)) {
                clear();
                return;
            }
            boolean near = false;
            for (Player p : w.getPlayers()) if (p.getLocation().distanceSquared(c) < 48 * 48) near = true;
            if (!near) {
                if (!ents.isEmpty() && tick % 50 == 0) clear();
                return;
            }
            if (ents.isEmpty() || !ents.get(0).isValid()) spawn(w);
            // pulse the glow layer
            if (tick % 15 == 0 && ents.size() > 1 && ents.get(1) instanceof BlockDisplay d) {
                pulse = !pulse;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(30);
                d.setTransformation(plane(pulse ? 0.34f : 0.16f, pulse ? 1.0f : 0.94f));
            }
            // particles
            double sx = box.getWidthX(), sy = box.getHeight(), sz = box.getWidthZ();
            java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
            for (int i = 0; i < 3; i++) {
                Location pt = new Location(w, box.getMinX() + r.nextDouble() * sx, box.getMinY() + r.nextDouble() * sy, box.getMinZ() + r.nextDouble() * sz);
                switch (style) {
                    case "fire" -> {
                        w.spawnParticle(Particle.FLAME, pt, 1, 0.05, 0.05, 0.05, 0.01);
                        if (r.nextInt(6) == 0) w.spawnParticle(Particle.LAVA, pt, 1);
                        w.spawnParticle(Particle.DUST, pt, 1, 0.1, 0.2, 0.1, 0, new Particle.DustOptions(Color.fromRGB(0xF97603), 1.2f));
                    }
                    case "end" -> {
                        w.spawnParticle(Particle.END_ROD, pt, 1, 0.05, 0.1, 0.05, 0.01);
                        w.spawnParticle(Particle.REVERSE_PORTAL, pt, 2, 0.05, 0.1, 0.05, 0.02);
                        w.spawnParticle(Particle.DUST, pt, 1, 0.1, 0.2, 0.1, 0, new Particle.DustOptions(Color.fromRGB(0xD070FF), 1.2f));
                    }
                    case "ice" -> {
                        w.spawnParticle(Particle.SNOWFLAKE, pt, 1, 0.05, 0.1, 0.05, 0.01);
                        w.spawnParticle(Particle.DUST, pt, 1, 0.1, 0.2, 0.1, 0, new Particle.DustOptions(Color.fromRGB(0x9BE7FF), 1.2f));
                    }
                    default -> {
                        w.spawnParticle(Particle.PORTAL, pt, 2, 0.1, 0.3, 0.1, 0.4);
                        w.spawnParticle(Particle.REVERSE_PORTAL, pt, 1, 0.05, 0.1, 0.05, 0.02);
                        w.spawnParticle(Particle.DUST, pt, 1, 0.1, 0.2, 0.1, 0, new Particle.DustOptions(Color.fromRGB(0xA303F9), 1.3f));
                    }
                }
            }
            if (tick % 60 == 0) w.playSound(c, style.equals("fire") ? Sound.BLOCK_FIRE_AMBIENT : style.equals("ice") ? Sound.BLOCK_AMETHYST_BLOCK_CHIME : style.equals("end") ? Sound.BLOCK_END_PORTAL_FRAME_FILL : Sound.BLOCK_PORTAL_AMBIENT,
                style.equals("void") ? 0.25f : 0.6f, 0.8f);
        }

        /** Transformation of a thin plate filling the opening (relative to the min corner). */
        Transformation plane(float thick, float fill) {
            float sx = (float) box.getWidthX(), sy = (float) box.getHeight(), sz = (float) box.getWidthZ();
            float w = (axis == 'z' ? sz : sx) * fill, h = sy * fill;
            Vector3f scale = axis == 'z' ? new Vector3f(thick, h, w) : new Vector3f(w, h, thick);
            Vector3f tr = axis == 'z' ? new Vector3f(0.5f - thick / 2, (sy - h) / 2, (sz - w) / 2) : new Vector3f((sx - w) / 2, (sy - h) / 2, 0.5f - thick / 2);
            return new Transformation(tr, new AxisAngle4f(), scale, new AxisAngle4f());
        }

        void spawn(World w) {
            clear();
            Location base = new Location(w, box.getMinX(), box.getMinY(), box.getMinZ());
            Material glass = switch (style) {
                case "fire" -> Material.ORANGE_STAINED_GLASS;
                case "ice" -> Material.LIGHT_BLUE_STAINED_GLASS;
                case "end" -> Material.MAGENTA_STAINED_GLASS;
                default -> Material.PURPLE_STAINED_GLASS;
            };
            BlockData core;
            if (style.equals("void")) {
                core = Material.NETHER_PORTAL.createBlockData();
                if (core instanceof Orientable o) o.setAxis(axis == 'z' ? org.bukkit.Axis.Z : org.bukkit.Axis.X);
            } else core = (style.equals("fire") ? Material.RED_STAINED_GLASS : style.equals("end") ? Material.BLACK_STAINED_GLASS : Material.WHITE_STAINED_GLASS).createBlockData();
            BlockData coreData = core;
            ents.add(own(w.spawn(base, BlockDisplay.class, d -> {
                d.setBlock(coreData);
                d.setTransformation(style.equals("void") ? plane(1.0f, 1.0f) : plane(0.08f, 1.0f));
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(2.5f);
            })));
            ents.add(own(w.spawn(base, BlockDisplay.class, d -> {
                d.setBlock(glass.createBlockData());
                d.setTransformation(plane(0.16f, 0.94f));
                d.setBrightness(new Display.Brightness(15, 15));
                d.setViewRange(2.5f);
            })));
            if (labelAt != null && label != null) {
                Location l = labelAt.clone();
                l.setWorld(w);
                ents.add(own(w.spawn(l, TextDisplay.class, t -> {
                    t.text(Txt.c(String.join("\n", label)));
                    t.setBillboard(Display.Billboard.CENTER);
                    t.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                    t.setShadowed(true);
                    t.setLineWidth(240);
                    t.setViewRange(2.5f);
                })));
            }
        }

        private <T extends Entity> T own(T e) {
            e.setPersistent(false);
            e.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
            return e;
        }
    }
}
