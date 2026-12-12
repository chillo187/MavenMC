package net.mavenmc.portals.client;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.editor.SetFrequencyPayload;
import net.mavenmc.portals.editor.SetLabelPayload;
import net.mavenmc.portals.editor.SetPortalColorPayload;
import net.mavenmc.portals.frequency.FrequencyEntry;
import net.mavenmc.portals.label.LabelText;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Portal editor, basic mode (TP8): opened by right-clicking a portal with the Portal Stick. Three tabs so it fits on a
 * small GUI (height 236): "General" (portal, 16 colours for free, link), "Frequency" (TP8b) and "Name tag" (TP8c). Every
 * change goes to the server, which checks it and sends the portal's new state back.
 */
public final class PortalEditorScreen extends Screen {
    /** The editor's tabs. */
    public enum Tab { GENERAL, FREQUENCY, NAME }

    private static final int WIDTH = 236;
    private static final int HEIGHT = 236;
    private static final int PAD = 10;
    private static final int CONTENT = 48;
    private static final int SWATCH = 22;
    private static final int SECTION = 14;
    private static final int LINE = 11;
    // Vanilla container colours.
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int TEXT = 0xFF404040;
    private static final int WARN = 0xFFAA0000;
    /** Swatch colours: the vanilla dye colours, the original portal's purple for VANILLA. */
    private static final int[] SWATCH_COLORS = {
        0xFF8932B8, 0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F, 0xFFF38BAA,
        0xFF474F52, 0xFF9D9D97, 0xFF169C9C, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16, 0xFFB02E26, 0xFF1D1D21};

    private PortalInfoPayload info;
    private Tab tab = Tab.GENERAL;
    private int left;
    private int top;
    private int swatchTop;
    private int swatchLeft;
    private EditBox frequencyBox;
    private EditBox nameBox;
    private String labelColor;
    private int labelRange;
    private boolean labelDestination;

    public PortalEditorScreen(PortalInfoPayload info) {
        super(Component.translatable("true_portals.editor.title"));
        this.info = info;
        loadLabel();
    }

    public PortalInfoPayload info() {
        return info;
    }

    public Tab tab() {
        return tab;
    }

    /** New portal state from the server (after a change). */
    public void update(PortalInfoPayload info) {
        this.info = info;
        loadLabel();
        this.rebuildWidgets();
    }

    /** Switches the tab (also used by the client game test). */
    public void showTab(Tab next) {
        this.tab = next;
        this.rebuildWidgets();
    }

    private void loadLabel() {
        this.labelColor = info.labelColor();
        this.labelRange = info.labelRange();
        this.labelDestination = info.labelDestination();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        int inner = WIDTH - 2 * PAD;
        int tabWidth = (inner - 4) / 3;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            Button button = Button.builder(Component.translatable("true_portals.editor.tab." + t.name().toLowerCase(java.util.Locale.ROOT)),
                    b -> showTab(t)).bounds(this.left + PAD + i * (tabWidth + 2), this.top + 22, tabWidth, 20).build();
            button.active = t != tab;
            this.addRenderableWidget(button);
        }
        switch (tab) {
            case GENERAL -> initGeneral();
            case FREQUENCY -> initFrequency();
            case NAME -> initName();
        }
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.left + (WIDTH - 100) / 2, this.top + HEIGHT - PAD - 20, 100, 20).build());
    }

    private void initGeneral() {
        this.swatchTop = this.top + CONTENT + SECTION + 2 * LINE + 6 + SECTION;
        this.swatchLeft = this.left + (WIDTH - 8 * SWATCH) / 2;
        PortalColor[] colors = PortalColor.values();
        for (int i = 0; i < colors.length; i++) {
            int index = i;
            this.addRenderableWidget(Button.builder(Component.empty(), button -> pick(index))
                    .bounds(swatchLeft + (i % 8) * SWATCH, swatchTop + (i / 8) * SWATCH, SWATCH - 2, SWATCH - 2)
                    .tooltip(Tooltip.create(colorName(colors[i])))
                    .build());
        }
    }

    private void initFrequency() {
        int x = this.left + PAD;
        int y = this.top + CONTENT + SECTION;
        this.frequencyBox = new EditBox(this.font, x, y, 44, 18, Component.translatable("true_portals.editor.tab.frequency"));
        this.frequencyBox.setMaxLength(4);
        this.frequencyBox.setValue(info.hasFrequency() ? FrequencyEntry.format(info.frequency()) : "");
        this.addRenderableWidget(this.frequencyBox);
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.frequency.set"), button -> setFrequency())
                .bounds(x + 48, y - 1, 80, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.frequency.clear"),
                        button -> ClientPlayNetworking.send(new SetFrequencyPayload(info.pos(), -1)))
                .bounds(x + 132, y - 1, WIDTH - 2 * PAD - 132, 20).build());
    }

    private void initName() {
        int x = this.left + PAD;
        int inner = WIDTH - 2 * PAD;
        int y = this.top + CONTENT + SECTION;
        String typed = this.nameBox != null ? this.nameBox.getValue() : info.labelName();
        this.nameBox = new EditBox(this.font, x, y, inner, 18, Component.translatable("true_portals.editor.label.name"));
        this.nameBox.setMaxLength(PortalLabel.MAX_NAME);
        this.nameBox.setValue(typed);
        this.addRenderableWidget(this.nameBox);
        y += 24;
        this.addRenderableWidget(CycleButton.builder(PortalEditorScreen::labelColorName, labelColor)
                .withValues(PortalLabel.COLORS)
                .create(x, y, inner, 20, Component.translatable("true_portals.editor.label.color"), (b, v) -> labelColor = v));
        y += 24;
        this.addRenderableWidget(CycleButton.builder(PortalEditorScreen::rangeName, labelRange)
                .withValues(PortalLabel.RANGES)
                .create(x, y, inner, 20, Component.translatable("true_portals.editor.label.range"), (b, v) -> labelRange = v));
        y += 24;
        this.addRenderableWidget(CycleButton.builder(
                        (Boolean d) -> Component.translatable(d ? "true_portals.editor.label.show.destination" : "true_portals.editor.label.show.name"),
                        labelDestination)
                .withValues(List.of(false, true))
                .create(x, y, inner, 20, Component.translatable("true_portals.editor.label.show"), (b, v) -> labelDestination = v));
        y += 26;
        int half = (inner - 4) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.label.apply"), button -> ClientPlayNetworking.send(
                new SetLabelPayload(info.pos(), this.nameBox.getValue(), labelColor, labelRange, labelDestination))).bounds(x, y, half, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.label.remove"), button -> {
            this.nameBox.setValue("");
            ClientPlayNetworking.send(new SetLabelPayload(info.pos(), "", PortalLabel.WHITE, PortalLabel.DEFAULT_RANGE, false));
        }).bounds(x + half + 4, y, inner - half - 4, 20).build());
    }

    private void pick(int index) {
        if (index == info.color()) {
            return;
        }
        if (!info.linked()) {
            ClientPlayNetworking.send(new SetPortalColorPayload(info.pos(), index));
            return;
        }
        // A new colour removes the portal's fixed link: ask first (owner decision 2026-12-12).
        this.minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                ClientPlayNetworking.send(new SetPortalColorPayload(info.pos(), index));
            }
            this.minecraft.gui.setScreen(this);
        }, Component.translatable("true_portals.editor.unlink.title"), Component.translatable("true_portals.color.unlink_warning_editor")));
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
        graphics.centeredText(this.font, this.title, this.left + WIDTH / 2, this.top + PAD, TEXT);
        switch (tab) {
            case GENERAL -> extractGeneral(graphics);
            case FREQUENCY -> extractFrequency(graphics);
            case NAME -> extractName(graphics);
        }
        if (!info.message().isEmpty()) {
            graphics.centeredText(this.font, Component.translatable(info.message()), this.left + WIDTH / 2,
                    this.top + HEIGHT - PAD - 20 - LINE - 2, WARN);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (tab == Tab.GENERAL) {
            PortalColor[] colors = PortalColor.values();
            for (int i = 0; i < colors.length; i++) {
                int sx = swatchLeft + (i % 8) * SWATCH + 3;
                int sy = swatchTop + (i / 8) * SWATCH + 3;
                if (i == info.color()) {
                    graphics.fill(sx - 3, sy - 3, sx + SWATCH - 5, sy + SWATCH - 5, LIGHT);
                    graphics.fill(sx - 2, sy - 2, sx + SWATCH - 6, sy + SWATCH - 6, OUTLINE);
                }
                graphics.fill(sx, sy, sx + SWATCH - 8, sy + SWATCH - 8, SWATCH_COLORS[i]);
            }
        }
    }

    private void extractGeneral(GuiGraphicsExtractor graphics) {
        int x = this.left + PAD;
        int y = section(graphics, this.top + CONTENT, "portal");
        Component form = Component.translatable(info.lying() ? "true_portals.editor.lying" : "true_portals.editor.upright",
                info.width(), info.height(), info.blocks());
        graphics.text(this.font, form, x, y, TEXT, false);
        y += LINE;
        graphics.text(this.font, Component.translatable("true_portals.editor.place", dimensionName(info.dimension()),
                info.pos().getX(), info.pos().getY(), info.pos().getZ()), x, y, TEXT, false);
        y += LINE + 6;
        section(graphics, y, "color");
        y = section(graphics, this.swatchTop + 2 * SWATCH + 4, "link");
        if (info.hasFrequency()) {
            graphics.text(this.font, Component.translatable("true_portals.editor.link.frequency", FrequencyEntry.format(info.frequency())),
                    x, y, TEXT, false);
        } else if (info.hasFixedLink()) {
            graphics.text(this.font, Component.translatable("true_portals.editor.link.fixed", dimensionName(info.targetDimension()),
                    info.target().getX(), info.target().getY(), info.target().getZ()), x, y, TEXT, false);
            if (!info.targetWorks()) {
                y += LINE;
                graphics.text(this.font, Component.translatable("true_portals.editor.link.broken"), x, y, WARN, false);
            }
        } else {
            graphics.text(this.font, Component.translatable(info.lying() ? "true_portals.editor.link.lying"
                    : info.fixedLinks() ? "true_portals.editor.link.free" : "true_portals.editor.link.vanilla"), x, y, TEXT, false);
        }
        if (!info.lying() && !info.hasFrequency()) {
            y += LINE;
            graphics.text(this.font, Component.translatable("true_portals.editor.link.smart_return",
                    Component.translatable(info.smartReturn() ? "options.on" : "options.off")), x, y, TEXT, false);
        }
    }

    private void extractFrequency(GuiGraphicsExtractor graphics) {
        int x = this.left + PAD;
        section(graphics, this.top + CONTENT, "frequency");
        int y = this.top + CONTENT + SECTION + 26;
        Component status;
        int color = TEXT;
        if (!info.hasFrequency()) {
            status = Component.translatable("true_portals.editor.frequency.none");
        } else if (info.partnerDimension().isEmpty()) {
            status = Component.translatable("true_portals.editor.frequency.waiting");
            color = WARN;
        } else {
            status = Component.translatable("true_portals.editor.frequency.partner", dimensionName(info.partnerDimension()),
                    info.partner().getX(), info.partner().getY(), info.partner().getZ());
        }
        graphics.text(this.font, status, x, y, color, false);
        graphics.text(this.font, Component.translatable("true_portals.editor.frequency.help"), x, y + LINE + 4, TEXT, false);
    }

    private void extractName(GuiGraphicsExtractor graphics) {
        section(graphics, this.top + CONTENT, "name");
    }

    /** Section title with a thin line; returns the y of the content below it. */
    private int section(GuiGraphicsExtractor graphics, int y, String key) {
        Component title = Component.translatable("true_portals.editor.section." + key);
        int x = this.left + PAD;
        graphics.text(this.font, title, x, y, TEXT, false);
        int lineX = x + this.font.width(title) + 4;
        graphics.fill(lineX, y + 4, this.left + WIDTH - PAD, y + 5, 0xFF8B8B8B);
        return y + SECTION;
    }

    private static Component colorName(PortalColor color) {
        return color == PortalColor.VANILLA ? Component.translatable("true_portals.editor.color.vanilla")
                : Component.translatable("color.minecraft." + color.getSerializedName());
    }

    private static Component labelColorName(String choice) {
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

    private static Component dimensionName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> Component.translatable("true_portals.editor.dimension.overworld");
            case "minecraft:the_nether" -> Component.translatable("true_portals.editor.dimension.nether");
            case "minecraft:the_end" -> Component.translatable("true_portals.editor.dimension.end");
            default -> Component.literal(id);
        };
    }

    /** Raised vanilla-style box: black outline, white top/left edge, dark bottom/right edge. */
    private static void raised(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0 + 1, y0, x1 - 1, y1, OUTLINE);
        g.fill(x0, y0 + 1, x1, y1 - 1, OUTLINE);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL);
        g.fill(x0 + 1, y0 + 1, x1 - 3, y0 + 3, LIGHT);
        g.fill(x0 + 1, y0 + 1, x0 + 3, y1 - 3, LIGHT);
        g.fill(x0 + 3, y1 - 3, x1 - 1, y1 - 1, SHADE);
        g.fill(x1 - 3, y0 + 3, x1 - 1, y1 - 1, SHADE);
    }
}
