package dev.killeffects;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Material;

/** Kill effects v5: sprites (font chickensmp:kfx) and 3D props of our resource pack + the victim's real skin. */
final class Effects5 {
    private Effects5() {}

    private static final Map<String, KillEffect> ALL = new LinkedHashMap<>();

    private static void add(String id, String name, Rarity r, String text, Material icon, Consumer<Fx> play) { ALL.put(id, new KillEffect(id, name, r, text, icon, play)); }

    static Map<String, KillEffect> all() {
        ALL.clear();
        Rarity c = Rarity.COMMON, u = Rarity.UNCOMMON;
        add("tombstone", "Tombstone", c, "The ground takes them, their grave rises.", Material.MOSSY_STONE_BRICKS, E1::tombstone);
        add("anvil", "Anvil Drop", c, "Look up. Too late.", Material.ANVIL, E1::anvil);
        add("bone_pile", "Bone Pile", c, "They rattle apart into a pile of bones.", Material.BONE, E1::bonePile);
        add("confetti_pop", "Party Popper", c, "Loaded into a giant party popper.", Material.FIREWORK_STAR, E1::partyPopper);
        add("rubber_duck", "Rubber Duck", c, "Flattened by a very big duck.", Material.YELLOW_DYE, E1::rubberDuck);
        add("flushed", "Flushed", c, "Down the drain.", Material.WATER_BUCKET, E1::toilet);
        add("cream_pie", "Cream Pie", c, "Right in the face.", Material.PUMPKIN_PIE, E1::pie);
        add("coffin", "Coffin", c, "Lid on, nails in, goodbye.", Material.DARK_OAK_PLANKS, E1::coffin);
        add("gift", "Surprise Box", c, "Guess who jumps out of the box.", Material.CHEST, E1::gift);
        add("ice_cube", "Frozen", u, "Frozen solid, then shattered.", Material.PACKED_ICE, E1::frozen);
        add("tnt", "TNT", u, "Four blocks. One long flight.", Material.TNT, E1::tnt);
        add("ground_slam", "Ground Slam", u, "Lifted by the wind, slammed into the ground.", Material.MACE, E1::groundSlam);
        add("bear_trap", "Bear Trap", u, "Snap. And down they go.", Material.IRON_BARS, E1::bearTrap);
        add("cannon", "Cannonball", u, "Fired out of a cannon.", Material.FIRE_CHARGE, E1::cannon);
        add("arrow_rain", "Arrow Rain", u, "The sky goes dark with arrows.", Material.ARROW, E1::arrowRain);
        add("spider", "Spider's Dinner", u, "Wrapped in silk and carried off.", Material.COBWEB, E1::spider);
        add("bees", "Bee Swarm", u, "Seven angry bees take them away.", Material.HONEYCOMB, E1::bees);
        add("uppercut", "Uppercut", u, "A giant boxing glove from below.", Material.RED_WOOL, E1::uppercut);
        add("bubble", "Bubble", u, "Floats away. Pop.", Material.GLASS, E1::bubble);
        Rarity r = Rarity.RARE, e = Rarity.EPIC;
        add("rocket", "Rocket Launch", r, "Three, two, one. Lift off.", Material.FIREWORK_ROCKET, E2::rocket);
        add("vortex", "Vortex", r, "Spun into a hole in the ground.", Material.ENDER_EYE, E2::vortex);
        add("balloon", "Balloon Head", r, "Their head blows up like a balloon.", Material.PLAYER_HEAD, E2::balloon);
        add("train", "Express Train", r, "Do not stand on the tracks.", Material.RAIL, E2::train);
        add("piano", "Falling Piano", r, "One last concert.", Material.NOTE_BLOCK, E2::piano);
        add("ufo", "Abducted", r, "They wanted to believe.", Material.SLIME_BALL, E2::ufo);
        add("shark", "Shark Attack", r, "Something circles in the water.", Material.PRISMARINE_SHARD, E2::shark);
        add("infinite_fall", "Endless Fall", r, "Two portals, one long way down.", Material.ENDER_PEARL, E2::infiniteFall);
        add("snow_globe", "Snow Globe", r, "Shaken, not stirred.", Material.SNOWBALL, E2::snowGlobe);
        add("blade_dance", "Blade Dance", r, "Eight swords, eight cuts.", Material.IRON_SWORD, E2::bladeDance);
        add("explode", "Overload", e, "Charged up until they burst.", Material.TNT_MINECART, E2::explode);
        add("thunder_strike", "Smite", e, "A storm just for them.", Material.LIGHTNING_ROD, E2::smite);
        add("phantom", "Phantom Grab", e, "A giant phantom takes them away.", Material.PHANTOM_MEMBRANE, E2::phantom);
        add("kraken", "Kraken", e, "Five arms from the deep.", Material.NAUTILUS_SHELL, E2::kraken);
        add("reaper", "Grim Reaper", e, "He came for their soul.", Material.NETHERITE_HOE, E2::reaper);
        add("orbital_laser", "Orbital Laser", e, "Target locked.", Material.SPYGLASS, E2::orbitalLaser);
        add("fire_tornado", "Fire Tornado", e, "Caught in a storm of flames.", Material.BLAZE_POWDER, E2::fireTornado);
        add("crystal_prison", "Crystal Prison", e, "Locked in crystal, then shattered.", Material.AMETHYST_CLUSTER, E2::crystalPrison);
        add("hell_chains", "Chains of Hell", e, "Dragged down below.", Material.IRON_CHAIN, E2::hellChains);
        Rarity l = Rarity.LEGENDARY, m = Rarity.MYTHIC;
        add("ez", "EZ", e, "Way too easy.", Material.NAME_TAG, E4::ez);
        add("meteor", "Meteor", l, "A burning rock out of the sky.", Material.MAGMA_BLOCK, E3::meteor);
        add("dragon_breath", "Dragon Breath", l, "The dragon looks through a rift.", Material.DRAGON_BREATH, E3::dragonBreath);
        add("ascension", "Ascension", l, "Wings, a halo and a way up.", Material.TOTEM_OF_UNDYING, E3::ascension);
        add("shattered", "Shattered", l, "Reality cracks, they break.", Material.LIGHT_BLUE_STAINED_GLASS, E3::shattered);
        add("phoenix", "Phoenix", l, "Burns them and rises from the ashes.", Material.FIRE_CHARGE, E3::phoenix);
        add("sword_rain", "Heaven's Blades", l, "Six swords from six seals.", Material.GOLDEN_SWORD, E3::swordRain);
        add("titan_fist", "Titan Fist", l, "Three blows from another world.", Material.STONE, E3::titanFist);
        add("black_hole_x", "Black Hole", m, "Nothing gets away from it.", Material.BLACK_CONCRETE, E3::blackHole);
        add("judgement", "Judgement", m, "Three seals break, the mace falls.", Material.MACE, E3::judgement);
        add("chicken_god", "Chicken God", m, "It lands, it lays, they hatch.", Material.EGG, E3::chickenGod);
        add("time_stop", "Time Stop", m, "Sixteen blades wait for the clock.", Material.CLOCK, E3::timeStop);
        add("supernova", "Supernova", m, "They become a star. Then it dies.", Material.NETHER_STAR, E3::supernova);
        add("banned", "Banned", m, "The Banhammer comes down.", Material.BARRIER, E4::banned);
        return new LinkedHashMap<>(ALL);
    }

    /** Effects that never drop from crates and only show up for players who own them (given with /ke give). */
    static final java.util.Set<String> EXCLUSIVE = java.util.Set.of("banned");

    /** Every removed effect id -> the effect a player gets instead (same rarity). */
    static final Map<String, String> MIGRATE = Map.ofEntries(
            // common
            Map.entry("coffin", "tombstone"), Map.entry("nap_time", "tombstone"), Map.entry("quicksand", "tombstone"),
            Map.entry("cake", "confetti_pop"), Map.entry("gift", "confetti_pop"), Map.entry("gg", "confetti_pop"), Map.entry("bouncy", "confetti_pop"),
            Map.entry("spin_out", "anvil"), Map.entry("shrink_ray", "anvil"), Map.entry("float_away", "anvil"), Map.entry("dizzy", "anvil"), Map.entry("crouch_spam", "anvil"),
            // uncommon
            Map.entry("freeze_frame", "ice_cube"), Map.entry("bubble", "ice_cube"), Map.entry("rain_cloud", "ice_cube"),
            Map.entry("slime_bounce", "ground_slam"), Map.entry("giant", "ground_slam"), Map.entry("spotlight", "ground_slam"), Map.entry("rewind", "ground_slam"),
            Map.entry("pumpkin", "tnt"), Map.entry("caged", "tnt"), Map.entry("laser", "tnt"), Map.entry("glitch", "tnt"),
            // rare
            Map.entry("coconut", "balloon"), Map.entry("gift_wrapped", "balloon"), Map.entry("popcorn", "balloon"), Map.entry("trophy", "balloon"),
            Map.entry("slot_machine", "rocket"), Map.entry("rocket_ride", "rocket"), Map.entry("dance_floor", "rocket"),
            Map.entry("teleported", "vortex"), Map.entry("washing_machine", "vortex"), Map.entry("magnet", "vortex"), Map.entry("portal", "vortex"),
            // epic
            Map.entry("tick_tock", "explode"), Map.entry("pinata", "explode"), Map.entry("big_slap", "explode"),
            Map.entry("awoooga", "phantom"), Map.entry("i_love_you", "phantom"), Map.entry("piano", "phantom"), Map.entry("ufo", "phantom"), Map.entry("hologram", "phantom"),
            Map.entry("heart_attack", "thunder_strike"), Map.entry("statue", "thunder_strike"), Map.entry("gold_statue", "thunder_strike"), Map.entry("star_shower", "thunder_strike"), Map.entry("knockout", "thunder_strike"),
            // legendary
            Map.entry("royal_crown", "ascension"), Map.entry("money_rain", "ascension"), Map.entry("gladiator", "ascension"),
            Map.entry("volcano", "meteor"), Map.entry("bike", "meteor"), Map.entry("zero_gravity", "meteor"),
            Map.entry("tornado", "dragon_breath"), Map.entry("blender", "shattered"),
            // mythic
            Map.entry("helicopter", "judgement"), Map.entry("dismantle", "judgement"), Map.entry("time_stop", "black_hole_x"),
            Map.entry("prism", "black_hole_x"), Map.entry("clone_army", "chicken_god"), Map.entry("nova", "chicken_god"));

    /** Version 1 ids -> version 2 ids (followed further by MIGRATE). */
    static final Map<String, String> LEGACY = Map.ofEntries(
            Map.entry("blood_splash", "tombstone"), Map.entry("poof", "gift"), Map.entry("last_love", "cake"),
            Map.entry("smoke_ring", "anvil"), Map.entry("funeral_march", "coffin"), Map.entry("confetti", "cake"),
            Map.entry("glimmer", "gift"),
            Map.entry("flame_spiral", "tnt"), Map.entry("soul_release", "pumpkin"), Map.entry("frostbite", "ice_cube"),
            Map.entry("thunderstrike", "tnt"), Map.entry("slime_splat", "slime_bounce"), Map.entry("sakura", "slime_bounce"),
            Map.entry("rest_in_peace", "pumpkin"),
            Map.entry("shockwave", "rocket"), Map.entry("void_vortex", "balloon"), Map.entry("arcane_circle", "coconut"),
            Map.entry("jackpot", "slot_machine"), Map.entry("death_mark", "balloon"), Map.entry("bubble_burst", "balloon"),
            Map.entry("dragons_wrath", "ez"), Map.entry("black_hole", "ufo"), Map.entry("ascension", "ufo"),
            Map.entry("meteor_strike", "explode"), Map.entry("chicken_storm", "piano"),
            Map.entry("royal_execution", "royal_crown"), Map.entry("phoenix", "meteor"),
            Map.entry("galaxy_collapse", "tornado"), Map.entry("wrath_of_zeus", "tornado"),
            Map.entry("the_reaper", "dismantle"), Map.entry("supernova", "helicopter"));
}
