package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.world.phys.Vec3;

final class VoidWormAssaultClearance {
    private final Vec3 horizontal;
    private double remaining = VoidWormAssault.UNDERGROUND_CLEARANCE;

    VoidWormAssaultClearance(Vec3 heading, float fallbackYaw) {
        horizontal = VoidWormRoaming.horizontal(heading, fallbackYaw);
    }

    boolean complete() { return remaining <= 1e-8; }

    Vec3 step(Vec3 heading, double speed) {
        if (complete()) return Vec3.ZERO;
        Vec3 leveled = VoidWormPath.turnTowards(heading, horizontal, VoidWormAssault.TURN_DEGREES);
        if (leveled.distanceToSqr(horizontal) > 1e-10) return leveled.scale(speed);
        double distance = Math.min(speed, remaining);
        remaining -= distance;
        return horizontal.scale(distance);
    }
}
