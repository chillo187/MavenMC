package net.mavenmc.portals.client.view;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

/**
 * The camera at the other end of a portal (portal view feasibility test): it follows the player like the main camera,
 * shifted by the offset between the two portals, so the picture lines up with the portal on screen.
 */
public final class PortalCamera extends Camera {
    private Vec3 offset = Vec3.ZERO;

    void offset(Vec3 offset) {
        this.offset = offset;
    }

    /** Called right after the camera took the player's position and view (see the camera mixin). */
    public void moveToTarget() {
        this.setPosition(this.position().add(offset));
    }
}
