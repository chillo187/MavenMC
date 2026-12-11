package net.mavenmc.portals.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/**
 * A portal type from a datapack (TP4), file {@code data/<namespace>/true_portals/portal_type/<name>.json}.
 *
 * <p>Fields from the references: frame blocks, target dimension, colour and ignition from Custom Portal API (there in
 * code), start dimensions and scale ({@code space_ratio}) from Immersive Portals' datapack portal generation; upright and
 * lying shapes from TP3. Ids are kept as plain identifiers and checked against the game when the world loads, so a type
 * that names a missing block or dimension is skipped with a log line instead of breaking the datapack.
 *
 * @param frame    blocks that count as frame (at least one)
 * @param from     dimensions where the portal can be lit (default: the overworld)
 * @param to       target dimension
 * @param scale    target coordinates = start coordinates × scale (1 = same place, 0.125 = like overworld → nether)
 * @param color    portal colour as {@code "#RRGGBB"}; absent = the vanilla look
 * @param ignition how the portal is opened
 * @param shapes   which forms the frame may have
 */
public record PortalType(List<Identifier> frame, List<Identifier> from, Identifier to, double scale, Optional<Integer> color,
                         Ignition ignition, Shapes shapes) {
    public static final Identifier OVERWORLD = Identifier.withDefaultNamespace("overworld");

    /** How a portal of this type is opened. */
    public record Ignition(Kind type, Optional<Identifier> item, Optional<Identifier> fluid) {
        public enum Kind { FIRE, ITEM, FLUID }

        public static final Ignition FIRE = new Ignition(Kind.FIRE, Optional.empty(), Optional.empty());

        public static final Codec<Ignition> CODEC = RecordCodecBuilder.<Ignition>create(instance -> instance.group(
                net.mavenmc.core.config.ConfigField.enumCodec(Kind.class).fieldOf("type").forGetter(Ignition::type),
                Identifier.CODEC.optionalFieldOf("item").forGetter(Ignition::item),
                Identifier.CODEC.optionalFieldOf("fluid").forGetter(Ignition::fluid)
        ).apply(instance, Ignition::new)).validate(ignition -> switch (ignition.type()) {
            case ITEM -> ignition.item().isPresent() ? DataResult.success(ignition) : DataResult.error(() -> "ignition 'item' needs \"item\"");
            case FLUID -> ignition.fluid().isPresent() ? DataResult.success(ignition) : DataResult.error(() -> "ignition 'fluid' needs \"fluid\"");
            case FIRE -> DataResult.success(ignition);
        });
    }

    /** Which forms the frame may have. */
    public record Shapes(boolean upright, boolean lying) {
        public static final Shapes UPRIGHT = new Shapes(true, false);

        public static final Codec<Shapes> CODEC = RecordCodecBuilder.<Shapes>create(instance -> instance.group(
                Codec.BOOL.optionalFieldOf("upright", true).forGetter(Shapes::upright),
                Codec.BOOL.optionalFieldOf("lying", false).forGetter(Shapes::lying)
        ).apply(instance, Shapes::new)).validate(shapes -> shapes.upright() || shapes.lying()
                ? DataResult.success(shapes) : DataResult.error(() -> "shapes: at least one of upright and lying must be true"));
    }

    /** {@code "#RRGGBB"} ↔ 0xRRGGBB. */
    public static final Codec<Integer> HEX_COLOR = Codec.STRING.comapFlatMap(text -> {
        if (text.length() == 7 && text.charAt(0) == '#') {
            try {
                return DataResult.success(Integer.parseInt(text.substring(1), 16));
            } catch (NumberFormatException ignored) {
                // falls through to the error below
            }
        }
        return DataResult.error(() -> "colour must look like \"#RRGGBB\": " + text);
    }, color -> String.format("#%06X", color & 0xFFFFFF));

    public static final Codec<PortalType> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.listOf(1, 64).fieldOf("frame").forGetter(PortalType::frame),
            Identifier.CODEC.listOf(1, 64).optionalFieldOf("from", List.of(OVERWORLD)).forGetter(PortalType::from),
            Identifier.CODEC.fieldOf("to").forGetter(PortalType::to),
            Codec.doubleRange(1.0 / 64.0, 64.0).optionalFieldOf("scale", 1.0).forGetter(PortalType::scale),
            HEX_COLOR.optionalFieldOf("color").forGetter(PortalType::color),
            Ignition.CODEC.optionalFieldOf("ignition", Ignition.FIRE).forGetter(PortalType::ignition),
            Shapes.CODEC.optionalFieldOf("shapes", Shapes.UPRIGHT).forGetter(PortalType::shapes)
    ).apply(instance, PortalType::new));
}
