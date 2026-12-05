package net.mavenmc.combat.client;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.network.GuardPayload;
import net.mavenmc.combat.network.GuardStatePayload;
import net.mavenmc.combat.weapon.Guard;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Client side of the guard (Epic Fight): holding the use key with a weapon that can guard raises the guard – the
 * player walks at half speed and cannot sprint. Looking at a block or at a peaceful entity keeps the vanilla use
 * (doors, chests, trading); an off-hand item with its own use (shield, food, bow) keeps it too. The server decides
 * about blocked hits; this class also shows the guard of other players.
 */
public final class GuardClient {
    /** Guard pose per player while the guard is up (own and other players). */
    private static final Map<Entity, Identifier> POSES = new WeakHashMap<>();
    private static boolean guarding;
    private static long stunnedUntil = Long.MIN_VALUE;

    private GuardClient() {
    }

    public static void reset() {
        guarding = false;
        stunnedUntil = Long.MIN_VALUE;
        POSES.clear();
    }

    /** The guard of what the own player holds, if guarding is possible on this server. */
    static Optional<Guard> guard(Minecraft minecraft) {
        CombatRulesPayload rules = AttackClient.rules();
        LocalPlayer player = minecraft.player;
        if (rules == null || !rules.guard() || player == null || minecraft.level == null) {
            return Optional.empty();
        }
        return WeaponTypes.wielding(minecraft.level.registryAccess(), player, rules.weaponTypesByName())
                .flatMap(wielding -> wielding.moveset().guard());
    }

    /**
     * Whether the use key raises the guard now instead of vanilla's use (MinecraftMixin calls this for every use).
     */
    public static boolean handlesUse(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || !CombatModeClient.inCombatMode() || guard(minecraft).isEmpty()) {
            return false;
        }
        ItemStack offHand = player.getOffhandItem();
        if (!offHand.isEmpty() && offHand.getUseAnimation() != ItemUseAnimation.NONE) {
            return false; // shield, food, bow, … in the off hand keep working
        }
        HitResult hit = minecraft.hitResult;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            return false;
        }
        return !(hit instanceof EntityHitResult entityHit) || entityHit.getEntity() instanceof Enemy;
    }

    /** Once per client tick: raises or lowers the own guard and keeps the guard poses shown. */
    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        // Once up, the guard stays while the key is held, wherever the crosshair moves (looking down at the ground
        // lowered it before); what the crosshair points at only matters when raising it.
        boolean target = guarding ? guard(minecraft).isPresent() && CombatModeClient.inCombatMode() : handlesUse(minecraft);
        boolean wanted = minecraft.options.keyUse.isDown() && target && player.onGround()
                && !AttackClient.isMovementLocked() && !isStunned(minecraft) && !player.isUsingItem();
        if (wanted != guarding) {
            guarding = wanted;
            ClientPlayNetworking.send(new GuardPayload(wanted));
            if (wanted) {
                guard(minecraft).ifPresent(guard -> raise(player, guard.animation()));
            } else {
                lower(player);
            }
        }
        if (guarding) {
            // Epic Fight: no sprinting while guarding.
            player.setSprinting(false);
            minecraft.options.keySprint.setDown(false);
        }
        // Back into the guard pose after a blocked hit's reaction.
        for (Map.Entry<Entity, Identifier> entry : POSES.entrySet()) {
            if (!CombatAnimations.isPlaying(entry.getKey())) {
                CombatAnimations.play(entry.getKey(), entry.getValue(), 3, 1.0F, Integer.MAX_VALUE / 4);
            }
        }
    }

    /** The server's news about a guard (own and other players). */
    public static void accept(Minecraft minecraft, GuardStatePayload payload) {
        if (minecraft.level == null) {
            return;
        }
        Entity entity = minecraft.level.getEntity(payload.entityId());
        if (!(entity instanceof AbstractClientPlayer player)) {
            return;
        }
        switch (payload.event()) {
            case RAISED -> raise(player, payload.animation());
            case LOWERED -> lower(player);
            case BLOCKED -> CombatAnimations.play(player, payload.animation(), 1, 1.0F, 10);
            case BROKEN -> {
                POSES.remove(player);
                CombatAnimations.play(player, payload.animation(), 1, 1.0F, payload.ticks());
                if (player == minecraft.player) {
                    guarding = false;
                    stunnedUntil = minecraft.level.getGameTime() + payload.ticks();
                }
            }
        }
    }

    private static void raise(AbstractClientPlayer player, Identifier pose) {
        POSES.put(player, pose);
        CombatAnimations.play(player, pose, 5, 1.0F, Integer.MAX_VALUE / 4);
    }

    private static void lower(AbstractClientPlayer player) {
        if (POSES.remove(player) != null) {
            CombatAnimations.stop(player, 5);
        }
    }

    /** An own attack starts: the guard goes down without ending the attack's animation (the server lowers it too). */
    static void lowerForAttack(LocalPlayer player) {
        guarding = false;
        POSES.remove(player);
    }

    /** Whether the own guard is up: half walking speed (KeyboardInputMixin). */
    public static boolean isGuarding() {
        return guarding;
    }

    /** Whether the own player is stunned by a guard break: no movement, attacks or rolls. */
    public static boolean isStunned(Minecraft minecraft) {
        return minecraft.level != null && minecraft.level.getGameTime() < stunnedUntil;
    }
}
