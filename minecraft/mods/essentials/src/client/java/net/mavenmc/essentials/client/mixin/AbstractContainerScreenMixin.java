package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.inventory.InventoryScreens;
import net.mavenmc.essentials.client.marker.MarkRenderer;
import net.mavenmc.essentials.client.shulker.BoxHint;
import net.mavenmc.essentials.client.shulker.BoxWheel;
import net.mavenmc.essentials.client.inventory.ContainerScreenAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.ItemSlotMouseAction;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: the sort key may only act when nothing else used the key press (text fields of the anvil, the
 * recipe book, the backpack name ...). Fabric's key events do not tell whether a press was used; the end of
 * {@code keyPressed} is only reached by unused ones. Also gives read access to the position of the screen, which moves
 * with the recipe book, and to its click method (for the mouse functions). The end of
 * {@code extractSlot} draws the star of new items on top of the item, below tooltips and the carried item.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ContainerScreenAccess {
    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    protected Slot hoveredSlot;

    @Shadow
    protected abstract void addItemSlotMouseAction(ItemSlotMouseAction action);

    @Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int button, ContainerInput input);

    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$sortKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && InventoryScreens.keyPressed((AbstractContainerScreen<?>) (Object) this, event)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractSlot", at = @At("RETURN"))
    private void trueEssentials$newItemMark(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        MarkRenderer.drawSlot(graphics, slot, slot == hoveredSlot);
        BoxHint.draw(graphics, slot);
    }

    /** The wheel over a shulker box selects its contents, as vanilla's own action does for bundles. */
    @Inject(method = "init", at = @At("TAIL"))
    private void trueEssentials$boxWheel(CallbackInfo ci) {
        addItemSlotMouseAction(new BoxWheel());
    }

    @Override
    public int trueEssentials$left() {
        return leftPos;
    }

    @Override
    public int trueEssentials$top() {
        return topPos;
    }

    @Override
    public void trueEssentials$click(Slot slot, int button, ContainerInput input) {
        slotClicked(slot, slot.index, button, input);
    }
}
