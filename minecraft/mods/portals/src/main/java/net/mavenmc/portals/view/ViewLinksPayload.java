package net.mavenmc.portals.view;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.PortalBox;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client (portal view feasibility test, owner 2026-12-12): the portal pairs of the player's dimension whose
 * other end can be seen through the portal – for the test, two portals with the same frequency in the same dimension.
 */
public record ViewLinksPayload(List<Link> links) implements CustomPacketPayload {
    public static final int MAX = 1024;
    public static final Type<ViewLinksPayload> TYPE = new Type<>(TruePortals.id("view_links"));
    public static final StreamCodec<FriendlyByteBuf, ViewLinksPayload> CODEC =
            CustomPacketPayload.codec(ViewLinksPayload::write, ViewLinksPayload::read);

    /** Portal {@code from} shows what is behind portal {@code to}. */
    public record Link(PortalBox from, PortalBox to) {
    }

    private static PortalBox box(FriendlyByteBuf buf) {
        return new PortalBox(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
    }

    private static void box(FriendlyByteBuf buf, PortalBox b) {
        buf.writeInt(b.minX());
        buf.writeInt(b.minY());
        buf.writeInt(b.minZ());
        buf.writeInt(b.maxX());
        buf.writeInt(b.maxY());
        buf.writeInt(b.maxZ());
    }

    private static ViewLinksPayload read(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), MAX);
        List<Link> links = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            links.add(new Link(box(buf), box(buf)));
        }
        return new ViewLinksPayload(links);
    }

    private void write(FriendlyByteBuf buf) {
        int size = Math.min(links.size(), MAX);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            box(buf, links.get(i).from());
            box(buf, links.get(i).to());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
