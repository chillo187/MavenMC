package net.mavenmc.portals.destination;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A travel target (TP5a/TP6a): either a place (coordinates with view direction) or another portal (its dimension and
 * anchor block; the arrival is computed when travelling, the name comes from its name tag).
 *
 * @param name      shown name (for a portal the name it had when added; its current name tag wins)
 * @param dimension dimension id
 * @param x         block x (place) or anchor x (portal)
 * @param y         block y
 * @param z         block z
 * @param yaw       view direction on arrival (place)
 * @param portal    whether this is a portal (else a place)
 */
public record Target(String name, String dimension, int x, int y, int z, float yaw, boolean portal) {
    public static final int MAX_NAME = 32;

    public static final Codec<Target> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("name", "").forGetter(Target::name),
            Codec.STRING.fieldOf("dimension").forGetter(Target::dimension),
            Codec.INT.fieldOf("x").forGetter(Target::x),
            Codec.INT.fieldOf("y").forGetter(Target::y),
            Codec.INT.fieldOf("z").forGetter(Target::z),
            Codec.FLOAT.optionalFieldOf("yaw", 0.0F).forGetter(Target::yaw),
            Codec.BOOL.optionalFieldOf("portal", false).forGetter(Target::portal)
    ).apply(instance, Target::new));

    public static Target read(FriendlyByteBuf buf) {
        return new Target(buf.readUtf(MAX_NAME), buf.readUtf(256), buf.readInt(), buf.readInt(), buf.readInt(), buf.readFloat(),
                buf.readBoolean());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name, MAX_NAME);
        buf.writeUtf(dimension, 256);
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeFloat(yaw);
        buf.writeBoolean(portal);
    }
}
