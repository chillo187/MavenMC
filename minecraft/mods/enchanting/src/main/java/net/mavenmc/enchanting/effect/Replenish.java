package net.mavenmc.enchanting.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Replenish (spec 3.5 #10): breaking a ripe crop with a Replenish hoe plants it again, using one seed from the
 * player's inventory (the drops fall as usual). Unripe crops, or no seed in the inventory: nothing happens.
 */
public final class Replenish {
    private Replenish() {
    }

    /** Fabric block break event (after the crop was broken). */
    public static void afterBreak(Level level, Player player, BlockPos pos, BlockState broken) {
        if (level.isClientSide() || TrueEnchantments.level(player.getMainHandItem(), TrueEnchantments.REPLENISH) <= 0) {
            return;
        }
        BlockState planted = replantState(broken);
        if (planted == null || !level.getBlockState(pos).isAir() || !planted.canSurvive(level, pos)) {
            return;
        }
        if (player.hasInfiniteMaterials() || takeSeed(player, broken.getBlock().asItem())) {
            level.setBlockAndUpdate(pos, planted);
        }
    }

    /** The young crop to plant after this one was broken, or null when it was not a ripe crop. */
    public static BlockState replantState(BlockState broken) {
        if (broken.getBlock() instanceof CropBlock crop && crop.isMaxAge(broken)) {
            return crop.getStateForAge(0);
        }
        if (broken.getBlock() instanceof NetherWartBlock && broken.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE) {
            return broken.getBlock().defaultBlockState();
        }
        return null;
    }

    private static boolean takeSeed(Player player, Item seed) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(seed)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}
