package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.mavenmc.backpacks.BackpackMenu;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack screen (rework 2.0, owner decision 2026-12-08): the vanilla six-row container look, only lightly
 * adapted. Locked slots show a lock; hovering the next one shows its cost, and holding the left mouse button on it
 * for {@link #HOLD_TICKS} ticks unlocks it (the server checks and pays the levels).
 */
public class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
    /** Vanilla's chest background, referenced by id (not copied). */
    private static final Identifier CONTAINER_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier LOCK = TrueBackpacks.id("container/lock");
    static final int HOLD_TICKS = 20;
    private static final int ROWS = BackpackSlots.ROWS;

    private Slot holding;
    private int heldTicks;

    public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 114 + ROWS * 18);
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_BACKGROUND, x, y, 0.0F, 0.0F, imageWidth, ROWS * 18 + 17, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_BACKGROUND, x, y + ROWS * 18 + 17, 0.0F, 126.0F, imageWidth, 96, 256, 256);
        int unlocked = menu.unlocked();
        for (Slot slot : menu.slots) {
            if (slot instanceof BackpackMenu.BackpackSlot backpackSlot && backpackSlot.locked()) {
                int sx = x + slot.x;
                int sy = y + slot.y;
                boolean next = slot.getContainerSlot() == unlocked;
                graphics.fill(sx, sy, sx + 16, sy + 16, next ? 0x40000000 : 0x70000000);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOCK, sx, sy, 16, 16, next ? 1.0F : 0.45F);
                if (slot == holding && heldTicks > 0) {
                    int h = Math.min(16, heldTicks * 16 / HOLD_TICKS);
                    graphics.fill(sx, sy + 16 - h, sx + 16, sy + 16, 0x8080FF20);
                }
            }
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (hoveredSlot instanceof BackpackMenu.BackpackSlot slot && slot.locked() && menu.getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(font, lockTooltip(slot), java.util.Optional.empty(), mouseX, mouseY);
            return;
        }
        super.extractTooltip(graphics, mouseX, mouseY);
    }

    private List<Component> lockTooltip(BackpackMenu.BackpackSlot slot) {
        int unlocked = menu.unlocked();
        if (slot.getContainerSlot() != unlocked) {
            return List.of(Component.translatable("gui.true_backpacks.locked").withStyle(ChatFormatting.GRAY),
                    Component.translatable("gui.true_backpacks.unlock_previous").withStyle(ChatFormatting.DARK_GRAY));
        }
        int cost = BackpackSlots.costOfNext(unlocked);
        boolean affordable = minecraft.player != null
                && (minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel >= cost);
        return List.of(Component.translatable("gui.true_backpacks.unlock_cost", cost)
                        .withStyle(affordable ? ChatFormatting.GREEN : ChatFormatting.RED),
                Component.translatable(affordable ? "gui.true_backpacks.hold_to_unlock" : "gui.true_backpacks.not_enough_levels")
                        .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT
                && hoveredSlot instanceof BackpackMenu.BackpackSlot slot && slot.locked()) {
            if (slot.getContainerSlot() == menu.unlocked() && menu.getCarried().isEmpty()) {
                holding = slot;
                heldTicks = 0;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (holding != null) {
            holding = null;
            heldTicks = 0;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (holding == null) {
            return;
        }
        if (hoveredSlot != holding || !(holding instanceof BackpackMenu.BackpackSlot slot) || !slot.locked()) {
            holding = null;
            heldTicks = 0;
            return;
        }
        if (++heldTicks >= HOLD_TICKS) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.UNLOCK_NEXT);
            holding = null;
            heldTicks = 0;
        }
    }
}
