package net.chickensmp.stocks;

import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Live price at spawn: a turning chicken egg, the price, the players and a small chart. Never saved with the world. */
final class Hologram {
    private static final String BARS = "▁▂▃▄▅▆▇█", TAG = "chickenstocks_holo";
    private final StocksPlugin pl;
    private TextDisplay text;
    private ItemDisplay item;
    private float spin;
    private Component last;

    Hologram(StocksPlugin pl) { this.pl = pl; }

    private Location at() {
        var c = pl.getConfig();
        World w = c.getBoolean("hologram.enabled") ? Bukkit.getWorld(c.getString("hologram.world", "")) : null;
        return w == null ? null : new Location(w, c.getDouble("hologram.x"), c.getDouble("hologram.y"), c.getDouble("hologram.z"));
    }

    void remove() {
        if (text != null) text.remove();
        if (item != null) item.remove();
        text = null;
        item = null;
    }

    /** Every second. */
    void tick(boolean moved) {
        Location at = at();
        if (at == null || !at.isChunkLoaded()) {
            remove();
            return;
        }
        if (text == null || !text.isValid() || item == null || !item.isValid() || text.getWorld() != at.getWorld() || text.getLocation().distanceSquared(at) > 0.01) spawn(at);
        Component c = render();
        if (!c.equals(last)) text.text(last = c);
        spin += (float) (Math.PI / 2);
        turn(moved ? 1.25f : 0.95f, moved ? 4 : 20);
        if (moved) Bukkit.getScheduler().runTaskLater(pl, () -> { if (item != null && item.isValid()) turn(0.95f, 14); }, 5L);
    }

    private void turn(float scale, int ticks) {
        item.setInterpolationDelay(0);
        item.setInterpolationDuration(ticks);
        item.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(spin), new Vector3f(scale), new Quaternionf()));
    }

    private void spawn(Location at) {
        remove();
        for (Entity e : at.getWorld().getNearbyEntities(at, 4, 6, 4)) if (e.getScoreboardTags().contains(TAG)) e.remove();
        last = null;
        text = at.getWorld().spawn(at, TextDisplay.class, d -> {
            base(d);
            d.setBillboard(Display.Billboard.VERTICAL);
            d.setLineWidth(240);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(150, 12, 14, 20));
        });
        item = at.getWorld().spawn(at.clone().add(0, 2.75, 0), ItemDisplay.class, d -> {
            base(d);
            d.setItemStack(new ItemStack(Material.CHICKEN_SPAWN_EGG));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        });
    }

    private static void base(Display d) {
        d.setPersistent(false);
        d.addScoreboardTag(TAG);
        d.setViewRange(0.6f);
        d.setBrightness(new Display.Brightness(15, 15));
    }

    private Component render() {
        Market m = pl.market;
        List<Double> b = m.bars(16, 1);
        double top = b.stream().mapToDouble(d -> d).max().orElse(1);
        StringBuilder chart = new StringBuilder();
        for (int i = 0; i < b.size(); i++) {
            chart.append(i > 0 && b.get(i) < b.get(i - 1) * 0.9995 ? Text.RED : Text.GREEN);
            chart.append(BARS.charAt((int) Math.max(0, Math.min(7, Math.round(b.get(i) / top * 7)))));
        }
        int n = m.players();
        return Text.color(" " + Text.BLUE + "&lCHICKENSMP STOCK \n&7ꜱʜᴀʀᴇ ᴘʀɪᴄᴇ\n\n&f&l$" + Text.money(m.price()) + "\n" + Text.YELLOW + n + " &f" + (n == 1 ? "player" : "players") + " online\n")
            .append(Text.color(chart.toString()).font(Key.key("uniform"))) // all bars have the same width there
            .append(Text.color("\n\n" + (m.opensIn() > 0 ? "&7The market opens in &f" + Math.max(1, (m.opensIn() + 59_999) / 60_000) + " min" : Text.BLUE + "&l▶ &#00A4FC&n&l/stocks&r " + Text.BLUE + "&l◀")));
    }
}
