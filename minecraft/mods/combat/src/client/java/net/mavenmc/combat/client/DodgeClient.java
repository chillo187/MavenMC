package net.mavenmc.combat.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.dodge.DodgeEffects;
import net.mavenmc.combat.dodge.DodgeConditions;
import net.mavenmc.combat.dodge.DodgeMath;
import net.mavenmc.combat.network.DodgeStatePayload;
import net.mavenmc.combat.network.RollRequestPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec2;

/**
 * Client side of the dodge roll: a copy of the server state (simulated between updates), the local checks for
 * instant feedback, and the roll movement itself (player movement is client-controlled in Minecraft).
 * Client thread only.
 */
public final class DodgeClient {
    private static DodgeStatePayload rules;
    private static int rollsStarted;
    /** Game time of the last own roll: a new roll only when it has finished. */
    private static long lastRoll = Long.MIN_VALUE / 2;

    private DodgeClient() {
    }

    /** Applies a state update from the server. */
    public static void accept(DodgeStatePayload payload) {
        rules = payload;
    }

    /** Forgets the state when leaving a world (a server without True Combat sends none: no rolling there). */
    public static void reset() {
        rules = null;
        lastRoll = Long.MIN_VALUE / 2;
    }

    /** The current server rules, or {@code null} if the server does not have True Combat. */
    public static DodgeStatePayload rules() {
        return rules;
    }

    private static void notReady(Minecraft minecraft) {
        if (TrueCombat.config().notReadySound()) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.6F));
        }
    }

    /** Number of rolls started on this client since the game started (used by the client game test). */
    public static int rollsStarted() {
        return rollsStarted;
    }

    /**
     * Starts a roll if the server allows rolling, the conditions are met and the stamina is there.
     *
     * @return {@code true} if the roll started
     */
    public static boolean tryRoll(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || rules == null) {
            return false;
        }
        if (DodgeConditions.check(player, rules.enabled()) != DodgeConditions.Result.OK) {
            return false;
        }
        if (GuardClient.isStunned(minecraft)) {
            return false;
        }
        long now = player.level().getGameTime();
        if (now - lastRoll < DodgeMath.MIN_TICKS_BETWEEN_ROLLS) {
            return false; // the previous roll is still running
        }
        // Rolls cost stamina; the server checks again and takes it.
        if (!StaminaClient.affords(rules.cost())) {
            notReady(minecraft);
            return false;
        }
        Vec2 input = player.input.getMoveVector();
        double[] direction = DodgeMath.worldDirection(input.x, input.y, player.getYRot());
        // Same block vanilla uses for walking friction: just below the player's feet.
        BlockPos below = BlockPos.containing(player.getX(), player.getBoundingBox().minY - 0.5000001, player.getZ());
        float friction = player.level().getBlockState(below).getBlock().getFriction();
        double speed = DodgeMath.startSpeed(rules.distance(), friction, player.isInWater());
        player.setDeltaMovement(direction[0] * speed, player.getDeltaMovement().y, direction[1] * speed);
        DodgeEffects.play(player);
        DodgeAnimations.start(player, (float) direction[0], (float) direction[1]);
        ClientPlayNetworking.send(new RollRequestPayload((float) direction[0], (float) direction[1]));
        rollsStarted++;
        lastRoll = now;
        return true;
    }
}
