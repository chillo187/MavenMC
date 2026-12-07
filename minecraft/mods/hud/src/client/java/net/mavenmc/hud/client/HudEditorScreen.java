package net.mavenmc.hud.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.LayoutMath;
import net.mavenmc.hud.layout.ModuleLayout;
import net.mavenmc.hud.layout.Snapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * HUD editor (spec E1–E4, layout after the owner's mock-up 2026-12-03): darkened game with a dotted grid; every
 * module is a coloured box with its name and an eye to show or hide it. Drag with the left mouse button (snaps to
 * screen edges, centre, grid lines and other modules; Shift = free), mouse wheel changes the size, right click
 * resets one module. Changes are saved when the editor closes.
 *
 * <p>The dragged position is taken from the mouse position of every frame (not from drag events), so dragging
 * works the same with every input setup.
 */
public final class HudEditorScreen extends Screen {
    private static final int[] COLORS = {0xFFE86A6A, 0xFF6AD26A, 0xFF7B7BEB, 0xFFE8C04A, 0xFFC27BE8, 0xFF4AC8D8, 0xFFE8964A};
    private static final int HIDDEN_COLOR = 0xFF808080;
    private static final int DIM = 0x70000000;
    private static final int GRID = 0x60FFFFFF;
    private static final int HINT_COLOR = 0xFFE0E0E0;
    private static final int EYE_WIDTH = 9;
    private static final int EYE_HEIGHT = 5;
    private static final int SCALE_STEP = 10;
    /** 26.3 uses SDL mouse button numbers (left = 1, right = 3), not GLFW (0/1): always use the constants. */
    private static final int BUTTON_LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int BUTTON_RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

    private final Screen parent;
    private HudConfig draft;
    private final Set<String> edited = new HashSet<>();

    private HudModule dragging;
    private int grabX;
    private int grabY;
    private boolean freeDrag;

    public HudEditorScreen(Screen parent) {
        super(Component.translatable("true_hud.editor.title"));
        this.parent = parent;
        this.draft = TrueHudClient.config();
    }

    @Override
    protected void init() {
        // Top centre under the hint: the corners stay free for modules (e.g. the Potion HUD top right).
        int buttonWidth = 80;
        this.addRenderableWidget(Button.builder(Component.translatable("true_hud.editor.reset_all"), button -> this.resetAll())
                .bounds(this.width / 2 - buttonWidth - 2, 32, buttonWidth, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 + 2, 32, buttonWidth, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- geometry ----

    private boolean showsContent(HudModule module, ModuleLayout layout) {
        return layout.visible() && this.minecraft.player != null && module.hasContent(this.minecraft);
    }

    /** Smallest editor box: room for the eye. */
    private static final int MIN_BOX_WIDTH = EYE_WIDTH + 8;
    private static final int MIN_BOX_HEIGHT = 12;

    /** Whether the module name fits into its box next to the eye; otherwise it is shown on hover only. */
    private boolean nameFits(HudModule module, LayoutMath.Rect rect) {
        return this.font.width(module.name()) + EYE_WIDTH + 10 <= rect.width() && rect.height() >= 12;
    }

    private LayoutMath.Rect bounds(HudModule module) {
        ModuleLayout layout = HudModules.layout(this.draft, module);
        // The box has the module's real size (also while it has nothing to show, e.g. a full stamina wheel), so
        // modules placed side by side in the game do not overlap in the editor. Same box whether shown or hidden,
        // so the eye stays under the mouse when it is clicked.
        int boxWidth = this.minecraft.player != null ? module.width(this.minecraft) : 0;
        int boxHeight = this.minecraft.player != null ? module.height(this.minecraft) : 0;
        float factor = LayoutMath.scaleFactor(this.draft.hudScale(), layout.scale());
        int width = Math.max(LayoutMath.scaled(boxWidth + 2 * HudRenderer.PADDING, factor), MIN_BOX_WIDTH);
        int height = Math.max(LayoutMath.scaled(boxHeight + 2 * HudRenderer.PADDING, factor), MIN_BOX_HEIGHT);
        return LayoutMath.place(layout.anchor(), layout.offsetX(), layout.offsetY(), width, height, this.width, this.height);
    }

    /** Screen box of a module in the editor (for the client game test). */
    public LayoutMath.Rect boundsOf(String moduleId) {
        return HudModules.find(moduleId).map(this::bounds).orElseThrow();
    }

    /** Eye of a module in the editor (for the client game test). */
    public LayoutMath.Rect eyeOf(String moduleId) {
        return eye(boundsOf(moduleId));
    }

    /** Layout being edited (for the client game test). */
    public ModuleLayout draftLayout(String moduleId) {
        return HudModules.layout(this.draft, HudModules.find(moduleId).orElseThrow());
    }

    private static LayoutMath.Rect eye(LayoutMath.Rect box) {
        return new LayoutMath.Rect(box.right() - EYE_WIDTH - 3, box.y() + 3, EYE_WIDTH, EYE_HEIGHT);
    }

    /** Topmost module under the mouse (drawn last = on top). */
    private HudModule moduleAt(double mouseX, double mouseY) {
        List<HudModule> all = HudModules.all();
        for (int i = all.size() - 1; i >= 0; i--) {
            if (bounds(all.get(i)).contains(mouseX, mouseY)) {
                return all.get(i);
            }
        }
        return null;
    }

    private void setLayout(HudModule module, ModuleLayout layout) {
        this.draft = this.draft.withLayout(module.id(), layout);
        this.edited.add(module.id());
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        HudModule module = moduleAt(event.x(), event.y());
        if (module == null) {
            return false;
        }
        LayoutMath.Rect rect = bounds(module);
        ModuleLayout layout = HudModules.layout(this.draft, module);
        if (event.button() == BUTTON_RIGHT) {
            setLayout(module, module.defaultLayout().withVisible(layout.visible()));
            return true;
        }
        if (event.button() != BUTTON_LEFT) {
            return false;
        }
        LayoutMath.Rect eye = eye(rect);
        if (new LayoutMath.Rect(eye.x() - 2, eye.y() - 2, eye.width() + 4, eye.height() + 4).contains(event.x(), event.y())) {
            setLayout(module, layout.withVisible(!layout.visible()));
            return true;
        }
        this.dragging = module;
        this.grabX = (int) event.x() - rect.x();
        this.grabY = (int) event.y() - rect.y();
        this.freeDrag = event.hasShiftDown();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging != null) {
            this.freeDrag = event.hasShiftDown();
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragging != null && event.button() == BUTTON_LEFT) {
            moveDragged((int) event.x(), (int) event.y());
            this.dragging = null;
            return true;
        }
        return super.mouseReleased(event);
    }

    /** Moves the dragged module so that the grabbed point is under the mouse. */
    private void moveDragged(int mouseX, int mouseY) {
        LayoutMath.Rect rect = bounds(this.dragging);
        int x = mouseX - this.grabX;
        int y = mouseY - this.grabY;
        LayoutMath.Rect target;
        if (this.freeDrag) {
            target = new LayoutMath.Rect(Math.clamp(x, 0, Math.max(0, this.width - rect.width())),
                    Math.clamp(y, 0, Math.max(0, this.height - rect.height())), rect.width(), rect.height());
        } else {
            List<LayoutMath.Rect> others = new ArrayList<>();
            for (HudModule other : HudModules.all()) {
                if (other != this.dragging && HudModules.layout(this.draft, other).visible()) {
                    others.add(bounds(other));
                }
            }
            target = Snapping.snap(x, y, rect.width(), rect.height(), this.width, this.height, others);
        }
        if (target.x() == rect.x() && target.y() == rect.y()) {
            return;
        }
        LayoutMath.Position position = LayoutMath.fromRect(target.x(), target.y(), target.width(), target.height(),
                this.width, this.height);
        ModuleLayout layout = HudModules.layout(this.draft, this.dragging);
        setLayout(this.dragging, layout.withPosition(position.anchor(), position.offsetX(), position.offsetY()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        HudModule module = moduleAt(mouseX, mouseY);
        if (module == null || scrollY == 0) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        // Keep the module's centre in place while it grows or shrinks.
        LayoutMath.Rect before = bounds(module);
        ModuleLayout layout = HudModules.layout(this.draft, module);
        setLayout(module, layout.withScale(layout.scale() + (scrollY > 0 ? SCALE_STEP : -SCALE_STEP)));
        LayoutMath.Rect after = bounds(module);
        int x = before.x() + before.width() / 2 - after.width() / 2;
        int y = before.y() + before.height() / 2 - after.height() / 2;
        LayoutMath.Position position = LayoutMath.fromRect(
                Math.clamp(x, 0, Math.max(0, this.width - after.width())),
                Math.clamp(y, 0, Math.max(0, this.height - after.height())), after.width(), after.height(), this.width, this.height);
        setLayout(module, HudModules.layout(this.draft, module).withPosition(position.anchor(), position.offsetX(), position.offsetY()));
        return true;
    }

    private void resetAll() {
        for (HudModule module : HudModules.all()) {
            ModuleLayout current = HudModules.layout(this.draft, module);
            setLayout(module, module.defaultLayout().withVisible(current.visible()));
        }
    }

    @Override
    public void onClose() {
        if (!this.edited.isEmpty()) {
            // Write only the edited module layouts onto the current config (keeps changes made meanwhile).
            HudConfig merged = TrueHudClient.config();
            for (String id : this.edited) {
                merged = merged.withLayout(id, this.draft.modules().get(id));
            }
            TrueHudClient.managedConfig().save(merged).ifPresent(reason ->
                    TrueHudClient.LOGGER.error("[{}] Cannot save the HUD layout: {}", TrueHudClient.MOD_ID, reason));
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    // ---- drawing ----

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // In a world the game stays visible (darkened) behind the editor; on the title screen use the normal one.
        if (this.minecraft.level == null) {
            super.extractBackground(graphics, mouseX, mouseY, delta);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (this.dragging != null) {
            moveDragged(mouseX, mouseY);
        }
        if (this.minecraft.level != null) {
            graphics.fill(0, 0, this.width, this.height, DIM);
        }
        drawGrid(graphics);

        HudModule hovered = this.dragging != null ? this.dragging : moduleAt(mouseX, mouseY);
        List<HudModule> all = HudModules.all();
        for (int i = 0; i < all.size(); i++) {
            HudModule module = all.get(i);
            ModuleLayout layout = HudModules.layout(this.draft, module);
            LayoutMath.Rect rect = bounds(module);
            int color = layout.visible() ? COLORS[i % COLORS.length] : HIDDEN_COLOR;
            if (showsContent(module, layout)) {
                HudRenderer.draw(graphics, this.minecraft, module, layout, this.draft.hudScale(), this.width, this.height);
            }
            int fillAlpha = module == hovered ? 0x70 : 0x50;
            graphics.fill(rect.x(), rect.y(), rect.right(), rect.bottom(), fillAlpha << 24 | color & 0xFFFFFF);
            graphics.outline(rect.x(), rect.y(), rect.width(), rect.height(), color);
            int textColor = layout.visible() ? 0xFFFFFFFF : 0xFFB0B0B0;
            boolean nameInside = nameFits(module, rect);
            if (nameInside) {
                graphics.centeredText(this.font, module.name(), rect.x() + (rect.width() - EYE_WIDTH - 4) / 2,
                        rect.y() + (rect.height() - 8) / 2, textColor);
            }
            drawEye(graphics, eye(rect), layout.visible());
            if (module == hovered) {
                // Small boxes show their name only here, above (or below) the box, together with the size.
                String label = (nameInside ? "" : module.name().getString() + " · ") + layout.scale() + " %";
                int labelY = rect.y() >= 12 ? rect.y() - 11 : rect.bottom() + 2;
                int labelWidth = this.font.width(label);
                int labelX = Math.clamp(rect.x(), 0, Math.max(0, this.width - labelWidth - 2));
                graphics.fill(labelX - 1, labelY - 1, labelX + labelWidth + 1, labelY + 9, 0xC0000000);
                graphics.text(this.font, label, labelX, labelY, 0xFFFFFFFF, true);
            }
        }
        graphics.centeredText(this.font, this.title, this.width / 2, 8, HINT_COLOR);
        graphics.centeredText(this.font, Component.translatable("true_hud.editor.hint"), this.width / 2, 20, HINT_COLOR);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** Dotted lines at one and two thirds of the screen: the grid the modules snap to. */
    private void drawGrid(GuiGraphicsExtractor graphics) {
        for (int line : Snapping.gridLines(this.width)) {
            for (int y = 0; y < this.height; y += 4) {
                graphics.fill(line, y, line + 1, y + 2, GRID);
            }
        }
        for (int line : Snapping.gridLines(this.height)) {
            for (int x = 0; x < this.width; x += 4) {
                graphics.fill(x, line, x + 2, line + 1, GRID);
            }
        }
    }

    /** A small eye: open and light blue when the module is shown, grey and crossed out when hidden. */
    private static void drawEye(GuiGraphicsExtractor graphics, LayoutMath.Rect eye, boolean open) {
        int x = eye.x();
        int y = eye.y();
        int color = open ? 0xFF5AD2F0 : 0xFF9A9A9A;
        graphics.fill(x + 2, y, x + 7, y + 1, color);
        graphics.fill(x + 1, y + 1, x + 8, y + 2, color);
        graphics.fill(x, y + 2, x + 9, y + 3, color);
        graphics.fill(x + 1, y + 3, x + 8, y + 4, color);
        graphics.fill(x + 2, y + 4, x + 7, y + 5, color);
        graphics.fill(x + 4, y + 1, x + 5, y + 4, 0xFF1A1A1A);
        graphics.fill(x + 3, y + 2, x + 6, y + 3, 0xFF1A1A1A);
        if (!open) {
            for (int i = 0; i < 7; i++) {
                graphics.fill(x + 1 + i, y + 5 - i * 6 / 7, x + 2 + i, y + 6 - i * 6 / 7, 0xFFE04040);
            }
        }
    }
}
