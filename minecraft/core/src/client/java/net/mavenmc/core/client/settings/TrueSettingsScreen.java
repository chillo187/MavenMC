package net.mavenmc.core.client.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.core.settings.Setting;
import net.mavenmc.core.TrueCore;
import net.mavenmc.core.settings.SettingTexts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The unified True settings screen, generated from a mod's {@link ManagedConfig} and its settings schema.
 * Part of True Core (since 0.4.0) so every True mod has it – True ModMenu and the Mod Menu mod both open it.
 *
 * <p>Edits change a draft; the draft is checked with the config codec after every change and saved when the
 * screen is closed ("Done" or Escape). An invalid draft is never saved: closing asks whether to discard it.
 * Each setting has a reset button; "Reset all" asks for confirmation. Settings that only apply after a restart
 * are marked with {@code *}; a banner appears as soon as such a setting differs from the startup value.
 *
 * @param <T> type of the config object
 */
public final class TrueSettingsScreen<T> extends Screen {
    private static final int RESTART_COLOR = 0xFFFFD166;
    private static final int ERROR_COLOR = 0xFFFF6B6B;
    private static final int HINT_COLOR = 0xFF9AA1AE;
    private static final int LIST_TOP = 40;

    private final Screen parent;
    private final ManagedConfig<T> config;
    private final boolean hasRestartSettings;
    private T draft;
    /** Config when the screen was opened; only settings changed since then are written back on close. */
    private final T original;
    private String error;
    private SettingsList list;
    private Button resetAllButton;

    private TrueSettingsScreen(Screen parent, ManagedConfig<T> config, Component modName) {
        super(Component.translatable("true_core.settings.title", modName));
        this.parent = parent;
        this.config = config;
        this.draft = config.get();
        this.original = this.draft;
        this.hasRestartSettings = config.schema().settings().stream().anyMatch(Setting::requiresRestart);
    }

    /** Settings screen for the given config; returns to {@code parent} when closed. */
    public static Screen create(Screen parent, ManagedConfig<?> config) {
        return createTyped(parent, config);
    }

    private static <T> Screen createTyped(Screen parent, ManagedConfig<T> config) {
        Component name = FabricLoader.getInstance().getModContainer(config.modId())
                .map(mod -> (Component) Component.literal(mod.getMetadata().getName()))
                .orElse(Component.literal(config.modId()));
        return new TrueSettingsScreen<>(parent, config, name);
    }

    @Override
    protected void init() {
        int listHeight = this.height - LIST_TOP - 36;
        this.list = this.addRenderableWidget(new SettingsList(this.minecraft, this.width, listHeight, LIST_TOP));
        this.resetAllButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("true_core.settings.reset_all"), button -> this.confirmResetAll())
                .bounds(this.width / 2 - 155, this.height - 28, 150, 20)
                .build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 + 5, this.height - 28, 150, 20)
                .build());
        this.rebuildEntries(false);
        this.updateState();
    }

    // ---- draft handling ----

    private void update(T newDraft) {
        this.draft = newDraft;
        this.updateState();
    }

    private void updateState() {
        this.error = this.config.validate(this.draft).orElse(null);
        if (this.resetAllButton != null) {
            this.resetAllButton.active = !this.config.schema().changed(this.draft, this.config.defaults()).isEmpty();
        }
    }

    private void reset(Setting<T> setting) {
        this.update(setting.copyFrom(this.draft, this.config.defaults()));
        this.rebuildEntries(true);
    }

    private void confirmResetAll() {
        this.minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                this.draft = this.config.schema().resetAll(this.draft, this.config.defaults());
            }
            this.minecraft.gui.setScreen(this);
        }, Component.translatable("true_core.settings.reset_all.title"),
                Component.translatable("true_core.settings.reset_all.message")));
    }

    @Override
    public void onClose() {
        if (this.error != null) {
            this.minecraft.gui.setScreen(new ConfirmScreen(discard -> this.minecraft.gui.setScreen(discard ? this.parent : this),
                    Component.translatable("true_core.settings.invalid.title"),
                    Component.translatable("true_core.settings.invalid.message", this.error)));
            return;
        }
        List<Setting<T>> changed = this.config.schema().changed(this.draft, this.original);
        if (!changed.isEmpty()) {
            // Apply only what was changed here onto the current config, so changes made meanwhile elsewhere
            // (e.g. in a screen opened from an action button, or by a command) are kept.
            T merged = this.config.get();
            for (Setting<T> setting : changed) {
                merged = setting.copyFrom(merged, this.draft);
            }
            this.config.save(merged).ifPresent(reason ->
                    TrueCore.LOGGER.error("Cannot save settings of {}: {}", this.config.modId(), reason));
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    // ---- list building ----

    private void rebuildEntries(boolean keepScroll) {
        double scroll = this.list.scrollAmount();
        List<SettingsList.Entry> entries = new ArrayList<>();
        int controlWidth = Math.min(150, (this.list.getRowWidth() - SettingsList.RESET_WIDTH - 8) / 2);
        for (Map.Entry<String, List<Setting<T>>> category : this.config.schema().byCategory().entrySet()) {
            entries.add(new SettingsList.CategoryEntry(this.font, Component.translatableWithFallback(
                    SettingTexts.categoryKey(this.config.modId(), category.getKey()),
                    SettingTexts.humanize(category.getKey())).withStyle(ChatFormatting.BOLD)));
            for (Setting<T> setting : category.getValue()) {
                entries.add(this.entryFor(setting, controlWidth));
            }
        }
        this.list.replaceEntries(entries);
        this.list.setScrollAmount(keepScroll ? scroll : 0);
    }

    private SettingsList.SettingEntry entryFor(Setting<T> setting, int width) {
        Component label = this.label(setting);
        AbstractWidget control = this.control(setting, width, label);
        control.setTooltip(this.tooltip(setting));
        Button reset = Button.builder(Component.translatable("true_core.settings.reset"), button -> this.reset(setting))
                .size(SettingsList.RESET_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("true_core.settings.reset.tooltip")))
                .build();
        return new SettingsList.SettingEntry(this.font, label, setting.requiresRestart(), control, reset,
                () -> setting.differs(this.draft, this.config.defaults()),
                () -> this.config.restartPending(setting, this.draft));
    }

    private Component label(Setting<T> setting) {
        return Component.translatableWithFallback(SettingTexts.labelKey(this.config.modId(), setting.key()),
                SettingTexts.humanize(setting.key()));
    }

    private Tooltip tooltip(Setting<T> setting) {
        String key = SettingTexts.tooltipKey(this.config.modId(), setting.key());
        MutableComponent text = Component.empty();
        if (Language.getInstance().has(key)) {
            text.append(Component.translatable(key));
        }
        if (setting.requiresRestart()) {
            if (!text.getSiblings().isEmpty()) {
                text.append("\n");
            }
            text.append(Component.translatable("true_core.settings.restart_hint").withStyle(ChatFormatting.YELLOW));
        }
        return text.getSiblings().isEmpty() ? null : Tooltip.create(text);
    }

    private AbstractWidget control(Setting<T> setting, int width, Component label) {
        return switch (setting) {
            case Setting.Toggle<T> toggle -> CycleButton.booleanBuilder(
                            Component.translatable("options.on"), Component.translatable("options.off"), toggle.get(this.draft))
                    .displayOnlyValue()
                    .create(0, 0, width, 20, label, (button, value) -> this.update(toggle.with(this.draft, value)));
            case Setting.IntRange<T> range -> new IntSlider(width, label, range.min(), range.max(), range.get(this.draft),
                    value -> this.update(range.with(this.draft, value)));
            case Setting.Choice<T, ?> choice -> this.choiceButton(choice, width, label);
            case Setting.Text<T> text -> {
                EditBox box = new EditBox(this.font, 0, 0, width, 20, label);
                box.setMaxLength(text.maxLength());
                box.setValue(text.get(this.draft));
                box.setResponder(value -> this.update(text.with(this.draft, value)));
                yield box;
            }
            case Setting.Action<T> action -> Button.builder(label, button -> action.run()).width(width).build();
        };
    }

    private <E extends Enum<E>> AbstractWidget choiceButton(Setting.Choice<T, E> choice, int width, Component label) {
        E[] values = choice.values().getFirst().getDeclaringClass().getEnumConstants();
        return CycleButton.builder((E value) -> (Component) Component.translatableWithFallback(
                                SettingTexts.valueKey(this.config.modId(), choice.key(), value), SettingTexts.humanize(value.name())),
                        choice.get(this.draft))
                .withValues(values)
                .displayOnlyValue()
                .create(0, 0, width, 20, label, (button, value) -> this.update(choice.with(this.draft, value)));
    }

    // ---- rendering ----

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFFFF);
        if (this.config.restartRequired(this.draft)) {
            graphics.centeredText(this.font, Component.translatable("true_core.settings.restart_banner"), this.width / 2, 20, RESTART_COLOR);
        } else if (this.hasRestartSettings) {
            graphics.centeredText(this.font, Component.translatable("true_core.settings.restart_legend"), this.width / 2, 20, HINT_COLOR);
        }
        if (this.error != null) {
            String message = Component.translatable("true_core.settings.invalid", this.error).getString();
            graphics.centeredText(this.font, this.font.plainSubstrByWidth(message, this.width - 20), this.width / 2, 30, ERROR_COLOR);
        }
    }

    /** Slider for whole numbers; shows the current value. */
    private static final class IntSlider extends AbstractSliderButton {
        private final int min;
        private final int max;
        private final IntConsumer onChange;

        IntSlider(int width, Component label, int min, int max, int initial, IntConsumer onChange) {
            super(0, 0, width, 20, label, max == min ? 0.0 : (double) (initial - min) / (max - min));
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            this.updateMessage();
        }

        private int current() {
            return this.min + (int) Math.round(this.value * (this.max - this.min));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal(Integer.toString(this.current())));
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(this.current());
        }
    }
}
