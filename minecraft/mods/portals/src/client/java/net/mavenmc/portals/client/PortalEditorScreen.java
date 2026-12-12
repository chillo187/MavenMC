package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.destination.DestinationMode;
import net.mavenmc.portals.destination.SetDestinationPayload;
import net.mavenmc.portals.destination.Target;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.editor.SetFramePayload;
import net.mavenmc.portals.editor.SetFrequencyPayload;
import net.mavenmc.portals.editor.SetLabelPayload;
import net.mavenmc.portals.editor.SetPortalColorPayload;
import net.mavenmc.portals.editor.SetPortalStylePayload;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.mavenmc.portals.style.PortalSurface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Portal designer (TP8d, reworked after the owner's look on 2026-12-12): opened by right-clicking a portal with the
 * Portal Stick. Left the settings in sections – portal look + colour, particles + their own colour, frame block (creative)
 * and name tag, destination (standard, frequency, place, network – TP5a/TP6a) – right a turning, zoomable 3D preview of
 * the portal. Colours and particles are chosen in a grid that takes the place of the settings while open. Every change
 * goes to the server, which checks it and sends the portal's new state back. Fits a GUI of 270 pixels height.
 */
public final class PortalEditorScreen extends Screen {
    private static final int WIDTH = 400;
    private static final int HEIGHT = 236;
    private static final int PAD = 10;
    private static final int LEFT_W = 236;
    private static final int PREVIEW_X = 256;
    private static final int PREVIEW_W = 134;
    private static final int PREVIEW_TOP = 22;
    private static final int PREVIEW_H = 182;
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
    private Button colorButton;
    private Button particleColorButton;
    private final List<Button> surfaceButtons = new ArrayList<>();
    private final List<Button> modeButtons = new ArrayList<>();
    private PortalUi.Picker picker;
    private List<Object[]> pickerSwatches = List.of();
    private float zoom = 1.0F;
    /** Destination mode shown in the designer (the server's until the player picks another one). */
    private DestinationMode shownMode;

    public PortalEditorScreen(PortalInfoPayload info) {
        super(Component.translatable("true_portals.editor.title"));
        this.info = info;
        this.shownMode = DestinationMode.of(info.destination());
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
        this.surfaceButtons.clear();
        this.modeButtons.clear();
        this.pickerSwatches = List.of();
        int x = this.left + PAD;
        int bottom = this.top + HEIGHT - 28;
        int px = this.left + PREVIEW_X;
        int zy = this.top + PREVIEW_TOP + PREVIEW_H + 4;
        this.addRenderableWidget(Button.builder(Component.literal("−"), b -> zoom(-0.25F)).bounds(px, zy, 18, PortalUi.BUTTON).build());
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> zoom(0.25F)).bounds(px + 20, zy, 18, PortalUi.BUTTON).build());

        if (picker != null) {
            this.pickerSwatches = PortalUi.addPicker(picker, x, this.top + 34, LEFT_W, 2, this::addRenderableWidget, this::closePicker);
            this.addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, b -> closePicker()).bounds(x, bottom, 76, 20).build());
            return;
        }

        // Portal look + colour.
        int y = this.top + 42;
        for (PortalSurface s : PortalSurface.values()) {
            surfaceButtons.add(this.addRenderableWidget(Button.builder(surfaceName(s), b -> sendStyle(s, particle(), info.particleColor()))
                    .bounds(x + s.ordinal() * 46, y, 44, PortalUi.BUTTON).build()));
        }
        this.colorButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> openPicker(new PortalUi.Picker(
                        Component.translatable("true_portals.ui.pick.portal_color"), PortalUi.portalColors(), info.color(), this::pickColor)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.ui.portal_color", colorName(PortalColor.values()[info.color()]))))
                .bounds(x + 186, y, 50, PortalUi.BUTTON).build());

        // Particles + their own colour.
        y += 32;
        this.addRenderableWidget(Button.builder(particleName(particle(), surface()), b -> openPicker(new PortalUi.Picker(
                        Component.translatable("true_portals.ui.pick.particle"),
                        PortalUi.particles(i -> particleName(PortalParticle.values()[i], surface())), particle().ordinal(),
                        v -> sendStyle(surface(), PortalParticle.values()[v], info.particleColor()))))
                .bounds(x, y, 182, PortalUi.BUTTON).build());
        this.particleColorButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> openPicker(new PortalUi.Picker(
                        Component.translatable("true_portals.ui.pick.particle_color"), PortalUi.particleColors(info.color()), info.particleColor(),
                        v -> sendStyle(surface(), particle(), v))))
                .tooltip(Tooltip.create(Component.translatable("true_portals.ui.particle_color", PortalUi.particleColorName(info.particleColor()))))
                .bounds(x + 186, y, 50, PortalUi.BUTTON).build());

        // Frame block (creative) and name tag.
        y += 32;
        boolean creative = this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
        Button frame = Button.builder(Component.empty(), b -> this.minecraft.gui.setScreen(new FramePickerScreen(this)))
                .bounds(x, y, 36, PortalUi.BUTTON + 2).build();
        frame.active = creative;
        frame.setTooltip(Tooltip.create(creative ? Component.translatable("true_portals.editor.frame.change", frameBlock().getName())
                : Component.translatable("true_portals.frame.creative_only")));
        this.frameButton = this.addRenderableWidget(frame);
        String typed = this.nameBox != null ? this.nameBox.getValue() : info.labelName();
        this.nameBox = new EditBox(this.font, x + 41, y + 2, 145, 16, Component.translatable("true_portals.editor.label.name"));
        this.nameBox.setMaxLength(PortalLabel.MAX_NAME);
        this.nameBox.setValue(typed);
        this.addRenderableWidget(this.nameBox);
        this.addRenderableWidget(Button.builder(Component.literal("✔"), b -> applyName())
                .tooltip(Tooltip.create(Component.translatable("true_portals.editor.label.apply"))).bounds(x + 190, y, 22, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("⚙"), b -> this.minecraft.gui.setScreen(new LabelSettingsScreen(this)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.editor.label.settings"))).bounds(x + 214, y, 22, 20).build());

        // Destination: one button per mode (TP5a/TP6a), below it the controls of the chosen mode.
        y += 34;
        int mw = (LEFT_W - 3 * 2) / 4;
        for (DestinationMode mode : DestinationMode.values()) {
            modeButtons.add(this.addRenderableWidget(Button.builder(
                    Component.translatable("true_portals.destination.mode." + mode.name().toLowerCase(java.util.Locale.ROOT)), b -> {
                        shownMode = mode;
                        this.rebuildWidgets();
                    }).bounds(x + mode.ordinal() * (mw + 2), y, mw, PortalUi.BUTTON).build()));
        }
        y += PortalUi.BUTTON + 4;
        int w = LEFT_W;
        switch (shownMode) {
            case STANDARD -> {
                Button apply = Button.builder(Component.translatable("true_portals.editor.label.apply"), b -> ClientPlayNetworking.send(
                        new SetDestinationPayload(info.pos(), DestinationMode.STANDARD.ordinal(), List.of()))).bounds(x, y, w, PortalUi.BUTTON).build();
                apply.active = DestinationMode.of(info.destination()) != DestinationMode.STANDARD;
                this.addRenderableWidget(apply);
            }
            case FREQUENCY -> {
                this.frequencyBox = new EditBox(this.font, x + 1, y + 1, 44, 16, Component.translatable("true_portals.editor.section.frequency"));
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
                        .bounds(x, y, w, PortalUi.BUTTON).build();
                edit.active = creative;
                if (!creative) {
                    edit.setTooltip(Tooltip.create(Component.translatable("true_portals.destination.creative_only")));
                }
                this.addRenderableWidget(edit);
            }
            case NETWORK -> {
                List<Target> current = DestinationMode.of(info.destination()) == DestinationMode.NETWORK ? info.targets() : List.of();
                this.addRenderableWidget(Button.builder(Component.translatable("true_portals.network.edit", current.size()),
                        b -> this.minecraft.gui.setScreen(new HubTargetsScreen(this, current))).bounds(x, y, w, PortalUi.BUTTON).build());
            }
        }

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x, bottom, 76, 20).build());
    }

    private void zoom(float step) {
        zoom = Math.max(0.5F, Math.min(3.0F, zoom + step));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int px = this.left + PREVIEW_X;
        int py = this.top + PREVIEW_TOP;
        if (mouseX >= px && mouseX < px + PREVIEW_W && mouseY >= py && mouseY < py + PREVIEW_H) {
            zoom((float) scrollY * 0.15F);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void openPicker(PortalUi.Picker open) {
        this.picker = open;
        this.rebuildWidgets();
    }

    private void closePicker() {
        this.picker = null;
        this.rebuildWidgets();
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

    private void sendStyle(PortalSurface surface, PortalParticle particle, int particleColor) {
        ClientPlayNetworking.send(new SetPortalStylePayload(info.pos(), surface.ordinal(), particle.ordinal(), particleColor));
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

    private BlockState surfaceState() {
        BlockState state = Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X)
                .setValue(PortalColors.COLOR, PortalColor.values()[info.color()]);
        return PortalStyles.withSurface(state, surface());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 8, TEXT);
        int x = this.left + PAD;

        PortalParticle shownParticle = particle() == PortalParticle.AUTO ? surface().preset() : particle();
        PortalColor shownColor = info.particleColor() == PortalStyles.SAME_COLOR ? PortalColor.values()[info.color()]
                : PortalColor.values()[info.particleColor()];
        Preview3D.draw(graphics, this.left + PREVIEW_X, this.top + PREVIEW_TOP, PREVIEW_W, PREVIEW_H,
                new Preview3D.Model(info::portalAt, info.width(), info.height(), info.lying(), frameBlock(), surfaceState(), shownParticle,
                        shownColor), zoom);
        graphics.text(this.font, Component.translatable("true_portals.ui.zoom_hint"), this.left + PREVIEW_X + 42,
                this.top + PREVIEW_TOP + PREVIEW_H + 9, PortalUi.HEADER, false);
        // Size and place in the preview's corner, or the server's message.
        Component line = info.message().isEmpty()
                ? Component.translatable(info.lying() ? "true_portals.editor.lying" : "true_portals.editor.upright", info.width(), info.height(),
                        info.blocks())
                : Component.translatable(info.message());
        int ly = this.top + PREVIEW_TOP + PREVIEW_H - 13;
        graphics.fill(this.left + PREVIEW_X + 1, ly - 2, this.left + PREVIEW_X + PREVIEW_W - 1, ly + 10, 0xC0000000);
        centered(graphics, this.font, line, this.left + PREVIEW_X + PREVIEW_W / 2, ly, info.message().isEmpty() ? 0xFFFFFFFF : 0xFFFF6B6B);

        if (picker != null) {
            PortalUi.header(graphics, this.font, picker.title(), x, this.top + 22, LEFT_W);
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            PortalUi.drawPickerSwatches(graphics, pickerSwatches, picker.current());
            return;
        }
        graphics.text(this.font, dimensionName(info.dimension()).copy()
                        .append(" " + info.pos().getX() + " / " + info.pos().getY() + " / " + info.pos().getZ()),
                x, this.top + 20, PortalUi.HEADER, false);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.portal"), x, this.top + 32, LEFT_W);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.particles"), x, this.top + 64, LEFT_W);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.frame_name"), x, this.top + 96, LEFT_W);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.destination"), x, this.top + 130, LEFT_W);
        graphics.textWithWordWrap(this.font, Component.translatable("true_portals.destination.now").append(destination()), x, this.top + 184,
                LEFT_W, TEXT);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        PortalUi.selected(graphics, surfaceButtons.get(surface().ordinal()));
        PortalUi.selected(graphics, modeButtons.get(shownMode.ordinal()));
        PortalUi.swatch(graphics, colorButton.getX() + 18, colorButton.getY() + 4, 14, SWATCH_COLORS[info.color()]);
        PortalUi.particleSwatch(graphics, this.font, particleColorButton.getX() + 18, particleColorButton.getY() + 4, 14,
                info.particleColor(), info.color());
        graphics.item(new ItemStack(frameBlock()), frameButton.getX() + (frameButton.getWidth() - 16) / 2, frameButton.getY() + 2);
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
