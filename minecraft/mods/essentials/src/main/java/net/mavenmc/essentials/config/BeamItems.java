package net.mavenmc.essentials.config;

import java.util.List;
import java.util.Map;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Loot beams (package G3): tier colours and which items get which tier.
 *
 * @param usefulColor colour of tier 1 (useful)
 * @param rareColor colour of tier 2 (rare)
 * @param epicColor colour of tier 3 (epic)
 * @param legendaryColor colour of tier 4 (legendary)
 * @param items item id → useful, rare, epic, legendary, item (own colour) or #RRGGBB
 * @param prefixes item path prefix → tier, for families (music_disc…)
 * @param never item ids that never get a beam
 */
public record BeamItems(String usefulColor,
        String rareColor,
        String epicColor,
        String legendaryColor,
        Map<String, String> items,
        Map<String, String> prefixes,
        List<String> never) {
    public static final BeamItems DEFAULTS = new BeamItems("#4CFF4C", "#3FA9FF", "#B65CFF", "#FFA01F", BeamDefaults.items(), BeamDefaults.prefixes(), List.of());

    static final MapCodec<BeamItems> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.STRING, "usefulColor", DEFAULTS.usefulColor).forGetter(BeamItems::usefulColor),
            ConfigField.of(Codec.STRING, "rareColor", DEFAULTS.rareColor).forGetter(BeamItems::rareColor),
            ConfigField.of(Codec.STRING, "epicColor", DEFAULTS.epicColor).forGetter(BeamItems::epicColor),
            ConfigField.of(Codec.STRING, "legendaryColor", DEFAULTS.legendaryColor).forGetter(BeamItems::legendaryColor),
            ConfigField.of(Codec.unboundedMap(Codec.STRING, Codec.STRING), "items", DEFAULTS.items).forGetter(BeamItems::items),
            ConfigField.of(Codec.unboundedMap(Codec.STRING, Codec.STRING), "prefixes", DEFAULTS.prefixes).forGetter(BeamItems::prefixes),
            ConfigField.of(Codec.STRING.listOf(), "never", DEFAULTS.never).forGetter(BeamItems::never)
    ).apply(instance, BeamItems::new));

    public BeamItems withUsefulColor(String value) {
        return new BeamItems(value, rareColor, epicColor, legendaryColor, items, prefixes, never);
    }

    public BeamItems withRareColor(String value) {
        return new BeamItems(usefulColor, value, epicColor, legendaryColor, items, prefixes, never);
    }

    public BeamItems withEpicColor(String value) {
        return new BeamItems(usefulColor, rareColor, value, legendaryColor, items, prefixes, never);
    }

    public BeamItems withLegendaryColor(String value) {
        return new BeamItems(usefulColor, rareColor, epicColor, value, items, prefixes, never);
    }

    public BeamItems withItems(Map<String, String> value) {
        return new BeamItems(usefulColor, rareColor, epicColor, legendaryColor, value, prefixes, never);
    }

    public BeamItems withPrefixes(Map<String, String> value) {
        return new BeamItems(usefulColor, rareColor, epicColor, legendaryColor, items, value, never);
    }

    public BeamItems withNever(List<String> value) {
        return new BeamItems(usefulColor, rareColor, epicColor, legendaryColor, items, prefixes, value);
    }
}
