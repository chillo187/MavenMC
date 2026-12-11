package net.mavenmc.backpacks;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.ItemContainerContents;

/** Tooltip data of a quiver or tool belt: its contents, drawn like a bundle's (owner request 2026-12-10). */
public record ModuleTooltip(ItemContainerContents contents, int count, int capacity, String emptyDescription)
        implements TooltipComponent {
}
