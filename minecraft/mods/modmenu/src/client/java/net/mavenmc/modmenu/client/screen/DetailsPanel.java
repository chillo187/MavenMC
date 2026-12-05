package net.mavenmc.modmenu.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.mavenmc.modmenu.catalog.DependencyInfo;
import net.mavenmc.modmenu.catalog.ModDetails;
import net.mavenmc.modmenu.catalog.ModInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractTextAreaWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Scrollable details of the selected mod: header, authors, license, description, dependencies, other links.
 * Lines are laid out once per selection/width change; drawing only iterates them.
 */
final class DetailsPanel extends AbstractTextAreaWidget {
    private record Line(FormattedCharSequence text, int color, boolean shadow, int spaceBefore) {
    }

    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREY = 0xFF9AA1AE;
    private static final int TEXT = 0xFFDDDDDD;
    private static final int GREEN = 0xFF4ADE80;
    private static final int RED = 0xFFF87171;
    private static final int YELLOW = 0xFFFACC15;
    private static final int HEADING = 0xFF22D3EE;

    private final Font font;
    private final List<Line> lines = new ArrayList<>();
    private int innerHeight;

    DetailsPanel(Font font, int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty(), AbstractScrollArea.defaultSettings(font.lineHeight));
        this.font = font;
    }

    void show(ModInfo mod, ModDetails details) {
        this.lines.clear();
        if (mod != null) {
            int width = this.getWidth() - this.totalInnerPadding();
            add(Component.literal(mod.name()), WHITE, true, 0, width);
            add(Component.literal(mod.version() + "  ·  " + mod.id()), GREY, false, 2, width);
            if (!mod.authors().isEmpty()) {
                add(Component.translatable("true_modmenu.details.by", String.join(", ", mod.authors())), GREY, false, 2, width);
            }
            if (details != null && !details.contributors().isEmpty()) {
                add(Component.translatable("true_modmenu.details.contributors", String.join(", ", details.contributors())), GREY, false, 0, width);
            }
            if (details != null && !details.licenses().isEmpty()) {
                add(Component.translatable("true_modmenu.details.license", String.join(", ", details.licenses())), GREY, false, 0, width);
            }
            if (!mod.description().isEmpty()) {
                add(Component.literal(mod.description()), TEXT, false, 6, width);
            }
            if (details != null && !details.dependencies().isEmpty()) {
                add(Component.translatable("true_modmenu.details.dependencies"), HEADING, false, 8, width);
                for (DependencyInfo dependency : details.dependencies()) {
                    add(dependencyLine(dependency), colorOf(dependency), false, 1, width);
                }
            }
            if (details != null && !details.otherLinks().isEmpty()) {
                add(Component.translatable("true_modmenu.details.links"), HEADING, false, 8, width);
                details.otherLinks().forEach((label, url) -> add(Component.literal(label + ": " + url), GREY, false, 1, width));
            }
        }
        this.innerHeight = this.lines.stream().mapToInt(line -> line.spaceBefore() + this.font.lineHeight).sum();
        this.setScrollAmount(0);
    }

    private void add(Component text, int color, boolean shadow, int spaceBefore, int width) {
        List<FormattedCharSequence> wrapped = this.font.split(text, Math.max(20, width));
        for (int i = 0; i < wrapped.size(); i++) {
            this.lines.add(new Line(wrapped.get(i), color, shadow, i == 0 ? spaceBefore : 0));
        }
    }

    private static Component dependencyLine(DependencyInfo dependency) {
        String kind = dependency.kind().name().toLowerCase(Locale.ROOT);
        String status = dependency.status().name().toLowerCase(Locale.ROOT);
        String requirement = dependency.requirement().isEmpty() || dependency.requirement().equals("*") ? "" : " " + dependency.requirement();
        String installed = dependency.installedVersion() == null ? "" : " (" + dependency.installedVersion() + ")";
        return Component.translatable("true_modmenu.dependency.line",
                Component.translatable("true_modmenu.dependency.kind." + kind),
                dependency.modId() + requirement,
                Component.translatable("true_modmenu.dependency.status." + status).getString() + installed);
    }

    private static int colorOf(DependencyInfo dependency) {
        return switch (dependency.status()) {
            case OK -> GREEN;
            case OPTIONAL_MISSING -> GREY;
            case WRONG_VERSION -> YELLOW;
            case MISSING, INCOMPATIBLE -> RED;
        };
    }

    @Override
    protected int getInnerHeight() {
        return this.innerHeight;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = this.getInnerLeft();
        int y = this.getInnerTop();
        for (Line line : this.lines) {
            y += line.spaceBefore();
            graphics.text(this.font, line.text(), x, y, line.color(), line.shadow());
            y += this.font.lineHeight;
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
