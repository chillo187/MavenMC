package net.mavenmc.portals.client.view;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

/**
 * The camera at the other end of a portal (portal view feasibility test): it follows the player like the main camera,
 * carried over to the other portal (and turned with it), so the picture lines up with the portal on screen.
 */
public final class PortalCamera extends Camera {
    private Vec3 target = Vec3.ZERO;
    private float turn;

    /**
     * Where the camera stands this frame (the player's place relative to the near portal, carried to the other end) and
     * by how many degrees its view is turned against the player's.
     */
    void target(Vec3 target, float turn) {
        this.target = target;
        this.turn = turn;
    }

    /** Called right after the camera took the player's view (see the camera mixin); the eye height comes with the target. */
    public void moveToTarget() {
        if (turn != 0) {
            this.setRotation(this.yRot() + turn, this.xRot());
        }
        this.setPosition(target);
    }
}
