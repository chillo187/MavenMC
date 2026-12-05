package net.mavenmc.combat.client;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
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
    private static final int END_FADE_TICKS = 4;
    private static final Map<Entity, Integer> FADING_OUT = new WeakHashMap<>();
    private static int played;

    private CombatAnimations() {
    }

    /** Registers the layer for every player. Call once from the client initializer. */
    public static void initialize() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY, avatar -> {
            PlayerAnimationController controller = new PlayerAnimationController(avatar, (self, data, setter) -> PlayState.STOP);
            // In first person the arms and the held items follow the animation (otherwise attacks would be invisible).
            controller.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            controller.setFirstPersonConfiguration(new FirstPersonConfiguration()
                    .setShowRightArm(true).setShowLeftArm(true).setShowRightItem(true).setShowLeftItem(true).setShowArmor(true));
            return controller;
        });
    }

    /**
     * Plays an animation on a player.
     *
     * @return {@code false} if the entity cannot be animated or the animation does not exist
     */
    public static boolean play(Entity entity, Identifier animation, int fadeTicks) {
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
        if (fadeTicks > 0
                ? controller.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fadeTicks, EasingType.EASE_IN_OUT_SINE), animation)
                : controller.triggerAnimation(animation)) {
            // Blend back into the stance over the last ticks instead of snapping when the animation ends.
            controller.addModifierLast(AbstractFadeModifier.standardFadeOut(END_FADE_TICKS, EasingType.EASE_IN_OUT_SINE));
            played++;
            return true;
        }
        return false;
    }

    /** Plays an animation on the player with this entity id, if the client knows it. */
    public static void play(Minecraft minecraft, int entityId, Identifier animation, int fadeTicks) {
        if (minecraft.level != null) {
            Entity entity = minecraft.level.getEntity(entityId);
            if (entity != null) {
                play(entity, animation, fadeTicks);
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
                    controller.removeModifierIf(modifier -> modifier instanceof FadeOut);
                    FADING_OUT.remove(player);
                } else {
                    FADING_OUT.put(player, left - 1);
                }
            } else if (controller.isActive() && StanceAnimations.isMoving(player)
                    && !(player == minecraft.player && AttackClient.isMovementLocked())) {
                controller.addModifierLast(new FadeOut(END_FADE_TICKS));
                FADING_OUT.put(player, END_FADE_TICKS);
            }
        }
    }

    /** Shows one frame of an animation and holds it (animation test bench). */
    public static void showFrame(Entity entity, Identifier animation, float tick) {
        if ((Object) entity instanceof IAnimatedAvatar animated
                && animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller) {
            controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
            controller.triggerAnimation(animation, tick);
        }
    }

    /** Pauses or resumes the attack layer of a player (animation test bench). */
    public static void setPaused(Entity entity, boolean paused) {
        if ((Object) entity instanceof IAnimatedAvatar animated
                && animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller) {
            if (paused) {
                controller.pause();
            } else {
                controller.unpause();
            }
        }
    }

    /** State of the attack layer of a player (animation test bench). */
    public static String debugState(Entity entity) {
        if (!((Object) entity instanceof IAnimatedAvatar animated)
                || !(animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller)) {
            return "no controller";
        }
        return "active=" + controller.isActive() + " state=" + controller.getAnimationState() + " ticks="
                + controller.getAnimationTicks() + " modifiers="
                + controller.getModifiers().stream().map(m -> m.getClass().getSimpleName()).toList();
    }

    /** Animations started on this client (client game test). */
    public static int played() {
        return played;
    }
}
