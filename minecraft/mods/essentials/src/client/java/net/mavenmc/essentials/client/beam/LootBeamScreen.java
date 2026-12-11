package net.mavenmc.essentials.client.beam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamColorSource;
import net.mavenmc.essentials.config.BeamItems;
import net.mavenmc.essentials.config.BeamMode;
import net.mavenmc.essentials.config.BeamSettings;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Loot beam settings (package G3), opened from True Essentials in True ModMenu: a light panel in vanilla container
 * style with a live preview of the beams. Tab "Beam": look and behaviour, tier colours. Tab "Items": which item gets
 * which tier, its own colour or a colour of your own (as the item list of Loot Beams by Vitral). Every click is saved
 * at once.
 */
public final class LootBeamScreen extends Screen {
    private enum Tab {
        BEAM,
        ITEMS
    }

    private static final int PANEL_WIDTH = 320;
    private static final int PANEL_HEIGHT = 272;
    private static final int TAB_HEIGHT = 20;
    private static final int PAD = 7;
    private static final int PREVIEW_HEIGHT = 76;
    private static final int ROW = 22;
    private static final int ITEMS_PER_PAGE = 7;
    /** Pixels per block of beam height in the preview. */
    private static final int PREVIEW_BLOCK = 16;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int INSET = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;
    private static final int ON = 0xFF55FF55;
    private static final int OFF = 0xFFB0B0B0;
    private static final String[] TIERS = {"useful", "rare", "epic", "legendary"};
    /** Choices of an item in the item list, in click order. */
    private static final String[] CHOICES = {"useful", "rare", "epic", "legendary", "item", "custom"};

    private static Tab tab = Tab.BEAM;
    private static int page;

    private final Screen parent;
    private final List<ValueRow> rows = new ArrayList<>();
    private final List<ItemRow> itemRows = new ArrayList<>();
    private int left;
    private int top;
    private int previewTop;
    private int inner;

    public LootBeamScreen(Screen parent) {
        super(Component.translatable("true_essentials.beams.title"));
        this.parent = parent;
    }

    /** The screen on the item list (client game test). */
    public static LootBeamScreen items(Screen parent) {
        tab = Tab.ITEMS;
        page = 0;
        return new LootBeamScreen(parent);
    }

    private static EssentialsConfig config() {
        return TrueEssentialsClient.CONFIG.get();
    }

    private static void saveBeams(UnaryOperator<BeamSettings> change) {
        TrueEssentialsClient.CONFIG.save(config().with(change.apply(config().beams())));
    }

    private static void saveItems(UnaryOperator<BeamItems> change) {
        TrueEssentialsClient.CONFIG.save(config().with(change.apply(config().beamItems())));
    }

    private static Component text(String key) {
        return Component.translatable("true_essentials.beams." + key);
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        this.rows.clear();
        this.itemRows.clear();
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(TAB_HEIGHT + 2, (this.height - PANEL_HEIGHT + TAB_HEIGHT) / 2);
        this.inner = PANEL_WIDTH - 2 * PAD;
        this.previewTop = this.top + PAD;
        int tabWidth = (PANEL_WIDTH - 2) / 2;
        for (Tab t : Tab.values()) {
            Component label = text("tab_" + t.name().toLowerCase(Locale.ROOT)).copy().withColor(t == tab ? 0xFFFFFF55 : 0xFFE0E0E0);
            this.addRenderableWidget(Button.builder(label, button -> {
                tab = t;
                this.rebuildWidgets();
            }).bounds(this.left + t.ordinal() * (tabWidth + 2), this.top - TAB_HEIGHT, tabWidth, TAB_HEIGHT).build());
        }
        BeamSettings beams = config().beams();
        int x = this.left + PAD + this.inner;
        this.addRenderableWidget(Button.builder(text("reset"), button -> reset()).bounds(x - 44, this.previewTop + 2, 42, 16).build());
        this.addRenderableWidget(toggle(text("enabled"), beams.enabled(), b -> b.withEnabled(!b.enabled()), x - 44 - 32,
                this.previewTop + 2, 30, 16));
        int y = this.previewTop + PREVIEW_HEIGHT + 6;
        if (tab == Tab.BEAM) {
            initBeam(beams, y);
        } else {
            initItems(y);
        }
        int bottom = this.top + PANEL_HEIGHT - PAD - 20;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.left + PAD + this.inner / 4, bottom, this.inner / 2, 20).build());
    }

    private int column(int index) {
        return this.left + PAD + index * (this.inner / 2 + 5);
    }

    private void initBeam(BeamSettings b, int y) {
        valueRow(column(0), y, "mode", text("mode." + b.mode().name().toLowerCase(Locale.ROOT)).getString(),
                s -> s.withMode(next(s.mode(), -1)), s -> s.withMode(next(s.mode(), 1)));
        valueRow(column(1), y, "color_source", text("color_source." + b.colorSource().name().toLowerCase(Locale.ROOT)).getString(),
                s -> s.withColorSource(next(s.colorSource(), -1)), s -> s.withColorSource(next(s.colorSource(), 1)));
        y += ROW;
        valueRow(column(0), y, "range", String.valueOf(b.range()),
                s -> s.withRange(Math.max(BeamSettings.MIN_RANGE, s.range() - 8)), s -> s.withRange(Math.min(BeamSettings.MAX_RANGE, s.range() + 8)));
        valueRow(column(1), y, "height", String.valueOf(b.height()),
                s -> s.withHeight(Math.max(1, s.height() - 1)), s -> s.withHeight(Math.min(BeamSettings.MAX_HEIGHT, s.height() + 1)));
        y += ROW;
        valueRow(column(0), y, "width", percent(b.width()),
                s -> s.withWidth(Math.max(BeamSettings.MIN_WIDTH, s.width() - 10)), s -> s.withWidth(Math.min(BeamSettings.MAX_WIDTH, s.width() + 10)));
        valueRow(column(1), y, "ground_glow", percent(b.groundGlow()),
                s -> s.withGroundGlow(Math.max(0, s.groundGlow() - 25)), s -> s.withGroundGlow(Math.min(BeamSettings.MAX_SCALE, s.groundGlow() + 25)));
        y += ROW;
        valueRow(column(0), y, "motes", percent(b.motes()),
                s -> s.withMotes(Math.max(0, s.motes() - 25)), s -> s.withMotes(Math.min(BeamSettings.MAX_SCALE, s.motes() + 25)));
        y += ROW;
        int third = (this.inner - 4) / 3;
        toggleCell(0, y, third, "glow_pulse", b.glowPulse(), s -> s.withGlowPulse(!s.glowPulse()));
        toggleCell(1, y, third, "fade_near", b.fadeNear(), s -> s.withFadeNear(!s.fadeNear()));
        toggleCell(2, y, third, "ground_only", b.groundOnly(), s -> s.withGroundOnly(!s.groundOnly()));
        y += ROW;
        toggleCell(0, y, third, "shorter_common", b.shorterCommon(), s -> s.withShorterCommon(!s.shorterCommon()));
        toggleCell(1, y, third, "name_on_look", b.nameOnLook(), s -> s.withNameOnLook(!s.nameOnLook()));
        toggleCell(2, y, third, "drop_sound", b.dropSound(), s -> s.withDropSound(!s.dropSound()));
        y += ROW + 10;
        BeamItems items = config().beamItems();
        int quarter = (this.inner - 6) / 4;
        String[] values = {items.usefulColor(), items.rareColor(), items.epicColor(), items.legendaryColor()};
        for (int i = 0; i < TIERS.length; i++) {
            String tier = TIERS[i];
            colorBox(this.left + PAD + i * (quarter + 2) + 10, y, quarter - 10, values[i],
                    value -> TrueEssentialsClient.CONFIG.save(config().with(withColor(config().beamItems(), tier, value))));
        }
    }

    private static BeamItems withColor(BeamItems items, String tier, String value) {
        return switch (tier) {
            case "useful" -> items.withUsefulColor(value);
            case "rare" -> items.withRareColor(value);
            case "epic" -> items.withEpicColor(value);
            default -> items.withLegendaryColor(value);
        };
    }

    private void initItems(int y) {
        Map<String, String> items = config().beamItems().items();
        List<String> ids = new ArrayList<>(items.keySet());
        ids.sort(null);
        int pages = Math.max(1, (ids.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        page = Math.min(page, pages - 1);
        this.addRenderableWidget(Button.builder(text("add_hand"), button -> addHand())
                .tooltip(Tooltip.create(text("add_hand.tooltip"))).bounds(this.left + PAD, y, this.inner, 18).build());
        y += 22;
        for (int i = page * ITEMS_PER_PAGE; i < Math.min(ids.size(), (page + 1) * ITEMS_PER_PAGE); i++) {
            String id = ids.get(i);
            String value = items.get(id);
            String choice = value.startsWith("#") ? "custom" : value.toLowerCase(Locale.ROOT);
            int x = this.left + PAD + this.inner;
            this.addRenderableWidget(Button.builder(Component.literal("X"), button -> {
                Map<String, String> changed = new LinkedHashMap<>(config().beamItems().items());
                changed.remove(id);
                saveItems(b -> b.withItems(Map.copyOf(changed)));
                this.rebuildWidgets();
            }).tooltip(Tooltip.create(text("remove"))).bounds(x - 18, y, 18, 18).build());
            int choiceX = x - 18 - 2 - 78;
            if ("custom".equals(choice)) {
                choiceX -= 62;
                colorBox(x - 18 - 2 - 60, y, 58, value, text -> setItem(id, text));
            }
            this.addRenderableWidget(Button.builder(text("choice." + choice), button -> {
                setItem(id, nextChoice(choice));
                this.rebuildWidgets();
            }).tooltip(Tooltip.create(text("choice.tooltip"))).bounds(choiceX, y, 78, 18).build());
            this.itemRows.add(new ItemRow(id, this.left + PAD, y));
            y += 20;
        }
        int pagerY = this.top + PANEL_HEIGHT - PAD - 20 - 22;
        if (pages > 1) {
            this.addRenderableWidget(Button.builder(Component.literal("<"), button -> {
                page = Math.floorMod(page - 1, pages);
                this.rebuildWidgets();
            }).bounds(this.left + PAD, pagerY, 20, 18).build());
            this.addRenderableWidget(Button.builder(Component.literal(">"), button -> {
                page = Math.floorMod(page + 1, pages);
                this.rebuildWidgets();
            }).bounds(this.left + PAD + 64, pagerY, 20, 18).build());
            this.rows.add(new ValueRow(this.left + PAD + 22, pagerY - 1, "", (page + 1) + " / " + pages, this.left + PAD + 22, 40));
        }
    }

    private static String nextChoice(String choice) {
        int index = 0;
        for (int i = 0; i < CHOICES.length; i++) {
            if (CHOICES[i].equals(choice)) {
                index = i;
            }
        }
        String next = CHOICES[(index + 1) % CHOICES.length];
        return "custom".equals(next) ? "#FFFFFF" : next;
    }

    private static void setItem(String id, String value) {
        if (value.startsWith("#") && Beams.parseColor(value, -1) < 0) {
            return;
        }
        Map<String, String> changed = new LinkedHashMap<>(config().beamItems().items());
        changed.put(id, value);
        saveItems(b -> b.withItems(Map.copyOf(changed)));
    }

    private void addHand() {
        if (this.minecraft.player == null) {
            return;
        }
        ItemStack held = this.minecraft.player.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        setItem(id, "item");
        List<String> ids = new ArrayList<>(config().beamItems().items().keySet());
        ids.sort(null);
        page = Math.max(0, ids.indexOf(id)) / ITEMS_PER_PAGE;
        this.rebuildWidgets();
    }

    // ---------------------------------------------------------------- widgets

    private record ValueRow(int x, int y, String key, String value, int valueX, int valueWidth) {
    }

    private record ItemRow(String id, int x, int y) {
    }

    private static String percent(int value) {
        return value == 0 ? Component.translatable("options.off").getString() : value + "%";
    }

    private static <E extends Enum<E>> E next(E value, int step) {
        E[] all = value.getDeclaringClass().getEnumConstants();
        return all[Math.floorMod(value.ordinal() + step, all.length)];
    }

    private void valueRow(int x, int y, String key, String value, UnaryOperator<BeamSettings> minus, UnaryOperator<BeamSettings> plus) {
        int half = this.inner / 2 - 5;
        this.addRenderableWidget(Button.builder(Component.literal("<"), button -> update(minus)).bounds(x + half - 92, y, 16, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), button -> update(plus)).bounds(x + half - 16, y, 16, 20).build());
        this.rows.add(new ValueRow(x, y, key, value, x + half - 75, 58));
    }

    private void toggleCell(int index, int y, int width, String key, boolean on, UnaryOperator<BeamSettings> flip) {
        Button button = toggle(text(key), on, flip, this.left + PAD + index * (width + 2), y, width, 20);
        button.setTooltip(Tooltip.create(text(key + ".tooltip")));
        this.addRenderableWidget(button);
    }

    private Button toggle(Component label, boolean on, UnaryOperator<BeamSettings> flip, int x, int y, int width, int height) {
        return Button.builder(label.copy().withColor(on ? ON : OFF), button -> update(flip)).bounds(x, y, width, height).build();
    }

    /** Text field for a #RRGGBB colour; a valid colour is saved at once (the field keeps its focus). */
    private void colorBox(int x, int y, int width, String value, java.util.function.Consumer<String> save) {
        EditBox box = new EditBox(this.font, x + 1, y, width - 2, 18, text("color"));
        box.setMaxLength(7);
        box.setValue(value);
        box.setResponder(entered -> {
            if (entered.startsWith("#") && Beams.parseColor(entered, -1) >= 0) {
                save.accept(entered.toUpperCase(Locale.ROOT));
            }
        });
        this.addRenderableWidget(box);
    }

    private void update(UnaryOperator<BeamSettings> change) {
        saveBeams(change);
        this.rebuildWidgets();
    }

    private void reset() {
        EssentialsConfig defaults = EssentialsConfig.DEFAULTS;
        TrueEssentialsClient.CONFIG.save(tab == Tab.BEAM
                ? config().with(defaults.beams()).with(config().beamItems().withUsefulColor(defaults.beamItems().usefulColor())
                        .withRareColor(defaults.beamItems().rareColor()).withEpicColor(defaults.beamItems().epicColor())
                        .withLegendaryColor(defaults.beamItems().legendaryColor()))
                : config().with(config().beamItems().withItems(defaults.beamItems().items())));
        this.rebuildWidgets();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    // ---------------------------------------------------------------- drawing

    private static void raised(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0 + 1, y0, x1 - 1, y1, OUTLINE);
        g.fill(x0, y0 + 1, x1, y1 - 1, OUTLINE);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, PANEL);
        g.fill(x0 + 1, y0 + 1, x1 - 3, y0 + 3, LIGHT);
        g.fill(x0 + 1, y0 + 1, x0 + 3, y1 - 3, LIGHT);
        g.fill(x0 + 3, y1 - 3, x1 - 1, y1 - 1, SHADE);
        g.fill(x1 - 3, y0 + 3, x1 - 1, y1 - 1, SHADE);
    }

    private static void sunken(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int fill) {
        g.fill(x0, y0, x1, y1, SHADE);
        g.fill(x0 + 1, y0 + 1, x1, y1, LIGHT);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        raised(graphics, this.left, this.top, this.left + PANEL_WIDTH, this.top + PANEL_HEIGHT);
        int px = this.left + PAD;
        sunken(graphics, px, this.previewTop, px + this.inner, this.previewTop + PREVIEW_HEIGHT, 0xFF10141C);
        graphics.enableScissor(px + 1, this.previewTop + 1, px + this.inner - 1, this.previewTop + PREVIEW_HEIGHT - 1);
        preview(graphics, delta);
        graphics.disableScissor();
        for (ValueRow row : this.rows) {
            if (!row.key().isEmpty()) {
                graphics.text(this.font, text("row." + row.key()), row.x(), row.y() + 6, TEXT, false);
            }
            sunken(graphics, row.valueX(), row.y() + 1, row.valueX() + row.valueWidth(), row.y() + 19, INSET);
            String value = this.font.plainSubstrByWidth(row.value(), row.valueWidth() - 4);
            graphics.text(this.font, value, row.valueX() + (row.valueWidth() - this.font.width(value)) / 2, row.y() + 6, 0xFFFFFFFF, true);
        }
        if (tab == Tab.BEAM) {
            int y = this.previewTop + PREVIEW_HEIGHT + 6 + 6 * ROW;
            graphics.text(this.font, text("section.tiers"), px, y, TEXT, false);
            BeamTable table = BeamTable.of(config().beamItems());
            int quarter = (this.inner - 6) / 4;
            for (int i = 0; i < TIERS.length; i++) {
                int x = px + i * (quarter + 2);
                graphics.fill(x, y + 11, x + 8, y + 27, Beams.opaque(table.tierColors()[i + 1]));
                graphics.text(this.font, text("choice." + TIERS[i]), x + 11, y + 1, TEXT, false);
            }
        } else {
            for (ItemRow row : this.itemRows) {
                Identifier id = Identifier.tryParse(row.id());
                ItemStack stack = id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(id));
                graphics.item(stack, row.x(), row.y() + 1);
                graphics.text(this.font, this.font.plainSubstrByWidth(row.id().replace("minecraft:", ""), 120), row.x() + 20, row.y() + 5,
                        TEXT, false);
            }
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** Live preview: night sky, ground, one beam per tier (and a white one for "every item") as in the world. */
    private void preview(GuiGraphicsExtractor graphics, float delta) {
        int px = this.left + PAD + 1;
        int width = this.inner - 2;
        int ground = this.previewTop + PREVIEW_HEIGHT - 14;
        graphics.fillGradient(px, this.previewTop + 1, px + width, ground, 0xFF0B1020, 0xFF1C2A3A);
        graphics.fill(px, ground, px + width, this.previewTop + PREVIEW_HEIGHT - 1, 0xFF22361F);
        BeamSettings settings = config().beams();
        if (!settings.enabled()) {
            graphics.centeredText(this.font, text("preview_off"), px + width / 2, this.previewTop + PREVIEW_HEIGHT / 2 - 4, 0xFFB0B0B0);
            return;
        }
        BeamTable table = BeamTable.of(config().beamItems());
        boolean all = settings.mode() == BeamMode.ALL;
        int beams = all ? 5 : 4;
        float time = (System.currentTimeMillis() % 120_000L) / 50.0F;
        float pulse = settings.glowPulse() ? 0.5F + 0.5F * (float) Math.sin(time * 0.08F) : 0.5F;
        for (int i = 0; i < beams; i++) {
            int tier = all ? (i == 0 ? 0 : i) : i + 1;
            int rgb = table.tierColors()[tier];
            int cx = px + width * (2 * i + 1) / (2 * beams);
            float length = settings.shorterCommon() && tier == 0 ? 0.65F : 1.0F;
            int height = Math.min(ground - this.previewTop - 2, Math.round(settings.height() * PREVIEW_BLOCK * length));
            int beamWidth = Math.max(2, Math.round(10 * settings.width() / 100.0F));
            float glow = settings.groundGlow() / 100.0F;
            if (glow > 0) {
                int r = Math.round((0.42F + 0.05F * pulse) * glow * 2 * PREVIEW_BLOCK);
                int alpha = (int) (95 + 60 * pulse);
                graphics.blit(RenderPipelines.GUI_TEXTURED, SoftBeam.HALO, cx - r, ground - r / 4, 0, 0, 2 * r, Math.max(2, r / 2), 32, 32,
                        32, 32, alpha << 24 | rgb);
            }
            int v = Math.floorMod(Math.round(time * 0.02F * 64), 64);
            graphics.blit(RenderPipelines.GUI_TEXTURED, SoftBeam.BEAM, cx - beamWidth / 2, ground - height, 0, v, beamWidth, height, 32,
                    64, 32, 64, 150 << 24 | rgb);
            int core = Math.max(1, beamWidth / 3);
            graphics.blit(RenderPipelines.GUI_TEXTURED, SoftBeam.BEAM, cx - core / 2, ground - height * 3 / 4, 0, v, core, height * 3 / 4,
                    32, 64, 32, 64, 210 << 24 | rgb);
            graphics.fill(cx - 2, ground - 3, cx + 2, ground + 1, 0xFF000000 | rgb);
            if (settings.colorSource() == BeamColorSource.ITEM && i == 0) {
                graphics.text(this.font, text("preview_item_colour"), px + 3, this.previewTop + 3, 0xFFB0B0B0, false);
            }
        }
    }
}
