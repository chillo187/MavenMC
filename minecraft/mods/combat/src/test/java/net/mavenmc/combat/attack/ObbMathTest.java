package net.mavenmc.combat.attack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ObbMathTest {
    private static final double[] IDENTITY_AT_HAND = {1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 0};

    @Test
    void boxFollowsTheJoint() {
        // Blade along -z of the joint; joint 1 block up: the box centre is 0.5 in front of… the joint's -z.
        ObbMath.Obb box = ObbMath.fromJoint(IDENTITY_AT_HAND, new double[]{0.1, 0.1, 0.5}, new double[]{0, 0, -0.5});
        assertArrayEquals(new double[]{0, 1, -0.5}, box.center(), 1.0E-9);
        // Joint turned 180° around y: -z of the joint points forward (+z of the player frame).
        double[] turned = {-1, 0, 0, 0, 1, 0, 0, 0, -1, 0, 1, 0};
        assertArrayEquals(new double[]{0, 1, 0.5}, ObbMath.fromJoint(turned, new double[]{0.1, 0.1, 0.5}, new double[]{0, 0, -0.5}).center(), 1.0E-9);
    }

    @Test
    void playerFrameTurnsWithTheYaw() {
        // Facing south (yaw 0): forward is +z, left is +x. Facing west (yaw 90): forward is -x.
        assertArrayEquals(new double[]{0, 0, 2}, ObbMath.toWorldOffset(0, 0, 2, 0), 1.0E-9);
        assertArrayEquals(new double[]{1, 0, 0}, ObbMath.toWorldOffset(1, 0, 0, 0), 1.0E-9);
        assertArrayEquals(new double[]{-2, 0, 0}, ObbMath.toWorldOffset(0, 0, 2, 90), 1.0E-9);
    }

    @Test
    void separatingAxisTest() {
        double[] forward = {1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 0};
        ObbMath.Obb blade = ObbMath.toWorld(ObbMath.fromJoint(forward, new double[]{0.1, 0.1, 1.0}, new double[]{0, 0, 1.0}), 0, 0, 0, 0);
        assertTrue(ObbMath.intersects(blade, -0.3, 0, 1.5, 0.3, 1.8, 2.1), "target 1.5 blocks ahead");
        assertFalse(ObbMath.intersects(blade, -0.3, 0, 2.2, 0.3, 1.8, 2.8), "target out of reach");
        assertFalse(ObbMath.intersects(blade, 0.5, 0, 0.5, 1.1, 1.8, 1.1), "target beside the blade");
        // Blade turned 45° to the left: only a cross axis separates it from a box diagonal to it.
        double c = Math.sqrt(0.5);
        double[] diagonal = {c, 0, c, 0, 1, 0, -c, 0, c, 0, 1, 0};
        ObbMath.Obb turned = ObbMath.toWorld(ObbMath.fromJoint(diagonal, new double[]{0.05, 0.05, 1.0}, new double[]{0, 0, 1.0}), 0, 0, 0, 0);
        assertTrue(ObbMath.intersects(turned, 0.6, 0.9, 0.6, 0.8, 1.1, 0.8), "on the diagonal");
        assertFalse(ObbMath.intersects(turned, 1.0, 0.9, 0.2, 1.2, 1.1, 0.4), "beside the diagonal");
    }
}
