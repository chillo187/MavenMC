package net.mavenmc.backpacks;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.ItemContainerContents;

/** Tooltip data of a quiver: its arrows, drawn like a bundle's contents (owner request 2026-12-10). */
public record QuiverTooltip(ItemContainerContents contents, int count, int capacity) implements TooltipComponent {
}
