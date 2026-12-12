package net.mavenmc.portals.style;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.PortalBox;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the particle settings of the portals in the player's dimension (only portals with own settings). */
public record PortalParticlesPayload(List<Entry> entries) implements CustomPacketPayload {
    public static final int MAX = 4096;
    public static final Type<PortalParticlesPayload> TYPE = new Type<>(TruePortals.id("portal_particles"));
    public static final StreamCodec<FriendlyByteBuf, PortalParticlesPayload> CODEC =
            CustomPacketPayload.codec(PortalParticlesPayload::write, PortalParticlesPayload::read);

    /** One portal: its box, particle and particle colour. */
    public record Entry(PortalBox box, int particle, int color) {
    }

    private static PortalParticlesPayload read(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), MAX);
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            PortalBox box = new PortalBox(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
            entries.add(new Entry(box, buf.readVarInt(), buf.readVarInt() - 1));
        }
        return new PortalParticlesPayload(entries);
    }

    private void write(FriendlyByteBuf buf) {
        int size = Math.min(entries.size(), MAX);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            Entry e = entries.get(i);
            buf.writeInt(e.box().minX());
            buf.writeInt(e.box().minY());
            buf.writeInt(e.box().minZ());
            buf.writeInt(e.box().maxX());
            buf.writeInt(e.box().maxY());
            buf.writeInt(e.box().maxZ());
            buf.writeVarInt(e.particle());
            buf.writeVarInt(e.color() + 1);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
