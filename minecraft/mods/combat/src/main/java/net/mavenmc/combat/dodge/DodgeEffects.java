package net.mavenmc.combat.dodge;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Sound of a roll (vanilla sound, spec D10). */
public final class DodgeEffects {
    private DodgeEffects() {
    }

    /**
     * Plays the roll sound at the player. Called on both sides with the rolling player as "except": on the client it
     * plays at once for the roller only, on the server it reaches everyone nearby except the roller (who already
     * heard it), so nobody hears it twice and the roller hears it without network delay.
     */
    public static void play(Player player) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_SLIDE,
                SoundSource.PLAYERS, 0.6F, 1.3F);
    }
}
