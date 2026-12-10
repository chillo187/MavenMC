package net.mavenmc.accessories;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * True Accessories: jewellery and accessories in Trinkets slots (spec docs/specs/TRUE_ACCESSORIES.md). The slots
 * are enabled by data ({@code data/trinkets/entities/true_accessories.json}), the items join the slots through
 * the {@code trinkets:<group>/<slot>} item tags.
 */
public final class TrueAccessories implements ModInitializer {
    public static final String MOD_ID = "true_accessories";
    public static final ResourceKey<CreativeModeTab> CREATIVE_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id(MOD_ID));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        AccessoryItems.register();
        AccessoryItems.registerOptionalBonuses();
        RubyBlocks.register();
        EverlastingFoods.register();
        net.mavenmc.accessories.mimic.MimicAndCampsites.register();
        AccessoryLoot.register();
        AccessoryAbilities.register();
        AccessoryEquip.register();
        // "Toggle Visibility" buttons in the sidebar (owner request 2026-12-07; the hiding itself is Trinkets').
        // Server-controlled Trinkets option without API: set on its config object once the server starts.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server ->
                eu.pb4.trinkets.impl.TrinketsConfig.instance.gameplay.equipmentHiding = true);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CREATIVE_TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + MOD_ID))
                .icon(() -> new ItemStack(AccessoryItems.get(Accessory.DIAMOND_RING)))
                .displayItems((parameters, output) -> {
                    AccessoryItems.creativeTabItems().forEach(output::accept);
                    output.accept(EverlastingFoods.everlastingBeef);
                    output.accept(EverlastingFoods.eternalSteak);
                    output.accept(net.mavenmc.accessories.mimic.MimicAndCampsites.mimicSpawnEgg);
                    RubyBlocks.creativeTabItems().forEach(output::accept);
                })
                .build());
    }
}
