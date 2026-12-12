package net.mavenmc.portals.destination;

import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Both directions (TP6a): the client asks for the named portals (empty list) while editing the hub at {@code hub}; the
 * server answers with every portal that has a name tag, to add to the hub's targets.
 */
public record NamedPortalsPayload(BlockPos hub, List<Target> portals) implements CustomPacketPayload {
    public static final Type<NamedPortalsPayload> TYPE = new Type<>(TruePortals.id("named_portals"));
    public static final StreamCodec<FriendlyByteBuf, NamedPortalsPayload> CODEC =
            CustomPacketPayload.codec(NamedPortalsPayload::write, NamedPortalsPayload::read);

    private static NamedPortalsPayload read(FriendlyByteBuf buf) {
        return new NamedPortalsPayload(buf.readBlockPos(), HubOpenPayload.readTargets(buf));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(hub);
        HubOpenPayload.writeTargets(buf, portals);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
