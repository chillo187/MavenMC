package net.mavenmc.portals.client;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.destination.DestinationMode;
import net.mavenmc.portals.destination.SetDestinationPayload;
import net.mavenmc.portals.destination.Target;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.editor.SetFramePayload;
import net.mavenmc.portals.editor.SetFrequencyPayload;
import net.mavenmc.portals.editor.SetLabelPayload;
import net.mavenmc.portals.editor.SetPortalColorPayload;
import net.mavenmc.portals.editor.SetPortalStylePayload;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalSurface;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Portal designer (TP8d, owner concept 2026-12-12): opened by right-clicking a portal with the Portal Stick. In the
 * middle a live preview of the portal (front view, or top view for a lying portal, with the real block textures and the
 * animated portal surface in its colour), below it one row per property: colour (◀ ▶), frame block (block list,
 * creative mode) with the portal block look (nether, water, lava, end), particles, name (with name tag settings) and destination (standard, frequency, place, network – TP5a/TP6a). Every change goes to the server, which
 * checks it and sends the portal's new state back. Fits a GUI of 270 pixels height.
 */
public final class PortalEditorScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 262;
    private static final int PAD = 10;
    private static final int PREVIEW_TOP = 22;
    private static final int PREVIEW_HEIGHT = 48;
    private static final int ROWS_TOP = 88;
    private static final int ROW = 22;
    private static final int LABEL_WIDTH = 74;
    // Vanilla container colours.
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int TEXT = 0xFF404040;
    private static final int WARN = 0xFFAA0000;
    /** Swatch colours: the vanilla dye colours, the original portal's purple for VANILLA. */
    static final int[] SWATCH_COLORS = {
        0xFF8932B8, 0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA,
        0xFF474F52, 0xFF9D9D97, 0xFF169C9C, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21};

    private PortalInfoPayload info;
    private int left;
    private int top;
    private EditBox nameBox;
    private EditBox frequencyBox;
    private Button frameButton;
    /** Destination mode shown in the designer (the server's until the player steps to another one). */
    private DestinationMode shownMode;

    public PortalEditorScreen(PortalInfoPayload info) {
        super(Component.translatable("true_portals.editor.title"));
        this.info = info;
        this.shownMode = DestinationMode.of(info.destination());
    }

    private void stepMode(int step) {
        shownMode = DestinationMode.of(shownMode.ordinal() + step);
        this.rebuildWidgets();
    }

    public PortalInfoPayload info() {
        return info;
    }

    /** New portal state from the server (after a change). */
    public void update(PortalInfoPayload info) {
        this.info = info;
        this.shownMode = DestinationMode.of(info.destination());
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
        // A button that shows the frame block (owner feedback 2026-12-12).
        Button frame = Button.builder(Component.empty(), b -> this.minecraft.gui.setScreen(new FramePickerScreen(this)))
                .bounds(x, y, 44, 20).build();
        boolean creative = this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
        frame.active = creative;
        frame.setTooltip(Tooltip.create(creative ? Component.translatable("true_portals.editor.frame.change", frameBlock().getName())
                : Component.translatable("true_portals.frame.creative_only")));
        this.addRenderableWidget(frame);
        this.frameButton = frame;
        // Portal block look next to the frame, particles in their own row (owner request 2026-12-12); free like every edit.
        this.addRenderableWidget(Button.builder(Component.literal("◀"), b -> stepSurface(-1)).bounds(x + 48, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("▶"), b -> stepSurface(1)).bounds(x + w - 20, y, 20, 20).build());
        y += ROW;
        this.addRenderableWidget(Button.builder(Component.literal("◀"), b -> stepParticle(-1)).bounds(x, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("▶"), b -> stepParticle(1)).bounds(x + w - 20, y, 20, 20).build());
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

        // Destination: ◀ mode ▶ (TP5a/TP6a), below it the controls of the shown mode.
        this.addRenderableWidget(Button.builder(Component.literal("◀"), b -> stepMode(-1)).bounds(x, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("▶"), b -> stepMode(1)).bounds(x + w - 20, y, 20, 20).build());
        y += ROW;
        switch (shownMode) {
            case STANDARD -> {
                Button apply = Button.builder(Component.translatable("true_portals.editor.label.apply"), b -> ClientPlayNetworking.send(
                        new SetDestinationPayload(info.pos(), DestinationMode.STANDARD.ordinal(), List.of()))).bounds(x, y, w, 20).build();
                apply.active = DestinationMode.of(info.destination()) != DestinationMode.STANDARD;
                this.addRenderableWidget(apply);
            }
            case FREQUENCY -> {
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
            }
            case POSITION -> {
                Target place = DestinationMode.of(info.destination()) == DestinationMode.POSITION && !info.targets().isEmpty()
                        ? info.targets().get(0) : null;
                Button edit = Button.builder(place == null ? Component.translatable("true_portals.destination.place_set")
                                : Component.translatable("true_portals.editor.frame.change", HubTargetsScreen.describe(place)),
                        b -> this.minecraft.gui.setScreen(new PlaceScreen(this, place, false, target -> ClientPlayNetworking.send(
                                new SetDestinationPayload(info.pos(), DestinationMode.POSITION.ordinal(), List.of(target))))))
                        .bounds(x, y, w, 20).build();
                edit.active = creative;
                if (!creative) {
                    edit.setTooltip(Tooltip.create(Component.translatable("true_portals.destination.creative_only")));
                }
                this.addRenderableWidget(edit);
            }
            case NETWORK -> {
                List<Target> current = DestinationMode.of(info.destination()) == DestinationMode.NETWORK ? info.targets() : List.of();
                this.addRenderableWidget(Button.builder(Component.translatable("true_portals.network.edit", current.size()),
                        b -> this.minecraft.gui.setScreen(new HubTargetsScreen(this, current))).bounds(x, y, w, 20).build());
            }
        }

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

    private PortalSurface surface() {
        return PortalSurface.values()[Math.floorMod(info.surface(), PortalSurface.values().length)];
    }

    private PortalParticle particle() {
        return PortalParticle.values()[Math.floorMod(info.particle(), PortalParticle.values().length)];
    }

    private void stepSurface(int step) {
        PortalSurface[] all = PortalSurface.values();
        ClientPlayNetworking.send(new SetPortalStylePayload(info.pos(), all[Math.floorMod(surface().ordinal() + step, all.length)].ordinal(),
                particle().ordinal()));
    }

    private void stepParticle(int step) {
        PortalParticle[] all = PortalParticle.values();
        ClientPlayNetworking.send(new SetPortalStylePayload(info.pos(), surface().ordinal(),
                all[Math.floorMod(particle().ordinal() + step, all.length)].ordinal()));
    }

    static Component surfaceName(PortalSurface surface) {
        return Component.translatable("true_portals.surface." + surface.getSerializedName());
    }

    /** "Automatic" names the particles the surface brings along. */
    static Component particleName(PortalParticle particle, PortalSurface surface) {
        return particle == PortalParticle.AUTO
                ? Component.translatable("true_portals.particle.auto", Component.translatable("true_portals.particle." + surface.preset().getSerializedName()))
                : Component.translatable("true_portals.particle." + particle.getSerializedName());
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
        centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 8, TEXT);
        extractPreview(graphics);

        // Info line under the preview, or the server's message.
        Component line = info.message().isEmpty()
                ? Component.translatable(info.lying() ? "true_portals.editor.lying" : "true_portals.editor.upright",
                        info.width(), info.height(), info.blocks())
                        .append(" · ").append(dimensionName(info.dimension()))
                        .append(" " + info.pos().getX() + " / " + info.pos().getY() + " / " + info.pos().getZ())
                : Component.translatable(info.message());
        centered(graphics, this.font, line, this.left + WIDTH / 2, this.top + PREVIEW_TOP + PREVIEW_HEIGHT + 5,
                info.message().isEmpty() ? TEXT : WARN);

        String[] rows = {"color", "frame", "particles", "name", "destination"};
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

        // Surface value right of the frame button, particles in their row.
        centered(graphics, this.font, Component.translatable("true_portals.editor.surface", surfaceName(surface())),
                x + 48 + (w - 48) / 2, this.top + ROWS_TOP + ROW + 6, TEXT);
        centered(graphics, this.font, particleName(particle(), surface()), x + w / 2, this.top + ROWS_TOP + 2 * ROW + 6, TEXT);

        // Destination: the shown mode between the arrows, the portal's current destination below the controls.
        centered(graphics, this.font, Component.translatable("true_portals.destination.mode." + shownMode.name().toLowerCase(java.util.Locale.ROOT)),
                x + w / 2, this.top + ROWS_TOP + 4 * ROW + 6, TEXT);
        graphics.text(this.font, Component.translatable("true_portals.destination.now").append(destination()), this.left + PAD,
                this.top + ROWS_TOP + 6 * ROW + 4, TEXT, false);

        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.item(new ItemStack(frameBlock()), frameButton.getX() + (frameButton.getWidth() - 16) / 2, frameButton.getY() + 2);
    }

    private void extractPreview(GuiGraphicsExtractor graphics) {
        PortalPreview.draw(graphics, this.left + PAD, this.top + PREVIEW_TOP, WIDTH - 2 * PAD, PREVIEW_HEIGHT, info::portalAt,
                info.width(), info.height(), PortalColor.values()[info.color()],
                surface(), particle(), frameBlock());
    }

    public String currentFrame() {
        return info.frameBlock();
    }

    public void pickFrame(String blockId) {
        ClientPlayNetworking.send(new SetFramePayload(info.pos(), blockId));
    }

    private Component destination() {
        DestinationMode mode = DestinationMode.of(info.destination());
        if (mode == DestinationMode.POSITION && !info.targets().isEmpty()) {
            return HubTargetsScreen.describe(info.targets().get(0));
        }
        if (mode == DestinationMode.NETWORK) {
            return Component.translatable("true_portals.network.summary", info.targets().size());
        }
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
        // The original portal is simply "purple" (owner feedback 2026-12-12).
        return Component.translatable("color.minecraft." + (color == PortalColor.VANILLA ? "purple" : color.getSerializedName()));
    }

    static Component dimensionName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> Component.translatable("true_portals.editor.dimension.overworld");
            case "minecraft:the_nether" -> Component.translatable("true_portals.editor.dimension.nether");
            case "minecraft:the_end" -> Component.translatable("true_portals.editor.dimension.end");
            default -> Component.literal(id);
        };
    }

    /**
     * Centered text without shadow: dark text on the light vanilla panel reads badly with the black shadow (owner
     * feedback 2026-12-12), vanilla containers draw it the same way.
     */
    static void centered(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font, Component text, int x, int y, int color) {
        graphics.text(font, text, x - font.width(text) / 2, y, color, false);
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
