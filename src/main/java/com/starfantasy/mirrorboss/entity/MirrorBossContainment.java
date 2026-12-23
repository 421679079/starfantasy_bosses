package com.starfantasy.mirrorboss.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class MirrorBossContainment {
    private static final double ESCAPE_DISTANCE = 60.0D;

    private MirrorBossContainment() {}

    static Vec3 returnVelocity(Vec3 boss, Vec3 player) {
        double dx = boss.x - player.x;
        double dz = boss.z - player.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance <= ESCAPE_DISTANCE + 1.0E-6D) return Vec3.ZERO;
        double strength = Mth.clamp(2.4D + (distance - ESCAPE_DISTANCE) * 0.025D, 2.4D, 3.8D);
        double upward = Mth.clamp(0.35D + (boss.y - player.y) * 0.05D, 0.2D, 0.8D);
        return new Vec3(dx / distance * strength, upward, dz / distance * strength);
    }
}
