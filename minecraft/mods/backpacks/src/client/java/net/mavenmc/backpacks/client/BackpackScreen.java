package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.mavenmc.backpacks.BackpackMenu;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.RenameBackpackPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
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
 * adapted: a pencil after the name renames the backpack, a sort button sits top right (R2). Locked slots show a lock; hovering the next one shows its cost, and holding the left mouse button on it
 * for {@link #HOLD_TICKS} ticks unlocks it (the server checks and pays the levels).
 */
public class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
    /** Vanilla's chest background, referenced by id (not copied). */
    private static final Identifier CONTAINER_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier LOCK = TrueBackpacks.id("container/lock");
    private static final Identifier PENCIL = TrueBackpacks.id("container/pencil");
    private static final Identifier SORT = TrueBackpacks.id("container/sort");
    /** Sort button, top right of the backpack area (relative to the screen). */
    public static final int SORT_X = 176 - 7 - 12;
    public static final int SORT_Y = 4;
    static final int HOLD_TICKS = 20;
    private static final int ROWS = BackpackSlots.ROWS;

    private Slot holding;
    private int heldTicks;
    /** Name shown in the title (changes right away when renamed). */
    private Component name;
    private EditBox nameBox;

    public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 114 + ROWS * 18);
        inventoryLabelY = imageHeight - 94;
        name = title;
    }

    @Override
    protected void init() {
        super.init();
        nameBox = new EditBox(font, leftPos + titleLabelX - 1, topPos + 3, SORT_X - titleLabelX - 4, 12,
                Component.translatable("gui.true_backpacks.rename"));
        nameBox.setMaxLength(BackpackMenu.MAX_NAME_LENGTH);
        nameBox.setVisible(false);
        addRenderableWidget(nameBox);
    }

    /** Pencil position (screen coordinates), right after the name. */
    private int pencilX() {
        return leftPos + titleLabelX + font.width(name) + 3;
    }

    private int pencilY() {
        return topPos + titleLabelY - 1;
    }

    private boolean editing() {
        return nameBox != null && nameBox.visible;
    }

    private void startRename() {
        // A backpack without a custom name starts with an empty box, so typing doesn't append to "Backpack".
        String current = name.getString();
        nameBox.setValue(current.equals(Component.translatable(defaultNameKey()).getString()) ? "" : current);
        nameBox.moveCursorToEnd(false);
        nameBox.setVisible(true);
        setFocused(nameBox);
        nameBox.setFocused(true);
    }

    private void finishRename(boolean save) {
        if (save) {
            String value = nameBox.getValue().strip();
            ClientPlayNetworking.send(new RenameBackpackPayload(value));
            name = value.isEmpty() ? Component.translatable(defaultNameKey()) : Component.literal(value);
        }
        nameBox.setFocused(false);
        nameBox.setVisible(false);
        setFocused(null);
    }

    /** Item name of the open backpack, shown when the custom name is removed. */
    private String defaultNameKey() {
        return "item.true_backpacks.leather_backpack";
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!editing()) {
            graphics.text(font, name, titleLabelX, titleLabelY, 0xFF404040, false);
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (!editing()) {
            boolean overPencil = inside(mouseX, mouseY, pencilX() - 1, pencilY() - 1, 11, 11);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PENCIL, pencilX(), pencilY(), 9, 9, overPencil ? 1.0F : 0.6F);
            if (overPencil) {
                graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.rename")),
                        java.util.Optional.empty(), mouseX, mouseY);
            }
        }
        int sx = leftPos + SORT_X;
        int sy = topPos + SORT_Y;
        boolean overSort = inside(mouseX, mouseY, sx, sy, 12, 12);
        if (overSort) {
            graphics.fill(sx, sy, sx + 12, sy + 12, 0x40FFFFFF);
            graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.sort")),
                    java.util.Optional.empty(), mouseX, mouseY);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SORT, sx, sy, 11, 11);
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
        if (editing()) {
            if (inside(event.x(), event.y(), nameBox.getX(), nameBox.getY(), nameBox.getWidth(), nameBox.getHeight())) {
                return super.mouseClicked(event, doubleClick);
            }
            finishRename(true);
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (inside(event.x(), event.y(), pencilX() - 1, pencilY() - 1, 11, 11)) {
                startRename();
                return true;
            }
            if (inside(event.x(), event.y(), leftPos + SORT_X, topPos + SORT_Y, 12, 12)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.SORT);
                return true;
            }
        }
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
    public boolean keyPressed(KeyEvent event) {
        if (editing()) {
            if (event.isEscape()) {
                finishRename(false);
                return true;
            }
            if (event.isConfirmation()) {
                finishRename(true);
                return true;
            }
            return nameBox.keyPressed(event) || nameBox.canConsumeInput();
        }
        return super.keyPressed(event);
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
