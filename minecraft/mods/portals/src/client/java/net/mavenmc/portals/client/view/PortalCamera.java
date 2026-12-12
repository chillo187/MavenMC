package net.mavenmc.portals.client.view;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

/**
 * The camera at the other end of a portal (portal view feasibility test): it follows the player like the main camera,
 * shifted by the offset between the two portals, so the picture lines up with the portal on screen.
 */
public final class PortalCamera extends Camera {
    private Vec3 target = Vec3.ZERO;

    /** Where the camera stands this frame: the main camera's position plus the offset between the portals. */
    void target(Vec3 target) {
        this.target = target;
    }

    /** Called right after the camera took the player's view (see the camera mixin); the eye height comes with the target. */
    public void moveToTarget() {
        this.setPosition(target);
    }
}
