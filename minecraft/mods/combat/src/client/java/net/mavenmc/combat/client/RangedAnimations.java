package net.mavenmc.combat.client;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.enums.PlayState;
import java.util.Map;
import java.util.WeakHashMap;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.ChargedProjectiles;

/**
 * Bow and crossbow animations (phase E3): drawing a bow aims, letting go shoots; loading a crossbow reloads, holding a
 * loaded one aims, firing it shoots. Aim and shot exist straight, up and down: three layers, the up and down ones laid
 * over the straight one with the weight |pitch| / 90 ({@link PitchBlend}). Upper body only – the legs keep the stance.
 * Visual only, decided by every client for every player it sees. First person stays vanilla.
 */
public final class RangedAnimations {
    private static final Identifier MID = id("ranged");
    private static final Identifier UP = id("ranged_up");
    private static final Identifier DOWN = id("ranged_down");
    /** Above the stance (900), below attacks (1000). */
    private static final int PRIORITY = 950;
    private static final int FADE_TICKS = 3;

    enum State {
        NONE(null, 0), BOW_AIM("bow_aim", 0), BOW_SHOT("bow_shot", 3), CROSSBOW_RELOAD(null, 0),
        CROSSBOW_AIM("crossbow_aim", 0), CROSSBOW_SHOT("crossbow_shot", 8);

        /** Base name of the straight/up/down animations, or null. */
        final String pitched;
        /** Ticks a shot plays (0: as long as the condition holds). */
        final int ticks;

        State(String pitched, int ticks) {
            this.pitched = pitched;
            this.ticks = ticks;
        }
    }

    private record Shown(State state, int left) {
    }

    private static final Map<AbstractClientPlayer, Shown> SHOWN = new WeakHashMap<>();
    /** Players whose layers fade out; stopped when the count reaches 0. */
    private static final Map<AbstractClientPlayer, Integer> FADING = new WeakHashMap<>();

    private RangedAnimations() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, path);
    }

    public static void initialize() {
        register(MID, 0, null);
        register(UP, 1, player -> pitchWeight(player, true));
        register(DOWN, 2, player -> pitchWeight(player, false));
    }

    private static void register(Identifier layer, int offset, java.util.function.Function<AbstractClientPlayer, Float> weight) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(layer, PRIORITY + offset, avatar -> {
            PlayerAnimationController controller = new PlayerAnimationController(avatar, (self, data, setter) -> PlayState.STOP);
            CombatAnimations.firstPerson(controller, false);
            if (weight != null && avatar instanceof AbstractClientPlayer player) {
                controller.addModifierLast(new PitchBlend(() -> weight.apply(player)));
            }
            return controller;
        });
    }

    /** Weight of the up (or down) pose: how far the player looks up (down), 0..1. */
    static float pitchWeight(AbstractClientPlayer player, boolean up) {
        float pitch = player.getXRot(); // positive = down
        return Math.clamp((up ? -pitch : pitch) / 90.0F, 0.0F, 1.0F);
    }

    public static void clear() {
        SHOWN.clear();
        ARROWS.clear();
        FADING.clear();
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null) {
            return;
        }
        boolean active = AttackClient.rules() != null && TrueCombat.config().combatStances();
        for (AbstractClientPlayer player : minecraft.level.players()) {
            Shown shown = SHOWN.getOrDefault(player, new Shown(State.NONE, 0));
            State wanted = active ? wanted(player, shown) : State.NONE;
            Integer fading = FADING.get(player);
            if (fading != null) {
                if (fading <= 1) {
                    FADING.remove(player);
                    if (wanted == State.NONE) {
                        stopAll(player);
                    }
                } else {
                    FADING.put(player, fading - 1);
                }
            }
            if (wanted != shown.state()) {
                FADING.remove(player);
                if (wanted == State.NONE) {
                    fadeOut(player);
                    FADING.put(player, FADE_TICKS);
                } else {
                    show(player, wanted);
                }
                SHOWN.put(player, new Shown(wanted, wanted.ticks));
            } else if (shown.left() > 0) {
                SHOWN.put(player, new Shown(shown.state(), shown.left() - 1));
            }
        }
    }

    /** The state a player should show now, from what it does and what it showed. */
    static State wanted(AbstractClientPlayer player, Shown shown) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping() || player.isFallFlying()
                || player.isSwimming() || player.isVisuallySwimming()) {
            return State.NONE;
        }
        if (player.isUsingItem()) {
            ItemUseAnimation use = player.getUseItem().getUseAnimation();
            if (use == ItemUseAnimation.BOW) {
                return State.BOW_AIM;
            }
            if (use == ItemUseAnimation.CROSSBOW) {
                return State.CROSSBOW_RELOAD;
            }
            return State.NONE;
        }
        if (shown.state() == State.BOW_AIM && holds(player, BowItem.class) != null) {
            return State.BOW_SHOT; // the bow was let go
        }
        ItemStack crossbow = holds(player, CrossbowItem.class);
        if (crossbow != null && loaded(crossbow)) {
            return State.CROSSBOW_AIM;
        }
        if (shown.state() == State.CROSSBOW_AIM && crossbow != null) {
            return State.CROSSBOW_SHOT; // the crossbow was fired
        }
        if ((shown.state() == State.BOW_SHOT || shown.state() == State.CROSSBOW_SHOT) && shown.left() > 0) {
            return shown.state();
        }
        return State.NONE;
    }

    private static ItemStack holds(AbstractClientPlayer player, Class<?> type) {
        if (type.isInstance(player.getMainHandItem().getItem())) {
            return player.getMainHandItem();
        }
        return type.isInstance(player.getOffhandItem().getItem()) ? player.getOffhandItem() : null;
    }

    private static boolean loaded(ItemStack crossbow) {
        ChargedProjectiles charged = crossbow.get(DataComponents.CHARGED_PROJECTILES);
        return charged != null && !charged.isEmpty();
    }

    private static void show(AbstractClientPlayer player, State state) {
        if (!((Object) player instanceof IAnimatedAvatar animated)) {
            return;
        }
        Identifier mid = null;
        Identifier up = null;
        Identifier down = null;
        if (state == State.CROSSBOW_RELOAD) {
            mid = id("combat_crossbow_reload_arms");
        } else if (state.pitched != null) {
            mid = id("combat_" + state.pitched + "_mid_upper");
            up = id("combat_" + state.pitched + "_up_upper");
            down = id("combat_" + state.pitched + "_down_upper");
        }
        play(animated, MID, mid);
        play(animated, UP, up);
        play(animated, DOWN, down);
    }

    private static void play(IAnimatedAvatar animated, Identifier layer, Identifier animation) {
        if (!(animated.playerAnimLib$getAnimation(layer) instanceof PlayerAnimationController controller)) {
            return;
        }
        controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
        if (animation != null && PlayerAnimResources.hasAnimation(animation)) {
            controller.replaceAnimationWithFade(SlerpFade.in(FADE_TICKS), animation);
        } else if (controller.isActive()) {
            controller.stop();
        }
    }

    private static void fadeOut(AbstractClientPlayer player) {
        if (!((Object) player instanceof IAnimatedAvatar animated)) {
            return;
        }
        for (Identifier layer : new Identifier[]{MID, UP, DOWN}) {
            if (animated.playerAnimLib$getAnimation(layer) instanceof PlayerAnimationController controller && controller.isActive()) {
                controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
                controller.addModifierLast(SlerpFade.now(FADE_TICKS));
            }
        }
    }

    private static void stopAll(AbstractClientPlayer player) {
        if (!((Object) player instanceof IAnimatedAvatar animated)) {
            return;
        }
        for (Identifier layer : new Identifier[]{MID, UP, DOWN}) {
            if (animated.playerAnimLib$getAnimation(layer) instanceof PlayerAnimationController controller) {
                controller.stop();
                controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
            }
        }
    }

    /** A bow or crossbow in the right hand: drawn in the left hand while an animation drives the pose (mixin). */
    public static boolean rangedInRightHand(ItemStack stack) {
        return stack != null && (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem);
    }

    /** Whether the bow/crossbow swap to the left hand is on (with the combat stances, whose animations hold it there). */
    public static boolean leftHanded() {
        return TrueCombat.config().combatStances();
    }

    /** Item render states of the arrows on the string, per player (submitted nodes are drawn at the end of the frame). */
    private static final Map<Integer, ItemStackRenderState> ARROWS = new java.util.HashMap<>();

    /** Animation bench only: shows the arrow on the string without drawing the bow (static aim frames). */
    public static boolean benchArrow;

    /** Whether this player draws a bow (in the right hand) right now. */
    public static boolean drawsBow(ArmedEntityRenderState state) {
        return (benchArrow && state.rightHandItemStack.getItem() instanceof BowItem) || state instanceof HumanoidRenderState humanoid && humanoid.isUsingItem && humanoid.useItemHand == InteractionHand.MAIN_HAND
                && state.rightHandItemStack.getItem() instanceof BowItem;
    }

    /** The arrow on the string: what the own player will shoot, an arrow for others (their inventory is not known). */
    public static ItemStack arrowInHand(ArmedEntityRenderState state) {
        if (isArrow(state.leftHandItemStack)) {
            return state.leftHandItemStack;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (state instanceof AvatarRenderState avatar && minecraft.player != null && avatar.id == minecraft.player.getId()) {
            ItemStack projectile = minecraft.player.getProjectile(state.rightHandItemStack);
            if (!projectile.isEmpty()) {
                return projectile;
            }
        }
        return new ItemStack(Items.ARROW);
    }

    /** Arrows in the off hand are the ones on the string (the other hand stays free then). */
    public static boolean isArrow(ItemStack stack) {
        return net.minecraft.world.item.ProjectileWeaponItem.ARROW_ONLY.test(stack);
    }

    /** Render state of the arrow on the string for this player, updated for this frame. */
    public static ItemStackRenderState arrowState(ArmedEntityRenderState state, ItemStack arrow) {
        int id = state instanceof AvatarRenderState avatar ? avatar.id : 0;
        ItemStackRenderState arrowState = ARROWS.computeIfAbsent(id, key -> new ItemStackRenderState());
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(id) instanceof net.minecraft.world.entity.LivingEntity owner) {
            minecraft.getItemModelResolver().updateForLiving(arrowState, arrow, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, owner);
        } else {
            arrowState.clear();
        }
        return arrowState;
    }

    /** Turns the arrow in the right hand so it lies on the string, pointing at the bow. */
    public static void arrowGrip(PoseStack poseStack) {
        poseStack.translate(0.0F, arrowShift, 0.0F);
        poseStack.rotateDegrees(Axis.XP, arrowRot[0]);
        poseStack.rotateDegrees(Axis.YP, arrowRot[1]);
        poseStack.rotateDegrees(Axis.ZP, arrowRot[2]);
    }

    /**
     * Arrow turn in the hand (degrees about x, y, z) and shift along its shaft (blocks): the nock at the right hand,
     * the head past the bow (checked on the animation bench, which can change them).
     */
    public static final float[] arrowRot = {0.0F, 0.0F, -135.0F};
    public static float arrowShift = -0.3F;

    /** What the ranged layers show for this player (client game test, bench). */
    public static String current(AbstractClientPlayer player) {
        return SHOWN.getOrDefault(player, new Shown(State.NONE, 0)).state().name();
    }
}
