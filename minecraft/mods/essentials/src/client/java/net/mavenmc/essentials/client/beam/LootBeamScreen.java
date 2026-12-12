package net.mavenmc.essentials.client.beam;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamColorSource;
import net.mavenmc.essentials.config.BeamItems;
import net.mavenmc.essentials.config.BeamMode;
import net.mavenmc.essentials.config.BeamSettings;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

/**
 * Loot beam settings (package G3), opened from True Essentials in True ModMenu: a light panel in vanilla container
 * style. Tab "Beam": compact controls on the left, a tall live preview of one beam on the right, drawn like in the world
 * (crossed soft planes fading to the top, core, ground glow, rising motes, the item at true scale). Tab "Items": which
 * item gets which tier, its own colour or a colour of your own. Sliders are saved when released, everything else at once.
 */
public final class LootBeamScreen extends Screen {
    private enum Tab {
        BEAM,
        ITEMS
    }

    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 208;
    private static final int TAB_HEIGHT = 20;
    private static final int PAD = 7;
    private static final int PREVIEW_WIDTH = 96;
    private static final int GAP = 6;
    private static final int ROW = 18;
    private static final int ITEMS_PER_PAGE = 7;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int INSET = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;
    private static final int ON = 0xFF55FF55;
    private static final int OFF = 0xFFB0B0B0;
    private static final String[] TIERS = {"useful", "rare", "epic", "legendary"};
    private static final String[] CHOICES = {"useful", "rare", "epic", "legendary", "item", "custom"};
    /** Item shown in the preview per tier (0 = white beam of "every item"). */
    private static final ItemStack[] SAMPLES = {new ItemStack(Items.COBBLESTONE), new ItemStack(Items.GOLD_INGOT),
        new ItemStack(Items.DIAMOND), new ItemStack(Items.NETHERITE_INGOT), new ItemStack(Items.NETHER_STAR)};

    private static Tab tab = Tab.BEAM;
    private static int page;
    private static int previewTier = 2;

    private final Screen parent;
    private final List<ValueRow> rows = new ArrayList<>();
    private final List<ItemRow> itemRows = new ArrayList<>();
    private final List<Mote> motes = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    /** Beam settings being edited; slider moves are saved when the mouse is released. */
    private BeamSettings draft;
    private boolean dirty;
    private int left;
    private int top;
    private int area;
    private int ticks;

    public LootBeamScreen(Screen parent) {
        super(Component.translatable("true_essentials.beams.title"));
        this.parent = parent;
        this.draft = config().beams();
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

    private static void saveItems(UnaryOperator<BeamItems> change) {
        TrueEssentialsClient.CONFIG.save(config().with(change.apply(config().beamItems())));
    }

    private static Component text(String key) {
        return Component.translatable("true_essentials.beams." + key);
    }

    private void flush() {
        if (this.dirty) {
            this.dirty = false;
            TrueEssentialsClient.CONFIG.save(config().with(this.draft));
        }
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        this.rows.clear();
        this.itemRows.clear();
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(TAB_HEIGHT + 2, (this.height - PANEL_HEIGHT + TAB_HEIGHT) / 2);
        this.area = tab == Tab.BEAM ? PANEL_WIDTH - 2 * PAD - PREVIEW_WIDTH - GAP : PANEL_WIDTH - 2 * PAD;
        int tabWidth = (PANEL_WIDTH - 2) / 2;
        for (Tab t : Tab.values()) {
            Component label = text("tab_" + t.name().toLowerCase(Locale.ROOT)).copy().withColor(t == tab ? 0xFFFFFF55 : 0xFFE0E0E0);
            this.addRenderableWidget(Button.builder(label, button -> {
                tab = t;
                this.rebuildWidgets();
            }).bounds(this.left + t.ordinal() * (tabWidth + 2), this.top - TAB_HEIGHT, tabWidth, TAB_HEIGHT).build());
        }
        int x = this.left + PAD;
        int right = x + this.area;
        int y = this.top + PAD;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(right - 44, y, 44, 14).build());
        this.addRenderableWidget(Button.builder(text("reset"), button -> reset()).bounds(right - 90, y, 44, 14).build());
        this.addRenderableWidget(toggle(text("enabled"), this.draft.enabled(), b -> b.withEnabled(!b.enabled()), right - 122, y, 30, 14));
        y += 18;
        if (tab == Tab.BEAM) {
            initBeam(x, y);
        } else {
            initItems(x, y);
        }
    }

    private void initBeam(int x, int y) {
        BeamSettings b = this.draft;
        if (previewTier == 0 && b.mode() != BeamMode.ALL) {
            previewTier = 2;
        }
        int cell = (this.area - 4) / 2;
        int x2 = x + cell + 4;
        cycle(x, y, cell, Component.translatable("true_essentials.beams.mode_button",
                text("mode." + b.mode().name().toLowerCase(Locale.ROOT))), "mode.tooltip", s -> s.withMode(next(s.mode())));
        cycle(x2, y, cell, Component.translatable("true_essentials.beams.color_button",
                text("color_source." + b.colorSource().name().toLowerCase(Locale.ROOT))), "color_source.tooltip",
                s -> s.withColorSource(next(s.colorSource())));
        y += ROW;
        valueRow(x, y, cell, "range", String.valueOf(b.range()),
                s -> s.withRange(Math.max(BeamSettings.MIN_RANGE, s.range() - 8)), s -> s.withRange(Math.min(BeamSettings.MAX_RANGE, s.range() + 8)));
        valueRow(x2, y, cell, "height", String.valueOf(b.height()),
                s -> s.withHeight(Math.max(1, s.height() - 1)), s -> s.withHeight(Math.min(BeamSettings.MAX_HEIGHT, s.height() + 1)));
        y += ROW;
        slider(x, y, cell, "width", BeamSettings.MIN_WIDTH, BeamSettings.MAX_WIDTH, BeamSettings::width, (s, v) -> s.withWidth(v));
        slider(x2, y, cell, "ground_glow", 0, BeamSettings.MAX_SCALE, BeamSettings::groundGlow, (s, v) -> s.withGroundGlow(v));
        y += ROW;
        slider(x, y, cell, "motes", 0, BeamSettings.MAX_SCALE, BeamSettings::motes, (s, v) -> s.withMotes(v));
        toggleCell(x2, y, cell, "show_beam", b.showBeam(), s -> s.withShowBeam(!s.showBeam()));
        y += ROW;
        toggleCell(x, y, cell, "glow_pulse", b.glowPulse(), s -> s.withGlowPulse(!s.glowPulse()));
        toggleCell(x2, y, cell, "fade_near", b.fadeNear(), s -> s.withFadeNear(!s.fadeNear()));
        y += ROW;
        toggleCell(x, y, cell, "ground_only", b.groundOnly(), s -> s.withGroundOnly(!s.groundOnly()));
        toggleCell(x2, y, cell, "shorter_common", b.shorterCommon(), s -> s.withShorterCommon(!s.shorterCommon()));
        y += ROW;
        toggleCell(x, y, cell, "name_on_look", b.nameOnLook(), s -> s.withNameOnLook(!s.nameOnLook()));
        toggleCell(x2, y, cell, "drop_sound", b.dropSound(), s -> s.withDropSound(!s.dropSound()));
        y += ROW;
        cycle(x, y, cell, Component.translatable("true_essentials.beams.shader_button",
                text("shader." + b.shaderMode().name().toLowerCase(Locale.ROOT))), "shader.tooltip", s -> s.withShaderMode(next(s.shaderMode())));
        this.rows.add(new ValueRow(x2, y, "", ShaderSupport.glowing() ? text("shader.active").getString() : text("shader.inactive").getString(),
                x2, cell));
        y += ROW + 11;
        BeamItems items = config().beamItems();
        int quarter = (this.area - 6) / 4;
        String[] values = {items.usefulColor(), items.rareColor(), items.epicColor(), items.legendaryColor()};
        for (int i = 0; i < TIERS.length; i++) {
            String tier = TIERS[i];
            EditBox box = colorBox(x + i * (quarter + 2), y, quarter, values[i],
                    value -> TrueEssentialsClient.CONFIG.save(config().with(withColor(config().beamItems(), tier, value))));
            box.setTextColor(Beams.opaque(Beams.parseColor(values[i], Beams.DEFAULT_TIERS[i + 1])));
        }
        int px = this.left + PANEL_WIDTH - PAD - PREVIEW_WIDTH;
        this.addRenderableWidget(Button.builder(text("choice." + (previewTier == 0 ? "white" : TIERS[previewTier - 1])), button -> {
            previewTier = this.draft.mode() == BeamMode.ALL ? (previewTier + 1) % 5 : previewTier % 4 + 1;
            this.motes.clear();
            this.rebuildWidgets();
        }).tooltip(Tooltip.create(text("preview_tier.tooltip"))).bounds(px + 3, this.top + PANEL_HEIGHT - PAD - 17, PREVIEW_WIDTH - 6, 14)
                .build());
    }

    private static BeamItems withColor(BeamItems items, String tier, String value) {
        return switch (tier) {
            case "useful" -> items.withUsefulColor(value);
            case "rare" -> items.withRareColor(value);
            case "epic" -> items.withEpicColor(value);
            default -> items.withLegendaryColor(value);
        };
    }

    private void initItems(int x, int y) {
        Map<String, String> items = config().beamItems().items();
        List<String> ids = new ArrayList<>(items.keySet());
        ids.sort(null);
        int pages = Math.max(1, (ids.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        page = Math.min(page, pages - 1);
        this.addRenderableWidget(Button.builder(text("add_hand"), button -> addHand())
                .tooltip(Tooltip.create(text("add_hand.tooltip"))).bounds(x, y, this.area, 16).build());
        y += 19;
        int right = x + this.area;
        for (int i = page * ITEMS_PER_PAGE; i < Math.min(ids.size(), (page + 1) * ITEMS_PER_PAGE); i++) {
            String id = ids.get(i);
            String value = items.get(id);
            String choice = value.startsWith("#") ? "custom" : value.toLowerCase(Locale.ROOT);
            this.addRenderableWidget(Button.builder(Component.literal("X"), button -> {
                Map<String, String> changed = new LinkedHashMap<>(config().beamItems().items());
                changed.remove(id);
                saveItems(s -> s.withItems(Map.copyOf(changed)));
                this.rebuildWidgets();
            }).tooltip(Tooltip.create(text("remove"))).bounds(right - 16, y, 16, 16).build());
            int choiceX = right - 16 - 2 - 78;
            if ("custom".equals(choice)) {
                choiceX -= 62;
                colorBox(right - 16 - 2 - 60, y, 58, value, entered -> setItem(id, entered));
            }
            this.addRenderableWidget(Button.builder(text("choice." + choice), button -> {
                setItem(id, nextChoice(choice));
                this.rebuildWidgets();
            }).tooltip(Tooltip.create(text("choice.tooltip"))).bounds(choiceX, y, 78, 16).build());
            this.itemRows.add(new ItemRow(id, x, y));
            y += 18;
        }
        int pagerY = this.top + PANEL_HEIGHT - PAD - 16;
        if (pages > 1) {
            this.addRenderableWidget(Button.builder(Component.literal("<"), button -> {
                page = Math.floorMod(page - 1, pages);
                this.rebuildWidgets();
            }).bounds(x, pagerY, 16, 16).build());
            this.addRenderableWidget(Button.builder(Component.literal(">"), button -> {
                page = Math.floorMod(page + 1, pages);
                this.rebuildWidgets();
            }).bounds(x + 60, pagerY, 16, 16).build());
            this.rows.add(new ValueRow(x + 18, pagerY, "", (page + 1) + " / " + pages, x + 18, 40));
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
        saveItems(s -> s.withItems(Map.copyOf(changed)));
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

    private interface Setter {
        BeamSettings apply(BeamSettings settings, int value);
    }

    private static <E extends Enum<E>> E next(E value) {
        E[] all = value.getDeclaringClass().getEnumConstants();
        return all[(value.ordinal() + 1) % all.length];
    }

    private void cycle(int x, int y, int width, Component message, String tooltip, UnaryOperator<BeamSettings> change) {
        this.addRenderableWidget(Button.builder(message, button -> update(change)).tooltip(Tooltip.create(text(tooltip)))
                .bounds(x, y, width, 16).build());
    }

    private void valueRow(int x, int y, int width, String key, String value, UnaryOperator<BeamSettings> minus, UnaryOperator<BeamSettings> plus) {
        this.addRenderableWidget(Button.builder(Component.literal("<"), button -> update(minus)).bounds(x + width - 64, y, 14, 16).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), button -> update(plus)).bounds(x + width - 14, y, 14, 16).build());
        this.rows.add(new ValueRow(x, y, key, value, x + width - 49, 34));
    }

    private void slider(int x, int y, int width, String key, int min, int max, ToIntFunction<BeamSettings> get, Setter set) {
        this.addRenderableWidget(new PercentSlider(x, y, width, key, min, max, get.applyAsInt(this.draft), value -> {
            this.draft = set.apply(this.draft, value);
            this.dirty = true;
        }));
    }

    private void toggleCell(int x, int y, int width, String key, boolean on, UnaryOperator<BeamSettings> flip) {
        Button button = toggle(text(key), on, flip, x, y, width, 16);
        button.setTooltip(Tooltip.create(text(key + ".tooltip")));
        this.addRenderableWidget(button);
    }

    private Button toggle(Component label, boolean on, UnaryOperator<BeamSettings> flip, int x, int y, int width, int height) {
        return Button.builder(label.copy().withColor(on ? ON : OFF), button -> update(flip)).bounds(x, y, width, height).build();
    }

    /** Text field for a #RRGGBB colour; a valid colour is saved at once (the field keeps its focus). */
    private EditBox colorBox(int x, int y, int width, String value, Consumer<String> save) {
        EditBox box = new EditBox(this.font, x + 1, y, width - 2, 16, text("color"));
        box.setMaxLength(7);
        box.setValue(value);
        box.setResponder(entered -> {
            if (entered.startsWith("#") && Beams.parseColor(entered, -1) >= 0) {
                save.accept(entered.toUpperCase(Locale.ROOT));
            }
        });
        this.addRenderableWidget(box);
        return box;
    }

    private void update(UnaryOperator<BeamSettings> change) {
        this.draft = change.apply(this.draft);
        this.dirty = true;
        flush();
        this.rebuildWidgets();
    }

    private void reset() {
        EssentialsConfig defaults = EssentialsConfig.DEFAULTS;
        this.dirty = false;
        if (tab == Tab.BEAM) {
            this.draft = defaults.beams();
            TrueEssentialsClient.CONFIG.save(config().with(defaults.beams()).with(config().beamItems()
                    .withUsefulColor(defaults.beamItems().usefulColor()).withRareColor(defaults.beamItems().rareColor())
                    .withEpicColor(defaults.beamItems().epicColor()).withLegendaryColor(defaults.beamItems().legendaryColor())));
        } else {
            TrueEssentialsClient.CONFIG.save(config().with(config().beamItems().withItems(defaults.beamItems().items())));
        }
        this.rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        this.ticks++;
        if (this.dirty && !this.isDragging()) {
            flush();
        }
        tickMotes();
    }

    @Override
    public void removed() {
        flush();
        super.removed();
    }

    @Override
    public void onClose() {
        flush();
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    /** Slider for a percentage, saved when released; 0 shows "Off". */
    private static final class PercentSlider extends AbstractSliderButton {
        private final String key;
        private final int min;
        private final int max;
        private final java.util.function.IntConsumer onChange;

        PercentSlider(int x, int y, int width, String key, int min, int max, int initial, java.util.function.IntConsumer onChange) {
            super(x, y, width, 16, Component.empty(), (double) (initial - min) / (max - min));
            this.key = key;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            this.setTooltip(Tooltip.create(text(key + ".tooltip")));
            this.updateMessage();
        }

        /** In steps of 5 %. */
        private int current() {
            return Math.round((float) (this.min + this.value * (this.max - this.min)) / 5.0F) * 5;
        }

        @Override
        protected void updateMessage() {
            int value = this.current();
            Component shown = value == 0 ? Component.translatable("options.off") : Component.literal(value + "%");
            this.setMessage(Component.translatable("true_essentials.beams.slider", text("row." + this.key), shown));
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(this.current());
        }
    }

    // ---------------------------------------------------------------- preview

    /** A rising mote of the preview, in blocks from the item. */
    private static final class Mote {
        float x;
        float y;
        float vx;
        float vy;
        int age;
        final int life;

        Mote(float x, float y, float vx, float vy, int life) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
        }
    }

    private int previewRgb() {
        BeamTable table = BeamTable.of(config().beamItems());
        int rgb = table.tierColors()[previewTier];
        return this.draft.colorSource() == BeamColorSource.ITEM ? ItemColour.of(SAMPLES[previewTier], rgb) : rgb;
    }

    /** Same rate and motion as the motes in the world (one per five ticks at 100 %, rising and slowing down). */
    private void tickMotes() {
        for (Iterator<Mote> it = this.motes.iterator(); it.hasNext(); ) {
            Mote mote = it.next();
            mote.x += mote.vx;
            mote.y += mote.vy;
            mote.vx *= 0.96F;
            mote.vy *= 0.96F;
            if (++mote.age >= mote.life) {
                it.remove();
            }
        }
        float amount = this.draft.motes() / 100.0F;
        if (tab != Tab.BEAM || !this.draft.enabled() || amount <= 0) {
            return;
        }
        double expected = amount / 5.0;
        int count = (int) expected + (this.random.nextDouble() < expected - (int) expected ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double radius = 0.2 + this.random.nextDouble() * 0.25;
            this.motes.add(new Mote((float) (Math.cos(angle) * radius), (float) (0.05 + this.random.nextDouble() * 0.2),
                    (float) (this.random.nextGaussian() * 0.004), 0.03F + (float) this.random.nextGaussian() * 0.004F,
                    24 + this.random.nextInt(12)));
        }
    }

    private void preview(GuiGraphicsExtractor graphics, float delta) {
        int px = this.left + PANEL_WIDTH - PAD - PREVIEW_WIDTH + 1;
        int py = this.top + PAD + 1;
        int width = PREVIEW_WIDTH - 2;
        int height = PANEL_HEIGHT - 2 * PAD - 2;
        int ground = py + height - 26;
        graphics.fillGradient(px, py, px + width, ground, 0xFF0A0E1A, 0xFF1D2B3D);
        graphics.fill(px, ground, px + width, py + height, 0xFF203420);
        graphics.fill(px, ground, px + width, ground + 1, 0xFF2E4A2B);
        BeamSettings settings = this.draft;
        if (!settings.enabled()) {
            graphics.centeredText(this.font, text("preview_off"), px + width / 2, py + height / 2 - 20, 0xFFB0B0B0);
            return;
        }
        int rgb = previewRgb();
        float time = this.ticks + delta;
        float pulse = settings.glowPulse() ? 0.5F + 0.5F * Mth.sin(time * 0.08F) : 0.5F;
        float length = settings.shorterCommon() && previewTier == 0 ? 0.65F : 1.0F;
        float beamBlocks = settings.height() * length;
        // Scale: up to 80 pixels per block, smaller for tall beams so the whole beam fits.
        float block = Math.min(80.0F, (ground - py - 6) / Math.max(1.0F, beamBlocks));
        int cx = px + width / 2;
        {
            float glow = settings.groundGlow() / 100.0F;
            if (glow > 0) {
                float r = (0.42F + 0.05F * pulse) * glow * block;
                int w = Math.max(2, Math.round(2 * r));
                int h = Math.max(2, Math.round(2 * r * 0.4F));
                graphics.blit(RenderPipelines.GUI_TEXTURED, SoftBeam.HALO, cx - w / 2, ground - h / 2, 0, 0, w, h, 32, 32, 32, 32,
                        (int) (95 + 60 * pulse) << 24 | rgb);
            }
        }
        // The dropped item at its size in the world (half a block), bobbing.
        float size = block * 0.5F;
        float bob = (Mth.sin(time / 10.0F) * 0.1F + 0.1F) * block;
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(cx - size / 2, ground - size - bob + size * 0.25F);
        pose.scale(size / 16.0F, size / 16.0F);
        graphics.item(SAMPLES[previewTier], 0, 0);
        pose.popMatrix();
        if (settings.showBeam()) {
            // Drawn over the item: in the world the translucent beam is drawn after it, through it.
            graphics.nextStratum();
            float radius = 0.22F * settings.width() / 100.0F * block;
            float scroll = -time * 0.02F;
            // Three crossed planes seen from the front: 0°, 60° and 120° give widths 2r, r and r.
            plane(graphics, cx, ground, 2 * radius, beamBlocks * block, beamBlocks, rgb, 150, scroll);
            plane(graphics, cx, ground, radius, beamBlocks * block, beamBlocks, rgb, 150, scroll);
            plane(graphics, cx, ground, radius, beamBlocks * block, beamBlocks, rgb, 150, scroll);
            // Two core planes at 45° and 135°.
            float core = 2 * radius * 0.35F * 0.7071F;
            plane(graphics, cx, ground, core, beamBlocks * block * 0.75F, beamBlocks * 0.75F, rgb, 210, scroll * 1.6F);
            plane(graphics, cx, ground, core, beamBlocks * block * 0.75F, beamBlocks * 0.75F, rgb, 210, scroll * 1.6F);
        }
        for (Mote mote : this.motes) {
            int mx = Math.round(cx + mote.x * block);
            int my = Math.round(ground - mote.y * block);
            int s = Math.max(1, Math.round(block * 0.06F));
            if (my > py) {
                graphics.fill(mx, my, mx + s, my + s, 0xFF000000 | rgb);
            }
        }
    }

    /** One beam plane seen from the front, fading out to the top like in the world (drawn in thin slices). */
    private static void plane(GuiGraphicsExtractor graphics, int cx, int ground, float width, float heightPx, float blocks, int rgb, int alpha,
                              float scroll) {
        int w = Math.max(1, Math.round(width));
        int total = Math.max(1, Math.round(heightPx));
        int slice = 2;
        float repeat = blocks * 0.35F;
        for (int bottom = 0; bottom < total; bottom += slice) {
            int h = Math.min(slice, total - bottom);
            float t = (bottom + h / 2.0F) / total;
            int a = Math.round(alpha * (1.0F - t));
            if (a <= 0) {
                continue;
            }
            float v = scroll + (1.0F - t) * repeat;
            int vPixel = Math.floorMod(Math.round(v * 64), 64);
            int region = Math.max(1, Math.round((float) h / total * repeat * 64));
            graphics.blit(RenderPipelines.GUI_TEXTURED, SoftBeam.BEAM, cx - w / 2, ground - bottom - h, 0, Math.min(vPixel, 64 - region), w, h,
                    32, region, 32, 64, a << 24 | rgb);
        }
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
        int x = this.left + PAD;
        graphics.text(this.font, this.title, x, this.top + PAD + 3, TEXT, false);
        if (tab == Tab.BEAM) {
            int px = this.left + PANEL_WIDTH - PAD - PREVIEW_WIDTH;
            sunken(graphics, px, this.top + PAD, px + PREVIEW_WIDTH, this.top + PANEL_HEIGHT - PAD, 0xFF10141C);
            graphics.enableScissor(px + 1, this.top + PAD + 1, px + PREVIEW_WIDTH - 1, this.top + PANEL_HEIGHT - PAD - 1);
            preview(graphics, delta);
            graphics.disableScissor();
            int quarter = (this.area - 6) / 4;
            int y = this.top + PAD + 18 + 8 * ROW + 1;
            for (int i = 0; i < TIERS.length; i++) {
                int cx = x + i * (quarter + 2);
                graphics.text(this.font, text("choice." + TIERS[i]), cx, y, TEXT, false);
            }
        } else {
            for (ItemRow row : this.itemRows) {
                Identifier id = Identifier.tryParse(row.id());
                ItemStack stack = id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(id));
                graphics.item(stack, row.x(), row.y());
                graphics.text(this.font, this.font.plainSubstrByWidth(row.id().replace("minecraft:", ""), 150), row.x() + 20, row.y() + 4,
                        TEXT, false);
            }
        }
        for (ValueRow row : this.rows) {
            if (!row.key().isEmpty()) {
                graphics.text(this.font, text("row." + row.key()), row.x() + 2, row.y() + 4, TEXT, false);
            }
            sunken(graphics, row.valueX(), row.y(), row.valueX() + row.valueWidth(), row.y() + 16, INSET);
            String value = this.font.plainSubstrByWidth(row.value(), row.valueWidth() - 4);
            graphics.text(this.font, value, row.valueX() + (row.valueWidth() - this.font.width(value)) / 2, row.y() + 4, 0xFFFFFFFF, true);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
