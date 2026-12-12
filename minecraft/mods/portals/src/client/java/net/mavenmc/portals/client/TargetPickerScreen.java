package net.mavenmc.portals.client;

import java.util.List;
import java.util.function.Consumer;
import net.mavenmc.portals.destination.Target;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * A list of targets to click (TP6a): the named portals to add to a hub, and the hub's targets when a player stands in it
 * (title and action differ). Paged with ▲ ▼ when the list is long.
 */
class TargetPickerScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int PAD = 10;
    private static final int ROW = 22;
    private static final int VISIBLE = 8;
    private static final int TEXT = 0xFF404040;

    private final Screen parent;
    private final List<Target> targets;
    private final Consumer<Target> onPick;
    private int scroll;
    private int left;
    private int top;
    private int boxHeight;

    TargetPickerScreen(Screen parent, List<Target> targets, Consumer<Target> onPick) {
        this(Component.translatable("true_portals.network.pick_title"), parent, targets, onPick);
    }

    TargetPickerScreen(Component title, Screen parent, List<Target> targets, Consumer<Target> onPick) {
        super(title);
        this.parent = parent;
        this.targets = targets;
        this.onPick = onPick;
    }

    @Override
    protected void init() {
        int rows = Math.min(VISIBLE, Math.max(1, targets.size()));
        this.boxHeight = 24 + rows * ROW + (targets.size() > VISIBLE ? 22 : 0) + 30;
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - boxHeight) / 2;
        int x = this.left + PAD;
        int inner = WIDTH - 2 * PAD;
        int y = this.top + 24;
        for (int row = 0; row < VISIBLE && row + scroll < targets.size(); row++) {
            Target target = targets.get(row + scroll);
            this.addRenderableWidget(Button.builder(HubTargetsScreen.describe(target), b -> {
                this.minecraft.gui.setScreen(parent);
                onPick.accept(target);
            }).bounds(x, y + row * ROW, inner, 20).build());
        }
        y += rows * ROW;
        if (targets.size() > VISIBLE) {
            Button up = Button.builder(Component.literal("▲"), b -> {
                scroll = Math.max(0, scroll - VISIBLE);
                this.rebuildWidgets();
            }).bounds(x, y, 20, 20).build();
            up.active = scroll > 0;
            Button down = Button.builder(Component.literal("▼"), b -> {
                scroll = Math.min(targets.size() - 1, scroll + VISIBLE);
                this.rebuildWidgets();
            }).bounds(x + 24, y, 20, 20).build();
            down.active = scroll + VISIBLE < targets.size();
            this.addRenderableWidget(up);
            this.addRenderableWidget(down);
            y += 22;
        }
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose())
                .bounds(this.left + (WIDTH - 100) / 2, y + 6, 100, 20).build());
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + boxHeight);
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 9, TEXT);
        if (targets.isEmpty()) {
            PortalEditorScreen.centered(graphics, this.font, Component.translatable("true_portals.network.none_named"), this.left + WIDTH / 2,
                    this.top + 30, TEXT);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
