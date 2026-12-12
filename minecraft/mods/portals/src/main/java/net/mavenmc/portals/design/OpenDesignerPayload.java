package net.mavenmc.portals.design;

import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.label.PortalLabel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: open the designer for a new portal at the Portal Control Block {@code pos} (TP8f); with a placed
 * blueprint (TP8g) its settings and progress ({@code done} of {@code total} frame blocks), else {@code blueprint} null.
 */
public record OpenDesignerPayload(BlockPos pos, Direction facing, Blueprint blueprint, int done, int total) implements CustomPacketPayload {
    public static final Type<OpenDesignerPayload> TYPE = new Type<>(TruePortals.id("open_designer"));
    public static final StreamCodec<FriendlyByteBuf, OpenDesignerPayload> CODEC =
            CustomPacketPayload.codec(OpenDesignerPayload::write, OpenDesignerPayload::read);

    public OpenDesignerPayload(BlockPos pos, Direction facing) {
        this(pos, facing, null, 0, 0);
    }

    private static OpenDesignerPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Direction facing = Direction.from2DDataValue(buf.readVarInt());
        if (!buf.readBoolean()) {
            return new OpenDesignerPayload(pos, facing);
        }
        Blueprint blueprint = new Blueprint("", pos.asLong(), facing.get2DDataValue(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readUtf(256), buf.readUtf(PortalLabel.MAX_NAME), buf.readVarInt() - 1,
                buf.readVarInt(), buf.readUtf(256), Long.MIN_VALUE, buf.readVarInt());
        return new OpenDesignerPayload(pos, facing, blueprint, buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(facing.get2DDataValue());
        buf.writeBoolean(blueprint != null);
        if (blueprint != null) {
            buf.writeVarInt(blueprint.form());
            buf.writeVarInt(blueprint.width());
            buf.writeVarInt(blueprint.height());
            buf.writeVarInt(blueprint.orientation());
            buf.writeVarInt(blueprint.color());
            buf.writeUtf(blueprint.frame(), 256);
            buf.writeUtf(blueprint.name(), PortalLabel.MAX_NAME);
            buf.writeVarInt(blueprint.frequency() + 1);
            buf.writeVarInt(blueprint.ignition());
            buf.writeUtf(blueprint.item(), 256);
            buf.writeVarInt(blueprint.style());
            buf.writeVarInt(done);
            buf.writeVarInt(total);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
