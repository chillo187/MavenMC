package net.mavenmc.portals.editor;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: what the portal editor shows about the portal the player clicked with the Portal Stick (TP8a).
 *
 * @param pos              the clicked portal block (the editor sends it back with every change)
 * @param dimension        dimension id of the portal
 * @param lying            lying portal (else upright)
 * @param width            width in blocks
 * @param height           height in blocks (for a lying portal: its depth)
 * @param blocks           number of portal blocks
 * @param color            {@link net.mavenmc.portals.color.PortalColor} ordinal
 * @param smartReturn      setting "Smart Return" on the server
 * @param fixedLinks       setting "Fixed links" on the server
 * @param targetDimension  dimension of the fixed link's target, empty without a fixed link
 * @param target           block of the fixed link's target ({@link BlockPos#ZERO} without a link)
 * @param targetWorks      whether the target portal still exists
 * @param linked           the portal has a fixed link or is the target of one (a new colour removes it)
 */
public record PortalInfoPayload(BlockPos pos, String dimension, boolean lying, int width, int height, int blocks, int color,
                                boolean smartReturn, boolean fixedLinks, String targetDimension, BlockPos target,
                                boolean targetWorks, boolean linked) implements CustomPacketPayload {
    public static final Type<PortalInfoPayload> TYPE = new Type<>(TruePortals.id("portal_info"));
    public static final StreamCodec<FriendlyByteBuf, PortalInfoPayload> CODEC =
            CustomPacketPayload.codec(PortalInfoPayload::write, PortalInfoPayload::read);

    private static PortalInfoPayload read(FriendlyByteBuf buf) {
        return new PortalInfoPayload(buf.readBlockPos(), buf.readUtf(256), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readUtf(256), buf.readBlockPos(),
                buf.readBoolean(), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(dimension, 256);
        buf.writeBoolean(lying);
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(blocks);
        buf.writeVarInt(color);
        buf.writeBoolean(smartReturn);
        buf.writeBoolean(fixedLinks);
        buf.writeUtf(targetDimension, 256);
        buf.writeBlockPos(target);
        buf.writeBoolean(targetWorks);
        buf.writeBoolean(linked);
    }

    public boolean hasFixedLink() {
        return !targetDimension.isEmpty();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
