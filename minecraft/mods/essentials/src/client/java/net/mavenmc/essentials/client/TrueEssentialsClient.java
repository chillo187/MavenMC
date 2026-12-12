package net.mavenmc.essentials.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.inventory.ClickRunner;
import net.mavenmc.essentials.client.inventory.InventoryScreens;
import net.mavenmc.essentials.client.marker.MarkRenderer;
import net.mavenmc.essentials.client.marker.NewItemMarks;
import net.mavenmc.essentials.client.refill.AutoRefill;
import net.mavenmc.essentials.client.shulker.BoxClient;
import net.mavenmc.essentials.building.ArmorStandMenu;
import net.mavenmc.essentials.client.beam.LootBeamsClient;
import net.mavenmc.essentials.client.building.ArmorStandScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.mavenmc.essentials.client.food.FoodClient;
import net.mavenmc.essentials.client.shelf.ShelfGlintRenderer;
import net.mavenmc.essentials.client.shelf.ShelfNames;
import net.mavenmc.essentials.client.shulker.BoxTooltips;
import net.mavenmc.essentials.building.BuildRules;
import net.mavenmc.essentials.building.BuildRulesPayload;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.mavenmc.essentials.inventory.InventoryActionPayload;
import net.mavenmc.essentials.stacking.StackSizes;
import net.mavenmc.essentials.stacking.StackSizesPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

/** Client side of True Essentials. */
public final class TrueEssentialsClient implements ClientModInitializer {
    /** The settings, loaded by the common part (the server needs them too). */
    public static final ManagedConfig<EssentialsConfig> CONFIG = TrueEssentials.CONFIG;

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(TrueEssentials.id("essentials"));
    /** Works only inside inventory screens, so it does not clash with keys used in the world (True Combat's R). */
    public static final KeyMapping SORT_KEY = new KeyMapping("key.true_essentials.sort", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R, CATEGORY);

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(SORT_KEY);
        InventoryScreens.register();
        ClickRunner.register();
        AutoRefill.register();
        NewItemMarks.register();
        MarkRenderer.register();
        BoxClient.register();
        BoxTooltips.register();
        ShelfNames.register();
        FoodClient.register();
        LootBeamsClient.register();
        MenuScreens.register(ArmorStandMenu.TYPE, ArmorStandScreen::new);
        BlockEntityRendererRegistry.register(chiseledBookshelf(), context -> new ShelfGlintRenderer());
        ClientPlayNetworking.registerGlobalReceiver(BuildRulesPayload.TYPE, (payload, context) -> BuildRules.set(payload.rules()));
        ClientPlayNetworking.registerGlobalReceiver(StackSizesPayload.TYPE, (payload, context) ->
                StackSizes.set(new StackSizes.Values(payload.potions(), payload.stews(), payload.throwCooldown())));
        // A server without True Essentials keeps vanilla's sizes; one with it sends its own right after joining.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (!ClientPlayNetworking.canSend(InventoryActionPayload.TYPE)) {
                StackSizes.set(StackSizes.VANILLA);
                BuildRules.set(BuildRules.VANILLA);
            }
        });
    }

    /** Looked up by id; the type has no field of its own in 26.3. */
    @SuppressWarnings("unchecked")
    private static BlockEntityType<ChiseledBookShelfBlockEntity> chiseledBookshelf() {
        return (BlockEntityType<ChiseledBookShelfBlockEntity>) BuiltInRegistries.BLOCK_ENTITY_TYPE
                .getValue(Identifier.withDefaultNamespace("chiseled_bookshelf"));
    }
}
