package net.mavenmc.backpacks.client;

import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackpackItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * "Backpack unlocked!" toast (owner request 2026-12-09), drawn like the vanilla advancement toast: same background
 * sprite, yellow title, the design's name below and the backpack in that design as the icon.
 */
public final class DesignUnlockedToast implements Toast {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("toast/advancement");
    private static final long DISPLAY_TIME = 5000L;

    private final ItemStack icon;
    private final Component name;
    private Visibility visibility = Visibility.SHOW;

    public DesignUnlockedToast(BackpackDesign design) {
        this.icon = new ItemStack(BackpackItems.get(design));
        this.name = Component.translatable("toast.true_backpacks.design",
                Component.translatable("design.true_backpacks." + design.id()));
    }

    @Override
    public Visibility getWantedVisibility() {
        return visibility;
    }

    @Override
    public void update(ToastManager manager, long visibleTime) {
        visibility = visibleTime >= DISPLAY_TIME * manager.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long visibleTime) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, width(), height());
        graphics.text(font, Component.translatable("toast.true_backpacks.unlocked"), 30, 7, 0xFFFFFF00, false);
        graphics.text(font, name, 30, 18, 0xFFFFFFFF, false);
        graphics.item(icon, 8, 8);
    }
}
