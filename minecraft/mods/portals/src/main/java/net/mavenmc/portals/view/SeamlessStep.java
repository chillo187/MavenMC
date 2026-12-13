package net.mavenmc.portals.view;

import net.minecraft.world.phys.Vec3;

/**
 * Seamless passage: finds the moment the eye reaches a portal's entry surface ({@link ViewPlace#TRIGGER} in front of
 * its middle, on the side the eye comes from) while moving towards the portal.
 */
public final class SeamlessStep {
    private SeamlessStep() {
    }

    /**
     * @param prev   the eye in the last picture
     * @param eye    the eye now
     * @param center the portal's middle
     * @param normal the direction the portal's surface faces (unsigned)
     * @return where the way from {@code prev} to {@code eye} meets the portal's middle plane when it reaches the entry
     *         surface in this step (to check that it goes through the opening), otherwise null
     */
    public static Vec3 reached(Vec3 prev, Vec3 eye, Vec3 center, Vec3 normal) {
        double before = normal.dot(prev.subtract(center));
        double side = before >= 0 ? 1 : -1;
        double from = side * before;
        double to = side * normal.dot(eye.subtract(center));
        if (!(from > ViewPlace.TRIGGER && to <= ViewPlace.TRIGGER)) {
            return null;
        }
        Vec3 at = prev.lerp(eye, (from - ViewPlace.TRIGGER) / (from - to));
        // Straight on to the middle plane: the cell of the opening the eye is heading into.
        return at.subtract(normal.scale(side * ViewPlace.TRIGGER));
    }

    /** Whether {@code eye} stands on the side the normal points to. */
    public static boolean positiveSide(Vec3 eye, Vec3 center, Vec3 normal) {
        return normal.dot(eye.subtract(center)) >= 0;
    }
}
