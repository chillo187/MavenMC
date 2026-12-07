package net.mavenmc.backpacks;

import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.ItemContainerContents;

/** Tooltip data of a backpack: its contents and slot count, drawn on the client as a slot grid. */
public record BackpackTooltip(ItemContainerContents contents, int slots) implements TooltipComponent {
}
