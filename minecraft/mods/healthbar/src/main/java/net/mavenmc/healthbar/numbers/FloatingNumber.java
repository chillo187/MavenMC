package net.mavenmc.healthbar.numbers;

import java.util.random.RandomGenerator;

/**
 * One damage number (spec 13.3): it starts a little above the head, jumps up and slightly towards the camera side,
 * falls back with gravity, stops on solid ground and disappears after {@link #LIFETIME} ticks. Movement like a
 * vanilla particle (random speed 0.06–0.18 blocks per tick plus a lift of 0.1, gravity 0.75 × 0.04, friction 0.99).
 */
public final class FloatingNumber {
    public static final int LIFETIME = 32;
    private static final double GRAVITY = 0.75 * 0.04;
    private static final double FRICTION = 0.99;
    private static final double GROUND_FRICTION = 0.7;

    /** Whether a point is inside a solid block (the number lands on it). */
    public interface Ground {
        boolean solid(double x, double y, double z);
    }

    public final String text;
    public final int color;
    public double x;
    public double y;
    public double z;
    public double xo;
    public double yo;
    public double zo;
    private double vx;
    private double vy;
    private double vz;
    private int age;
    private boolean onGround;

    public FloatingNumber(String text, int color, double x, double y, double z, double vx, double vy, double vz) {
        this.text = text;
        this.color = color;
        this.x = this.xo = x;
        this.y = this.yo = y;
        this.z = this.zo = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }

    /**
     * Spawns a number above an entity.
     *
     * @param top          entity position with y at the top of its box
     * @param motion       the entity's current movement (x, y, z)
     * @param toEntityX    direction camera → entity, normalised (x)
     * @param toEntityZ    direction camera → entity, normalised (z)
     * @param width        the entity's width
     */
    public static FloatingNumber spawn(String text, int color, double topX, double topY, double topZ, double[] motion,
                                       double toEntityX, double toEntityZ, double width, RandomGenerator random) {
        // Mostly up, a bit towards the camera; the vanilla particle start randomises it slightly.
        double ax = motion[0] - toEntityX * width * 10.0;
        double ay = motion[1] + 20.0;
        double az = motion[2] - toEntityZ * width * 10.0;
        ax += (random.nextDouble() * 2.0 - 1.0) * 0.4;
        ay += (random.nextDouble() * 2.0 - 1.0) * 0.4;
        az += (random.nextDouble() * 2.0 - 1.0) * 0.4;
        double speed = (random.nextDouble() + random.nextDouble() + 1.0) * 0.15;
        double length = Math.sqrt(ax * ax + ay * ay + az * az);
        double scale = length == 0.0 ? 0.0 : speed * 0.4 / length;
        return new FloatingNumber(text, color, topX, topY + 0.25, topZ, ax * scale, ay * scale + 0.1, az * scale);
    }

    /** One game tick; false when the number is gone. */
    public boolean tick(Ground ground) {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= LIFETIME) {
            return false;
        }
        vy -= GRAVITY;
        double nx = x + vx;
        double ny = y + vy;
        double nz = z + vz;
        if (vy < 0.0 && ground.solid(nx, ny, nz)) {
            ny = y;
            vy = 0.0;
            onGround = true;
        }
        x = nx;
        y = ny;
        z = nz;
        vx *= FRICTION;
        vy *= FRICTION;
        vz *= FRICTION;
        if (onGround) {
            vx *= GROUND_FRICTION;
            vz *= GROUND_FRICTION;
        }
        return true;
    }

    public int age() {
        return age;
    }
}
