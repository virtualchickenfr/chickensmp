package net.chickensmp.events;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Everything that moves in the event lobby: trophy, title with the current event, one big icon per game island, evening sky. */
@SuppressWarnings("UnstableApiUsage")
final class LobbyShow implements Listener {
    private record Icon(double x, double y, double z, Material item, String title, float scale) {}

    private static final List<Icon> ICONS = List.of(
        new Icon(-65.5, -31, 60.5, Material.NETHERITE_SWORD, Text.RED + "&lPVP", 5.5f),
        new Icon(-55.5, -23.5, 32.5, Material.DIAMOND_SHOVEL, Text.BLUE + "&lSPLEEF", 5f),
        new Icon(-37.5, -27.5, 14.5, Material.TNT, Text.ORANGE + "&lTNT RUN", 3.6f),
        new Icon(2.5, -18, 14.5, Material.GOLDEN_BOOTS, Text.GREEN + "&lPARKOUR", 5f),
        new Icon(20.5, -18.5, 32.5, Material.NETHER_STAR, Text.YELLOW + "&lPILLARS OF FORTUNE", 5f),
        new Icon(30.5, -23, 60.5, Material.IRON_SWORD, Text.PURPLE + "&lMURDER MYSTERY", 5f));

    private final EventsPlugin plugin;
    private final Map<ItemDisplay, Float> spinning = new LinkedHashMap<>();
    private final List<Entity> all = new ArrayList<>();
    private final Random rnd = new Random();
    private TextDisplay title;
    private String shown = "";
    private float spin;
    private int tick;

    LobbyShow(EventsPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 10L);
    }

    private boolean on() {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("event-lobby");
        return plugin.lobby.enabled() && (c == null || c.getBoolean("island-show", true)) && new java.io.File(plugin.getDataFolder(), "lobby-build-undo.gz").isFile();
    }

    private void tick() {
        World w = plugin.lobby.world();
        if (w == null || w.getPlayers().isEmpty() || !on()) {
            if (!all.isEmpty()) clear();
            return;
        }
        tick++;
        if (all.isEmpty() || title == null || !title.isValid()) spawn(w);
        String now = state();
        if (!now.equals(shown) && title != null) {
            shown = now;
            title.text(Text.c(Text.PURPLE + "&lEVENTS\n" + now));
        }
        if (tick % 2 == 0) {
            spin += (float) Math.toRadians(36);
            float bob = (float) Math.sin(tick * 0.12) * 0.12f;
            spinning.forEach((d, s) -> {
                if (!d.isValid()) return;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(20);
                d.setTransformation(tf(spin, bob * s, s));
            });
        }
        for (int i = 0; i < 6; i++) { // the sky portal breathes
            double a = rnd.nextDouble() * Math.PI * 2;
            w.spawnParticle(Particle.REVERSE_PORTAL, -17.5 + Math.cos(a) * 15.5, -24.5 + Math.sin(a) * 15.5, 3.5, 4, 0.4, 0.4, 0.6, 0.05);
        }
        w.spawnParticle(Particle.END_ROD, -17.5, -36, 87.5, 1, 0.7, 0.9, 0.7, 0.01);
    }

    private String state() {
        EventGame g = plugin.current;
        if (g == null) return "&fThe next event opens here";
        String n = Text.YELLOW + g.s.type.display;
        return switch (g.state) {
            case OPEN -> n + " &fstarts soon. " + Text.GREEN + "/event join";
            default -> n + " &fis running. " + Text.YELLOW + "/event spectate";
        };
    }

    private static Transformation tf(float a, float bob, float s) {
        return new Transformation(new Vector3f(0, bob, 0), new Quaternionf().rotateY(a), new Vector3f(s, s, s), new Quaternionf());
    }

    private <T extends Display> T own(T d) {
        d.setPersistent(false);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setViewRange(4f);
        all.add(d);
        return d;
    }

    private void spawn(World w) {
        clear();
        for (Entity e : w.getEntitiesByClass(TextDisplay.class)) if (e.getScoreboardTags().contains("eltitle")) e.remove(); // title of the old gate
        ItemStack cup = new ItemStack(Material.GOLD_BLOCK);
        cup.setData(DataComponentTypes.ITEM_MODEL, Key.key("chickensmp", "relic/event_trophy"));
        spinner(new Location(w, -17.5, -36.4, 87.5), cup, 1.9f);
        for (Icon i : ICONS) {
            spinner(new Location(w, i.x, i.y, i.z), new ItemStack(i.item), i.scale);
            text(new Location(w, i.x, i.y + i.scale * 0.62, i.z), i.title, 5f);
        }
        title = text(new Location(w, -17.5, -28.4, 81.5), Text.PURPLE + "&lEVENTS", 2.6f);
        shown = "";
    }

    private void spinner(Location l, ItemStack it, float s) {
        ItemDisplay d = own(l.getWorld().spawn(l, ItemDisplay.class, x -> {
            x.setItemStack(it);
            x.setTransformation(tf(spin, 0, s));
        }));
        spinning.put(d, s);
    }

    private TextDisplay text(Location l, String t, float s) {
        return own(l.getWorld().spawn(l, TextDisplay.class, x -> {
            x.text(Text.c(t));
            x.setBillboard(Display.Billboard.CENTER);
            x.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            x.setShadowed(true);
            x.setLineWidth(400);
            x.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
        }));
    }

    void clear() {
        for (Entity e : all) if (e.isValid()) e.remove();
        all.clear();
        spinning.clear();
        title = null;
        shown = "";
    }

    // ------------------------------------------------------------ evening sky (only in the lobby), the sky portal leads nowhere

    private void sky(Player p) {
        long t = plugin.getConfig().getLong("event-lobby.sky-time", 11900);
        if (plugin.lobby.in(p) && t >= 0 && on()) p.setPlayerTime(t, false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) {
        World w = plugin.lobby.world();
        if (w != null && e.getFrom().equals(w)) e.getPlayer().resetPlayerTime();
        sky(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        sky(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (plugin.lobby.in(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPortal(EntityPortalEvent e) {
        if (e.getFrom().getWorld().equals(plugin.lobby.world())) e.setCancelled(true);
    }
}
