package com.starfantasy.bosses.entity.fleurdelys;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FleurdelysSurfacePath {
    private static final double EPS = 1e-6;
    private static final int MAX_SEGMENTS = 2048;
    public record Segment(Vec3 from, Vec3 to, Vec3 normal) {}
    private record Span(double start, double end, double height, Vec3 entry, Vec3 exit) {}
    private FleurdelysSurfacePath() {}

    public static List<Segment> trace(ServerLevel level, Vec3 origin, float yaw) {
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        double fx = forward.x, fz = forward.z;
        var cuts = new TreeSet<Double>(); cuts.add(0.0); cuts.add(FleurdelysBladeCombat.LENGTH);
        crossings(cuts, origin.x, fx); crossings(cuts, origin.z, fz);
        var distances = new ArrayList<>(cuts);
        var runs = new ArrayList<Span>();
        for (int i = 1; i < distances.size(); i++) {
            double start = distances.get(i - 1), end = distances.get(i);
            if (end - start < EPS) continue;
            Vec3 mid = origin.add(forward.scale((start + end) / 2));
            int x = (int)Math.floor(mid.x), z = (int)Math.floor(mid.z);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getMinBuildHeight(), z);
            if (!level.hasChunkAt(pos)) continue;
            int top = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                Math.min(level.getMaxBuildHeight() - 1, (int)Math.floor(origin.y + FleurdelysBladeCombat.HEIGHT)));
            var spans = new ArrayList<Span>();
            for (int y = top; y >= level.getMinBuildHeight(); y--) {
                pos.setY(y);
                var state = level.getBlockState(pos);
                if (state.isAir() || state.is(BlockTags.LEAVES)) continue;
                for (AABB shape : state.getCollisionShape(level, pos).toAabbs()) {
                    Span span = clip(origin, forward, shape.move(x, y, z), start, end);
                    if (span != null) spans.add(span);
                }
                if (covered(spans, start, end)) break;
            }
            var edges = new TreeSet<Double>(); edges.add(start); edges.add(end);
            for (Span s : spans) { edges.add(s.start); edges.add(s.end); }
            var points = new ArrayList<>(edges);
            for (int j = 1; j < points.size(); j++) {
                double a = points.get(j - 1), b = points.get(j), m = (a + b) / 2;
                if (b - a < EPS) continue;
                Span chosen = spans.stream().filter(s -> m >= s.start && m <= s.end)
                    .max(Comparator.comparingDouble(Span::height)).orElse(null);
                if (chosen != null) runs.add(new Span(a, b, chosen.height, chosen.entry, chosen.exit));
            }
        }
        var merged = new ArrayList<Span>();
        for (Span s : runs) {
            if (!merged.isEmpty()) {
                Span last = merged.get(merged.size() - 1);
                if (Math.abs(last.end - s.start) < EPS && Math.abs(last.height - s.height) < EPS) {
                    merged.set(merged.size() - 1, new Span(last.start, s.end, s.height, last.entry, s.exit));
                    continue;
                }
            }
            merged.add(s);
        }
        var result = new ArrayList<Segment>();
        Span previous = null;
        for (Span s : merged) {
            if (previous != null && Math.abs(previous.end - s.start) < EPS
                && Math.abs(previous.height - s.height) > EPS) {
                boolean rising = s.height > previous.height;
                Vec3 normal = rising ? s.entry : previous.exit;
                if (normal.lengthSqr() < EPS) normal = forward.scale(rising ? -1 : 1);
                appendWall(level, origin, forward, s.start, previous.height, s.height, normal, result);
            }
            result.add(new Segment(point(forward, s.start, s.height - origin.y),
                point(forward, s.end, s.height - origin.y), new Vec3(0, 1, 0)));
            previous = s;
        }
        if (result.size() > MAX_SEGMENTS) return List.copyOf(result.subList(0, MAX_SEGMENTS));
        return List.copyOf(result);
    }

    private static void appendWall(ServerLevel level, Vec3 origin, Vec3 forward, double distance,
                                   double from, double to, Vec3 normal, List<Segment> result) {
        Vec3 boundary = origin.add(forward.scale(distance));
        Vec3 inside = boundary.subtract(normal.scale(.001));
        int x = (int)Math.floor(inside.x), z = (int)Math.floor(inside.z);
        double low = Math.min(from, to), high = Math.max(from, to);
        var intervals = new ArrayList<double[]>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, (int)Math.floor(low), z);
        if (!level.hasChunkAt(pos)) return;
        for (int y = Math.max(level.getMinBuildHeight(), (int)Math.floor(low)); y < Math.min(level.getMaxBuildHeight(), Math.ceil(high)); y++) {
            pos.setY(y); var state = level.getBlockState(pos);
            if (state.isAir() || state.is(BlockTags.LEAVES)) continue;
            for (AABB local : state.getCollisionShape(level, pos).toAabbs()) {
                AABB box = local.move(x, y, z);
                boolean face = Math.abs(normal.x) > .5
                    ? Math.abs(boundary.x - (normal.x < 0 ? box.minX : box.maxX)) < .002
                        && boundary.z >= box.minZ - EPS && boundary.z <= box.maxZ + EPS
                    : Math.abs(boundary.z - (normal.z < 0 ? box.minZ : box.maxZ)) < .002
                        && boundary.x >= box.minX - EPS && boundary.x <= box.maxX + EPS;
                double a = Math.max(low, box.minY), b = Math.min(high, box.maxY);
                if (face && b - a > EPS) intervals.add(new double[]{a, b});
            }
        }
        intervals.sort(Comparator.comparingDouble(v -> v[0]));
        var merged = new ArrayList<double[]>();
        for (double[] v : intervals) {
            if (!merged.isEmpty() && v[0] <= merged.get(merged.size() - 1)[1] + EPS)
                merged.get(merged.size() - 1)[1] = Math.max(v[1], merged.get(merged.size() - 1)[1]);
            else merged.add(v);
        }
        for (double[] v : merged) result.add(new Segment(
            point(forward, distance, (to > from ? v[0] : v[1]) - origin.y),
            point(forward, distance, (to > from ? v[1] : v[0]) - origin.y), normal));
    }

    private static Vec3 point(Vec3 forward, double distance, double y) {
        return new Vec3(forward.x * distance, y, forward.z * distance);
    }
    private static void crossings(TreeSet<Double> cuts, double origin, double direction) {
        if (Math.abs(direction) < EPS) return;
        double end = origin + direction * FleurdelysBladeCombat.LENGTH;
        for (int boundary = (int)Math.floor(Math.min(origin, end)) + 1; boundary <= Math.ceil(Math.max(origin, end)); boundary++) {
            double distance = (boundary - origin) / direction;
            if (distance > EPS && distance < FleurdelysBladeCombat.LENGTH - EPS) cuts.add(distance);
        }
    }
    private static Span clip(Vec3 origin, Vec3 forward, AABB box, double start, double end) {
        double enter = Double.NEGATIVE_INFINITY, exit = Double.POSITIVE_INFINITY;
        Vec3 entryNormal = Vec3.ZERO, exitNormal = Vec3.ZERO;
        for (int axis = 0; axis < 2; axis++) {
            double o = axis == 0 ? origin.x : origin.z, d = axis == 0 ? forward.x : forward.z;
            double lo = axis == 0 ? box.minX : box.minZ, hi = axis == 0 ? box.maxX : box.maxZ;
            if (Math.abs(d) < EPS) { if (o < lo || o > hi) return null; continue; }
            double a = (lo - o) / d, b = (hi - o) / d;
            Vec3 n = axis == 0 ? new Vec3(-Math.signum(d), 0, 0) : new Vec3(0, 0, -Math.signum(d));
            if (Math.min(a, b) > enter) { enter = Math.min(a, b); entryNormal = n; }
            if (Math.max(a, b) < exit) { exit = Math.max(a, b); exitNormal = n.scale(-1); }
        }
        enter = Math.max(start, enter); exit = Math.min(end, exit);
        return exit - enter > EPS ? new Span(enter, exit, box.maxY, entryNormal, exitNormal) : null;
    }
    private static boolean covered(List<Span> spans, double start, double end) {
        if (spans.isEmpty()) return false;
        double reach = start;
        for (Span s : spans.stream().sorted(Comparator.comparingDouble(Span::start)).toList()) { if (s.start > reach + EPS) return false; reach = Math.max(reach, s.end); }
        return reach >= end - EPS;
    }

    public static void write(FriendlyByteBuf buffer, List<Segment> segments) {
        buffer.writeVarInt(segments.size());
        for (Segment s : segments) for (Vec3 v : new Vec3[]{s.from, s.to, s.normal}) {
            buffer.writeFloat((float)v.x); buffer.writeFloat((float)v.y); buffer.writeFloat((float)v.z);
        }
    }
    public static List<Segment> read(FriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_SEGMENTS) throw new IllegalArgumentException("Invalid surface path size");
        var result = new ArrayList<Segment>(count);
        for (int i = 0; i < count; i++) result.add(new Segment(vector(buffer), vector(buffer), vector(buffer)));
        return List.copyOf(result);
    }
    private static Vec3 vector(FriendlyByteBuf b) {
        float x = b.readFloat(), y = b.readFloat(), z = b.readFloat();
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) throw new IllegalArgumentException("Invalid surface path coordinate");
        return new Vec3(x, y, z);
    }
}
