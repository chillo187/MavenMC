package net.mavenmc.essentials.config;

import java.util.LinkedHashMap;
import java.util.Map;

/** Default item table of the loot beams (as in Loot Beams by Vitral). */
final class BeamDefaults {
    private static final String[] USEFUL = {
            "gold_ingot",
            "raw_gold",
            "gold_block",
            "ender_pearl",
            "ender_eye",
            "saddle",
            "name_tag",
            "experience_bottle",
            "trial_key",
            "blaze_rod",
            "nautilus_shell",
            "golden_carrot"};
    private static final String[] RARE = {
            "diamond",
            "emerald",
            "emerald_block",
            "golden_apple",
            "enchanted_book",
            "echo_shard",
            "ominous_trial_key",
            "sniffer_egg",
            "wither_skeleton_skull",
            "armor_trim_smithing_template"};
    private static final String[] EPIC = {
            "ancient_debris",
            "totem_of_undying",
            "elytra",
            "trident",
            "shulker_shell",
            "shulker_box",
            "heavy_core",
            "mace",
            "dragon_breath",
            "netherite_upgrade_smithing_template"};
    private static final String[] SHULKER_COLORS = {
            "white",
            "orange",
            "magenta",
            "light_blue",
            "yellow",
            "lime",
            "pink",
            "gray",
            "light_gray",
            "cyan",
            "purple",
            "blue",
            "brown",
            "green",
            "red",
            "black"};
    private static final String[] LEGENDARY = {
            "enchanted_golden_apple",
            "nether_star",
            "heart_of_the_sea",
            "dragon_egg",
            "dragon_head",
            "beacon",
            "conduit"};

    private BeamDefaults() {
    }

    static Map<String, String> items() {
        Map<String, String> items = new LinkedHashMap<>();
        put(items, USEFUL, "useful");
        put(items, RARE, "rare");
        put(items, EPIC, "epic");
        for (String color : SHULKER_COLORS) {
            items.put("minecraft:" + color + "_shulker_box", "epic");
        }
        put(items, LEGENDARY, "legendary");
        return Map.copyOf(items);
    }

    static Map<String, String> prefixes() {
        return Map.of("music_disc", "useful", "diamond", "rare", "netherite", "epic");
    }

    private static void put(Map<String, String> items, String[] ids, String tier) {
        for (String id : ids) {
            items.put("minecraft:" + id, tier);
        }
    }
}
