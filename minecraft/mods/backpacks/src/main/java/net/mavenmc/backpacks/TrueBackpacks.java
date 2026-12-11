package net.mavenmc.backpacks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** True Backpacks: tiered backpacks (spec docs/specs/TRUE_BACKPACKS.md). */
public final class TrueBackpacks implements ModInitializer {
    public static final String MOD_ID = "true_backpacks";
    public static final ResourceKey<CreativeModeTab> CREATIVE_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, id(MOD_ID));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        BackpackSlots.register();
        BackpackItems.register();
        Quiver.register();
        ToolBelt.register();
        BackpackMagnet.register();
        PandaFeeding.register();
        DesignChallenges.register();
        DesignNotifier.register();
        PayloadTypeRegistry.clientboundPlay().register(DesignUnlockedPayload.TYPE, DesignUnlockedPayload.CODEC);
        Registry.register(BuiltInRegistries.MENU, id("backpack"), BackpackMenu.TYPE);
        Registry.register(BuiltInRegistries.MENU, id("quiver"), ModuleMenu.QUIVER);
        Registry.register(BuiltInRegistries.MENU, id("tool_belt"), ModuleMenu.TOOL_BELT);
        BackpackBlocks.register();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CREATIVE_TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + MOD_ID))
                .icon(() -> new ItemStack(BackpackItems.get(BackpackDesign.LEATHER)))
                .displayItems((parameters, output) -> {
                    BackpackItems.creativeTabItems().forEach(output::accept);
                    output.accept(Quiver.item());
                    output.accept(ToolBelt.item());
                })
                .build());
        PayloadTypeRegistry.serverboundPlay().register(OpenBackpackPayload.TYPE, OpenBackpackPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenBackpackPayload.TYPE, (payload, context) ->
                BackpackItem.openWorn(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(SelectToolPayload.TYPE, SelectToolPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SelectToolPayload.TYPE, (payload, context) ->
                ToolBelt.swap(context.player(), payload.slot()));
        PayloadTypeRegistry.serverboundPlay().register(SelectQuiverSlotPayload.TYPE, SelectQuiverSlotPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SelectQuiverSlotPayload.TYPE, (payload, context) ->
                Quiver.select(context.player(), payload.slot()));
        PayloadTypeRegistry.serverboundPlay().register(RefillFromBackpackPayload.TYPE, RefillFromBackpackPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RefillFromBackpackPayload.TYPE, (payload, context) ->
                BackpackRefill.refill(context.player(), payload.slot(), payload.template()));
        PayloadTypeRegistry.serverboundPlay().register(RenameBackpackPayload.TYPE, RenameBackpackPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RenameBackpackPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof BackpackMenu menu) {
                menu.rename(payload.name());
            }
        });
    }
}
