package net.mavenmc.essentials.client.shulker;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.mavenmc.essentials.client.inventory.ContainerScreenAccess;
import net.mavenmc.essentials.config.BoxSettings;
import net.mavenmc.essentials.shulker.BoxAction;
import net.mavenmc.essentials.shulker.BoxActionPayload;
import net.mavenmc.essentials.shulker.BoxContents;
import net.mavenmc.essentials.shulker.BoxKind;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Clicks on and with boxes in a container screen (package E5), with the bundle rules of vanilla: left click puts in,
 * right click takes out. The click is sent to the server, which moves the items; the game's own click is cancelled.
 */
public final class BoxMouse {
    private static final double DRAG_STEP = 6;

    private final AbstractContainerScreen<?> screen;
    /** A press was used here, so its drag and release are ours too. */
    private boolean pressed;
    private boolean dragging;
    private boolean single;
    private final Set<Slot> visited = new HashSet<>();

    private BoxMouse(AbstractContainerScreen<?> screen) {
        this.screen = screen;
    }

    public static void register(AbstractContainerScreen<?> screen) {
        BoxMouse mouse = new BoxMouse(screen);
        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !mouse.press(event));
        ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) -> !mouse.drag(event, dx, dy));
        ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> !mouse.release());
    }

    private boolean press(MouseButtonEvent event) {
        pressed = false;
        BoxSettings settings = BoxClient.settings();
        int button = event.button() == InputConstants.MOUSE_BUTTON_LEFT ? 0 : event.button() == InputConstants.MOUSE_BUTTON_RIGHT ? 1 : -1;
        if (button < 0 || !settings.boxClicks() || event.hasShiftDown() || !BoxClient.serverSupports()) {
            return false;
        }
        Slot slot = ContainerScreenAccess.slotAt(screen, event.x(), event.y());
        BoxAction action = slot == null ? null : action(slot, screen.getMenu().getCarried(), button);
        if (action == null) {
            return false;
        }
        single = settings.singleWithControl() && event.hasControlDownWithQuirk();
        send(slot, action);
        pressed = true;
        dragging = action == BoxAction.INSERT_SLOT && settings.boxDrag();
        visited.clear();
        visited.add(slot);
        return true;
    }

    private boolean drag(MouseButtonEvent event, double dx, double dy) {
        if (!pressed) {
            return false;
        }
        if (dragging) {
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / DRAG_STEP));
            for (int step = 1; step <= steps; step++) {
                double back = 1.0 - (double) step / steps;
                Slot slot = ContainerScreenAccess.slotAt(screen, event.x() - dx * back, event.y() - dy * back);
                if (slot != null && visited.add(slot) && action(slot, screen.getMenu().getCarried(), 0) == BoxAction.INSERT_SLOT) {
                    send(slot, BoxAction.INSERT_SLOT);
                }
            }
        }
        return true;
    }

    private boolean release() {
        boolean ours = pressed;
        pressed = false;
        dragging = false;
        return ours;
    }

    /** What the click does, or null if it is a normal click. */
    static BoxAction action(Slot slot, ItemStack carried, int button) {
        ItemStack inSlot = slot.getItem();
        if (!carried.isEmpty() && ItemStack.isSameItemSameComponents(carried, inSlot)) {
            return null; // two of the same: stack them as usual
        }
        BoxKind held = BoxClient.kind(carried);
        if (held != BoxKind.NONE) {
            if (button == 0 && !inSlot.isEmpty() && held.accepts(inSlot)) {
                return BoxAction.INSERT_SLOT;
            }
            if (button == 1 && inSlot.isEmpty() && hasContents(carried)) {
                return BoxAction.EXTRACT_TO_SLOT;
            }
            return null;
        }
        BoxKind clicked = BoxClient.kind(inSlot);
        if (clicked == BoxKind.NONE) {
            return null;
        }
        if (button == 0 && !carried.isEmpty() && clicked.accepts(carried)) {
            return BoxAction.INSERT_CARRIED;
        }
        if (button == 1 && carried.isEmpty() && hasContents(inSlot)) {
            return BoxAction.EXTRACT_TO_CARRIED;
        }
        return null;
    }

    private static boolean hasContents(ItemStack box) {
        NonNullList<ItemStack> items = BoxClient.contents(box);
        return items != null && BoxContents.pick(items, -1) >= 0;
    }

    private void send(Slot slot, BoxAction action) {
        int selected = action == BoxAction.EXTRACT_TO_CARRIED ? BoxSelection.of(slot.index) : -1;
        ClientPlayNetworking.send(new BoxActionPayload(screen.getMenu().containerId, slot.index, action.ordinal(), selected, single));
    }
}
