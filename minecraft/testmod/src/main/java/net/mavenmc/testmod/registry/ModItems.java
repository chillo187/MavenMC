package net.mavenmc.testmod.registry;

import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.mavenmc.testmod.TestMod;

/**
 * Item registrations of the test mod. Example for registering a plain item.
 */
public final class ModItems {
    public static final ResourceKey<Item> TEST_ITEM_KEY =
            ResourceKey.create(Registries.ITEM, TestMod.id("test_item"));

    public static final Item TEST_ITEM = register(TEST_ITEM_KEY, Item::new, new Item.Properties());

    private ModItems() {
    }

    private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties properties) {
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    /** Forces class loading (and thus registration) and adds the items to creative tabs. */
    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(output -> output.accept(TEST_ITEM));
    }
}
