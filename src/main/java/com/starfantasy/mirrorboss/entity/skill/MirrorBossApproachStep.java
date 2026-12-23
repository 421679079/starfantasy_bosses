package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import net.minecraft.world.phys.Vec3;

final class MirrorBossApproachStep {
    private Vec3 direction = Vec3.ZERO;
    private int ticksRemaining;
    private double distancePerTick;
    private String label = "";

    void reset() {
        this.direction = Vec3.ZERO;
        this.ticksRemaining = 0;
        this.distancePerTick = 0.0D;
        this.label = "";
    }

    StartResult start(Vec3 horizontalDelta, MirrorBossSkillConfig.Settings settings, String label) {
        return this.start(horizontalDelta, settings, label, -1.0D);
    }

    StartResult start(Vec3 horizontalDelta, MirrorBossSkillConfig.Settings settings, String label,
                      double maxTotalDistanceOverride) {
        double currentDistance = horizontalDelta.length();
        int ticks = Math.max(1, settings.stepTicks);
        double targetDistance = Math.max(0.0D, settings.stepTargetDistance);
        double defaultMaxTotalDistance = Math.max(0.0D, settings.stepMaxPerTick) * ticks;
        double maxTotalDistance = maxTotalDistanceOverride >= 0.0D
                ? Math.min(maxTotalDistanceOverride, defaultMaxTotalDistance)
                : defaultMaxTotalDistance;
        double totalDistance = currentDistance <= targetDistance
                ? currentDistance * 0.1D
                : Math.max(0.0D, currentDistance - targetDistance);
        totalDistance = Math.min(totalDistance, maxTotalDistance);
        this.distancePerTick = Math.min(totalDistance / ticks, settings.stepMaxPerTick);
        this.ticksRemaining = this.distancePerTick > 0.0D ? ticks : 0;
        this.direction = horizontalDelta.lengthSqr() < 1.0E-4D ? Vec3.ZERO : horizontalDelta.normalize();
        this.label = label == null ? "" : label;
        return new StartResult(currentDistance, targetDistance, this.ticksRemaining,
                this.distancePerTick, this.direction);
    }

    boolean canTick() {
        return this.ticksRemaining > 0 && this.distancePerTick > 0.0D && this.direction.lengthSqr() >= 1.0E-4D;
    }

    double tick(MirrorBossEntity boss) {
        double actualDistance = MirrorBossMovementHelper.stepAlongDirection(boss, this.direction, this.distancePerTick);
        this.ticksRemaining--;
        return actualDistance;
    }

    int ticksRemaining() {
        return this.ticksRemaining;
    }

    double distancePerTick() {
        return this.distancePerTick;
    }

    String label() {
        return this.label;
    }

    record StartResult(double currentDistance, double targetDistance, int ticksRemaining,
                       double distancePerTick, Vec3 direction) {
    }
}
