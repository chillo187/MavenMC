package net.mavenmc.portals.design;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * A placed blueprint (TP8g): a designed portal waiting to be built block by block at its Portal Control Block.
 *
 * @param dimension   dimension of the control block
 * @param control     the control block
 * @param facing      2D value of the control block's facing
 * @param form        {@link PortalForm} ordinal
 * @param orientation {@link PortalOrientation} ordinal
 * @param color       {@link net.mavenmc.portals.color.PortalColor} ordinal
 * @param frame       frame block id
 * @param frequency   frequency code, -1 without
 * @param ignition    {@link Ignition} ordinal (TP8h)
 * @param item        item id for {@link Ignition#ITEM} / {@link Ignition#LIQUID}
 * @param style       surface and particles ({@link net.mavenmc.portals.style.PortalStyles#pack}), owner request 2026-12-12
 * @param anchor      middle of the bottom frame, chosen in the placement preview (owner feedback 2026-12-12)
 */
public record Blueprint(String dimension, long control, int facing, int form, int width, int height, int orientation, int color,
                        String frame, String name, int frequency, int ignition, String item,
                        long anchor, int style) {
    public static final Codec<Blueprint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(Blueprint::dimension),
            Codec.LONG.fieldOf("control").forGetter(Blueprint::control),
            Codec.INT.fieldOf("facing").forGetter(Blueprint::facing),
            Codec.INT.fieldOf("form").forGetter(Blueprint::form),
            Codec.INT.fieldOf("width").forGetter(Blueprint::width),
            Codec.INT.fieldOf("height").forGetter(Blueprint::height),
            Codec.INT.fieldOf("orientation").forGetter(Blueprint::orientation),
            Codec.INT.fieldOf("color").forGetter(Blueprint::color),
            Codec.STRING.fieldOf("frame").forGetter(Blueprint::frame),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Blueprint::name),
            Codec.INT.optionalFieldOf("frequency", -1).forGetter(Blueprint::frequency),
            Codec.INT.optionalFieldOf("ignition", 0).forGetter(Blueprint::ignition),
            Codec.STRING.optionalFieldOf("item", Ignition.DEFAULT_ITEM).forGetter(Blueprint::item),
            Codec.LONG.optionalFieldOf("anchor", Long.MIN_VALUE).forGetter(Blueprint::anchor),
            Codec.INT.optionalFieldOf("style", 0).forGetter(Blueprint::style)
    ).apply(instance, Blueprint::new));

    public Ignition ignitionMethod() {
        return Ignition.of(ignition);
    }

    public BlockPos controlPos() {
        return BlockPos.of(control);
    }

    public Direction facingDirection() {
        return Direction.from2DDataValue(facing);
    }

    public PortalForm portalForm() {
        return PortalForm.values()[Math.floorMod(form, PortalForm.values().length)];
    }

    public PortalOrientation portalOrientation() {
        return PortalOrientation.values()[Math.floorMod(orientation, PortalOrientation.values().length)];
    }

    /** Middle of the bottom frame (older blueprints: the control block). */
    public BlockPos anchorPos() {
        return anchor == Long.MIN_VALUE ? controlPos() : BlockPos.of(anchor);
    }

    public PortalBuilder.Plan plan() {
        return PortalBuilder.plan(anchorPos(), facingDirection(), portalForm(), width, height, portalOrientation());
    }
}
