package com.starfantasy.bosses.entity.voidworm;

import java.util.ArrayDeque;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class VoidWormTargetMotion {
    static final int SAMPLE_TICKS = 4;
    private record Sample(long tick, Vec3 position) {}
    private final ArrayDeque<Sample> samples = new ArrayDeque<>(SAMPLE_TICKS + 1);
    private UUID targetId;

    void clear() { samples.clear(); targetId = null; }

    void sample(LivingEntity target, long tick) {
        Vec3 position = target.position();
        Sample last = samples.peekLast();
        if (!target.getUUID().equals(targetId) || last != null && (tick < last.tick()
                || tick - last.tick() > SAMPLE_TICKS || position.distanceToSqr(last.position()) > 64 * 64)) {
            clear();
        }
        targetId = target.getUUID();
        if (!samples.isEmpty() && samples.peekLast().tick() == tick) samples.removeLast();
        samples.addLast(new Sample(tick, position));
        while (samples.peekFirst().tick() < tick - SAMPLE_TICKS) samples.removeFirst();
    }

    Vec3 horizontalVelocity() {
        if (samples.size() < 2) return Vec3.ZERO;
        Sample first = samples.peekFirst(), last = samples.peekLast();
        return last.position().subtract(first.position()).multiply(1, 0, 1)
                .scale(1.0 / (last.tick() - first.tick()));
    }
}
