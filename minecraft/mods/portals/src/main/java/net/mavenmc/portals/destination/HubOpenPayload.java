package net.mavenmc.portals.destination;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the player stands in the hub at {@code hub}: show its targets to pick from (TP6a). */
public record HubOpenPayload(BlockPos hub, List<Target> targets) implements CustomPacketPayload {
    public static final Type<HubOpenPayload> TYPE = new Type<>(TruePortals.id("hub_open"));
    public static final StreamCodec<FriendlyByteBuf, HubOpenPayload> CODEC = CustomPacketPayload.codec(HubOpenPayload::write, HubOpenPayload::read);

    private static HubOpenPayload read(FriendlyByteBuf buf) {
        BlockPos hub = buf.readBlockPos();
        return new HubOpenPayload(hub, readTargets(buf));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(hub);
        writeTargets(buf, targets);
    }

    /** A target list on the wire (at most 256 entries). */
    public static List<Target> readTargets(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), 256);
        List<Target> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(Target.read(buf));
        }
        return list;
    }

    public static void writeTargets(FriendlyByteBuf buf, List<Target> list) {
        int size = Math.min(list.size(), 256);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            list.get(i).write(buf);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
