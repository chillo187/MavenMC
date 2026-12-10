package net.mavenmc.backpacks;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Magnet module (modules rework, spec section 13): with a Universal Attractor (True Accessories) in the magnet bay of the
 * worn backpack, items within {@link #RANGE} blocks fly to the player – the same range as the Attractor worn on the
 * belt – and {@link BackpackPickup} puts them into the backpack first.
 */
public final class BackpackMagnet {
    /** Range in blocks, as the Universal Attractor worn in the belt slot (True Accessories). */
    public static final double RANGE = 5.0;
    private static final double SPEED = 0.45;
    /** The magnet runs every second tick. */
    private static final int INTERVAL = 2;

    private BackpackMagnet() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(BackpackMagnet::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            pullItems(player);
        }
    }

    /** Whether the worn backpack has a magnet module installed. */
    public static boolean active(ServerPlayer player) {
        return BackpackModule.active(BackSlot.worn(player), BackpackModule.MAGNET);
    }

    /** Lets items within range fly to the player; returns how many. */
    public static int pullItems(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !active(player)) {
            return 0;
        }
        Vec3 target = player.position().add(0, player.getBbHeight() * 0.5, 0);
        int pulled = 0;
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(RANGE), entity -> entity.isAlive() && !entity.hasPickUpDelay())) {
            Vec3 towards = target.subtract(item.position());
            double distance = towards.length();
            if (distance > RANGE || distance < 0.01) {
                continue;
            }
            item.setDeltaMovement(towards.scale(Math.min(SPEED, distance) / distance));
            item.needsSync = true;
            pulled++;
        }
        return pulled;
    }
}
