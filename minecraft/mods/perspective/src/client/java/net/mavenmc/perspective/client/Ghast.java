package net.mavenmc.perspective.client;

import net.mavenmc.perspective.config.MotionConfig;
import net.mavenmc.perspective.view.DoubleTap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Flying a happy ghast like in creative mode: it keeps its height, jump climbs, sneak sinks, sprint is faster, and it
 * stops at once. Sneaking twice gets off. In every view, so that the sneak key never means something else in mid-air.
 */
public final class Ghast {
    /** Vanilla's factors: {@code HappyGhast.getRiddenInput}, {@code travel} and the air drag in {@code travelFlying}. */
    private static final double INPUT_SCALE = 3.9;
    private static final double ACCELERATION = 5.0 / 3.0;
    private static final double DRAG = 0.91;
    private static final double VERTICAL_SHARE = 0.5;
    private static final float BACKWARD_SHARE = 0.5F;
    /** Ticks between the two presses for getting off. */
    private static final int DISMOUNT_WINDOW = 5;

    private static final DoubleTap SNEAK = new DoubleTap();
    private static final DoubleTap FORWARD = new DoubleTap();
    private static boolean sinking;
    private static boolean fast;
    private static @Nullable HappyGhast explained;

    private Ghast() {
    }

    private static boolean controls(LocalPlayer player) {
        return TruePerspectiveClient.config().motion().mountSteering()
                && player.getVehicle() instanceof HappyGhast ghast && ghast.getControllingPassenger() == player;
    }

    /** Once per tick: reads the keys. Vanilla and the server only hear of the sneak key when the rider wants to get off. */
    public static Input keys(@Nullable LocalPlayer player, Input keys) {
        if (player == null || !controls(player)) {
            SNEAK.reset();
            FORWARD.reset();
            sinking = false;
            fast = false;
            if (player == null || player.getVehicle() != explained) {
                explained = null;
            }
            return keys;
        }
        Options options = Minecraft.getInstance().options;
        if (player.getVehicle() != explained && player.getVehicle() instanceof HappyGhast ghast) {
            explained = ghast;
            player.sendOverlayMessage(Component.translatable("true_perspective.ghast.keys",
                    options.keyJump.getTranslatedKeyMessage(), options.keyShift.getTranslatedKeyMessage()));
        }
        boolean getOff = SNEAK.update(keys.shift(), DISMOUNT_WINDOW);
        sinking = keys.shift() && !getOff;
        fast = FORWARD.update(keys.forward(), options.sprintWindow().get()) || keys.sprint();
        return new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), getOff, keys.sprint());
    }

    /** Replaces vanilla's movement input of the ghast. The speeds are vanilla's at 100 %. */
    public static Vec3 input(LocalPlayer player, HappyGhast ghast, Vec3 vanilla) {
        if (!controls(player)) {
            return vanilla;
        }
        MotionConfig config = TruePerspectiveClient.config().motion();
        double forward = Math.signum(player.zza) * (player.zza < 0.0F ? BACKWARD_SHARE : 1.0F);
        double up = 0.0;
        if (config.ghastLook()) {
            double pitch = Math.toRadians(player.getXRot());
            up = -Math.sin(pitch) * forward;
            forward *= Math.cos(pitch);
        }
        up += (player.isJumping() ? VERTICAL_SHARE : 0.0) - (sinking ? VERTICAL_SHARE : 0.0);
        double flyingSpeed = ghast.getAttributeValue(Attributes.FLYING_SPEED);
        double speed = config.ghastSpeed() / 100.0 * (fast ? config.ghastBoost() / 100.0 : 1.0);
        Vec3 input = new Vec3(player.xxa, up, forward).scale(INPUT_SCALE * flyingSpeed * speed);
        if (!config.ghastGlide() && !ghast.isInLiquid()) {
            // Vanilla needs seconds to reach its speed and to stop. Starting with the final speed, it only keeps it.
            Vec3 pushed = input.lengthSqr() > 1.0 ? input.normalize() : input;
            ghast.setDeltaMovement(pushed.scale(flyingSpeed * ACCELERATION * DRAG / (1.0 - DRAG))
                    .yRot((float) -Math.toRadians(ghast.getYRot())));
        }
        return input;
    }
}
