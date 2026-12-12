package net.mavenmc.enchanting.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the grindstone's input slots (spec 3.3); no behaviour change. */
@Mixin(GrindstoneMenu.class)
public interface GrindstoneMenuAccessor {
    @Accessor("repairSlots")
    Container trueEnchanting$repairSlots();
}
