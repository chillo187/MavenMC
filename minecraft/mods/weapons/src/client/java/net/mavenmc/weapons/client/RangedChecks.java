package net.mavenmc.weapons.client;

import net.mavenmc.weapons.TieredBowItem;
import net.mavenmc.weapons.TieredCrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Vanilla's client code asks {@code stack.is(Items.BOW)} / {@code stack.is(Items.CROSSBOW)} for the zoom, the arm
 * poses and the first-person hands. These checks make our bows and crossbows answer like the vanilla ones.
 */
public final class RangedChecks {
    private RangedChecks() {
    }

    /** True if {@code stack} is one of our bows/longbows and {@code item} is the vanilla bow (same for crossbows). */
    public static boolean actsAs(ItemStack stack, Object item) {
        if (item == Items.BOW) {
            return stack.getItem() instanceof TieredBowItem;
        }
        if (item == Items.CROSSBOW) {
            return stack.getItem() instanceof TieredCrossbowItem;
        }
        return false;
    }
}
