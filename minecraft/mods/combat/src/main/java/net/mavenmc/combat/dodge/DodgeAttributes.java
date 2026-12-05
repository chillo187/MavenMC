package net.mavenmc.combat.dodge;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;

/**
 * Bonus attributes of the dodge roll (spec D6–D8). The enchantments Multi-Dodge, Acrobat and Longfooted are
 * data-driven (JSON) and raise these with the vanilla {@code minecraft:attributes} effect, so armor or other mods
 * can change the values too. The base values come from the config; the attributes only hold the bonus.
 */
public final class DodgeAttributes {
    /** Extra rolls in a row (Multi-Dodge: +1 per level). */
    public static final Holder<Attribute> ROLL_CHARGES = register("roll_charges", 10);
    /** Extra recharge speed as a fraction (Acrobat: +0.1 = +10 % per level, chest and legs add up). */
    public static final Holder<Attribute> ROLL_RECHARGE = register("roll_recharge", 5);
    /** Extra roll distance in blocks (Longfooted: +1 per level). */
    public static final Holder<Attribute> ROLL_DISTANCE = register("roll_distance", 10);

    private static final Identifier PLAYER_TYPE = Identifier.withDefaultNamespace("player");

    private DodgeAttributes() {
    }

    private static Holder<Attribute> register(String name, double max) {
        Attribute attribute = new RangedAttribute("attribute.name." + CombatConfig.MOD_ID + "." + name, 0.0, 0.0, max)
                .setSyncable(true);
        return Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, name), attribute);
    }

    /** Registers the attributes and adds them to players. Call once from the mod initializer. */
    public static void initialize() {
        // Matched by registry id: in 26.3 the player entity type is no longer a constant on EntityType.
        FabricDefaultAttributeRegistry.MODIFY.register(context -> context.modify(DodgeAttributes::isPlayer, (type, builder) -> builder
                .add(ROLL_CHARGES)
                .add(ROLL_RECHARGE)
                .add(ROLL_DISTANCE)));
    }

    private static boolean isPlayer(EntityType<?> type) {
        return PLAYER_TYPE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    /** The bonus of a player (0 if the attribute is missing, e.g. another mod replaced the player attributes). */
    public static double bonus(Player player, Holder<Attribute> attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? 0.0 : instance.getValue();
    }
}
