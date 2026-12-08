package net.mavenmc.combat.client;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.enums.PlayState;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.Stance;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;

/**
 * Combat stances: while a player holds a weapon whose type has a {@link Stance}, its
 * idle/walk/run/sneak animation plays on a PAL layer below the attack layer. Purely visual and decided by every
 * client for every player it sees, so no network traffic is needed. In first person the vanilla arms stay.
 */
public final class StanceAnimations {
    public static final Identifier LAYER = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "stance");
    /** Below the attack layer (1000), so attacks cover the stance. */
    private static final int PRIORITY = 900;
    /** Blend time between stance motions (living motions blend over about this long). */
    private static final int FADE_TICKS = 5;
    /** Squared horizontal speed (blocks per tick) above which a player counts as moving. */
    private static final double MOVING = 0.02 * 0.02;
    private static final Map<AbstractClientPlayer, Identifier> CURRENT = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, Integer> FADING_OUT = new WeakHashMap<>();
    /** Ticks the vanilla pose stays after a vanilla arm swing (mining, placing): the swing must be visible. */
    private static final int SWING_HOLD_TICKS = 8;
    private static final Map<AbstractClientPlayer, Integer> SWING_HOLD = new WeakHashMap<>();

    private StanceAnimations() {
    }

    public static void initialize() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY, avatar -> {
            PlayerAnimationController controller = new PlayerAnimationController(avatar, (self, data, setter) -> PlayState.STOP);
            CombatAnimations.firstPerson(controller, true);
            // Walk and run cycles follow the player's speed like a movement animation.
            controller.addModifierLast(new SpeedModifier(1.0F));
            return controller;
        });
    }

    public static void clear() {
        CURRENT.clear();
        FADING_OUT.clear();
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null) {
            return;
        }
        CombatRulesPayload rules = AttackClient.rules();
        boolean active = rules != null && rules.weaponMovesets() && TrueCombat.config().combatStances();
        for (AbstractClientPlayer player : minecraft.level.players()) {
            Optional<Identifier> wanted = Optional.empty();
            Stance.Motion motion = motion(player);
            if (active && motion != null) {
                wanted = WeaponTypes.wielding(minecraft.level.registryAccess(), player, rules.weaponTypesByName())
                        .flatMap(wielding -> wielding.moveset().stance())
                        .flatMap(stance -> stance.animation(motion))
                        .or(() -> rangedStance(player, motion))
                        .filter(PlayerAnimResources::hasAnimation);
            }
            update(player, wanted.orElse(null), motion);
        }
    }

    /** Bow and crossbow stances (phase E3): hold, walk, run; the crossbow also while sneaking. */
    static Optional<Identifier> rangedStance(AbstractClientPlayer player, Stance.Motion motion) {
        String kind = ranged(player);
        if (kind == null || (motion == Stance.Motion.SNEAK && kind.equals("bow"))) {
            return Optional.empty();
        }
        String name = switch (motion) {
            case WALK -> "combat_walk_";
            case RUN -> "combat_run_";
            default -> "combat_hold_";
        };
        return Optional.of(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, name + kind));
    }

    /** "bow" or "crossbow" if the player holds one (main hand first), otherwise null. */
    static String ranged(AbstractClientPlayer player) {
        for (net.minecraft.world.item.ItemStack stack : new net.minecraft.world.item.ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof net.minecraft.world.item.CrossbowItem) {
                return "crossbow";
            }
            if (stack.getItem() instanceof net.minecraft.world.item.BowItem) {
                return "bow";
            }
        }
        return null;
    }

    /** Drawing a bow or loading a crossbow keeps the stance (the aim lies over its upper body). */
    private static boolean usesRanged(AbstractClientPlayer player) {
        net.minecraft.world.item.ItemUseAnimation use = player.getUseItem().getUseAnimation();
        return use == net.minecraft.world.item.ItemUseAnimation.BOW || use == net.minecraft.world.item.ItemUseAnimation.CROSSBOW;
    }

    /** The motion of a player, or {@code null} when the vanilla pose must stay (swimming, riding, using an item, …). */
    static Stance.Motion motion(AbstractClientPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping() || player.isFallFlying()
                || player.isSwimming() || player.isVisuallySwimming() || (player.isUsingItem() && !usesRanged(player))
                || player.getAbilities().flying) {
            return null;
        }
        // Vanilla arm swings (mining a block, placing, …) replace the stance for a moment, so they stay visible.
        if (player.isSwinging()) {
            SWING_HOLD.put(player, SWING_HOLD_TICKS);
            return null;
        }
        Integer hold = SWING_HOLD.get(player);
        if (hold != null) {
            if (hold <= 1) {
                SWING_HOLD.remove(player);
            } else {
                SWING_HOLD.put(player, hold - 1);
            }
            return null;
        }
        if (player.isCrouching()) {
            return Stance.Motion.SNEAK;
        }
        if (!isMoving(player)) {
            return Stance.Motion.IDLE;
        }
        return player.isSprinting() ? Stance.Motion.RUN : Stance.Motion.WALK;
    }

    /** Whether the player moved horizontally in the last tick. */
    static boolean isMoving(AbstractClientPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return dx * dx + dz * dz >= MOVING;
    }

    private static void update(AbstractClientPlayer player, Identifier wanted, Stance.Motion motion) {
        if (!((Object) player instanceof IAnimatedAvatar animated)
                || !(animated.playerAnimLib$getAnimation(LAYER) instanceof PlayerAnimationController controller)) {
            return;
        }
        // In first person the held pose shows, but the sprint cycle would swing the weapon through the
        // view: vanilla first person while running. Bows and crossbows keep vanilla first person (vanilla aims them
        // at the crosshair; the stance would hold them beside the view).
        CombatAnimations.firstPerson(controller, motion != Stance.Motion.RUN && ranged(player) == null);
        speed(controller).speed = motion == Stance.Motion.WALK || motion == Stance.Motion.RUN
                ? Math.clamp(player.walkAnimation.speed() * 1.16F, 0.3F, 2.0F) : 1.0F;
        Identifier current = CURRENT.get(player);
        if (wanted != null && !wanted.equals(current)) {
            controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
            FADING_OUT.remove(player);
            controller.replaceAnimationWithFade(SlerpFade.in(FADE_TICKS), wanted);
            CURRENT.put(player, wanted);
        } else if (wanted == null && current != null) {
            controller.addModifierLast(SlerpFade.now(FADE_TICKS));
            FADING_OUT.put(player, FADE_TICKS);
            CURRENT.remove(player);
        } else if (wanted == null && FADING_OUT.containsKey(player)) {
            int left = FADING_OUT.get(player) - 1;
            if (left <= 0) {
                controller.stop();
                controller.removeModifierIf(modifier -> modifier instanceof AbstractFadeModifier);
                FADING_OUT.remove(player);
            } else {
                FADING_OUT.put(player, left);
            }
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

    /** Animation the stance layer currently shows for this player (client game test). */
    public static Identifier current(AbstractClientPlayer player) {
        return CURRENT.get(player);
    }
}
