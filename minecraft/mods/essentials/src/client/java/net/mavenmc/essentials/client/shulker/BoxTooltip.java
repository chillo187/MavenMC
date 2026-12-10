package net.mavenmc.essentials.client.shulker;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/**
 * Tooltip data of a box: its 27 slots, the tint of its color (ARGB) and the slot chosen with the wheel (-1 for none).
 */
public record BoxTooltip(NonNullList<ItemStack> items, int tint, int selected) implements TooltipComponent {
}
