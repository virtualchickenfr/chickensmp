package net.chickensmp.nick;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Name tag above the head for nicked players: TAB's tag is hidden and a text display
 * that follows the player shows rank prefix + nickname (+ health line).
 */
final class NameTag implements Listener {
    private final NickPlugin pl;
    private final Map<UUID, TextDisplay> tags = new HashMap<>();
    private final Map<UUID, String> lastText = new HashMap<>();
    private BukkitTask follow, refresh, textTask;
    private final boolean papi;

    NameTag(NickPlugin pl) {
        this.pl = pl;
        this.papi = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    boolean enabled() { return pl.getConfig().getBoolean("nametag.enabled", true); }

    void start() {
        try {
            if (Bukkit.getPluginManager().getPlugin("packetevents") != null) packets = new PassengerPackets(this);
        } catch (Throwable t) { pl.getLogger().warning("PacketEvents hook failed, tags follow by teleport: " + t); packets = null; }
        follow = Bukkit.getScheduler().runTaskTimer(pl, this::followAll, 1L, 1L);
        refresh = Bukkit.getScheduler().runTaskTimer(pl, this::refreshAll, 20L, 10L);
        textTask = Bukkit.getScheduler().runTaskTimer(pl, this::textAll, 21L,
                Math.max(1, pl.getConfig().getLong("nametag.text-ticks", 2)));
    }

    void stop() {
        if (follow != null) follow.cancel();
        if (refresh != null) refresh.cancel();
        if (textTask != null) textTask.cancel();
        if (packets != null) packets.close();
        for (UUID u : tags.keySet().toArray(new UUID[0])) remove(u, true);
    }

    /** Called whenever a nick changes or a player joins. */
    void update(Player p) {
        Nick n = pl.get(p.getUniqueId());
        boolean want = enabled() && n != null && n.plain != null;
        if (!want) { remove(p.getUniqueId(), true); return; }
        tab(p, true);
        refresh(p);
    }

    /**
     * The display is NOT a real passenger (a player with passengers can't be teleported by plugins:
     * /spawn, /back, /home ...). On the server it is only moved next to the player so it stays tracked;
     * viewers get a set-passengers packet (PacketEvents) so their client glues it to the head.
     */
    private long tick;

    private void followAll() {
        tick++;
        for (Map.Entry<UUID, TextDisplay> e : tags.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            TextDisplay d = e.getValue();
            if (p == null || !d.isValid() || d.getWorld() != p.getWorld()) continue;
            if (d.getVehicle() != null) d.leaveVehicle();
            Location l = p.getLocation().add(0, p.getHeight() + (packets == null ? offset() : 0), 0);
            l.setYaw(0); l.setPitch(0);
            if (d.getLocation().distanceSquared(l) > 0.0001) d.teleport(l);
            if (packets != null && tick % 5 == 0) packets.send(p, d);
        }
    }

    private PassengerPackets packets;

    TextDisplay tagOf(UUID u) { return tags.get(u); }

    private final java.util.Set<Integer> tagIds = java.util.concurrent.ConcurrentHashMap.newKeySet();
    boolean isTagId(int id) { return tagIds.contains(id); }

    private double offset() { return pl.getConfig().getDouble("nametag.offset", 0.25); }

    private void refreshAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Nick n = pl.get(p.getUniqueId());
            if (enabled() && n != null && n.plain != null) refresh(p);
            else if (tags.containsKey(p.getUniqueId())) remove(p.getUniqueId(), true);
        }
    }

    /** Only the text (animated below-name line), every few ticks. */
    private void textAll() {
        for (Map.Entry<UUID, TextDisplay> e : tags.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            TextDisplay d = e.getValue();
            if (p == null || !d.isValid()) continue;
            String text = text(p);
            if (!text.equals(lastText.get(e.getKey()))) {
                d.text(NickPlugin.LEGACY.deserialize(text));
                lastText.put(e.getKey(), text);
            }
        }
    }

    private void refresh(Player p) {
        Nick n = pl.get(p.getUniqueId());
        if (n == null || n.plain == null) return;
        boolean hidden = p.isDead() || p.getGameMode() == GameMode.SPECTATOR
                || p.hasPotionEffect(PotionEffectType.INVISIBILITY);
        TextDisplay d = tags.get(p.getUniqueId());
        if (hidden) { if (d != null) remove(p.getUniqueId(), false); return; }
        if (d == null || !d.isValid() || d.getWorld() != p.getWorld()) {
            if (d != null) { tagIds.remove(d.getEntityId()); d.remove(); }
            d = spawn(p);
            tagIds.add(d.getEntityId());
            tags.put(p.getUniqueId(), d);
            lastText.remove(p.getUniqueId());
        }
        String text = text(p);
        if (!text.equals(lastText.get(p.getUniqueId()))) {
            d.text(NickPlugin.LEGACY.deserialize(text));
            lastText.put(p.getUniqueId(), text);
        }
        boolean sneak = p.isSneaking();
        d.setSeeThrough(!sneak);
        d.setTextOpacity(sneak ? (byte) 0x60 : (byte) -1);
        // who may see it: everyone who can see the player, never the player himself
        for (Player v : Bukkit.getOnlinePlayers()) {
            boolean see = v != p && v.getWorld() == p.getWorld() && v.canSee(p);
            if (see) v.showEntity(pl, d); else v.hideEntity(pl, d);
        }
    }

    private String text(Player p) {
        String line = pl.getConfig().getString("nametag.format", "%luckperms_prefix%{nick}%economy_tag%");
        String second = pl.getConfig().getString("nametag.second-line", "%tab_placeholder_animation:below_wechsel%");
        String fallback = pl.getConfig().getString("nametag.second-line-fallback", "&#FC0000❤ &#FC0000%player_health_rounded%");
        String s = line.replace("{nick}", pl.legacyName(p));
        if (papi) s = PlaceholderAPI.setPlaceholders(p, s);
        String b = second == null ? "" : second;
        if (papi && !b.isBlank()) b = PlaceholderAPI.setPlaceholders(p, b);
        if (b.isBlank() || b.contains("%")) b = papi ? PlaceholderAPI.setPlaceholders(p, fallback) : "";
        if (!b.isBlank()) s = s + "\n" + b;
        return s.replace('§', '&');
    }

    private TextDisplay spawn(Player p) {
        Location l = p.getLocation().add(0, p.getHeight() + (packets == null ? offset() : 0), 0);
        l.setYaw(0); l.setPitch(0);
        return p.getWorld().spawn(l, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(org.bukkit.Color.fromARGB(0x40, 0, 0, 0));
            d.setTeleportDuration(packets == null ? 1 : 0);
            d.setViewRange(0.5f);
            d.setTransformation(new Transformation(new Vector3f(0f, packets == null ? 0f : (float) offset(), 0f), new AxisAngle4f(),
                    new Vector3f(1f, 1f, 1f), new AxisAngle4f()));
            d.text(Component.text(p.getName()));
            d.setVisibleByDefault(false);
            d.addScoreboardTag("chickennick_tag");
        });
    }

    private void remove(UUID u, boolean showTab) {
        TextDisplay d = tags.remove(u);
        lastText.remove(u);
        if (d != null) { tagIds.remove(d.getEntityId()); d.remove(); }
        if (showTab) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) tab(p, false);
        }
    }

    // ---------- events ----------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (e.getPlayer().isOnline()) update(e.getPlayer()); }, 20L);
        // new viewer: hide tags he must not see (spawned invisible by default, shown per viewer in refresh)
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { remove(e.getPlayer().getUniqueId(), false); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent e) {
        Player p = e.getPlayer();
        if (!tags.containsKey(p.getUniqueId())) return;
        Bukkit.getScheduler().runTask(pl, () -> { if (p.isOnline()) { remove(p.getUniqueId(), false); refresh(p); } });
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(pl, () -> { if (p.isOnline()) refresh(p); }, 2L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent e) {
        TextDisplay d = tags.get(e.getPlayer().getUniqueId());
        if (d == null) return;
        d.setSeeThrough(!e.isSneaking());
        d.setTextOpacity(e.isSneaking() ? (byte) 0x60 : (byte) -1);
    }

    // ---------- TAB name tag (reflection, TAB is optional) ----------

    private void tab(Player p, boolean hide) {
        try {
            Class<?> api = Class.forName("me.neznamy.tab.api.TabAPI");
            Object inst = api.getMethod("getInstance").invoke(null);
            Object tp = api.getMethod("getPlayer", UUID.class).invoke(inst, p.getUniqueId());
            Object mgr = api.getMethod("getNameTagManager").invoke(inst);
            if (tp == null || mgr == null) return;
            Class<?> tpc = Class.forName("me.neznamy.tab.api.TabPlayer");
            Method m = Class.forName("me.neznamy.tab.api.nametag.NameTagManager").getMethod(hide ? "hideNameTag" : "showNameTag", tpc);
            m.invoke(mgr, tp);
        } catch (ClassNotFoundException ignored) {
        } catch (Exception ex) {
            pl.getLogger().warning("TAB name tag " + (hide ? "hide" : "show") + " failed: " + ex);
        }
    }
}
