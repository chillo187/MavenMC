package net.mavenmc.enchanting.effect;

import java.util.Optional;
import net.mavenmc.enchanting.TrueEnchanting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The new enchantments of True Enchanting (spec 3.5). They are data files in
 * {@code data/true_enchanting/enchantment}; this class registers the few effect and condition types they use
 * and gives Java code their keys.
 */
public final class TrueEnchantments {
    public static final ResourceKey<Enchantment> BEHEADING = key("beheading");
    public static final ResourceKey<Enchantment> QUICKDRAW = key("quickdraw");

    private TrueEnchantments() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, TrueEnchanting.id("freeze"), Freeze.CODEC);
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, TrueEnchanting.id("health_below"), HealthBelow.CODEC);
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, TrueEnchanting.id("not_targeting_attacker"), NotTargetingAttacker.CODEC);
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, TrueEnchanting.id("attacker_distance"), AttackerDistance.CODEC);
    }

    /** The level of one of our enchantments on the item (0 when absent or not loaded). */
    public static int level(RegistryAccess registries, ResourceKey<Enchantment> key, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        Optional<? extends Holder<Enchantment>> holder = registries.lookupOrThrow(Registries.ENCHANTMENT).get(key);
        return holder.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
    }

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, TrueEnchanting.id(name));
    }
}
