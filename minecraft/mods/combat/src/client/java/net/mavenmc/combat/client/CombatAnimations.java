package net.mavenmc.combat.client;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.mavenmc.combat.config.CombatConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;

/**
 * True Combat's animation layer on top of the Player Animation Library (PAL, ADR-0014). Animations are Bedrock JSON
 * files in {@code assets/<ns>/player_animations/}; their id is {@code <ns>:<animation name>}. The combat animations
 * ({@code ef_*}) are converted from Epic Fight by the Epic Fight Team, used with permission
 * (written permission, kept privately by the owner; converter tools/epicfight/ef_to_pal.py).
 */
public final class CombatAnimations {
    /** PAL layer of True Combat (priority above vanilla, below emote mods that use higher values). */
    public static final Identifier LAYER = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "combat");
    private static final int PRIORITY = 1000;
    /** Blend back into the stance at the end of an attack (Epic Fight blends into the living motion like this). */
    private static final int END_FADE_TICKS = 6;
    private static final Map<Entity, Integer> FADING_OUT = new WeakHashMap<>();
    /** Game time until which a player's attack runs: its own motion (root motion) does not end the animation. */
    private static final Map<Entity, Long> LOCKED_UNTIL = new WeakHashMap<>();
    private static int played;

    private CombatAnimations() {
    }

    /** Registers the layer for every player. Call once from the client initializer. */
    public static void initialize() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY, avatar -> {
            PlayerAnimationController controller = new PlayerAnimationController(avatar, (self, data, setter) -> PlayState.STOP);
            // Attack animations play at the weapon's attack speed (Epic Fight: attack speed / basis attack speed).
            controller.addModifierLast(new SpeedModifier(1.0F));
            controller.addModifierLast(new FirstPersonLift(avatar));
            firstPerson(controller, true);
            return controller;
        });
    }

    /**
     * Plays an animation on a player.
     *
     * @return {@code false} if the entity cannot be animated or the animation does not exist
     */
    public static boolean play(Entity entity, Identifier animation, int fadeTicks, float speed, int lockTicks) {
        return play(entity, animation, fadeTicks, speed, lockTicks, true);
    }

    /**
     * Plays an animation.
     *
     * @param endFade blend back into the stance before the animation ends (not for looping poses like the guard: they
     *                would fade out at the end of every loop)
     */
    public static boolean play(Entity entity, Identifier animation, int fadeTicks, float speed, int lockTicks, boolean endFade) {
        return play(entity, animation, fadeTicks, speed, lockTicks, endFade, true);
    }

    /**
     * Plays an animation.
     *
     * @param firstPerson show it in first person (setting {@code firstPersonView}); {@code false}: vanilla first person
     */
    public static boolean play(Entity entity, Identifier animation, int fadeTicks, float speed, int lockTicks, boolean endFade,
                               boolean firstPerson) {
        if (!(entity instanceof Avatar) || !((Object) entity instanceof IAnimatedAvatar animated)
                || !PlayerAnimResources.hasAnimation(animation)) {
            return false;
        }
        if (!(animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller)) {
            return false;
        }
        // A new attack replaces an ending one that is still fading out.
        controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
        FADING_OUT.remove(entity);
        LOCKED_UNTIL.put(entity, entity.level().getGameTime() + lockTicks);
        speed(controller).speed = Math.clamp(speed, 0.25F, 4.0F);
        firstPerson(controller, firstPerson);
        // Blend from the current pose (previous attack, stance or vanilla) into the attack, the short way round.
        controller.replaceAnimationWithFade(SlerpFade.in(fadeTicks), animation);
        // ... and back into the stance over the last ticks instead of snapping when the animation ends.
        if (endFade) {
            controller.addModifierLast(SlerpFade.atEnd(END_FADE_TICKS));
        }
        played++;
        WeaponTrails.start(entity, animation, Math.clamp(speed, 0.25F, 4.0F));
        return true;
    }

    /**
     * What a layer shows in first person (client setting {@code firstPersonView}): only the weapons (default – the
     * arms and shoulder armor covered too much of the view), arms and weapons like Epic Fight, or vanilla.
     *
     * @param allowed {@code false}: vanilla first person for this animation (e.g. the sprint cycle)
     */
    static void firstPerson(PlayerAnimationController controller, boolean allowed) {
        CombatConfig.FirstPersonView view = net.mavenmc.combat.TrueCombat.config().firstPersonView();
        if (!allowed || view == CombatConfig.FirstPersonView.VANILLA) {
            controller.setFirstPersonMode(FirstPersonMode.NONE);
            return;
        }
        boolean arms = view == CombatConfig.FirstPersonView.ARMS_AND_WEAPON;
        controller.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        controller.setFirstPersonConfiguration(new FirstPersonConfiguration()
                .setShowRightArm(arms).setShowLeftArm(arms).setShowRightItem(true).setShowLeftItem(true).setShowArmor(false));
    }

    /** Whether an attack-layer animation (attack, guard) runs on this player. */
    public static boolean isPlaying(Entity entity) {
        return (Object) entity instanceof IAnimatedAvatar animated
                && animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller
                && controller.isActive() && !FADING_OUT.containsKey(entity);
    }

    /** Ends the attack-layer animation of a player with a blend back into the stance (guard lowered). */
    public static void stop(Entity entity, int fadeTicks) {
        if ((Object) entity instanceof IAnimatedAvatar animated
                && animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller
                && controller.isActive()) {
            LOCKED_UNTIL.remove(entity);
            controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
            controller.addModifierLast(SlerpFade.now(fadeTicks));
            FADING_OUT.put(entity, fadeTicks);
        }
    }

    /** Plays an animation on the player with this entity id, if the client knows it. */
    public static void play(Minecraft minecraft, int entityId, Identifier animation, int fadeTicks, float speed, int lockTicks) {
        if (minecraft.level != null) {
            Entity entity = minecraft.level.getEntity(entityId);
            if (entity != null) {
                play(entity, animation, fadeTicks, speed, lockTicks);
            }
        }
    }

    /**
     * Ends attack animations of players that walk again (Epic Fight: after the recovery, moving cancels the rest of
     * the attack animation), so nobody slides along in an attack pose. While the own attack runs, walking is locked.
     */
    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null) {
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (!((Object) player instanceof IAnimatedAvatar animated)
                    || !(animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller)) {
                continue;
            }
            Integer left = FADING_OUT.get(player);
            if (left != null) {
                if (left <= 1) {
                    controller.stop();
                    controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
                    FADING_OUT.remove(player);
                } else {
                    FADING_OUT.put(player, left - 1);
                }
            } else if (controller.isActive() && walksOn(minecraft, player)
                    && minecraft.level.getGameTime() >= LOCKED_UNTIL.getOrDefault(player, Long.MIN_VALUE)
                    && !(player == minecraft.player && AttackClient.isMovementLocked())) {
                controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
                controller.addModifierLast(SlerpFade.now(END_FADE_TICKS));
                FADING_OUT.put(player, END_FADE_TICKS);
            }
        }
    }

    /**
     * Whether the player walks on by themselves. The own player: movement keys – the slide of the attack's root
     * motion is no walking (it used to cut the end of every last attack short, so the weapon snapped into the
     * stance). Other players: their movement (no input is known).
     */
    private static boolean walksOn(Minecraft minecraft, AbstractClientPlayer player) {
        if (player == minecraft.player) {
            return minecraft.player.input.getMoveVector().lengthSquared() > 0.0F;
        }
        return StanceAnimations.isMoving(player);
    }

    /** Shows one frame of an animation and holds it (animation test bench). */
    public static void showFrame(Entity entity, Identifier animation, float tick) {
        if ((Object) entity instanceof IAnimatedAvatar animated
                && animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller) {
            controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier || modifier instanceof SpeedModifier);
            // Speed 0 holds the animation exactly at this tick (pausing would keep the pose of the last frame).
            controller.addModifier(new SpeedModifier(0.0F), 0);
            controller.triggerAnimation(animation, tick);
        }
    }

    private static SpeedModifier speed(PlayerAnimationController controller) {
        for (AbstractModifier modifier : controller.getModifiers()) {
            if (modifier instanceof SpeedModifier speed) {
                return speed;
            }
        }
        SpeedModifier speed = new SpeedModifier(1.0F);
        controller.addModifier(speed, 0);
        return speed;
    }

    /** State of the attack layer of a player (animation test bench). */
    public static String debugState(Entity entity) {
        if (!((Object) entity instanceof IAnimatedAvatar animated)
                || !(animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller)) {
            return "no controller";
        }
        return "anim=" + (controller.getCurrentAnimation() == null ? null : controller.getCurrentAnimation().animation().getNameOrId())
                + " active=" + controller.isActive() + " state=" + controller.getAnimationState() + " ticks="
                + controller.getAnimationTicks() + " modifiers="
                + controller.getModifiers().stream().map(m -> m.getClass().getSimpleName()).toList();
    }

    /** Animations started on this client (client game test). */
    public static int played() {
        return played;
    }
}
