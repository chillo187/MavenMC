package net.mavenmc.essentials.client.marker;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.MarkerColor;
import net.mavenmc.essentials.config.MarkerCorner;
import net.mavenmc.essentials.config.MarkerSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

/** Draws the stars of {@link NewItemMarks} in inventory screens and on the hotbar. */
public final class MarkRenderer {
    /** White and grey with a dark outline, so it can be tinted; the shine is a texture animation. */
    private static final Identifier STAR = TrueEssentials.id("marker/star");
    private static final int STAR_SIZE = 9;
    private static final int HOTBAR_SLOTS = 9;

    private MarkRenderer() {
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, TrueEssentials.id("new_items"),
                (graphics, delta) -> drawHotbar(graphics));
    }

    /** Called for every drawn slot of a container screen; the position is relative to the panel like the slot's own. */
    public static void drawSlot(GuiGraphicsExtractor graphics, Slot slot, boolean hovered) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || slot.container != player.getInventory() || !NewItemMarks.isMarked(slot.getContainerSlot())) {
            return;
        }
        MarkerSettings settings = TrueEssentialsClient.CONFIG.get().marker();
        if (hovered && settings.clearOnHover()) {
            NewItemMarks.clear(slot.getContainerSlot());
        } else if (slot.hasItem()) {
            draw(graphics, settings, slot.getContainerSlot(), slot.x, slot.y);
        }
    }

    private static void drawHotbar(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        MarkerSettings settings = TrueEssentialsClient.CONFIG.get().marker();
        if (!settings.markerOnHotbar() || minecraft.player == null || minecraft.player.isSpectator()
                || minecraft.getCameraEntity() != minecraft.player) {
            return;
        }
        // Positions as in vanilla's Hud.extractItemHotbar.
        int left = graphics.guiWidth() / 2 - 90 + 2;
        int top = graphics.guiHeight() - 16 - 3;
        for (int slot = 0; slot < HOTBAR_SLOTS; slot++) {
            if (NewItemMarks.isMarked(slot)) {
                draw(graphics, settings, slot, left + slot * 20, top);
            }
        }
    }

    private static void draw(GuiGraphicsExtractor graphics, MarkerSettings settings, int slot, int x, int y) {
        int color = settings.markerColor() == MarkerColor.ITEM_NAME ? NewItemMarks.nameColor(slot) : settings.markerColor().argb();
        int starX = settings.markerCorner() == MarkerCorner.TOP_LEFT ? x - 1 : x + 17 - STAR_SIZE;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STAR, starX, y - 1, STAR_SIZE, STAR_SIZE, color);
    }
}
