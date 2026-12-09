package net.mavenmc.combat.attack;

/**
 * Root motion towards a target (pure math, unit-tested): an attack's forward step is shortened so the attacker stops
 * in reach in front of the target it aims at instead of walking into it – the reference combat set's
 * {@code TRACE_TARGET_DISTANCE} for attacks. The sideways part and the forward part of the root motion are scaled;
 * steps backwards stay.
 */
public final class RootTrace {
    private RootTrace() {
    }

    /**
     * Scale for the attack's root motion.
     *
     * @param startX      attacker's feet when the attack began
     * @param startZ      (horizontal plane)
     * @param yaw         attacker's yaw when the attack began (degrees, Minecraft convention)
     * @param targetX     target's feet now
     * @param targetZ     (horizontal plane)
     * @param widths      target width plus attacker width (bounding boxes)
     * @param reach       extra stop distance of the weapon type (0 for most, 1 for greatswords and spears)
     * @param animLength  horizontal length of the animation's whole root motion
     * @return 0..1 (1 = the full step)
     */
    public static float scale(double startX, double startZ, float yaw, double targetX, double targetZ, float widths,
                              float reach, double animLength) {
        if (animLength <= 1.0E-4) {
            return 1.0F;
        }
        double dx = targetX - startX;
        double dz = targetZ - startZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        float radius = widths * 0.7F + reach;
        double worldLength = Math.max(distance - radius, 0.0);
        // How much the target lies in the attack direction: straight ahead the full correction, to the side none.
        double yawRad = Math.toRadians(yaw);
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double dot = distance < 1.0E-6 ? 1.0 : Math.clamp((dx * forwardX + dz * forwardZ) / distance, 0.0, 1.0);
        double lookLength = animLength + (worldLength - animLength) * dot;
        return (float) Math.min(lookLength / animLength, 1.0);
    }

    /** Applies the scale to a root position {x, y, z} (forward = +z): sideways and forward parts shrink. */
    public static double[] apply(double[] root, float scale) {
        return new double[]{root[0] * scale, root[1], root[2] > 0.0 ? root[2] * scale : root[2]};
    }

    /**
     * Whether an attack's step is shortened towards the aimed target. Not for dash attacks: they cut while running
     * past the target with the blade trailing, so a step that stops in front of it never reached it (owner report
     * 2026-12-09: sprint attacks dealt no damage).
     */
    public static boolean traces(net.mavenmc.combat.weapon.Moveset.Kind kind) {
        return kind != net.mavenmc.combat.weapon.Moveset.Kind.DASH;
    }
}
