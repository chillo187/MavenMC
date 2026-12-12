package net.mavenmc.portals.editor;

import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.destination.HubOpenPayload;
import net.mavenmc.portals.destination.Target;
import net.mavenmc.portals.label.PortalLabel;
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
 * @param frequency        frequency code 0–9999, -1 without one
 * @param partnerDimension dimension of the portal with the same code, empty without one
 * @param partner          a block of that portal ({@link BlockPos#ZERO} without one)
 * @param labelName        name tag text (empty without a tag)
 * @param labelColor       name tag colour choice ({@link net.mavenmc.portals.label.PortalLabel#COLORS})
 * @param labelRange       name tag range, 0 = only when aimed at
 * @param labelDestination name tag shows the destination
 * @param frameBlock       id of the frame block (obsidian or the editor-made one)
 * @param mask             portal blocks in the portal's plane, row by row from the bottom ({@code width} × {@code height} bits)
 * @param destination      {@link net.mavenmc.portals.destination.DestinationMode} ordinal
 * @param targets          the place (one entry) or the hub's targets
 * @param surface          {@link net.mavenmc.portals.style.PortalSurface} ordinal
 * @param particle         {@link net.mavenmc.portals.style.PortalParticle} ordinal
 * @param particleColor    particle colour: -1 like the portal, else a {@link net.mavenmc.portals.color.PortalColor} ordinal
 * @param message          translation key of a message for the editor (e.g. "frequency already in use"), empty for none
 */
public record PortalInfoPayload(BlockPos pos, String dimension, boolean lying, int width, int height, int blocks, int color,
                                boolean smartReturn, boolean fixedLinks, String targetDimension, BlockPos target,
                                boolean targetWorks, boolean linked, int frequency, String partnerDimension,
                                BlockPos partner, String labelName, String labelColor, int labelRange, boolean labelDestination,
                                String frameBlock, byte[] mask, int destination, List<Target> targets,
                                int surface, int particle, int particleColor, String message) implements CustomPacketPayload {
    public static final Type<PortalInfoPayload> TYPE = new Type<>(TruePortals.id("portal_info"));
    public static final StreamCodec<FriendlyByteBuf, PortalInfoPayload> CODEC =
            CustomPacketPayload.codec(PortalInfoPayload::write, PortalInfoPayload::read);

    private static PortalInfoPayload read(FriendlyByteBuf buf) {
        return new PortalInfoPayload(buf.readBlockPos(), buf.readUtf(256), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readUtf(256), buf.readBlockPos(),
                buf.readBoolean(), buf.readBoolean(), buf.readVarInt() - 1, buf.readUtf(256), buf.readBlockPos(), buf.readUtf(PortalLabel.MAX_NAME), buf.readUtf(32), buf.readVarInt(),
                buf.readBoolean(), buf.readUtf(256), buf.readByteArray(MAX_MASK), buf.readVarInt(),
                HubOpenPayload.readTargets(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt() - 1, buf.readUtf(256));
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
        buf.writeVarInt(frequency + 1);
        buf.writeUtf(partnerDimension, 256);
        buf.writeBlockPos(partner);
        buf.writeUtf(labelName, PortalLabel.MAX_NAME);
        buf.writeUtf(labelColor, 32);
        buf.writeVarInt(labelRange);
        buf.writeBoolean(labelDestination);
        buf.writeUtf(frameBlock, 256);
        buf.writeByteArray(mask);
        buf.writeVarInt(destination);
        HubOpenPayload.writeTargets(buf, targets);
        buf.writeVarInt(surface);
        buf.writeVarInt(particle);
        buf.writeVarInt(particleColor + 1);
        buf.writeUtf(message, 256);
    }

    /** Mask bytes for the largest portal (1024 blocks). */
    public static final int MAX_MASK = 1024 / 8 + 1;

    /** Whether the cell (u right, v up) of the portal's plane is a portal block. */
    public boolean portalAt(int u, int v) {
        if (u < 0 || v < 0 || u >= width || v >= height) {
            return false;
        }
        int bit = v * width + u;
        return bit / 8 < mask.length && (mask[bit / 8] & (1 << (bit % 8))) != 0;
    }

    public boolean hasFrequency() {
        return frequency >= 0;
    }

    /** The same data with a message for the editor. */
    public PortalInfoPayload withMessage(String key) {
        return new PortalInfoPayload(pos, dimension, lying, width, height, blocks, color, smartReturn, fixedLinks, targetDimension,
                target, targetWorks, linked, frequency, partnerDimension, partner, labelName, labelColor, labelRange,
                labelDestination, frameBlock, mask, destination, targets, surface, particle, particleColor, key);
    }

    public boolean hasFixedLink() {
        return !targetDimension.isEmpty();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
