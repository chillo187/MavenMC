package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Shared look of the portal designers (owner feedback 2026-12-12): section headers, selected-button frames, colour
 * swatches, size sliders and the choice grid (colours, particles) that replaces the controls while open.
 */
final class PortalUi {
    static final int TEXT = 0xFF404040;
    static final int HEADER = 0xFF6B6B6B;
    static final int SELECTED = 0xFFFFD84A;
    static final int WARN = 0xFFAA0000;
    static final int ROW = 22;
    static final int BUTTON = 18;

    private PortalUi() {
    }

    /** Small grey section title with a thin line to the right. */
    static void header(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w) {
        g.text(font, text, x, y, HEADER, false);
        int lineX = x + font.width(text) + 4;
        if (lineX < x + w) {
            g.fill(lineX, y + 4, x + w, y + 5, 0xFF9A9A9A);
        }
    }

    /** Yellow frame around the selected button of a group. */
    static void selected(GuiGraphicsExtractor g, AbstractWidget w) {
        int x0 = w.getX() - 1;
        int y0 = w.getY() - 1;
        int x1 = w.getX() + w.getWidth() + 1;
        int y1 = w.getY() + w.getHeight() + 1;
        g.fill(x0, y0, x1, y0 + 1, SELECTED);
        g.fill(x0, y1 - 1, x1, y1, SELECTED);
        g.fill(x0, y0, x0 + 1, y1, SELECTED);
        g.fill(x1 - 1, y0, x1, y1, SELECTED);
    }

    static void swatch(GuiGraphicsExtractor g, int x, int y, int size, int argb) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF000000);
        g.fill(x, y, x + size, y + size, argb);
    }

    /** Swatch of a particle colour: "like the portal" shows the portal colour with an "=" on it. */
    static void particleSwatch(GuiGraphicsExtractor g, Font font, int x, int y, int size, int particleColor, int portalColor) {
        if (particleColor == PortalStyles.SAME_COLOR) {
            swatch(g, x, y, size, PortalEditorScreen.SWATCH_COLORS[portalColor]);
            g.text(font, Component.literal("="), x + (size - font.width("=")) / 2 + 1, y + (size - 8) / 2 + 1, 0xFFFFFFFF, true);
        } else {
            swatch(g, x, y, size, PortalEditorScreen.SWATCH_COLORS[particleColor]);
        }
    }

    static Component particleColorName(int particleColor) {
        return particleColor == PortalStyles.SAME_COLOR ? Component.translatable("true_portals.editor.particle_color.same")
                : PortalEditorScreen.colorName(PortalColor.values()[particleColor]);
    }

    /** Slider for a portal size (whole blocks). */
    static final class SizeSlider extends AbstractSliderButton {
        private final String key;
        private final int min;
        private final int max;
        private final IntConsumer onChange;

        SizeSlider(int x, int y, int w, String key, int min, int max, int initial, IntConsumer onChange) {
            super(x, y, w, BUTTON, Component.empty(), (double) (initial - min) / (max - min));
            this.key = key;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            this.updateMessage();
        }

        int current() {
            return (int) Math.round(this.min + this.value * (this.max - this.min));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable(this.key, this.current()));
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(this.current());
        }
    }

    /** One entry of a choice grid: its label, a swatch colour (0 = none) and the value it stands for. */
    record Choice(Component label, int swatch, int value) {
    }

    /** The choices for a portal colour (original purple + 15 dyes). */
    static List<Choice> portalColors() {
        List<Choice> list = new ArrayList<>();
        for (PortalColor color : PortalColor.values()) {
            list.add(new Choice(PortalEditorScreen.colorName(color), PortalEditorScreen.SWATCH_COLORS[color.ordinal()], color.ordinal()));
        }
        return list;
    }

    /** The choices for a particle colour: "like the portal" first, then the colours. */
    static List<Choice> particleColors(int portalColor) {
        List<Choice> list = new ArrayList<>();
        list.add(new Choice(particleColorName(PortalStyles.SAME_COLOR), PortalEditorScreen.SWATCH_COLORS[portalColor], PortalStyles.SAME_COLOR));
        list.addAll(portalColors());
        return list;
    }

    static List<Choice> particles(IntFunction<Component> name) {
        List<Choice> list = new ArrayList<>();
        for (PortalParticle particle : PortalParticle.values()) {
            list.add(new Choice(name.apply(particle.ordinal()), 0, particle.ordinal()));
        }
        return list;
    }

    /** A choice grid, shown in place of the controls (title, buttons in columns, "Back"). */
    record Picker(Component title, List<Choice> choices, int current, IntConsumer pick) {
    }

    /** Adds the grid's buttons; returns the swatches to draw (button, colour). */
    static List<Object[]> addPicker(Picker picker, int x, int y, int w, int columns, java.util.function.Consumer<AbstractWidget> add,
                                    Runnable close) {
        List<Object[]> swatches = new ArrayList<>();
        int gap = 3;
        int bw = (w - (columns - 1) * gap) / columns;
        int i = 0;
        for (Choice choice : picker.choices()) {
            int col = i % columns;
            int row = i / columns;
            Component label = choice.swatch() != 0 ? Component.literal("    ").append(choice.label()) : choice.label();
            Button button = Button.builder(label, b -> {
                picker.pick().accept(choice.value());
                close.run();
            }).bounds(x + col * (bw + gap), y + row * (BUTTON + gap), bw, BUTTON).build();
            button.setTooltip(Tooltip.create(choice.label()));
            add.accept(button);
            swatches.add(new Object[] {button, choice});
            i++;
        }
        return swatches;
    }

    static void drawPickerSwatches(GuiGraphicsExtractor g, List<Object[]> swatches, int current) {
        for (Object[] entry : swatches) {
            Button button = (Button) entry[0];
            Choice choice = (Choice) entry[1];
            if (choice.swatch() != 0) {
                swatch(g, button.getX() + 5, button.getY() + 4, 10, choice.swatch());
            }
            if (choice.value() == current) {
                selected(g, button);
            }
        }
    }
}
