package net.mavenmc.backpacks;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side effects of the Magnet and Tool belt augments (rework R3); both only work while the backpack is worn.
 * The Quiver augment gates the ammunition search in {@link BackpackInventory#findAmmo}.
 */
public final class BackpackAugmentEffects {
    /** Magnet range in blocks (owner decision 2026-12-08). */
    public static final double MAGNET_RANGE = 6.0;
    private static final double MAGNET_SPEED = 0.45;
    /** The magnet runs every second tick. */
    private static final int MAGNET_INTERVAL = 2;

    private BackpackAugmentEffects() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(BackpackAugmentEffects::tickMagnets);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (player instanceof ServerPlayer serverPlayer && !player.isSpectator()) {
                equipBestTool(serverPlayer, level.getBlockState(pos), pos);
            }
            return InteractionResult.PASS;
        });
    }

    private static void tickMagnets(MinecraftServer server) {
        if (server.getTickCount() % MAGNET_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            pullItems(player);
        }
    }

    /** Magnet: items within range fly to the player; the pickup then puts them into the backpack first. */
    public static int pullItems(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()
                || !BackpackAugment.active(BackSlot.worn(player), BackpackAugment.MAGNET)) {
            return 0;
        }
        Vec3 target = player.position().add(0, player.getBbHeight() * 0.5, 0);
        int pulled = 0;
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(MAGNET_RANGE), entity -> entity.isAlive() && !entity.hasPickUpDelay())) {
            Vec3 towards = target.subtract(item.position());
            double distance = towards.length();
            if (distance > MAGNET_RANGE || distance < 0.01) {
                continue;
            }
            item.setDeltaMovement(towards.scale(Math.min(MAGNET_SPEED, distance) / distance));
            item.hurtMarked = true;
            pulled++;
        }
        return pulled;
    }

    /**
     * Tool belt: when the player starts mining, the backpack tool that mines the block best moves into the hand and
     * the held item takes its place in the backpack. Returns true if a tool was swapped in.
     */
    public static boolean equipBestTool(ServerPlayer player, BlockState state, BlockPos pos) {
        ItemStack backpack = BackSlot.worn(player);
        if (!BackpackAugment.active(backpack, BackpackAugment.TOOL_BELT) || player.hasInfiniteMaterials()
                || state.isAir() || state.getDestroySpeed(player.level(), pos) <= 0) {
            return false;
        }
        Inventory inventory = player.getInventory();
        ItemStack held = inventory.getSelectedItem();
        if (!held.isEmpty() && !BackpackRules.mayStore(held)) {
            return false;
        }
        int unlocked = BackpackSlots.unlocked(backpack);
        NonNullList<ItemStack> items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
        backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        int best = -1;
        float bestScore = score(held, state);
        for (int i = 0; i < unlocked; i++) {
            ItemStack candidate = items.get(i);
            if (candidate.isEmpty()) {
                continue;
            }
            float score = score(candidate, state);
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        if (best == -1) {
            return false;
        }
        ItemStack tool = items.get(best);
        items.set(best, held);
        backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        inventory.setItem(inventory.getSelectedSlot(), tool);
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    /** How well a stack mines the block: tools that get drops first, then mining speed; 0 for non-tools. */
    static float score(ItemStack stack, BlockState state) {
        if (stack.isEmpty()) {
            return 0;
        }
        float speed = stack.getDestroySpeed(state);
        if (speed <= 1.0F) {
            return 0;
        }
        return (state.requiresCorrectToolForDrops() && stack.isCorrectToolForDrops(state) ? 1000.0F : 0.0F) + speed;
    }
}
