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
 * Tooltip (owner requests 2026-12-07): name, "Slot: Ring" in gold, the bonuses as vanilla attribute lines like on
 * armour ("+1 Armor Toughness"), the mod name in blue italics. Trinkets' own lines are switched off ({@code showItemTooltip}) and the
 * attribute lines are hidden in the item component.
 */
final class AccessoryTooltip {
    private AccessoryTooltip() {
    }

    static void append(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        if (net.mavenmc.accessories.EverlastingFoods.isEverlasting(stack)) {
            lines.addAll(Math.min(1, lines.size()), List.of(
                    Component.translatable("tooltip.true_accessories.everlasting").withStyle(ChatFormatting.GRAY),
                    Component.literal("True Accessories").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)));
            return;
        }
        Accessory accessory = find(stack);
        if (accessory == null) {
            return;
        }
        List<Component> added = new ArrayList<>();
        added.add(Component.translatable("tooltip.true_accessories.slot").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("tooltip.true_accessories.slot."
                        + accessory.kind().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.YELLOW)));
        for (Accessory.Bonus bonus : accessory.bonuses()) {
            // Bonuses of a mod that is not installed (True Combat stamina) do not apply and are not shown.
            if (!bonus.optional() || BuiltInRegistries.ATTRIBUTE.containsKey(bonus.attributeId())) {
                added.add(bonusLine(bonus));
            }
        }
        // Special abilities, one grey line each (like the ability lines of Artifacts).
        for (net.mavenmc.accessories.Ability ability : accessory.abilities()) {
            added.add(Component.translatable(ability.tooltipKey()).withStyle(ChatFormatting.GRAY));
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

    /**
     * The vanilla attribute line, exactly like armour tooltips (owner request 2026-12-07): "+1 Armor Toughness",
     * "+10% Attack Speed", "-30% Fall Damage Multiplier" – vanilla translation keys and the attribute's own colour
     * (blue for a good bonus, red for a bad one).
     */
    static Component bonusLine(Accessory.Bonus bonus) {
        Attribute attribute = BuiltInRegistries.ATTRIBUTE.getValue(bonus.attributeId());
        Component name = attribute == null ? Component.literal(bonus.attribute())
                : Component.translatable(attribute.getDescriptionId());
        int op = switch (bonus.operation()) {
            case ADD_VALUE -> 0;
            case ADD_MULTIPLIED_BASE -> 1;
            case ADD_MULTIPLIED_TOTAL -> 2;
        };
        String key = "attribute.modifier." + (bonus.amount() < 0 ? "take." : "plus.") + op;
        MutableComponent line = Component.translatable(key, amount(bonus), name);
        return attribute == null ? line.withStyle(ChatFormatting.BLUE) : line.withStyle(attribute.getStyle(bonus.amount() > 0));
    }

    static String amount(Accessory.Bonus bonus) {
        double value = Math.abs(bonus.amount());
        return format(bonus.operation() == Accessory.Operation.ADD_VALUE ? value : value * 100);
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value)
                : String.valueOf(Math.round(value * 100) / 100.0);
    }

}
