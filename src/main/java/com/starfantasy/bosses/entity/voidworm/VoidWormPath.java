package com.starfantasy.bosses.entity.voidworm;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.phys.Vec3;

public final class VoidWormPath {
    public record Sample(Vec3 position, Vec3 forward) {}
    private record Knot(double distance, Vec3 position, Vec3 forward) {}
    private final Deque<Knot> knots = new ArrayDeque<>();
    private final double capacity;
    private double travelled;

    public VoidWormPath(double capacity) {
        if (!(capacity > 0) || !Double.isFinite(capacity)) throw new IllegalArgumentException("capacity");
        this.capacity = capacity;
    }

    public void reset(Vec3 origin, Vec3 forward) {
        knots.clear();
        travelled = 0;
        knots.add(new Knot(-capacity, origin, forward.normalize()));
        knots.add(new Knot(0, origin, forward.normalize()));
    }

    public void append(Vec3 position, Vec3 forward) {
        if (knots.isEmpty()) { reset(position, forward); return; }
        double step = position.distanceTo(knots.getLast().position());
        if (step < 1.0E-5) return;
        travelled += step;
        knots.addLast(new Knot(travelled, position, forward.normalize()));
        while (knots.size() > 2) {
            var iterator = knots.iterator();
            iterator.next();
            if (iterator.next().distance() > travelled - capacity) break;
            knots.removeFirst();
        }
    }

    public Sample behind(double distance) {
        if (knots.isEmpty()) throw new IllegalStateException("Path not initialized");
        double target = travelled - Math.max(0, distance);
        Knot newer = knots.getLast();
        for (var iterator = knots.descendingIterator(); iterator.hasNext();) {
            Knot older = iterator.next();
            if (older.distance() <= target) {
                double span = newer.distance() - older.distance();
                double t = span < 1.0E-8 ? 0 : Math.max(0, Math.min(1, (target - older.distance()) / span));
                Vec3 direction = older.forward().lerp(newer.forward(), t);
                if (direction.lengthSqr() < 1.0E-8) direction = newer.forward();
                return new Sample(older.position().lerp(newer.position(), t), direction.normalize());
            }
            newer = older;
        }
        Knot first = knots.getFirst();
        return new Sample(first.position(), first.forward());
    }

    public double travelled() { return travelled; }
    public int size() { return knots.size(); }

    ListTag save() {
        ListTag result = new ListTag();
        for (Knot knot : knots) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("Distance", knot.distance());
            tag.putDouble("X", knot.position().x); tag.putDouble("Y", knot.position().y); tag.putDouble("Z", knot.position().z);
            tag.putDouble("DX", knot.forward().x); tag.putDouble("DY", knot.forward().y); tag.putDouble("DZ", knot.forward().z);
            result.add(tag);
        }
        return result;
    }

    boolean load(ListTag saved) {
        if (saved.isEmpty()) return false;
        Deque<Knot> restored = new ArrayDeque<>();
        double previous = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag tag = saved.getCompound(i);
            double distance = tag.getDouble("Distance");
            Vec3 position = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            Vec3 forward = new Vec3(tag.getDouble("DX"), tag.getDouble("DY"), tag.getDouble("DZ"));
            if (!Double.isFinite(distance) || distance <= previous || !Double.isFinite(position.lengthSqr())
                    || !Double.isFinite(forward.lengthSqr()) || forward.lengthSqr() < 1.0E-10) return false;
            restored.addLast(new Knot(distance, position, forward.normalize()));
            previous = distance;
        }
        knots.clear(); knots.addAll(restored); travelled = previous;
        return true;
    }

    public static Vec3 turnTowards(Vec3 from, Vec3 to, double degrees) {
        if (to.lengthSqr() < 1.0E-10) return from.normalize();
        if (from.lengthSqr() < 1.0E-10) return to.normalize();
        Vec3 a = from.normalize(), b = to.normalize();
        double angle = Math.acos(Math.max(-1, Math.min(1, a.dot(b))));
        double step = Math.toRadians(Math.max(0, degrees));
        if (angle <= step) return b;
        Vec3 axis = a.cross(b);
        if (axis.lengthSqr() < 1.0E-10) axis = a.cross(Math.abs(a.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
        axis = axis.normalize();
        return a.scale(Math.cos(step)).add(axis.cross(a).scale(Math.sin(step))).normalize();
    }
}
