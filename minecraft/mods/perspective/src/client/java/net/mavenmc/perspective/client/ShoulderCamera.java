package net.mavenmc.perspective.client;

import java.util.function.Supplier;
import net.mavenmc.perspective.config.PerspectiveConfig;
import net.mavenmc.perspective.view.AimMath;
import net.mavenmc.perspective.view.Side;
import net.mavenmc.perspective.view.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Camera of the shoulder view. It has its own view direction (turned by the mouse); the player looks at the point
 * under the crosshair. So {@code hitResult}, the player's view direction, arrows and the server agree on the target,
 * which other mods (True Combat, True HealthBar) rely on.
 */
public final class ShoulderCamera {
    private static final double AIM_RANGE = 96.0;
    /** While nothing is used, the player does not turn sideways for things closer than this. */
    private static final double MIN_IDLE_DISTANCE = 2.5;
    /** Below this distance from the eye to the target a direction makes no sense. */
    private static final double MIN_AIM_DISTANCE = 0.3;
    private static final double TURN_SPEED = 14.0;
    private static final double SIDE_SPEED = 10.0;
    private static final double ZOOM_OUT_SPEED = 8.0;
    private static final double WALL_GAP = 0.05;

    private static @Nullable LocalPlayer owner;
    private static float yaw;
    private static float pitch;
    /** Rotation of the player after our last change; any difference comes from outside (teleport, boat, command). */
    private static float lastYaw;
    private static float lastPitch;
    /** Camera position relative to the player's eye. */
    private static Vec3 offset = Vec3.ZERO;
    private static float sidePosition;
    /** Share of the way to the side and to the back that blocks leave free. */
    private static double sideReach = 1.0;
    private static double backReach = 1.0;
    private static boolean placed;
    private static long placedAt;
    private static long turnedAt;
    /** Forward part of the walking input before it was turned. */
    private static float forwardInput;

    private ShoulderCamera() {
    }

    /** Whether the shoulder camera is in use right now (not while spectating another entity or sleeping). */
    public static boolean active() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null && minecraft.level != null && Views.current(minecraft) == View.SHOULDER
                && minecraft.getCameraEntity() == player && !player.isSleeping();
    }

    static void reset() {
        owner = null;
        placed = false;
    }

    /** Leaving the view: the player looks where the camera looked. */
    static void leave(@Nullable LocalPlayer player) {
        if (player != null && player == owner) {
            sync(player);
            rotate(player, yaw, pitch);
        }
    }

    /** Takes over turns of the player that did not come from us. */
    private static void sync(LocalPlayer player) {
        if (owner != player) {
            owner = player;
            yaw = player.getYRot();
            pitch = player.getXRot();
            offset = Vec3.ZERO;
            turnedAt = System.nanoTime();
        } else {
            yaw += AimMath.wrapDegrees(player.getYRot() - lastYaw);
            pitch = Mth.clamp(pitch + player.getXRot() - lastPitch, -90.0F, 90.0F);
        }
        lastYaw = player.getYRot();
        lastPitch = player.getXRot();
    }

    /** Mouse movement, after the player was turned by the same amount. */
    public static void turn(LocalPlayer player, double dx, double dy, Runnable turnPlayer) {
        sync(player);
        turnPlayer.run();
        yaw += (float) dx * 0.15F;
        pitch = Mth.clamp(pitch + (float) dy * 0.15F, -90.0F, 90.0F);
        lastYaw = player.getYRot();
        lastPitch = player.getXRot();
    }

    public static float yaw(LocalPlayer player) {
        sync(player);
        return yaw;
    }

    public static float pitch(LocalPlayer player) {
        sync(player);
        return pitch;
    }

    // ---- Camera position ----

    /** Camera position beside and behind the player; blocks push it towards the eye. */
    public static Vec3 place(LocalPlayer player, Vec3 eye, float partialTick) {
        PerspectiveConfig config = TruePerspectiveClient.config();
        long now = System.nanoTime();
        double seconds = (now - placedAt) / 1.0e9;
        placedAt = now;
        float targetSide = config.side() == Side.LEFT ? -1.0F : 1.0F;
        sidePosition = placed ? sidePosition + (targetSide - sidePosition) * AimMath.ease(seconds, SIDE_SPEED) : targetSide;

        double scale = player.getScale() / 100.0;
        Vec3 back = Vec3.directionFromRotation(pitch, yaw).scale(-config.distance() * scale);
        double radians = Math.toRadians(yaw);
        double side = config.sideways() * scale * sidePosition;
        Vec3 beside = new Vec3(-Math.cos(radians) * side, config.height() * scale, -Math.sin(radians) * side);

        // First to the side, then back: a wall behind the player only shortens the distance, so the head does not slide
        // in front of the crosshair. Walls pull the camera in at once; afterwards it glides back.
        float share = AimMath.ease(seconds, ZOOM_OUT_SPEED);
        sideReach = glide(sideReach, freeShare(player, eye, beside), share);
        Vec3 shoulder = eye.add(beside.scale(sideReach));
        backReach = glide(backReach, freeShare(player, shoulder, back), share);
        placed = true;
        Vec3 position = shoulder.add(back.scale(backReach));
        offset = position.subtract(player.getEyePosition(partialTick));
        return position;
    }

    private static double glide(double current, double free, float share) {
        return placed && free > current ? current + (free - current) * share : free;
    }

    /** Share (0–1) of the way without a block, checked at 8 points like vanilla's camera. */
    private static double freeShare(LocalPlayer player, Vec3 start, Vec3 way) {
        double length = way.length();
        if (length < 1.0e-4) {
            return 1.0;
        }
        double free = 1.0;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 from = start.add(((corner & 1) * 2 - 1) * 0.1, ((corner >> 1 & 1) * 2 - 1) * 0.1, ((corner >> 2 & 1) * 2 - 1) * 0.1);
            BlockHitResult hit = player.level().clip(new ClipContext(from, from.add(way), ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) {
                free = Math.min(free, Math.max(0.0, hit.getLocation().distanceTo(from) - WALL_GAP) / length);
            }
        }
        return free;
    }

    // ---- Aiming ----

    /** The point under the crosshair: first block or entity on the camera's line of sight beyond the player. */
    private static Vec3 aimPoint(LocalPlayer player, float partialTick, double minDistance) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 direction = Vec3.directionFromRotation(pitch, yaw);
        Vec3 camera = eye.add(offset);
        // Start beside the player: what stands between the camera and the player is not a target.
        Vec3 start = camera.add(direction.scale(Math.max(0.0, eye.subtract(camera).dot(direction))));
        Vec3 end = start.add(direction.scale(AIM_RANGE));
        BlockHitResult block = player.level().clip(new ClipContext(start, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
        Vec3 target = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, start, target,
                new AABB(start, target).inflate(1.0), EntitySelector.CAN_BE_PICKED, start.distanceToSqr(target));
        if (entity != null) {
            target = entity.getLocation();
        }
        return start.distanceTo(target) < minDistance ? start.add(direction.scale(minDistance)) : target;
    }

    /** Yaw and pitch from the player's eye to the point under the crosshair. */
    private static float[] aim(LocalPlayer player, float partialTick, double minDistance) {
        Vec3 way = aimPoint(player, partialTick, minDistance).subtract(player.getEyePosition(partialTick));
        if (way.length() < MIN_AIM_DISTANCE) {
            return new float[] {yaw, pitch};
        }
        return new float[] {AimMath.yawTo(way.x, way.z), AimMath.pitchTo(way.x, way.y, way.z)};
    }

    /**
     * Runs vanilla's crosshair pick with the player looking exactly at the point under the crosshair. Vanilla keeps
     * deciding about reach and what is in the way. Afterwards the player turns towards that point: smoothly while
     * walking around, at once while a button is held.
     */
    public static HitResult pick(LocalPlayer player, float partialTick, Supplier<HitResult> vanillaPick) {
        sync(player);
        float[] exact = aim(player, partialTick, 0.0);
        HitResult result = withRotation(player, exact[0], exact[1], vanillaPick);

        long now = System.nanoTime();
        float share = AimMath.ease((now - turnedAt) / 1.0e9, TURN_SPEED);
        turnedAt = now;
        if (acting(player)) {
            rotate(player, exact[0], exact[1]);
        } else {
            float[] idle = aim(player, partialTick, MIN_IDLE_DISTANCE);
            rotate(player, AimMath.approach(player.getYRot(), idle[0], share),
                    player.getXRot() + (idle[1] - player.getXRot()) * share);
        }
        return result;
    }

    private static boolean acting(LocalPlayer player) {
        var options = Minecraft.getInstance().options;
        return player.isUsingItem() || options.keyAttack.isDown() || options.keyUse.isDown();
    }

    /** Before an attack or use: the player looks at the target, and the server knows it. */
    public static void faceTarget(LocalPlayer player) {
        sync(player);
        float[] exact = aim(player, 1.0F, 0.0);
        boolean turned = Math.abs(AimMath.wrapDegrees(exact[0] - player.getYRot())) > 1.0F
                || Math.abs(exact[1] - player.getXRot()) > 1.0F;
        rotate(player, exact[0], exact[1]);
        if (turned && !player.isPassenger()) {
            player.connection.send(new ServerboundMovePlayerPacket.Rot(player.getYRot(), player.getXRot(), player.onGround(),
                    player.horizontalCollision));
        }
    }

    private static void rotate(LocalPlayer player, float newYaw, float newPitch) {
        float yawStep = AimMath.wrapDegrees(newYaw - player.getYRot());
        float pitchStep = Mth.clamp(newPitch, -90.0F, 90.0F) - player.getXRot();
        player.setYRot(player.getYRot() + yawStep);
        player.setXRot(player.getXRot() + pitchStep);
        player.yRotO += yawStep;
        player.xRotO += pitchStep;
        Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            vehicle.onPassengerTurned(player);
        }
        lastYaw = player.getYRot();
        lastPitch = player.getXRot();
    }

    private static HitResult withRotation(LocalPlayer player, float newYaw, float newPitch, Supplier<HitResult> action) {
        float oldYaw = player.getYRot();
        float oldPitch = player.getXRot();
        float oldYawO = player.yRotO;
        float oldPitchO = player.xRotO;
        float oldHead = player.yHeadRot;
        float oldHeadO = player.yHeadRotO;
        player.setYRot(newYaw);
        player.setXRot(newPitch);
        player.yRotO = newYaw;
        player.xRotO = newPitch;
        player.yHeadRot = newYaw;
        player.yHeadRotO = newYaw;
        try {
            return action.get();
        } finally {
            player.setYRot(oldYaw);
            player.setXRot(oldPitch);
            player.yRotO = oldYawO;
            player.xRotO = oldPitchO;
            player.yHeadRot = oldHead;
            player.yHeadRotO = oldHeadO;
        }
    }

    // ---- Walking ----

    /** Walking input relative to the camera (the player looks slightly inwards). */
    public static float[] walkingInput(LocalPlayer player, float left, float forward) {
        sync(player);
        forwardInput = forward;
        return AimMath.rotateInput(left, forward, yaw - player.getYRot());
    }

    /** Whether the player really presses forward: turning the input must not let him sprint sideways. */
    public static boolean pressesForward() {
        return forwardInput > 1.0E-5F;
    }
}
