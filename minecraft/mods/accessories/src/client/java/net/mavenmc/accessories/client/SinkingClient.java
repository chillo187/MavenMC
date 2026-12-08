package net.mavenmc.accessories.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Charm of Sinking on the client (the client moves its own player): in water the wearer sinks instead of floating;
 * holding jump still swims up. Together with full speed in water (attribute) the wearer walks the sea floor like on
 * land – Artifacts' "sinking" (which uses the Expandability library on Fabric).
 */
final class SinkingClient {
    private static final double SINK_PER_TICK = 0.03;
    private static final double MAX_SINK_SPEED = -0.4;

    private SinkingClient() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            LocalPlayer player = client.player;
            if (player == null || player.input == null || !player.isInWater() || player.input.keyPresses.jump()
                    || player.getAbilities().flying || !AccessoryAbilities.has(player, Ability.SINKING)) {
                return;
            }
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, Math.max(MAX_SINK_SPEED, motion.y - SINK_PER_TICK), motion.z);
        });
    }
}
