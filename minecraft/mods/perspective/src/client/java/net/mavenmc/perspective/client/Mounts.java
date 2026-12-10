package net.mavenmc.perspective.client;

import net.mavenmc.perspective.config.MotionConfig;
import net.mavenmc.perspective.view.AimMath;
import net.mavenmc.perspective.view.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemSteerable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.jspecify.annotations.Nullable;

/**
 * Riding with the keys: W forward, A and D turn the mount, and the rider looks around without changing its direction.
 * Used in first person and in our own views for horses and their relatives, camels, pigs, striders and happy ghasts.
 * Vanilla turns a mount to where the rider looks; while the mount moves, the rider therefore looks ahead for a moment.
 */
public final class Mounts {
    /** Degrees per tick at 100 %. The free camera is further away, there the same turn looks slower (owner's check). */
    private static final float TURN_PER_TICK = 5.0F;
    private static final float TURN_PER_TICK_FREE = 10.0F;
    /** How quickly turning starts and stops, share per tick. */
    private static final float TURN_EASE = 0.35F;
    private static final float TURN_EASE_FREE = 0.6F;
    /** Walking speed of the reference: a third of the full speed. */
    private static final float WALK_SHARE = 0.33F;
    /** In first person and in the shoulder view the rider looks at most this far to the side. */
    private static final float LOOK_LIMIT = 90.0F;

    private static @Nullable Entity mount;
    /** Current turning speed in degrees per tick. */
    private static float turning;
    /** Turns of the mount so far, before and after the last tick; the view is carried along smoothly between them. */
    private static float carriedBefore;
    private static float carriedAfter;
    private static float carriedView;

    private Mounts() {
    }

    /** The mount the player steers with the keys, or null. */
    private static @Nullable LivingEntity steered(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(player.getVehicle() instanceof LivingEntity vehicle) || vehicle.getControllingPassenger() != player
                || !(vehicle instanceof AbstractHorse || vehicle instanceof ItemSteerable || vehicle instanceof HappyGhast)
                || !TruePerspectiveClient.config().motion().mountSteering() || minecraft.getCameraEntity() != player) {
            return null;
        }
        View view = Views.current(minecraft);
        return view == View.FIRST_PERSON || view.ownCamera() ? vehicle : null;
    }

    public static boolean active(@Nullable LocalPlayer player) {
        return player != null && steered(player) != null;
    }

    private static void follow(LivingEntity vehicle) {
        if (mount != vehicle) {
            mount = vehicle;
            turning = 0.0F;
            carriedBefore = 0.0F;
            carriedAfter = 0.0F;
            carriedView = 0.0F;
        }
    }

    /** Once per tick: the keys become turning and riding forward. Returns the forward input of the mount. */
    public static float input(LocalPlayer player, float left, float forward) {
        LivingEntity vehicle = steered(player);
        if (vehicle == null) {
            return forward;
        }
        follow(vehicle);
        MotionConfig config = TruePerspectiveClient.config().motion();
        boolean free = Views.current(Minecraft.getInstance()) == View.FREE;
        float wanted = -Math.signum(left) * (free ? TURN_PER_TICK_FREE : TURN_PER_TICK) * config.mountSteerSpeed() / 100.0F;
        turning += (wanted - turning) * (free ? TURN_EASE_FREE : TURN_EASE);
        if (Math.abs(turning) < 0.01F) {
            turning = 0.0F;
        }
        OwnCamera.riding(player, vehicle.getYRot(), forward > 1.0E-5F);
        boolean walking = config.mountWalk() && vehicle instanceof AbstractHorse && forward > 0.0F
                && !Minecraft.getInstance().options.keySprint.isDown();
        return walking ? forward * WALK_SHARE : forward;
    }

    /** Runs vanilla's ridden movement with the rider looking where the mount goes. */
    public static void travel(LocalPlayer player, Runnable vanillaTravel) {
        LivingEntity vehicle = steered(player);
        if (vehicle == null) {
            vanillaTravel.run();
            return;
        }
        follow(vehicle);
        float before = vehicle.getYRot();
        float pitch = player.getXRot();
        if (vehicle instanceof HappyGhast) {
            // Vanilla lets a ghast follow the look only slowly. With the direction set here nothing is left to follow.
            vehicle.setYRot(before + turning);
            // For climbing with the look (setting); in the free view that is the camera.
            pitch = OwnCamera.active() ? OwnCamera.pitch(player) : pitch;
        }
        OwnCamera.withRotation(player, before + turning, pitch, () -> {
            vanillaTravel.run();
            return null;
        });
        carriedBefore = carriedAfter;
        // A mount that refuses to turn (a sitting camel) does not carry the view either.
        carriedAfter += AimMath.wrapDegrees(vehicle.getYRot() - before);
    }

    /** Once per frame: the view turns along with the mount and stays within the limit. */
    public static void frame(float partialTick) {
        long timer = FrameTimer.begin();
        carryView(partialTick);
        FrameTimer.end(timer);
    }

    private static void carryView(float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        LivingEntity vehicle = player == null ? null : steered(player);
        if (vehicle == null) {
            mount = null;
            return;
        }
        follow(vehicle);
        float carried = Mth.lerp(partialTick, carriedBefore, carriedAfter);
        float step = carried - carriedView;
        carriedView = carried;
        boolean ownCamera = OwnCamera.active();
        float look = (ownCamera ? OwnCamera.yaw(player) : player.getYRot()) + step;
        if (Views.current(Minecraft.getInstance()) != View.FREE) {
            float heading = vehicle.getYRot() - (carriedAfter - carried);
            float aside = AimMath.wrapDegrees(look - heading);
            float excess = aside - Mth.clamp(aside, -LOOK_LIMIT, LOOK_LIMIT);
            step -= excess;
        }
        if (step != 0.0F) {
            if (ownCamera) {
                OwnCamera.carry(player, step);
            } else {
                player.setYRot(player.getYRot() + step);
                player.yRotO += step;
                player.yBob += step;
                player.yBobO += step;
            }
        }
    }

    /**
     * Look direction for the server. It turns the mount to it like vanilla, so other players would see the mount turn
     * with every look around; therefore it gets the direction of the mount unless the rider attacks or uses something.
     */
    public static float yawForServer(LocalPlayer player, float yaw) {
        LivingEntity vehicle = steered(player);
        return vehicle == null || OwnCamera.acting(player) ? yaw : vehicle.getYRot();
    }
}
