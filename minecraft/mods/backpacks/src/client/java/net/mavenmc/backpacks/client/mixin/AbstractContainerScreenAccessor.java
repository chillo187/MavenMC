package net.mavenmc.backpacks.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the screen position, to place the side panel and its button next to the inventory. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int trueBackpacks$leftPos();

    @Accessor("topPos")
    int trueBackpacks$topPos();
}
