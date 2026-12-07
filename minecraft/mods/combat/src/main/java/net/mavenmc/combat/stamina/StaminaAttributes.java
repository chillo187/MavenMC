package net.mavenmc.combat.stamina;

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
 * Bonus attributes of the stamina wheel, for jewellery, enchantments and other mods (by id, e.g. True Accessories).
 * The base comes from the config; the attributes only hold the bonus.
 */
public final class StaminaAttributes {
    /** Extra stamina points on top of the base (the wheel never exceeds {@link StaminaState#WHEEL}). */
    public static final Holder<Attribute> MAX_STAMINA = register("max_stamina", 100);
    /** Extra regeneration as a fraction (+0.1 = +10 %). */
    public static final Holder<Attribute> STAMINA_REGEN = register("stamina_regen", 5);

    private static final Identifier PLAYER_TYPE = Identifier.withDefaultNamespace("player");

    private StaminaAttributes() {
    }

    private static Holder<Attribute> register(String name, double max) {
        Attribute attribute = new RangedAttribute("attribute.name." + CombatConfig.MOD_ID + "." + name, 0.0, 0.0, max)
                .setSyncable(true);
        return Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, name), attribute);
    }

    /** Registers the attributes and adds them to players. Call once from the mod initializer. */
    public static void initialize() {
        FabricDefaultAttributeRegistry.MODIFY.register(context -> context.modify(
                type -> PLAYER_TYPE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                (type, builder) -> builder.add(MAX_STAMINA).add(STAMINA_REGEN)));
    }

    /** The bonus of a player (0 if the attribute is missing). */
    public static double bonus(Player player, Holder<Attribute> attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? 0.0 : instance.getValue();
    }

    /** The player's wheel: base plus bonus, at most a full wheel. */
    public static float max(Player player, CombatConfig config) {
        return Math.min(StaminaState.WHEEL, config.baseStamina() + (float) bonus(player, MAX_STAMINA));
    }

    /** The player's regeneration factor (1 = 5 points per second). */
    public static float regen(Player player, CombatConfig config) {
        return config.staminaRegen() / 100.0F * (1.0F + (float) bonus(player, STAMINA_REGEN));
    }
}
