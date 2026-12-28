package net.chickensmp.dungeons;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

/** Parsed config.yml. */
final class Cfg {
    record Diff(String id, String name, Material icon, double mobHealth, double mobDamage, double mobsPerPoint, String armor,
                double bossHealth, double bossDamage, int cooldownMin, int lootMin, int lootMax, List<String> rewards, List<String> rewardText,
                int lives, double eliteChance, int mobStrength) {}

    record MobSpec(EntityType type, String name, Color tint) {}

    record Region(String name, List<MobSpec> mobs) {}

    record Dungeon(String id, String name, Material icon, String boss, List<String> description, Map<String, Region> regions) {
        Region region(String key) {
            Region r = regions.get(key);
            if (r == null && key.matches("t\\d+")) r = regions.get("tunnels");
            return r;
        }
    }

    record LootEntry(Material mat, String ench, int level, int min, int max, int weight) {}

    int maxSlots, partyMax, countdown, timeLimitMin, lives, triggerRadius, gatePercent, glowPercent, endDelay;
    double mobHealthMult;
    int mobStrength;
    boolean mobsGlow;
    double bossHealthMult, bossDamageMult, eliteChance, eliteHealth;
    int eliteStrength;
    double partyScaling, partyMobCap;
    List<String> allowedCommands, blockedWorlds;
    final Map<String, Diff> diffs = new LinkedHashMap<>();
    final Map<String, Dungeon> dungeons = new LinkedHashMap<>();
    final Map<String, List<LootEntry>> loot = new LinkedHashMap<>();
    final List<String> warnings = new ArrayList<>();

    Cfg(FileConfiguration c) {
        Txt.prefix = c.getString("prefix", Txt.prefix);
        maxSlots = Math.max(1, Math.min(32, c.getInt("max-slots", 6)));
        partyMax = c.getInt("party-max", 0);
        if (partyMax <= 0 || partyMax >= 1000) partyMax = Integer.MAX_VALUE; // no limit
        partyMobCap = Math.max(1, c.getDouble("party-mob-cap", 4));
        partyScaling = c.getDouble("party-scaling", 0.5);
        countdown = Math.max(0, c.getInt("countdown-seconds", 5));
        timeLimitMin = Math.max(1, c.getInt("time-limit-minutes", 30));
        lives = Math.max(1, c.getInt("lives", 3));
        triggerRadius = Math.max(4, c.getInt("trigger-radius", 16));
        gatePercent = Math.max(0, Math.min(100, c.getInt("gate-open-percent", 85)));
        glowPercent = Math.max(0, Math.min(100, c.getInt("glow-percent", 70)));
        mobHealthMult = Math.max(0.1, c.getDouble("mobs.health-multiplier", 3.0));
        mobStrength = c.getInt("mobs.strength-level", 1);
        mobsGlow = c.getBoolean("mobs.always-glow", true);
        bossHealthMult = Math.max(0.1, c.getDouble("boss-strength.health-multiplier", 1.6));
        bossDamageMult = Math.max(0.1, c.getDouble("boss-strength.damage-multiplier", 1.3));
        eliteChance = Math.max(0, Math.min(1, c.getDouble("elites.chance", 0.2)));
        eliteHealth = Math.max(0.1, c.getDouble("elites.health-multiplier", 1.8));
        eliteStrength = c.getInt("elites.strength-level", 2);
        endDelay = Math.max(3, c.getInt("end-delay-seconds", 15));
        allowedCommands = lower(c.getStringList("allowed-commands"));
        blockedWorlds = c.getStringList("blocked-start-worlds");
        ConfigurationSection ds = c.getConfigurationSection("difficulties");
        if (ds != null) for (String k : ds.getKeys(false)) {
            ConfigurationSection s = ds.getConfigurationSection(k);
            List<Integer> rolls = s.getIntegerList("loot-rolls");
            diffs.put(k, new Diff(k, s.getString("name", k), mat(s.getString("icon"), Material.PAPER), s.getDouble("mob-health", 1), s.getDouble("mob-damage", 1),
                s.getDouble("mobs-per-point", 1), s.getString("mob-armor", "NONE").toUpperCase(Locale.ROOT), s.getDouble("boss-health", 500), s.getDouble("boss-damage", 1),
                s.getInt("cooldown-minutes", 10), rolls.size() > 0 ? rolls.get(0) : 3, rolls.size() > 1 ? rolls.get(1) : 5,
                s.getStringList("rewards"), s.getStringList("reward-text"),
                Math.max(1, s.getInt("lives", lives)), Math.max(0, Math.min(1, s.getDouble("elite-chance", eliteChance))), s.getInt("strength-level", mobStrength)));
        }
        // from easy to nightmare, no matter where the entries stand in the file; own ones come after them
        Map<String, Diff> sorted = new LinkedHashMap<>();
        for (String id : List.of("easy", "normal", "hard", "nightmare")) if (diffs.containsKey(id)) sorted.put(id, diffs.get(id));
        sorted.putAll(diffs);
        diffs.clear();
        diffs.putAll(sorted);
        ConfigurationSection dn = c.getConfigurationSection("dungeons");
        if (dn != null) for (String k : dn.getKeys(false)) {
            ConfigurationSection s = dn.getConfigurationSection(k);
            Map<String, Region> regs = new LinkedHashMap<>();
            ConfigurationSection rs = s.getConfigurationSection("regions");
            if (rs != null) for (String r : rs.getKeys(false)) {
                List<MobSpec> mobs = new ArrayList<>();
                for (String spec : rs.getStringList(r + ".mobs")) {
                    String[] p = spec.split(":");
                    try {
                        EntityType t = EntityType.valueOf(p[0].trim().toUpperCase(Locale.ROOT));
                        if (t.getEntityClass() == null || !org.bukkit.entity.Mob.class.isAssignableFrom(t.getEntityClass())) throw new IllegalArgumentException();
                        Color tint = p.length > 2 ? Color.fromRGB(Integer.parseInt(p[2].trim().replace("#", ""), 16)) : null;
                        mobs.add(new MobSpec(t, p.length > 1 ? p[1].trim() : t.name(), tint));
                    } catch (Exception e) {
                        warnings.add("Bad mob '" + spec + "' in " + k + "." + r);
                    }
                }
                regs.put(r, new Region(rs.getString(r + ".name", r), mobs));
            }
            dungeons.put(k, new Dungeon(k, s.getString("name", k), mat(s.getString("icon"), Material.STONE), s.getString("boss", "molten_warden"),
                s.getStringList("description"), regs));
        }
        // menu order = layout order (hollow, frost, void, then anything else)
        Map<String, Dungeon> ordered = new LinkedHashMap<>();
        for (String id : Dungeons.LAYOUTS) if (dungeons.containsKey(id)) ordered.put(id, dungeons.get(id));
        ordered.putAll(dungeons);
        dungeons.clear();
        dungeons.putAll(ordered);
        ConfigurationSection ls = c.getConfigurationSection("loot");
        if (ls != null) for (String k : ls.getKeys(false)) {
            List<LootEntry> list = new ArrayList<>();
            for (String line : ls.getStringList(k)) {
                try {
                    String[] p = line.trim().split("\\s+");
                    String[] m = p[0].split(":");
                    Material mt = Material.valueOf(m[0].toUpperCase(Locale.ROOT));
                    String[] r = p[1].split("-");
                    list.add(new LootEntry(mt, m.length > 1 ? m[1].toLowerCase(Locale.ROOT) : null, m.length > 2 ? Integer.parseInt(m[2]) : 1,
                        Integer.parseInt(r[0]), Integer.parseInt(r.length > 1 ? r[1] : r[0]), Integer.parseInt(p[2])));
                } catch (Exception e) {
                    warnings.add("Bad loot line '" + line + "'");
                }
            }
            loot.put(k, list);
        }
    }

    private static List<String> lower(List<String> l) {
        List<String> r = new ArrayList<>();
        for (String s : l) r.add(s.toLowerCase(Locale.ROOT));
        return r;
    }

    private static Material mat(String s, Material def) {
        if (s == null) return def;
        Material m = Material.matchMaterial(s);
        return m == null ? def : m;
    }

    ItemStack roll(String table, Random rnd) {
        List<LootEntry> l = loot.get(table);
        if (l == null || l.isEmpty()) return null;
        int sum = 0;
        for (LootEntry e : l) sum += Math.max(0, e.weight());
        if (sum <= 0) return null;
        int r = rnd.nextInt(sum);
        for (LootEntry e : l) {
            r -= Math.max(0, e.weight());
            if (r < 0) {
                ItemStack it = new ItemStack(e.mat(), e.min() + rnd.nextInt(Math.max(1, e.max() - e.min() + 1)));
                if (e.ench() != null) {
                    Enchantment en = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(e.ench()));
                    if (en != null) {
                        if (it.getItemMeta() instanceof EnchantmentStorageMeta sm) {
                            sm.addStoredEnchant(en, e.level(), true);
                            it.setItemMeta(sm);
                        } else it.addUnsafeEnchantment(en, e.level());
                    }
                }
                return it;
            }
        }
        return null;
    }

    /** "3/4", or just "3" without a party limit. */
    String partySize(int n) {
        return partyMax == Integer.MAX_VALUE ? String.valueOf(n) : n + "/" + partyMax;
    }
}
