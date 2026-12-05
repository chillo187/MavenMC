package net.mavenmc.hud.layout;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HexFormat;
import java.util.Locale;
import net.mavenmc.core.config.ConfigField;

/**
 * Where and how one HUD module is drawn.
 *
 * @param visible           the module is shown
 * @param anchor            screen point the module is attached to
 * @param offsetX           distance from the anchor towards the inside of the screen (GUI pixels)
 * @param offsetY           distance from the anchor towards the inside of the screen (GUI pixels)
 * @param scale             size of this module in percent (multiplied with the global HUD size)
 * @param backgroundOpacity background darkness in percent (0 = no background)
 * @param textColor         text colour as RGB (0xRRGGBB)
 */
public record ModuleLayout(boolean visible, Anchor anchor, int offsetX, int offsetY, int scale,
                           int backgroundOpacity, int textColor) {
    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 200;
    public static final int MAX_OFFSET = 4096;

    /** Colour as "#RRGGBB" in the config file. */
    public static final Codec<Integer> COLOR_CODEC = Codec.STRING.comapFlatMap(ModuleLayout::parseColor,
            color -> "#" + HexFormat.of().withUpperCase().toHexDigits(color & 0xFFFFFF).substring(2));

    public static final Codec<ModuleLayout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "visible", false).forGetter(ModuleLayout::visible),
            ConfigField.of(ConfigField.enumCodec(Anchor.class), "anchor", Anchor.TOP_LEFT).forGetter(ModuleLayout::anchor),
            ConfigField.of(Codec.intRange(-MAX_OFFSET, MAX_OFFSET), "offsetX", 4).forGetter(ModuleLayout::offsetX),
            ConfigField.of(Codec.intRange(-MAX_OFFSET, MAX_OFFSET), "offsetY", 4).forGetter(ModuleLayout::offsetY),
            ConfigField.of(Codec.intRange(MIN_SCALE, MAX_SCALE), "scale", 100).forGetter(ModuleLayout::scale),
            ConfigField.of(Codec.intRange(0, 100), "backgroundOpacity", 0).forGetter(ModuleLayout::backgroundOpacity),
            ConfigField.of(COLOR_CODEC, "textColor", 0xFFFFFF).forGetter(ModuleLayout::textColor)
    ).apply(instance, ModuleLayout::new));

    public ModuleLayout {
        scale = Math.clamp(scale, MIN_SCALE, MAX_SCALE);
        backgroundOpacity = Math.clamp(backgroundOpacity, 0, 100);
        textColor &= 0xFFFFFF;
    }

    /** A hidden or shown module at the given place with the standard style (no background, white text). */
    public static ModuleLayout at(boolean visible, Anchor anchor, int offsetX, int offsetY) {
        return new ModuleLayout(visible, anchor, offsetX, offsetY, 100, 0, 0xFFFFFF);
    }

    public ModuleLayout withBackgroundOpacity(int value) {
        return new ModuleLayout(visible, anchor, offsetX, offsetY, scale, value, textColor);
    }

    public ModuleLayout withVisible(boolean value) {
        return new ModuleLayout(value, anchor, offsetX, offsetY, scale, backgroundOpacity, textColor);
    }

    public ModuleLayout withPosition(Anchor newAnchor, int newOffsetX, int newOffsetY) {
        return new ModuleLayout(visible, newAnchor, newOffsetX, newOffsetY, scale, backgroundOpacity, textColor);
    }

    public ModuleLayout withScale(int value) {
        return new ModuleLayout(visible, anchor, offsetX, offsetY, value, backgroundOpacity, textColor);
    }

    /** Background colour as ARGB for drawing. */
    public int backgroundArgb() {
        return Math.round(backgroundOpacity * 2.55f) << 24;
    }

    /** Text colour as opaque ARGB for drawing. */
    public int textArgb() {
        return 0xFF000000 | textColor;
    }

    private static DataResult<Integer> parseColor(String text) {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (hex.length() != 6) {
            return DataResult.error(() -> "colour must look like #RRGGBB, got '" + text + "'");
        }
        try {
            return DataResult.success(Integer.parseInt(hex.toUpperCase(Locale.ROOT), 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "colour must look like #RRGGBB, got '" + text + "'");
        }
    }
}
