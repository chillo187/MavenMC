package net.mavenmc.essentials.inventory;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * Server side of the inventory actions. Every move is a normal menu click, so the rules of the menu (locked slots,
 * refused items, menus of other mods) always apply and items can be neither duplicated nor lost; only the final state
 * is sent to the client.
 */
public final class InventoryActions {
    private InventoryActions() {
    }

    public static void perform(ServerPlayer player, InventoryActionPayload payload) {
        InventoryAction[] actions = InventoryAction.values();
        AbstractContainerMenu menu = player.containerMenu;
        if (payload.actionIndex() < 0 || payload.actionIndex() >= actions.length || player.isSpectator()
                || menu.containerId != payload.containerId() || !menu.stillValid(player)) {
            return;
        }
        InventoryAction action = actions[payload.actionIndex()];
        if (action == InventoryAction.SORT) {
            sort(player, menu, payload);
        } else if (!payload.playerSide()) {
            List<Integer> sources = MenuSlots.transferSources(menu, player, false, false, action == InventoryAction.TRANSFER_MATCHING);
            new TakeOut(menu, player, sources, MenuSlots.player(menu, player, false),
                    (slot, button, input) -> menu.clicked(slot, button, input, player)).run(Integer.MAX_VALUE);
        } else {
            for (int slot : MenuSlots.transferSources(menu, player, true, payload.includeHotbar(),
                    action == InventoryAction.TRANSFER_MATCHING)) {
                menu.clicked(slot, AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE, player);
            }
        }
        menu.broadcastChanges();
    }

    private static void sort(ServerPlayer player, AbstractContainerMenu menu, InventoryActionPayload payload) {
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        List<Slot> slots = payload.playerSide()
                ? MenuSlots.player(menu, player, payload.includeHotbar()) : MenuSlots.container(menu, player);
        new MenuSorter(menu, slots, payload.order(),
                (slot, button, input) -> menu.clicked(slot, button, input, player)).run(Integer.MAX_VALUE);
    }
}
