package net.mavenmc.essentials.client.inventory;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Small icon button above an inventory, in the greys of the vanilla container screens. */
final class ActionButton extends AbstractButton {
    static final int SIZE = 11;
    private static final int BORDER = 0xFF373737;
    private static final int FACE = 0xFFC6C6C6;
    private static final int FACE_HOVER = 0xFFFFFFFF;
    private static final int SHADE = 0xFF8B8B8B;

    private final Identifier icon;
    private final Runnable action;
    /** Place relative to the corner of the screen panel. */
    final int offsetX;
    final int offsetY;

    ActionButton(String icon, Component label, int offsetX, int offsetY, Runnable action) {
        super(0, 0, SIZE, SIZE, label);
        this.icon = TrueEssentials.id("inventory/" + icon);
        this.action = action;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        setTooltip(Tooltip.create(label));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        action.run();
    }

    /** Never keeps the focus: a focused widget would hold its tooltip and react to Space and Enter. */
    @Override
    public void setFocused(boolean focused) {
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        graphics.fill(x, y, x + SIZE, y + SIZE, BORDER);
        graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, isHovered() ? FACE_HOVER : FACE);
        graphics.fill(x + 1, y + SIZE - 2, x + SIZE - 1, y + SIZE - 1, SHADE);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x + 1, y + 1, 9, 9);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
