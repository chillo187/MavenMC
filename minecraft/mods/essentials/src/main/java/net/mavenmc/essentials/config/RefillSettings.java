package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Refilling the hand from the inventory (package E3).
 *
 * @param autoRefill       refilling is on
 * @param refillItems      when the last block or item was placed, used, eaten or thrown
 * @param refillTools      when a tool broke or a trident was thrown
 * @param refillDropped    when the last item was dropped with the drop key
 * @param refillBuckets    when a bucket was filled or emptied
 * @param refillFromHotbar also take items from other hotbar slots
 * @param refillFromBackpack  then take them from the worn backpack (True Backpacks on the server)
 */
public record RefillSettings(boolean autoRefill, boolean refillItems, boolean refillTools,
                             boolean refillDropped, boolean refillBuckets, boolean refillFromHotbar,
                             boolean refillFromBackpack) {
    public static final RefillSettings DEFAULTS = new RefillSettings(true, true, true, true, true, false, true);

    static final MapCodec<RefillSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "autoRefill", DEFAULTS.autoRefill).forGetter(RefillSettings::autoRefill),
            ConfigField.of(Codec.BOOL, "refillItems", DEFAULTS.refillItems).forGetter(RefillSettings::refillItems),
            ConfigField.of(Codec.BOOL, "refillTools", DEFAULTS.refillTools).forGetter(RefillSettings::refillTools),
            ConfigField.of(Codec.BOOL, "refillDropped", DEFAULTS.refillDropped).forGetter(RefillSettings::refillDropped),
            ConfigField.of(Codec.BOOL, "refillBuckets", DEFAULTS.refillBuckets).forGetter(RefillSettings::refillBuckets),
            ConfigField.of(Codec.BOOL, "refillFromHotbar", DEFAULTS.refillFromHotbar).forGetter(RefillSettings::refillFromHotbar),
            ConfigField.of(Codec.BOOL, "refillFromBackpack", DEFAULTS.refillFromBackpack).forGetter(RefillSettings::refillFromBackpack)
    ).apply(instance, RefillSettings::new));

    public RefillSettings withAutoRefill(boolean value) {
        return new RefillSettings(value, refillItems, refillTools, refillDropped, refillBuckets, refillFromHotbar, refillFromBackpack);
    }

    public RefillSettings withRefillItems(boolean value) {
        return new RefillSettings(autoRefill, value, refillTools, refillDropped, refillBuckets, refillFromHotbar, refillFromBackpack);
    }

    public RefillSettings withRefillTools(boolean value) {
        return new RefillSettings(autoRefill, refillItems, value, refillDropped, refillBuckets, refillFromHotbar, refillFromBackpack);
    }

    public RefillSettings withRefillDropped(boolean value) {
        return new RefillSettings(autoRefill, refillItems, refillTools, value, refillBuckets, refillFromHotbar, refillFromBackpack);
    }

    public RefillSettings withRefillBuckets(boolean value) {
        return new RefillSettings(autoRefill, refillItems, refillTools, refillDropped, value, refillFromHotbar, refillFromBackpack);
    }

    public RefillSettings withRefillFromHotbar(boolean value) {
        return new RefillSettings(autoRefill, refillItems, refillTools, refillDropped, refillBuckets, value, refillFromBackpack);
    }

    public RefillSettings withRefillFromBackpack(boolean value) {
        return new RefillSettings(autoRefill, refillItems, refillTools, refillDropped, refillBuckets, refillFromHotbar, value);
    }
}
