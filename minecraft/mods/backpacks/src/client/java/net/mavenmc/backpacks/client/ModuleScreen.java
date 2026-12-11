package net.mavenmc.backpacks.client;

import java.util.List;
import java.util.Optional;
import com.mojang.blaze3d.platform.InputConstants;
import net.mavenmc.backpacks.ModuleMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The 3 x 3 screen of a quiver or tool belt: vanilla's dispenser screen, plus a back arrow at the top left when it was
 * opened from a backpack bay (like "Customise backpack") and the eye button at the top right.
 */
public final class ModuleScreen extends DispenserScreen {
    private static final int BACK_X = 8;
    private static final int BACK_Y = 6;
    private static final net.minecraft.resources.Identifier EYE_OPEN = net.mavenmc.backpacks.TrueBackpacks.id("container/eye_open");
    private static final net.minecraft.resources.Identifier EYE_CLOSED = net.mavenmc.backpacks.TrueBackpacks.id("container/eye_closed");
    private static final int EYE_X = 159;
    private static final int EYE_Y = 6;
    private final ModuleMenu quiverMenu;

    public ModuleScreen(ModuleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.quiverMenu = menu;
    }

    private boolean overBack(double mouseX, double mouseY) {
        int x = leftPos + BACK_X - 2;
        int y = topPos + BACK_Y - 2;
        return quiverMenu.fromBackpack() && mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 11;
    }

    private boolean overEye(double mouseX, double mouseY) {
        int x = leftPos + EYE_X - 2;
        int y = topPos + EYE_Y - 2;
        return mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 13;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        // Eye button: show or hide the displayed items (tools at the belt, arrows in the quiver) for all players.
        boolean hidden = quiverMenu.displayHidden();
        boolean overEye = overEye(mouseX, mouseY);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, hidden ? EYE_CLOSED : EYE_OPEN, leftPos + EYE_X, topPos + EYE_Y,
                9, 9, overEye ? 1.0F : 0.65F);
        if (overEye) {
            graphics.setTooltipForNextFrame(font, List.of(
                    Component.translatable(hidden ? "gui.true_backpacks.module.hidden" : "gui.true_backpacks.module.shown"),
                    Component.translatable("gui.true_backpacks.module.switch").withStyle(net.minecraft.ChatFormatting.DARK_GRAY)),
                    Optional.empty(), mouseX, mouseY);
        }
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
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && overEye(event.x(), event.y())) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ModuleMenu.TOGGLE_HIDDEN);
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && overBack(event.x(), event.y())) {
            CursorKeeper.remember(minecraft);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ModuleMenu.BACK);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Screen point of the eye button (for tests). */
    public int[] eyePoint() {
        return new int[] {leftPos + EYE_X + 4, topPos + EYE_Y + 4};
    }

    /** Screen point of the back arrow (for tests). */
    public int[] backPoint() {
        return new int[] {leftPos + BACK_X + 4, topPos + BACK_Y + 4};
    }
}
