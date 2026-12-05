package net.mavenmc.combat.client;

import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.combat.attack.ComboState;
import net.mavenmc.combat.attack.HitMath;
import net.mavenmc.combat.network.AttackPayload;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.mavenmc.combat.weapon.WeaponType;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.phys.HitResult;

/**
 * Client side of weapon combos: replaces the vanilla attack click while a weapon (or the empty hand) is held and
 * the server runs the attack engine. The animation starts at once; the server decides about the hit.
 */
public final class AttackClient {
    private static CombatRulesPayload rules;
    private static final ComboState COMBO = new ComboState();
    private static int attacksStarted;

    private AttackClient() {
    }

    public static void accept(CombatRulesPayload payload) {
        rules = payload;
    }

    /** Rules of the server, or {@code null} if it does not run True Combat. */
    public static CombatRulesPayload rules() {
        return rules;
    }

    public static void reset() {
        rules = null;
        pending = null;
        COMBO.reset();
    }

    /**
     * Called instead of vanilla's attack click.
     *
     * @return {@code true} if True Combat handled the click (vanilla must not attack)
     */
    public static boolean onAttackPressed(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (rules == null || !rules.weaponMovesets() || player == null || minecraft.level == null || player.isUsingItem()
                || player.isSpectator()) {
            return false;
        }
        // Looking at a block: vanilla mining stays (weapons can still break cobwebs, grass, …).
        if (minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.BLOCK) {
            return false;
        }
        Optional<Holder.Reference<WeaponType>> holder = WeaponTypes.of(minecraft.level.registryAccess(), player.getMainHandItem(),
                rules.weaponTypesByName());
        if (holder.isEmpty()) {
            return false;
        }
        WeaponType type = holder.get().value();
        long now = minecraft.level.getGameTime();
        int index = COMBO.next(now, type.combo().size(), type.comboWindow());
        if (index < 0) {
            return true; // attack still running: ignore the click instead of a vanilla swing
        }
        WeaponAttack attack = type.combo().get(index);
        int length = HitMath.durationTicks(player.getCurrentItemAttackStrengthDelay(), attack.duration());
        COMBO.start(index, now, length, HitMath.hitTick(length, attack.hitAt()));
        float speed = type.playSpeed(player.getAttributeValue(Attributes.ATTACK_SPEED));
        if (COMBO.start() > now) {
            // Buffered tap: play the animation when the current attack has recovered, not in the middle of it
            // (starting early cut the previous swing short – spamming looked wild).
            pending = new PendingAnimation(COMBO.start(), attack.animation(), attack.fadeTicks(), speed);
        } else {
            pending = null;
            CombatAnimations.play(player, attack.animation(), attack.fadeTicks(), speed);
        }
        // Attacks are done from a standstill (Epic Fight): stop the sprint at once instead of sliding on.
        player.setSprinting(false);
        player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
        ClientPlayNetworking.send(AttackPayload.INSTANCE);
        attacksStarted++;
        return true;
    }

    /** Starts the animation of a buffered attack when that attack begins. */
    public static void tick(Minecraft minecraft) {
        if (pending != null && minecraft.player != null && minecraft.level != null
                && minecraft.level.getGameTime() >= pending.begin()) {
            CombatAnimations.play(minecraft.player, pending.animation(), pending.fadeTicks(), pending.speed());
            pending = null;
        }
    }

    private record PendingAnimation(long begin, Identifier animation, int fadeTicks, float speed) {
    }

    private static PendingAnimation pending;

    /** Whether the own attack is running: the walking input is ignored (KeyboardInputMixin). */
    public static boolean isMovementLocked() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && COMBO.isAttacking(minecraft.level.getGameTime());
    }

    /** Attacks started on this client (client game test). */
    public static int attacksStarted() {
        return attacksStarted;
    }

    /** Index of the last combo attack (client game test). */
    public static int comboIndex() {
        return COMBO.index();
    }
}
