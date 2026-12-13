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
    /** How far behind the other portal's middle the cut lies: its surface and frame front are not drawn. */
    public static final double BEHIND = 0.55;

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

    /** A point on the cutting plane. */
    public static Vec3 cutPoint(Vec3 toCenter, Vec3 cutNormal) {
        return toCenter.add(cutNormal.scale(BEHIND));
    }
}
