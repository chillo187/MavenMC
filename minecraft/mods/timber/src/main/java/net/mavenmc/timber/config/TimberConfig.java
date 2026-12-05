package net.mavenmc.timber.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigMigration;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Settings of True Timber, stored in {@code config/true_timber.json}. On a dedicated server the server's
 * file applies to everyone.
 *
 * @param enabled           True Timber is active (off: trees are chopped log by log like in vanilla)
 * @param fellingMode       how a tree comes down
 * @param sneakMode         what sneaking does
 * @param requireAxe        only axes fell trees (otherwise any tool or the hand)
 * @param damagePerLog      the axe loses one durability point per felled log (otherwise one per tree)
 * @param slowBigTrees      chopping takes as long as breaking all logs of the trunk at the chopped height
 *                          (1x1 trunk: one log, 2x2 trunk: four logs); needs True Timber on the client
 * @param breakLeaves       the leaves of a felled tree break at once (otherwise they decay naturally)
 * @param replant           a sapling of the same kind is planted where the trunk stood
 * @param dropsAtPlayer     drops appear at the player's feet (otherwise where the logs were)
 * @param protectPlacedLogs logs placed by players are never felled
 * @param maxLogs           bigger trees are not felled (only the chopped log breaks)
 */
public record TimberConfig(boolean enabled, FellingMode fellingMode, SneakMode sneakMode, boolean requireAxe, boolean damagePerLog,
                           boolean slowBigTrees, boolean breakLeaves, boolean replant, boolean dropsAtPlayer,
                           boolean protectPlacedLogs, int maxLogs) {
    public enum FellingMode {
        /** The whole tree breaks at once (default). */
        INSTANT,
        /** Each chop removes the top log; the tree sinks until the last log is chopped. */
        SHIFT_DOWN,
        /** The tree tips over, hits the ground and breaks apart. */
        FALL
    }

    public enum SneakMode {
        /** Sneaking chops only one log (default). */
        SNEAK_FOR_SINGLE_LOG,
        /** Only sneaking fells the whole tree. */
        SNEAK_FOR_WHOLE_TREE
    }

    public static final String MOD_ID = "true_timber";
    public static final TimberConfig DEFAULTS = new TimberConfig(true, FellingMode.INSTANT, SneakMode.SNEAK_FOR_SINGLE_LOG,
            true, true, true, true, false, false, true, 256);

    public static final Codec<TimberConfig> CODEC = RecordCodecBuilder.<TimberConfig>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "enabled", DEFAULTS.enabled()).forGetter(TimberConfig::enabled),
            ConfigField.of(ConfigField.enumCodec(FellingMode.class), "fellingMode", DEFAULTS.fellingMode()).forGetter(TimberConfig::fellingMode),
            ConfigField.of(ConfigField.enumCodec(SneakMode.class), "sneakMode", DEFAULTS.sneakMode()).forGetter(TimberConfig::sneakMode),
            ConfigField.of(Codec.BOOL, "requireAxe", DEFAULTS.requireAxe()).forGetter(TimberConfig::requireAxe),
            ConfigField.of(Codec.BOOL, "damagePerLog", DEFAULTS.damagePerLog()).forGetter(TimberConfig::damagePerLog),
            ConfigField.of(Codec.BOOL, "slowBigTrees", DEFAULTS.slowBigTrees()).forGetter(TimberConfig::slowBigTrees),
            ConfigField.of(Codec.BOOL, "breakLeaves", DEFAULTS.breakLeaves()).forGetter(TimberConfig::breakLeaves),
            ConfigField.of(Codec.BOOL, "replant", DEFAULTS.replant()).forGetter(TimberConfig::replant),
            ConfigField.of(Codec.BOOL, "dropsAtPlayer", DEFAULTS.dropsAtPlayer()).forGetter(TimberConfig::dropsAtPlayer),
            ConfigField.of(Codec.BOOL, "protectPlacedLogs", DEFAULTS.protectPlacedLogs()).forGetter(TimberConfig::protectPlacedLogs),
            ConfigField.of(Codec.intRange(8, 2048), "maxLogs", DEFAULTS.maxLogs()).forGetter(TimberConfig::maxLogs)
    ).apply(instance, TimberConfig::new));

    /**
     * Schema 2 (2026-12-02): replanting became opt-in. Files of schema 1 wrote the old default "replant: true"
     * automatically, so the migration switches it off.
     */
    public static final ConfigSpec<TimberConfig> SPEC = new ConfigSpec<>(MOD_ID, 2, CODEC, DEFAULTS, List.of(
            new ConfigMigration(1, json -> {
                json.addProperty("replant", false);
                return json;
            })));

    public static final SettingsSchema<TimberConfig> SETTINGS = SettingsSchema.builder(TimberConfig.class)
            .category("felling")
            .toggle("enabled", TimberConfig::enabled, TimberConfig::withEnabled)
            .choice("fellingMode", FellingMode.class, TimberConfig::fellingMode, TimberConfig::withFellingMode)
            .choice("sneakMode", SneakMode.class, TimberConfig::sneakMode, TimberConfig::withSneakMode)
            .toggle("slowBigTrees", TimberConfig::slowBigTrees, TimberConfig::withSlowBigTrees)
            .toggle("breakLeaves", TimberConfig::breakLeaves, TimberConfig::withBreakLeaves)
            .toggle("replant", TimberConfig::replant, TimberConfig::withReplant)
            .toggle("dropsAtPlayer", TimberConfig::dropsAtPlayer, TimberConfig::withDropsAtPlayer)
            .category("tools")
            .toggle("requireAxe", TimberConfig::requireAxe, TimberConfig::withRequireAxe)
            .toggle("damagePerLog", TimberConfig::damagePerLog, TimberConfig::withDamagePerLog)
            .category("limits")
            .toggle("protectPlacedLogs", TimberConfig::protectPlacedLogs, TimberConfig::withProtectPlacedLogs)
            .intRange("maxLogs", 8, 2048, TimberConfig::maxLogs, TimberConfig::withMaxLogs)
            .build();

    public TimberConfig withEnabled(boolean v) {
        return new TimberConfig(v, fellingMode, sneakMode, requireAxe, damagePerLog, slowBigTrees, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withFellingMode(FellingMode v) {
        return new TimberConfig(enabled, v, sneakMode, requireAxe, damagePerLog, slowBigTrees, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withSneakMode(SneakMode v) {
        return new TimberConfig(enabled, fellingMode, v, requireAxe, damagePerLog, slowBigTrees, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withRequireAxe(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, v, damagePerLog, slowBigTrees, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withDamagePerLog(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, v, slowBigTrees, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withSlowBigTrees(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, damagePerLog, v, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withBreakLeaves(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, damagePerLog, slowBigTrees, v, replant, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withReplant(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, damagePerLog, slowBigTrees, breakLeaves, v, dropsAtPlayer, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withDropsAtPlayer(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, damagePerLog, slowBigTrees, breakLeaves, replant, v, protectPlacedLogs, maxLogs);
    }

    public TimberConfig withProtectPlacedLogs(boolean v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, damagePerLog, slowBigTrees, breakLeaves, replant, dropsAtPlayer, v, maxLogs);
    }

    public TimberConfig withMaxLogs(int v) {
        return new TimberConfig(enabled, fellingMode, sneakMode, requireAxe, damagePerLog, slowBigTrees, breakLeaves, replant, dropsAtPlayer, protectPlacedLogs, v);
    }
}
