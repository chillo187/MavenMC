package net.mavenmc.portals.editor;

import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the editor sets the name tag of the portal at {@code pos} (TP8c); an empty name without destination
 * removes it. Checked like a colour change.
 */
public record SetLabelPayload(BlockPos pos, String name, String color, int range, boolean destination) implements CustomPacketPayload {
    public static final Type<SetLabelPayload> TYPE = new Type<>(TruePortals.id("set_label"));
    public static final StreamCodec<FriendlyByteBuf, SetLabelPayload> CODEC =
            CustomPacketPayload.codec(SetLabelPayload::write, SetLabelPayload::read);

    private static SetLabelPayload read(FriendlyByteBuf buf) {
        return new SetLabelPayload(buf.readBlockPos(), buf.readUtf(PortalLabel.MAX_NAME), buf.readUtf(32), buf.readVarInt(), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(name, PortalLabel.MAX_NAME);
        buf.writeUtf(color, 32);
        buf.writeVarInt(range);
        buf.writeBoolean(destination);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
