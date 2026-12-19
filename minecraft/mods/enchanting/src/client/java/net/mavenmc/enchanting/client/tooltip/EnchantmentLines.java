package net.mavenmc.enchanting.client.tooltip;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.config.DescriptionMode;
import net.mavenmc.enchanting.config.EnchantingConfig;
import net.mavenmc.enchanting.describe.DescriptionText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Wraps the tooltip consumer of one {@code ItemEnchantments.addToTooltip} call (spec 3.1). Vanilla builds
 * each enchantment name and hands it to the consumer right away; {@link #name} runs in between, so the
 * description lines can follow directly under the name they belong to.
 */
public final class EnchantmentLines implements Consumer<Component> {
    /** Enchantments without a description, logged only once per game session. */
    private static final Set<String> MISSING = new HashSet<>();

    private final Consumer<Component> delegate;
    private final EnchantingConfig config;
    private final boolean shiftDown;
    private Holder<Enchantment> pending;
    private boolean pendingShown;
    private boolean waitedForShift;

    public EnchantmentLines(Consumer<Component> delegate) {
        this.delegate = delegate;
        this.config = TrueEnchanting.config();
        this.shiftDown = Minecraft.getInstance().hasShiftDown();
    }

    /** Called with each enchantment before vanilla passes its name on; remembers it for {@link #accept}. */
    public void name(Holder<Enchantment> enchantment, boolean book) {
        DescriptionMode mode = config.descriptionsFor(book);
        pending = enchantment;
        pendingShown = mode.shows(shiftDown);
        waitedForShift |= mode.waitsForShift(shiftDown);
    }

    @Override
    public void accept(Component line) {
        delegate.accept(pending != null ? NameStyle.style(pending, line, config.nameIcons(), config.nameColors()) : line);
        if (pending != null) {
            Holder<Enchantment> enchantment = pending;
            pending = null;
            if (pendingShown) {
                descriptionLines(enchantment).forEach(delegate);
            }
        }
    }

    /** Adds the Shift hint once, after all enchantments, if descriptions were hidden only for lack of Shift. */
    public void finish() {
        if (waitedForShift && config.shiftHint()) {
            MutableComponent hint = Component.translatable("true_enchanting.tooltip.shift_hint");
            delegate.accept(hint.withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** The description of an enchantment as dark grey, indented tooltip lines (empty when it has none). */
    public static List<Component> descriptionLines(Holder<Enchantment> enchantment) {
        List<Component> lines = new ArrayList<>();
        description(enchantment).ifPresent(text -> {
            for (String part : DescriptionText.wrap(text, DescriptionText.LINE_LENGTH)) {
                lines.add(Component.literal("  " + part).withStyle(ChatFormatting.DARK_GRAY));
            }
        });
        return lines;
    }

    private static Optional<String> description(Holder<Enchantment> enchantment) {
        String nameKey = nameKey(enchantment);
        if (nameKey == null) {
            return Optional.empty();
        }
        Language language = Language.getInstance();
        for (String key : DescriptionText.candidates(nameKey)) {
            if (language.has(key)) {
                return Optional.of(language.getOrDefault(key));
            }
        }
        if (MISSING.add(nameKey)) {
            TrueEnchanting.LOGGER.info("[{}] No description for {}", TrueEnchanting.MOD_ID, nameKey);
        }
        return Optional.empty();
    }

    private static String nameKey(Holder<Enchantment> enchantment) {
        if (enchantment.value().description().getContents() instanceof TranslatableContents translatable) {
            return translatable.getKey();
        }
        return enchantment.unwrapKey()
                .map(key -> DescriptionText.nameKey(key.identifier().getNamespace(), key.identifier().getPath()))
                .orElse(null);
    }
}
