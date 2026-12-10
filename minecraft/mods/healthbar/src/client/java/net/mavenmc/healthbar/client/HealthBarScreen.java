package net.mavenmc.healthbar.client;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.healthbar.bar.BarLayout;
import net.mavenmc.healthbar.bar.BarType;
import net.mavenmc.healthbar.bar.BossColor;
import net.mavenmc.healthbar.bar.BossStyle;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.bar.NameColor;
import net.mavenmc.healthbar.bar.NumberFont;
import net.mavenmc.healthbar.config.DamageColors;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;

/**
 * Settings on key H (spec 4.5): a light panel in vanilla container style with three tabs – health bars, damage
 * numbers, boss bars. Every tab has a live preview, rows "label … ◀ value ▶" and switch groups. Every click is saved
 * at once; "On" and "Reset" act on the open tab. "All settings" opens the True settings screen if True ModMenu is
 * installed. Pauses the game.
 */
public final class HealthBarScreen extends Screen {
    /** Open tab, kept while the game runs. */
    public enum Tab {
        BARS,
        NUMBERS,
        BOSS
    }

    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 268;
    private static final int TAB_HEIGHT = 20;
    private static final int PAD = 7;
    private static final int PREVIEW_HEIGHT = 52;
    private static final int ROW = 22;
    private static final int SECTION = 13;
    // Vanilla container colours.
    private static final int PANEL = 0xFFC6C6C6;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int INSET = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;
    private static final int ON = 0xFF55FF55;
    private static final int OFF = 0xFFB0B0B0;
    /** Preview values: a mob at 70 % that just lost a bit more. */
    private static final float PREVIEW_HEALTH = 14.0F;
    private static final float PREVIEW_MAX = 20.0F;
    private static final float PREVIEW_DRAIN = 17.0F;

    private static Tab tab = Tab.BARS;
    /** Stand-in boss for the preview head (a Wither that is never added to the world). */
    private static LivingEntity previewBoss;

    private final Screen parent;
    private int left;
    private int top;
    private int previewTop;
    private int inner;

    public HealthBarScreen(Screen parent) {
        super(Component.translatable("true_healthbar.screen.title"));
        this.parent = parent;
    }

    /** Open tab (client game test). */
    public static Tab openTab() {
        return tab;
    }

    private static HealthBarConfig config() {
        return TrueHealthBarClient.config();
    }

    private static void change(Consumer<HealthBarConfig.Builder> change) {
        ManagedConfig<HealthBarConfig> managed = TrueHealthBarClient.managedConfig();
        if (managed != null) {
            managed.save(managed.get().with(change));
        }
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        this.rows.clear();
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(TAB_HEIGHT + 2, (this.height - PANEL_HEIGHT + TAB_HEIGHT) / 2);
        this.inner = PANEL_WIDTH - 2 * PAD;
        this.previewTop = this.top + PAD;
        HealthBarConfig c = config();

        // Tabs above the panel, all three side by side.
        int tabWidth = (PANEL_WIDTH - 4) / 3;
        String[] tabKeys = {"tab_bars", "tab_numbers", "tab_boss"};
        for (Tab t : Tab.values()) {
            Component label = Component.translatable("true_healthbar.screen." + tabKeys[t.ordinal()]).copy()
                    .withColor(t == tab ? 0xFFFFFF55 : 0xFFE0E0E0);
            this.addRenderableWidget(Button.builder(label, button -> switchTab(t))
                    .bounds(this.left + t.ordinal() * (tabWidth + 2), this.top - TAB_HEIGHT, tabWidth, TAB_HEIGHT).build());
        }

        // On and Reset in the top right corner of the preview.
        boolean on = switch (tab) {
            case BARS -> c.enabled();
            case NUMBERS -> c.damageNumbers();
            case BOSS -> true;
        };
        int x = this.left + PAD + this.inner;
        Button reset = Button.builder(Component.translatable("true_healthbar.screen.reset"), button -> reset())
                .bounds(x - 44, this.previewTop + 2, 42, 16).build();
        this.addRenderableWidget(reset);
        if (tab != Tab.BOSS) {
            this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.enabled"), on,
                    tab == Tab.BARS ? b -> b.enabled = !b.enabled : b -> b.damageNumbers = !b.damageNumbers,
                    x - 44 - 32, this.previewTop + 2, 30, 16));
        }

        int y = this.previewTop + PREVIEW_HEIGHT + 6;
        switch (tab) {
            case BARS -> initBars(c, y);
            case NUMBERS -> initNumbers(c, y);
            case BOSS -> initBoss(c, y);
        }

        // Bottom row.
        int bottom = this.top + PANEL_HEIGHT - PAD - 20;
        int half = (this.inner - 2) / 2;
        Optional<Method> allSettings = trueSettingsScreen();
        Button all = Button.builder(Component.translatable("true_healthbar.screen.all_settings"), button -> openAllSettings())
                .bounds(this.left + PAD, bottom, half, 20).build();
        all.active = allSettings.isPresent();
        this.addRenderableWidget(all);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.left + PAD + half + 2, bottom, half, 20).build());
    }

    /** Left edge of the left or right half; the halves have a gap of 10 pixels. */
    private int column(int index) {
        return this.left + PAD + index * (this.inner / 2 + 5);
    }

    private void initBars(HealthBarConfig c, int y) {
        valueRow(column(0), y, "type", String.valueOf(c.barType().number()),
                b -> b.barType = b.barType.next(-1), b -> b.barType = b.barType.next(1));
        valueRow(column(1), y, "scale", c.scale() + "%", b -> b.scale -= 10, b -> b.scale += 10);
        y += ROW;
        valueRow(column(0), y, "range", String.valueOf(c.range()), b -> b.range -= 4, b -> b.range += 4);
        valueRow(column(1), y, "offset_y", String.valueOf(c.offsetY()), b -> b.offsetY -= 2, b -> b.offsetY += 2);
        y += ROW;
        valueRow(column(0), y, "offset_x", String.valueOf(c.offsetX()), b -> b.offsetX -= 2, b -> b.offsetX += 2);
        valueRow(column(1), y, "health", healthLabel(c.healthText()),
                b -> b.healthText = cycle(b.healthText, -1, b.barType), b -> b.healthText = cycle(b.healthText, 1, b.barType));
        y += ROW + SECTION;
        y = toggles(y, new Toggle("name", c.showName(), b -> b.showName = !b.showName),
                new Toggle("bar", c.showBar(), b -> b.showBar = !b.showBar),
                new Toggle("drain", c.drain(), b -> b.drain = !b.drain));
        y += SECTION;
        y = toggles(y, new Toggle("hovered", c.showHovered(), b -> b.showHovered = !b.showHovered),
                new Toggle("damaged", c.showDamaged(), b -> b.showDamaged = !b.showDamaged),
                new Toggle("aggressive", c.showAggressive(), b -> b.showAggressive = !b.showAggressive),
                new Toggle("always", c.showAlways(), b -> b.showAlways = !b.showAlways));
        y += SECTION;
        toggles(y, new Toggle("hostile", c.hostile(), b -> b.hostile = !b.hostile),
                new Toggle("passive", c.passive(), b -> b.passive = !b.passive),
                new Toggle("pets", c.pets(), b -> b.pets = !b.pets),
                new Toggle("players", c.players(), b -> b.players = !b.players),
                new Toggle("self", c.self(), b -> b.self = !b.self));
    }

    private void initNumbers(HealthBarConfig c, int y) {
        valueRow(column(0), y, "number_scale", c.numberScale() + "%", b -> b.numberScale -= 10, b -> b.numberScale += 10);
        valueRow(column(1), y, "number_font", fontLabel(c.numberFont()), b -> b.numberFont = b.numberFont.next(-1),
                b -> b.numberFont = b.numberFont.next(1));
        y += ROW + SECTION;
        y = toggles(y, new Toggle("own_hits", c.numbersOwn(), b -> b.numbersOwn = !b.numbersOwn),
                new Toggle("other_hits", c.numbersOthers(), b -> b.numbersOthers = !b.numbersOthers),
                new Toggle("damage_taken", c.playerDamage(), b -> b.playerDamage = !b.playerDamage));
        y += SECTION;
        y = toggles(y, new Toggle("heal_self", c.healingSelf(), b -> b.healingSelf = !b.healingSelf),
                new Toggle("heal_others", c.healingOthers(), b -> b.healingOthers = !b.healingOthers),
                new Toggle("decimals", c.numberDecimals(), b -> b.numberDecimals = !b.numberDecimals));
        y += SECTION;
        int quarter = (this.inner - 6) / 4;
        colorBox(this.left + PAD, y, quarter, c.colorSmall(), (b, v) -> b.colorSmall = v);
        colorBox(this.left + PAD + quarter + 2, y, quarter, c.colorMedium(), (b, v) -> b.colorMedium = v);
        colorBox(this.left + PAD + 2 * (quarter + 2), y, quarter, c.colorLarge(), (b, v) -> b.colorLarge = v);
        colorBox(this.left + PAD + 3 * (quarter + 2), y, quarter, c.colorHeal(), (b, v) -> b.colorHeal = v);
    }

    private void initBoss(HealthBarConfig c, int y) {
        valueRow(column(0), y, "boss_style", styleLabel(c.bossStyle()),
                b -> b.bossStyle = b.bossStyle.next(-1), b -> b.bossStyle = b.bossStyle.next(1));
        valueRow(column(1), y, "boss_color", colorLabel(c.bossColor()), b -> b.bossColor = b.bossColor.next(-1),
                b -> b.bossColor = b.bossColor.next(1));
        y += ROW;
        valueRow(column(0), y, "boss_scale", c.bossScale() + "%", b -> b.bossScale -= 10, b -> b.bossScale += 10);
        valueRow(column(1), y, "boss_offset", String.valueOf(c.bossOffsetY()), b -> b.bossOffsetY -= 2, b -> b.bossOffsetY += 2);
        y += ROW;
        valueRow(column(0), y, "boss_text", healthLabel(c.bossText()),
                b -> b.bossText = cycle(b.bossText, -1, null), b -> b.bossText = cycle(b.bossText, 1, null));
        valueRow(column(1), y, "boss_name_color", nameColorLabel(c.bossNameColor()),
                b -> b.bossNameColor = b.bossNameColor.next(-1), b -> b.bossNameColor = b.bossNameColor.next(1));
        y += ROW + SECTION;
        toggles(y, new Toggle("boss_name", c.bossName(), b -> b.bossName = !b.bossName),
                new Toggle("boss_head", c.bossHead(), b -> b.bossHead = !b.bossHead),
                new Toggle("mini_boss", c.miniBoss(), b -> b.miniBoss = !b.miniBoss));
    }

    // ---------------------------------------------------------------- widgets

    private record Toggle(String key, boolean on, Consumer<HealthBarConfig.Builder> flip) {
    }

    /** A row of switches over the full width; returns the y below it. */
    private int toggles(int y, Toggle... toggles) {
        int width = (this.inner - 2 * (toggles.length - 1)) / toggles.length;
        for (int i = 0; i < toggles.length; i++) {
            Toggle t = toggles[i];
            this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen." + t.key()), t.on(), t.flip(),
                    this.left + PAD + i * (width + 2), y, width, 20));
        }
        return y + ROW;
    }

    /** "Label … ◀ value ▶" in one half of the panel; the value is drawn in {@link #extractRenderState}. */
    private void valueRow(int x, int y, String key, String value, Consumer<HealthBarConfig.Builder> minus,
                          Consumer<HealthBarConfig.Builder> plus) {
        int half = this.inner / 2 - 5;
        this.addRenderableWidget(Button.builder(Component.literal("<"), button -> update(minus))
                .bounds(x + half - 82, y, 16, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), button -> update(plus))
                .bounds(x + half - 16, y, 16, 20).build());
        rows.add(new ValueRow(x, y, key, value, x + half - 65, 48));
    }

    private record ValueRow(int x, int y, String key, String value, int valueX, int valueWidth) {
    }

    private final java.util.List<ValueRow> rows = new java.util.ArrayList<>();

    private Button toggle(Component label, boolean on, Consumer<HealthBarConfig.Builder> flip, int x, int y, int width, int height) {
        Component text = label.copy().withColor(on ? ON : OFF);
        return Button.builder(text, button -> update(flip)).bounds(x, y, width, height).build();
    }

    /** Text field for a #RRGGBB colour; a valid colour is saved at once (the field keeps its focus). */
    private void colorBox(int x, int y, int width, String value, BiConsumer<HealthBarConfig.Builder, String> set) {
        EditBox box = new EditBox(this.font, x + 1, y, width - 2, 18, Component.translatable("true_healthbar.screen.colors"));
        box.setMaxLength(7);
        box.setValue(value);
        box.setResponder(text -> {
            if (DamageColors.parse(text) >= 0) {
                change(b -> set.accept(b, text));
            }
        });
        this.addRenderableWidget(box);
    }

    /** Next health text mode; "40x" (COUNT) only for types 8 and 9, never for boss bars ({@code type} null). */
    private static HealthText.Mode cycle(HealthText.Mode mode, int step, BarType type) {
        HealthText.Mode[] all = HealthText.Mode.values();
        HealthText.Mode next = mode;
        for (int i = 0; i < all.length; i++) {
            next = all[Math.floorMod(next.ordinal() + step, all.length)];
            if (type == null ? next != HealthText.Mode.COUNT : HealthText.allowed(next, type)) {
                return next;
            }
        }
        return mode;
    }

    private static String styleLabel(BossStyle style) {
        return Component.translatable("true_healthbar.screen.style." + style.name().toLowerCase(Locale.ROOT)).getString();
    }

    private static String fontLabel(NumberFont font) {
        return Component.translatable("true_healthbar.screen.font." + font.name().toLowerCase(Locale.ROOT)).getString();
    }

    private static String nameColorLabel(NameColor color) {
        return Component.translatable("true_healthbar.screen.name_color." + color.name().toLowerCase(Locale.ROOT)).getString();
    }

    private static String colorLabel(BossColor color) {
        return Component.translatable("true_healthbar.screen.boss_color." + color.name().toLowerCase(Locale.ROOT)).getString();
    }

    private static String healthLabel(HealthText.Mode mode) {
        return Component.translatable("true_healthbar.config.healthText." + mode.name().toLowerCase(Locale.ROOT)).getString();
    }

    private void switchTab(Tab next) {
        tab = next;
        this.rebuildWidgets();
    }

    /** The settings of the open tab back to the defaults. */
    private void reset() {
        ManagedConfig<HealthBarConfig> managed = TrueHealthBarClient.managedConfig();
        if (managed != null) {
            HealthBarConfig c = managed.get();
            managed.save(switch (tab) {
                case BARS -> c.resetBars();
                case NUMBERS -> c.resetNumbers();
                case BOSS -> c.resetBoss();
            });
        }
        this.rebuildWidgets();
    }

    /** Saves a change and rebuilds the widgets with the new values. */
    private void update(Consumer<HealthBarConfig.Builder> change) {
        change(change);
        this.rebuildWidgets();
    }

    private static Optional<Method> trueSettingsScreen() {
        try {
            Class<?> type = Class.forName("net.mavenmc.modmenu.client.settings.TrueSettingsScreen");
            return Optional.of(type.getMethod("create", Screen.class, ManagedConfig.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            return Optional.empty();
        }
    }

    private void openAllSettings() {
        trueSettingsScreen().ifPresent(create -> {
            try {
                this.minecraft.gui.setScreen((Screen) create.invoke(null, this, TrueHealthBarClient.managedConfig()));
            } catch (ReflectiveOperationException | RuntimeException e) {
                TrueHealthBarClient.LOGGER.warn("[{}] Could not open the True settings screen: {}", HealthBarConfig.MOD_ID, e.toString());
            }
        });
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    /** Type shown in the preview (client game test). */
    public BarType previewType() {
        return config().barType();
    }

    // ---------------------------------------------------------------- drawing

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

    /** Sunken vanilla-style box (like a slot). */
    private static void sunken(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int fill) {
        g.fill(x0, y0, x1, y1, SHADE);
        g.fill(x0 + 1, y0 + 1, x1, y1, LIGHT);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        raised(graphics, this.left, this.top, this.left + PANEL_WIDTH, this.top + PANEL_HEIGHT);
        int px = this.left + PAD;
        sunken(graphics, px, this.previewTop, px + this.inner, this.previewTop + PREVIEW_HEIGHT, 0xFF6F8F6F);
        HealthBarConfig c = config();
        graphics.enableScissor(px + 1, this.previewTop + 1, px + this.inner - 1, this.previewTop + PREVIEW_HEIGHT - 1);
        switch (tab) {
            case BARS -> previewBars(graphics, c);
            case NUMBERS -> previewNumbers(graphics, c);
            case BOSS -> previewBoss(graphics, c);
        }
        graphics.disableScissor();

        for (ValueRow row : this.rows) {
            graphics.text(this.font, Component.translatable("true_healthbar.screen.row." + row.key()), row.x(), row.y() + 6, TEXT, false);
            sunken(graphics, row.valueX(), row.y() + 1, row.valueX() + row.valueWidth(), row.y() + 19, INSET);
            String value = this.font.plainSubstrByWidth(row.value(), row.valueWidth() - 4);
            graphics.text(this.font, value, row.valueX() + (row.valueWidth() - this.font.width(value)) / 2, row.y() + 6,
                    0xFFFFFFFF, true);
        }
        int y = this.previewTop + PREVIEW_HEIGHT + 6;
        switch (tab) {
            case BARS -> {
                y += 3 * ROW;
                y = section(graphics, y, "show");
                y = section(graphics, y + ROW, "when");
                section(graphics, y + ROW, "who");
            }
            case NUMBERS -> {
                y += ROW;
                y = section(graphics, y, "damage");
                y = section(graphics, y + ROW, "healing");
                // Colour labels above their fields.
                int quarter = (this.inner - 6) / 4;
                String[] keys = {"color_small", "color_medium", "color_large", "color_heal"};
                for (int i = 0; i < keys.length; i++) {
                    graphics.text(this.font, Component.translatable("true_healthbar.screen." + keys[i]),
                            px + i * (quarter + 2) + 1, y + ROW + 2, TEXT, false);
                }
            }
            case BOSS -> {
                y += 3 * ROW;
                section(graphics, y, "boss_show");
            }
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** Section title with a thin line; returns the y of the widgets below it. */
    private int section(GuiGraphicsExtractor graphics, int y, String key) {
        Component title = Component.translatable("true_healthbar.screen.section." + key);
        int px = this.left + PAD;
        graphics.text(this.font, title, px, y + 2, TEXT, false);
        int lineX = px + this.font.width(title) + 4;
        graphics.fill(lineX, y + 6, px + this.inner, y + 7, 0xFF8B8B8B);
        return y + SECTION;
    }

    private void previewBars(GuiGraphicsExtractor graphics, HealthBarConfig c) {
        int centerX = this.left + PANEL_WIDTH / 2;
        int baseY = this.previewTop + PREVIEW_HEIGHT - 12;
        String text = HealthText.format(PREVIEW_HEALTH, PREVIEW_MAX, c.healthText());
        String name = c.showName() ? Component.translatable("true_healthbar.screen.preview_name").getString() : null;
        float scale = c.scale() / 100.0F;
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, baseY);
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(c.offsetX(), -c.offsetY());
        BarLayout.layout(c.barType(), c.healthText() == HealthText.Mode.COUNT, PREVIEW_HEALTH, PREVIEW_MAX, c.drain() ? PREVIEW_DRAIN : PREVIEW_HEALTH, c.showBar(),
                text, name, new GuiSink(graphics));
        graphics.pose().popMatrix();
    }

    /** Sample numbers: small, medium, big hit and healing (when on) – in the chosen size and colours. */
    private void previewNumbers(GuiGraphicsExtractor graphics, HealthBarConfig c) {
        boolean healing = c.healingSelf() || c.healingOthers();
        String small = HealthText.damage(1.5F, c.numberDecimals());
        String[] texts = healing ? new String[]{small, "7", "18", "+2"} : new String[]{small, "7", "18"};
        net.minecraft.network.chat.Style style = DamageNumbers.style(c.numberFont());
        int[] colors = {DamageColors.forDamage(1.5F, c), DamageColors.forDamage(7.0F, c), DamageColors.forDamage(18.0F, c),
                0xFF000000 | Math.max(0, DamageColors.parse(c.colorHeal()))};
        float scale = 2.0F * c.numberScale() / 100.0F;
        int slot = (this.inner - 80) / texts.length;
        for (int i = 0; i < texts.length; i++) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(this.left + PAD + 4 + slot * i + slot / 2.0F, this.previewTop + PREVIEW_HEIGHT / 2.0F + 4);
            graphics.pose().scale(scale, scale);
            Component text = Component.literal(texts[i]).withStyle(style);
            graphics.text(this.font, text, -this.font.width(text) / 2, -4, colors[i], false);
            graphics.pose().popMatrix();
        }
    }

    private void previewBoss(GuiGraphicsExtractor graphics, HealthBarConfig c) {
        BossStyle style = c.bossStyle();
        LivingEntity head = c.bossHead() && style.takesHead() ? previewBoss() : null;
        // The preview box is 52 high: the tall frames are shown at most at 100 %.
        float scale = c.bossScale() / 100.0F;
        if (style.framed() || head != null) {
            scale = Math.min(scale, 1.0F);
        }
        String text = switch (c.bossText()) {
            case NONE -> "";
            case PERCENT -> "70%";
            case COUNT -> "";
            case VALUE -> HealthText.format(210.0F, 300.0F, HealthText.Mode.VALUE);
        };
        float centerX = this.left + PANEL_WIDTH / 2.0F - 30.0F;
        int nameTop = Math.min(style.nameY(head != null), style.framed() ? style.textureY() : 0);
        float top = this.previewTop + 2.0F - nameTop * scale;
        // The preview boss is a Wither, so AUTO shows the Wither's purple.
        BossBarRenderer.drawBoss(graphics, this.font, style, centerX, top, scale,
                Component.translatable("true_healthbar.screen.preview_boss"), c.bossColor(),
                BossColor.PURPLE.vanillaIndex(), c.bossNameColor(), BossEvent.BossBarOverlay.PROGRESS, 0.7F, text,
                c.bossName(), head);
    }

    private LivingEntity previewBoss() {
        if (this.minecraft.level == null) {
            return null;
        }
        if (previewBoss == null || previewBoss.level() != this.minecraft.level) {
            previewBoss = null;
            Entity entity = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("wither"))
                    .create(this.minecraft.level, EntitySpawnReason.LOAD);
            previewBoss = entity instanceof LivingEntity living ? living : null;
            if (previewBoss != null) {
                // Never added to the level; the render state still reads an id.
                previewBoss.setId(-4242);
            }
        }
        return previewBoss;
    }

    /** Draws a bar layout in the GUI, one bar pixel = one GUI pixel. */
    private final class GuiSink implements BarLayout.Sink {
        private final GuiGraphicsExtractor graphics;

        GuiSink(GuiGraphicsExtractor graphics) {
            this.graphics = graphics;
        }

        @Override
        public void sprite(BarLayout.Texture texture, int x, int y, int width, int height, int u0, int v0, int u1, int v1, int argb) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, HealthBarRenderer.texture(texture), x, y,
                    u0, v0, width, height, u1 - u0, v1 - v0, texture.width, texture.height, argb);
        }

        @Override
        public int textWidth(String text) {
            return HealthBarScreen.this.font.width(text);
        }

        @Override
        public void text(String text, float centerX, float top, float scale, int argb) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(centerX, top);
            graphics.pose().scale(scale, scale);
            graphics.text(HealthBarScreen.this.font, text, -HealthBarScreen.this.font.width(text) / 2, 0, argb, true);
            graphics.pose().popMatrix();
        }
    }
}
