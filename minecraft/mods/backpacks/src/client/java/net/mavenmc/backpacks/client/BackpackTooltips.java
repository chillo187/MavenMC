package net.mavenmc.backpacks.client;

import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.mavenmc.backpacks.BackpackItem;
import net.mavenmc.backpacks.BackpackModule;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.BackpackTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Backpack tooltips (owner request 2026-12-07): the contents as a slot grid and, like True Accessories,
 * "Slot: Back" in gold and the mod name in blue italics; magnet modules (True Accessories' Universal Magnet) get a line
 * that they fit the backpack's magnet bay.
 */
final class BackpackTooltips {
    private BackpackTooltips() {
    }

    static void register() {
        ClientTooltipComponentCallback.EVENT.register(data ->
                data instanceof BackpackTooltip tooltip ? new ClientBackpackTooltip(tooltip) : null);
        ClientTooltipComponentCallback.EVENT.register(data ->
                data instanceof net.mavenmc.backpacks.ModuleTooltip tooltip ? new ClientModuleTooltip(tooltip) : null);
        ItemTooltipCallback.EVENT.register(BackpackTooltips::append);
    }

    static void append(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        if (BackpackModule.MAGNET.accepts(stack)) {
            // True Accessories' Universal Magnet also works in the magnet bay (spec section 13); the line goes above
            // the mod name, which True Accessories puts last.
            lines.add(Math.max(1, lines.size() - 1), Component.translatable("tooltip.true_backpacks.attractor")
                    .withStyle(ChatFormatting.DARK_GREEN));
            return;
        }
        if (stack.getItem() instanceof net.mavenmc.backpacks.ModuleItem module) {
            // Slot line like True Accessories' items: "Slot: Back" (quiver), "Slot: Belt" (tool belt), then the mod name.
            String slot = module.module() == BackpackModule.TOOL_BELT ? "belt" : "back";
            lines.addAll(Math.min(1, lines.size()), List.of(
                    Component.translatable("tooltip.true_backpacks.slot").withStyle(ChatFormatting.GOLD)
                            .append(Component.translatable("tooltip.true_backpacks.slot." + slot).withStyle(ChatFormatting.YELLOW)),
                    Component.literal("True Backpacks").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)));
            return;
        }
        if (!(stack.getItem() instanceof BackpackItem item)) {
            return;
        }
        int at = Math.min(1, lines.size());
        lines.add(at, Component.translatable("tooltip.true_backpacks.slot")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("tooltip.true_backpacks.slot.back").withStyle(ChatFormatting.YELLOW)));
        lines.add(at + 1, Component.translatable("tooltip.true_backpacks.design").withStyle(ChatFormatting.GRAY)
                .append(Component.translatable("design.true_backpacks." + item.design().id()).withStyle(ChatFormatting.WHITE)));
        lines.add(at + 2, Component.translatable("tooltip.true_backpacks.slots", BackpackSlots.unlocked(stack), BackpackSlots.MAX)
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("True Backpacks").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
    }
}
