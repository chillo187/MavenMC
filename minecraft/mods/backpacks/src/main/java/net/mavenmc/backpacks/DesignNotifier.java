package net.mavenmc.backpacks;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells players when they unlock a design (owner request 2026-12-09: a toast like a vanilla advancement). Once per
 * second the earned designs (ignoring creative mode) are compared with the ones the player was already told about;
 * every new one is sent to the client. The first check for a player only records the current state, so designs
 * earned before this feature existed raise no toasts.
 */
public final class DesignNotifier {
    private static final int INTERVAL = 20;

    /** Bit mask of the designs the player has been told about (by ordinal). */
    public static final AttachmentType<Integer> KNOWN = AttachmentRegistry.create(TrueBackpacks.id("known_designs"),
            builder -> builder.persistent(Codec.INT).copyOnDeath());

    private DesignNotifier() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % INTERVAL != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                check(player);
            }
        });
    }

    /** Returns the bit mask of newly unlocked designs (also sent to the player). */
    public static int check(ServerPlayer player) {
        int earned = 0;
        for (BackpackDesign design : BackpackDesign.values()) {
            if (DesignUnlocks.earned(player, design) >= design.target()) {
                earned |= 1 << design.ordinal();
            }
        }
        Integer known = player.getAttached(KNOWN);
        if (known == null) {
            player.setAttached(KNOWN, earned);
            return 0;
        }
        int fresh = earned & ~known;
        if (fresh == 0) {
            return 0;
        }
        player.setAttached(KNOWN, known | fresh);
        for (BackpackDesign design : BackpackDesign.values()) {
            if ((fresh & 1 << design.ordinal()) != 0 && ServerPlayNetworking.canSend(player, DesignUnlockedPayload.TYPE)) {
                ServerPlayNetworking.send(player, new DesignUnlockedPayload(design.ordinal()));
            }
        }
        return fresh;
    }
}
