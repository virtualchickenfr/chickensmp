package studio;
import com.destroystokyo.paper.event.server.*;import com.destroystokyo.paper.profile.*;import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.*;import org.bukkit.attribute.Attribute;import org.bukkit.block.*;import org.bukkit.block.data.*;import org.bukkit.command.*;import org.bukkit.enchantments.Enchantment;import org.bukkit.entity.*;import org.bukkit.event.*;import org.bukkit.event.player.*;import org.bukkit.event.entity.*;import org.bukkit.inventory.*;import org.bukkit.plugin.java.JavaPlugin;import org.bukkit.util.Vector;
import java.io.*;import java.nio.*;import java.nio.channels.FileChannel;import java.nio.file.*;import java.util.*;
/** Local film studio: lockstep with the recording client, scripts, actors. Never for the live server. */
public class Studio extends JavaPlugin implements Listener {
    MappedByteBuffer shm; long done, n; boolean was; List<String[]> script = new ArrayList<>(); final Map<String, Mannequin> act = new LinkedHashMap<>(); final Map<String, String[]> skins = new HashMap<>(); Fight fight; final Map<String, double[]> glide = new HashMap<>(); Snow snow; final Random R = new Random(7);
    public void onEnable() {
        // It stops the server between two pictures and turns mobs and daylight off, so it only starts on the film server (skins.txt in the server folder)
        if (!Files.exists(Path.of("skins.txt")) || !Files.isDirectory(Path.of("/dev/shm"))) { getLogger().warning("Studio is only for the local film server and stays off here."); Bukkit.getPluginManager().disablePlugin(this); return; }
        try { shm = FileChannel.open(Path.of("/dev/shm/stu.bin"), StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE).map(FileChannel.MapMode.READ_WRITE, 0, 64); for (String l : Files.readAllLines(Path.of("skins.txt"))) { String[] p = l.split(" "); skins.put(p[0], p); } } catch (IOException e) { throw new RuntimeException(e); }
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTask(this, () -> { for (World w : Bukkit.getWorlds()) { w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false); w.setGameRule(GameRule.DO_WEATHER_CYCLE, false); w.setGameRule(GameRule.DO_MOB_SPAWNING, false); } });
    }
    @EventHandler public void start(ServerTickStartEvent e) {
        boolean lock = shm.getLong(0) == 1;
        if (lock && !was) { done = 0; n = 0; script.clear(); try { Path p = Path.of("/dev/shm/stu.script"); if (Files.exists(p)) for (String l : Files.readAllLines(p)) { l = l.trim(); if (!l.isEmpty()) script.add(l.split(" ", 2)); } } catch (IOException x) { x.printStackTrace(); } }
        was = lock; if (!lock) return;
        try { while (shm.getLong(0) == 1 && done >= shm.getLong(8)) Thread.sleep(1); } catch (InterruptedException x) { }
        for (String[] s : script) if (Long.parseLong(s[0]) == n) try { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), s[1]); } catch (Exception x) { x.printStackTrace(); }
        n++;
    }
    @EventHandler public void end(ServerTickEndEvent e) {
        try { if (fight != null) fight.tick(); for (var g : new HashMap<>(glide).entrySet()) glideTick(g.getKey(), g.getValue()); if (snow != null) snow.tick(); } catch (Exception x) { x.printStackTrace(); }
        if (was && shm.getLong(0) == 1) shm.putLong(16, ++done);
    }
    PlayerProfile prof(String name, String skin) { PlayerProfile p = Bukkit.createProfile(UUID.nameUUIDFromBytes(name.getBytes()), name); String[] s = skins.get(skin); if (s != null) p.setProperty(new ProfileProperty("textures", s[1], s[2])); return p; }
    @EventHandler public void join(PlayerJoinEvent e) { Player p = e.getPlayer(); String[] s = skins.get(p.getName()); if (s != null) { PlayerProfile q = p.getPlayerProfile(); q.setProperty(new ProfileProperty("textures", s[1], s[2])); p.setPlayerProfile(q); } if (p.getName().equals("Camera")) { p.setGameMode(GameMode.SPECTATOR); } else { p.setCollidable(false); var b = Bukkit.getScoreboardManager().getMainScoreboard(); var t = b.getTeam("cast"); if (t == null) t = b.registerNewTeam("cast"); t.setOption(org.bukkit.scoreboard.Team.Option.NAME_TAG_VISIBILITY, org.bukkit.scoreboard.Team.OptionStatus.NEVER); t.addEntry(p.getName()); } }
    static final net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer LEG = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.builder().character('&').hexColors().build();
    final Map<String, Display> gifts = new LinkedHashMap<>(); final List<Display> loose = new ArrayList<>(); final Map<Display, String> kind = new HashMap<>();
    ItemDisplay model(Location l, String m) { ItemStack i = new ItemStack(Material.PAPER); var t = i.getItemMeta(); t.setItemModel(NamespacedKey.fromString(m)); i.setItemMeta(t); return l.getWorld().spawn(l, ItemDisplay.class, q -> { q.setPersistent(false); q.setItemStack(i); q.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE); q.setViewRange(4); byte b = l.getBlock().getLightFromBlocks(), k = l.getBlock().getLightFromSky(); if (Math.max(b, k) < 9) q.setBrightness(new Display.Brightness(9, k)); }); }
    ItemDisplay part(Location l, String c, float sc) { ItemDisplay q = model(l, "chickensmp:gift_" + c); q.setShadowRadius(.4f); q.setShadowStrength(.6f); if (sc != 1) pose(q, 0, 0, (sc - 1) / 2, 0, 0, 0, sc, sc); kind.put(q, c); return q; }
    static void pose(Display q, int n, float x, float y, float z, float rx, float ry, float w, float h) { q.setInterpolationDelay(0); q.setInterpolationDuration(n); q.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(x, y, z), new org.joml.Quaternionf().rotateY((float) Math.toRadians(ry)).rotateX((float) Math.toRadians(rx)), new org.joml.Vector3f(w, h, w), new org.joml.Quaternionf())); }
    void later(int n, Runnable r) { Bukkit.getScheduler().runTaskLater(this, r, n); }
    /** Same steps as the opening of the live gift plugin, visible for the camera. */
    void open(Display g, String id, String loot, String text) {
        Location l = g.getLocation(); String c = "chickensmp:gift_" + kind.get(g); ItemDisplay b = model(l, c + "_base"), t = model(l, c + "_lid"), o = model(l, loot);
        TextDisplay x = l.getWorld().spawn(l, TextDisplay.class, q -> { q.setPersistent(false); q.setBillboard(Display.Billboard.CENTER); q.text(LEG.deserialize(text)); q.setShadowed(true); q.setBackgroundColor(Color.fromARGB(0, 0, 0, 0)); q.setBrightness(new Display.Brightness(15, 15)); });
        loose.addAll(List.of(b, t, o, x)); pose(o, 0, 0, -.1f, 0, 0, 0, .01f, .01f); pose(x, 0, 0, .3f, 0, 0, 0, .01f, .01f);
        later(2, () -> { g.remove(); pose(b, 3, 0, -.08f, 0, 0, 0, 1.07f, .84f); pose(t, 3, 0, -.08f, 0, 0, 0, 1.05f, .95f); });
        later(5, () -> { pose(b, 3, 0, 0, 0, 0, 0, 1, 1); pose(t, 6, 0, .55f, 0, -18, 0, 1, 1); });
        later(9, () -> pose(o, 9, 0, .5f, 0, 0, 0, .5f, .5f)); later(11, () -> pose(t, 7, 0, .95f, 0, -32, 0, .01f, .01f)); int len = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(LEG.deserialize(text)).length(); float ts = (float) Math.min(.82, 1.95 / (len * .14)); later(12, () -> pose(x, 6, 0, 1.5f, 0, 0, 0, ts, ts));
        for (int n = 1; n <= 5; n++) { int k = n; later(8 + n * 10, () -> pose(o, 10, 0, .5f, 0, 0, k * 110, .5f, .5f)); }
    }
    static ItemStack it(String s) { ItemStack i = Bukkit.getItemFactory().createItemStack(s); return i; }
    Mannequin spawn(String id, String skin, Location l) {
        Mannequin old = act.remove(id); if (old != null) old.remove();
        Mannequin m = l.getWorld().spawn(l, Mannequin.class, q -> { q.setPersistent(false); q.setSilent(true); q.setGravity(false); q.setCollidable(false); q.setImmovable(true); q.setCustomNameVisible(false); try { q.setDescription(null); } catch (Exception x) { } q.setProfile(ResolvableProfile.resolvableProfile(prof(skin.toLowerCase() + "x", skin))); q.setBodyYaw(l.getYaw()); });
        act.put(id, m); return m;
    }
    void armor(LivingEntity m, String set) {
        EntityEquipment q = m.getEquipment(); if (set.equals("none")) { q.setHelmet(null); q.setChestplate(null); q.setLeggings(null); q.setBoots(null); return; }
        q.setChestplate(ench(set + "_chestplate")); q.setLeggings(ench(set + "_leggings")); q.setBoots(ench(set + "_boots"));
    }
    ItemStack ench(String s) { ItemStack i = it("minecraft:" + s); i.addUnsafeEnchantment(Enchantment.PROTECTION, 4); return i; }
    @SuppressWarnings("unchecked") public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        World w = a.length > 1 && Bukkit.getWorld(a[1]) != null ? Bukkit.getWorld(a[1]) : null; double[] d = new double[a.length]; for (int i = 0; i < a.length; i++) try { d[i] = Double.parseDouble(a[i]); } catch (Exception x) { d[i] = Double.NaN; }
        switch (a[0]) {
            case "actor" -> spawn(a[2], a[3], new Location(w, d[4], d[5], d[6], (float) d[7], 0)); // actor <world> <id> <skin> x y z yaw
            case "armor" -> armor(act.get(a[1]), a[2]);
            case "hold" -> { String x = String.join(" ", Arrays.copyOfRange(a, 2, a.length)); act.get(a[1]).getEquipment().setItemInMainHand(it(x)); }
            case "swing" -> act.get(a[1]).swingMainHand();
            case "kill" -> { Mannequin m = act.remove(a[1]); if (m != null) m.remove(); if (fight != null && (fight.a == m || fight.b == m)) fight = null; }
            case "clear" -> { act.values().forEach(Entity::remove); act.clear(); fight = null; glide.clear(); }
            case "walk" -> glide.put(a[1], new double[]{d[2], d[3], d[4], d[5]}); // walk <id> x z speed jump(0/1)
            case "fight" -> fight = new Fight(act.get(a[1]), act.get(a[2]), new Vector(d[3], 0, d[4]), d[5]); // fight a b cx cz r
            case "stopfight" -> fight = null;
            case "snow" -> { if (a[1].equals("load")) { snow = new Snow(Bukkit.getWorlds().get(0), a[2]); s.sendMessage("snow blocks " + snow.l.size()); } else if (a[1].equals("off")) snow.set(1e9, false); else if (a[1].equals("go")) snow.go(d[2], d[3], d[4]); } // go cx cz blocks/tick
            case "use" -> { Player p = Bukkit.getPlayerExact(a[1]); ItemStack i = p.getInventory().getItemInMainHand(); Bukkit.getPluginManager().callEvent(new PlayerInteractEvent(p, org.bukkit.event.block.Action.RIGHT_CLICK_AIR, i, null, BlockFace.SELF, EquipmentSlot.HAND)); p.swingMainHand(); }
            case "gear" -> { Player p = Bukkit.getPlayerExact(a[1]); armor(p, a[2]); }
            case "pack" -> { try { Object pl = Bukkit.getPluginManager().getPlugin("ChickenSMPDungeons"); var f = pl.getClass().getDeclaredField("screens"); f.setAccessible(true); Object sc = f.get(pl); var g = sc.getClass().getDeclaredField("loaded"); g.setAccessible(true); ((Collection<Object>) g.get(sc)).add(Bukkit.getPlayerExact("Camera").getUniqueId()); s.sendMessage("pack ok"); } catch (Exception x) { x.printStackTrace(); } }
            case "gift" -> { Display o = gifts.remove(a[2]); if (o != null) o.remove(); gifts.put(a[2], part(new Location(w, d[4], d[5] + .5, d[6], (float) d[7], 0), a[3], a.length > 8 ? (float) d[8] : 1f)); } // gift <world> <id> <red|green|purple|gold> x y z yaw [scale]
            case "gopen" -> open(gifts.remove(a[1]), a[1], a[2], String.join(" ", Arrays.copyOfRange(a, 3, a.length))); // gopen <id> <loot model> <reward text>
            case "gclear" -> { gifts.values().forEach(Entity::remove); gifts.clear(); loose.forEach(Entity::remove); loose.clear(); }
            case "pose" -> act.get(a[1]).setPose(Pose.valueOf(a[2].toUpperCase()), true);
            case "label" -> { TextDisplay t = w.spawn(new Location(w, d[2], d[3], d[4]), TextDisplay.class, q -> { q.setPersistent(false); q.setBillboard(Display.Billboard.CENTER); q.text(LEG.deserialize(String.join(" ", Arrays.copyOfRange(a, 6, a.length)))); q.setShadowed(true); q.setBackgroundColor(Color.fromARGB(0, 0, 0, 0)); q.setBrightness(new Display.Brightness(15, 15)); q.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f((float) d[5]), new org.joml.Quaternionf())); }); loose.add(t); } // label <world> x y z scale text
            case "sudo" -> { Player p = Bukkit.getPlayerExact(a[1]); p.setOp(true); p.performCommand(String.join(" ", Arrays.copyOfRange(a, 2, a.length))); }
            case "tpp" -> { Player p = Bukkit.getPlayerExact(a[2]); p.teleport(new Location(w, d[3], d[4], d[5], (float) d[6], (float) d[7])); }
            case "load" -> { int r = (int) d[4]; for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) w.addPluginChunkTicket(((int) Math.floor(d[2]) >> 4) + x, ((int) Math.floor(d[3]) >> 4) + z, this); }
            case "wx" -> { w.setStorm(a[2].equals("snow")); w.setThundering(false); w.setTime((long) d[3]); }
            case "biome" -> { int r = (int) d[4]; Biome b = Registry.BIOME.get(NamespacedKey.minecraft(a[5])); for (int x = -r; x <= r; x += 4) for (int z = -r; z <= r; z += 4) for (int y = -64; y < 200; y += 4) w.setBiome((int) d[2] + x, y, (int) d[3] + z, b); for (int x = -r; x <= r; x += 16) for (int z = -r; z <= r; z += 16) w.refreshChunk(((int) d[2] + x) >> 4, ((int) d[3] + z) >> 4); }
            default -> s.sendMessage("?");
        }
        return true;
    }
    static double ground(World w, double x, double y, double z) { int bx = (int) Math.floor(x), bz = (int) Math.floor(z); for (int k = (int) Math.floor(y + 1.3); k > y - 14; k--) { Block b = w.getBlockAt(bx, k, bz); if (!b.isPassable() && b.getRelative(0, 1, 0).isPassable() && b.getRelative(0, 2, 0).isPassable()) return k + Math.max(.0625, Math.min(1, b.getBoundingBox().getHeight() == 0 ? 1 : b.getBoundingBox().getMaxY() - k)); } return Double.NaN; }
    final Map<Entity, double[]> vy = new HashMap<>();
    /** One tick of simple player physics: horizontal wish, gravity, steps up one block by jumping. */
    boolean move(Mannequin m, double vx, double vz, boolean jump, float yaw, float pitch) {
        Location l = m.getLocation(); double[] v = vy.computeIfAbsent(m, k -> new double[]{0, 0, 0}); World w = l.getWorld(); double g0 = ground(w, l.getX(), l.getY(), l.getZ()); boolean on = !Double.isNaN(g0) && l.getY() <= g0 + .02 && v[1] <= 0;
        double nx = l.getX() + vx + v[0], nz = l.getZ() + vz + v[2], ng = ground(w, nx, l.getY(), nz); boolean step = !Double.isNaN(ng) && ng > l.getY() + .6;
        if (on && (jump || step)) { v[1] = .42; on = false; }
        if (step && l.getY() < ng - .05 && v[1] < .1) { nx = l.getX(); nz = l.getZ(); ng = g0; }
        if (Double.isNaN(ng)) { nx = l.getX(); nz = l.getZ(); ng = g0; if (Double.isNaN(ng)) ng = l.getY(); }
        double y = l.getY() + v[1]; if (v[1] <= 0 && y <= ng) { y = ng; v[1] = 0; on = true; } else { v[1] = (v[1] - .08) * .98; on = false; } if (y < ng && v[1] > 0 && step) { nx = l.getX(); nz = l.getZ(); }
        v[0] *= on ? .55 : .91; v[2] *= on ? .55 : .91; if (y > l.getY() - .7 && ng < l.getY() && ng >= l.getY() - .6 && on) y = ng;
        Location t = new Location(w, nx, y, nz, yaw, pitch); m.teleport(t); m.setBodyYaw(yaw); return on;
    }
    void glideTick(String id, double[] g) { Mannequin m = act.get(id); if (m == null) { glide.remove(id); return; } Location l = m.getLocation(); double dx = g[0] - l.getX(), dz = g[1] - l.getZ(), q = Math.hypot(dx, dz); if (q < g[2]) { glide.remove(id); return; } move(m, dx / q * g[2], dz / q * g[2], g[3] > 0, (float) Math.toDegrees(Math.atan2(-dx, dz)), 0); }
    class Fight { final Mannequin a, b; final Vector c; final double r; int t, ca = 6, cb = 14; double sa = 1, sb = -1; Fight(Mannequin a, Mannequin b, Vector c, double r) { this.a = a; this.b = b; this.c = c; this.r = r; }
        void tick() { t++; Location la = a.getLocation(), lb = b.getLocation(); shm.putDouble(24, (la.getX() + lb.getX()) / 2); shm.putDouble(32, (la.getY() + lb.getY()) / 2); shm.putDouble(40, (la.getZ() + lb.getZ()) / 2); if (R.nextInt(26) == 0) sa = -sa; if (R.nextInt(22) == 0) sb = -sb; ca = one(a, b, sa, ca, 11); cb = one(b, a, sb, cb, 13); }
        int one(Mannequin m, Mannequin o, double side, int cd, int max) {
            Location l = m.getLocation(), q = o.getLocation(); double dx = q.getX() - l.getX(), dz = q.getZ() - l.getZ(), d = Math.max(.01, Math.hypot(dx, dz)); dx /= d; dz /= d;
            double f = d > 3.1 ? .27 : d < 2.0 ? -.14 : .10, s = d < 6 ? .13 * side : .03 * side, vx = dx * f - dz * s, vz = dz * f + dx * s; double ox = c.getX() - l.getX(), oz = c.getZ() - l.getZ(), od = Math.hypot(ox, oz); if (od > r) { vx += ox / od * .15; vz += oz / od * .15; }
            boolean jump = d > 7 || d < 3.4 && cd == 5; float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) Math.toDegrees(-Math.atan2(q.getY() - l.getY(), d)) + 4; move(m, vx, vz, jump, yaw, pitch);
            if (--cd <= 0 && d < 3.3) { m.swingMainHand(); double[] v = vy.computeIfAbsent(o, k -> new double[3]); v[0] = dx * .38; v[2] = dz * .38; v[1] = .33; o.playHurtAnimation(0); Location h = q.clone().add(0, 1.1, 0); boolean crit = vy.get(m)[1] < 0; h.getWorld().spawnParticle(crit ? Particle.CRIT : Particle.ENCHANTED_HIT, h, 14, .25, .4, .25, .35); if (R.nextInt(3) == 0) h.getWorld().spawnParticle(Particle.SWEEP_ATTACK, l.clone().add(dx * 1.4, 1.1, dz * 1.4), 1); h.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, h, 3, .2, .3, .2, .1); cd = max + R.nextInt(5); }
            return cd; } }
    class Snow { final List<Object[]> l = new ArrayList<>(); final World w; double r = -1, sp, cx, cz; int i; Snow(World w, String f) { this.w = w; try { for (String t : Files.readAllLines(Path.of(f))) { String[] p = t.split(" ", 5); if (!p[0].equals("b")) continue; Block b = w.getBlockAt(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])); l.add(new Object[]{b, Bukkit.createBlockData(p[4]), b.getBlockData(), 0d}); } } catch (IOException e) { throw new RuntimeException(e); } }
        void set(double r, boolean on) { for (Object[] o : l) ((Block) o[0]).setBlockData((BlockData) o[on ? 2 : 1], false); }
        void go(double cx, double cz, double sp) { this.cx = cx; this.cz = cz; this.sp = sp; r = 0; i = 0; for (Object[] o : l) { Block b = (Block) o[0]; o[3] = Math.hypot(b.getX() - cx, b.getZ() - cz) + (((b.getX() * 73856093 ^ b.getZ() * 19349663) >>> 5) % 100) / 100.0 * 9 + (b.getY() - w.getSpawnLocation().getY()) * -.05; } l.sort(java.util.Comparator.comparingDouble(o -> (double) o[3])); }
        void tick() { if (r < 0) return; r += sp; int k = 0; while (i < l.size() && (double) l.get(i)[3] < r) { Object[] o = l.get(i++); Block b = (Block) o[0]; b.setBlockData((BlockData) o[2], false); if (++k % 9 == 0) w.spawnParticle(Particle.SNOWFLAKE, b.getX() + .5, b.getY() + .4, b.getZ() + .5, 2, .4, .3, .4, .03); } if (i >= l.size()) r = -1; } }
    // the dungeon and duel guards must not touch the actors
    @EventHandler(priority = EventPriority.MONITOR) public void sp(CreatureSpawnEvent e) { if (e.getEntity() instanceof Mannequin) e.setCancelled(false); }
}
