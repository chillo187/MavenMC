package net.mavenmc.accessories;

import eu.pb4.trinkets.api.component.TrinketDataComponents;
import eu.pb4.trinkets.api.component.TrinketsAttributeModifiersComponent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Registers the accessory items. Each item carries its bonus as a Trinkets attribute modifier component, which
 * Trinkets applies only while the item sits in one of its slots. The entry is marked "unique": Trinkets then adds the
 * slot to the modifier id (checked in the 26.3 jar), so every slot has its own modifier and two identical rings count
 * twice (owner decision Q6).
 * No durability (no max damage) and not enchantable (no enchantable component) – owner decision Q8.
 */
public final class AccessoryItems {
    private static final Map<Accessory, Item> ITEMS = new EnumMap<>(Accessory.class);

    private AccessoryItems() {
    }

    static void register() {
        for (Accessory accessory : Accessory.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueAccessories.id(accessory.itemId()));
            Item.Properties properties = new Item.Properties()
                    .stacksTo(1)
                    .component(TrinketDataComponents.ATTRIBUTE_MODIFIERS, modifiers(accessory))
                    .setId(key);
            ITEMS.put(accessory, Registry.register(BuiltInRegistries.ITEM, key, new Item(properties)));
        }
    }

    static TrinketsAttributeModifiersComponent modifiers(Accessory accessory) {
        TrinketsAttributeModifiersComponent.Builder builder = TrinketsAttributeModifiersComponent.builder();
        for (Accessory.Bonus bonus : accessory.bonuses()) {
            // One id per item is enough: modifier ids only have to be unique per attribute, and Trinkets adds the slot.
            AttributeModifier modifier = new AttributeModifier(TrueAccessories.id(accessory.itemId()), bonus.amount(),
                    operation(bonus.operation()));
            // Hidden: the tooltip shows our own sentence per bonus instead (owner request 2026-12-07).
            builder.add(attribute(bonus.attribute(), accessory), modifier, ItemAttributeModifiers.Display.hidden(), true);
        }
        return builder.build();
    }

    /** The vanilla attribute of a bonus; fails at start-up if the table names an attribute 26.3 does not have. */
    static Holder<Attribute> attribute(String path, Accessory accessory) {
        Identifier attributeId = Identifier.withDefaultNamespace(path);
        Attribute attribute = BuiltInRegistries.ATTRIBUTE.getValue(attributeId);
        if (attribute == null) {
            throw new IllegalStateException("Unknown attribute " + attributeId + " for " + accessory);
        }
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute);
    }

    private static AttributeModifier.Operation operation(Accessory.Operation operation) {
        return switch (operation) {
            case ADD_VALUE -> AttributeModifier.Operation.ADD_VALUE;
            case ADD_MULTIPLIED_BASE -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case ADD_MULTIPLIED_TOTAL -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        };
    }

    public static Item get(Accessory accessory) {
        return ITEMS.get(accessory);
    }

    /** Accessories in table order (creative tab order). */
    public static List<Item> creativeTabItems() {
        return Collections.unmodifiableList(new ArrayList<>(ITEMS.values()));
    }
}
