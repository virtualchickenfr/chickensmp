package net.chickensmp.relicenchant;

import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Map;
import java.util.Set;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Taskable;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bridge until the next restart: enchants the dungeon relics like ChickenSMPDungeons 1.9.0 does (same list, same rules).
 * A PlaceholderAPI expansion, so it can be loaded without a restart. Does nothing once Dungeons 1.9.0 is running.
 * %chickenrelicenchant_done% = relics enchanted since it was loaded.
 */
@SuppressWarnings("UnstableApiUsage")
public final class ChickenRelicEnchant extends PlaceholderExpansion implements Listener, Taskable {
    private static final NamespacedKey RELIC = new NamespacedKey("chickensmpdungeons", "relic");
    private static final Set<String> FROST = Set.of("winterpiercer", "blizzard_staff");
    private static final Map<Enchantment, Integer>
        HELMET = Map.of(Enchantment.PROTECTION, 4, Enchantment.RESPIRATION, 3, Enchantment.AQUA_AFFINITY, 1, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1),
        BOW = Map.of(Enchantment.POWER, 5, Enchantment.FLAME, 1, Enchantment.INFINITY, 1, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1),
        AXE = Map.of(Enchantment.SHARPNESS, 5, Enchantment.EFFICIENCY, 5, Enchantment.FORTUNE, 3, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1),
        SWORD = Map.of(Enchantment.SHARPNESS, 5, Enchantment.LOOTING, 3, Enchantment.SWEEPING_EDGE, 3, Enchantment.UNBREAKING, 3, Enchantment.MENDING, 1);
    private BukkitTask task;
    private long done;

    @Override public String getIdentifier() { return "chickenrelicenchant"; }
    @Override public String getAuthor() { return "ChickenSMP"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String onRequest(OfflinePlayer p, String params) { return params.equals("done") ? String.valueOf(done) : null; }

    @Override
    public void start() {
        Plugin host = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (host == null || !old()) return;
        task = Bukkit.getScheduler().runTaskTimer(host, () -> {
            if (!old()) return;
            for (Player p : Bukkit.getOnlinePlayers()) for (ItemStack it : p.getInventory().getContents()) enchant(it);
        }, 40L, 20L);
    }

    @Override
    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    /** Only for Dungeons 1.8.x: 1.9.0 does it itself. */
    private static boolean old() {
        Plugin d = Bukkit.getPluginManager().getPlugin("ChickenSMPDungeons");
        return d != null && d.isEnabled() && d.getPluginMeta().getVersion().startsWith("1.8.");
    }

    private static String relic(ItemStack it) {
        return it == null || it.isEmpty() ? null : it.getPersistentDataContainer().get(RELIC, PersistentDataType.STRING);
    }

    private void enchant(ItemStack it) {
        String id = relic(it);
        if (id == null) return;
        boolean[] changed = {false};
        Map<Enchantment, Integer> want = it.getType() == Material.NETHERITE_HELMET ? HELMET : it.getType() == Material.BOW ? BOW : it.getType() == Material.NETHERITE_AXE ? AXE : it.getType() == Material.NETHERITE_SWORD ? SWORD : Map.of();
        want.forEach((e, l) -> changed[0] |= add(it, e, l));
        if (want == SWORD && !FROST.contains(id)) changed[0] |= add(it, Enchantment.FIRE_ASPECT, 2);
        if (!want.isEmpty() && !Boolean.FALSE.equals(it.getData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE))) it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
        if (changed[0]) done++;
    }

    private static boolean add(ItemStack it, Enchantment e, int level) {
        if (it.getEnchantmentLevel(e) >= level) return false;
        it.addUnsafeEnchantment(e, level);
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onGrindstone(PrepareGrindstoneEvent e) {
        for (ItemStack it : e.getInventory().getContents()) if (relic(it) != null) {
            e.setResult(null);
            return;
        }
    }
}
