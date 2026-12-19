package net.mavenmc.enchanting.client.tooltip;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Icons and colours in enchantment names (spec 3.1, E10, owner decision 2026-12-19): a small item icon in front of
 * each name and a theme colour, like Enchant Icons. Icons are glyphs of the default font
 * (assets/minecraft/font/default.json, private-use characters U+E7A0…, outside Enchant Icons' range); vanilla
 * colours and icon choices follow Enchant Icons, ours follow the same themes. Both can be switched off.
 */
public final class NameStyle {
    private static final Map<String, Entry> STYLES = new HashMap<>();

    private record Entry(char icon, ChatFormatting color) {
    }

    private static final char HELMET = '\uE7A0', CHEST = '\uE7A1', LEGS = '\uE7A2', BOOTS = '\uE7A3', SWORD = '\uE7A4',
            PICKAXE = '\uE7A5', TRIDENT = '\uE7A6', BOW = '\uE7A7', CROSSBOW = '\uE7A8', FISHING = '\uE7A9', STAR = '\uE7AA',
            SKULL = '\uE7AB', MACE = '\uE7AC', SPEAR = '\uE7AD';

    static {
        // vanilla (Enchant Icons)
        put("minecraft:aqua_affinity", HELMET, "b"); put("minecraft:bane_of_arthropods", SWORD, "5");
        put("minecraft:binding_curse", SKULL, "4"); put("minecraft:blast_protection", CHEST, "2");
        put("minecraft:channeling", TRIDENT, "6"); put("minecraft:depth_strider", BOOTS, "b");
        put("minecraft:efficiency", PICKAXE, "2"); put("minecraft:feather_falling", BOOTS, "9");
        put("minecraft:fire_aspect", SWORD, "c"); put("minecraft:fire_protection", CHEST, "c");
        put("minecraft:flame", BOW, "c"); put("minecraft:fortune", PICKAXE, "d");
        put("minecraft:frost_walker", BOOTS, "b"); put("minecraft:impaling", TRIDENT, "b");
        put("minecraft:infinity", BOW, "d"); put("minecraft:knockback", SWORD, "3");
        put("minecraft:looting", SWORD, "d"); put("minecraft:loyalty", TRIDENT, "1");
        put("minecraft:luck_of_the_sea", FISHING, "b"); put("minecraft:lure", FISHING, "b");
        put("minecraft:mending", STAR, "e"); put("minecraft:multishot", CROSSBOW, "d");
        put("minecraft:piercing", CROSSBOW, "6"); put("minecraft:power", BOW, "6");
        put("minecraft:projectile_protection", CHEST, "a"); put("minecraft:protection", CHEST, "d");
        put("minecraft:punch", BOW, "a"); put("minecraft:quick_charge", CROSSBOW, "a");
        put("minecraft:respiration", HELMET, "3"); put("minecraft:riptide", TRIDENT, "3");
        put("minecraft:sharpness", SWORD, "a"); put("minecraft:silk_touch", PICKAXE, "b");
        put("minecraft:smite", SWORD, "6"); put("minecraft:soul_speed", BOOTS, "3");
        put("minecraft:sweeping_edge", SWORD, "b"); put("minecraft:swift_sneak", LEGS, "3");
        put("minecraft:thorns", CHEST, "2"); put("minecraft:unbreaking", STAR, "e");
        put("minecraft:vanishing_curse", SKULL, "4"); put("minecraft:wind_burst", MACE, "b");
        put("minecraft:density", MACE, "a"); put("minecraft:breach", MACE, "3"); put("minecraft:lunge", SPEAR, "1");
        // True Enchanting, same themes
        put("true_enchanting:illagers_bane", SWORD, "6"); put("true_enchanting:frostbite", SWORD, "b");
        put("true_enchanting:executioner", SWORD, "5"); put("true_enchanting:ambush", SWORD, "3");
        put("true_enchanting:beheading", SWORD, "5"); put("true_enchanting:frostshot", BOW, "b");
        put("true_enchanting:quickdraw", BOW, "a"); put("true_enchanting:longshot", BOW, "6");
        put("true_enchanting:steady_aim", CROSSBOW, "3"); put("true_enchanting:replenish", PICKAXE, "2");
        put("true_enchanting:auto_smelt", PICKAXE, "c"); put("true_enchanting:vein_miner", PICKAXE, "6");
        put("true_enchanting:steadfast", LEGS, "9"); put("true_enchanting:cushioning", CHEST, "9");
        put("true_enchanting:featherstep", BOOTS, "3"); put("true_enchanting:silk_step", BOOTS, "a");
        put("true_enchanting:last_stand", CHEST, "c"); put("true_enchanting:smartstop", CHEST, "b");
        put("true_enchanting:glider", CHEST, "b"); put("true_enchanting:counterguard", STAR, "6");
        put("true_enchanting:fragility_curse", SKULL, "4"); put("true_enchanting:irreparability_curse", SKULL, "4");
    }

    private NameStyle() {
    }

    private static void put(String id, char icon, String code) {
        STYLES.put(id, new Entry(icon, ChatFormatting.getByCode(code.charAt(0))));
    }

    /** The name with icon and colour, or unchanged for enchantments without a style. */
    static Component style(Holder<Enchantment> enchantment, Component name, boolean icons, boolean colors) {
        Entry entry = enchantment.unwrapKey().map(key -> STYLES.get(key.identifier().toString())).orElse(null);
        if (entry == null || !icons && !colors) {
            return name;
        }
        Component styled = colors ? name.copy().withStyle(entry.color()) : name;
        if (!icons) {
            return styled;
        }
        return Component.literal(entry.icon() + " ").withStyle(ChatFormatting.WHITE).append(styled);
    }

    /** Whether an enchantment has an icon and colour (for tests). */
    public static boolean has(String id) {
        return STYLES.containsKey(id);
    }
}
