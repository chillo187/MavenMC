package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.BackpackBlocks;
import net.mavenmc.backpacks.BackpackMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.OpenBackpackPayload;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.component.DataComponents;

/** Client side of True Backpacks: key B opens the worn backpack (owner decision 2026-12-05). */
public final class TrueBackpacksClient implements ClientModInitializer {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(TrueBackpacks.id("backpacks"));
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.true_backpacks.open", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B, CATEGORY);
    /** Hold to open the quiver / tool wheel (spec section 13). C stays the default although creative uses it too. */
    public static final KeyMapping WHEEL_KEY = new KeyMapping("key.true_backpacks.wheel", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_C, CATEGORY);
    /**
     * Body and pocket tints of the vanilla-texture tiers, the same values as the item models' constant tints
     * (tools/backpacks/recolor_enderpack.py, TINTS): pockets are tinted less, so they stand out lighter.
     */
    private static final Map<BackpackDesign, int[]> TINTS = Map.of(
            BackpackDesign.DIAMOND, new int[] {0xFF989898, 0xFFBCBCBC},
            BackpackDesign.BAMBOO, new int[] {0xFFD4D4D4, 0xFFFFFFFF},
            BackpackDesign.TURTLE_SHELL, new int[] {0xFFD0D0D0, 0xFFFFFFFF});

    @Override
    public void onInitializeClient() {
        // Animated End Crystal on the back (Trinkets render element, used by trinkets/end_crystal_backpack.json).
        eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElements.ID_MAPPER.put(
                TrueBackpacks.id("spinning_crystal"), SpinningCrystalElement.CODEC);
        // Worn quiver and tool belt (M4; trinkets/quiver.json, trinkets/tool_belt.json).
        eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElements.ID_MAPPER.put(
                TrueBackpacks.id("worn_module"), WornModuleElement.CODEC);
        eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElements.ID_MAPPER.put(
                TrueBackpacks.id("backpack"), BackpackElement.CODEC);
        KeyMappingHelper.registerKeyMapping(OPEN_KEY);
        KeyMappingHelper.registerKeyMapping(WHEEL_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(TrueBackpacksClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(CursorKeeper::tick);
        MenuScreens.register(BackpackMenu.TYPE, BackpackScreen::new);
        // The quiver menu is a dispenser menu under its own type, so its screen is registered for dispenser menus.
        MenuScreens.<net.minecraft.world.inventory.DispenserMenu, ModuleScreen>register(net.mavenmc.backpacks.ModuleMenu.QUIVER,
                (menu, inventory, title) -> new ModuleScreen((net.mavenmc.backpacks.ModuleMenu) menu, inventory, title));
        MenuScreens.<net.minecraft.world.inventory.DispenserMenu, ModuleScreen>register(net.mavenmc.backpacks.ModuleMenu.TOOL_BELT,
                (menu, inventory, title) -> new ModuleScreen((net.mavenmc.backpacks.ModuleMenu) menu, inventory, title));
        ClientPlayNetworking.registerGlobalReceiver(net.mavenmc.backpacks.DesignUnlockedPayload.TYPE, (payload, context) -> {
            BackpackDesign[] designs = BackpackDesign.values();
            if (payload.design() >= 0 && payload.design() < designs.length) {
                context.client().gui.toastManager().addToast(new DesignUnlockedToast(designs[payload.design()]));
            }
        });
        BlockEntityRendererRegistry.register(BackpackBlocks.BLOCK_ENTITY, context -> new BackpackNameTagRenderer(context.itemModelResolver()));
        BackpackTooltips.register();
        TINTS.forEach((design, tints) -> {
            BlockTintSource body = state -> tints[0];
            BlockTintSource pockets = state -> tints[1];
            BlockColorRegistry.register(List.of(body, pockets), BackpackBlocks.get(design));
        });
    }

    /** Contents of the worn backpack at the last tick, to notice changes (identity of the immutable component). */
    private static Object lastWornContents;

    private static void tick(Minecraft minecraft) {
        if (minecraft.player != null) {
            // The recipe book recounts only when the inventory reports a change; backpack contents count too (B6).
            Object contents = BackSlot.worn(minecraft.player).get(DataComponents.CONTAINER);
            if (contents != lastWornContents) {
                lastWornContents = contents;
                minecraft.player.getInventory().setChanged();
            }
        }
        // The wheel opens while C is held and chooses on release (WheelScreen#keyReleased).
        boolean wheelClicked = false;
        while (WHEEL_KEY.consumeClick()) {
            wheelClicked = true;
        }
        if (wheelClicked && WHEEL_KEY.isDown() && minecraft.player != null && minecraft.gui.screen() == null
                && !minecraft.isPaused()) {
            WheelScreen.open(minecraft);
        }
        while (OPEN_KEY.consumeClick()) {
            if (minecraft.player != null && !minecraft.isPaused()) {
                ClientPlayNetworking.send(OpenBackpackPayload.INSTANCE);
            }
        }
    }
}
