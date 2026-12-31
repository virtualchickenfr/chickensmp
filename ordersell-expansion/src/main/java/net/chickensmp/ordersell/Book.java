package net.chickensmp.ordersell;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;

/** The open orders, read from the database of the Order plugin (read only, deliveries go through the plugin itself). */
final class Book {
    record Order(String id, UUID buyer, String name, Material item, int ordered, int delivered, double price) {
        int open() { return ordered - delivered; }
    }

    private static final Pattern AMOUNT = Pattern.compile("([\\d.,]+)([KMBT]?)/([\\d.,]+)([KMBT]?)(?!\\S)"), PRICE = Pattern.compile("\\$([\\d.,]+)([KMBT]?)(?!\\S)");

    private final File file;
    private final Map<String, Material> items = new HashMap<>();
    private Connection db;

    Book(File file) { this.file = file; }

    void close() {
        try { if (db != null) db.close(); } catch (SQLException ignored) { }
        db = null;
    }

    /** Orders for plain items that still want something, the best price first. */
    List<Order> open() throws SQLException {
        List<Order> out = new ArrayList<>();
        if (db == null) {
            if (!file.isFile()) return out;
            db = DriverManager.getConnection("jdbc:sqlite:" + file.getPath());
            try (Statement s = db.createStatement()) { s.execute("pragma busy_timeout=100"); s.execute("pragma query_only=1"); }
        }
        try (Statement s = db.createStatement(); ResultSet r = s.executeQuery("select id, buyer_uuid, buyer_name, item_data, amount_ordered, amount_delivered, price_per_item from orders"
                + " where cancelled = 0 and expired = 0 and amount_delivered < amount_ordered and expires_at > " + System.currentTimeMillis())) {
            while (r.next()) {
                String id = r.getString(1);
                String data = r.getString(4);
                Material m = items.computeIfAbsent(id, k -> item(data));
                if (m != Material.AIR) out.add(new Order(id, UUID.fromString(r.getString(2)), r.getString(3), m, r.getInt(5), r.getInt(6), r.getDouble(7)));
            }
        } catch (SQLException e) {
            close();
            throw e;
        }
        if (items.size() > 5000) items.clear();
        out.sort(Comparator.comparingDouble(Order::price).reversed());
        return out;
    }

    /** The material of a plain item; AIR for everything enchanted, named or filled. */
    private static Material item(String data) {
        try (BukkitObjectInputStream in = new BukkitObjectInputStream(new ByteArrayInputStream(Base64.getMimeDecoder().decode(data)))) {
            return in.readObject() instanceof ItemStack it && !it.hasItemMeta() ? it.getType() : Material.AIR;
        } catch (Exception | LinkageError e) {
            return Material.AIR;
        }
    }

    /** The slot of an order in the order menu, -1 = not on this page, -2 = can't be told apart from another order. */
    static int slot(Seller.Screen menu, Order want, List<Order> all) {
        int found = -1;
        for (int i = 0; i < menu.size(); i++) {
            ItemStack it = menu.at(i);
            if (it == null || it.getType() != want.item() || it.lore() == null) continue;
            String lore = "";
            for (Component c : it.lore()) lore += PlainTextComponentSerializer.plainText().serialize(c) + "\n";
            if (!shows(lore, want)) continue;
            for (Order o : all) if (!o.id().equals(want.id()) && o.item() == want.item() && shows(lore, o) && o.price() != want.price()) return -2;
            if (found >= 0) continue;
            found = i;
        }
        return found;
    }

    private static boolean shows(String lore, Order o) {
        if (!Pattern.compile("(?<!\\S)" + Pattern.quote(o.name()) + "(?!\\S)").matcher(lore).find()) return false;
        Matcher a = AMOUNT.matcher(lore), p = PRICE.matcher(lore);
        return a.find() && p.find() && near(a.group(3), a.group(4), o.ordered()) && near(p.group(1), p.group(2), o.price());
    }

    /** "2.5K" can be anything that is shown as 2.5K. */
    static boolean near(String num, String unit, double real) {
        String s = num.replace(",", "");
        double f = unit.isEmpty() ? 1 : Math.pow(1000, "KMBT".indexOf(unit) + 1);
        int dot = s.indexOf('.');
        double step = f * (dot < 0 ? 1 : Math.pow(10, dot + 1 - s.length()));
        return Math.abs(Double.parseDouble(s) * f - real) < step;
    }
}
