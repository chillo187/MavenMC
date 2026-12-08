package net.mavenmc.accessories.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.mavenmc.accessories.DoubleJumpPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Double jump input (Rabbit-Foot Shoes): in the air, release jump and press it again – once per air time. Port of
 * Artifacts' {@code CloudInABottleInputHandler} (MIT). The jump runs at once on the client for a smooth feel; the
 * server checks and applies it as well ({@link AccessoryAbilities#tryDoubleJump}).
 */
final class DoubleJumpClient {
    private static boolean canDoubleJump;
    private static boolean releasedJump;

    private DoubleJumpClient() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(DoubleJumpClient::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || player.input == null) {
            return;
        }
        if (player.onGround() || player.onClimbable() || player.isInWater()) {
            releasedJump = false;
            canDoubleJump = true;
        } else if (!player.input.keyPresses.jump()) {
            releasedJump = true;
        } else if (canDoubleJump && releasedJump && !player.getAbilities().flying && !player.isPassenger()) {
            canDoubleJump = false;
            if (AccessoryAbilities.has(player, Ability.DOUBLE_JUMP)) {
                ClientPlayNetworking.send(DoubleJumpPayload.INSTANCE);
                AccessoryAbilities.doubleJump(player);
            }
        }
    }
}
