package net.mavenmc.accessories.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import eu.pb4.trinkets.api.SlotGroup;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.slot.legacy.LegacyTrinketScreenManager;
import eu.pb4.trinkets.impl.client.slot.legacy.LegacyTrinketSlotState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Mixin justification: companion of {@link LegacyTrinketSlotStateImplMixin}. Trinkets draws the popup frame and its
 * hover area centred on the armour slot ({@code x - ((w - 1) / 2) * 18}); with all extra slots to the left, frame and
 * hover area move left by the same amount, so they cover exactly the slots. Targets checked against the bundled
 * 26.3 jar ({@code trinkets_version}); {@code defaultRequire = 1} fails loudly if the jar changes.
 */
@Mixin(LegacyTrinketScreenManager.class)
public abstract class LegacyTrinketScreenManagerMixin {
    private static final String DRAW_TEXTURE = "Leu/pb4/trinkets/impl/client/slot/legacy/LegacyTrinketScreenManager;"
            + "drawTexture(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;IIIIII)V";
    private static final String RECT = "Lnet/minecraft/client/renderer/Rect2i;<init>(IIII)V";

    /** Left cap of the frame. */
    @ModifyArg(method = "drawGroup", at = @At(value = "INVOKE", target = DRAW_TEXTURE, ordinal = 0), index = 2)
    private int trueAccessories$frameLeft(int x, @Local(argsOnly = true) TrinketScreen screen,
            @Local(argsOnly = true) SlotGroup group) {
        return x - shift(screen, group);
    }

    /** Frame tiles behind the slots. */
    @ModifyArg(method = "drawGroup", at = @At(value = "INVOKE", target = DRAW_TEXTURE, ordinal = 1), index = 2)
    private int trueAccessories$frameMiddle(int x, @Local(argsOnly = true) TrinketScreen screen,
            @Local(argsOnly = true) SlotGroup group) {
        return x - shift(screen, group);
    }

    /** Right cap of the frame. */
    @ModifyArg(method = "drawGroup", at = @At(value = "INVOKE", target = DRAW_TEXTURE, ordinal = 2), index = 2)
    private int trueAccessories$frameRight(int x, @Local(argsOnly = true) TrinketScreen screen,
            @Local(argsOnly = true) SlotGroup group) {
        return x - shift(screen, group);
    }

    /** Hover area that keeps the popup open ({@code currentBounds}). */
    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = RECT, ordinal = 4), index = 0)
    private int trueAccessories$hoverBounds(int x, @Local(argsOnly = true) TrinketScreen screen) {
        return x - shift(screen, ((LegacyTrinketScreenManager) (Object) this).group);
    }

    /** Area of the quick-move highlight ({@code quickMoveBounds}). */
    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = RECT, ordinal = 8), index = 0)
    private int trueAccessories$quickMoveBounds(int x, @Local(argsOnly = true) TrinketScreen screen) {
        return x - shift(screen, ((LegacyTrinketScreenManager) (Object) this).quickMoveGroup);
    }

    /** How far the centred frame has to move left: {@code ((w - 1) - (w - 1) / 2) * 18} for w cells. */
    private static int shift(TrinketScreen screen, SlotGroup group) {
        if (group == null || !(screen.trinkets$getSlotState() instanceof LegacyTrinketSlotState state)) {
            return 0;
        }
        int cells = state.getSlotWidth(group) + 1;
        if (!group.hasSlotAttachment() || state.forceSidebar()) {
            cells--;
        }
        int extra = Math.max(0, cells - 1);
        return (extra - extra / 2) * 18;
    }
}
