package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.backpacks.BackpackModule;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackpackMenu;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.RenameBackpackPayload;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The backpack screen (rework 2.0; R5 UI overhaul after the owner's reference, Backpacked, in vanilla greys). Panels drawn
 * by {@link BackpackStyle}: the backpack panel with the name in a tab above it (pencil to rename), a toolbar on the
 * right (sort, customise), the three module bays on the left (spec section 13: a click puts the module on the cursor in,
 * the small button beside an installed module takes it out) and the vanilla player inventory below.
 * Locked slots show a lock; holding the left mouse button on the next one (or on a locked bay) for
 * {@link #HOLD_TICKS} ticks unlocks it – the server checks and pays the levels.
 */
public class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
    static final Identifier LOCK = TrueBackpacks.id("container/lock");
    private static final Identifier PENCIL = TrueBackpacks.id("container/pencil");
    private static final Identifier SORT = TrueBackpacks.id("container/sort");
    private static final Identifier CUSTOMISE = TrueBackpacks.id("container/customise");
    static final Identifier BACK = TrueBackpacks.id("container/back");
    private static final Identifier OPEN_MODULE = TrueBackpacks.id("container/open_module");
    /** True Accessories provides the Universal Magnet for the magnet bay (optional integration, spec section 13). */
    private static final boolean ACCESSORIES = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("true_accessories");
    static final int HOLD_TICKS = 20;

    // Layout (relative to leftPos/topPos).
    static final int WIDTH = 176;
    static final int BACKPACK_H = 124;
    static final int INVENTORY_Y = 128;
    static final int INVENTORY_H = 100;
    // Side panels tuck 4 pixels under the backpack panel; their dashed lines enclose only the visible part and keep a
    // gap of at least 2 pixels to every element inside.
    static final int TAB_Y = -21;
    static final int TAB_H = 25;
    static final int TAB_TEXT_Y = -13;
    static final int TOOLBAR_PANEL_X = 172;
    static final int TOOLBAR_PANEL_Y = 8;
    static final int TOOLBAR_PANEL_W = 32;
    static final int TOOLBAR_PANEL_H = 50;
    static final int BUTTON = 16;
    static final int TOOLBAR_X = 180;
    static final int SORT_Y = 16;
    static final int CUSTOMISE_Y = 34;
    static final int MODULE_PANEL_X = -45;
    static final int MODULE_PANEL_Y = 8;
    static final int MODULE_PANEL_W = 49;
    static final int MODULE_PANEL_H = 84;
    static final int BAY = 20;
    static final int BAY_STEP = 24;
    static final int BAY_X = -37;
    static final int BAY_Y = 16;

    private boolean customising;
    private Slot holding;
    /** Module bay being held to unlock, or -1. */
    private int holdingBay = -1;
    private int heldTicks;
    private int lastMouseX;
    private int lastMouseY;
    /** Name shown in the tab (changes right away when renamed). */
    private Component name;
    private EditBox nameBox;

    public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, INVENTORY_Y + INVENTORY_H);
        name = title;
        inventoryLabelX = 8;
        inventoryLabelY = INVENTORY_Y + 6;
    }

    @Override
    protected void init() {
        super.init();
        // Centre everything including the name tab above the panel.
        topPos = (height - (imageHeight - TAB_Y)) / 2 - TAB_Y;
        nameBox = new EditBox(font, leftPos + 20, topPos + TAB_TEXT_Y, WIDTH - 40, 9,
                Component.translatable("gui.true_backpacks.rename"));
        nameBox.setMaxLength(BackpackMenu.MAX_NAME_LENGTH);
        nameBox.setBordered(false);
        nameBox.setTextColor(BackpackStyle.INK);
        nameBox.setVisible(false);
        addRenderableWidget(nameBox);
    }

    // --- geometry ---------------------------------------------------------------------------------------------

    private int tabWidth() {
        int text = editing() ? WIDTH - 40 : font.width(name) + 13;
        return Math.min(WIDTH - 8, Math.max(80, text + 20));
    }

    private int tabX() {
        return leftPos + (WIDTH - tabWidth()) / 2;
    }

    private int nameX() {
        return leftPos + (WIDTH - (font.width(name) + 13)) / 2;
    }

    private int pencilX() {
        return nameX() + font.width(name) + 4;
    }

    private int pencilY() {
        return topPos + TAB_TEXT_Y - 1;
    }

    private static int bayX(int leftPos) {
        return leftPos + BAY_X;
    }

    private static int bayY(int topPos, int bay) {
        return topPos + BAY_Y + bay * BAY_STEP;
    }

    /** Screen points for tests: centre of the pencil, sort and customise buttons, a bay and a slot. */
    public int[] pencilPoint() {
        return new int[] {pencilX() + 4, pencilY() + 4};
    }

    public int[] sortPoint() {
        return new int[] {leftPos + TOOLBAR_X + BUTTON / 2, topPos + SORT_Y + BUTTON / 2};
    }

    public int[] customisePoint() {
        return new int[] {leftPos + TOOLBAR_X + BUTTON / 2, topPos + CUSTOMISE_Y + BUTTON / 2};
    }

    public int[] bayPoint(int bay) {
        return new int[] {bayX(leftPos) + BAY / 2, bayY(topPos, bay) + BAY / 2};
    }

    public int[] slotPoint(int menuSlot) {
        Slot slot = menu.getSlot(menuSlot);
        return new int[] {leftPos + slot.x + 8, topPos + slot.y + 8};
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** The open button beside an installed module with an inventory (quiver, tool belt), or -1. */
    private int openAt(double mouseX, double mouseY) {
        for (BackpackModule module : BackpackModule.values()) {
            if (module.hasInventory() && menu.moduleInstalled(module)
                    && inside(mouseX, mouseY, bayX(leftPos) + BAY + 2, bayY(topPos, module.bay()) + 5, 9, 9)) {
                return module.bay();
            }
        }
        return -1;
    }

    /** The on/off button beside an installed magnet, or -1. */
    private int switchAt(double mouseX, double mouseY) {
        for (BackpackModule module : BackpackModule.values()) {
            if (module.hasSwitch() && menu.moduleInstalled(module)
                    && inside(mouseX, mouseY, bayX(leftPos) + BAY + 2, bayY(topPos, module.bay()) + 5, 9, 9)) {
                return module.bay();
            }
        }
        return -1;
    }

    /** Screen point of an on/off button (for tests). */
    public int[] switchPoint(int bay) {
        return new int[] {bayX(leftPos) + BAY + 6, bayY(topPos, bay) + 9};
    }

    /** Screen point of an open button (for tests). */
    public int[] openPoint(int bay) {
        return new int[] {bayX(leftPos) + BAY + 6, bayY(topPos, bay) + 9};
    }

    private int bayAt(double mouseX, double mouseY) {
        for (int bay = 0; bay < 3; bay++) {
            if (inside(mouseX, mouseY, bayX(leftPos), bayY(topPos, bay), BAY, BAY)) {
                return bay;
            }
        }
        return -1;
    }

    private boolean overSort(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, leftPos + TOOLBAR_X, topPos + SORT_Y, BUTTON, BUTTON);
    }

    private boolean overCustomise(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, leftPos + TOOLBAR_X, topPos + CUSTOMISE_Y, BUTTON, BUTTON);
    }

    private boolean overPencil(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, pencilX() - 2, pencilY() - 2, 13, 13);
    }

    // --- rename -----------------------------------------------------------------------------------------------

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

    private String defaultNameKey() {
        return "item.true_backpacks.leather_backpack";
    }

    // --- drawing ----------------------------------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        int x = leftPos;
        int y = topPos;
        // Side panels and the tab first, so the backpack panel overlaps their inner edges.
        BackpackStyle.panel(graphics, tabX(), y + TAB_Y, tabWidth(), TAB_H,
                tabX() + 5, y + TAB_Y + 5, tabWidth() - 10, -2 - (TAB_Y + 5) + 1);
        BackpackStyle.panel(graphics, x + TOOLBAR_PANEL_X, y + TOOLBAR_PANEL_Y, TOOLBAR_PANEL_W, TOOLBAR_PANEL_H,
                x + TOOLBAR_PANEL_X + 5, y + TOOLBAR_PANEL_Y + 5, TOOLBAR_PANEL_W - 10, TOOLBAR_PANEL_H - 10);
        if (!customising) {
            BackpackStyle.panel(graphics, x + MODULE_PANEL_X, y + MODULE_PANEL_Y, MODULE_PANEL_W, MODULE_PANEL_H,
                    x + MODULE_PANEL_X + 5, y + MODULE_PANEL_Y + 5, -3 - (MODULE_PANEL_X + 5) + 1, MODULE_PANEL_H - 10);
        }
        BackpackStyle.panel(graphics, x, y, WIDTH, BACKPACK_H, false);
        BackpackStyle.vanillaPanel(graphics, x, y + INVENTORY_Y, WIDTH, INVENTORY_H);

        int unlocked = menu.unlocked();
        for (Slot slot : menu.slots) {
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            if (slot instanceof BackpackMenu.BackpackSlot backpackSlot) {
                BackpackStyle.slot(graphics, sx, sy, 18, false);
                if (backpackSlot.locked()) {
                    boolean next = slot.getContainerSlot() == unlocked;
                    graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, next ? 0x14000000 : 0x30000000);
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOCK, sx + 1, sy + 1, 16, 16, next ? 0.85F : 0.35F);
                }
            } else if (!(slot instanceof BackpackMenu.ModuleSlot)) {
                BackpackStyle.vanillaSlot(graphics, sx, sy);
            }
        }
        extractToolbar(graphics, customising ? -1 : mouseX, customising ? -1 : mouseY);
        if (!customising) {
            extractBays(graphics, mouseX, mouseY);
        }
    }

    private void extractToolbar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int bx = leftPos + TOOLBAR_X;
        BackpackStyle.button(graphics, bx, topPos + SORT_Y, BUTTON, BUTTON, overSort(mouseX, mouseY), false);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SORT, bx + 3, topPos + SORT_Y + 2, 11, 11);
        BackpackStyle.button(graphics, bx, topPos + CUSTOMISE_Y, BUTTON, BUTTON, overCustomise(mouseX, mouseY), customising);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CUSTOMISE, bx + 3, topPos + CUSTOMISE_Y + 2, 11, 11);
    }

    /**
     * The three bays (Magnet, Tool belt, Quiver): locked – padlock (hold to unlock); unlocked and empty – the module
     * item's texture faded (Universal Magnet, Tool Belt, Quiver); installed – the module item itself lies in the bay
     * (drawn by its slot, like equipment) with a take-out button beside it.
     */
    private void extractBays(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int hovered = bayAt(mouseX, mouseY);
        int hoveredOpen = openAt(mouseX, mouseY);
        int hoveredSwitch = switchAt(mouseX, mouseY);
        for (BackpackModule module : BackpackModule.values()) {
            int x = bayX(leftPos);
            int y = bayY(topPos, module.bay());
            BackpackStyle.slot(graphics, x, y, BAY, hovered == module.bay());
            Identifier icon = TrueBackpacks.id("container/" + module.id());
            if (!menu.bayUnlocked(module)) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LOCK, x + 2, y + 2, 16, 16, 0.55F);
                if (holdingBay == module.bay() && heldTicks > 0) {
                    int h = Math.min(BAY - 2, heldTicks * (BAY - 2) / HOLD_TICKS);
                    BackpackStyle.holdFill(graphics, x + 1, y + BAY - 1 - h, x + BAY - 1, y + BAY - 1);
                }
            } else if (menu.moduleInstalled(module)) {
                if (module.hasInventory()) {
                    int bx = x + BAY + 2;
                    int by = y + 5;
                    if (hoveredOpen == module.bay()) {
                        graphics.fill(bx - 1, by - 1, bx + 10, by + 10, 0x30FFFFFF);
                    }
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, OPEN_MODULE, bx, by, 9, 9);
                } else if (module.hasSwitch()) {
                    // The magnet keeps its on/off lamp (owner 2026-12-11), so it can stay installed while off.
                    int bx = x + BAY + 2;
                    int by = y + 5;
                    if (hoveredSwitch == module.bay()) {
                        graphics.fill(bx - 1, by - 1, bx + 10, by + 10, 0x30FFFFFF);
                    }
                    BackpackStyle.lamp(graphics, bx + 2, by + 2, menu.moduleSwitchedOn(module));
                }
            } else {
                boolean usable = module != BackpackModule.MAGNET || ACCESSORIES;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x + 2, y + 2, 16, 16, usable ? 0.3F : 0.12F);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!editing()) {
            graphics.text(font, name, nameX() - leftPos, TAB_TEXT_Y, BackpackStyle.INK, false);
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
        // Hold-to-unlock fill, drawn over the slot contents (locked slots have no hover highlight).
        if (holding != null && heldTicks > 0) {
            int h = Math.min(16, heldTicks * 16 / HOLD_TICKS);
            BackpackStyle.holdFill(graphics, holding.x, holding.y + 16 - h, holding.x + 16, holding.y + 16);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        // "Customise backpack" covers the bays, so the module items must not float beside it.
        menu.modulesHidden = customising;
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (!editing()) {
            if (overPencil(mouseX, mouseY)) {
                graphics.fill(pencilX() - 1, pencilY() - 1, pencilX() + 10, pencilY() + 10, 0x30FFFFFF);
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PENCIL, pencilX(), pencilY(), 9, 9);
        }
        if (customising) {
            CustomiseView.extract(this, graphics, mouseX, mouseY);
            return;
        }
        Component tip = null;
        if (overPencil(mouseX, mouseY) && !editing()) {
            tip = Component.translatable("gui.true_backpacks.rename");
        } else if (overSort(mouseX, mouseY)) {
            tip = Component.translatable("gui.true_backpacks.sort");
        } else if (overCustomise(mouseX, mouseY)) {
            tip = Component.translatable("gui.true_backpacks.customise");
        }
        if (tip != null) {
            graphics.setTooltipForNextFrame(font, List.of(tip), Optional.empty(), mouseX, mouseY);
        }
        int bay = bayAt(mouseX, mouseY);
        if (bay >= 0 && menu.getCarried().isEmpty() && !menu.moduleInstalled(BackpackModule.values()[bay])) {
            graphics.setTooltipForNextFrame(font, bayTooltip(BackpackModule.values()[bay]), Optional.empty(), mouseX, mouseY);
        } else if (switchAt(mouseX, mouseY) >= 0) {
            boolean on = menu.moduleSwitchedOn(BackpackModule.values()[switchAt(mouseX, mouseY)]);
            graphics.setTooltipForNextFrame(font, List.of(
                    Component.translatable(on ? "gui.true_backpacks.module.on" : "gui.true_backpacks.module.off")
                            .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED),
                    Component.translatable("gui.true_backpacks.module.switch").withStyle(ChatFormatting.DARK_GRAY)),
                    Optional.empty(), mouseX, mouseY);
        } else if (openAt(mouseX, mouseY) >= 0) {
            graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.module.open")),
                    Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (customising && mouseY < topPos + BACKPACK_H) {
            return;
        }
        if (hoveredSlot instanceof BackpackMenu.ModuleSlot slot && !slot.hasItem()) {
            return; // the bay tooltip is set in extractRenderState; an installed module shows its own item tooltip
        }
        if (hoveredSlot instanceof BackpackMenu.BackpackSlot slot && slot.locked() && menu.getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(font, lockTooltip(slot), Optional.empty(), mouseX, mouseY);
            return;
        }
        super.extractTooltip(graphics, mouseX, mouseY);
    }

    private List<Component> bayTooltip(BackpackModule module) {
        Component title = Component.translatable("module.true_backpacks." + module.id()).withStyle(ChatFormatting.YELLOW);
        Component item = Component.translatable("module.true_backpacks." + module.id() + ".item");
        if (!menu.bayUnlocked(module)) {
            boolean affordable = minecraft.player != null && (minecraft.player.hasInfiniteMaterials()
                    || minecraft.player.experienceLevel >= BackpackModule.COST);
            return List.of(title,
                    Component.translatable("gui.true_backpacks.module.unlock", item).withStyle(ChatFormatting.GRAY),
                    Component.translatable("gui.true_backpacks.unlock_cost", BackpackModule.COST)
                            .withStyle(affordable ? ChatFormatting.GREEN : ChatFormatting.RED),
                    Component.translatable(affordable ? "gui.true_backpacks.hold_to_unlock" : "gui.true_backpacks.not_enough_levels")
                            .withStyle(ChatFormatting.GRAY));
        }
        if (menu.moduleInstalled(module)) {
            return List.of(title, menu.moduleSlot(module).getItem().getHoverName().copy().withStyle(ChatFormatting.WHITE),
                    Component.translatable("module.true_backpacks." + module.id() + ".description").withStyle(ChatFormatting.GRAY),
                    Component.translatable("gui.true_backpacks.module.installed").withStyle(ChatFormatting.GREEN));
        }
        if (module == BackpackModule.MAGNET && !ACCESSORIES) {
            return List.of(title,
                    Component.translatable("gui.true_backpacks.module.requires_accessories").withStyle(ChatFormatting.RED));
        }
        return List.of(title, Component.translatable("gui.true_backpacks.module.empty", item).withStyle(ChatFormatting.GRAY));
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

    // --- input ------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (editing()) {
            if (inside(event.x(), event.y(), nameBox.getX(), nameBox.getY() - 2, nameBox.getWidth(), nameBox.getHeight() + 4)) {
                return super.mouseClicked(event, doubleClick);
            }
            finishRename(true);
            return true;
        }
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        if (customising) {
            if (left && overCustomise(event.x(), event.y())) {
                customising = false;
                return true;
            }
            if (event.y() < topPos + BACKPACK_H && event.y() >= topPos) {
                if (left) {
                    CustomiseView.click(this, event.x(), event.y());
                }
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (left) {
            if (overPencil(event.x(), event.y())) {
                startRename();
                return true;
            }
            if (overCustomise(event.x(), event.y())) {
                customising = true;
                return true;
            }
            if (overSort(event.x(), event.y())) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.SORT);
                return true;
            }
            int switched = switchAt(event.x(), event.y());
            if (switched >= 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.SWITCH_MODULE + switched);
                return true;
            }
            int open = openAt(event.x(), event.y());
            if (open >= 0) {
                CursorKeeper.remember(minecraft);
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.OPEN_MODULE + open);
                return true;
            }
            // Locked bays unlock by holding; unlocked bays are ordinary slots (drag and drop).
            int bay = bayAt(event.x(), event.y());
            if (bay >= 0 && !menu.bayUnlocked(BackpackModule.values()[bay])) {
                holdingBay = bay;
                heldTicks = 0;
                return true;
            }
            if (hoveredSlot instanceof BackpackMenu.BackpackSlot slot && slot.locked()) {
                if (slot.getContainerSlot() == menu.unlocked() && menu.getCarried().isEmpty()) {
                    holding = slot;
                    heldTicks = 0;
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (holding != null || holdingBay >= 0) {
            holding = null;
            holdingBay = -1;
            heldTicks = 0;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (customising && event.isEscape()) {
            customising = false;
            return true;
        }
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
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        return super.hasClickedOutside(mouseX, mouseY, left, top)
                && !inside(mouseX, mouseY, leftPos + MODULE_PANEL_X, topPos + MODULE_PANEL_Y, MODULE_PANEL_W, MODULE_PANEL_H)
                && !inside(mouseX, mouseY, leftPos + TOOLBAR_PANEL_X, topPos + TOOLBAR_PANEL_Y, TOOLBAR_PANEL_W, TOOLBAR_PANEL_H)
                && !inside(mouseX, mouseY, tabX(), topPos + TAB_Y, tabWidth(), TAB_H);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (holdingBay >= 0) {
            if (bayAt(lastMouseX, lastMouseY) != holdingBay
                    || menu.bayUnlocked(BackpackModule.values()[holdingBay])) {
                holdingBay = -1;
                heldTicks = 0;
            } else if (++heldTicks >= HOLD_TICKS) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.UNLOCK_BAY + holdingBay);
                holdingBay = -1;
                heldTicks = 0;
            }
            return;
        }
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

    // --- access for CustomiseView -------------------------------------------------------------------------------

    int left() {
        return leftPos;
    }

    int top() {
        return topPos;
    }

    Font textFont() {
        return font;
    }

    void closeCustomise() {
        customising = false;
    }

    void chooseDesign(BackpackDesign design) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BackpackMenu.SET_DESIGN + design.ordinal());
    }

    /** Whether the customise view is open (for tests). */
    public boolean isCustomising() {
        return customising;
    }
}
