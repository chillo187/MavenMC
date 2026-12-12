package net.mavenmc.portals.label;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.PortalBox;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: the name tags of the player's dimension that are shown only while the player aims at the portal
 * (TP8c). While the player aims at such a portal, the client shows its tag at the same place as a floating tag. Sent on join, on a dimension change and when
 * the tags change.
 */
public record AimLabelsPayload(List<Entry> labels) implements CustomPacketPayload {
    public static final int MAX = 1024;
    public static final Type<AimLabelsPayload> TYPE = new Type<>(TruePortals.id("aim_labels"));
    public static final StreamCodec<FriendlyByteBuf, AimLabelsPayload> CODEC =
            CustomPacketPayload.codec(AimLabelsPayload::write, AimLabelsPayload::read);

    /** One tag: the portal's box, its text and whether it lies (the text then floats above its middle). */
    public record Entry(PortalBox box, LabelText text, boolean lying) {
    }

    private static AimLabelsPayload read(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), MAX);
        List<Entry> labels = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            PortalBox box = new PortalBox(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt());
            labels.add(new Entry(box, new LabelText(buf.readUtf(PortalLabel.MAX_NAME), buf.readUtf(128), buf.readBoolean(), buf.readInt()),
                    buf.readBoolean()));
        }
        return new AimLabelsPayload(labels);
    }

    private void write(FriendlyByteBuf buf) {
        int size = Math.min(labels.size(), MAX);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            Entry entry = labels.get(i);
            PortalBox b = entry.box();
            buf.writeVarInt(b.minX());
            buf.writeVarInt(b.minY());
            buf.writeVarInt(b.minZ());
            buf.writeVarInt(b.maxX());
            buf.writeVarInt(b.maxY());
            buf.writeVarInt(b.maxZ());
            buf.writeUtf(entry.text().text(), PortalLabel.MAX_NAME);
            buf.writeUtf(entry.text().dimension(), 128);
            buf.writeBoolean(entry.text().arrow());
            buf.writeInt(entry.text().rgb());
            buf.writeBoolean(entry.lying());
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
