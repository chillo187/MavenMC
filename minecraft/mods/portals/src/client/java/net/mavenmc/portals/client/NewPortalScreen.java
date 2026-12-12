package net.mavenmc.portals.client;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.design.Blueprint;
import net.mavenmc.portals.design.BuildPortalPayload;
import net.mavenmc.portals.design.Ignition;
import net.mavenmc.portals.design.IgnitionItems;
import net.mavenmc.portals.design.OpenDesignerPayload;
import net.mavenmc.portals.design.PortalForm;
import net.mavenmc.portals.design.PortalOrientation;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.mavenmc.portals.style.PortalSurface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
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
 * Designer for a new portal (TP8f, reworked after the owner's look on 2026-12-12), opened by right-clicking a Portal
 * Control Block, compact (owner feedback 2026-12-12): left form and standing/lying (one button each, a click steps on),
 * size sliders, portal block look + colour, particles + their own colour, frame and ignition, name and frequency; right a
 * turning, zoomable 3D preview. Colours
 * and particles are chosen in a grid that takes the place of the settings while open. For a placed blueprint it shows its
 * settings (read only) and progress with "Finish now" (creative) and "Cancel blueprint". The server checks everything.
 */
public final class NewPortalScreen extends Screen {
    private static final int WIDTH = 360;
    private static final int HEIGHT = 226;
    private static final int PAD = 10;
    private static final int LEFT_W = 196;
    private static final int HALF = 97;
    private static final int PREVIEW_X = 216;
    private static final int PREVIEW_W = 134;
    private static final int PREVIEW_TOP = 20;
    private static final int PREVIEW_H = 150;

    private final OpenDesignerPayload target;
    private PortalForm form = PortalForm.RECTANGLE;
    private boolean lyingPortal;
    private int portalWidth = 2;
    private int portalHeight = 3;
    private int color;
    private PortalSurface surface = PortalSurface.NETHER;
    private PortalParticle particle = PortalSurface.NETHER.preset();
    private int particleColor = PortalStyles.ORIGINAL;
    private String frame = "minecraft:obsidian";
    private boolean ignitionOn = true;
    private String item = Ignition.DEFAULT_ITEM;
    private String typedName = "";
    private String typedFrequency = "";
    private String message = "";
    private float zoom = 1.0F;

    private PortalUi.Picker picker;
    private List<Object[]> pickerSwatches = List.of();
    private Button colorButton;
    private Button particleColorButton;
    private Button frameButton;
    private Button itemButton;
    private int left;
    private int top;

    public NewPortalScreen(OpenDesignerPayload target) {
        super(Component.translatable(target.blueprint() != null ? "true_portals.designer.blueprint_title" : "true_portals.designer.title"));
        this.target = target;
        Blueprint blueprint = target.blueprint();
        if (blueprint != null) {
            // A placed blueprint: show its settings (read only) and its progress.
            this.form = blueprint.portalForm();
            this.lyingPortal = blueprint.portalOrientation() == PortalOrientation.LYING;
            this.portalWidth = blueprint.width();
            this.portalHeight = blueprint.height();
            this.color = Math.floorMod(blueprint.color(), PortalColor.values().length);
            this.surface = PortalStyles.surfaceOf(blueprint.style());
            this.particle = PortalStyles.particleOf(blueprint.style());
            this.particleColor = PortalStyles.particleColorOf(blueprint.style());
            this.frame = blueprint.frame();
            this.typedName = blueprint.name();
            this.typedFrequency = blueprint.frequency() >= 0 ? String.format("%04d", blueprint.frequency()) : "";
            this.ignitionOn = blueprint.ignitionMethod() != Ignition.AUTOMATIC;
            this.item = switch (blueprint.ignitionMethod()) {
                case FIRE, AUTOMATIC -> Ignition.DEFAULT_ITEM;
                case WATER -> "minecraft:water_bucket";
                case LAVA -> "minecraft:lava_bucket";
                case ITEM, LIQUID -> blueprint.item();
            };
        }
    }

    private boolean blueprintMode() {
        return target.blueprint() != null;
    }

    public OpenDesignerPayload target() {
        return target;
    }

    /** Message from the server after a button; a finished build or a cancelled blueprint close the designer. */
    public void showMessage(String key) {
        if ("true_portals.designer.built".equals(key) || "true_portals.designer.blueprint_cancelled".equals(key)) {
            this.onClose();
            return;
        }
        this.message = key;
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        this.pickerSwatches = List.of();
        int x = this.left + PAD;
        int bottom = this.top + HEIGHT - 28;

        // Zoom of the preview (also with the mouse wheel over it).
        int px = this.left + PREVIEW_X;
        int zy = this.top + PREVIEW_TOP + PREVIEW_H + 4;
        this.addRenderableWidget(Button.builder(Component.literal("−"), b -> zoom(-0.25F)).bounds(px, zy, 18, PortalUi.BUTTON).build());
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> zoom(0.25F)).bounds(px + 20, zy, 18, PortalUi.BUTTON).build());

        if (picker != null) {
            this.pickerSwatches = PortalUi.addPicker(picker, x, this.top + 32, LEFT_W, 2, this::addRenderableWidget, this::closePicker);
            this.addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, b -> closePicker()).bounds(x, bottom, 76, 20).build());
            return;
        }

        int x2 = x + HALF + 2;
        int y = this.top + 22;
        // Form and position: one compact button each, a click steps to the next value.
        this.addRenderableWidget(PortalUi.cycle(Component.translatable("true_portals.designer.form",
                Component.translatable("true_portals.designer.form." + form.name().toLowerCase(java.util.Locale.ROOT))), x, y, HALF, () -> {
                    form = PortalForm.values()[(form.ordinal() + 1) % PortalForm.values().length];
                    changed();
                }));
        this.addRenderableWidget(PortalUi.cycle(Component.translatable(lyingPortal ? "true_portals.designer.orientation.lying"
                : "true_portals.designer.orientation.standing"), x2, y, HALF, () -> {
                    lyingPortal = !lyingPortal;
                    changed();
                }));
        y += PortalUi.ROW;
        this.addRenderableWidget(new PortalUi.SizeSlider(x, y, HALF, "true_portals.designer.width", PortalForm.MIN_SIZE, PortalForm.MAX_SIZE,
                portalWidth, v -> portalWidth = v));
        this.addRenderableWidget(new PortalUi.SizeSlider(x2, y, HALF, lyingPortal ? "true_portals.designer.depth" : "true_portals.designer.height",
                PortalForm.MIN_SIZE, PortalForm.MAX_SIZE, portalHeight, v -> portalHeight = v));

        // Portal block: look + colour (every look can be coloured).
        y = this.top + 78;
        this.addRenderableWidget(PortalUi.cycle(Component.translatable("true_portals.ui.block", PortalEditorScreen.surfaceName(surface)),
                x, y, 148, () -> {
                    surface = PortalSurface.values()[(surface.ordinal() + 1) % PortalSurface.values().length];
                    // A new look brings its particles; they can be changed afterwards.
                    particle = surface.preset();
                    changed();
                }));
        this.colorButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> openPicker(new PortalUi.Picker(
                        Component.translatable("true_portals.ui.pick.portal_color"), PortalUi.portalColors(surface), color, v -> color = v)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.ui.portal_color", PortalUi.portalColorName(color, surface))))
                .bounds(x + 150, y, 46, PortalUi.BUTTON).build());

        // Particles + their own colour.
        y = this.top + 110;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.ui.particle", PortalEditorScreen.particleName(particle)),
                        b -> openPicker(new PortalUi.Picker(Component.translatable("true_portals.ui.pick.particle"), PortalUi.particles(),
                                particle.ordinal(), v -> particle = PortalParticle.values()[v])))
                .bounds(x, y, 148, PortalUi.BUTTON).build());
        this.particleColorButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> openPicker(new PortalUi.Picker(
                        Component.translatable("true_portals.ui.pick.particle_color"), PortalUi.particleColors(particle), particleColor,
                        v -> particleColor = v)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.ui.particle_color", PortalUi.particleColorName(particleColor))))
                .bounds(x + 150, y, 46, PortalUi.BUTTON).build());

        // Frame block and ignition.
        y = this.top + 142;
        this.frameButton = this.addRenderableWidget(Button.builder(Component.empty(),
                        b -> this.minecraft.gui.setScreen(new FramePickerScreen(this, FramePickerScreen.Mode.FRAME, frame, this::pickFrame)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.editor.frame.change", frameBlock().getName())))
                .bounds(x, y, 36, PortalUi.BUTTON + 2).build());
        this.addRenderableWidget(Button.builder(Component.translatable(ignitionOn ? "true_portals.designer.ignition.on" : "true_portals.designer.ignition.off"),
                b -> {
                    ignitionOn = !ignitionOn;
                    changed();
                }).bounds(x + 40, y, 116, PortalUi.BUTTON + 2).build());
        this.itemButton = this.addRenderableWidget(Button.builder(Component.empty(),
                        b -> this.minecraft.gui.setScreen(new FramePickerScreen(this, FramePickerScreen.Mode.IGNITION, item, this::pickItem)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.designer.item", itemName())))
                .bounds(x + 160, y, 36, PortalUi.BUTTON + 2).build());
        this.itemButton.visible = ignitionOn;

        // Name and frequency.
        y = this.top + 176;
        EditBox nameBox = new EditBox(this.font, x + 1, y, 128, 16, Component.translatable("true_portals.editor.row.name"));
        nameBox.setMaxLength(PortalLabel.MAX_NAME);
        nameBox.setValue(typedName);
        nameBox.setResponder(text -> typedName = text);
        this.addRenderableWidget(nameBox);
        EditBox frequencyBox = new EditBox(this.font, x + 134, y, 61, 16, Component.translatable("true_portals.editor.row.frequency"));
        frequencyBox.setMaxLength(4);
        frequencyBox.setValue(typedFrequency);
        frequencyBox.setResponder(text -> typedFrequency = text);
        this.addRenderableWidget(frequencyBox);

        // Buttons.
        boolean creative = this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
        Button first = blueprintMode()
                ? Button.builder(Component.translatable("true_portals.designer.finish_now"), b -> send(BuildPortalPayload.FINISH))
                        .bounds(x, bottom, 112, 20).build()
                : Button.builder(Component.translatable("true_portals.designer.build"), b -> send(BuildPortalPayload.BUILD))
                        .bounds(x, bottom, 112, 20).build();
        first.active = creative;
        if (!creative) {
            first.setTooltip(Tooltip.create(Component.translatable("true_portals.designer.creative_only")));
        }
        this.addRenderableWidget(first);
        this.addRenderableWidget(blueprintMode()
                ? Button.builder(Component.translatable("true_portals.designer.blueprint_cancel"), b -> send(BuildPortalPayload.CANCEL))
                        .bounds(x + 114, bottom, 112, 20).build()
                : Button.builder(Component.translatable("true_portals.designer.blueprint"), b -> startPlacement())
                        .bounds(x + 114, bottom, 112, 20).build());
        this.addRenderableWidget(Button.builder(blueprintMode() ? CommonComponents.GUI_DONE : CommonComponents.GUI_CANCEL, b -> this.onClose())
                .bounds(x + 228, bottom, 112, 20).build());
        if (blueprintMode()) {
            // The settings of a placed blueprint cannot be changed; cancel it to design again.
            for (var child : this.children()) {
                if (child instanceof AbstractWidget widget && widget.getY() < bottom && widget.getX() < this.left + PREVIEW_X) {
                    widget.active = false;
                }
                if (child instanceof EditBox box) {
                    box.setEditable(false);
                }
            }
        }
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
        this.message = "";
        this.rebuildWidgets();
    }

    private void changed() {
        this.message = "";
        this.rebuildWidgets();
    }

    private Component itemName() {
        Identifier id = Identifier.tryParse(item);
        return id == null ? Component.literal(item) : new ItemStack(BuiltInRegistries.ITEM.getValue(id)).getHoverName();
    }

    private Block frameBlock() {
        Identifier id = Identifier.tryParse(frame);
        return id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
    }

    private int frequency() {
        String digits = typedFrequency.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? -1 : Integer.parseInt(digits);
    }

    private void send(int action) {
        ClientPlayNetworking.send(new BuildPortalPayload(target.pos(), action, form.ordinal(), portalWidth, portalHeight,
                orientation().ordinal(), color, frame, typedName, frequency(), ignition().ordinal(), item, target.pos(),
                target.facing().get2DDataValue(), style()));
    }

    private int style() {
        return PortalStyles.pack(surface, particle, particleColor);
    }

    /** Built directly: lying, or standing across the control block's direction. */
    private PortalOrientation orientation() {
        return lyingPortal ? PortalOrientation.LYING : PortalOrientation.facing(target.facing());
    }

    /** "Place blueprint": the designer closes and the blueprint control starts. */
    private void startPlacement() {
        BlueprintPlacement.start(new BuildPortalPayload(target.pos(), BuildPortalPayload.BLUEPRINT, form.ordinal(), portalWidth,
                portalHeight, orientation().ordinal(), color, frame, typedName, frequency(), ignition().ordinal(), item, target.pos(),
                target.facing().get2DDataValue(), style()), lyingPortal);
        this.onClose();
    }

    /** Off = automatic; on = the method of the chosen item (flint and steel = fire, a bucket = liquid, else item). */
    private Ignition ignition() {
        if (!ignitionOn) {
            return Ignition.AUTOMATIC;
        }
        Ignition method = IgnitionItems.method(IgnitionItems.item(item));
        return method == null ? Ignition.FIRE : method;
    }

    private void pickFrame(String blockId) {
        this.frame = blockId;
        this.message = "";
        this.rebuildWidgets();
    }

    private void pickItem(String itemId) {
        this.item = itemId;
        this.message = "";
        this.rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private BlockState surfaceState() {
        BlockState state = Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X)
                .setValue(PortalColors.COLOR, PortalColor.values()[color]);
        return PortalStyles.withSurface(state, surface);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 8, PortalUi.TEXT);
        int x = this.left + PAD;

        // 3D preview with the particles in their colour.
        boolean[][] mask = form.mask(portalWidth, portalHeight);
        PortalColor shownParticleColor = PortalColor.values()[particleColor];
        Preview3D.draw(graphics, this.left + PREVIEW_X, this.top + PREVIEW_TOP, PREVIEW_W, PREVIEW_H,
                new Preview3D.Model((u, v) -> u >= 0 && v >= 0 && u < portalWidth && v < portalHeight && mask[u][v], portalWidth, portalHeight,
                        lyingPortal, frameBlock(), surfaceState(), particle,
                        shownParticleColor), zoom);
        graphics.text(this.font, Component.translatable("true_portals.ui.zoom_hint"), this.left + PREVIEW_X + 42,
                this.top + PREVIEW_TOP + PREVIEW_H + 9, PortalUi.HEADER, false);
        Component line = !message.isEmpty() ? Component.translatable(message)
                : blueprintMode() ? Component.translatable("true_portals.designer.blueprint_progress", target.done(), target.total()) : null;
        if (line != null) {
            int lw = Math.min(PREVIEW_W - 4, this.font.width(line));
            int ly = this.top + PREVIEW_TOP + PREVIEW_H - 13;
            graphics.fill(this.left + PREVIEW_X + 1, ly - 2, this.left + PREVIEW_X + PREVIEW_W - 1, ly + 10, 0xC0000000);
            graphics.text(this.font, line, this.left + PREVIEW_X + (PREVIEW_W - lw) / 2, ly, message.isEmpty() ? 0xFFFFFFFF : 0xFFFF6B6B, false);
        }

        if (picker != null) {
            PortalUi.header(graphics, this.font, picker.title(), x, this.top + 22, LEFT_W);
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            PortalUi.drawPickerSwatches(graphics, pickerSwatches, picker.current());
            return;
        }

        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.portal"), x, this.top + 68, LEFT_W);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.particles"), x, this.top + 100, LEFT_W);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.frame_ignition"), x, this.top + 132, LEFT_W);
        PortalUi.header(graphics, this.font, Component.translatable("true_portals.ui.section.name_frequency"), x, this.top + 166, LEFT_W);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        PortalUi.swatch(graphics, colorButton.getX() + 16, colorButton.getY() + 4, 14, PortalUi.portalSwatch(color, surface));
        PortalUi.swatch(graphics, particleColorButton.getX() + 16, particleColorButton.getY() + 4, 14, PortalUi.particleSwatch(particleColor, particle));
        graphics.item(new ItemStack(frameBlock()), frameButton.getX() + (frameButton.getWidth() - 16) / 2, frameButton.getY() + 2);
        if (itemButton.visible) {
            graphics.item(new ItemStack(IgnitionItems.item(item)), itemButton.getX() + (itemButton.getWidth() - 16) / 2, itemButton.getY() + 2);
        }
    }
}
