package net.mavenmc.portals.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.editor.SetFrequencyPayload;
import net.mavenmc.portals.editor.SetLabelPayload;
import net.mavenmc.portals.editor.SetPortalColorPayload;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Portal designer (TP8d, owner concept 2026-12-12): opened by right-clicking a portal with the Portal Stick. In the
 * middle a live preview of the portal (front view, or top view for a lying portal, with the real block textures and the
 * animated portal surface in its colour), below it one row per property: colour (◀ ▶), frame block (block list,
 * creative mode), name (with name tag settings), frequency and destination. Every change goes to the server, which
 * checks it and sends the portal's new state back. Fits a GUI of 270 pixels height.
 */
public final class PortalEditorScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 262;
    private static final int PAD = 10;
    private static final int PREVIEW_TOP = 22;
    private static final int PREVIEW_HEIGHT = 84;
    private static final int ROWS_TOP = 124;
    private static final int ROW = 22;
    private static final int LABEL_WIDTH = 74;
    // Vanilla container colours.
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int TEXT = 0xFF404040;
    private static final int WARN = 0xFFAA0000;
    private static final int PREVIEW_BACKGROUND = 0xFF1B1B24;
    /** Swatch colours: the vanilla dye colours, the original portal's purple for VANILLA. */
    static final int[] SWATCH_COLORS = {
        0xFF8932B8, 0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA,
        0xFF474F52, 0xFF9D9D97, 0xFF169C9C, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21};

    private PortalInfoPayload info;
    private int left;
    private int top;
    private EditBox nameBox;
    private EditBox frequencyBox;

    public PortalEditorScreen(PortalInfoPayload info) {
        super(Component.translatable("true_portals.editor.title"));
        this.info = info;
    }

    public PortalInfoPayload info() {
        return info;
    }

    /** New portal state from the server (after a change). */
    public void update(PortalInfoPayload info) {
        this.info = info;
        this.nameBox = null;
        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        int x = controlsX();
        int w = WIDTH - PAD - (x - this.left);
        int y = this.top + ROWS_TOP;

        // Colour: ◀ value ▶
        this.addRenderableWidget(Button.builder(Component.literal("◀"), b -> stepColor(-1)).bounds(x, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("▶"), b -> stepColor(1)).bounds(x + w - 20, y, 20, 20).build());
        y += ROW;

        // Frame block: opens the block list (creative mode only for now).
        Button frame = Button.builder(Component.translatable("true_portals.editor.frame.change", frameBlock().getName()),
                b -> this.minecraft.gui.setScreen(new FramePickerScreen(this))).bounds(x, y, w, 20).build();
        boolean creative = this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
        frame.active = creative;
        if (!creative) {
            frame.setTooltip(Tooltip.create(Component.translatable("true_portals.frame.creative_only")));
        }
        this.addRenderableWidget(frame);
        y += ROW;

        // Name: text field, apply, name tag settings.
        String typed = this.nameBox != null ? this.nameBox.getValue() : info.labelName();
        this.nameBox = new EditBox(this.font, x + 1, y + 1, w - 50, 18, Component.translatable("true_portals.editor.label.name"));
        this.nameBox.setMaxLength(PortalLabel.MAX_NAME);
        this.nameBox.setValue(typed);
        this.addRenderableWidget(this.nameBox);
        this.addRenderableWidget(Button.builder(Component.literal("✔"), b -> applyName())
                .tooltip(Tooltip.create(Component.translatable("true_portals.editor.label.apply"))).bounds(x + w - 46, y, 22, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("⚙"), b -> this.minecraft.gui.setScreen(new LabelSettingsScreen(this)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.editor.label.settings"))).bounds(x + w - 22, y, 22, 20).build());
        y += ROW;

        // Frequency: code, set, remove.
        this.frequencyBox = new EditBox(this.font, x + 1, y + 1, 44, 18, Component.translatable("true_portals.editor.section.frequency"));
        this.frequencyBox.setMaxLength(4);
        this.frequencyBox.setValue(info.hasFrequency() ? FrequencyEntry.format(info.frequency()) : "");
        this.addRenderableWidget(this.frequencyBox);
        int half = (w - 50) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.frequency.set"), b -> setFrequency())
                .bounds(x + 48, y, half, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.frequency.clear"),
                        b -> ClientPlayNetworking.send(new SetFrequencyPayload(info.pos(), -1)))
                .bounds(x + 50 + half, y, w - 50 - half, 20).build());

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .bounds(this.left + (WIDTH - 100) / 2, this.top + HEIGHT - 26, 100, 20).build());
    }

    private int controlsX() {
        return this.left + PAD + LABEL_WIDTH;
    }

    private Block frameBlock() {
        Identifier id = Identifier.tryParse(info.frameBlock());
        return id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
    }

    private void stepColor(int step) {
        int count = PortalColor.values().length;
        pickColor(Math.floorMod(info.color() + step, count));
    }

    /** Sends a new colour; a linked portal asks first because the new colour removes its link. */
    void pickColor(int index) {
        if (index == info.color()) {
            return;
        }
        if (!info.linked()) {
            ClientPlayNetworking.send(new SetPortalColorPayload(info.pos(), index));
            return;
        }
        this.minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            this.minecraft.gui.setScreen(this);
            if (yes) {
                ClientPlayNetworking.send(new SetPortalColorPayload(info.pos(), index));
            }
        }, Component.translatable("true_portals.editor.unlink.title"), Component.translatable("true_portals.color.unlink_warning_editor")));
    }

    private void applyName() {
        ClientPlayNetworking.send(new SetLabelPayload(info.pos(), this.nameBox.getValue(), info.labelColor(), info.labelRange(),
                info.labelDestination()));
    }

    /** The name currently typed (the name tag settings screen sends it with its settings). */
    String typedName() {
        return this.nameBox != null ? this.nameBox.getValue() : info.labelName();
    }

    private void setFrequency() {
        // EditBox has no input filter in 26.3: only the digits count.
        String text = this.frequencyBox.getValue().replaceAll("[^0-9]", "");
        if (!text.isEmpty()) {
            ClientPlayNetworking.send(new SetFrequencyPayload(info.pos(), Integer.parseInt(text)));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        graphics.centeredText(this.font, this.title, this.left + WIDTH / 2, this.top + 8, TEXT);
        extractPreview(graphics);

        // Info line under the preview, or the server's message.
        Component line = info.message().isEmpty()
                ? Component.translatable(info.lying() ? "true_portals.editor.lying" : "true_portals.editor.upright",
                        info.width(), info.height(), info.blocks())
                        .append(" · ").append(dimensionName(info.dimension()))
                        .append(" " + info.pos().getX() + " / " + info.pos().getY() + " / " + info.pos().getZ())
                : Component.translatable(info.message());
        graphics.centeredText(this.font, line, this.left + WIDTH / 2, this.top + PREVIEW_TOP + PREVIEW_HEIGHT + 5,
                info.message().isEmpty() ? TEXT : WARN);

        String[] rows = {"color", "frame", "name", "frequency", "destination"};
        for (int i = 0; i < rows.length; i++) {
            graphics.text(this.font, Component.translatable("true_portals.editor.row." + rows[i]), this.left + PAD,
                    this.top + ROWS_TOP + i * ROW + 6, TEXT, false);
        }

        // Colour value between the arrows: swatch + name.
        int x = controlsX();
        int w = WIDTH - PAD - (x - this.left);
        PortalColor color = PortalColor.values()[info.color()];
        Component colorName = colorName(color);
        int cx = x + 20 + (w - 40 - 14 - this.font.width(colorName)) / 2;
        int cy = this.top + ROWS_TOP;
        graphics.fill(cx - 1, cy + 4, cx + 11, cy + 16, OUTLINE);
        graphics.fill(cx, cy + 5, cx + 10, cy + 15, SWATCH_COLORS[info.color()]);
        graphics.text(this.font, colorName, cx + 14, cy + 6, TEXT, false);

        // Destination (display; choosing it comes with more link modes).
        graphics.text(this.font, destination(), x, this.top + ROWS_TOP + 4 * ROW + 6, TEXT, false);

        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** Live preview: the portal's blocks and its frame, with the real textures, as big as fits. */
    private void extractPreview(GuiGraphicsExtractor graphics) {
        int px = this.left + PAD;
        int py = this.top + PREVIEW_TOP;
        int pw = WIDTH - 2 * PAD;
        graphics.fill(px - 1, py - 1, px + pw + 1, py + PREVIEW_HEIGHT + 1, 0xFF373737);
        graphics.fill(px, py, px + pw, py + PREVIEW_HEIGHT, PREVIEW_BACKGROUND);
        int cols = info.width() + 2;
        int rows = info.height() + 2;
        int cell = Math.max(1, Math.min(16, Math.min((pw - 8) / cols, (PREVIEW_HEIGHT - 8) / rows)));
        int gx = px + (pw - cols * cell) / 2;
        int gy = py + (PREVIEW_HEIGHT - rows * cell) / 2;
        TextureAtlasSprite portal = sprite(Blocks.NETHER_PORTAL.defaultBlockState()
                .setValue(PortalColors.COLOR, PortalColor.values()[info.color()]));
        TextureAtlasSprite frame = sprite(frameBlock().defaultBlockState());
        for (int gv = 0; gv < rows; gv++) {
            for (int gu = 0; gu < cols; gu++) {
                int u = gu - 1;
                int v = gv - 1;
                int sx = gx + gu * cell;
                int sy = gy + (rows - 1 - gv) * cell;
                if (info.portalAt(u, v)) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, portal, sx, sy, cell, cell);
                } else if (nextToPortal(u, v)) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, frame, sx, sy, cell, cell);
                }
            }
        }
    }

    private boolean nextToPortal(int u, int v) {
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                if ((du != 0 || dv != 0) && info.portalAt(u + du, v + dv)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static TextureAtlasSprite sprite(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
    }

    private Component destination() {
        if (info.hasFrequency()) {
            return info.partnerDimension().isEmpty()
                    ? Component.translatable("true_portals.editor.frequency.waiting").withColor(WARN)
                    : Component.translatable("true_portals.editor.destination.frequency", dimensionName(info.partnerDimension()),
                            info.partner().getX(), info.partner().getY(), info.partner().getZ());
        }
        if (info.hasFixedLink()) {
            return Component.translatable("true_portals.editor.link.fixed", dimensionName(info.targetDimension()),
                    info.target().getX(), info.target().getY(), info.target().getZ());
        }
        if (info.lying()) {
            return Component.translatable("true_portals.editor.link.lying");
        }
        return Component.translatable("true_portals.editor.destination.standard",
                Component.translatable(info.smartReturn() ? "options.on" : "options.off"));
    }

    static Component colorName(PortalColor color) {
        return color == PortalColor.VANILLA ? Component.translatable("true_portals.editor.color.vanilla")
                : Component.translatable("color.minecraft." + color.getSerializedName());
    }

    static Component dimensionName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> Component.translatable("true_portals.editor.dimension.overworld");
            case "minecraft:the_nether" -> Component.translatable("true_portals.editor.dimension.nether");
            case "minecraft:the_end" -> Component.translatable("true_portals.editor.dimension.end");
            default -> Component.literal(id);
        };
    }

    /** Raised vanilla-style box: black outline, white top/left edge, dark bottom/right edge. */
    static void raised(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0 + 1, y0, x1 - 1, y1, OUTLINE);
        g.fill(x0, y0 + 1, x1, y1 - 1, OUTLINE);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL);
        g.fill(x0 + 1, y0 + 1, x1 - 3, y0 + 3, LIGHT);
        g.fill(x0 + 1, y0 + 1, x0 + 3, y1 - 3, LIGHT);
        g.fill(x0 + 3, y1 - 3, x1 - 1, y1 - 1, SHADE);
        g.fill(x1 - 3, y0 + 3, x1 - 1, y1 - 1, SHADE);
    }
}
