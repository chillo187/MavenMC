package net.mavenmc.combat.attack;

import java.util.Map;
import net.mavenmc.combat.weapon.WeaponType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Impact of the weapon a hit is dealt with: the reference values of the vanilla swords by material, the mace and the
 * trident; every other weapon uses its weapon type's impact (iron value). Knockback raises it by 12 % per level.
 */
public final class Impacts {
    private static final Map<Item, Float> VANILLA = Map.of(
            Items.WOODEN_SWORD, 0.5F, Items.STONE_SWORD, 0.7F, Items.IRON_SWORD, 0.9F, Items.GOLDEN_SWORD, 0.5F,
            Items.DIAMOND_SWORD, 1.1F, Items.NETHERITE_SWORD, 1.3F, Items.MACE, 3.5F, Items.TRIDENT, 1.3F);

    private Impacts() {
    }

    public static float of(ItemStack stack, WeaponType type, net.minecraft.core.RegistryAccess registries) {
        float impact = VANILLA.getOrDefault(stack.getItem(), type.impact().value());
        if (stack.isEmpty()) {
            return impact;
        }
        int knockback = registries.lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.KNOCKBACK)
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
        return impact * (1.0F + knockback * 0.12F);
    }
}
