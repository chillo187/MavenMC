package net.mavenmc.perspective.client;

import net.mavenmc.perspective.config.MotionConfig;
import net.mavenmc.perspective.view.AimMath;
import net.mavenmc.perspective.view.Orientation;
import net.mavenmc.perspective.view.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jspecify.annotations.Nullable;

/**
 * Elytra flight with roll, pitch and yaw in first person and in our own views. Only the look direction reaches the
 * game (yaw and pitch of the player), so flight physics, fireworks and the server stay vanilla; the roll exists only on
 * this screen. There is no thrust.
 */
public final class Flight {
    /** Degrees per unit of mouse movement, like vanilla's turning. */
    private static final double MOUSE_DEGREES = 0.15;
    private static final double KEY_YAW_SPEED = 45.0;
    private static final double KEY_ROLL_SPEED = 120.0;
    /** Turning speed in a curve at 90 degrees of roll and full banking, degrees per second. */
    private static final double BANKING_SPEED = 45.0;
    private static final double LEVEL_SPEED = 1.5;
    /** Levelling out after the flight. */
    private static final double END_SPEED = 8.0;
    private static final double MAX_FRAME_SECONDS = 0.1;

    private static @Nullable Orientation attitude;
    private static @Nullable LocalPlayer owner;
    /** Look direction after our last change; any difference comes from outside (teleport, command). */
    private static float lastYaw;
    private static float lastPitch;
    /** Mouse movement that smoothing has not applied yet, in degrees. */
    private static double pendingMouse;
    private static double pendingPitch;
    /** Current speed of the keys, -1 to 1. */
    private static double keySpeed;
    private static float roll;
    private static long frameAt;

    private Flight() {
    }

    private static boolean rightView(Minecraft minecraft) {
        View view = Views.current(minecraft);
        return view == View.FIRST_PERSON || view.ownCamera();
    }

    /** Whether the player steers with three axes right now. */
    public static boolean active() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null && player.isFallFlying() && minecraft.getCameraEntity() == player
                && TruePerspectiveClient.config().motion().elytraFlight() && rightView(minecraft);
    }

    /** Tilt of the camera to the right in degrees. */
    public static float roll() {
        return roll;
    }

    /** Mouse movement while {@link #active()}. */
    public static void mouse(double dx, double dy) {
        MotionConfig config = TruePerspectiveClient.config().motion();
        int sideways = config.swapRollAndYaw() ? config.yawSensitivity() : config.rollSensitivity();
        pendingMouse += dx * MOUSE_DEGREES * sideways / 100.0;
        pendingPitch += dy * MOUSE_DEGREES * config.pitchSensitivity() / 100.0 * (config.invertPitch() ? -1.0 : 1.0);
    }

    /** Once per frame, before the camera is placed. */
    public static void frame() {
        Minecraft minecraft = Minecraft.getInstance();
        long now = System.nanoTime();
        double seconds = Math.min(MAX_FRAME_SECONDS, (now - frameAt) / 1.0e9);
        frameAt = now;
        if (minecraft.isPaused()) {
            return;
        }
        if (!active()) {
            attitude = null;
            roll = rightView(minecraft) && minecraft.player == owner ? roll * (1.0F - AimMath.ease(seconds, END_SPEED)) : 0.0F;
            if (Math.abs(roll) < 0.05F) {
                roll = 0.0F;
            }
            return;
        }
        long timer = FrameTimer.begin();
        steer(minecraft, minecraft.player, seconds);
        FrameTimer.end(timer);
    }

    private static void steer(Minecraft minecraft, LocalPlayer player, double seconds) {
        MotionConfig config = TruePerspectiveClient.config().motion();
        boolean ownCamera = OwnCamera.active();
        float yaw = ownCamera ? OwnCamera.yaw(player) : player.getYRot();
        float pitch = ownCamera ? OwnCamera.pitch(player) : player.getXRot();
        if (attitude == null || owner != player) {
            attitude = new Orientation(yaw, pitch, owner == player ? roll : 0.0F);
            owner = player;
            pendingMouse = 0.0;
            pendingPitch = 0.0;
            keySpeed = 0.0;
        } else if (Math.abs(AimMath.wrapDegrees(yaw - lastYaw)) > 0.01F || Math.abs(pitch - lastPitch) > 0.01F) {
            attitude.set(yaw, pitch, roll);
        }

        float share = config.smoothing() == 0 ? 1.0F : AimMath.ease(seconds, 600.0 / config.smoothing());
        double mouse = pendingMouse * share;
        double down = pendingPitch * share;
        pendingMouse -= mouse;
        pendingPitch -= down;
        int keys = (minecraft.options.keyRight.isDown() ? 1 : 0) - (minecraft.options.keyLeft.isDown() ? 1 : 0);
        keySpeed += (keys - keySpeed) * share;
        double keyTurn = keySpeed * seconds * (config.swapRollAndYaw()
                ? KEY_ROLL_SPEED * config.rollSensitivity() : KEY_YAW_SPEED * config.yawSensitivity()) / 100.0;
        double rolling = config.swapRollAndYaw() ? keyTurn : mouse;

        attitude.roll(rolling);
        attitude.pitch(down);
        attitude.yaw(config.swapRollAndYaw() ? mouse : keyTurn);
        attitude.turn(Math.sin(Math.toRadians(attitude.roll())) * Math.cos(Math.toRadians(attitude.pitch()))
                * BANKING_SPEED * config.banking() / 100.0 * seconds);
        if (config.levelOut() && Math.abs(rolling) < 0.01) {
            attitude.roll(-attitude.roll() * AimMath.ease(seconds, LEVEL_SPEED));
        }

        roll = attitude.roll();
        lastYaw = attitude.yaw();
        lastPitch = attitude.pitch();
        if (ownCamera) {
            OwnCamera.look(player, lastYaw, lastPitch);
            lastYaw = OwnCamera.yaw(player);
            lastPitch = OwnCamera.pitch(player);
        } else {
            float step = AimMath.wrapDegrees(lastYaw - player.getYRot());
            float pitchStep = lastPitch - player.getXRot();
            player.setYRot(player.getYRot() + step);
            player.setXRot(lastPitch);
            player.yRotO += step;
            player.xRotO += pitchStep;
            // The held item swings after fast turns; at the top of a loop the yaw jumps without a real turn.
            player.yBob += step;
            player.yBobO += step;
            lastYaw = player.getYRot();
            lastPitch = player.getXRot();
        }
    }

    /** The own character in the world takes the attitude of the flight instead of vanilla's slight tilt. */
    public static void pose(EntityRenderState state) {
        if (attitude == null || !active() || !(state instanceof AvatarRenderState avatar)) {
            return;
        }
        float scale = avatar.fallFlyingScale();
        avatar.bodyRot = AimMath.approach(avatar.bodyRot, attitude.yaw(), scale);
        avatar.yRot *= 1.0F - scale;
        avatar.xRot = attitude.pitch();
        avatar.shouldApplyFlyingYRot = true;
        avatar.flyingYRot = (float) Math.toRadians(roll) * scale;
    }
}
