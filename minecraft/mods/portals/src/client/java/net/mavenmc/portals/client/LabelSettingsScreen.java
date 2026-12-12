package net.mavenmc.portals.client;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.editor.SetLabelPayload;
import net.mavenmc.portals.label.LabelText;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Name tag settings of the portal designer (TP8c/TP8d): text colour, visibility and "shows name / destination". The
 * name itself is typed in the designer. "Apply" sends name and settings together and returns to the designer.
 */
public final class LabelSettingsScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int HEIGHT = 150;
    private static final int PAD = 10;
    private static final int TEXT = 0xFF404040;

    private final PortalEditorScreen parent;
    private String color;
    private int range;
    private boolean destination;
    private int left;
    private int top;

    public LabelSettingsScreen(PortalEditorScreen parent) {
        super(Component.translatable("true_portals.editor.section.name"));
        this.parent = parent;
        PortalInfoPayload info = parent.info();
        this.color = info.labelColor();
        this.range = info.labelRange();
        this.destination = info.labelDestination();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        int x = this.left + PAD;
        int inner = WIDTH - 2 * PAD;
        int y = this.top + 24;
        this.addRenderableWidget(CycleButton.builder(LabelSettingsScreen::colorName, color)
                .withValues(PortalLabel.COLORS)
                .create(x, y, inner, 20, Component.translatable("true_portals.editor.label.color"), (b, v) -> color = v));
        y += 24;
        this.addRenderableWidget(CycleButton.builder(LabelSettingsScreen::rangeName, range)
                .withValues(PortalLabel.RANGES)
                .create(x, y, inner, 20, Component.translatable("true_portals.editor.label.range"), (b, v) -> range = v));
        y += 24;
        this.addRenderableWidget(CycleButton.builder(
                        (Boolean d) -> Component.translatable(d ? "true_portals.editor.label.show.destination" : "true_portals.editor.label.show.name"),
                        destination)
                .withValues(List.of(false, true))
                .create(x, y, inner, 20, Component.translatable("true_portals.editor.label.show"), (b, v) -> destination = v));
        y += 28;
        int third = (inner - 8) / 3;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.label.apply"), b -> {
            this.minecraft.gui.setScreen(parent);
            ClientPlayNetworking.send(new SetLabelPayload(parent.info().pos(), parent.typedName(), color, range, destination));
        }).bounds(x, y, third, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.label.remove"), b -> {
            this.minecraft.gui.setScreen(parent);
            ClientPlayNetworking.send(new SetLabelPayload(parent.info().pos(), "", PortalLabel.WHITE, PortalLabel.DEFAULT_RANGE, false));
        }).bounds(x + third + 4, y, third, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose())
                .bounds(x + 2 * third + 8, y, inner - 2 * third - 8, 20).build());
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
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 9, TEXT);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private static Component colorName(String choice) {
        Component name = switch (choice) {
            case PortalLabel.WHITE -> Component.translatable("color.minecraft.white");
            case PortalLabel.PORTAL -> Component.translatable("true_portals.editor.label.color.portal");
            default -> Component.translatable("color.minecraft." + choice);
        };
        int rgb = LabelText.rgb(choice, PortalColor.VANILLA);
        return PortalLabel.PORTAL.equals(choice) ? name : name.copy().withColor(rgb == 0 ? 0x303030 : rgb);
    }

    private static Component rangeName(Integer range) {
        return range == 0 ? Component.translatable("true_portals.editor.label.range.aim")
                : Component.translatable("true_portals.editor.label.range.blocks", range);
    }
}
