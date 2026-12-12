package net.mavenmc.portals.design;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: the blocks still to be built for the blueprints of the player's dimension (TP8g, owner feedback
 * 2026-12-12: only the blocks you have to set are shown). The client draws them as see-through blueprint blocks.
 */
public record BlueprintGhostsPayload(List<Ghost> ghosts) implements CustomPacketPayload {
    public static final int MAX = 8192;
    public static final Type<BlueprintGhostsPayload> TYPE = new Type<>(TruePortals.id("blueprint_ghosts"));
    public static final StreamCodec<FriendlyByteBuf, BlueprintGhostsPayload> CODEC =
            CustomPacketPayload.codec(BlueprintGhostsPayload::write, BlueprintGhostsPayload::read);

    /** One missing block: where, which block (id) and the blueprint it belongs to (its control block). */
    public record Ghost(BlockPos pos, String block, long control) {
    }

    private static BlueprintGhostsPayload read(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), MAX);
        List<Ghost> ghosts = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            ghosts.add(new Ghost(buf.readBlockPos(), buf.readUtf(256), buf.readLong()));
        }
        return new BlueprintGhostsPayload(ghosts);
    }

    private void write(FriendlyByteBuf buf) {
        int size = Math.min(ghosts.size(), MAX);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            buf.writeBlockPos(ghosts.get(i).pos());
            buf.writeUtf(ghosts.get(i).block(), 256);
            buf.writeLong(ghosts.get(i).control());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
