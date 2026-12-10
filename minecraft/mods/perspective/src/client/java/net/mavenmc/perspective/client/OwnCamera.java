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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Camera of the shoulder view and the free view. It has its own view direction (turned by the mouse). Whenever the
 * player attacks or uses something he looks at the point under the crosshair, so {@code hitResult}, the player's view
 * direction, arrows and the server agree on the target, which other mods (True Combat) rely on.
 *
 * <p>Shoulder view: the player always looks at that point. Free view: the player turns into the walking direction and
 * otherwise stays as he is.
 */
public final class OwnCamera {
    private static final double AIM_RANGE = 96.0;
    /** While nothing is used, the player does not turn sideways for things closer than this. */
    private static final double MIN_IDLE_DISTANCE = 2.5;
    /** Below this distance from the eye to the target a direction makes no sense. */
    private static final double MIN_AIM_DISTANCE = 0.3;
    private static final double TURN_SPEED = 14.0;
    /** Turning into the walking direction at 100 %. */
    private static final double WALK_TURN_SPEED = 12.0;
    private static final double TICK_SECONDS = 0.05;
    /** After an attack or use the player keeps facing the target for a moment. */
    private static final long FACING_NANOS = 250_000_000L;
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
    private static long facingUntil;
    private static boolean sprintInput;

    private OwnCamera() {
    }

    /** Whether our camera is in use right now (not while spectating another entity or sleeping). */
    public static boolean active() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        return player != null && minecraft.level != null && Views.current(minecraft).ownCamera()
                && minecraft.getCameraEntity() == player && !player.isSleeping();
    }

    private static boolean free() {
        return Views.current(Minecraft.getInstance()) == View.FREE;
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

    /** Mouse movement: turns the camera, in the shoulder view also the player ({@code turnPlayer}). */
    public static void turn(LocalPlayer player, double dx, double dy, Runnable turnPlayer) {
        sync(player);
        if (!free()) {
            turnPlayer.run();
        }
        yaw += (float) dx * 0.15F;
        pitch = Mth.clamp(pitch + (float) dy * 0.15F, -90.0F, 90.0F);
        lastYaw = player.getYRot();
        lastPitch = player.getXRot();
    }

    /** Elytra flight: new direction of the camera; the player follows in {@link #pick}. */
    static void look(LocalPlayer player, float newYaw, float newPitch) {
        sync(player);
        yaw += AimMath.wrapDegrees(newYaw - yaw);
        pitch = Mth.clamp(newPitch, -90.0F, 90.0F);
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
        long timer = FrameTimer.begin();
        PerspectiveConfig config = TruePerspectiveClient.config();
        long now = System.nanoTime();
        double seconds = (now - placedAt) / 1.0e9;
        placedAt = now;
        float targetSide = config.side() == Side.LEFT ? -1.0F : 1.0F;
        sidePosition = placed ? sidePosition + (targetSide - sidePosition) * AimMath.ease(seconds, SIDE_SPEED) : targetSide;

        double scale = player.getScale() / 100.0;
        boolean free = free();
        Vec3 back = Vec3.directionFromRotation(pitch, yaw).scale(-(free ? config.freeDistance() : config.distance())
                * Math.max(scale, mountScale(player)));
        double radians = Math.toRadians(yaw);
        double side = free ? 0.0 : config.sideways() * scale * sidePosition;
        // While flying with roll, "beside" tilts with the camera.
        double tilt = Math.toRadians(Flight.roll());
        double level = side * Math.cos(tilt);
        Vec3 beside = new Vec3(-Math.cos(radians) * level, free ? 0.0 : config.height() * scale, -Math.sin(radians) * level)
                .add(Vec3.directionFromRotation(pitch - 90.0F, yaw).scale(-side * Math.sin(tilt)));

        // First to the side, then back: a wall behind the player only shortens the distance, so the head does not slide
        // in front of the crosshair. Walls pull the camera in at once; afterwards it glides back.
        float share = AimMath.ease(seconds, ZOOM_OUT_SPEED);
        sideReach = glide(sideReach, freeShare(player, eye, beside), share);
        Vec3 shoulder = eye.add(beside.scale(sideReach));
        backReach = glide(backReach, freeShare(player, shoulder, back), share);
        placed = true;
        Vec3 position = shoulder.add(back.scale(backReach));
        offset = position.subtract(player.getEyePosition(partialTick));
        FrameTimer.end(timer);
        return position;
    }

    /** Big mounts need a camera further away. Vanilla's own rule: the camera distance of the mount, 4 blocks is normal. */
    private static double mountScale(LocalPlayer player) {
        return player.getVehicle() instanceof LivingEntity mount
                ? mount.getScale() * mount.getAttributeValue(Attributes.CAMERA_DISTANCE) / 4.0 / 100.0 : 0.0;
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
     * deciding about reach and what is in the way. Afterwards the player turns: to that point at once while a button is
     * held; otherwise smoothly, in the shoulder view to that point, in the free view only while gliding.
     */
    public static HitResult pick(LocalPlayer player, float partialTick, Supplier<HitResult> vanillaPick) {
        long timer = FrameTimer.begin();
        sync(player);
        float[] exact = aim(player, partialTick, 0.0);
        FrameTimer.end(timer);
        HitResult result = withRotation(player, exact[0], exact[1], vanillaPick);
        timer = FrameTimer.begin();

        long now = System.nanoTime();
        float share = AimMath.ease((now - turnedAt) / 1.0e9, TURN_SPEED);
        turnedAt = now;
        if (acting(player)) {
            rotate(player, exact[0], exact[1]);
        } else if (Flight.active()) {
            rotate(player, yaw, pitch);
        } else if (!free() || player.isFallFlying()) {
            float[] idle = free() ? new float[] {yaw, pitch} : aim(player, partialTick, MIN_IDLE_DISTANCE);
            rotate(player, AimMath.approach(player.getYRot(), idle[0], share),
                    player.getXRot() + (idle[1] - player.getXRot()) * share);
        }
        FrameTimer.end(timer);
        return result;
    }

    static boolean acting(LocalPlayer player) {
        var options = Minecraft.getInstance().options;
        if (player.isUsingItem() || options.keyAttack.isDown() || options.keyUse.isDown()) {
            facingUntil = System.nanoTime() + FACING_NANOS;
            return true;
        }
        return System.nanoTime() - facingUntil < 0;
    }

    /** Runs {@code action} with the player looking at the point under the crosshair (picks of other mods). */
    public static <T> T lookingAtTarget(LocalPlayer player, Supplier<T> action) {
        sync(player);
        float[] exact = aim(player, 1.0F, 0.0);
        return withRotation(player, exact[0], exact[1], action);
    }

    /** Before an attack or use: the player looks at the target, and the server knows it. */
    public static void faceTarget(LocalPlayer player) {
        sync(player);
        facingUntil = System.nanoTime() + FACING_NANOS;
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

    static <T> T withRotation(LocalPlayer player, float newYaw, float newPitch, Supplier<T> action) {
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

    /**
     * Walking input relative to the camera. In the free view the player first turns towards the walking direction;
     * the walking direction itself follows the keys at once.
     */
    public static float[] walkingInput(LocalPlayer player, float left, float forward) {
        sync(player);
        boolean walking = left != 0.0F || forward != 0.0F;
        boolean turning = free() && !acting(player) && !player.isFallFlying();
        if (walking && turning && (player.getVehicle() == null || player.getVehicle() instanceof LivingEntity)) {
            double speed = WALK_TURN_SPEED * TruePerspectiveClient.config().turnSpeed() / 100.0;
            float share = AimMath.ease(TICK_SECONDS, speed);
            // Under water the player also swims up and down with the camera; on land he looks straight ahead.
            float wantedPitch = player.isUnderWater() ? pitch * forward / (float) Math.hypot(left, forward) : 0.0F;
            rotate(player, AimMath.approach(player.getYRot(), AimMath.walkingYaw(left, forward, yaw), share),
                    player.getXRot() + (wantedPitch - player.getXRot()) * share);
        }
        sprintInput = turning ? walking : forward > 1.0E-5F;
        return AimMath.rotateInput(left, forward, yaw - player.getYRot());
    }

    /** Steering a mount with the keys: in the free view the rider looks ahead unless he attacks or uses something. */
    static void riding(LocalPlayer player, float heading, boolean forward) {
        sprintInput = forward;
        if (active() && free() && !acting(player)) {
            sync(player);
            float share = AimMath.ease(TICK_SECONDS, WALK_TURN_SPEED);
            rotate(player, AimMath.approach(player.getYRot(), heading, share), player.getXRot() * (1.0F - share));
        }
    }

    /** Turns camera and player by the same amount (the mount turned below them). */
    static void carry(LocalPlayer player, float degrees) {
        sync(player);
        rotate(player, player.getYRot() + degrees, player.getXRot());
        yaw += degrees;
    }

    /**
     * Whether the keys allow sprinting: forward in the shoulder view (turning the input must not let the player sprint
     * sideways), any direction in the free view, because the player turns there.
     */
    public static boolean pressesForward() {
        return sprintInput;
    }
}
