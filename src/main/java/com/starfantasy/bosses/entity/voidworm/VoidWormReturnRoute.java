package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.world.phys.Vec3;

public final class VoidWormReturnRoute {
    private static final int STEPS = 128;
    private final Vec3[] points = new Vec3[STEPS + 1];
    private final double[] distances = new double[STEPS + 1];
    private final Vec3 portal;

    public static Vec3 horizontalPortalPosition(Vec3 start, Vec3 heading) {
        Vec3 horizontal = new Vec3(heading.x, 0, heading.z);
        if (horizontal.lengthSqr() < 1e-8) horizontal = new Vec3(0, 0, 1);
        return start.add(horizontal.normalize().scale(32));
    }

    public VoidWormReturnRoute(Vec3 start, Vec3 heading, Vec3 portal) {
        this.portal = portal;
        Vec3 control1 = start.add(heading.normalize().scale(30));
        Vec3 control2 = portal.add(0, -30, 0);
        for (int i = 0; i <= STEPS; i++) {
            double t = i / (double)STEPS, u = 1 - t;
            points[i] = start.scale(u * u * u).add(control1.scale(3 * u * u * t))
                    .add(control2.scale(3 * u * t * t)).add(portal.scale(t * t * t));
            if (i > 0) distances[i] = distances[i - 1] + points[i].distanceTo(points[i - 1]);
        }
    }
    public Vec3 portal() { return portal; }
    public double length() { return distances[STEPS]; }
    public Vec3 at(double distance) {
        if (distance >= length()) return portal;
        for (int i = 1; i <= STEPS; i++) {
            if (distances[i] >= distance) return points[i - 1].lerp(points[i],
                    Math.max(0, (distance - distances[i - 1]) / (distances[i] - distances[i - 1])));
        }
        return portal;
    }
}
