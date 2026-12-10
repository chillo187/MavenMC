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
    /** The star is drawn a little smaller than its texture (owner request 2026-12-10). */
    private static final float STAR_SCALE = 0.9F;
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
        if (player == null) {
            return;
        }
        int mark;
        if (slot.container == player.getInventory()) {
            mark = slot.getContainerSlot();
        } else if (NewItemMarks.showsWornBackpack(player.containerMenu) && slot.index == slot.getContainerSlot()
                && slot.index < NewItemMarks.SLOTS - NewItemMarks.BACKPACK_START) {
            // The first slots of the backpack screen are the backpack's own, in order.
            mark = NewItemMarks.BACKPACK_START + slot.getContainerSlot();
        } else {
            return;
        }
        if (!NewItemMarks.isMarked(mark)) {
            return;
        }
        MarkerSettings settings = TrueEssentialsClient.CONFIG.get().marker();
        if (hovered && settings.clearOnHover()) {
            NewItemMarks.clear(mark);
        } else if (slot.hasItem()) {
            draw(graphics, settings, mark, slot.x, slot.y);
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
        float size = STAR_SIZE * STAR_SCALE;
        float starX = settings.markerCorner() == MarkerCorner.TOP_LEFT ? x - 1 : x + 17 - size;
        graphics.pose().pushMatrix();
        graphics.pose().translate(starX, y - 1);
        graphics.pose().scale(STAR_SCALE, STAR_SCALE);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, STAR, 0, 0, STAR_SIZE, STAR_SIZE, color);
        graphics.pose().popMatrix();
    }
}
