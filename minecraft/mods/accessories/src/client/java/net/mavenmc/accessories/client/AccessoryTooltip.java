package net.mavenmc.accessories.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.mavenmc.accessories.Accessory;
import net.mavenmc.accessories.AccessoryItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Tooltip in the style of Artifacts (owner request 2026-12-07): name, "Slot: Ring" in gold, one grey sentence per
 * bonus, the mod name in blue italics. Trinkets' own lines are switched off ({@code showItemTooltip}) and the
 * attribute lines are hidden in the item component.
 */
final class AccessoryTooltip {
    private AccessoryTooltip() {
    }

    static void append(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        Accessory accessory = find(stack);
        if (accessory == null) {
            return;
        }
        List<Component> added = new ArrayList<>();
        added.add(Component.translatable("tooltip.true_accessories.slot").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("tooltip.true_accessories.slot."
                        + accessory.kind().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.YELLOW)));
        for (Accessory.Bonus bonus : accessory.bonuses()) {
            added.add(bonusLine(bonus).withStyle(ChatFormatting.GRAY));
        }
        added.add(Component.literal("True Accessories").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
        lines.addAll(Math.min(1, lines.size()), added);
    }

    private static Accessory find(ItemStack stack) {
        for (Accessory accessory : Accessory.values()) {
            if (stack.is(AccessoryItems.get(accessory))) {
                return accessory;
            }
        }
        return null;
    }

    /** "Increases Attack Damage by 1" / "Reduces Fall Damage Multiplier by 30%". */
    static MutableComponent bonusLine(Accessory.Bonus bonus) {
        Attribute attribute = BuiltInRegistries.ATTRIBUTE.getValue(Identifier.withDefaultNamespace(bonus.attribute()));
        Component name = attribute == null ? Component.literal(bonus.attribute())
                : Component.translatable(attribute.getDescriptionId());
        String key = bonus.amount() < 0 ? "tooltip.true_accessories.decrease" : "tooltip.true_accessories.increase";
        return Component.translatable(key, name, amount(bonus));
    }

    static String amount(Accessory.Bonus bonus) {
        double value = Math.abs(bonus.amount());
        if (bonus.operation() != Accessory.Operation.ADD_VALUE) {
            return format(value * 100) + "%";
        }
        return format(value);
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value)
                : String.valueOf(Math.round(value * 100) / 100.0);
    }

}
