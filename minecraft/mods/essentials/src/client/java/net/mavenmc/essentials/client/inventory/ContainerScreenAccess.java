package net.mavenmc.essentials.client.inventory;

import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Position and clicks of a container screen; implemented by a mixin on {@code AbstractContainerScreen}. */
public interface ContainerScreenAccess {
    int trueEssentials$left();

    int trueEssentials$top();

    /** A click as if made by hand, so screens that handle clicks in their own way still do. */
    void trueEssentials$click(Slot slot, int button, ContainerInput input);
}
