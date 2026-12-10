package net.mavenmc.essentials.client.inventory;

import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.InventorySettings;
import net.mavenmc.essentials.inventory.InventoryAction;
import net.mavenmc.essentials.inventory.InventoryActionPayload;
import net.mavenmc.essentials.inventory.MenuClicker;
import net.mavenmc.essentials.inventory.MenuSlots;
import net.mavenmc.essentials.inventory.MenuSorter;
import net.mavenmc.essentials.inventory.TakeOut;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * Starts inventory actions: as one request if the server has True Essentials, otherwise as normal clicks spread over
 * the game ticks. Closing the screen ends a running action; the server then puts an item on the cursor back.
 */
public final class ClickRunner {
    /** An action in progress; does some clicks and returns true when finished. */
    private interface Task {
        boolean run(int clicks);
    }

    private static Task task;
    private static int taskMenu;
    /** Test hook: work like on a server without True Essentials. */
    private static boolean ignoreServer;

    private ClickRunner() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(ClickRunner::tick);
    }

    public static boolean isRunning() {
        return task != null;
    }

    /** Only for the client game test. */
    public static void setIgnoreServer(boolean ignore) {
        ignoreServer = ignore;
    }

    /**
     * @param playerSide sort the player inventory or move out of it, otherwise the container
     * @return whether the action was started
     */
    static boolean start(InventoryAction action, boolean playerSide) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null || player.isSpectator() || isRunning()) {
            return false;
        }
        InventorySettings config = TrueEssentialsClient.CONFIG.get().inventory();
        // The creative inventory only exists on the client; the server works on the normal inventory menu behind it.
        boolean creativeScreen = minecraft.gui.screen() instanceof CreativeModeInventoryScreen;
        AbstractContainerMenu menu = creativeScreen ? player.inventoryMenu : player.containerMenu;
        if (action == InventoryAction.SORT && !player.containerMenu.getCarried().isEmpty()) {
            return false;
        }
        List<Slot> slots = List.of();
        List<Integer> order = List.of();
        if (action == InventoryAction.SORT) {
            slots = playerSide ? MenuSlots.player(menu, player, config.includeHotbar()) : MenuSlots.container(menu, player);
            order = ItemOrder.sorted(minecraft, slots, config.sortOrder());
        }
        if (!ignoreServer && ClientPlayNetworking.canSend(InventoryActionPayload.TYPE)) {
            ClientPlayNetworking.send(new InventoryActionPayload(menu.containerId, action, playerSide, config.includeHotbar(),
                    order.size() > InventoryActionPayload.MAX_ORDER ? order.subList(0, InventoryActionPayload.MAX_ORDER) : order));
            return true;
        }
        if (creativeScreen) {
            return false;
        }
        MenuClicker clicker = (slot, button, input) ->
                minecraft.gameMode.handleContainerInput(menu.containerId, slot, button, input, player);
        if (action == InventoryAction.SORT) {
            task = new MenuSorter(menu, slots, order, clicker)::run;
        } else {
            List<Integer> sources = MenuSlots.transferSources(menu, player, playerSide, config.includeHotbar(),
                    action == InventoryAction.TRANSFER_MATCHING);
            task = playerSide ? shiftClicks(sources, clicker)
                    : new TakeOut(menu, player, sources, MenuSlots.player(menu, player, false), clicker)::run;
        }
        taskMenu = menu.containerId;
        return true;
    }

    private static Task shiftClicks(List<Integer> sources, MenuClicker clicker) {
        int[] next = {0};
        return clicks -> {
            for (int done = 0; done < clicks && next[0] < sources.size(); done++) {
                clicker.click(sources.get(next[0]++), AbstractContainerMenu.CONTAINER_CLICK_PRIMARY, ContainerInput.QUICK_MOVE);
            }
            return next[0] >= sources.size();
        };
    }

    private static void tick(Minecraft minecraft) {
        if (task == null) {
            return;
        }
        if (minecraft.player == null || minecraft.gameMode == null || minecraft.player.containerMenu.containerId != taskMenu
                || minecraft.gui.screen() == null || task.run(TrueEssentialsClient.CONFIG.get().inventory().clicksPerTick())) {
            task = null;
        }
    }
}
