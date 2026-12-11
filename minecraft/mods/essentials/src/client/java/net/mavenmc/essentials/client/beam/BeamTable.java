package net.mavenmc.essentials.client.beam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.mavenmc.essentials.config.BeamItems;

/**
 * The item table of the loot beams, parsed once per config change (Vitral parses the strings on every item and frame).
 *
 * @param tierColors colour of tier 0 (white, "every item") to 4 (legendary)
 * @param items      item id → entry
 * @param prefixes   item path prefix → entry, in config order
 * @param never      item ids without a beam
 */
record BeamTable(int[] tierColors, Map<String, Entry> items, List<Map.Entry<String, Entry>> prefixes, Set<String> never) {
    /** One table entry: a tier (1 to 4), the item's own colour, or a fixed colour. */
    record Entry(int tier, boolean itemColour, int color) {
        static final Entry ITEM_COLOUR = new Entry(0, true, 0);

        static Entry parse(String value) {
            if (value == null) {
                return null;
            }
            if (value.startsWith("#")) {
                return new Entry(0, false, Beams.parseColor(value, 0xFFFFFF));
            }
            if ("item".equalsIgnoreCase(value)) {
                return ITEM_COLOUR;
            }
            return new Entry(Beams.tierOf(value), false, 0);
        }
    }

    private static BeamItems parsedFrom;
    private static BeamTable parsed;

    /** The table of {@code items}; parsed again only when the settings changed. */
    static BeamTable of(BeamItems items) {
        if (items != parsedFrom) {
            Map<String, Entry> byId = new HashMap<>();
            items.items().forEach((id, value) -> byId.put(id, Entry.parse(value)));
            List<Map.Entry<String, Entry>> prefixes = items.prefixes().entrySet().stream()
                    .map(e -> Map.entry(e.getKey(), Entry.parse(e.getValue()))).toList();
            int[] colors = {0xFFFFFF, Beams.parseColor(items.usefulColor(), Beams.DEFAULT_TIERS[1]),
                Beams.parseColor(items.rareColor(), Beams.DEFAULT_TIERS[2]), Beams.parseColor(items.epicColor(), Beams.DEFAULT_TIERS[3]),
                Beams.parseColor(items.legendaryColor(), Beams.DEFAULT_TIERS[4])};
            parsed = new BeamTable(colors, Map.copyOf(byId), prefixes, Set.copyOf(items.never()));
            parsedFrom = items;
        }
        return parsed;
    }
}
