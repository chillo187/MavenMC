package net.mavenmc.essentials.client.inventory;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Position and clicks of a container screen; implemented by a mixin on {@code AbstractContainerScreen}. */
public interface ContainerScreenAccess {
    int trueEssentials$left();

    int trueEssentials$top();

    /** A click as if made by hand, so screens that handle clicks in their own way still do. */
    void trueEssentials$click(Slot slot, int button, ContainerInput input);

    /** The slot at a screen position, with the same one-pixel border as in vanilla. */
    static Slot slotAt(AbstractContainerScreen<?> screen, double x, double y) {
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
}
