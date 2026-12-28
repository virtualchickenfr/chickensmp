package net.chickensmp.dungeons;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Animated boss model made of display entities riding the (invisible) boss.
 * Players with the dungeon pack see one ItemDisplay per part (custom item model, scale 2),
 * everyone else a block-display copy of the same cubes. Parts come from bossmodels/&lt;id&gt;.json (tools/boss_models.py).
 */
final class Model {
    static final class Cube {
        final Vector3f from, size;
        final BlockData block;

        Cube(Vector3f from, Vector3f size, BlockData block) {
            this.from = from;
            this.size = size;
            this.block = block;
        }
    }

    static final class Part {
        String name, item;
        Part parent;
        final Vector3f pivot = new Vector3f(), rel = new Vector3f();
        final Quaternionf restRot = new Quaternionf();
        boolean glow;
        final List<Cube> cubes = new ArrayList<>();
        // runtime pose (set by the boss every tick)
        final Quaternionf rot = new Quaternionf();
        final Vector3f off = new Vector3f();
        float scale = 1;
        ItemDisplay pack;
        final List<BlockDisplay> fb = new ArrayList<>();
        final Matrix4f world = new Matrix4f();
    }

    private static final Map<String, List<Part>> CACHE = new HashMap<>();

    final Dungeons pl;
    final LivingEntity host;
    final int runId;
    final Map<String, Part> parts = new LinkedHashMap<>();
    final List<Display> all = new ArrayList<>();
    /** 0 = block copy, 1 = item models, 2 = item models without the host (spectators would see the invisible mob). */
    final Map<UUID, Integer> viewers = new HashMap<>();
    /** Empty display at the height of the parts; spectators get the parts mounted on it instead of on the host. */
    ItemDisplay carrier;
    float yaw, yOff = Float.NaN, lift;
    boolean dying;
    int flash;

    Model(Dungeons pl, LivingEntity host, int runId, String id) {
        this.pl = pl;
        this.host = host;
        this.runId = runId;
        for (Part t : template(pl, id)) {
            Part p = new Part();
            p.name = t.name;
            p.item = t.item;
            p.pivot.set(t.pivot);
            p.restRot.set(t.restRot);
            p.glow = t.glow;
            p.cubes.addAll(t.cubes);
            if (t.parent != null) p.parent = parts.get(t.parent.name);
            p.rel.set(t.pivot);
            if (p.parent != null) p.rel.sub(p.parent.pivot);
            parts.put(p.name, p);
        }
    }

    static synchronized List<Part> template(Dungeons pl, String id) {
        List<Part> c = CACHE.get(id);
        if (c != null) return c;
        List<Part> out = new ArrayList<>();
        Map<String, Part> by = new HashMap<>();
        try (var in = pl.getResource("bossmodels/" + id + ".json")) {
            if (in == null) throw new IllegalStateException("bossmodels/" + id + ".json missing");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement el : root.getAsJsonArray("parts")) {
                JsonObject o = el.getAsJsonObject();
                Part p = new Part();
                p.name = o.get("name").getAsString();
                p.item = o.get("item").getAsString();
                p.glow = o.get("glow").getAsBoolean();
                p.pivot.set(v3(o.getAsJsonArray("pivot")));
                if (o.has("rest")) {
                    Vector3f r = v3(o.getAsJsonArray("rest"));
                    p.restRot.rotationX(r.x).rotateY(r.y).rotateZ(r.z);
                }
                if (o.has("parent") && !o.get("parent").isJsonNull()) p.parent = by.get(o.get("parent").getAsString());
                for (JsonElement ce : o.getAsJsonArray("cubes")) {
                    JsonObject co = ce.getAsJsonObject();
                    Vector3f f = v3(co.getAsJsonArray("from")), t = v3(co.getAsJsonArray("to"));
                    BlockData bd;
                    try {
                        bd = Bukkit.createBlockData(co.get("block").getAsString());
                    } catch (Exception ex) {
                        bd = Material.STONE.createBlockData();
                    }
                    p.cubes.add(new Cube(f, new Vector3f(t).sub(f), bd));
                }
                by.put(p.name, p);
                out.add(p);
            }
        } catch (Exception ex) {
            pl.getLogger().warning("Boss model " + id + ": " + ex);
        }
        CACHE.put(id, out);
        return out;
    }

    private static Vector3f v3(JsonArray a) {
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    Part part(String n) {
        return parts.get(n);
    }

    @SuppressWarnings("UnstableApiUsage")
    void spawn() {
        Location at = host.getLocation();
        at.setYaw(0);
        at.setPitch(0);
        var w = host.getWorld();
        for (Part p : parts.values()) {
            ItemStack it = new ItemStack(Material.PAPER);
            it.setData(io.papermc.paper.datacomponent.DataComponentTypes.ITEM_MODEL, net.kyori.adventure.key.Key.key(p.item));
            p.pack = w.spawn(at, ItemDisplay.class, d -> {
                prep(d, p.glow);
                d.setItemStack(it);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            });
            all.add(p.pack);
            for (Cube c : p.cubes) {
                BlockDisplay b = w.spawn(at, BlockDisplay.class, d -> {
                    prep(d, p.glow);
                    d.setBlock(c.block);
                });
                p.fb.add(b);
                all.add(b);
            }
        }
        for (Display d : all) host.addPassenger(d);
        carrier = w.spawn(at, ItemDisplay.class, d -> {
            prep(d, false);
            d.setTeleportDuration(2);
        });
        update(1);
    }

    private void prep(Display d, boolean glow) {
        d.setPersistent(false);
        d.setVisibleByDefault(false);
        d.setViewRange(1.6f);
        d.setShadowRadius(0);
        d.setBrightness(glow ? new Display.Brightness(15, 15) : new Display.Brightness(11, 15));
        d.setInterpolationDuration(2);
        d.getPersistentDataContainer().set(pl.keyRun, PersistentDataType.INTEGER, runId);
    }

    /** Pack players see the item models, the others the block copy. Called every 10 ticks. */
    void viewers(List<Player> near) {
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        for (Player p : near) {
            seen.add(p.getUniqueId());
            boolean pack = pl.screens.has(p);
            int now = pack && p.getGameMode() == GameMode.SPECTATOR && packets() ? 2 : pack ? 1 : 0;
            Integer was = viewers.get(p.getUniqueId());
            if (was == null || was != now) {
                viewers.put(p.getUniqueId(), now);
                for (Part pt : parts.values()) {
                    if (pack) {
                        p.showEntity(pl, pt.pack);
                        for (BlockDisplay b : pt.fb) p.hideEntity(pl, b);
                    } else {
                        p.hideEntity(pl, pt.pack);
                        for (BlockDisplay b : pt.fb) p.showEntity(pl, b);
                    }
                }
                if (now == 2) {
                    p.showEntity(pl, carrier);
                    p.hideEntity(pl, host);
                } else if (was != null && was == 2) {
                    p.showEntity(pl, host); // comes with its real passengers
                    p.hideEntity(pl, carrier);
                }
            }
            if (now == 2 && !dying) {
                int[] ids = new int[parts.size()];
                int i = 0;
                for (Part pt : parts.values()) ids[i++] = pt.pack.getEntityId();
                BackPackets.mount(p, carrier.getEntityId(), ids);
            }
        }
        viewers.entrySet().removeIf(en -> {
            if (seen.contains(en.getKey())) return false;
            Player p = Bukkit.getPlayer(en.getKey());
            if (p != null) {
                for (Display d : all) p.hideEntity(pl, d);
                if (en.getValue() == 2) {
                    p.hideEntity(pl, carrier);
                    p.showEntity(pl, host);
                }
            }
            return true;
        });
    }

    private static boolean packets() {
        return Bukkit.getPluginManager().isPluginEnabled("packetevents");
    }

    /** Recomputes every part matrix from the current pose and sends it (interpolated over {@code ticks}). */
    void update(int ticks) {
        if (all.isEmpty()) return;
        Display ref = all.get(0);
        if (!dying && ref.getVehicle() == host) {
            float m = (float) (ref.getLocation().getY() - host.getLocation().getY());
            if (Float.isNaN(yOff) || Math.abs(m - yOff) > 0.01f) yOff = m;
        }
        float base = Float.isNaN(yOff) ? 0 : yOff;
        if (!dying) {
            // a teleport of the host turns its passengers too, which would tilt and turn the whole model
            for (Display d : all) if (d.getYaw() != 0 || d.getPitch() != 0) d.setRotation(0, 0);
            Location c = upright(host.getLocation());
            c.setY(c.getY() + base);
            carrier.teleport(c);
        }
        Matrix4f root = new Matrix4f().translate(0, -base + lift, 0).rotateY((float) Math.toRadians(-yaw));
        boolean fl = flash > 0;
        for (Part p : parts.values()) {
            Matrix4f par = p.parent != null ? p.parent.world : root;
            p.world.set(par).translate(p.rel).translate(p.off).rotate(p.restRot).rotate(p.rot).scale(p.scale);
            Matrix4f m = new Matrix4f(p.world).scale(2f);
            send(p.pack, m, ticks, fl);
            for (int i = 0; i < p.cubes.size(); i++) {
                Cube c = p.cubes.get(i);
                send(p.fb.get(i), new Matrix4f(p.world).translate(c.from).scale(c.size), ticks, fl);
            }
        }
        if (flash > 0) flash--;
    }

    private void send(Display d, Matrix4f m, int ticks, boolean fl) {
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformationMatrix(m);
        if (fl != d.isGlowing()) {
            d.setGlowing(fl);
            if (fl) d.setGlowColorOverride(Color.fromRGB(255, 60, 40));
        }
    }

    /** World position of a point given in a part's local space (for beams, particles). */
    Location point(String partName, float x, float y, float z) {
        Part p = parts.get(partName);
        Vector3f v = new Vector3f(x, y, z);
        if (p != null) p.world.transformPosition(v);
        Location base = host.getLocation();
        base.setY(base.getY() + (Float.isNaN(yOff) ? 0 : yOff));
        return base.add(v.x, v.y, v.z);
    }

    /** Parts fall apart and fade (boss died). */
    void die() {
        if (dying) return;
        dying = true;
        for (Display d : all) host.removePassenger(d);
        java.util.Random r = new java.util.Random();
        Map<Display, Matrix4f> from = new HashMap<>();
        for (Part p : parts.values()) {
            from.put(p.pack, new Matrix4f(p.world).scale(2f));
            for (int i = 0; i < p.cubes.size(); i++) from.put(p.fb.get(i), new Matrix4f(p.world).translate(p.cubes.get(i).from).scale(p.cubes.get(i).size));
        }
        Map<Part, float[]> rnd = new HashMap<>();
        for (Part p : parts.values()) rnd.put(p, new float[]{(r.nextFloat() - 0.5f) * 3f, (r.nextFloat() - 0.5f) * 3f, r.nextFloat() * 2 - 1, r.nextFloat() * 2 - 1});
        Map<Display, Matrix4f> end = new HashMap<>();
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            for (Part p : parts.values()) {
                float[] k = rnd.get(p);
                Vector3f piv = new Vector3f();
                p.world.getTranslation(piv);
                Matrix4f fall = new Matrix4f().translate(k[0], -piv.y + 0.3f, k[1]).translate(piv).rotateXYZ(k[2] * 1.4f, k[3], k[2]).translate(-piv.x, -piv.y, -piv.z);
                List<Display> ds = new ArrayList<>(p.fb);
                ds.add(p.pack);
                for (Display d : ds) {
                    if (!d.isValid()) continue;
                    d.setInterpolationDelay(0);
                    d.setInterpolationDuration(22);
                    Matrix4f m = new Matrix4f(fall).mul(from.get(d));
                    end.put(d, m);
                    d.setTransformationMatrix(m);
                }
            }
        }, 2L);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            for (Display d : all) if (d.isValid()) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(16);
                Matrix4f m = end.getOrDefault(d, from.get(d));
                d.setTransformationMatrix(new Matrix4f().translate(0, -0.6f, 0).mul(m).scale(0.01f));
            }
        }, 60L);
        Bukkit.getScheduler().runTaskLater(pl, this::remove, 80L);
    }

    void remove() {
        for (Display d : all) if (d.isValid()) d.remove();
        if (carrier != null && carrier.isValid()) carrier.remove();
    }

    boolean alive() {
        for (Display d : all) if (!d.isValid()) return false;
        return !all.isEmpty();
    }

    private static Location upright(Location l) {
        l.setYaw(0);
        l.setPitch(0);
        return l;
    }

    /** Re-mount parts that fell off (e.g. after a teleport). */
    void remount() {
        if (dying) return;
        for (Display d : all) if (d.isValid() && d.getVehicle() != host) {
            d.teleport(upright(host.getLocation()));
            host.addPassenger(d);
        }
    }

    static boolean isPart(Entity e, Dungeons pl) {
        return e instanceof Display && e.getPersistentDataContainer().has(pl.keyRun, PersistentDataType.INTEGER);
    }
}
