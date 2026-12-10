package net.mavenmc.essentials.client.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.mavenmc.essentials.config.WheelDirection;
import net.mavenmc.essentials.inventory.MenuSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;

/**
 * The two mouse functions vanilla does not have (package E2): Shift-drag moves every stack the mouse passes, the wheel
 * moves single items between the inventories. Everything is done with normal clicks, so it works on every server.
 */
final class MouseFunctions {
    private static final int LEFT = AbstractContainerMenu.CONTAINER_CLICK_PRIMARY;
    private static final int RIGHT = AbstractContainerMenu.CONTAINER_CLICK_SECONDARY;
    /** Distance between two checks along a fast mouse movement; smaller than a slot, so none is skipped. */
    private static final double DRAG_STEP = 6;

    private final AbstractContainerScreen<?> screen;
    private boolean dragging;
    private Slot lastSlot;
    /** Fine wheels and touchpads report parts of a step; only whole steps move items. */
    private double scrolled;

    private MouseFunctions(AbstractContainerScreen<?> screen) {
        this.screen = screen;
    }

    static void register(AbstractContainerScreen<?> screen) {
        MouseFunctions functions = new MouseFunctions(screen);
        ScreenMouseEvents.beforeMouseClick(screen).register((s, event) -> functions.pressed(event));
        ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) -> {
            functions.dragged(event, dx, dy);
            return true;
        });
        ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, horizontal, vertical) -> !functions.scrolled(x, y, vertical));
    }

    private void pressed(MouseButtonEvent event) {
        // Vanilla moves the first stack itself when the button goes down.
        lastSlot = slotAt(event.x(), event.y());
        dragging = event.button() == InputConstants.MOUSE_BUTTON_LEFT && event.hasShiftDown() && lastSlot != null
                && screen.getMenu().getCarried().isEmpty() && TrueEssentialsClient.CONFIG.get().shiftDrag();
        LOG.info("[diag] press button {} modifiers {} shift {} slot {} carried {} -> {}", event.button(), event.modifiers(), event.hasShiftDown(),
                lastSlot == null ? -1 : lastSlot.index, screen.getMenu().getCarried(), dragging);
    }
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("diag");

    private void dragged(MouseButtonEvent event, double dx, double dy) {
        LOG.info("[diag] drag to {} {} by {} {} dragging {} carried {}", event.x(), event.y(), dx, dy, dragging, screen.getMenu().getCarried());
        if (!dragging || ClickRunner.isRunning() || !screen.getMenu().getCarried().isEmpty()) {
            return;
        }
        // The game reports the movement once per frame; walk along it so fast movements do not skip slots.
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / DRAG_STEP));
        for (int step = 1; step <= steps; step++) {
            double back = 1.0 - (double) step / steps;
            Slot slot = slotAt(event.x() - dx * back, event.y() - dy * back);
            if (slot != lastSlot) {
                lastSlot = slot;
                if (slot != null && slot.hasItem() && slot.mayPickup(player()) && !isResult(slot)) {
                    click(slot, LEFT, ContainerInput.QUICK_MOVE);
                }
            }
        }
    }

    /** Passing over a crafting or trading result must not craft or buy everything. */
    private static boolean isResult(Slot slot) {
        return slot.container instanceof ResultContainer || slot instanceof MerchantResultSlot;
    }

    /** Returns whether the wheel was used here. */
    private boolean scrolled(double x, double y, double amount) {
        EssentialsConfig config = TrueEssentialsClient.CONFIG.get();
        Slot slot = config.wheelMove() && amount != 0 ? slotAt(x, y) : null;
        if (slot == null || !slot.hasItem() || slot.getItem().getItem() instanceof BundleItem // the wheel selects its content
                || !screen.getMenu().getCarried().isEmpty() || !slot.mayPickup(player()) || !slot.mayPlace(slot.getItem())) {
            return false;
        }
        List<Slot> other = otherSide(slot);
        if (other.isEmpty()) {
            return false;
        }
        if (ClickRunner.isRunning()) {
            return true;
        }
        if (Math.signum(scrolled) != Math.signum(amount)) {
            scrolled = 0;
        }
        scrolled += amount;
        int steps = (int) scrolled;
        scrolled -= steps;
        if (steps != 0) {
            if (pushes(config.wheelDirection(), steps > 0, other.getFirst().y < slot.y)) {
                push(slot, other, Math.abs(steps));
            } else {
                pull(slot, other, Math.abs(steps));
            }
        }
        return true;
    }

    private static boolean pushes(WheelDirection direction, boolean up, boolean otherIsAbove) {
        return switch (direction) {
            case NORMAL -> !up;
            case INVERTED -> up;
            case BY_POSITION -> up == otherIsAbove;
        };
    }

    /** Where items of this slot go to and come from: container and inventory, or inventory and hotbar. */
    private List<Slot> otherSide(Slot slot) {
        AbstractContainerMenu menu = screen.getMenu();
        LocalPlayer player = player();
        if (menu instanceof InventoryMenu) {
            List<Slot> hotbar = MenuSlots.hotbar(menu, player);
            List<Slot> main = MenuSlots.player(menu, player, false);
            return hotbar.contains(slot) ? main : main.contains(slot) ? hotbar : List.of();
        }
        List<Slot> storage = MenuSlots.container(menu, player);
        List<Slot> inventory = MenuSlots.player(menu, player, true);
        return inventory.contains(slot) ? storage : storage.contains(slot) ? inventory : List.of();
    }

    /** Moves single items of the slot to the other side. */
    private void push(Slot slot, List<Slot> other, int amount) {
        int left = Math.min(amount, slot.getItem().getCount());
        if (MenuSlots.roomFor(other, slot.getItem()) == null) {
            return;
        }
        click(slot, LEFT, ContainerInput.PICKUP);
        while (left-- > 0) {
            ItemStack carried = screen.getMenu().getCarried();
            Slot target = carried.isEmpty() ? null : MenuSlots.roomFor(other, carried);
            if (target == null) {
                break;
            }
            click(target, RIGHT, ContainerInput.PICKUP);
        }
        putBack(slot);
    }

    /** Fetches single items of the same kind from the other side, beginning with its last stack. */
    private void pull(Slot slot, List<Slot> other, int amount) {
        int left = Math.min(amount, slot.getMaxStackSize(slot.getItem()) - slot.getItem().getCount());
        for (int i = other.size() - 1; i >= 0 && left > 0; i--) {
            Slot source = other.get(i);
            if (!source.hasItem() || !ItemStack.isSameItemSameComponents(source.getItem(), slot.getItem())) {
                continue;
            }
            int taken = Math.min(left, source.getItem().getCount());
            click(source, LEFT, ContainerInput.PICKUP);
            for (int item = 0; item < taken; item++) {
                click(slot, RIGHT, ContainerInput.PICKUP);
            }
            putBack(source);
            left -= taken;
        }
    }

    private void putBack(Slot slot) {
        if (!screen.getMenu().getCarried().isEmpty()) {
            click(slot, LEFT, ContainerInput.PICKUP);
        }
    }

    private void click(Slot slot, int button, ContainerInput input) {
        ((ContainerScreenAccess) screen).trueEssentials$click(slot, button, input);
    }

    /** The slot at a screen position, with the same one-pixel border as in vanilla. */
    private Slot slotAt(double x, double y) {
        ContainerScreenAccess position = (ContainerScreenAccess) screen;
        double inX = x - position.trueEssentials$left();
        double inY = y - position.trueEssentials$top();
        for (Slot slot : screen.getMenu().slots) {
            if (slot.isActive() && inX >= slot.x - 1 && inX < slot.x + 17 && inY >= slot.y - 1 && inY < slot.y + 17) {
                return slot;
            }
        }
        return null;
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }
}
