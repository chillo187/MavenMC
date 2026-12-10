package net.mavenmc.essentials.inventory;

import java.util.List;
import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: do an {@link InventoryAction} in the open menu. The client only sends a wish; the server chooses
 * the slots and moves the items itself.
 *
 * @param containerId   the menu the player sees (ignored if another one is open by now)
 * @param actionIndex   ordinal of the {@link InventoryAction}
 * @param playerSide    act on the player inventory (sort) or move out of it (transfer); otherwise on the container
 * @param includeHotbar the hotbar belongs to the player inventory
 * @param order         sort only: menu slots in the order their items should have (unknown slots are ignored)
 */
public record InventoryActionPayload(int containerId, int actionIndex, boolean playerSide, boolean includeHotbar,
                                     List<Integer> order) implements CustomPacketPayload {
    /** Longest accepted order; menus with more slots sort the rest by their position. */
    public static final int MAX_ORDER = 512;

    public static final Type<InventoryActionPayload> TYPE = new Type<>(TrueEssentials.id("inventory_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InventoryActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, InventoryActionPayload::containerId,
            ByteBufCodecs.VAR_INT, InventoryActionPayload::actionIndex,
            ByteBufCodecs.BOOL, InventoryActionPayload::playerSide,
            ByteBufCodecs.BOOL, InventoryActionPayload::includeHotbar,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MAX_ORDER)), InventoryActionPayload::order,
            InventoryActionPayload::new);

    public InventoryActionPayload(int containerId, InventoryAction action, boolean playerSide, boolean includeHotbar,
                                  List<Integer> order) {
        this(containerId, action.ordinal(), playerSide, includeHotbar, order);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
