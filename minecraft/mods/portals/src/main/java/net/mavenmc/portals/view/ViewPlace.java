package net.mavenmc.portals.view;

import net.mavenmc.portals.link.ExitTurn;
import net.minecraft.world.phys.Vec3;

/**
 * Portal view: where the camera at the other end stands and which plane cuts its picture. The camera keeps the
 * player's place relative to the portal; between two upright portals that face different ways it turns by a quarter,
 * exactly like the player does when walking through ({@link ExitTurn}). Without that turn the camera stood in the
 * other portal's plane and the picture was cut in half (owner's test 2026-12-13).
 */
public final class ViewPlace {
    /**
     * Seamless passage: a portal block is a quarter block thick and the picture lies just in front of it, so the place
     * where the picture "is" and the portal's middle differ. The passage is therefore defined between two surfaces: the
     * entry surface {@link #TRIGGER} blocks in front of the near portal's middle (reached before the picture would be
     * clipped away right in front of the eye) and the exit surface {@link #EXIT} blocks behind the other portal's
     * middle (just behind its block). The camera at the other end is pushed forward by {@link #PUSH}; walking through
     * moves the player by exactly the same step, so nothing jumps.
     */
    public static final double TRIGGER = 0.24;
    public static final double EXIT = 0.15;
    public static final double PUSH = TRIGGER + EXIT;

    private ViewPlace() {
    }

    /** The camera position at the other end for a player's eye near the portal {@code from}. */
    public static Vec3 camera(Vec3 eye, Vec3 fromCenter, Vec3 toCenter, boolean turned) {
        return carry(eye, fromCenter, toCenter, turned);
    }

    /** Any point near the portal {@code from}, carried over to the other end like the camera. */
    public static Vec3 carry(Vec3 point, Vec3 fromCenter, Vec3 toCenter, boolean turned) {
        Vec3 offset = point.subtract(fromCenter);
        return toCenter.add(turned ? ExitTurn.quarter(offset) : offset);
    }

    /**
     * The normal of the cutting plane at the other end, pointing away from the camera: the near portal's own normal
     * (pointing from the eye through the portal), turned like the camera.
     */
    public static Vec3 cutNormal(Vec3 eye, Vec3 fromCenter, Vec3 fromNormal, boolean turned) {
        Vec3 away = fromNormal.dot(fromCenter.subtract(eye)) >= 0 ? fromNormal : fromNormal.scale(-1);
        return turned ? ExitTurn.quarter(away) : away;
    }

    /** A point on the cutting plane: the exit surface, just behind the other portal's block. */
    public static Vec3 cutPoint(Vec3 toCenter, Vec3 cutNormal) {
        return toCenter.add(cutNormal.scale(EXIT));
    }

    /**
     * The other portal's middle as used for carrying things over: pushed forward by {@link #PUSH}, so the entry
     * surface lands on the exit surface. Pass it as {@code toCenter} to {@link #camera} and {@link #carry}.
     */
    public static Vec3 passage(Vec3 toCenter, Vec3 cutNormal) {
        return toCenter.add(cutNormal.scale(PUSH));
    }
}
