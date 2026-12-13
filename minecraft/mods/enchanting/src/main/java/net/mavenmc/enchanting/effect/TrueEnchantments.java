package net.mavenmc.enchanting.effect;

import java.util.Optional;
import net.mavenmc.enchanting.TrueEnchanting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * The new enchantments of True Enchanting (spec 3.5). They are data files in
 * {@code data/true_enchanting/enchantment}; this class registers the few effect and condition types they use
 * and gives Java code their keys.
 */
public final class TrueEnchantments {
    public static final ResourceKey<Enchantment> BEHEADING = key("beheading");
    public static final ResourceKey<Enchantment> QUICKDRAW = key("quickdraw");
    public static final ResourceKey<Enchantment> REPLENISH = key("replenish");
    public static final ResourceKey<Enchantment> AUTO_SMELT = key("auto_smelt");
    public static final ResourceKey<Enchantment> VEIN_MINER = key("vein_miner");
    public static final ResourceKey<Enchantment> FEATHERSTEP = key("featherstep");
    public static final ResourceKey<Enchantment> SILK_STEP = key("silk_step");
    public static final ResourceKey<Enchantment> LAST_STAND = key("last_stand");
    public static final ResourceKey<Enchantment> SMARTSTOP = key("smartstop");
    public static final ResourceKey<Enchantment> GLIDER = key("glider");
    public static final ResourceKey<Enchantment> COUNTERGUARD = key("counterguard");
    public static final ResourceKey<Enchantment> IRREPARABILITY = key("irreparability_curse");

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

    /** The level of one of our enchantments on the item, without a registry lookup (0 when absent). */
    public static int level(ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        // Only the item's own enchantments: a book that stores one does not count.
        for (var entry : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (entry.getKey().is(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, TrueEnchanting.id(name));
    }
}
