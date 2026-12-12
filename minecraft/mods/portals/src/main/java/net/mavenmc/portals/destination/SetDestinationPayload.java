package net.mavenmc.portals.destination;

import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the designer sets the destination of the portal at {@code pos} (TP5a/TP6a): standard, a place
 * ({@code targets} holds the place) or a network ({@code targets} is the hub's list). Frequencies keep their own
 * message. Checked like every editor change; places need creative mode.
 */
public record SetDestinationPayload(BlockPos pos, int mode, List<Target> targets) implements CustomPacketPayload {
    public static final Type<SetDestinationPayload> TYPE = new Type<>(TruePortals.id("set_destination"));
    public static final StreamCodec<FriendlyByteBuf, SetDestinationPayload> CODEC =
            CustomPacketPayload.codec(SetDestinationPayload::write, SetDestinationPayload::read);

    private static SetDestinationPayload read(FriendlyByteBuf buf) {
        return new SetDestinationPayload(buf.readBlockPos(), buf.readVarInt(), HubOpenPayload.readTargets(buf));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(mode);
        HubOpenPayload.writeTargets(buf, targets);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
