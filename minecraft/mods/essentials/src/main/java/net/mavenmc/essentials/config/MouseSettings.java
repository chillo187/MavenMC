package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Mouse functions in inventories (package E2).
 *
 * @param shiftDrag      Shift and dragging with the left button moves every stack passed over
 * @param wheelMove      the mouse wheel moves single items
 * @param wheelDirection meaning of the wheel direction
 */
public record MouseSettings(boolean shiftDrag, boolean wheelMove, WheelDirection wheelDirection) {
    public static final MouseSettings DEFAULTS = new MouseSettings(true, true, WheelDirection.NORMAL);

    static final MapCodec<MouseSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "shiftDrag", DEFAULTS.shiftDrag).forGetter(MouseSettings::shiftDrag),
            ConfigField.of(Codec.BOOL, "wheelMove", DEFAULTS.wheelMove).forGetter(MouseSettings::wheelMove),
            ConfigField.of(ConfigField.enumCodec(WheelDirection.class), "wheelDirection", DEFAULTS.wheelDirection).forGetter(MouseSettings::wheelDirection)
    ).apply(instance, MouseSettings::new));

    public MouseSettings withShiftDrag(boolean value) {
        return new MouseSettings(value, wheelMove, wheelDirection);
    }

    public MouseSettings withWheelMove(boolean value) {
        return new MouseSettings(shiftDrag, value, wheelDirection);
    }

    public MouseSettings withWheelDirection(WheelDirection value) {
        return new MouseSettings(shiftDrag, wheelMove, value);
    }
}
