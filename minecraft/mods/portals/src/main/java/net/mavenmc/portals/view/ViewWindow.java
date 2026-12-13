package net.mavenmc.portals.view;

import net.minecraft.world.phys.Vec3;

/**
 * Portal view: the part of the world at the other end that can be seen through the portal's opening – a pyramid from
 * the camera through the four corners of the opening, starting behind the cutting plane. Only world sections that touch
 * it need to be drawn (same idea as Immersive Portals' frustum culling); a portal that is small on screen then costs
 * far less than a whole second picture.
 */
public final class ViewWindow {
    /** Planes as (nx, ny, nz, d); a point is inside when n·p + d >= 0 for all of them. */
    private final double[] planes;

    private ViewWindow(double[] planes) {
        this.planes = planes;
    }

    /**
     * @param camera    the camera at the other end
     * @param corners   the opening's corners at the other end, in order around it
     * @param inside    a point inside the opening (its middle)
     * @param cutNormal normal of the cutting plane, pointing away from the camera
     * @param cutPoint  a point on the cutting plane
     */
    public static ViewWindow of(Vec3 camera, Vec3[] corners, Vec3 inside, Vec3 cutNormal, Vec3 cutPoint) {
        double[] planes = new double[(corners.length + 1) * 4];
        int count = 0;
        for (int i = 0; i < corners.length; i++) {
            Vec3 a = corners[i].subtract(camera);
            Vec3 b = corners[(i + 1) % corners.length].subtract(camera);
            Vec3 n = a.cross(b);
            double length = n.length();
            if (length < 1.0E-6) {
                continue;
            }
            n = n.scale(1.0 / length);
            double side = n.dot(inside.subtract(camera));
            if (Math.abs(side) < 1.0E-6) {
                continue;
            }
            if (side < 0) {
                n = n.scale(-1);
            }
            count = put(planes, count, n, camera);
        }
        count = put(planes, count, cutNormal, cutPoint);
        double[] exact = new double[count * 4];
        System.arraycopy(planes, 0, exact, 0, exact.length);
        return new ViewWindow(exact);
    }

    private static int put(double[] planes, int count, Vec3 normal, Vec3 point) {
        planes[count * 4] = normal.x;
        planes[count * 4 + 1] = normal.y;
        planes[count * 4 + 2] = normal.z;
        planes[count * 4 + 3] = -normal.dot(point);
        return count + 1;
    }

    /** Whether the box may be visible through the opening (false only when it lies completely outside one plane). */
    public boolean touches(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        for (int i = 0; i < planes.length; i += 4) {
            double nx = planes[i];
            double ny = planes[i + 1];
            double nz = planes[i + 2];
            // The box corner farthest along the plane's normal.
            double far = nx * (nx > 0 ? maxX : minX) + ny * (ny > 0 ? maxY : minY) + nz * (nz > 0 ? maxZ : minZ) + planes[i + 3];
            if (far < 0) {
                return false;
            }
        }
        return true;
    }
}
