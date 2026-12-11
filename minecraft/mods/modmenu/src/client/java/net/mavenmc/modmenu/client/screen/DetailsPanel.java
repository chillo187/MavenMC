package net.mavenmc.modmenu.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.mavenmc.modmenu.catalog.DependencyInfo;
import net.mavenmc.modmenu.catalog.ModDetails;
import net.mavenmc.modmenu.catalog.ModInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractTextAreaWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Scrollable details of the selected mod, laid out like the details of the Mod Menu mod: description,
 * dependencies, "Links:" (blue, underlined, clickable), "License:" and "Credits:" (authors and contributors,
 * clickable with an envelope when they published an e-mail address). Drawn on the same faint list background as
 * the mod list, so the blurred world or panorama shows through.
 *
 * <p>Lines are laid out once per selection/width change; drawing and clicking only iterate them.
 */
final class DetailsPanel extends AbstractTextAreaWidget {
    private record Line(FormattedCharSequence text, int color, boolean shadow, int spaceBefore, int indent, String url) {
    }

    private static final int TEXT = 0xFFDDDDDD;
    private static final int HEADING = 0xFFFFFFFF;
    private static final int GREY = 0xFFAAAAAA;
    private static final int GREEN = 0xFF4ADE80;
    private static final int RED = 0xFFF87171;
    private static final int YELLOW = 0xFFFACC15;
    private static final int INDENT = 8;
    private static final int SECTION_SPACE = 8;

    private final Font font;
    private final Consumer<String> openLink;
    private final List<Line> lines = new ArrayList<>();
    private int innerHeight;

    DetailsPanel(Font font, int x, int y, int width, int height, Consumer<String> openLink) {
        super(x, y, width, height, Component.empty(), AbstractScrollArea.defaultSettings(font.lineHeight));
        this.font = font;
        this.openLink = openLink;
    }

    void show(ModInfo mod, ModDetails details) {
        this.lines.clear();
        if (mod != null) {
            if (!mod.description().isEmpty()) {
                add(Component.literal(mod.description()), TEXT, 0, 0, null);
            }
            if (details != null) {
                if (!details.dependencies().isEmpty()) {
                    heading("true_modmenu.details.dependencies");
                    for (DependencyInfo dependency : details.dependencies()) {
                        add(dependencyLine(dependency), colorOf(dependency), 1, INDENT, null);
                    }
                }
                List<Link> links = new ArrayList<>();
                if (details.source() != null) {
                    links.add(new Link(Component.translatable("true_modmenu.link.source").getString(), details.source()));
                }
                details.otherLinks().forEach((label, url) -> links.add(new Link(capitalize(label), url)));
                if (!links.isEmpty()) {
                    heading("true_modmenu.details.links");
                    for (Link link : links) {
                        String url = safe(link.url());
                        // Links Minecraft cannot open (e.g. irc:) are shown as plain text with their address.
                        add(url != null ? link(Component.literal(link.label()))
                                : Component.literal(link.label() + ": " + link.url()).withStyle(ChatFormatting.GRAY), TEXT, 1, INDENT, url);
                    }
                }
                if (!details.licenses().isEmpty()) {
                    heading("true_modmenu.details.license");
                    for (String license : details.licenses()) {
                        add(Component.literal(license), GREY, 1, INDENT, null);
                    }
                }
                if (!details.authors().isEmpty() || !details.contributors().isEmpty()) {
                    heading("true_modmenu.details.credits");
                    credits("true_modmenu.details.authors", details.authors());
                    credits("true_modmenu.details.contributors", details.contributors());
                }
            }
        }
        this.innerHeight = this.lines.stream().mapToInt(line -> line.spaceBefore() + this.font.lineHeight).sum();
        this.setScrollAmount(0);
    }

    private record Link(String label, String url) {
    }

    private void heading(String key) {
        add(Component.translatable(key), HEADING, this.lines.isEmpty() ? 0 : SECTION_SPACE, 0, null);
    }

    private void credits(String key, List<ModDetails.Credit> people) {
        if (people.isEmpty()) {
            return;
        }
        add(Component.translatable(key), GREY, 2, INDENT / 2, null);
        for (ModDetails.Credit person : people) {
            String url = safe(person.link());
            MutableComponent name = Component.empty().append(url == null
                    ? Component.literal(person.name()).withStyle(ChatFormatting.GRAY)
                    : link(Component.literal(person.name())));
            if (person.email() != null && url != null) {
                name.append(Component.literal(" ✉").withStyle(ChatFormatting.GRAY));
            }
            add(name, TEXT, 1, INDENT, url);
        }
    }

    private static MutableComponent link(MutableComponent text) {
        return text.withStyle(ChatFormatting.BLUE, ChatFormatting.UNDERLINE);
    }

    /** Only web and e-mail links are opened (after Minecraft's confirmation screen). */
    private static String safe(String url) {
        if (url == null) {
            return null;
        }
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("mailto:") ? url : null;
    }

    private static String capitalize(String label) {
        return label.isEmpty() ? label : Character.toUpperCase(label.charAt(0)) + label.substring(1);
    }

    private void add(Component text, int color, int spaceBefore, int indent, String url) {
        int width = this.getWidth() - this.totalInnerPadding() - indent;
        List<FormattedCharSequence> wrapped = this.font.split(text, Math.max(20, width));
        for (int i = 0; i < wrapped.size(); i++) {
            this.lines.add(new Line(wrapped.get(i), color, false, i == 0 ? spaceBefore : 0, indent, url));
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

    /** Line under the given screen position, if it is a link and the position is on its text. */
    private Line linkAt(double mouseX, double mouseY) {
        if (!this.isMouseOver(mouseX, mouseY)) {
            return null;
        }
        double y = this.getInnerTop() - this.scrollAmount();
        for (Line line : this.lines) {
            y += line.spaceBefore();
            if (mouseY >= y && mouseY < y + this.font.lineHeight) {
                int left = this.getInnerLeft() + line.indent();
                boolean onText = mouseX >= left && mouseX < left + this.font.width(line.text());
                return line.url() != null && onText ? line : null;
            }
            y += this.font.lineHeight;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // 26.3 uses SDL button numbers: compare with the constant, never with 0.
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            Line link = linkAt(event.x(), event.y());
            if (link != null) {
                this.openLink.accept(link.url());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected int getInnerHeight() {
        return this.innerHeight;
    }

    /** Vanilla's list background outside a world (private in AbstractSelectionList, same texture). */
    private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");

    private static boolean inWorld() {
        return Minecraft.getInstance().level != null;
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics) {
        // The same faint, translucent list background as the mod list on the left (vanilla menu lists, like the
        // details of the Mod Menu mod) instead of the text area's black box.
        Screen.extractMenuBackgroundTexture(graphics, inWorld() ? AbstractSelectionList.INWORLD_MENU_LIST_BACKGROUND : MENU_LIST_BACKGROUND,
                this.getX(), this.getY(), 0.0F, (float) this.scrollAmount(), this.getWidth(), this.getHeight());
    }

    @Override
    protected void extractBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        // Vanilla list separators above and below instead of a frame.
        Identifier header = inWorld() ? Screen.INWORLD_HEADER_SEPARATOR : Screen.HEADER_SEPARATOR;
        Identifier footer = inWorld() ? Screen.INWORLD_FOOTER_SEPARATOR : Screen.FOOTER_SEPARATOR;
        graphics.blit(RenderPipelines.GUI_TEXTURED, header, x, y - 2, 0.0F, 0.0F, width, 2, 32, 2);
        graphics.blit(RenderPipelines.GUI_TEXTURED, footer, x, y + height, 0.0F, 0.0F, width, 2, 32, 2);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = this.getInnerLeft();
        int y = this.getInnerTop();
        for (Line line : this.lines) {
            y += line.spaceBefore();
            graphics.text(this.font, line.text(), x + line.indent(), y, line.color(), line.shadow());
            y += this.font.lineHeight;
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
