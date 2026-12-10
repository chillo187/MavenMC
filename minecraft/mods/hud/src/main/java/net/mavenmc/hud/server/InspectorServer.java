package net.mavenmc.hud.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.hud.network.InspectContentsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Server part of the Inspector (package I3, like Jade's server side): answers content requests for the block
 * the player looks at. Checks like Jade: at most one request per 250 ms per player, the block must be loaded
 * and within the player's interaction range. Containers whose loot is not generated yet are not revealed.
 */
public final class InspectorServer {
    /** 5 ticks = 250 ms, Jade's request interval (max. 4 requests per second). */
    public static final int MIN_TICKS_BETWEEN_REQUESTS = 5;

    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private InspectorServer() {
    }

    public static void handleBlockRequest(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        long now = level.getGameTime();
        Long last = LAST_REQUEST.get(player.getUUID());
        if (last != null && now - last < MIN_TICKS_BETWEEN_REQUESTS && now >= last) {
            return;
        }
        LAST_REQUEST.put(player.getUUID(), now);
        if (!level.isLoaded(pos) || !player.isWithinBlockInteractionRange(pos, 1.0)) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof Container container)) {
            return;
        }
        List<ItemStack> items = List.of();
        boolean lootNotGenerated = container instanceof RandomizableContainer randomizable && randomizable.getLootTable() != null;
        if (!lootNotGenerated) {
            items = combine(container);
        }
        ServerPlayNetworking.send(player, new InspectContentsPayload(pos.immutable(), items));
    }

    /** Equal items (same item and components) combined, in slot order, at most {@code MAX_ITEMS} entries. */
    static List<ItemStack> combine(Container container) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack same = null;
            for (ItemStack existing : items) {
                if (ItemStack.isSameItemSameComponents(existing, stack)) {
                    same = existing;
                    break;
                }
            }
            if (same != null) {
                same.grow(stack.getCount());
            } else if (items.size() < InspectContentsPayload.MAX_ITEMS) {
                items.add(stack.copy());
            }
        }
        return items;
    }

    public static void forget(ServerPlayer player) {
        LAST_REQUEST.remove(player.getUUID());
    }
}
