package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Shulker boxes (and the ender chest) used from the inventory (package E5).
 *
 * @param boxClicks         put items in and take them out with clicks
 * @param boxPreview        contents as a slot grid in the tooltip
 * @param boxWheel          the mouse wheel selects the item to take out
 * @param boxDrag           dragging a held box over slots puts all of them in
 * @param singleWithControl with Ctrl (Cmd on Mac) only single items move
 * @param boxFillBar        a bar shows how full a shulker box is
 * @param boxInsertHint     a sign on boxes the held item fits into
 * @param enderChest        an ender chest item gives access to the ender chest
 */
public record BoxSettings(boolean boxClicks, boolean boxPreview, boolean boxWheel, boolean boxDrag,
                          boolean singleWithControl, boolean boxFillBar, boolean boxInsertHint, boolean enderChest) {
    public static final BoxSettings DEFAULTS = new BoxSettings(true, true, true, true, true, true, true, false);

    static final MapCodec<BoxSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "boxClicks", DEFAULTS.boxClicks).forGetter(BoxSettings::boxClicks),
            ConfigField.of(Codec.BOOL, "boxPreview", DEFAULTS.boxPreview).forGetter(BoxSettings::boxPreview),
            ConfigField.of(Codec.BOOL, "boxWheel", DEFAULTS.boxWheel).forGetter(BoxSettings::boxWheel),
            ConfigField.of(Codec.BOOL, "boxDrag", DEFAULTS.boxDrag).forGetter(BoxSettings::boxDrag),
            ConfigField.of(Codec.BOOL, "singleWithControl", DEFAULTS.singleWithControl).forGetter(BoxSettings::singleWithControl),
            ConfigField.of(Codec.BOOL, "boxFillBar", DEFAULTS.boxFillBar).forGetter(BoxSettings::boxFillBar),
            ConfigField.of(Codec.BOOL, "boxInsertHint", DEFAULTS.boxInsertHint).forGetter(BoxSettings::boxInsertHint),
            ConfigField.of(Codec.BOOL, "enderChest", DEFAULTS.enderChest).forGetter(BoxSettings::enderChest)
    ).apply(instance, BoxSettings::new));

    public BoxSettings withBoxClicks(boolean value) {
        return new BoxSettings(value, boxPreview, boxWheel, boxDrag,
                singleWithControl, boxFillBar, boxInsertHint, enderChest);
    }

    public BoxSettings withBoxPreview(boolean value) {
        return new BoxSettings(boxClicks, value, boxWheel, boxDrag,
                singleWithControl, boxFillBar, boxInsertHint, enderChest);
    }

    public BoxSettings withBoxWheel(boolean value) {
        return new BoxSettings(boxClicks, boxPreview, value, boxDrag,
                singleWithControl, boxFillBar, boxInsertHint, enderChest);
    }

    public BoxSettings withBoxDrag(boolean value) {
        return new BoxSettings(boxClicks, boxPreview, boxWheel, value,
                singleWithControl, boxFillBar, boxInsertHint, enderChest);
    }

    public BoxSettings withSingleWithControl(boolean value) {
        return new BoxSettings(boxClicks, boxPreview, boxWheel, boxDrag,
                value, boxFillBar, boxInsertHint, enderChest);
    }

    public BoxSettings withBoxFillBar(boolean value) {
        return new BoxSettings(boxClicks, boxPreview, boxWheel, boxDrag,
                singleWithControl, value, boxInsertHint, enderChest);
    }

    public BoxSettings withBoxInsertHint(boolean value) {
        return new BoxSettings(boxClicks, boxPreview, boxWheel, boxDrag,
                singleWithControl, boxFillBar, value, enderChest);
    }

    public BoxSettings withEnderChest(boolean value) {
        return new BoxSettings(boxClicks, boxPreview, boxWheel, boxDrag,
                singleWithControl, boxFillBar, boxInsertHint, value);
    }
}
