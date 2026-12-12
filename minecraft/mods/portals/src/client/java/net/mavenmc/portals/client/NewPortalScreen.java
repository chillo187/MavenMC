package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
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
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Designer for a new portal (TP8f), opened by right-clicking a Portal Control Block: live preview, then ◀ ▶ rows for
 * form, standing/lying, width, height, colour, the frame block (block list), surface and particles, name and frequency, "Build directly"
 * (creative mode) and "Place blueprint" (TP8g) with its ignition (TP8h). For a placed blueprint it shows its settings and progress with
 * "Finish now" (creative) and "Cancel blueprint". The server checks everything again before it builds.
 */
public final class NewPortalScreen extends Screen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 260;
    private static final int PAD = 10;
    private static final int PREVIEW_TOP = 22;
    private static final int PREVIEW_HEIGHT = 56;
    private static final int ROWS_TOP = 96;
    private static final int ROW = 22;
    private static final int TEXT = 0xFF404040;
    private static final int WARN = 0xFFAA0000;

    /** A ◀ value ▶ control: the value is drawn between the arrow buttons. */
    private record Stepper(int x, int y, int w, Supplier<Component> value) {
    }

    private final OpenDesignerPayload target;
    private final List<Stepper> steppers = new ArrayList<>();
    private PortalForm form = PortalForm.RECTANGLE;
    /** "Standing" or "lying" (owner feedback 2026-12-12: the direction is set in the blueprint control or by the block). */
    private boolean lyingPortal;
    private int portalWidth = 2;
    private int portalHeight = 3;
    private int color;
    /** Portal block look and particles (owner request 2026-12-12). */
    private PortalSurface surface = PortalSurface.NETHER;
    private PortalParticle particle = PortalParticle.AUTO;
    private String frame = "minecraft:obsidian";
    private boolean ignitionOn = true;
    private String item = Ignition.DEFAULT_ITEM;
    private Button frameButton;
    private String typedName = "";
    private String typedFrequency = "";
    private String message = "";
    private Button itemButton;
    private EditBox nameBox;
    private EditBox frequencyBox;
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
            this.frame = blueprint.frame();
            this.surface = PortalStyles.surfaceOf(blueprint.style());
            this.particle = PortalStyles.particleOf(blueprint.style());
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

    /** Message from the server after a button; a finished build, a placed or a cancelled blueprint close the designer. */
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
        this.steppers.clear();
        int x = this.left + PAD;
        int inner = WIDTH - 2 * PAD;
        int half = (inner - 4) / 2;
        int x2 = x + half + 4;
        int y = this.top + ROWS_TOP;

        stepper(x, y, half, () -> form = cycle(PortalForm.values(), form, -1), () -> form = cycle(PortalForm.values(), form, 1),
                () -> Component.translatable("true_portals.designer.form", Component.translatable("true_portals.designer.form."
                        + form.name().toLowerCase(java.util.Locale.ROOT))));
        stepper(x2, y, half, () -> lyingPortal = !lyingPortal, () -> lyingPortal = !lyingPortal,
                () -> Component.translatable(lyingPortal ? "true_portals.designer.orientation.lying" : "true_portals.designer.orientation.standing"));
        y += ROW;
        stepper(x, y, half, () -> portalWidth = clampSize(portalWidth - 1), () -> portalWidth = clampSize(portalWidth + 1),
                () -> Component.translatable("true_portals.designer.width", portalWidth));
        stepper(x2, y, half, () -> portalHeight = clampSize(portalHeight - 1), () -> portalHeight = clampSize(portalHeight + 1),
                () -> Component.translatable(lyingPortal ? "true_portals.designer.depth" : "true_portals.designer.height",
                        portalHeight));
        y += ROW;
        int count = PortalColor.values().length;
        stepper(x, y, half, () -> color = Math.floorMod(color - 1, count), () -> color = Math.floorMod(color + 1, count),
                () -> Component.literal("    ").append(PortalEditorScreen.colorName(PortalColor.values()[color])));
        // Frame block: a button that shows the block (owner feedback 2026-12-12).
        this.frameButton = Button.builder(Component.empty(),
                        b -> this.minecraft.gui.setScreen(new FramePickerScreen(this, FramePickerScreen.Mode.FRAME, frame, this::pickFrame)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.editor.frame.change", frameBlock().getName())))
                .bounds(x2, y, 44, 20).build();
        this.addRenderableWidget(this.frameButton);
        y += ROW;
        stepper(x, y, half, () -> surface = cycle(PortalSurface.values(), surface, -1), () -> surface = cycle(PortalSurface.values(), surface, 1),
                () -> PortalEditorScreen.surfaceName(surface));
        stepper(x2, y, half, () -> particle = cycle(PortalParticle.values(), particle, -1), () -> particle = cycle(PortalParticle.values(), particle, 1),
                () -> PortalEditorScreen.particleName(particle, surface));
        y += ROW;

        int labelWidth = this.font.width(Component.translatable("true_portals.editor.row.name")) + 4;
        this.nameBox = new EditBox(this.font, x + labelWidth, y + 1, half - labelWidth, 18, Component.translatable("true_portals.editor.row.name"));
        this.nameBox.setMaxLength(PortalLabel.MAX_NAME);
        this.nameBox.setValue(typedName);
        this.nameBox.setResponder(text -> typedName = text);
        this.addRenderableWidget(this.nameBox);
        int freqLabel = this.font.width(Component.translatable("true_portals.editor.row.frequency")) + 4;
        this.frequencyBox = new EditBox(this.font, x2 + freqLabel, y + 1, 44, 18, Component.translatable("true_portals.editor.row.frequency"));
        this.frequencyBox.setMaxLength(4);
        this.frequencyBox.setValue(typedFrequency);
        this.frequencyBox.setResponder(text -> typedFrequency = text);
        this.addRenderableWidget(this.frequencyBox);
        y += ROW;

        // Ignition of the blueprint (TP8h): on (with the item shown on the button) or off (opens by itself).
        stepper(x, y, half, () -> ignitionOn = !ignitionOn, () -> ignitionOn = !ignitionOn,
                () -> Component.translatable(ignitionOn ? "true_portals.designer.ignition.on" : "true_portals.designer.ignition.off"));
        this.itemButton = Button.builder(Component.empty(),
                        b -> this.minecraft.gui.setScreen(new FramePickerScreen(this, FramePickerScreen.Mode.IGNITION, item, this::pickItem)))
                .tooltip(Tooltip.create(Component.translatable("true_portals.designer.item", itemName())))
                .bounds(x2, y, 44, 20).build();
        this.itemButton.visible = ignitionOn;
        this.addRenderableWidget(this.itemButton);
        y += ROW + 4;

        boolean creative = this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
        int third = (inner - 8) / 3;
        Button first = blueprintMode()
                ? Button.builder(Component.translatable("true_portals.designer.finish_now"), b -> send(BuildPortalPayload.FINISH))
                        .bounds(x, y, third, 20).build()
                : Button.builder(Component.translatable("true_portals.designer.build"), b -> send(BuildPortalPayload.BUILD))
                        .bounds(x, y, third, 20).build();
        first.active = creative;
        if (!creative) {
            first.setTooltip(Tooltip.create(Component.translatable("true_portals.designer.creative_only")));
        }
        this.addRenderableWidget(first);
        this.addRenderableWidget(blueprintMode()
                ? Button.builder(Component.translatable("true_portals.designer.blueprint_cancel"), b -> send(BuildPortalPayload.CANCEL))
                        .bounds(x + third + 4, y, third, 20).build()
                : Button.builder(Component.translatable("true_portals.designer.blueprint"), b -> startPlacement())
                        .bounds(x + third + 4, y, third, 20).build());
        this.addRenderableWidget(Button.builder(blueprintMode() ? CommonComponents.GUI_DONE : CommonComponents.GUI_CANCEL, b -> this.onClose())
                .bounds(x + 2 * third + 8, y, inner - 2 * third - 8, 20).build());
        if (blueprintMode()) {
            // The settings of a placed blueprint cannot be changed; cancel it to design again.
            for (var child : this.children()) {
                if (child instanceof Button button && button.getY() < y) {
                    button.active = false;
                }
                if (child instanceof EditBox box) {
                    box.setEditable(false);
                }
            }
        }
    }

    private void stepper(int x, int y, int w, Runnable previous, Runnable next, Supplier<Component> value) {
        this.addRenderableWidget(Button.builder(Component.literal("◀"), b -> {
            previous.run();
            changed();
        }).bounds(x, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("▶"), b -> {
            next.run();
            changed();
        }).bounds(x + w - 20, y, 20, 20).build());
        this.steppers.add(new Stepper(x + 20, y, w - 40, value));
    }

    private void changed() {
        message = "";
        if (itemButton != null) {
            itemButton.visible = ignitionOn;
        }
    }

    private static <T> T cycle(T[] values, T current, int step) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                return values[Math.floorMod(i + step, values.length)];
            }
        }
        return values[0];
    }

    private static int clampSize(int size) {
        return Math.max(PortalForm.MIN_SIZE, Math.min(PortalForm.MAX_SIZE, size));
    }

    private Component itemName() {
        Identifier id = Identifier.tryParse(item);
        return id == null ? Component.literal(item) : new ItemStack(BuiltInRegistries.ITEM.getValue(id)).getHoverName();
    }

    private Block frameBlock() {
        Identifier id = Identifier.tryParse(frame);
        return id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
    }

    private void send(int action) {
        String digits = typedFrequency.replaceAll("[^0-9]", "");
        int frequency = digits.isEmpty() ? -1 : Integer.parseInt(digits);
        ClientPlayNetworking.send(new BuildPortalPayload(target.pos(), action, form.ordinal(), portalWidth, portalHeight,
                orientation().ordinal(), color, frame, typedName, frequency, ignition().ordinal(), item, target.pos(),
                target.facing().get2DDataValue(), style()));
    }

    private int style() {
        return PortalStyles.pack(surface, particle);
    }

    /** Built directly: lying, or standing across the control block's direction. */
    private PortalOrientation orientation() {
        return lyingPortal ? PortalOrientation.LYING : PortalOrientation.facing(target.facing());
    }

    /** "Place blueprint": the designer closes and the blueprint follows the cursor until the player confirms a spot. */
    private void startPlacement() {
        String digits = typedFrequency.replaceAll("[^0-9]", "");
        int frequency = digits.isEmpty() ? -1 : Integer.parseInt(digits);
        BlueprintPlacement.start(new BuildPortalPayload(target.pos(), BuildPortalPayload.BLUEPRINT, form.ordinal(), portalWidth,
                portalHeight, orientation().ordinal(), color, frame, typedName, frequency, ignition().ordinal(), item, target.pos(),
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

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 8, TEXT);
        boolean[][] mask = form.mask(portalWidth, portalHeight);
        // The control block blinks in the preview: there it becomes the middle of the bottom frame.
        PortalPreview.draw(graphics, this.left + PAD, this.top + PREVIEW_TOP, WIDTH - 2 * PAD, PREVIEW_HEIGHT,
                (u, v) -> u >= 0 && v >= 0 && u < portalWidth && v < portalHeight && mask[u][v], portalWidth, portalHeight,
                PortalColor.values()[color], surface, particle, frameBlock(), (portalWidth - 1) / 2, -1);
        Component line = !message.isEmpty() ? Component.translatable(message)
                : blueprintMode() ? Component.translatable("true_portals.designer.blueprint_progress", target.done(), target.total())
                : null;
        if (line != null) {
            PortalEditorScreen.centered(graphics, this.font, line, this.left + WIDTH / 2, this.top + PREVIEW_TOP + PREVIEW_HEIGHT + 5,
                    message.isEmpty() ? TEXT : WARN);
        }
        int rowY = this.top + ROWS_TOP + 4 * ROW;
        graphics.text(this.font, Component.translatable("true_portals.editor.row.name"), this.left + PAD, rowY + 6, TEXT, false);
        int half = (WIDTH - 2 * PAD - 4) / 2;
        graphics.text(this.font, Component.translatable("true_portals.editor.row.frequency"), this.left + PAD + half + 4, rowY + 6, TEXT, false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        for (Stepper stepper : steppers) {
            PortalEditorScreen.centered(graphics, this.font, stepper.value().get(), stepper.x() + stepper.w() / 2, stepper.y() + 6, TEXT);
        }
        // Colour swatch in front of the colour name (first stepper of the third row).
        Stepper colorStepper = steppers.get(4);
        Component name = PortalEditorScreen.colorName(PortalColor.values()[color]);
        int sx = colorStepper.x() + colorStepper.w() / 2 - (this.font.width(name) + 16) / 2;
        graphics.fill(sx - 1, colorStepper.y() + 4, sx + 11, colorStepper.y() + 16, 0xFF000000);
        graphics.fill(sx, colorStepper.y() + 5, sx + 10, colorStepper.y() + 15, PortalEditorScreen.SWATCH_COLORS[color]);
        // Block and item on their buttons.
        graphics.item(new ItemStack(frameBlock()), frameButton.getX() + (frameButton.getWidth() - 16) / 2, frameButton.getY() + 2);
        if (itemButton.visible) {
            graphics.item(new ItemStack(IgnitionItems.item(item)), itemButton.getX() + (itemButton.getWidth() - 16) / 2, itemButton.getY() + 2);
        }
    }
}
