package net.mavenmc.perspective.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.perspective.client.Flight;
import net.mavenmc.perspective.client.FrameTimer;
import net.mavenmc.perspective.client.TruePerspectiveClient;
import net.mavenmc.perspective.client.ViewName;
import net.mavenmc.perspective.client.Views;
import net.mavenmc.perspective.client.fade.CharacterFade;
import net.mavenmc.perspective.view.AimMath;
import net.mavenmc.perspective.view.View;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test with real key presses: F5 goes through all views and names them; in the free view the mouse turns only the
 * camera and the character (or his horse) goes where the keys point; in the shoulder view the camera
 * sits beside the player, U switches the side, attacks and blocks land under the crosshair, walking follows the camera
 * a wall pulls the camera in and the character with his equipment fades. Screenshots go to the log.
 */
public final class TruePerspectiveClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_perspective/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
            look(context, 0.0F, 0.0F);
            context.waitTicks(10);

            expectView(context, View.FIRST_PERSON, CameraType.FIRST_PERSON, null);
            f5(context);
            expectView(context, View.THIRD_PERSON, CameraType.THIRD_PERSON_BACK, "Third Person Vanilla");
            f5(context);
            expectView(context, View.THIRD_PERSON_FRONT, CameraType.THIRD_PERSON_FRONT, "Third Person Frontal Vanilla");
            f5(context);
            expectView(context, View.FREE, CameraType.THIRD_PERSON_BACK, "Free Third Person");
            freeView(context, world);
            measure(context, "free view");
            f5(context);
            expectView(context, View.SHOULDER, CameraType.THIRD_PERSON_BACK, "Shoulder Surfing Right");
            look(context, 0.0F, 0.0F);
            context.waitTicks(5);
            dump(context, "shoulder-right");
            measure(context, "shoulder view");

            double side = side(context);
            check(side > 0.6 && side < 0.9, "camera should be 0.75 to the right, is " + side);
            double back = context.computeOnClient(client -> toCamera(client).z);
            check(back < -3.7 && back > -4.2, "camera should be 4 blocks behind, is " + back);

            // A husk (does not burn in daylight) under the crosshair: the player turns to it and the attack hits it.
            world.getServer().runCommand("execute as @p at @s run summon minecraft:husk ~-0.75 ~ ~2.4 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:[\"aim\"]}");
            context.waitTicks(30);
            int zombie = context.computeOnClient(client -> client.hitResult instanceof EntityHitResult hit
                    && "minecraft:husk".equals(BuiltInRegistries.ENTITY_TYPE.getKey(hit.getEntity().getType()).toString())
                    ? hit.getEntity().getId() : -1);
            check(zombie >= 0, "the crosshair should hit the zombie in front of the camera, hits "
                    + context.computeOnClient(client -> String.valueOf(client.hitResult == null ? null : client.hitResult.getType())));
            float yaw = AimMath.wrapDegrees(context.computeOnClient(client -> client.player.getYRot()));
            check(yaw > 8.0F && yaw < 30.0F, "the player should look to the zombie on the right, yaw " + yaw);
            float cameraYaw = AimMath.wrapDegrees(context.computeOnClient(client -> client.gameRenderer.mainCamera().yRot()));
            check(Math.abs(cameraYaw) < 0.5F, "the camera itself must not turn, yaw " + cameraYaw);
            dump(context, "shoulder-target");
            float before = health(context, zombie);
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(20); // True Combat's fist attack needs a moment until it hits
            check(health(context, zombie) < before, "the attack in the shoulder view should hit the zombie");
            // True HealthBar (loaded in this test) finds the same mob with its own ray from the player's eye.
            check(healthBarTarget(context) == zombie, "True HealthBar should find the mob under the crosshair, found "
                    + healthBarTarget(context));

            // True Combat (loaded in this test): a sword combo hits the mob under the crosshair.
            world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:iron_sword");
            context.waitTicks(30);
            before = health(context, zombie);
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(8);
            dump(context, "shoulder-combat");
            context.waitTicks(12);
            float after = health(context, zombie);
            check(after < before, "the True Combat attack should hit the mob under the crosshair: " + before + " -> " + after);
            world.getServer().runCommand("kill @e[type=minecraft:husk]");
            world.getServer().runCommand("clear @p");
            context.waitTicks(40);

            // U: the other shoulder.
            context.getInput().pressKey(TruePerspectiveClient.SIDE_KEY);
            context.waitTicks(3);
            expectView(context, View.SHOULDER, CameraType.THIRD_PERSON_BACK, "Shoulder Surfing Left");
            context.waitTicks(20);
            side = side(context);
            check(side < -0.6 && side > -0.9, "camera should be 0.75 to the left, is " + side);
            dump(context, "shoulder-left");

            // Walking forward follows the camera, also while the player looks slightly inwards.
            Vec3 start = context.computeOnClient(client -> client.player.position());
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(20);
            context.getInput().releaseKey(options -> options.keyUp);
            context.waitTicks(5);
            Vec3 walked = context.computeOnClient(client -> client.player.position()).subtract(start);
            check(walked.z > 2.0 && Math.abs(walked.x) < 0.15, "walking should go straight along the camera, went " + walked);

            // Mouse: camera and player turn together; the crosshair block is the one that gets the new block.
            for (int i = 0; i < 4; i++) {
                context.getInput().moveCursor(0, 100);
                context.waitTicks(2);
            }
            context.waitTicks(15);
            world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:stone 8");
            context.waitTicks(5);
            BlockPos target = context.computeOnClient(client -> client.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().relative(hit.getDirection()) : null);
            float cameraPitch = context.computeOnClient(client -> client.gameRenderer.mainCamera().xRot());
            check(cameraPitch > 10.0F, "the mouse should turn the camera down, pitch " + cameraPitch + ", mouse grabbed "
                    + context.computeOnClient(client -> client.mouseHandler.isMouseGrabbed()));
            check(target != null, "looking down the crosshair should hit the ground, pitch " + cameraPitch);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(5);
            check(context.computeOnClient(client -> client.level.getBlockState(target).is(Blocks.STONE)),
                    "the block should be placed under the crosshair at " + target);
            dump(context, "shoulder-place");

            // A wall right behind the player pulls the camera in.
            look(context, 0.0F, 0.0F);
            world.getServer().runCommand("execute as @p at @s run fill ~-3 ~ ~-2 ~3 ~3 ~-2 minecraft:stone");
            context.waitTicks(10);
            back = context.computeOnClient(client -> toCamera(client).z);
            check(back > -2.1, "the wall should pull the camera in, is " + back);
            side = side(context);
            float alpha = context.computeOnClient(client -> CharacterFade.alpha());
            check(alpha < 0.8F && alpha >= 0.5F, "the character should fade near the camera, opacity " + alpha);
            check(side < -0.6, "the camera should stay beside the head at a wall, is " + side);
            dump(context, "shoulder-wall");

            fadeWithEquipment(context, world);

            // Back to first person: the player looks where the camera looked.
            f5(context);
            expectView(context, View.FIRST_PERSON, CameraType.FIRST_PERSON, "First-Person");
            yaw = AimMath.wrapDegrees(context.computeOnClient(client -> client.player.getYRot()));
            check(Math.abs(yaw) < 1.0F, "first person should keep the camera's direction, yaw " + yaw);

            // The name disappears by itself; a disabled view is skipped.
            context.waitTicks(45);
            check(context.computeOnClient(client -> ViewName.visibleText()).isEmpty(), "the view name should be gone");
            context.runOnClient(client -> {
                var config = TruePerspectiveClient.managedConfig();
                config.save(config.get().with(b -> {
                    b.thirdPerson = false;
                    b.thirdPersonFront = false;
                    b.free = false;
                }));
            });
            f5(context);
            expectView(context, View.SHOULDER, CameraType.THIRD_PERSON_BACK, "Shoulder Surfing Left");
            flight(context, world);
            riding(context, world);
            LOGGER.info("[client-gametest] True Perspective: views, free and shoulder camera, aiming, walking, rolling, fading, elytra flight and riding OK");
        }
    }

    /** Free view: mouse turns only the camera, the character walks and turns by the keys, attacks go to the crosshair. */
    private static void freeView(ClientGameTestContext context, TestSingleplayerContext world) {
        look(context, 0.0F, 0.0F);
        check(Math.abs(side(context)) < 0.05, "the free camera should be behind the player, side " + side(context));
        context.waitTicks(40); // the mouse is grabbed and its first move is ignored by the game
        context.getInput().moveCursor(1, 0);
        context.waitTicks(2);
        float yawBefore = context.computeOnClient(client -> client.player.getYRot());
        float cameraBefore = context.computeOnClient(client -> client.gameRenderer.mainCamera().yRot());
        for (int i = 0; i < 4; i++) {
            context.getInput().moveCursor(150, 0);
            context.waitTicks(2);
        }
        float cameraAfter = context.computeOnClient(client -> client.gameRenderer.mainCamera().yRot());
        float yawAfter = context.computeOnClient(client -> client.player.getYRot());
        check(cameraAfter - cameraBefore > 30.0F, "the mouse should turn the free camera, " + cameraBefore + " -> " + cameraAfter);
        check(Math.abs(yawAfter - yawBefore) < 0.01F, "the mouse must not turn the character, " + yawBefore + " -> " + yawAfter);
        dump(context, "free-orbit");
        look(context, 0.0F, 15.0F);

        // Towards the camera, then to the right: straight in the direction of the keys, the character turns there.
        walk(context, options -> options.keyDown, 0.0, -1.0, 180.0F);
        walk(context, options -> options.keyRight, -1.0, 0.0, 90.0F);
        dump(context, "free-walk-right");

        // True Combat's dodge roll goes where the character walks: towards the camera.
        KeyMapping roll = combatKey("ROLL_KEY");
        Vec3 start = context.computeOnClient(client -> client.player.position());
        context.getInput().holdKey(options -> options.keyDown);
        context.waitTicks(12);
        context.getInput().pressKey(roll);
        context.waitTicks(6);
        dump(context, "free-roll");
        context.waitTicks(10);
        context.getInput().releaseKey(options -> options.keyDown);
        context.waitTicks(20);
        Vec3 rolled = context.computeOnClient(client -> client.player.position()).subtract(start);
        check(rolled.z < -3.0 && Math.abs(rolled.x) < 0.5, "the roll should go towards the camera, went " + rolled);

        // The character looks to the right; the attack turns him to the mob under the crosshair.
        look(context, 0.0F, 0.0F);
        world.getServer().runCommand("execute as @p at @s run summon minecraft:husk ~ ~ ~2.4 {NoAI:1b,PersistenceRequired:1b,Silent:1b}");
        context.waitTicks(20);
        int husk = context.computeOnClient(client -> client.hitResult instanceof EntityHitResult hit ? hit.getEntity().getId() : -1);
        check(husk >= 0, "the crosshair of the free view should hit the husk");
        check(healthBarTarget(context) == husk, "True HealthBar should use the crosshair of the free view, found "
                + healthBarTarget(context));
        float before = health(context, husk);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(20);
        check(health(context, husk) < before, "the attack in the free view should hit the husk under the crosshair");
        float yaw = AimMath.wrapDegrees(context.computeOnClient(client -> client.player.getYRot()));
        check(Math.abs(AimMath.wrapDegrees(yaw)) < 5.0F, "the character should face the husk, yaw " + yaw);
        dump(context, "free-attack");
        world.getServer().runCommand("kill @e[type=minecraft:husk]");
        context.waitTicks(40);

        look(context, 0.0F, 0.0F);
    }

    /** Holds a key and checks the walked direction (camera looking along +z) and where the character looks. */
    private static void walk(ClientGameTestContext context, Function<Options, KeyMapping> key, double x, double z, float yaw) {
        Vec3 start = context.computeOnClient(client -> client.player.position());
        context.getInput().holdKey(key);
        context.waitTicks(25);
        float walkingYaw = AimMath.wrapDegrees(context.computeOnClient(client -> client.player.getYRot()));
        context.getInput().releaseKey(key);
        context.waitTicks(8);
        Vec3 way = context.computeOnClient(client -> client.player.position()).subtract(start);
        double along = way.x * x + way.z * z;
        double across = Math.abs(way.x * z - way.z * x);
        check(along > 2.0 && across < 0.4 + along * 0.1, "walking should follow the keys (" + x + ", " + z + "), went " + way);
        check(Math.abs(AimMath.wrapDegrees(walkingYaw - yaw)) < 6.0F, "the character should look in walking direction " + yaw
                + ", looks " + walkingYaw);
    }

    /** The whole character fades near the camera: armor, held and sheathed sword, backpack; in the inventory it is solid. */
    private static void fadeWithEquipment(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @p armor.chest with minecraft:diamond_chestplate[enchantments={\"minecraft:protection\":1}]");
        world.getServer().runCommand("item replace entity @p armor.head with minecraft:golden_helmet");
        world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:iron_sword");
        world.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:shield");
        context.waitTicks(40);
        dump(context, "fade-armor");
        world.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:air");
        world.getServer().runOnServer(server -> {
            try {
                var player = server.getPlayerList().getPlayers().getFirst();
                var slot = (net.minecraft.world.Container) java.util.Arrays.stream(Class.forName("net.mavenmc.backpacks.BackSlot").getMethods())
                        .filter(m -> m.getName().equals("inventory")).findFirst().orElseThrow().invoke(null, player);
                slot.setItem(0, new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.getValue(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("true_backpacks", "diamond_backpack"))));
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("True Backpacks should be loaded in this test", e);
            }
        });
        context.waitTicks(10);
        dump(context, "fade-backpack");
        context.getInput().pressKey(combatKey("SHEATH_KEY"));
        context.waitTicks(30);
        dump(context, "fade-sheathed");
        measure(context, "shoulder view, character fading with armor, backpack and sword");
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitTicks(10);
        dump(context, "fade-inventory");
        context.runOnClient(client -> client.gui.screen().onClose());
        context.waitTicks(5);
    }

    private static void f5(ClientGameTestContext context) {
        context.getInput().pressKey(options -> options.keyTogglePerspective);
        context.waitTicks(3);
    }

    private static void look(ClientGameTestContext context, float yaw, float pitch) {
        context.runOnClient(client -> {
            // Like a teleport: a turn from outside moves the camera by the same amount.
            client.player.setYRot(client.player.getYRot() + yaw - client.gameRenderer.mainCamera().yRot());
            client.player.setXRot(client.player.getXRot() + pitch - client.gameRenderer.mainCamera().xRot());
        });
        context.waitTicks(10);
    }

    private static Vec3 toCamera(Minecraft client) {
        return client.gameRenderer.mainCamera().position().subtract(client.player.getEyePosition());
    }

    /** Camera position to the right (positive) of the player, for a camera looking along +z. */
    private static double side(ClientGameTestContext context) {
        return context.computeOnClient(client -> -toCamera(client).x);
    }

    /** Benchmark (docs/benchmarks): time True Perspective spends per frame, three runs of two seconds. */
    private static void measure(ClientGameTestContext context, String setup) {
        for (int run = 1; run <= 3; run++) {
            context.runOnClient(client -> FrameTimer.start(4000));
            context.waitTicks(40);
            long[] nanos = context.computeOnClient(client -> FrameTimer.stop());
            check(nanos.length >= 20, "too few frames recorded for the benchmark: " + nanos.length);
            Arrays.sort(nanos);
            LOGGER.info("[benchmark] True Perspective per frame, {}, run {}: median {} ms, p95 {} ms ({} frames)", setup, run,
                    String.format(Locale.ROOT, "%.3f", nanos[nanos.length / 2] / 1.0e6),
                    String.format(Locale.ROOT, "%.3f", nanos[(int) (nanos.length * 0.95)] / 1.0e6), nanos.length);
        }
    }

    /** Mounts: W keeps the direction while the rider looks around, A and D turn, the server knows the real direction. */
    private static void riding(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("clear @p");
        for (View view : new View[] {View.FREE, View.SHOULDER, View.FIRST_PERSON}) {
            goTo(context, view);
            mount(context, world, "horse", "Tame:1b,");
            Vec3 start = context.computeOnClient(client -> client.player.position());
            context.getInput().holdKey(options -> options.keyUp);
            mouse(context, 150, 0, 6);
            context.waitTicks(10);
            Vec3 way = context.computeOnClient(client -> client.player.position()).subtract(start);
            check(way.z > 2.0 && Math.abs(way.x) < 0.3, "looking around must not turn the horse in " + view + ", went " + way);
            float camera = AimMath.wrapDegrees(context.computeOnClient(client -> client.gameRenderer.mainCamera().yRot()));
            if (view == View.FREE) {
                check(Math.abs(camera) > 95.0F, "the free camera should look around without a limit, yaw " + camera);
            } else {
                check(camera > 80.0F && camera < 91.0F, "the rider should look up to 90 degrees aside in " + view + ", yaw " + camera);
            }
            float server = world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getVehicle().getYRot());
            check(Math.abs(AimMath.wrapDegrees(server)) < 3.0F, "the server should know the direction of the horse, yaw " + server);
            dump(context, "ride-" + view.name().toLowerCase(Locale.ROOT));

            context.getInput().holdKey(options -> options.keyRight);
            context.waitTicks(16);
            context.getInput().releaseKey(options -> options.keyRight);
            context.waitTicks(10);
            float horse = context.computeOnClient(client -> client.player.getVehicle().getYRot());
            boolean quick = view == View.FREE; // turns twice as fast
            check(horse > (quick ? 110.0F : 40.0F) && horse < (quick ? 179.0F : 100.0F),
                    "D should turn the horse to the right in " + view + ", yaw " + horse);
            float carried = AimMath.wrapDegrees(context.computeOnClient(client -> client.gameRenderer.mainCamera().yRot()) - camera);
            check(Math.abs(AimMath.wrapDegrees(carried - horse)) < 4.0F, "the view should turn along with the horse in " + view
                    + ", horse " + horse + ", view " + carried);
            context.getInput().releaseKey(options -> options.keyUp);
            unmount(context, world);
        }

        // Walk and sprint (setting).
        goTo(context, View.FREE);
        mount(context, world, "horse", "Tame:1b,");
        double full = ride(context, false);
        context.runOnClient(client -> TruePerspectiveClient.managedConfig().save(
                TruePerspectiveClient.config().withMotion(b -> b.mountWalk = true)));
        double walk = ride(context, false);
        double sprint = ride(context, true);
        measure(context, "riding a horse in the free view");
        check(walk < full * 0.5 && sprint > full * 0.8, "walk and sprint: full " + full + ", walk " + walk + ", sprint " + sprint);
        context.runOnClient(client -> TruePerspectiveClient.managedConfig().save(
                TruePerspectiveClient.config().withMotion(b -> b.mountWalk = false)));
        unmount(context, world);

        // A pig runs by itself while the rider holds the rod; A and D steer it, looking around does not.
        world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:carrot_on_a_stick");
        mount(context, world, "pig", "");
        Vec3 start = context.computeOnClient(client -> client.player.position());
        mouse(context, 150, 0, 6);
        context.waitTicks(20);
        Vec3 way = context.computeOnClient(client -> client.player.position()).subtract(start);
        check(way.z > 1.0 && Math.abs(way.x) < 0.3, "looking around must not turn the pig, went " + way);
        context.getInput().holdKey(options -> options.keyLeft);
        context.waitTicks(16);
        context.getInput().releaseKey(options -> options.keyLeft);
        float pig = context.computeOnClient(client -> client.player.getVehicle().getYRot());
        check(pig < -40.0F, "A should turn the pig to the left, yaw " + pig);
        unmount(context, world);

        // A happy ghast: the same keys. It keeps its height, jump climbs, sneak sinks, sneaking twice gets off.
        for (View view : new View[] {View.FREE, View.SHOULDER, View.FIRST_PERSON}) {
            goTo(context, view);
            mount(context, world, "happy_ghast", "");
            context.waitTicks(40); // a ghast stands still for a moment after someone got on
            start = context.computeOnClient(client -> client.player.position());
            context.getInput().holdKey(options -> options.keyUp);
            mouse(context, 150, 0, 4);
            context.waitTicks(30);
            way = context.computeOnClient(client -> client.player.position()).subtract(start);
            check(way.z > 1.0 && Math.abs(way.x) < 0.3, "looking around must not turn the ghast in " + view + ", went " + way);
            dump(context, "ghast-" + view.name().toLowerCase(Locale.ROOT));
            mouse(context, 0, -100, 3);
            context.waitTicks(20);
            double height = height(context);
            check(Math.abs(height - start.y) < 0.1, "the ghast should keep its height in " + view + ", changed " + (height - start.y));
            climbAndSink(context, view);
            context.getInput().holdKey(options -> options.keyRight);
            context.waitTicks(16);
            context.getInput().releaseKey(options -> options.keyRight);
            context.waitTicks(10);
            float ghast = context.computeOnClient(client -> client.player.getVehicle().getYRot());
            check(ghast > (view == View.FREE ? 110.0F : 40.0F), "D should turn the ghast to the right in " + view + ", yaw " + ghast);
            float server = world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getVehicle().getYRot());
            check(Math.abs(AimMath.wrapDegrees(server - ghast)) < 5.0F, "the server should know the direction of the ghast, client "
                    + ghast + ", server " + server);
            context.getInput().releaseKey(options -> options.keyUp);
            context.waitTicks(3);
            Vec3 stop = context.computeOnClient(client -> client.player.position());
            context.waitTicks(10);
            double drift = context.computeOnClient(client -> client.player.position()).distanceTo(stop);
            check(drift < 0.05, "the ghast should stop at once in " + view + ", drifted " + drift);
            if (view == View.FREE) {
                double normal = ride(context, false);
                double fast = ride(context, true);
                check(fast > normal * 1.8 && fast < normal * 2.2, "sprint should double the speed of the ghast: " + normal + ", " + fast);
                context.getInput().holdKey(options -> options.keyUp);
                context.waitTicks(2);
                context.getInput().releaseKey(options -> options.keyUp);
                context.waitTicks(2);
                double tapped = ride(context, false);
                check(tapped > normal * 1.8, "pressing W twice should do the same: " + normal + ", " + tapped);
                context.runOnClient(client -> TruePerspectiveClient.managedConfig().save(
                        TruePerspectiveClient.config().withMotion(b -> b.ghastLook = true)));
                height = height(context);
                ride(context, false);
                check(height(context) - height > 1.0, "the ghast should climb with the look (setting), climbed " + (height(context) - height));
                context.runOnClient(client -> TruePerspectiveClient.managedConfig().save(
                        TruePerspectiveClient.config().withMotion(b -> b.ghastLook = false)));
                goTo(context, View.THIRD_PERSON);
                climbAndSink(context, View.THIRD_PERSON);
                goTo(context, View.FREE);
                measure(context, "riding a ghast in the free view");
            }
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(2);
            context.getInput().releaseKey(options -> options.keyShift);
            context.waitTicks(2);
            check(context.computeOnClient(client -> client.player.isPassenger()), "sneaking once must not get off in " + view);
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.getInput().releaseKey(options -> options.keyShift);
            check(!context.computeOnClient(client -> client.player.isPassenger()), "sneaking twice should get off in " + view);
            world.getServer().runCommand("kill @e[tag=ride]");
            context.waitTicks(40);
        }
    }

    private static double height(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player.getY());
    }

    private static void climbAndSink(ClientGameTestContext context, View view) {
        double before = height(context);
        context.getInput().holdKey(options -> options.keyJump);
        context.waitTicks(30);
        context.getInput().releaseKey(options -> options.keyJump);
        context.waitTicks(3);
        double top = height(context);
        check(top - before > 2.0, "jump should climb in " + view + ", climbed " + (top - before));
        context.getInput().holdKey(options -> options.keyShift);
        context.waitTicks(15);
        context.getInput().releaseKey(options -> options.keyShift);
        context.waitTicks(10);
        check(context.computeOnClient(client -> client.player.isPassenger()), "sinking must not get off in " + view);
        double sunk = top - height(context);
        check(sunk > 0.8, "sneak should sink in " + view + ", sunk " + sunk);
    }

    private static void mount(ClientGameTestContext context, TestSingleplayerContext world, String type, String data) {
        world.getServer().runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 0");
        context.waitTicks(5);
        world.getServer().runCommand("execute as @p at @s run summon minecraft:" + type + " ~ ~ ~ {" + data
                + "Rotation:[0.0f,0.0f],equipment:{" + (type.equals("happy_ghast")
                ? "body:{id:\"minecraft:white_harness\"}" : "saddle:{id:\"minecraft:saddle\"}") + "},Tags:[\"ride\"]}");
        world.getServer().runCommand("ride @p mount @e[tag=ride,limit=1]");
        context.waitTicks(10);
        check(context.computeOnClient(client -> client.player.isPassenger()), "the player should ride the " + type);
        context.waitTicks(10);
    }

    private static void unmount(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("ride @p dismount");
        world.getServer().runCommand("kill @e[tag=ride]");
        context.waitTicks(25);
    }

    /** Distance a horse covers in one and a half seconds. */
    private static double ride(ClientGameTestContext context, boolean sprint) {
        if (sprint) {
            context.getInput().holdKey(options -> options.keySprint);
        }
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(15);
        Vec3 start = context.computeOnClient(client -> client.player.position());
        context.waitTicks(30);
        double way = context.computeOnClient(client -> client.player.position()).distanceTo(start);
        context.getInput().releaseKey(options -> options.keyUp);
        if (sprint) {
            context.getInput().releaseKey(options -> options.keySprint);
        }
        context.waitTicks(15);
        return way;
    }

    /** Elytra flight: roll, looping and level vanilla views, the character in our views, landing. */
    private static void flight(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> {
            var config = TruePerspectiveClient.managedConfig();
            config.save(config.get().with(b -> {
                b.thirdPerson = true;
                b.thirdPersonFront = true;
                b.free = true;
            }));
        });
        world.getServer().runCommand("clear @p");
        world.getServer().runCommand("item replace entity @p armor.chest with minecraft:elytra");
        world.getServer().runCommand("weather clear");
        goTo(context, View.FIRST_PERSON);
        takeOff(context, world);

        mouse(context, 100, 0, 4);
        float roll = context.computeOnClient(client -> Flight.roll());
        check(roll > 40.0F && roll < 80.0F, "the mouse should roll to the right, roll " + roll);
        check(upY(context) < 0.8F, "the camera should tilt, up " + upY(context));
        float yaw = AimMath.wrapDegrees(context.computeOnClient(client -> client.player.getYRot()));
        check(yaw > 1.0F, "the tilt should pull into the curve to the right, yaw " + yaw);
        dump(context, "flight-first-person");
        mouse(context, -100, 0, 4);

        // A looping: upside down in the middle, upright again at the end.
        takeOff(context, world);
        mouse(context, 0, -200, 6);
        check(upY(context) < -0.5F, "the camera should be upside down in the looping, up " + upY(context));
        dump(context, "flight-looping");
        mouse(context, 0, -200, 6);
        check(upY(context) > 0.8F, "the looping should end upright, up " + upY(context));
        check(context.computeOnClient(client -> client.player.isFallFlying()), "the player should still glide");

        for (View view : new View[] {View.FREE, View.SHOULDER}) {
            takeOff(context, world);
            goTo(context, view);
            mouse(context, 100, 0, 3);
            check(upY(context) < 0.9F, "the camera should tilt in " + view + ", up " + upY(context));
            dump(context, "flight-" + view.name().toLowerCase(Locale.ROOT));
            float apart = context.computeOnClient(client -> Math.abs(AimMath.wrapDegrees(
                    client.player.getYRot() - client.gameRenderer.mainCamera().yRot())));
            check(apart < 1.0F, "the character should fly where the camera looks, apart " + apart);
        }
        measure(context, "elytra flight in the shoulder view");

        // Keys A and D steer, the vanilla views stay level.
        takeOff(context, world);
        float before = context.computeOnClient(client -> client.player.getYRot());
        context.getInput().holdKey(options -> options.keyRight);
        context.waitTicks(15);
        context.getInput().releaseKey(options -> options.keyRight);
        float after = context.computeOnClient(client -> client.player.getYRot());
        check(AimMath.wrapDegrees(after - before) > 10.0F, "D should steer to the right, " + before + " -> " + after);
        mouse(context, 100, 0, 3);
        goTo(context, View.THIRD_PERSON);
        check(upY(context) > 0.8F, "the vanilla view should stay level, up " + upY(context));
        goTo(context, View.FIRST_PERSON);

        // Landing with a tilt: the view levels out.
        mouse(context, 100, 0, 3);
        world.getServer().runCommand("execute as @p at @s positioned over world_surface run tp @s ~ ~1 ~");
        for (int i = 0; i < 100 && context.computeOnClient(client -> client.player.isFallFlying()); i++) {
            context.waitTicks(1);
        }
        context.waitTicks(20);
        roll = context.computeOnClient(client -> Flight.roll());
        check(roll == 0.0F, "the view should level out after the landing, roll " + roll);
        dump(context, "flight-landed");
    }

    /** High in the air, gliding straight ahead (+z) and level. */
    private static void takeOff(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("tp @p ~ 200 ~ 0 0");
        context.waitTicks(10);
        if (!context.computeOnClient(client -> client.player.isFallFlying())) {
            context.getInput().holdKey(options -> options.keyJump);
            context.waitTicks(2);
            context.getInput().releaseKey(options -> options.keyJump);
            context.waitTicks(15);
        }
        check(context.computeOnClient(client -> client.player.isFallFlying()), "the player should glide");
        // Level out what an earlier manoeuvre left.
        context.runOnClient(client -> TruePerspectiveClient.managedConfig().save(
                TruePerspectiveClient.config().withMotion(b -> b.levelOut = true)));
        context.waitTicks(80);
        context.runOnClient(client -> TruePerspectiveClient.managedConfig().save(
                TruePerspectiveClient.config().withMotion(b -> b.levelOut = false)));
        world.getServer().runCommand("tp @p ~ 200 ~ 0 0");
        context.waitTicks(5);
    }

    private static void mouse(ClientGameTestContext context, int dx, int dy, int steps) {
        for (int i = 0; i < steps; i++) {
            context.getInput().moveCursor(dx, dy);
            context.waitTicks(1);
        }
        context.waitTicks(10);
    }

    private static float upY(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.gameRenderer.mainCamera().upVector().y());
    }

    private static void goTo(ClientGameTestContext context, View view) {
        for (int i = 0; i < 5 && context.computeOnClient(Views::current) != view; i++) {
            f5(context);
        }
        check(context.computeOnClient(Views::current) == view, "F5 should reach " + view);
    }

    private static KeyMapping combatKey(String field) {
        try {
            return (KeyMapping) Class.forName("net.mavenmc.combat.client.TrueCombatClient").getField(field).get(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("True Combat should be loaded in this test", e);
        }
    }

    private static int healthBarTarget(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            try {
                return (int) Class.forName("net.mavenmc.healthbar.client.EntityTracker").getMethod("hoveredId").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("True HealthBar should be loaded in this test", e);
            }
        });
    }

    private static float health(ClientGameTestContext context, int id) {
        return context.computeOnClient(client -> client.level.getEntity(id) instanceof LivingEntity living ? living.getHealth() : 0.0F);
    }

    private static void expectView(ClientGameTestContext context, View view, CameraType type, String name) {
        View actual = context.computeOnClient(Views::current);
        CameraType actualType = context.computeOnClient(client -> client.options.getCameraType());
        check(actual == view && actualType == type, "expected " + view + "/" + type + ", got " + actual + "/" + actualType);
        if (name != null) {
            String shown = context.computeOnClient(client -> ViewName.visibleText());
            check(name.equals(shown), "expected the name '" + name + "', got '" + shown + "'");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Screenshot as JPEG in the log ({@code [shot <name> <part>/<parts>] <base64>}). */
    private static void dump(ClientGameTestContext context, String name) {
        context.takeScreenshot("true_perspective-" + name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains(name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElseThrow();
            BufferedImage image = ImageIO.read(file.toFile());
            BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            rgb.getGraphics().drawImage(image, 0, 0, null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", out);
            String data = Base64.getEncoder().encodeToString(out.toByteArray());
            int parts = (data.length() + 3999) / 4000;
            for (int i = 0; i < parts; i++) {
                LOGGER.info("[shot {} {}/{}] {}", name, i + 1, parts, data.substring(i * 4000, Math.min(data.length(), (i + 1) * 4000)));
            }
        } catch (Exception e) {
            LOGGER.warn("[shot] {} failed: {}", name, e.toString());
        }
    }
}
