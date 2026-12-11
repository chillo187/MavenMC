package net.mavenmc.essentials.client.beam;

import java.util.Locale;
import java.util.Map;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamColorSource;
import net.mavenmc.essentials.config.BeamMode;
import net.mavenmc.essentials.config.BeamSettings;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Which dropped item gets which loot beam colour (package G3, port of Loot Beams by Vitral). Tiers: 1 useful (green),
 * 2 rare (blue), 3 epic (purple), 4 legendary (orange); the item table first, then the game's rarity, enchanted items at
 * least rare. A coloured name (anvil, other mods) on an ordinary item gives its colour.
 */
public final class Beams {
    /** Default tier colours, index = tier (0 = white beam of "every item"). */
    static final int[] DEFAULT_TIERS = {0xFFFFFF, 0x4CFF4C, 0x3FA9FF, 0xB65CFF, 0xFFA01F};

    private Beams() {
    }

    /** Result of {@link #look}: colour (ARGB, 0 = no beam) and tier (0 = white beam of "every item"). */
    public record Look(int color, int tier) {
        static final Look NONE = new Look(0, 0);
    }

    /** Colour of the beam of {@code stack} at the given squared distance from the camera, or 0 for none. */
    public static int colourFor(ItemStack stack, double distanceSq) {
        return look(stack, distanceSq).color();
    }

    public static Look look(ItemStack stack, double distanceSq) {
        EssentialsConfig config = TrueEssentialsClient.CONFIG.get();
        BeamSettings settings = config.beams();
        if (!settings.enabled() || stack.isEmpty() || distanceSq > (double) settings.range() * settings.range()) {
            return Look.NONE;
        }
        BeamTable table = BeamTable.of(config.beamItems());
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (table.never().contains(id)) {
            return Look.NONE;
        }
        TextColor named = stack.getHoverName().getStyle().getColor();
        if (named != null && stack.getRarity() == Rarity.COMMON && !stack.isEnchanted()) {
            return new Look(opaque(named.getValue()), 1);
        }
        BeamTable.Entry entry = table.items().get(id);
        if (entry == null) {
            String path = id.substring(id.indexOf(':') + 1);
            for (Map.Entry<String, BeamTable.Entry> prefix : table.prefixes()) {
                if (path.startsWith(prefix.getKey())) {
                    entry = prefix.getValue();
                    break;
                }
            }
        }
        if (entry != null && entry.tier() == 0 && !entry.itemColour()) {
            return new Look(opaque(entry.color()), 1);
        }
        boolean itemColour = entry != null && entry.itemColour();
        Rarity rarity = stack.getRarity();
        int tier = Math.max(entry == null ? 0 : entry.tier(),
                rarity == Rarity.EPIC ? 3 : rarity == Rarity.RARE ? 2 : rarity == Rarity.UNCOMMON ? 1 : 0);
        if (stack.isEnchanted()) {
            tier = Math.max(tier, 2);
        }
        int color;
        if (tier > 0) {
            color = table.tierColors()[tier];
        } else if (itemColour || settings.mode() == BeamMode.ALL) {
            color = table.tierColors()[0];
        } else {
            return Look.NONE;
        }
        if (itemColour || settings.colorSource() == BeamColorSource.ITEM) {
            color = ItemColour.of(stack, color);
        }
        return new Look(opaque(color), tier);
    }

    /** 1 to 4 for useful, rare, epic, legendary; 0 for anything else. */
    static int tierOf(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "useful" -> 1;
            case "rare" -> 2;
            case "epic" -> 3;
            case "legendary" -> 4;
            default -> 0;
        };
    }

    /** {@code #RRGGBB} (or {@code RRGGBB}) as RGB, or {@code fallback}. */
    public static int parseColor(String value, int fallback) {
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (hex.length() != 6) {
            return fallback;
        }
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static int opaque(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }
}
