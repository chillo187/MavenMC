package net.mavenmc.testmod.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Encodes and decodes every payload to make sure the wire format round-trips. */
class PayloadCodecTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
    }

    @Test
    void requestRoundTrips() {
        ServerInfoRequestPayload original = new ServerInfoRequestPayload(42);
        RegistryFriendlyByteBuf buffer = newBuffer();

        ServerInfoRequestPayload.CODEC.encode(buffer, original);

        assertEquals(original, ServerInfoRequestPayload.CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void responseRoundTrips() {
        ServerInfoResponsePayload original = new ServerInfoResponsePayload(7, 3);
        RegistryFriendlyByteBuf buffer = newBuffer();

        ServerInfoResponsePayload.CODEC.encode(buffer, original);

        assertEquals(original, ServerInfoResponsePayload.CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }
}
