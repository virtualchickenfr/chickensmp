package net.chickensmp.dungeons;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.datacomponent.item.UseCooldown;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The 13 custom items of the boss chests (3D models: server-config/pack/relics, item model chickensmp:relic/&lt;id&gt;). */
@SuppressWarnings("UnstableApiUsage")
enum Relic {
    EMBERREAPER("Emberreaper", Rarity.LEGENDARY, "molten", Material.NETHERITE_SWORD, 9, 1.4, 9, "Throw",
        "Throw the scythe. It burns everyone it", "cuts, explodes at the farthest point", "and flies back to you."),
    WARDENBREAKER("Wardenbreaker", Rarity.EPIC, "molten", Material.NETHERITE_AXE, 10, 1.0, 11, "Slam",
        "Slam the ground. The shock wave", "throws everyone near you into the air."),
    CINDER_FANG("Cinder Fang", Rarity.RARE, "molten", Material.NETHERITE_SWORD, 6, 2.2, 6, "Dash",
        "Dash forward in flames and burn everyone", "in your way. Ends with an explosion."),
    WARDEN_HORNS("Warden's Horns", Rarity.EPIC, "molten", Material.NETHERITE_HELMET, 0, 0, 60, null,
        "Fire and lava can't hurt you.", "Below 4 hearts you get Strength", "and Resistance for 6 seconds."),
    WINTERPIERCER("Winterpiercer", Rarity.LEGENDARY, "frost", Material.NETHERITE_SWORD, 9, 1.4, 9, "Throw",
        "Throw the spear. It freezes the target,", "bursts into ice and flies back to you."),
    ICEBREAKER("Icebreaker", Rarity.EPIC, "frost", Material.NETHERITE_AXE, 10, 1.0, 9, "Split the ground",
        "A line of ice spikes breaks out of the", "ground and bursts open at its end."),
    BLIZZARD_STAFF("Blizzard Staff", Rarity.RARE, "frost", Material.NETHERITE_SWORD, 6, 1.6, 6, "Cast",
        "Fire 7 ice shards that", "find their target on their own."),
    FROSTFANG_CROWN("Frostfang's Crown", Rarity.EPIC, "frost", Material.NETHERITE_HELMET, 0, 0, 60, null,
        "You can't freeze.", "Below 4 hearts an ice shield protects", "you and slows everyone around you."),
    VOIDREAPER("Voidreaper", Rarity.LEGENDARY, "void", Material.NETHERITE_SWORD, 9, 1.4, 11, "Throw",
        "Throw the scythe. Right-click again", "while it flies to teleport to it", "with a shock wave."),
    RIFTBLADE("Riftblade", Rarity.EPIC, "void", Material.NETHERITE_SWORD, 8, 1.6, 8, "Blink",
        "Blink 9 blocks forward and cut", "everyone on the way twice."),
    SINGULARITY("Singularity", Rarity.RARE, "void", Material.NETHERITE_SWORD, 6, 1.6, 16, "Cast",
        "Throw a black hole that pulls enemies", "in and collapses after 3 seconds."),
    VOIDSTRING("Voidstring", Rarity.EPIC, "void", Material.BOW, 0, 0, 12, null,
        "Fully drawn shots fly straight and hit", "harder. Sneak while shooting to call",
        "down a rain of stars."),
    TRINITY("Trinity", Rarity.MYTHIC, "any", Material.NETHERITE_SWORD, 10, 1.5, 6, "Unleash",
        "Every use is another element:", "fire wave, ice wave, void wave.");

    enum Rarity {
        RARE("Rare", "&#00A4FC", 0x00A4FC), EPIC("Epic", "&#A303F9", 0xA303F9), LEGENDARY("Legendary", "&#FCE300", 0xFCE300), MYTHIC("Mythic", "&#FC0000", 0xFC0000);

        final String title, col;
        final Color rgb;

        Rarity(String title, String col, int rgb) {
            this.title = title;
            this.col = col;
            this.rgb = Color.fromRGB(rgb);
        }
    }

    static final NamespacedKey KEY = new NamespacedKey("chickensmpdungeons", "relic");
    static final NamespacedKey THROWN = new NamespacedKey("chickensmpdungeons", "relic_thrown");

    final String title, theme, verb;
    final String[] text;
    final Rarity rarity;
    final Material base;
    final double damage, speed;
    final int cooldown;

    Relic(String title, Rarity rarity, String theme, Material base, double damage, double speed, int cooldown, String verb, String... text) {
        this.title = title;
        this.rarity = rarity;
        this.theme = theme;
        this.base = base;
        this.damage = damage;
        this.speed = speed;
        this.cooldown = cooldown;
        this.verb = verb;
        this.text = text;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    String display() {
        return rarity.col + "&l" + title.toUpperCase(Locale.ROOT);
    }

    Key model() {
        return Key.key("chickensmp", "relic/" + id());
    }

    Key cooldownKey() {
        return Key.key("chickensmp", "relic_" + id());
    }

    boolean helmet() {
        return base == Material.NETHERITE_HELMET;
    }

    static Relic byId(String s) {
        if (s == null) return null;
        for (Relic r : values()) if (r.id().equalsIgnoreCase(s)) return r;
        return null;
    }

    static Relic of(ItemStack it) {
        if (it == null || it.isEmpty() || !it.getPersistentDataContainer().has(KEY, PersistentDataType.STRING)) return null;
        return byId(it.getPersistentDataContainer().get(KEY, PersistentDataType.STRING));
    }

    /** An item that only shows the model (for displays). */
    static ItemStack modelItem(String model) {
        ItemStack it = new ItemStack(Material.STICK);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key("chickensmp", "relic/" + model));
        return it;
    }

    ItemStack item(Relics rs) {
        ItemStack it = new ItemStack(base);
        it.editPersistentDataContainer(c -> c.set(KEY, PersistentDataType.STRING, id()));
        it.setData(DataComponentTypes.ITEM_MODEL, model());
        it.setData(DataComponentTypes.ITEM_NAME, Txt.c(display()));
        it.setData(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(1).cooldownGroup(cooldownKey()).build());
        if (helmet()) {
            // no asset id: the 3D model itself is drawn on the head; armour values like a netherite helmet
            it.setData(DataComponentTypes.EQUIPPABLE, Equippable.equippable(EquipmentSlot.HEAD)
                .equipSound(Key.key("minecraft", "item.armor.equip_netherite")).swappable(true).build());
        } else if (base != Material.BOW) {
            it.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, attributes(rs));
        }
        it.setData(DataComponentTypes.LORE, ItemLore.lore(lore(rs)));
        it.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().build());
        enchant(it, rs);
        return it;
    }

    /** Every useful enchantment at its highest level. No Fire Aspect on ice weapons: fire takes the freezing away. */
    Map<Enchantment, Integer> enchantments() {
        Map<Enchantment, Integer> m = new LinkedHashMap<>();
        if (helmet()) {
            m.put(Enchantment.PROTECTION, 4);
            // the other protections stack on top (owner: "smite and so on")
            m.put(Enchantment.FIRE_PROTECTION, 4);
            m.put(Enchantment.BLAST_PROTECTION, 4);
            m.put(Enchantment.PROJECTILE_PROTECTION, 4);
            m.put(Enchantment.RESPIRATION, 3);
            m.put(Enchantment.AQUA_AFFINITY, 1);
        } else if (base == Material.BOW) {
            m.put(Enchantment.POWER, 5);
            m.put(Enchantment.FLAME, 1);
            m.put(Enchantment.INFINITY, 1);
            // Smite / Bane also count for arrows from this bow (owner: "smite on all relics, the bow too")
            m.put(Enchantment.SMITE, 8);
            m.put(Enchantment.BANE_OF_ARTHROPODS, 5);
        } else {
            m.put(Enchantment.SHARPNESS, 5);
            // normally only one of these three, relics get all of them (owner: "smite and so on");
            // Smite VIII = +20 against undead instead of +12.5 (owner: "make smite 50 % better")
            m.put(Enchantment.SMITE, 8);
            m.put(Enchantment.BANE_OF_ARTHROPODS, 5);
            if (base == Material.NETHERITE_AXE) {
                m.put(Enchantment.EFFICIENCY, 5);
                m.put(Enchantment.FORTUNE, 3);
            } else {
                if (!theme.equals("frost")) m.put(Enchantment.FIRE_ASPECT, 2);
                m.put(Enchantment.LOOTING, 3);
                m.put(Enchantment.SWEEPING_EDGE, 3);
            }
        }
        m.put(Enchantment.UNBREAKING, 3);
        m.put(Enchantment.MENDING, 1);
        return m;
    }

    /** Adds what is missing, never lowers a level a player has put on it. */
    private void enchant(ItemStack it, Relics rs) {
        if (!rs.enchanted) return;
        enchantments().forEach((e, l) -> {
            if (it.getEnchantmentLevel(e) < l) it.addUnsafeEnchantment(e, l);
        });
        // the shimmer would cover the textures of the 3D models
        if (!Boolean.FALSE.equals(it.getData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE))) it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
    }

    private ItemAttributeModifiers attributes(Relics rs) {
        return ItemAttributeModifiers.itemAttributes()
            .addModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(NamespacedKey.minecraft("base_attack_damage"), damage * rs.meleeMult - 1, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND))
            .addModifier(Attribute.ATTACK_SPEED, new AttributeModifier(NamespacedKey.minecraft("base_attack_speed"), speed - 4, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)).build();
    }

    /** Relics that players already own get the current damage and enchantments too. */
    void refresh(ItemStack it, Relics rs) {
        enchant(it, rs);
        relore(it, rs);
        if (helmet() || base == Material.BOW) return;
        ItemAttributeModifiers m = it.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (m != null) for (ItemAttributeModifiers.Entry e : m.modifiers())
            if (e.attribute() == Attribute.ATTACK_DAMAGE && Math.abs(e.modifier().getAmount() - (damage * rs.meleeMult - 1)) < 0.01) return;
        it.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, attributes(rs));
    }

    /** The description changes with updates. Only our own lines at the top are replaced, signatures (/sign) below stay. */
    private void relore(ItemStack it, Relics rs) {
        ItemLore old = it.getData(DataComponentTypes.LORE);
        if (old == null || old.lines().isEmpty() || !Txt.plain(old.lines().get(0)).equals(rarity.title + " relic")) return;
        List<Component> now = lore(rs), have = old.lines();
        int end = -1;
        for (int i = 0; i < have.size() && end < 0; i++) {
            String t = Txt.plain(have.get(i));
            if (verb == null ? t.startsWith("Source: ") : t.contains("RIGHT-CLICK")) end = i;
        }
        if (end < 0) return;
        boolean same = end + 1 == now.size();
        for (int i = 0; same && i <= end; i++) same = Txt.plain(have.get(i)).equals(Txt.plain(now.get(i)));
        if (same) return;
        now.addAll(have.subList(end + 1, have.size()));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(now));
    }

    List<Component> lore(Relics rs) {
        String c = rarity.col;
        List<Component> l = new ArrayList<>();
        l.add(Txt.c("&7" + rarity.title + " relic"));
        l.add(Component.empty());
        l.add(Txt.c(c + "Information"));
        for (String s : text) l.add(Txt.c("&f" + s));
        l.add(Component.empty());
        l.add(Txt.c("&fCooldown: " + Txt.YELLOW + rs.cooldown(this) + "s"));
        l.add(Txt.c("&fSource: " + source()));
        if (verb != null) {
            l.add(Component.empty());
            l.add(Txt.c(c + "▶ " + c + "&l&nRIGHT-CLICK&r " + c + "to " + verb));
        }
        return l;
    }

    String source() {
        return switch (theme) {
            case "molten" -> "&#F97603The Hollow Depths";
            case "frost" -> "&#00A4FCFrostfang Caverns";
            case "void" -> "&#A303F9The Void Rift";
            default -> Txt.YELLOW + "Every dungeon";
        };
    }
}
