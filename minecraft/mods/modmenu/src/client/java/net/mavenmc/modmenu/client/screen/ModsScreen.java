package net.mavenmc.modmenu.client.screen;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.core.settings.TrueConfigs;
import net.mavenmc.modmenu.client.TrueModMenuClient;
import net.mavenmc.modmenu.client.settings.SettingsScreens;
import net.mavenmc.modmenu.catalog.ModCatalog;
import net.mavenmc.modmenu.catalog.ModDetails;
import net.mavenmc.modmenu.catalog.ModInfo;
import net.mavenmc.modmenu.catalog.ModQuery;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The mods screen: search and filters on top, mod list on the left, details of the selected mod on the right.
 * The mod catalog is read once per opening; icons are loaded lazily and freed on close.
 */
public final class ModsScreen extends Screen {
    private static final int MARGIN = 8;
    private final Screen parent;
    private final ModIconCache icons = new ModIconCache();
    private List<ModInfo> catalog;
    private ModQuery query = TrueModMenuClient.config().initialQuery();
    private ModInfo selected;
    private ModDetails selectedDetails;
    private DetailsPanel details;
    /** Height of the header (icon, name, version, authors) above the link buttons, like in the Mod Menu mod. */
    private static final int HEADER_HEIGHT = 36;
    private static final int ICON_SIZE = 32;
    private Button websiteButton;
    private Button issuesButton;
    private Button settingsButton;
    private Set<String> restartPending = Set.of();
    private int detailsX;
    private int detailsWidth;
    private int contentTop;
    private ModListWidget list;

    public ModsScreen(Screen parent) {
        super(Component.translatable("true_modmenu.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (this.catalog == null) {
            this.catalog = ModCatalog.load();
        }
        this.restartPending = TrueConfigs.all().stream()
                .filter(ManagedConfig::restartRequired)
                .map(ManagedConfig::modId)
                .collect(Collectors.toUnmodifiableSet());
        int listWidth = Math.clamp(this.width * TrueModMenuClient.config().listWidthPercent() / 100, 180, 360);
        int controlsTop = 24;
        this.contentTop = controlsTop + 48;
        this.detailsX = MARGIN + listWidth + MARGIN;
        this.detailsWidth = this.width - this.detailsX - MARGIN;

        EditBox search = new EditBox(this.font, MARGIN, controlsTop, listWidth, 20, Component.translatable("true_modmenu.search"));
        search.setHint(Component.translatable("true_modmenu.search.hint"));
        search.setValue(this.query.text());
        search.setResponder(text -> {
            this.query = this.query.withText(text);
            this.refresh();
        });
        this.addRenderableWidget(search);

        int third = (listWidth - 8) / 3;
        this.addRenderableWidget(CycleButton.builder(
                        (ModQuery.Scope scope) -> Component.translatable("true_modmenu.scope." + scope.name().toLowerCase(Locale.ROOT)),
                        this.query.scope())
                .withValues(ModQuery.Scope.values())
                .displayOnlyValue()
                .create(MARGIN, controlsTop + 24, third, 20, Component.translatable("true_modmenu.scope"),
                        (button, scope) -> {
                            this.query = this.query.withScope(scope);
                            this.refresh();
                        }));
        this.addRenderableWidget(CycleButton.builder(
                        (ModQuery.Sort sort) -> Component.translatable("true_modmenu.sort." + sort.name().toLowerCase(Locale.ROOT)),
                        this.query.sort())
                .withValues(ModQuery.Sort.values())
                .displayOnlyValue()
                .create(MARGIN + third + 4, controlsTop + 24, third, 20, Component.translatable("true_modmenu.sort"),
                        (button, sort) -> {
                            this.query = this.query.withSort(sort);
                            this.refresh();
                        }));
        this.addRenderableWidget(CycleButton.booleanBuilder(
                        Component.translatable("true_modmenu.libraries.shown"),
                        Component.translatable("true_modmenu.libraries.hidden"),
                        this.query.showLibraries())
                .displayOnlyValue()
                .create(MARGIN + 2 * (third + 4), controlsTop + 24, listWidth - 2 * (third + 4), 20,
                        Component.translatable("true_modmenu.libraries"),
                        (button, show) -> {
                            this.query = this.query.withShowLibraries(show);
                            this.refresh();
                        }));

        int listHeight = this.height - this.contentTop - 36;
        this.list = new ModListWidget(this.minecraft, MARGIN, this.contentTop, listWidth, listHeight, this.icons,
                this.restartPending, this::select);
        this.addRenderableWidget(this.list);

        this.details = null;
        if (this.detailsWidth >= 100) {
            // Layout of the Mod Menu mod: header, then "Website" and "Issues", then the scrolling details.
            int linkY = this.contentTop + HEADER_HEIGHT + 4;
            int linkWidth = (this.detailsWidth - 4) / 2;
            this.websiteButton = this.addRenderableWidget(linkButton("website", this.detailsX, linkY, linkWidth, () -> this.selectedDetails.website()));
            this.issuesButton = this.addRenderableWidget(linkButton("issues", this.detailsX + linkWidth + 4, linkY,
                    this.detailsWidth - linkWidth - 4, () -> this.selectedDetails.issues()));
            int panelTop = linkY + 24;
            this.details = this.addRenderableWidget(new DetailsPanel(this.font, this.detailsX, panelTop, this.detailsWidth,
                    this.contentTop + listHeight - panelTop, this::openLink));
        }

        this.settingsButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("true_modmenu.settings.open"), button -> this.openSettings())
                .bounds(this.width / 2 - 154, this.height - 28, 150, 20)
                .build());
        this.settingsButton.active = false;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 + 4, this.height - 28, 150, 20)
                .build());
        this.refresh();
    }

    private Button linkButton(String key, int x, int y, int width, java.util.function.Supplier<String> url) {
        Button button = Button.builder(Component.translatable("true_modmenu.link." + key), b -> openLink(url.get()))
                .bounds(x, y, width, 20)
                .build();
        button.active = false;
        return button;
    }

    private void openLink(String url) {
        if (url == null) {
            return;
        }
        try {
            ConfirmLinkScreen.confirmLinkNow(this, URI.create(url));
        } catch (IllegalArgumentException e) {
            TrueModMenuClient.LOGGER.warn("Invalid link: {}", url);
        }
    }

    /** Selects the mod with the given id if it is in the current list (used by client game tests). */
    public void selectMod(String modId) {
        this.list.children().stream()
                .filter(entry -> entry.mod().id().equals(modId))
                .findFirst()
                .ifPresent(this.list::setSelected);
    }

    private void openSettings() {
        if (this.selected == null) {
            return;
        }
        SettingsScreens.find(this.selected.id()).ifPresent(factory -> {
            Screen screen = factory.apply(this);
            if (screen != null) {
                this.minecraft.gui.setScreen(screen);
            } else {
                this.settingsButton.active = false;
            }
        });
    }

    private void select(ModInfo mod) {
        this.selected = mod;
        this.selectedDetails = mod == null ? null : ModDetails.load(mod.id()).orElse(null);
        if (this.settingsButton != null) {
            boolean available = mod != null && SettingsScreens.has(mod.id());
            this.settingsButton.active = available;
            this.settingsButton.setTooltip(available ? null
                    : Tooltip.create(Component.translatable("true_modmenu.settings.unavailable")));
        }
        if (this.details != null) {
            this.details.show(mod, this.selectedDetails);
            updateLinkButton(this.websiteButton, this.selectedDetails == null ? null : this.selectedDetails.website());
            updateLinkButton(this.issuesButton, this.selectedDetails == null ? null : this.selectedDetails.issues());
        }
    }

    private static void updateLinkButton(Button button, String url) {
        button.active = url != null;
        button.setTooltip(url == null ? null : Tooltip.create(Component.literal(url)));
    }

    private void refresh() {
        if (this.list != null) {
            this.list.show(this.query.apply(this.catalog), this.selected == null ? null : this.selected.id());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
        if (!this.restartPending.isEmpty()) {
            graphics.text(this.font, Component.translatable("true_modmenu.restart_required"), MARGIN, 8, 0xFFFFD166, true);
        }
        String count = Component.translatable("true_modmenu.screen.count", this.list.children().size(), this.catalog.size()).getString();
        graphics.text(this.font, count, this.detailsX, 30, 0xFF9AA1AE, false);
        if (this.details != null && this.selected != null) {
            extractHeader(graphics);
        }
    }

    /** Icon, name, version and authors of the selected mod above the link buttons. */
    private void extractHeader(GuiGraphicsExtractor graphics) {
        int x = this.detailsX;
        int y = this.contentTop;
        var icon = this.icons.get(this.selected);
        if (icon.isPresent()) {
            ModIconCache.Icon i = icon.get();
            graphics.blit(RenderPipelines.GUI_TEXTURED, i.texture(), x, y, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE,
                    i.width(), i.height(), i.width(), i.height());
        } else {
            graphics.fill(x, y, x + ICON_SIZE, y + ICON_SIZE, 0xFF2A2E37);
            graphics.centeredText(this.font, this.selected.name().substring(0, 1).toUpperCase(Locale.ROOT),
                    x + ICON_SIZE / 2, y + (ICON_SIZE - this.font.lineHeight) / 2 + 1, 0xFFCCCCCC);
        }
        int textX = x + ICON_SIZE + 6;
        int textWidth = this.detailsX + this.detailsWidth - textX;
        graphics.text(this.font, this.font.plainSubstrByWidth(this.selected.name(), textWidth), textX, y + 1, 0xFFFFFFFF, true);
        graphics.text(this.font, this.font.plainSubstrByWidth("v" + this.selected.version() + "  ·  " + this.selected.id(), textWidth),
                textX, y + 12, 0xFFAAAAAA, false);
        if (!this.selected.authors().isEmpty()) {
            String by = Component.translatable("true_modmenu.details.by", String.join(", ", this.selected.authors())).getString();
            graphics.text(this.font, this.font.plainSubstrByWidth(by, textWidth), textX, y + 23, 0xFFAAAAAA, false);
        }
    }

    @Override
    public void removed() {
        this.icons.close();
        super.removed();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
