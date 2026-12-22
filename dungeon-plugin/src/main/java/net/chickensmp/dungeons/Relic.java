package net.chickensmp.dungeons;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.datacomponent.item.UseCooldown;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** The 13 custom items of the boss chests (3D models: server-config/pack/relics, item model chickensmp:relic/&lt;id&gt;). */
@SuppressWarnings("UnstableApiUsage")
enum Relic {
    EMBERREAPER("Emberreaper", Rarity.LEGENDARY, "molten", Material.NETHERITE_SWORD, 9, 1.4, 12, "Throw",
        "Throw the scythe. It burns everyone", "it cuts and flies back to you."),
    WARDENBREAKER("Wardenbreaker", Rarity.EPIC, "molten", Material.NETHERITE_AXE, 10, 1.0, 14, "Slam",
        "Slam the ground. The shock wave", "throws everyone near you into the air."),
    CINDER_FANG("Cinder Fang", Rarity.RARE, "molten", Material.NETHERITE_SWORD, 6, 2.2, 8, "Dash",
        "Dash forward in flames and burn", "everyone in your way."),
    WARDEN_HORNS("Warden's Horns", Rarity.EPIC, "molten", Material.NETHERITE_HELMET, 0, 0, 60, null,
        "Fire and lava can't hurt you.", "Below 4 hearts you get Strength", "and Resistance for 6 seconds."),
    WINTERPIERCER("Winterpiercer", Rarity.LEGENDARY, "frost", Material.NETHERITE_SWORD, 9, 1.4, 12, "Throw",
        "Throw the spear. It freezes the target,", "bursts into ice and flies back to you."),
    ICEBREAKER("Icebreaker", Rarity.EPIC, "frost", Material.NETHERITE_AXE, 10, 1.0, 12, "Split the ground",
        "A line of ice spikes breaks out", "of the ground in front of you."),
    BLIZZARD_STAFF("Blizzard Staff", Rarity.RARE, "frost", Material.NETHERITE_SWORD, 6, 1.6, 8, "Cast",
        "Fire 5 ice shards that", "find their target on their own."),
    FROSTFANG_CROWN("Frostfang's Crown", Rarity.EPIC, "frost", Material.NETHERITE_HELMET, 0, 0, 60, null,
        "You can't freeze.", "Below 4 hearts an ice shield protects", "you and slows everyone around you."),
    VOIDREAPER("Voidreaper", Rarity.LEGENDARY, "void", Material.NETHERITE_SWORD, 9, 1.4, 14, "Throw",
        "Throw the scythe. Right-click again", "while it flies to teleport to it."),
    RIFTBLADE("Riftblade", Rarity.EPIC, "void", Material.NETHERITE_SWORD, 8, 1.6, 10, "Blink",
        "Blink 7 blocks forward and cut", "everyone on the way."),
    SINGULARITY("Singularity", Rarity.RARE, "void", Material.NETHERITE_SWORD, 6, 1.6, 20, "Cast",
        "Throw a black hole that pulls enemies", "in and collapses after 3 seconds."),
    VOIDSTRING("Voidstring", Rarity.EPIC, "void", Material.BOW, 0, 0, 16, null,
        "Fully drawn shots fly straight and hit", "harder. Sneak while shooting to call",
        "down a rain of stars."),
    TRINITY("Trinity", Rarity.MYTHIC, "any", Material.NETHERITE_SWORD, 10, 1.5, 7, "Unleash",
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
        return it;
    }

    private ItemAttributeModifiers attributes(Relics rs) {
        return ItemAttributeModifiers.itemAttributes()
            .addModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(NamespacedKey.minecraft("base_attack_damage"), damage * rs.meleeMult - 1, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND))
            .addModifier(Attribute.ATTACK_SPEED, new AttributeModifier(NamespacedKey.minecraft("base_attack_speed"), speed - 4, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)).build();
    }

    /** Relics that players already own get the current damage too. */
    void refresh(ItemStack it, Relics rs) {
        if (helmet() || base == Material.BOW) return;
        ItemAttributeModifiers m = it.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (m != null) for (ItemAttributeModifiers.Entry e : m.modifiers())
            if (e.attribute() == Attribute.ATTACK_DAMAGE && Math.abs(e.modifier().getAmount() - (damage * rs.meleeMult - 1)) < 0.01) return;
        it.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, attributes(rs));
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
