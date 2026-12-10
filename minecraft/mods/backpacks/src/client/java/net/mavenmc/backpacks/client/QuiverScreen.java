package net.mavenmc.backpacks.client;

import java.util.List;
import java.util.Optional;
import com.mojang.blaze3d.platform.InputConstants;
import net.mavenmc.backpacks.QuiverMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The quiver's 3 x 3 screen: vanilla's dispenser screen, plus a back arrow at the top left when the quiver was opened
 * from a backpack bay (like "Customise backpack").
 */
public final class QuiverScreen extends DispenserScreen {
    private static final int BACK_X = 8;
    private static final int BACK_Y = 6;
    private final QuiverMenu quiverMenu;

    public QuiverScreen(QuiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.quiverMenu = menu;
    }

    private boolean overBack(double mouseX, double mouseY) {
        int x = leftPos + BACK_X - 2;
        int y = topPos + BACK_Y - 2;
        return quiverMenu.fromBackpack() && mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 11;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (quiverMenu.fromBackpack()) {
            boolean over = overBack(mouseX, mouseY);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BackpackScreen.BACK, leftPos + BACK_X, topPos + BACK_Y, 9, 9,
                    over ? 1.0F : 0.65F);
            if (over) {
                graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.back")), Optional.empty(),
                        mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && overBack(event.x(), event.y())) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, QuiverMenu.BACK);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Screen point of the back arrow (for tests). */
    public int[] backPoint() {
        return new int[] {leftPos + BACK_X + 4, topPos + BACK_Y + 4};
    }
}
