package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.mavenmc.portals.destination.Target;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Coordinates of a place target (TP5a, also hub targets in TP6a): dimension, x / y / z, view direction and optionally a
 * name; "Use my position" fills in where the player stands (as in Wormhole's target device).
 */
final class PlaceScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int PAD = 10;
    private static final int TEXT = 0xFF404040;
    private static final List<Float> YAWS = List.of(0.0F, 90.0F, 180.0F, -90.0F);

    private final Screen parent;
    private final boolean withName;
    private final Consumer<Target> onApply;
    private final List<String> dimensions = new ArrayList<>(List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"));
    private String name;
    private String dimension;
    private String x;
    private String y;
    private String z;
    private float yaw;
    private EditBox nameBox;
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private int left;
    private int top;
    private int boxHeight;

    PlaceScreen(Screen parent, Target initial, boolean withName, Consumer<Target> onApply) {
        super(Component.translatable("true_portals.destination.place_title"));
        this.parent = parent;
        this.withName = withName;
        this.onApply = onApply;
        Target start = initial;
        if (start == null) {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            start = player == null ? new Target("", "minecraft:overworld", 0, 64, 0, 0.0F, false)
                    : new Target("", player.level().dimension().identifier().toString(), player.getBlockX(), player.getBlockY(),
                            player.getBlockZ(), snap(player.getYRot()), false);
        }
        this.name = start.name();
        this.dimension = start.dimension();
        this.x = Integer.toString(start.x());
        this.y = Integer.toString(start.y());
        this.z = Integer.toString(start.z());
        this.yaw = snap(start.yaw());
        if (!dimensions.contains(dimension)) {
            dimensions.add(dimension);
        }
    }

    private static float snap(float yaw) {
        int quarter = Math.floorMod(Math.round(yaw / 90.0F), 4);
        return YAWS.get(quarter);
    }

    @Override
    protected void init() {
        this.boxHeight = withName ? 186 : 162;
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - this.boxHeight) / 2;
        int x0 = this.left + PAD;
        int inner = WIDTH - 2 * PAD;
        int row = this.top + 24;
        if (withName) {
            this.nameBox = new EditBox(this.font, x0 + 50, row, inner - 50, 18, Component.translatable("true_portals.editor.row.name"));
            this.nameBox.setMaxLength(Target.MAX_NAME);
            this.nameBox.setValue(name);
            this.nameBox.setResponder(text -> name = text);
            this.addRenderableWidget(this.nameBox);
            row += 24;
        }
        this.addRenderableWidget(CycleButton.builder(PortalEditorScreen::dimensionName, dimension).withValues(dimensions)
                .create(x0, row, inner, 20, Component.translatable("true_portals.destination.dimension"), (b, v) -> dimension = v));
        row += 24;
        int third = (inner - 8) / 3;
        this.xBox = coordinate(x0, row, third, x, v -> x = v);
        this.yBox = coordinate(x0 + third + 4, row, third, y, v -> y = v);
        this.zBox = coordinate(x0 + 2 * third + 8, row, inner - 2 * third - 8, z, v -> z = v);
        row += 24;
        this.addRenderableWidget(CycleButton.builder((Float f) -> Component.translatable("true_portals.destination.facing."
                        + (f == 0.0F ? "south" : f == 90.0F ? "west" : f == 180.0F ? "north" : "east")), yaw).withValues(YAWS)
                .create(x0, row, inner, 20, Component.translatable("true_portals.destination.facing"), (b, v) -> yaw = v));
        row += 24;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.destination.here"), b -> {
            var player = this.minecraft.player;
            if (player != null) {
                dimension = player.level().dimension().identifier().toString();
                if (!dimensions.contains(dimension)) {
                    dimensions.add(dimension);
                }
                x = Integer.toString(player.getBlockX());
                y = Integer.toString(player.getBlockY());
                z = Integer.toString(player.getBlockZ());
                yaw = snap(player.getYRot());
                this.rebuildWidgets();
            }
        }).bounds(x0, row, inner, 20).build());
        row += 28;
        int half = (inner - 4) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.label.apply"), b -> apply())
                .bounds(x0, row, half, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).bounds(x0 + half + 4, row, half, 20).build());
    }

    private EditBox coordinate(int bx, int by, int w, String value, Consumer<String> responder) {
        EditBox box = new EditBox(this.font, bx + 10, by + 1, w - 10, 18, Component.empty());
        box.setMaxLength(9);
        box.setValue(value);
        box.setResponder(responder);
        this.addRenderableWidget(box);
        return box;
    }

    private void apply() {
        try {
            Target target = new Target(name.strip(), dimension, Integer.parseInt(x.strip()), Integer.parseInt(y.strip()),
                    Integer.parseInt(z.strip()), yaw, false);
            this.minecraft.gui.setScreen(parent);
            onApply.accept(target);
        } catch (NumberFormatException e) {
            // Not a number: stay open, the fields show what is wrong.
        }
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
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + this.boxHeight);
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 9, TEXT);
        if (withName) {
            graphics.text(this.font, Component.translatable("true_portals.editor.row.name"), this.left + PAD, this.top + 29, TEXT, false);
        }
        int row = this.top + 24 + (withName ? 24 : 0) + 24 + 6;
        int inner = WIDTH - 2 * PAD;
        int third = (inner - 8) / 3;
        graphics.text(this.font, Component.literal("X"), this.left + PAD, row, TEXT, false);
        graphics.text(this.font, Component.literal("Y"), this.left + PAD + third + 4, row, TEXT, false);
        graphics.text(this.font, Component.literal("Z"), this.left + PAD + 2 * third + 8, row, TEXT, false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
