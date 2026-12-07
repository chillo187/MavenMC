package net.mavenmc.accessories.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the screen position, to place the sidebar button on the player preview. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int trueAccessories$leftPos();

    @Accessor("topPos")
    int trueAccessories$topPos();
}
