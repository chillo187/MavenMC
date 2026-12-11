package net.mavenmc.essentials.client.inventory;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.client.shulker.BoxMouse;
import net.mavenmc.essentials.config.InventorySettings;
import net.mavenmc.essentials.inventory.InventoryAction;
import net.mavenmc.essentials.inventory.MenuSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Adds the buttons to inventory screens and handles the sort key there. */
public final class InventoryScreens {
    /** True Backpacks sorts its own unlocked slots; the key presses its sort button (menu button id 1). */
    private static final Identifier BACKPACK_MENU = Identifier.fromNamespaceAndPath("true_backpacks", "backpack");
    private static final int BACKPACK_SORT_BUTTON = 1;

    /** Distance from the top of the first slot row up to the buttons (one pixel above the slot border). */
    private static final int ABOVE_SLOTS = ActionButton.SIZE + 2;

    /** Menu whose items must not be moved (a menu of the server, e.g. a shop made of a chest). */
    private static AbstractContainerMenu foreignMenu;

    private InventoryScreens() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> container && minecraft.player != null) {
                opened(minecraft, container);
            }
        });
    }

    private static void opened(Minecraft minecraft, AbstractContainerScreen<?> screen) {
        AbstractContainerMenu menu = screen.getMenu();
        LocalPlayer player = minecraft.player;
        boolean storage = MenuSlots.hasStorage(menu, player);
        // A backpack is always a real container, also when renamed (its title is then no translation).
        foreignMenu = storage && !isBackpack(menu) && !isRealContainer(minecraft, screen) ? menu : null;

        // The key can also be put on a mouse button. Clicks by hand wait while a sort with clicks is running.
        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            if (ClickRunner.isRunning()) {
                return false;
            }
            return !TrueEssentialsClient.SORT_KEY.matchesMouse(event) || !sortByKey(screen);
        });

        if (foreignMenu == null && !(screen instanceof CreativeModeInventoryScreen)) {
            MouseFunctions.register(screen);
            BoxMouse.register(screen);
        }

        if (foreignMenu != null || isBackpack(menu) || screen instanceof CreativeModeInventoryScreen) {
            return;
        }
        List<ActionButton> buttons = createButtons(menu, player, storage);
        if (buttons.isEmpty()) {
            return;
        }
        Screens.getWidgets(screen).addAll(buttons);
        place(screen, buttons);
        ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> place(screen, buttons));
    }

    /** The panel moves when the recipe book opens, so the buttons follow it. */
    private static void place(AbstractContainerScreen<?> screen, List<ActionButton> buttons) {
        ContainerScreenAccess position = (ContainerScreenAccess) screen;
        for (ActionButton button : buttons) {
            button.setX(position.trueEssentials$left() + button.offsetX);
            button.setY(position.trueEssentials$top() + button.offsetY);
        }
    }

    private static List<ActionButton> createButtons(AbstractContainerMenu menu, LocalPlayer player, boolean storage) {
        InventorySettings config = TrueEssentialsClient.CONFIG.get().inventory();
        List<ActionButton> buttons = new ArrayList<>();
        if (!config.sorting()) {
            return buttons;
        }
        List<Slot> main = MenuSlots.player(menu, player, false);
        if (main.isEmpty()) {
            return buttons;
        }
        // Both rows end at the right edge of the player inventory, which is as wide as the panel.
        int right = main.stream().mapToInt(slot -> slot.x).max().orElseThrow() + 17;
        addRow(buttons, config, right, top(main), true, storage);
        if (storage) {
            List<Slot> slots = MenuSlots.container(menu, player);
            if (!slots.isEmpty()) {
                addRow(buttons, config, right, top(slots), false, true);
            }
        }
        return buttons;
    }

    private static int top(List<Slot> slots) {
        return slots.stream().mapToInt(slot -> slot.y).min().orElseThrow() - ABOVE_SLOTS;
    }

    private static void addRow(List<ActionButton> buttons, InventorySettings config, int right, int y, boolean playerSide,
                               boolean transfers) {
        int x = right - ActionButton.SIZE;
        String direction = playerSide ? "to_container" : "to_player";
        String arrow = playerSide ? "up" : "down";
        if (config.sortButton()) {
            buttons.add(new ActionButton("sort", sortLabel(playerSide, transfers), x, y,
                    () -> ClickRunner.start(InventoryAction.SORT, playerSide)));
            x -= ActionButton.SIZE + 1;
        }
        if (transfers && config.transferButton()) {
            buttons.add(new ActionButton("all_" + arrow, Component.translatable("gui.true_essentials.all." + direction), x, y,
                    () -> ClickRunner.start(InventoryAction.TRANSFER_ALL, playerSide)));
            x -= ActionButton.SIZE + 1;
        }
        if (transfers && config.matchingButton()) {
            buttons.add(new ActionButton("matching_" + arrow,
                    Component.translatable("gui.true_essentials.matching." + direction), x, y,
                    () -> ClickRunner.start(InventoryAction.TRANSFER_MATCHING, playerSide)));
        }
    }

    /** Shows the key on the button that does the same: the container's, or the inventory's if no container is open. */
    private static Component sortLabel(boolean playerSide, boolean storage) {
        boolean keyDoesThis = playerSide != storage && !TrueEssentialsClient.SORT_KEY.isUnbound();
        return keyDoesThis
                ? Component.translatable("gui.true_essentials.sort.key", TrueEssentialsClient.SORT_KEY.getTranslatedKeyMessage())
                : Component.translatable("gui.true_essentials.sort");
    }

    /** Called for key presses that nothing else in the screen used. */
    public static boolean keyPressed(AbstractContainerScreen<?> screen, KeyEvent event) {
        return TrueEssentialsClient.SORT_KEY.matches(event) && !screen.isInputCaptured() && sortByKey(screen);
    }

    /** Sorts the open container, or the player inventory if there is none (owner decision 2026-12-10). */
    private static boolean sortByKey(AbstractContainerScreen<?> screen) {
        Minecraft minecraft = Minecraft.getInstance();
        AbstractContainerMenu menu = screen.getMenu();
        if (minecraft.player == null || !TrueEssentialsClient.CONFIG.get().inventory().sorting() || menu == foreignMenu) {
            return false;
        }
        if (isBackpack(menu)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BACKPACK_SORT_BUTTON);
            return true;
        }
        if (screen instanceof CreativeModeInventoryScreen creative && !creative.isInventoryOpen()) {
            return false;
        }
        return ClickRunner.start(InventoryAction.SORT, !MenuSlots.hasStorage(menu, minecraft.player));
    }

    /** Whether the menu is the screen of a True Backpacks backpack. */
    public static boolean isBackpack(AbstractContainerMenu menu) {
        // Asked only for chest-like menus: some vanilla menus (inventory, horse) have no type and would throw.
        return menu instanceof ChestMenu && BACKPACK_MENU.equals(BuiltInRegistries.MENU.getKey(menu.getType()));
    }

    /**
     * Servers also use chest screens as menus (shops, warps); clicks there would press buttons. A real container has a
     * translated title or, if renamed, was opened by looking at it.
     */
    private static boolean isRealContainer(Minecraft minecraft, AbstractContainerScreen<?> screen) {
        AbstractContainerMenu menu = screen.getMenu();
        boolean usedForServerMenus = menu instanceof ChestMenu || menu instanceof DispenserMenu || menu instanceof HopperMenu;
        if (!usedForServerMenus || screen.getTitle().getContents() instanceof TranslatableContents) {
            return true;
        }
        HitResult hit = minecraft.hitResult;
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            return minecraft.level != null && minecraft.level.getBlockState(block.getBlockPos()).hasBlockEntity();
        }
        return hit instanceof EntityHitResult entity && entity.getEntity() instanceof Container;
    }
}
