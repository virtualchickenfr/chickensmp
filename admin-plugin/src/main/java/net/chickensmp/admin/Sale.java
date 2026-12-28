package net.chickensmp.admin;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Sells items like /sell: EconomyCore does it itself (same prices, sell multiplier counts), without it our own prices through Vault. */
final class Sale {
    record Result(double total, Set<Material> sold) {}

    private Sale() {}

    static Result sell(AdminPlugin plugin, Player p, Map<Material, Long> items) {
        Plugin ec = Bukkit.getPluginManager().getPlugin("EconomyCore");
        if (ec != null && ec.isEnabled()) {
            Object bridge = null;
            try {
                bridge = Bukkit.getServicesManager().load(Class.forName("de.economysmp.core.api.SpawnerEconomyBridge", true, ec.getClass().getClassLoader()));
            } catch (ClassNotFoundException | LinkageError ignored) { }
            if (bridge != null) {
                Map<String, Long> named = new HashMap<>();
                items.forEach((m, n) -> named.put(m.name(), n));
                try {
                    Class<?> api = Class.forName("de.economysmp.core.api.SpawnerEconomyBridge", true, ec.getClass().getClassLoader());
                    Object r = api.getMethod("sell", Player.class, Map.class).invoke(bridge, p, named);
                    Set<Material> sold = new HashSet<>();
                    for (Object o : (Set<?>) r.getClass().getMethod("getSoldMaterials").invoke(r)) {
                        Material m = Material.matchMaterial(String.valueOf(o));
                        if (m != null) sold.add(m);
                    }
                    return new Result((double) r.getClass().getMethod("getTotal").invoke(r), sold);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    plugin.getLogger().warning("Sell axe: EconomyCore could not sell: " + e);
                    return null; // it may have paid already, so never pay a second time
                }
            }
        }
        if (!Eco.available()) return null;
        double total = 0;
        Set<Material> sold = new HashSet<>();
        for (var e : items.entrySet()) {
            double price = plugin.spawners().price(e.getKey());
            if (price <= 0) continue;
            total += price * e.getValue();
            sold.add(e.getKey());
        }
        return sold.isEmpty() || !Eco.deposit(p, total) ? null : new Result(total, sold);
    }
}
