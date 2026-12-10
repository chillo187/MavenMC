package net.mavenmc.perspective;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.mavenmc.perspective.config.PerspectiveConfig;
import net.mavenmc.perspective.view.AimMath;
import net.mavenmc.perspective.view.DoubleTap;
import net.mavenmc.perspective.view.Orientation;
import net.mavenmc.perspective.view.Side;
import net.mavenmc.perspective.view.View;
import net.mavenmc.perspective.view.ViewCycle;
import org.junit.jupiter.api.Test;

class PerspectiveTest {
    private static final float EPS = 1.0e-3F;

    @Test
    void doubleTapNeedsAShortPressAndAShortPause() {
        assertTrue(secondPress(2, 3, 5));
        assertTrue(secondPress(5, 5, 5));
        assertTrue(!secondPress(6, 2, 5), "held before: no tap");
        assertTrue(!secondPress(2, 6, 5), "pause too long");
        assertTrue(!secondPress(1, 1, 0), "switched off");
    }

    private static boolean secondPress(int firstPress, int pause, int window) {
        DoubleTap keys = new DoubleTap();
        keys.update(false, window);
        for (int i = 0; i < firstPress; i++) {
            assertTrue(!keys.update(true, window));
        }
        for (int i = 0; i < pause; i++) {
            assertTrue(!keys.update(false, window));
        }
        boolean active = keys.update(true, window);
        assertEquals(active, keys.update(true, window), "stays until the key is released");
        assertTrue(!keys.update(false, window));
        return active;
    }

    @Test
    void cycleFollowsTheOwnersOrderAndSkipsDisabledViews() {
        assertEquals(View.THIRD_PERSON, ViewCycle.next(View.FIRST_PERSON, v -> true));
        assertEquals(View.THIRD_PERSON_FRONT, ViewCycle.next(View.THIRD_PERSON, v -> true));
        assertEquals(View.FREE, ViewCycle.next(View.THIRD_PERSON_FRONT, v -> true));
        assertEquals(View.SHOULDER, ViewCycle.next(View.FREE, v -> true));
        assertEquals(View.FIRST_PERSON, ViewCycle.next(View.SHOULDER, v -> true));
        assertEquals(View.SHOULDER, ViewCycle.next(View.FIRST_PERSON, v -> v == View.SHOULDER));
        assertEquals(View.FIRST_PERSON, ViewCycle.next(View.FIRST_PERSON, v -> false));
        assertEquals(View.FIRST_PERSON, ViewCycle.next(View.SHOULDER, v -> false));
    }

    @Test
    void namesAreTheOwnersWording() {
        assertEquals("First-Person", View.FIRST_PERSON.displayName(Side.RIGHT));
        assertEquals("Third Person Vanilla", View.THIRD_PERSON.displayName(Side.RIGHT));
        assertEquals("Third Person Frontal Vanilla", View.THIRD_PERSON_FRONT.displayName(Side.RIGHT));
        assertEquals("Free Third Person", View.FREE.displayName(Side.RIGHT));
        assertEquals("Shoulder Surfing Left", View.SHOULDER.displayName(Side.LEFT));
        assertEquals("Shoulder Surfing Right", View.SHOULDER.displayName(Side.RIGHT));
    }

    @Test
    void anglesUseMinecraftsConvention() {
        assertEquals(0.0F, AimMath.yawTo(0, 1), EPS);
        assertEquals(90.0F, AimMath.yawTo(-1, 0), EPS);
        assertEquals(-90.0F, AimMath.yawTo(1, 0), EPS);
        assertEquals(45.0F, AimMath.pitchTo(0, -1, 1), EPS);
        assertEquals(-90.0F, AimMath.pitchTo(0, 1, 0), EPS);
        assertEquals(-170.0F, AimMath.wrapDegrees(190.0F), EPS);
        assertEquals(170.0F, AimMath.wrapDegrees(-190.0F), EPS);
        assertEquals(0.0F, AimMath.wrapDegrees(720.0F), EPS);
    }

    @Test
    void approachTakesTheShortWay() {
        assertEquals(185.0F, AimMath.approach(175.0F, -165.0F, 0.5F), EPS);
        assertEquals(725.0F, AimMath.approach(720.0F, 10.0F, 0.5F), EPS);
        assertEquals(0.0F, AimMath.ease(0.0, 14.0), EPS);
        assertEquals(1.0F, AimMath.ease(10.0, 14.0), EPS);
        // Two short frames cover the same way as one long frame.
        float half = AimMath.ease(0.01, 14.0);
        assertEquals(AimMath.ease(0.02, 14.0), half + (1.0F - half) * half, EPS);
    }

    /** Walking direction in the world for input relative to a yaw, as vanilla computes it. */
    private static double[] world(float left, float forward, float yaw) {
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        return new double[] {left * cos - forward * sin, forward * cos + left * sin};
    }

    @Test
    void turnedInputWalksInCameraDirection() {
        for (float player = -180; player < 180; player += 30) {
            for (float camera = -180; camera < 180; camera += 45) {
                for (float[] keys : new float[][] {{0, 1}, {1, 0}, {0, -1}, {-1, 0}, {0.7F, 0.7F}}) {
                    float[] turned = AimMath.rotateInput(keys[0], keys[1], camera - player);
                    double[] wanted = world(keys[0], keys[1], camera);
                    double[] actual = world(turned[0], turned[1], player);
                    assertEquals(wanted[0], actual[0], EPS);
                    assertEquals(wanted[1], actual[1], EPS);
                }
            }
        }
    }

    @Test
    void walkingYawPointsWhereTheKeysGo() {
        for (float camera = -180; camera < 180; camera += 45) {
            for (float[] keys : new float[][] {{0, 1}, {1, 0}, {0, -1}, {-1, 0}, {0.7F, 0.7F}, {-0.7F, -0.7F}}) {
                double[] wanted = world(keys[0], keys[1], camera);
                float expected = AimMath.yawTo(wanted[0], wanted[1]);
                assertEquals(0.0F, AimMath.wrapDegrees(AimMath.walkingYaw(keys[0], keys[1], camera) - expected), EPS);
            }
        }
    }

    @Test
    void characterFadesNearTheCamera() {
        assertEquals(1.0F, AimMath.characterAlpha(4.0, 1.5, 0.5F), EPS);
        assertEquals(1.0F, AimMath.characterAlpha(1.5, 1.5, 0.5F), EPS);
        assertEquals(0.75F, AimMath.characterAlpha(1.125, 1.5, 0.5F), EPS);
        assertEquals(0.5F, AimMath.characterAlpha(0.2, 1.5, 0.5F), EPS);
    }

    private static void assertAttitude(float yaw, float pitch, float roll, Orientation actual) {
        assertEquals(0.0F, AimMath.wrapDegrees(yaw - actual.yaw()), 0.01F, "yaw " + actual.yaw());
        assertEquals(pitch, actual.pitch(), 0.01F);
        assertEquals(0.0F, AimMath.wrapDegrees(roll - actual.roll()), 0.01F, "roll " + actual.roll());
    }

    @Test
    void attitudeKeepsYawPitchAndRoll() {
        for (float yaw = -170; yaw < 190; yaw += 40) {
            for (float pitch = -80; pitch <= 80; pitch += 40) {
                for (float roll = -170; roll < 180; roll += 35) {
                    assertAttitude(yaw, pitch, roll, new Orientation(yaw, pitch, roll));
                }
            }
        }
    }

    @Test
    void flightAxesWorkLikeAPlane() {
        Orientation level = new Orientation(30, 0, 0);
        level.roll(40);
        assertAttitude(30, 0, 40, level);
        Orientation down = new Orientation(30, 0, 0);
        down.pitch(25);
        assertAttitude(30, 25, 0, down);
        Orientation right = new Orientation(30, 0, 0);
        right.yaw(20);
        assertAttitude(50, 0, 0, right);
        // Tilted 90 degrees to the right, pulling up turns to the right.
        Orientation tilted = new Orientation(0, 0, 90);
        tilted.pitch(-30);
        assertAttitude(30, 0, 90, tilted);
        Orientation curve = new Orientation(10, 20, 45);
        curve.turn(15);
        assertAttitude(25, 20, 45, curve);
    }

    @Test
    void loopingAndFullRollComeBackWithoutDrift() {
        Orientation loop = new Orientation(75, 0, 0);
        for (int i = 0; i < 1800; i++) {
            loop.pitch(-0.1);
        }
        // Half a looping: upside down and flying back.
        assertAttitude(255, 0, 180, loop);
        for (int i = 0; i < 1800 + 10 * 3600; i++) {
            loop.pitch(-0.1);
        }
        assertAttitude(75, 0, 0, loop);
        for (int i = 0; i < 10 * 3600; i++) {
            loop.roll(0.1);
        }
        assertAttitude(75, 0, 0, loop);
    }

    @Test
    void nameFadesOut() {
        assertEquals(255, AimMath.nameAlpha(0.0, 1.5, 0.4));
        assertEquals(255, AimMath.nameAlpha(1.0, 1.5, 0.4));
        assertEquals(127, AimMath.nameAlpha(1.3, 1.5, 0.4), 1);
        assertEquals(0, AimMath.nameAlpha(1.5, 1.5, 0.4));
    }

    @Test
    void configRoundTripAndDefaults() {
        PerspectiveConfig changed = PerspectiveConfig.DEFAULTS.with(b -> {
            b.side = Side.LEFT;
            b.thirdPerson = false;
            b.distance = 250;
            b.lastView = View.SHOULDER;
        }).withMotion(b -> {
            b.levelOut = true;
            b.mountSteerSpeed = 120;
            b.mountWalk = true;
            b.ghastLook = true;
            b.ghastBoost = 300;
        });
        JsonObject json = PerspectiveConfig.CODEC.encodeStart(JsonOps.INSTANCE, changed).getOrThrow().getAsJsonObject();
        assertEquals(changed, PerspectiveConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(PerspectiveConfig.DEFAULTS, PerspectiveConfig.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow());
        assertTrue(!changed.enabled(View.THIRD_PERSON) && changed.enabled(View.FIRST_PERSON));
    }
}
