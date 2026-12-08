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
 * Bonus attribute of the dodge roll: its distance (the enchantment Longfooted raises it with the vanilla
 * {@code minecraft:attributes} effect, so armor or other mods can change it too). The base value comes from the
 * config; the attribute only holds the bonus. Rolls always cost the same stamina (owner decision 2026-12-08).
 */
public final class DodgeAttributes {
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
