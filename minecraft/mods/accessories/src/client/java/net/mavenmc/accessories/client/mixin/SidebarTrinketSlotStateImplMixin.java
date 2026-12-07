package net.mavenmc.accessories.client.mixin;

import net.mavenmc.accessories.client.AccessorySidebar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Mixin justification (owner request 2026-12-07, layout like the Accessories mod): Trinkets places its sidebar slots
 * directly against the inventory ({@code x = 4 - (column * 18 + 18)}). The accessory panel stands apart with a gap, so
 * every slot moves left by {@link AccessorySidebar#GAP}. No option or API in Trinkets; checked against the bundled jar.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.client.slot.sidebar.SidebarTrinketSlotStateImpl")
public abstract class SidebarTrinketSlotStateImplMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Leu/pb4/trinkets/impl/slots/TrinketSlotState$SlotInfo;<init>(IIZLjava/util/function/Predicate;)V"),
            index = 0)
    private int trueAccessories$gap(int x) {
        return x - AccessorySidebar.GAP;
    }
}
