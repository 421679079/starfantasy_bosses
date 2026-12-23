package com.starfantasy.bosses.entity.voidworm;

import java.util.ArrayList;
import net.minecraft.world.phys.Vec3;

public final class VoidWormCoreRoute {
    private final ArrayList<Vec3> points = new ArrayList<>();
    private final ArrayList<Double> distances = new ArrayList<>();
    private final double orbitEnd;
    private final Vec3 crest;

    public VoidWormCoreRoute(Vec3 start, Vec3 heading, Vec3 groundCenter) {
        double radius = orbitRadius();
        double angle = Math.atan2(start.z - groundCenter.z, start.x - groundCenter.x);
        Vec3 tangent = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
        Vec3 entry = groundCenter.add(Math.cos(angle) * radius, 20, Math.sin(angle) * radius);
        double handle = Math.min(48, Math.max(12, start.distanceTo(entry) * .4));
        add(start);
        Vec3 control = start.add(heading.normalize().scale(handle));
        control = new Vec3(control.x, Math.max(Math.min(start.y, groundCenter.y + 16), control.y), control.z);
        bezier(start, control, entry.subtract(tangent.scale(handle)), entry, 128);
        for (int i = 1; i <= 384; i++) {
            double t = i / 384.0, a = angle + Math.PI * 2 * t;
            add(groundCenter.add(Math.cos(a) * radius, 20 - t * 6, Math.sin(a) * radius));
        }
        orbitEnd = length();
        Vec3 base = points.get(points.size() - 1);
        int segments = 192;
        Vec3 inward = new Vec3(-Math.cos(angle), 0, -Math.sin(angle));
        crest = groundCenter.add(0, crestHeight(), 0);
        bezier(base, base.add(tangent.scale(14)), crest.subtract(inward.scale(14)), crest, segments);
        Vec3 end = groundCenter.add(inward.scale(3)).add(0, headHeight(), 0);
        double lo = 0, hi = VoidWormCoreLayout.CENTER_DISTANCE;
        for (int i = 0; i < 50; i++) {
            double h = (lo + hi) * .5;
            double arc = bezierLength(crest, crest.add(inward.scale(h)), end.add(inward.scale(h)), end);
            if (arc < VoidWormCoreLayout.CENTER_DISTANCE) lo = h; else hi = h;
        }
        double hook = (lo + hi) * .5;
        bezier(crest, crest.add(inward.scale(hook)), end.add(inward.scale(hook)), end, segments);
    }
    public static double orbitRadius() { return .5 * Math.max(36, VoidWormTuning.TAIL_DISTANCE / (Math.PI * 2) + 6); }
    public static double crestHeight() { return 40; }
    public static double headHeight() { return 1.5; }
    public static Vec3 arenaPoint(Vec3 head, Vec3 player, Vec3 fallbackLook) {
        Vec3 towardHead = head.subtract(player).multiply(1, 0, 1);
        if (towardHead.lengthSqr() < 1e-8) towardHead = fallbackLook.multiply(1, 0, 1);
        if (towardHead.lengthSqr() < 1e-8) towardHead = new Vec3(0, 0, 1);
        return player.add(towardHead.normalize().scale(VoidWormCoreLaser.ARENA_OFFSET));
    }
    private void bezier(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int count) {
        for (int i = 1; i <= count; i++) {
            double t = i / (double)count, u = 1 - t;
            add(a.scale(u*u*u).add(b.scale(3*u*u*t)).add(c.scale(3*u*t*t)).add(d.scale(t*t*t)));
        }
    }
    private static double bezierLength(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        double length = 0; Vec3 previous = a;
        for (int i = 1; i <= 192; i++) {
            double t = i / 192.0, u = 1 - t;
            Vec3 point = a.scale(u*u*u).add(b.scale(3*u*u*t)).add(c.scale(3*u*t*t)).add(d.scale(t*t*t));
            length += point.distanceTo(previous); previous = point;
        }
        return length;
    }
    private void add(Vec3 p) {
        distances.add(points.isEmpty() ? 0 : length() + p.distanceTo(points.get(points.size() - 1)));
        points.add(p);
    }
    public double length() { return distances.get(distances.size() - 1); }
    public double orbitEnd() { return orbitEnd; }
    public Vec3 crest() { return crest; }
    public Vec3 at(double distance) {
        if (distance <= 0) return points.get(0);
        if (distance >= length()) return points.get(points.size() - 1);
        int lo = 1, hi = points.size() - 1;
        while (lo < hi) { int mid = (lo + hi) >>> 1; if (distances.get(mid) < distance) lo = mid + 1; else hi = mid; }
        double before = distances.get(lo - 1), span = distances.get(lo) - before;
        return points.get(lo - 1).lerp(points.get(lo), span < 1e-9 ? 0 : (distance - before) / span);
    }
    public Vec3 forward(double distance) { return at(Math.min(length(), distance + .1)).subtract(at(Math.max(0, distance - .1))).normalize(); }
}
