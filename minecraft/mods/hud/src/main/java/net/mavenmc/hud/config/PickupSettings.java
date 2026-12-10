package net.mavenmc.hud.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Settings of the Pick-up Notifier module. Options and defaults follow the reference mod Pick Up Notifier
 * (spec TRUE_HUD_INSPECTOR_PICKUPS, section 2.1).
 *
 * @param items             picked-up items are listed
 * @param experience        picked-up experience is listed (as value)
 * @param arrows            picked-up arrows and tridents are listed
 * @param disableInCreative nothing is listed in creative mode
 * @param hiddenItems       items never listed, separated by commas: item ids ("minecraft:dirt"), item tags
 *                          ("#minecraft:logs") or whole mods ("@create") – tag and mod filters from Loot Journal
 * @param showIcon          the item icon is shown
 * @param showName          the item name is shown
 * @param amount            how the amount is shown
 * @param showSingleCount   the amount is also shown when it is 1
 * @param inventoryTotal    the number of this item in the inventory is shown
 * @param rarityColor       the name has the colour of the item rarity
 * @param background        background behind each entry
 * @param combine           when two pick-ups of the same item become one entry
 * @param displayTicks      how long an entry stays (ticks, 20 = 1 s)
 * @param fadeOut           entries slide out and fade instead of vanishing
 * @param journal           extra options taken from Loot Journal (package P2)
 */
public record PickupSettings(boolean items, boolean experience, boolean arrows, boolean disableInCreative,
                             String hiddenItems, boolean showIcon, boolean showName, AmountStyle amount,
                             boolean showSingleCount, boolean inventoryTotal, boolean rarityColor,
                             Background background, Combine combine, int displayTicks, boolean fadeOut,
                             JournalOptions journal) {
    public enum AmountStyle {
        /** Amount as text after the name, e.g. "Oak Log x5" (Pick Up Notifier default). */
        TEXT,
        /** Amount as number on the icon, like in the inventory. */
        SPRITE,
        /** Both. */
        BOTH,
        /** No amount. */
        OFF
    }

    public enum Background {
        NONE,
        /** Dark box like the chat (Pick Up Notifier default). */
        CHAT,
        /** Frame like an item tooltip. */
        TOOLTIP
    }

    public enum Combine {
        /** Same item always one entry. */
        ALWAYS,
        /** Same item one entry, except items with a custom name (Pick Up Notifier default). */
        EXCLUDE_NAMED,
        /** Every pick-up its own entry. */
        NEVER
    }

    /**
     * Options from Loot Journal (spec section 3). In their own record because a config record holds at most 16
     * fields.
     *
     * @param pulse        an entry briefly grows when it gets more
     * @param variousLimit when more than this many new entries arrive at once, the rest go into one "Various items"
     *                     entry (0 = off)
     * @param shortNumbers 1000 is shown as 1K, 1500000 as 1.5M
     * @param hideCommon   items of the rarity "common" are not listed
     */
    public record JournalOptions(boolean pulse, int variousLimit, boolean shortNumbers, boolean hideCommon) {
        public static final int MAX_VARIOUS = 16;
        public static final JournalOptions DEFAULTS = new JournalOptions(true, 6, true, false);

        public static final Codec<JournalOptions> CODEC = RecordCodecBuilder.<JournalOptions>create(instance -> instance.group(
                ConfigField.of(Codec.BOOL, "pulse", DEFAULTS.pulse()).forGetter(JournalOptions::pulse),
                ConfigField.of(Codec.intRange(0, MAX_VARIOUS), "variousLimit", DEFAULTS.variousLimit()).forGetter(JournalOptions::variousLimit),
                ConfigField.of(Codec.BOOL, "shortNumbers", DEFAULTS.shortNumbers()).forGetter(JournalOptions::shortNumbers),
                ConfigField.of(Codec.BOOL, "hideCommon", DEFAULTS.hideCommon()).forGetter(JournalOptions::hideCommon)
        ).apply(instance, JournalOptions::new));

        public JournalOptions withPulse(boolean v) { return new JournalOptions(v, variousLimit, shortNumbers, hideCommon); }
        public JournalOptions withVariousLimit(int v) { return new JournalOptions(pulse, v, shortNumbers, hideCommon); }
        public JournalOptions withShortNumbers(boolean v) { return new JournalOptions(pulse, variousLimit, v, hideCommon); }
        public JournalOptions withHideCommon(boolean v) { return new JournalOptions(pulse, variousLimit, shortNumbers, v); }
    }

    public static final int MIN_TICKS = 20;
    public static final int MAX_TICKS = 600;
    public static final int MAX_HIDDEN_LENGTH = 1000;

    public static final PickupSettings DEFAULTS = new PickupSettings(true, true, true, false, "", true, true,
            AmountStyle.TEXT, true, false, true, Background.CHAT, Combine.EXCLUDE_NAMED, 80, true, JournalOptions.DEFAULTS);

    public static final Codec<PickupSettings> CODEC = RecordCodecBuilder.<PickupSettings>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "items", DEFAULTS.items()).forGetter(PickupSettings::items),
            ConfigField.of(Codec.BOOL, "experience", DEFAULTS.experience()).forGetter(PickupSettings::experience),
            ConfigField.of(Codec.BOOL, "arrows", DEFAULTS.arrows()).forGetter(PickupSettings::arrows),
            ConfigField.of(Codec.BOOL, "disableInCreative", DEFAULTS.disableInCreative()).forGetter(PickupSettings::disableInCreative),
            ConfigField.of(Codec.string(0, MAX_HIDDEN_LENGTH), "hiddenItems", DEFAULTS.hiddenItems()).forGetter(PickupSettings::hiddenItems),
            ConfigField.of(Codec.BOOL, "showIcon", DEFAULTS.showIcon()).forGetter(PickupSettings::showIcon),
            ConfigField.of(Codec.BOOL, "showName", DEFAULTS.showName()).forGetter(PickupSettings::showName),
            ConfigField.of(ConfigField.enumCodec(AmountStyle.class), "amount", DEFAULTS.amount()).forGetter(PickupSettings::amount),
            ConfigField.of(Codec.BOOL, "showSingleCount", DEFAULTS.showSingleCount()).forGetter(PickupSettings::showSingleCount),
            ConfigField.of(Codec.BOOL, "inventoryTotal", DEFAULTS.inventoryTotal()).forGetter(PickupSettings::inventoryTotal),
            ConfigField.of(Codec.BOOL, "rarityColor", DEFAULTS.rarityColor()).forGetter(PickupSettings::rarityColor),
            ConfigField.of(ConfigField.enumCodec(Background.class), "background", DEFAULTS.background()).forGetter(PickupSettings::background),
            ConfigField.of(ConfigField.enumCodec(Combine.class), "combine", DEFAULTS.combine()).forGetter(PickupSettings::combine),
            ConfigField.of(Codec.intRange(MIN_TICKS, MAX_TICKS), "displayTicks", DEFAULTS.displayTicks()).forGetter(PickupSettings::displayTicks),
            ConfigField.of(Codec.BOOL, "fadeOut", DEFAULTS.fadeOut()).forGetter(PickupSettings::fadeOut),
            ConfigField.of(JournalOptions.CODEC, "journal", DEFAULTS.journal()).forGetter(PickupSettings::journal)
    ).apply(instance, PickupSettings::new));

    public PickupSettings withItems(boolean v) { return new PickupSettings(v, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withExperience(boolean v) { return new PickupSettings(items, v, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withArrows(boolean v) { return new PickupSettings(items, experience, v, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withDisableInCreative(boolean v) { return new PickupSettings(items, experience, arrows, v, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withHiddenItems(String v) { return new PickupSettings(items, experience, arrows, disableInCreative, v, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withShowIcon(boolean v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, v, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withShowName(boolean v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, v, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withAmount(AmountStyle v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, v, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withShowSingleCount(boolean v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, v, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withInventoryTotal(boolean v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, v, rarityColor, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withRarityColor(boolean v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, v, background, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withBackground(Background v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, v, combine, displayTicks, fadeOut, journal); }
    public PickupSettings withCombine(Combine v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, v, displayTicks, fadeOut, journal); }
    public PickupSettings withDisplayTicks(int v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, v, fadeOut, journal); }
    public PickupSettings withJournal(JournalOptions v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, fadeOut, v); }
    public PickupSettings withFadeOut(boolean v) { return new PickupSettings(items, experience, arrows, disableInCreative, hiddenItems, showIcon, showName, amount, showSingleCount, inventoryTotal, rarityColor, background, combine, displayTicks, v, journal); }
}
