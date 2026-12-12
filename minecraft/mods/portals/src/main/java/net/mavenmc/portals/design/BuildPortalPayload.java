package net.mavenmc.portals.design;

import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: "Build directly" in the designer for a new portal (TP8f). The server checks creative mode, reach,
 * the control block, sizes, frame block and free space.
 */
public record BuildPortalPayload(BlockPos control, int form, int width, int height, int orientation, int color, String frame,
                                 String name, int frequency) implements CustomPacketPayload {
    public static final Type<BuildPortalPayload> TYPE = new Type<>(TruePortals.id("build_portal"));
    public static final StreamCodec<FriendlyByteBuf, BuildPortalPayload> CODEC =
            CustomPacketPayload.codec(BuildPortalPayload::write, BuildPortalPayload::read);

    private static BuildPortalPayload read(FriendlyByteBuf buf) {
        return new BuildPortalPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readUtf(256), buf.readUtf(PortalLabel.MAX_NAME), buf.readVarInt() - 1);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(control);
        buf.writeVarInt(form);
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(orientation);
        buf.writeVarInt(color);
        buf.writeUtf(frame, 256);
        buf.writeUtf(name, PortalLabel.MAX_NAME);
        buf.writeVarInt(frequency + 1);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
