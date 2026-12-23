package com.starfantasy.bosses.util;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BossDeathExplosion {
    private static final int PARTICLE_COUNT = 1000;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0D - Math.sqrt(5.0D));

    private BossDeathExplosion() {}

    public static void spawnSphere(Level level, Vec3 center, ParticleOptions particle) {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            double y = 1.0D - i / (PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - y * y);
            double x = Math.cos(GOLDEN_ANGLE * i) * radius;
            double z = Math.sin(GOLDEN_ANGLE * i) * radius;
            if (level instanceof ServerLevel server) {
                server.sendParticles(particle, center.x, center.y, center.z, 0, x, y, z, 1.0D);
            } else {
                level.addParticle(particle, center.x, center.y, center.z, x, y, z);
            }
        }
    }
}
