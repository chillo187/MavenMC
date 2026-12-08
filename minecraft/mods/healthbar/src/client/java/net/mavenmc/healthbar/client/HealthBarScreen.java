package net.mavenmc.healthbar.client;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Consumer;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.healthbar.bar.BarLayout;
import net.mavenmc.healthbar.bar.BarType;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.config.DamageColors;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Quick settings on key H (spec 4.5), laid out like the reference's panel: a live preview of name and bar at the
 * top, the bar type with arrows, size, range and position, what is shown, when and for whom. Every click is saved
 * at once. "All settings" opens the full True settings screen when True ModMenu is installed.
 */
public final class HealthBarScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PREVIEW_HEIGHT = 56;
    private static final int ROW = 22;
    private static final int ON = 0xFF55FF55;
    private static final int OFF = 0xFFAAAAAA;
    /** Preview values: a zombie at 70 % that just lost a bit more. */
    private static final float PREVIEW_HEALTH = 14.0F;
    private static final float PREVIEW_MAX = 20.0F;
    private static final float PREVIEW_DRAIN = 17.0F;

    private static final int PANEL_HEIGHT = PREVIEW_HEIGHT + 8 * ROW + 46;
    /** Open tab, kept while the game runs: false = health bars, true = damage numbers. */
    private static boolean numbersTab;

    private final Screen parent;
    private int left;
    private int top;
    private int previewTop;

    public HealthBarScreen(Screen parent) {
        super(Component.translatable("true_healthbar.screen.title"));
        this.parent = parent;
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

    @Override
    protected void init() {
        this.left = (this.width - PANEL_WIDTH) / 2;
        this.top = Math.max(4, (this.height - PANEL_HEIGHT) / 2);
        this.previewTop = this.top + 24;
        HealthBarConfig c = config();
        int y = this.previewTop + PREVIEW_HEIGHT + 6;

        // Tabs, master switch and reset (of the open tab) in the title row.
        int tabWidth = 92;
        Button barsTab = Button.builder(tabLabel("true_healthbar.screen.tab_bars", !numbersTab), button -> switchTab(false))
                .bounds(this.left, this.top, tabWidth, 20).build();
        Button numbersTabButton = Button.builder(tabLabel("true_healthbar.screen.tab_numbers", numbersTab), button -> switchTab(true))
                .bounds(this.left + tabWidth + 2, this.top, tabWidth, 20).build();
        this.addRenderableWidget(barsTab);
        this.addRenderableWidget(numbersTabButton);
        if (numbersTab) {
            this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.enabled"), c.damageNumbers(),
                    b -> b.damageNumbers = !b.damageNumbers, this.left + PANEL_WIDTH - 74, this.top, 30));
        } else {
            this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.enabled"), c.enabled(),
                    b -> b.enabled = !b.enabled, this.left + PANEL_WIDTH - 74, this.top, 30));
        }
        this.addRenderableWidget(Button.builder(Component.translatable("true_healthbar.screen.reset"), button -> reset())
                .bounds(this.left + PANEL_WIDTH - 42, this.top, 42, 20).build());
        if (numbersTab) {
            initNumbers(c, y);
            bottomButtons(this.top + PANEL_HEIGHT - 26);
            return;
        }

        // Type with arrows.
        this.addRenderableWidget(Button.builder(Component.literal("<"), button -> update(b -> b.barType = b.barType.next(-1)))
                .bounds(this.left, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("true_healthbar.screen.type", c.barType().number()),
                button -> update(b -> b.barType = b.barType.next(1))).bounds(this.left + 22, y, 106, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), button -> update(b -> b.barType = b.barType.next(1)))
                .bounds(this.left + 130, y, 20, 20).build());
        stepper(this.left + 152, y, "scale", c.scale() + " %", b -> b.scale -= 10, b -> b.scale += 10);
        y += ROW;
        stepper(this.left, y, "range", c.range() + "", b -> b.range -= 4, b -> b.range += 4);
        stepper(this.left + 152, y, "offset_y", c.offsetY() + "", b -> b.offsetY -= 2, b -> b.offsetY += 2);
        y += ROW;
        stepper(this.left, y, "offset_x", c.offsetX() + "", b -> b.offsetX -= 2, b -> b.offsetX += 2);
        y += ROW + 4;

        // What is shown.
        int third = (PANEL_WIDTH - 4) / 3;
        this.addRenderableWidget(Button.builder(Component.translatable("true_healthbar.screen.health",
                        Component.translatable("true_healthbar.config.healthText." + c.healthText().name().toLowerCase(java.util.Locale.ROOT))),
                button -> update(b -> b.healthText = HealthText.Mode.values()[(b.healthText.ordinal() + 1) % HealthText.Mode.values().length]))
                .bounds(this.left, y, third, 20).build());
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.name"), c.showName(),
                b -> b.showName = !b.showName, this.left + third + 2, y, third));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.bar"), c.showBar(),
                b -> b.showBar = !b.showBar, this.left + 2 * (third + 2), y, third));
        y += ROW + 12;

        // When.
        int quarter = (PANEL_WIDTH - 6) / 4;
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.hovered"), c.showHovered(),
                b -> b.showHovered = !b.showHovered, this.left, y, quarter));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.damaged"), c.showDamaged(),
                b -> b.showDamaged = !b.showDamaged, this.left + quarter + 2, y, quarter));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.aggressive"), c.showAggressive(),
                b -> b.showAggressive = !b.showAggressive, this.left + 2 * (quarter + 2), y, quarter));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.always"), c.showAlways(),
                b -> b.showAlways = !b.showAlways, this.left + 3 * (quarter + 2), y, quarter));
        y += ROW + 12;

        // Who.
        int fifth = (PANEL_WIDTH - 8) / 5;
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.hostile"), c.hostile(),
                b -> b.hostile = !b.hostile, this.left, y, fifth));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.passive"), c.passive(),
                b -> b.passive = !b.passive, this.left + fifth + 2, y, fifth));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.pets"), c.pets(),
                b -> b.pets = !b.pets, this.left + 2 * (fifth + 2), y, fifth));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.players"), c.players(),
                b -> b.players = !b.players, this.left + 3 * (fifth + 2), y, fifth));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.self"), c.self(),
                b -> b.self = !b.self, this.left + 4 * (fifth + 2), y, fifth));
        y += ROW + 6;

        bottomButtons(this.top + PANEL_HEIGHT - 26);
    }

    private void bottomButtons(int y) {
        int half = (PANEL_WIDTH - 2) / 2;
        Optional<Method> allSettings = trueSettingsScreen();
        Button all = Button.builder(Component.translatable("true_healthbar.screen.all_settings"), button -> openAllSettings())
                .bounds(this.left, y, half, 20).build();
        all.active = allSettings.isPresent();
        this.addRenderableWidget(all);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.left + half + 2, y, half, 20).build());
    }

    /** Damage numbers tab: size, which numbers, colours. */
    private void initNumbers(HealthBarConfig c, int y) {
        stepper(this.left, y, "number_scale", c.numberScale() + " %", b -> b.numberScale -= 10, b -> b.numberScale += 10);
        y += ROW + 12;
        int quarter = (PANEL_WIDTH - 6) / 4;
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.own_hits"), c.numbersOwn(),
                b -> b.numbersOwn = !b.numbersOwn, this.left, y, quarter));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.other_hits"), c.numbersOthers(),
                b -> b.numbersOthers = !b.numbersOthers, this.left + quarter + 2, y, quarter));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.damage_taken"), c.playerDamage(),
                b -> b.playerDamage = !b.playerDamage, this.left + 2 * (quarter + 2), y, quarter));
        this.addRenderableWidget(toggle(Component.translatable("true_healthbar.screen.healing"), c.healing(),
                b -> b.healing = !b.healing, this.left + 3 * (quarter + 2), y, quarter));
        y += ROW + 12;
        colorBox(this.left, y, quarter, c.colorSmall(), (b, v) -> b.colorSmall = v);
        colorBox(this.left + quarter + 2, y, quarter, c.colorMedium(), (b, v) -> b.colorMedium = v);
        colorBox(this.left + 2 * (quarter + 2), y, quarter, c.colorLarge(), (b, v) -> b.colorLarge = v);
        colorBox(this.left + 3 * (quarter + 2), y, quarter, c.colorHeal(), (b, v) -> b.colorHeal = v);
    }

    /** Text field for a #RRGGBB colour; a valid colour is saved at once (the field keeps its focus). */
    private void colorBox(int x, int y, int width, String value, java.util.function.BiConsumer<HealthBarConfig.Builder, String> set) {
        EditBox box = new EditBox(this.font, x + 1, y, width - 2, 20, Component.translatable("true_healthbar.screen.colors"));
        box.setMaxLength(7);
        box.setValue(value);
        box.setResponder(text -> {
            if (DamageColors.parse(text) >= 0) {
                change(b -> set.accept(b, text));
            }
        });
        this.addRenderableWidget(box);
    }

    private static Component tabLabel(String key, boolean active) {
        return Component.translatable(key).copy().withColor(active ? 0xFFFFFF55 : 0xFFAAAAAA);
    }

    private void switchTab(boolean numbers) {
        numbersTab = numbers;
        this.rebuildWidgets();
    }

    private void stepper(int x, int y, String key, String value, Consumer<HealthBarConfig.Builder> minus,
                         Consumer<HealthBarConfig.Builder> plus) {
        this.addRenderableWidget(Button.builder(Component.literal("-"), button -> update(minus)).bounds(x, y, 20, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("true_healthbar.screen." + key, value), button -> {
        }).bounds(x + 22, y, 104, 20).build()).active = false;
        this.addRenderableWidget(Button.builder(Component.literal("+"), button -> update(plus)).bounds(x + 128, y, 20, 20).build());
    }

    private Button toggle(Component label, boolean on, Consumer<HealthBarConfig.Builder> flip, int x, int y, int width) {
        Component text = label.copy().withColor(on ? ON : OFF);
        return Button.builder(text, button -> update(flip)).bounds(x, y, width, 20).build();
    }

    /** The settings of the open tab back to the defaults. */
    private void reset() {
        ManagedConfig<HealthBarConfig> managed = TrueHealthBarClient.managedConfig();
        if (managed != null) {
            managed.save(numbersTab ? managed.get().resetNumbers() : managed.get().resetBars());
        }
        this.rebuildWidgets();
    }

    /** Saves a change and rebuilds the buttons with the new values. */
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

    /** Whether the damage numbers tab is open (client game test). */
    public static boolean numbersTabOpen() {
        return numbersTab;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(this.left - 6, this.top - 6, this.left + PANEL_WIDTH + 6, this.top + PANEL_HEIGHT, 0xC0101010);
        graphics.fill(this.left, this.previewTop, this.left + PANEL_WIDTH, this.previewTop + PREVIEW_HEIGHT, 0xFF5A7A5A);
        HealthBarConfig c = config();
        int labels = this.previewTop + PREVIEW_HEIGHT + 6 + ROW + 2;
        if (numbersTab) {
            extractNumbersPreview(graphics, c);
            graphics.text(this.font, Component.translatable("true_healthbar.screen.numbers_for"), this.left, labels, 0xFFE0E0E0, true);
            int quarter = (PANEL_WIDTH - 6) / 4;
            int y = labels + ROW + 12;
            String[] keys = {"color_small", "color_medium", "color_large", "color_heal"};
            for (int i = 0; i < keys.length; i++) {
                graphics.text(this.font, Component.translatable("true_healthbar.screen." + keys[i]), this.left + i * (quarter + 2) + 1,
                        y, 0xFFE0E0E0, true);
            }
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            return;
        }
        int centerX = this.left + PANEL_WIDTH / 2;
        int baseY = this.previewTop + PREVIEW_HEIGHT - 14;
        String text = HealthText.format(PREVIEW_HEALTH, PREVIEW_MAX, c.healthText());
        String name = c.showName() ? Component.translatable("true_healthbar.screen.preview_name").getString() : null;
        // Size, height and sideways like in the world (relative to 100 %), clipped to the preview box.
        float scale = c.scale() / 100.0F;
        graphics.enableScissor(this.left, this.previewTop, this.left + PANEL_WIDTH, this.previewTop + PREVIEW_HEIGHT);
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, baseY);
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(c.offsetX(), -c.offsetY());
        BarLayout.layout(c.barType(), PREVIEW_HEALTH, PREVIEW_MAX, c.drain() ? PREVIEW_DRAIN : PREVIEW_HEALTH, c.showBar(),
                text, name, new GuiSink(graphics, 0, 0));
        graphics.pose().popMatrix();
        graphics.disableScissor();
        int y = this.previewTop + PREVIEW_HEIGHT + 6 + 3 * ROW + 4 + ROW;
        graphics.text(this.font, Component.translatable("true_healthbar.screen.when"), this.left, y + 2, 0xFFE0E0E0, true);
        graphics.text(this.font, Component.translatable("true_healthbar.screen.who"), this.left, y + ROW + 14, 0xFFE0E0E0, true);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    /** Sample numbers: small, medium and big hit, and healing when it is on – in the chosen size and colours. */
    private void extractNumbersPreview(GuiGraphicsExtractor graphics, HealthBarConfig c) {
        String[] texts = c.healing() ? new String[]{"1.5", "7", "18", "+2"} : new String[]{"1.5", "7", "18"};
        int[] colors = {DamageColors.forDamage(1.5F, c), DamageColors.forDamage(7.0F, c), DamageColors.forDamage(18.0F, c),
                0xFF000000 | Math.max(0, DamageColors.parse(c.colorHeal()))};
        // Twice the in-world size relative to a name tag, so the preview is readable; the setting scales it.
        float scale = 2.0F * c.numberScale() / 100.0F;
        int slot = PANEL_WIDTH / texts.length;
        graphics.enableScissor(this.left, this.previewTop, this.left + PANEL_WIDTH, this.previewTop + PREVIEW_HEIGHT);
        for (int i = 0; i < texts.length; i++) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(this.left + slot * i + slot / 2.0F, this.previewTop + PREVIEW_HEIGHT / 2.0F);
            graphics.pose().scale(scale, scale);
            graphics.text(this.font, texts[i], -this.font.width(texts[i]) / 2, -4, colors[i], false);
            graphics.pose().popMatrix();
        }
        graphics.disableScissor();
    }

    /** Draws a layout in the GUI, one bar pixel = one GUI pixel. */
    private final class GuiSink implements BarLayout.Sink {
        private final GuiGraphicsExtractor graphics;
        private final int originX;
        private final int originY;

        GuiSink(GuiGraphicsExtractor graphics, int originX, int originY) {
            this.graphics = graphics;
            this.originX = originX;
            this.originY = originY;
        }

        @Override
        public void sprite(BarLayout.Texture texture, int x, int y, int width, int height, int u0, int v0, int u1, int v1, int argb) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, HealthBarRenderer.texture(texture), originX + x, originY + y,
                    u0, v0, width, height, u1 - u0, v1 - v0, texture.width, texture.height, argb);
        }

        @Override
        public void text(String text, float centerX, float top, float scale, int argb) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(originX + centerX, originY + top);
            graphics.pose().scale(scale, scale);
            graphics.text(HealthBarScreen.this.font, text, -HealthBarScreen.this.font.width(text) / 2, 0, argb, true);
            graphics.pose().popMatrix();
        }
    }
}
