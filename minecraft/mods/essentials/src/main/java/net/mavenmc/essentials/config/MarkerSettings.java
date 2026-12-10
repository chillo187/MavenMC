package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Stars on newly picked-up items (package E4).
 *
 * @param highlightNew   picked-up items get a star
 * @param markerColor    color of the star
 * @param markerCorner   corner of the slot
 * @param markerOnHotbar also show stars on the hotbar of the HUD
 * @param clearOnHover   a star disappears when the mouse is moved over the item
 * @param clearOnSelect  a star disappears when its hotbar slot is selected
 * @param clearOnClose   all stars disappear when the inventory is closed
 */
public record MarkerSettings(boolean highlightNew, MarkerColor markerColor, MarkerCorner markerCorner, boolean markerOnHotbar,
                             boolean clearOnHover, boolean clearOnSelect, boolean clearOnClose) {
    public static final MarkerSettings DEFAULTS = new MarkerSettings(true, MarkerColor.GOLD, MarkerCorner.TOP_LEFT, true,
            true, true, false);

    static final MapCodec<MarkerSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "highlightNew", DEFAULTS.highlightNew).forGetter(MarkerSettings::highlightNew),
            ConfigField.of(ConfigField.enumCodec(MarkerColor.class), "markerColor", DEFAULTS.markerColor).forGetter(MarkerSettings::markerColor),
            ConfigField.of(ConfigField.enumCodec(MarkerCorner.class), "markerCorner", DEFAULTS.markerCorner).forGetter(MarkerSettings::markerCorner),
            ConfigField.of(Codec.BOOL, "markerOnHotbar", DEFAULTS.markerOnHotbar).forGetter(MarkerSettings::markerOnHotbar),
            ConfigField.of(Codec.BOOL, "clearOnHover", DEFAULTS.clearOnHover).forGetter(MarkerSettings::clearOnHover),
            ConfigField.of(Codec.BOOL, "clearOnSelect", DEFAULTS.clearOnSelect).forGetter(MarkerSettings::clearOnSelect),
            ConfigField.of(Codec.BOOL, "clearOnClose", DEFAULTS.clearOnClose).forGetter(MarkerSettings::clearOnClose)
    ).apply(instance, MarkerSettings::new));

    public MarkerSettings withHighlightNew(boolean value) {
        return new MarkerSettings(value, markerColor, markerCorner, markerOnHotbar,
                clearOnHover, clearOnSelect, clearOnClose);
    }

    public MarkerSettings withMarkerColor(MarkerColor value) {
        return new MarkerSettings(highlightNew, value, markerCorner, markerOnHotbar,
                clearOnHover, clearOnSelect, clearOnClose);
    }

    public MarkerSettings withMarkerCorner(MarkerCorner value) {
        return new MarkerSettings(highlightNew, markerColor, value, markerOnHotbar,
                clearOnHover, clearOnSelect, clearOnClose);
    }

    public MarkerSettings withMarkerOnHotbar(boolean value) {
        return new MarkerSettings(highlightNew, markerColor, markerCorner, value,
                clearOnHover, clearOnSelect, clearOnClose);
    }

    public MarkerSettings withClearOnHover(boolean value) {
        return new MarkerSettings(highlightNew, markerColor, markerCorner, markerOnHotbar,
                value, clearOnSelect, clearOnClose);
    }

    public MarkerSettings withClearOnSelect(boolean value) {
        return new MarkerSettings(highlightNew, markerColor, markerCorner, markerOnHotbar,
                clearOnHover, value, clearOnClose);
    }

    public MarkerSettings withClearOnClose(boolean value) {
        return new MarkerSettings(highlightNew, markerColor, markerCorner, markerOnHotbar,
                clearOnHover, clearOnSelect, value);
    }
}
