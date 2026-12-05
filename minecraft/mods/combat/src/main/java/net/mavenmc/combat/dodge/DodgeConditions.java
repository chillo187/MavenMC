package net.mavenmc.combat.dodge;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;

/** When a player may roll (spec D4/D5). Same check on client (instant feedback) and server (authoritative). */
public final class DodgeConditions {
    public enum Result {
        OK, DISABLED, SPECTATOR, SLEEPING, RIDING, GLIDING, FLYING, SWIMMING, USING_ITEM, IN_AIR, HUNGRY
    }

    private DodgeConditions() {
    }

    public static Result check(Player player, boolean enabled, boolean hungerBlocksRoll) {
        if (!enabled) {
            return Result.DISABLED;
        }
        if (player.isSpectator()) {
            return Result.SPECTATOR;
        }
        if (player.isSleeping()) {
            return Result.SLEEPING;
        }
        if (player.isPassenger()) {
            return Result.RIDING;
        }
        if (player.isFallFlying() || player.isAutoSpinAttack()) {
            return Result.GLIDING;
        }
        if (player.getAbilities().flying) {
            return Result.FLYING;
        }
        if (player.isSwimming() || player.isEyeInFluid(FluidTags.WATER)) {
            return Result.SWIMMING;
        }
        if (player.isUsingItem()) {
            return Result.USING_ITEM;
        }
        if (!player.onGround()) {
            return Result.IN_AIR;
        }
        // Same rule as sprinting: more than 3 drumsticks (6 food points), unless the player can fly (creative).
        if (hungerBlocksRoll && !player.getFoodData().hasEnoughFood() && !player.getAbilities().mayfly) {
            return Result.HUNGRY;
        }
        return Result.OK;
    }
}
