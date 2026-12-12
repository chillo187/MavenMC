package net.mavenmc.essentials.client.building;

import net.mavenmc.essentials.building.ArmorStandMenu;
import net.mavenmc.essentials.building.ArmorStands;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The armor stand inventory (package B4, owner request 2026-12-12), compact like the player inventory: armor on the
 * left, the stand as a live preview in the middle (follows the mouse, shows every pose change at once), main hand above
 * the off-hand on the right, a button with the pose name below, then the player inventory.
 */
public final class ArmorStandScreen extends AbstractContainerScreen<ArmorStandMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = ArmorStandMenu.INVENTORY_Y + 82;
    private static final int PREVIEW_X0 = 26;
    private static final int PREVIEW_X1 = 150;
    private static final int PREVIEW_Y1 = ArmorStandMenu.TOP + 4 * 18 - 2;
    private static final int BUTTON_Y = PREVIEW_Y1 + 4;

    private Button poseButton;
    private int shownPose = Integer.MIN_VALUE;

    public ArmorStandScreen(ArmorStandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        this.poseButton = addRenderableWidget(Button.builder(poseLabel(), button -> this.minecraft.gameMode
                .handleInventoryButtonClick(this.menu.containerId, ArmorStandMenu.NEXT_POSE))
                .bounds(this.leftPos + 8, this.topPos + BUTTON_Y, WIDTH - 16, 16).build());
        this.shownPose = this.menu.pose();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.menu.pose() != this.shownPose) {
            this.shownPose = this.menu.pose();
            this.poseButton.setMessage(poseLabel());
        }
    }

    private Component poseLabel() {
        int pose = this.menu.pose();
        String id = pose >= 0 && pose < ArmorStands.POSES.size() ? ArmorStands.POSES.get(pose).id() : "custom";
        return Component.translatable("true_essentials.pose", Component.translatable("true_essentials.pose." + id));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;
        panel(graphics, x, y, WIDTH, HEIGHT);
        for (Slot slot : this.menu.slots) {
            slotFrame(graphics, x + slot.x - 1, y + slot.y - 1);
        }
        int x0 = x + PREVIEW_X0;
        int y0 = y + ArmorStandMenu.TOP - 1;
        int x1 = x + PREVIEW_X1;
        int y1 = y + PREVIEW_Y1;
        graphics.fill(x0, y0, x1, y1, 0xFF000000);
        Entity entity = this.minecraft.level == null ? null : this.minecraft.level.getEntity(this.menu.entityId());
        if (entity instanceof ArmorStand stand) {
            InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x0, y0, x1, y1, 30, 0.0625F, mouseX, mouseY, stand);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // Compact: no titles. The gap above the inventory is kept for the sort buttons of the inventory package.
    }

    private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
    }

    private static void slotFrame(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
