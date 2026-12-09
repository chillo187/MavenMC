package net.mavenmc.accessories;

import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * The accessories and their bonuses while worn (spec section 4, approved by the owner 2026-12-06). Bonuses are
 * vanilla attributes, so tooltips, commands and other mods understand them. Percentages are
 * {@link Operation#ADD_MULTIPLIED_BASE} (shown as "+10 %" in the tooltip). Some pieces have special
 * {@link Ability abilities} instead of or besides bonuses (2026-12-08). Order = creative tab order.
 */
public enum Accessory {
    // Rings (gold band + gem)
    DIAMOND_RING("diamond_ring", AccessoryKind.RING, add("attack_damage", 1.0)),
    // Stamina bonuses use True Combat attributes, optional (owner decision 2026-12-07).
    EMERALD_RING("emerald_ring", AccessoryKind.RING, add("luck", 1.0), add("true_combat:max_stamina", 10.0)),
    AMETHYST_RING("amethyst_ring", AccessoryKind.RING, percent("block_break_speed", 0.10)),
    REDSTONE_RING("redstone_ring", AccessoryKind.RING, percent("attack_speed", 0.10)),
    LAPIS_RING("lapis_ring", AccessoryKind.RING, add("block_interaction_range", 0.5)),

    // Necklaces (chain + pendant)
    PANIC_NECKLACE("panic_necklace", AccessoryKind.NECKLACE, List.of(Ability.PANIC)),
    IRON_SHIELD_NECKLACE("iron_shield_necklace", AccessoryKind.NECKLACE, add("armor", 1.0)),
    /** +50 % air time: oxygen bonus 0.5 (Respiration I is 1.0 = twice the air) plus a third of Depth Strider I. */
    PRISMARINE_NECKLACE("prismarine_necklace", AccessoryKind.NECKLACE, add("oxygen_bonus", 0.5),
            add("water_movement_efficiency", 0.33)),
    BLAZE_NECKLACE("blaze_necklace", AccessoryKind.NECKLACE, percent("burning_time", -0.30)),
    NETHERITE_NECKLACE("netherite_necklace", AccessoryKind.NECKLACE, add("knockback_resistance", 0.10)),
    /** Idea from Artifacts' Charm of Shrinking (owner decision Q18): the wearer is a quarter smaller. */
    SHRINKING_CHARM("shrinking_charm", AccessoryKind.NECKLACE, percent("scale", -0.25)),

    // Head pieces
    GOLDEN_CIRCLET("golden_circlet", AccessoryKind.HEAD_PIECE, add("luck", 1.0)),
    DIAMOND_CROWN("diamond_crown", AccessoryKind.HEAD_PIECE, add("armor_toughness", 1.0)),
    ANGLERS_HAT("anglers_hat", AccessoryKind.HEAD_PIECE, List.of(Ability.FISHING)),

    // Glasses
    DIVING_GOGGLES("diving_goggles", AccessoryKind.GLASSES, List.of(Ability.WATER_BREATHING), percent("submerged_mining_speed", 1.0)),
    MINERS_GOGGLES("miners_goggles", AccessoryKind.GLASSES, List.of(Ability.NIGHT_VISION), percent("block_break_speed", 0.10)),
    COPPER_MONOCLE("copper_monocle", AccessoryKind.GLASSES, add("entity_interaction_range", 0.5)),

    // Belts
    /** Step height 0.6 + 0.4 = walk up full blocks without jumping. */
    LEATHER_BELT("leather_belt", AccessoryKind.BELT, add("step_height", 0.4)),
    RABBIT_HIDE_BELT("rabbit_hide_belt", AccessoryKind.BELT, percent("jump_strength", 0.10)),
    GOLDEN_BELT("golden_belt", AccessoryKind.BELT, percent("movement_speed", 0.05)),
    IRON_BELT("iron_belt", AccessoryKind.BELT, add("armor", 1.0)),

    // Gloves (one slot for the pair)
    LEATHER_GLOVES("leather_gloves", AccessoryKind.GLOVES, percent("attack_speed", 0.05)),
    IRON_GAUNTLETS("iron_gauntlets", AccessoryKind.GLOVES, add("attack_knockback", 0.5)),
    DIGGING_CLAWS("digging_claws", AccessoryKind.GLOVES, List.of(Ability.DIGGING), percent("block_break_speed", 0.30)),

    // Shoes (feet slot, ideas from Artifacts, owner decisions Q17/Q18)
    RABBIT_FOOT_SHOES("rabbit_foot_shoes", AccessoryKind.SHOES, List.of(Ability.DOUBLE_JUMP), percent("jump_strength", 0.10),
            percent("fall_damage_multiplier", -0.20)),
    FLIPPERS("flippers", AccessoryKind.SHOES, add("water_movement_efficiency", 0.5)),
    RUNNING_SHOES("running_shoes", AccessoryKind.SHOES, percent("movement_speed", 0.05), add("step_height", 0.4),
            add("true_combat:stamina_regen", 0.15)),
    STEADFAST_SPIKES("steadfast_spikes", AccessoryKind.SHOES, add("knockback_resistance", 0.20),
            add("explosion_knockback_resistance", 0.20)),
    // ---- S2 (owner decision 2026-12-08): Artifacts pieces with special abilities ----
    NOVELTY_DRINKING_HAT("novelty_drinking_hat", AccessoryKind.HEAD_PIECE, List.of(Ability.EATING_SPEED, Ability.DRINKING_SPEED)),
    PLASTIC_DRINKING_HAT("plastic_drinking_hat", AccessoryKind.HEAD_PIECE, List.of(Ability.EATING_SPEED, Ability.DRINKING_SPEED)),
    COWBOY_HAT("cowboy_hat", AccessoryKind.HEAD_PIECE, List.of(Ability.MOUNT_SPEED)),
    THORN_PENDANT("thorn_pendant", AccessoryKind.NECKLACE, List.of(Ability.THORNS)),
    CHARM_OF_SINKING("charm_of_sinking", AccessoryKind.NECKLACE, List.of(Ability.SINKING),
            add("water_movement_efficiency", 1.0), add("submerged_mining_speed", 0.8), add("oxygen_bonus", 1.5)),
    OBSIDIAN_SKULL("obsidian_skull", AccessoryKind.BELT, List.of(Ability.FIRE_RESISTANCE_AFTER_BURN)),
    ANTIDOTE_VESSEL("antidote_vessel", AccessoryKind.BELT, List.of(Ability.CURE_EFFECTS)),
    UNIVERSAL_ATTRACTOR("universal_attractor", AccessoryKind.BELT, List.of(Ability.MAGNETISM)),
    FIRE_GAUNTLET("fire_gauntlet", AccessoryKind.GLOVES, List.of(Ability.FIRE_ATTACK)),
    GOLDEN_HOOK("golden_hook", AccessoryKind.GLOVES, List.of(Ability.EXPERIENCE)),
    PICKAXE_HEATER("pickaxe_heater", AccessoryKind.GLOVES, List.of(Ability.AUTO_SMELT)),
    WITHERED_BRACELET("withered_bracelet", AccessoryKind.GLOVES, List.of(Ability.WITHER_ATTACK)),
    KITTY_SLIPPERS("kitty_slippers", AccessoryKind.SHOES, List.of(Ability.CREEPER_REPELLENT, Ability.PHANTOM_REPELLENT)),
    ROOTED_BOOTS("rooted_boots", AccessoryKind.SHOES, List.of(Ability.HUNGER_ON_GRASS)),
    STRIDER_SHOES("strider_shoes", AccessoryKind.SHOES, List.of(Ability.LAVA_WALKING, Ability.HOT_FLOOR_IMMUNITY)),
    // S5 (owner decision 2026-12-09): Artifacts effects; fangs and clover necklace are the owner's new looks
    VAMPIRE_FANGS("vampire_fangs", AccessoryKind.HEAD_PIECE, List.of(Ability.VAMPIRISM)),
    LUCKY_CHARM("lucky_charm", AccessoryKind.NECKLACE, List.of(Ability.FORTUNE)),
    /** Artifacts crystal heart (+10 max health), worn as a necklace by owner decision. */
    CRYSTAL_HEART("crystal_heart", AccessoryKind.NECKLACE, add("max_health", 10.0)),
    SNOWSHOES("snowshoes", AccessoryKind.SHOES, List.of(Ability.POWDER_SNOW_WALKING, Ability.SNOW_SPEED));

    /** Mirrors the vanilla attribute modifier operations, so this table stays testable without Minecraft. */
    public enum Operation {
        ADD_VALUE, ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL
    }

    /** One bonus: a vanilla attribute id path (namespace {@code minecraft}), amount and operation. */
    /**
     * @param attribute vanilla attribute path ({@code "luck"}) or a full id of another mod's attribute
     *                  ({@code "true_combat:max_stamina"}); the latter is optional and only applies when that mod is
     *                  installed
     */
    public record Bonus(String attribute, double amount, Operation operation) {
        public Identifier attributeId() {
            return attribute.contains(":") ? Identifier.parse(attribute) : Identifier.withDefaultNamespace(attribute);
        }

        /** Whether the attribute belongs to another mod (True Combat) and may be missing. */
        public boolean optional() {
            return !attributeId().getNamespace().equals(Identifier.DEFAULT_NAMESPACE);
        }
    }


    private final String itemId;
    private final AccessoryKind kind;
    private final List<Bonus> bonuses;
    private final List<Ability> abilities;

    Accessory(String itemId, AccessoryKind kind, Bonus... bonuses) {
        this(itemId, kind, List.of(), bonuses);
    }

    Accessory(String itemId, AccessoryKind kind, List<Ability> abilities, Bonus... bonuses) {
        this.itemId = itemId;
        this.kind = kind;
        this.bonuses = List.of(bonuses);
        this.abilities = abilities;
    }

    private static Bonus add(String attribute, double amount) {
        return new Bonus(attribute, amount, Operation.ADD_VALUE);
    }

    private static Bonus percent(String attribute, double amount) {
        return new Bonus(attribute, amount, Operation.ADD_MULTIPLIED_BASE);
    }

    /** Item id path in the {@code true_accessories} namespace. */
    public String itemId() {
        return itemId;
    }

    public AccessoryKind kind() {
        return kind;
    }

    public List<Bonus> bonuses() {
        return bonuses;
    }

    /** Special abilities (owner decision 2026-12-08), empty for pure attribute pieces. */
    public List<Ability> abilities() {
        return abilities;
    }
}
