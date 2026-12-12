package net.mavenmc.portals.design;

import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: "Build directly" ({@link #BUILD}, TP8f) or "Place blueprint" ({@link #BLUEPRINT}, TP8g), or for an
 * existing blueprint "Finish now" (a blueprint is placed at {@code anchor}, the middle of its bottom frame chosen in the
 * placement preview, facing {@code facing} as 2D value) ({@link #FINISH}) / "Cancel blueprint" ({@link #CANCEL}) in the designer for a new portal. The server checks creative mode, reach,
 * the control block, sizes, frame block and free space. {@code style}: surface and particles
 * ({@link net.mavenmc.portals.style.PortalStyles#pack}).
 */
public record BuildPortalPayload(BlockPos control, int action, int form, int width, int height, int orientation, int color, String frame,
                                 String name, int frequency, int ignition, String item, BlockPos anchor,
                                 int facing, int style) implements CustomPacketPayload {
    public static final int BUILD = 0;
    public static final int BLUEPRINT = 1;
    public static final int FINISH = 2;
    public static final int CANCEL = 3;
    public static final Type<BuildPortalPayload> TYPE = new Type<>(TruePortals.id("build_portal"));
    public static final StreamCodec<FriendlyByteBuf, BuildPortalPayload> CODEC =
            CustomPacketPayload.codec(BuildPortalPayload::write, BuildPortalPayload::read);

    private static BuildPortalPayload read(FriendlyByteBuf buf) {
        return new BuildPortalPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readUtf(256), buf.readUtf(PortalLabel.MAX_NAME), buf.readVarInt() - 1,
                buf.readVarInt(), buf.readUtf(256), buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(control);
        buf.writeVarInt(action);
        buf.writeVarInt(form);
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(orientation);
        buf.writeVarInt(color);
        buf.writeUtf(frame, 256);
        buf.writeUtf(name, PortalLabel.MAX_NAME);
        buf.writeVarInt(frequency + 1);
        buf.writeVarInt(ignition);
        buf.writeUtf(item, 256);
        buf.writeBlockPos(anchor);
        buf.writeVarInt(facing);
        buf.writeVarInt(style);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
