package net.mavenmc.essentials.shulker;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: a click on or with a box (package E5). The server checks everything again and moves the items.
 *
 * @param containerId the menu the player sees (ignored if another one is open by now)
 * @param slot        menu slot clicked
 * @param action      ordinal of the {@link BoxAction}
 * @param selected    box slot chosen with the mouse wheel, or -1
 * @param single      move one item instead of the stack
 */
public record BoxActionPayload(int containerId, int slot, int action, int selected, boolean single) implements CustomPacketPayload {
    public static final Type<BoxActionPayload> TYPE = new Type<>(TrueEssentials.id("box_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BoxActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BoxActionPayload::containerId,
            ByteBufCodecs.VAR_INT, BoxActionPayload::slot,
            ByteBufCodecs.VAR_INT, BoxActionPayload::action,
            ByteBufCodecs.VAR_INT, BoxActionPayload::selected,
            ByteBufCodecs.BOOL, BoxActionPayload::single,
            BoxActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
