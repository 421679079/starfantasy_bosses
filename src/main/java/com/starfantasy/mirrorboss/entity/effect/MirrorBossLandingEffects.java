package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.library.vfx.StarFantasyVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public final class MirrorBossLandingEffects {
    private static final int GROUND_SEARCH_UP = 2;
    private static final int GROUND_SEARCH_DOWN = 6;
    private static final int SLAM_SHOCKWAVE_DURATION_TICKS = 10;
    private static final int COMBO_FLY_SLAM_SHOCKWAVE_DURATION_TICKS = 10;
    private static final double SLAM_SHOCKWAVE_SOURCE_Y_OFFSET = 0.5D;
    private static final double LARGE_SLAM_SHOCKWAVE_RADIUS_SCALE = 2.0D;

    private MirrorBossLandingEffects() {
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo2 config, Vec3 landingPosition) {
        play(boss, config, landingPosition, config.landingRadius);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo2 config, Vec3 landingPosition,
                            double effectRadius) {
        play(boss, landingPosition, config.landingEffectEnabled, effectRadius,
                config.landingFallingBlockCount, config.landingFallingBlockLifetime,
                config.landingScreenShakeRadius, config.landingScreenShakeTicks);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo3 config, Vec3 landingPosition) {
        play(boss, config, landingPosition, config.finalLandingRadius);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo3 config, Vec3 landingPosition,
                            double effectRadius) {
        play(boss, landingPosition, config.finalLandingEffectEnabled, effectRadius,
                config.finalFallingBlockCount, config.finalFallingBlockLifetime,
                config.finalScreenShakeRadius, config.finalScreenShakeTicks);
    }

    public static void playNoFallingBlocks(MirrorBossEntity boss, MirrorBossSkillConfig.Combo3 config,
                                           Vec3 landingPosition) {
        playNoFallingBlocks(boss, config, landingPosition, config.finalLandingRadius);
    }

    public static void playNoFallingBlocks(MirrorBossEntity boss, MirrorBossSkillConfig.Combo3 config,
                                           Vec3 landingPosition, double effectRadius) {
        play(boss, landingPosition, config.finalLandingEffectEnabled, effectRadius,
                0, config.finalFallingBlockLifetime,
                config.finalScreenShakeRadius, config.finalScreenShakeTicks);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo4 config, Vec3 landingPosition) {
        play(boss, config, landingPosition, config.finalLandingRadius);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo4 config, Vec3 landingPosition,
                            double effectRadius) {
        play(boss, landingPosition, config.finalLandingEffectEnabled, effectRadius,
                config.finalFallingBlockCount, config.finalFallingBlockLifetime,
                config.finalScreenShakeRadius, config.finalScreenShakeTicks);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo5 config, Vec3 landingPosition) {
        play(boss, config, landingPosition, config.slamRadius);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.Combo5 config, Vec3 landingPosition,
                            double shockwaveRadius) {
        play(boss, landingPosition, config.slamLandingEffectEnabled, shockwaveRadius,
                config.slamFallingBlockCount, config.slamFallingBlockLifetime,
                config.slamScreenShakeRadius, config.slamScreenShakeTicks);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.ComboFly config, Vec3 landingPosition) {
        playComboFlyFinal(boss, config, landingPosition);
    }

    public static void play(MirrorBossEntity boss, MirrorBossSkillConfig.ComboSword config, Vec3 landingPosition) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        double radius = Math.max(1.0D, config.finalWarningRadius);
        double soundRadius = Math.max(config.finalScreenShakeRadius, config.finalWarningRadius);
        StarFantasyVfx.stompAtNearbyPlayers(boss, landingPosition, soundRadius, 1.25F, 1.0F);
        playGroundSlamShockwave(boss, landingPosition, radius, COMBO_FLY_SLAM_SHOCKWAVE_DURATION_TICKS,
                LARGE_SLAM_SHOCKWAVE_RADIUS_SCALE);
        spawnUprightShockwaveBlockWave(level, landingPosition, radius, config.finalFallingBlockCount,
                config.finalFallingBlockLifetime, 0, 1);
        if (config.finalScreenShakeTicks > 0) {
            StarFantasyVfx.areaShake(boss, landingPosition, config.finalScreenShakeRadius,
                    config.finalScreenShakeTicks, (float) config.finalScreenShakeIntensity);
        }
    }

    public static void playGroundSlamShockwave(MirrorBossEntity boss, Vec3 groundPosition, double radius) {
        playGroundSlamShockwave(boss, groundPosition, radius, SLAM_SHOCKWAVE_DURATION_TICKS);
    }

    public static void playGroundSlamShockwave(MirrorBossEntity boss, Vec3 groundPosition, double radius,
                                               int durationTicks) {
        playGroundSlamShockwave(boss, groundPosition, radius, durationTicks, 1.0D);
    }

    public static void playGroundSlamShockwave(MirrorBossEntity boss, Vec3 groundPosition, double radius,
                                               int durationTicks, double radiusScale) {
        if (groundPosition == null || radius <= 0.0D || durationTicks <= 0) {
            return;
        }
        StarFantasyVfx.slamShockwave(boss, slamShockwaveSourcePosition(groundPosition), radius, durationTicks,
                radiusScale);
    }

    private static Vec3 slamShockwaveSourcePosition(Vec3 groundPosition) {
        return groundPosition.add(0.0D, -SLAM_SHOCKWAVE_SOURCE_Y_OFFSET, 0.0D);
    }

    public static void tickComboFlyFinalLanding(MirrorBossEntity boss, MirrorBossSkillConfig.ComboFly config,
                                                Vec3 landingPosition, int landingTick) {
        if (!config.finalLandingEffectEnabled || config.finalFallingBlockWaveIntervalTicks <= 0
                || !(boss.level() instanceof ServerLevel level)) {
            return;
        }
        if (landingTick <= 0 || landingTick % config.finalFallingBlockWaveIntervalTicks != 0) {
            return;
        }
        int waveIndex = landingTick / config.finalFallingBlockWaveIntervalTicks;
        int waveCount = Math.max(1, config.finalFallingBlockWaveCount);
        if (waveIndex <= 0 || waveIndex >= waveCount) {
            return;
        }
        spawnUprightShockwaveBlockWave(level, landingPosition, Math.max(1.0D, config.finalSlamRadius),
                config.finalFallingBlockCount, config.finalFallingBlockLifetime, waveIndex, waveCount);
    }

    private static void play(MirrorBossEntity boss, Vec3 landingPosition, boolean enabled, double shockwaveRadius,
                             int fallingBlockCount, int fallingBlockLifetime, double screenShakeRadius,
                             int screenShakeTicks) {
        if (!enabled || !(boss.level() instanceof ServerLevel level)) {
            return;
        }

        double radius = Math.max(1.0D, shockwaveRadius);
        StarFantasyVfx.stomp(boss, landingPosition, 1.0F, 1.0F);
        StarFantasyVfx.slamShockwave(boss, landingPosition, radius, SLAM_SHOCKWAVE_DURATION_TICKS, 1.0D);
        spawnVisualFallingBlocks(level, landingPosition, radius, fallingBlockCount, fallingBlockLifetime);
        if (screenShakeTicks > 0) {
            StarFantasyVfx.areaShake(boss, landingPosition, screenShakeRadius, screenShakeTicks, 1.0F);
        }
    }

    private static void playComboFlyFinal(MirrorBossEntity boss, MirrorBossSkillConfig.ComboFly config,
                                          Vec3 landingPosition) {
        if (!config.finalLandingEffectEnabled || !(boss.level() instanceof ServerLevel level)) {
            return;
        }

        double radius = Math.max(1.0D, config.finalSlamRadius);
        double soundRadius = Math.max(config.finalScreenShakeRadius,
                Math.max(config.finalSlamRadius, config.finalShockwaveRadius));
        StarFantasyVfx.stompAtNearbyPlayers(boss, landingPosition, soundRadius, 1.25F, 1.0F);
        StarFantasyVfx.slamShockwave(boss, landingPosition, radius,
                COMBO_FLY_SLAM_SHOCKWAVE_DURATION_TICKS, LARGE_SLAM_SHOCKWAVE_RADIUS_SCALE);
        spawnUprightShockwaveBlockWave(level, landingPosition, radius, config.finalFallingBlockCount,
                config.finalFallingBlockLifetime, 0, Math.max(1, config.finalFallingBlockWaveCount));
        if (config.finalScreenShakeTicks > 0) {
            StarFantasyVfx.areaShake(boss, landingPosition, config.finalScreenShakeRadius,
                    config.finalScreenShakeTicks, (float) config.finalScreenShakeIntensity);
        }
    }

    private static void spawnVisualFallingBlocks(ServerLevel level, Vec3 center, double radius, int maxBlocks,
                                                int lifetime) {
        if (maxBlocks <= 0 || lifetime <= 0) {
            return;
        }

        RandomSource random = level.random;
        Set<BlockPos> used = new HashSet<>();
        int attempts = Math.max(maxBlocks * 8, 24);
        int spawned = 0;
        for (int attempt = 0; attempt < attempts && spawned < maxBlocks; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(random.nextDouble()) * radius;
            BlockPos ground = findGroundBlock(level, center.x + Math.cos(angle) * distance, center.y,
                    center.z + Math.sin(angle) * distance);
            if (ground == null || !used.add(ground)) {
                continue;
            }

            BlockState state = level.getBlockState(ground);
            double distanceFraction = Math.min(1.0D, ground.getCenter().subtract(center).horizontalDistance() / radius);
            float bounce = (float) (0.35D + (1.0D - distanceFraction) * 0.55D + random.nextDouble() * 0.25D);
            float rotationX = randomBetween(random, -35.0F, 35.0F);
            float rotationY = randomBetween(random, -75.0F, 75.0F);
            float rotationZ = randomBetween(random, -35.0F, 35.0F);
            int blockLifetime = Math.max(4, lifetime + random.nextInt(Math.max(1, lifetime / 2)));

            MirrorBossFallingBlockEntity entity = new MirrorBossFallingBlockEntity(
                    level,
                    state,
                    ground.getX() + 0.5D,
                    ground.getY() + 0.5D,
                    ground.getZ() + 0.5D,
                    blockLifetime,
                    bounce,
                    rotationX,
                    rotationY,
                    rotationZ
            );
            level.addFreshEntity(entity);
            spawned++;
        }
    }

    public static void spawnUprightShockwaveBlockWave(ServerLevel level, Vec3 center, double radius, int maxBlocks,
                                                       int lifetime, int waveIndex, int waveCount) {
        if (maxBlocks <= 0 || lifetime <= 0 || waveCount <= 0 || waveIndex < 0 || waveIndex >= waveCount) {
            return;
        }

        RandomSource random = level.random;
        Set<BlockPos> used = new HashSet<>();
        int weightTotal = waveCount * (waveCount + 1) / 2;
        int blockCount = Math.max(3, Mth.ceil(maxBlocks * (waveIndex + 1) / (double) weightTotal));
        double waveProgress = waveCount <= 1 ? 1.0D : waveIndex / (double) (waveCount - 1);
        double waveRadius = Mth.clamp(radius * waveProgress, 0.9D, radius);
        double jitter = Math.max(0.18D, radius / Math.max(1, waveCount) * 0.12D);
        double angleOffset = random.nextDouble() * Math.PI * 2.0D;
        int attempts = Math.max(blockCount * 4, 16);
        int spawned = 0;
        for (int attempt = 0; attempt < attempts && spawned < blockCount; attempt++) {
            double angle = angleOffset + Math.PI * 2.0D * attempt / Math.max(1, blockCount)
                    + randomBetween(random, -0.06D, 0.06D);
            double distance = waveIndex == 0
                    ? Math.sqrt(random.nextDouble()) * waveRadius
                    : Mth.clamp(waveRadius + randomBetween(random, -jitter, jitter), 0.35D, radius);
            BlockPos ground = findGroundBlock(level, center.x + Math.cos(angle) * distance, center.y,
                    center.z + Math.sin(angle) * distance);
            if (ground == null || !used.add(ground)) {
                continue;
            }

            BlockState state = level.getBlockState(ground);
            double distanceFraction = Math.min(1.0D, ground.getCenter().subtract(center).horizontalDistance() / radius);
            float bounce = (float) (0.85D + (1.0D - distanceFraction) * 0.75D + random.nextDouble() * 0.35D);
            int blockLifetime = Math.max(8, lifetime + random.nextInt(Math.max(1, lifetime / 2)));
            MirrorBossFallingBlockEntity entity = new MirrorBossFallingBlockEntity(
                    level,
                    state,
                    ground.getX() + 0.5D,
                    ground.getY() + 0.5D,
                    ground.getZ() + 0.5D,
                    blockLifetime,
                    bounce,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F
            );
            level.addFreshEntity(entity);
            spawned++;
        }
    }

    private static void spawnOutwardShockwaveBlocks(ServerLevel level, Vec3 center, double radius, int maxBlocks,
                                                    int lifetime) {
        if (maxBlocks <= 0 || lifetime <= 0) {
            return;
        }

        RandomSource random = level.random;
        Set<BlockPos> used = new HashSet<>();
        int rings = 4;
        int weightTotal = rings * (rings + 1) / 2;
        int spawned = 0;
        for (int ring = 1; ring <= rings && spawned < maxBlocks; ring++) {
            int ringBlocks = Math.max(4, Mth.ceil(maxBlocks * ring / (double) weightTotal));
            double ringRadius = radius * ring / rings;
            double jitter = radius / rings * 0.22D;
            double angleOffset = random.nextDouble() * Math.PI * 2.0D;
            for (int i = 0; i < ringBlocks && spawned < maxBlocks; i++) {
                double angle = angleOffset + Math.PI * 2.0D * i / ringBlocks
                        + randomBetween(random, -0.09F, 0.09F);
                double distance = Mth.clamp(ringRadius + randomBetween(random, -jitter, jitter),
                        0.35D, radius);
                if (trySpawnOutwardBlock(level, center, radius, angle, distance, lifetime, used, random)) {
                    spawned++;
                }
            }
        }

        int attempts = Math.max(maxBlocks * 6, 24);
        while (spawned < maxBlocks && attempts-- > 0) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = Math.pow(random.nextDouble(), 0.45D) * radius;
            if (trySpawnOutwardBlock(level, center, radius, angle, distance, lifetime, used, random)) {
                spawned++;
            }
        }
    }

    private static boolean trySpawnOutwardBlock(ServerLevel level, Vec3 center, double radius, double angle,
                                                double distance, int lifetime, Set<BlockPos> used,
                                                RandomSource random) {
        BlockPos ground = findGroundBlock(level, center.x + Math.cos(angle) * distance, center.y,
                center.z + Math.sin(angle) * distance);
        if (ground == null || !used.add(ground)) {
            return false;
        }

        BlockState state = level.getBlockState(ground);
        Vec3 radial = new Vec3(ground.getX() + 0.5D - center.x, 0.0D,
                ground.getZ() + 0.5D - center.z);
        if (radial.lengthSqr() < 1.0E-4D) {
            radial = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        }
        radial = radial.normalize();
        double distanceFraction = Math.min(1.0D, ground.getCenter().subtract(center).horizontalDistance() / radius);
        float bounce = (float) (1.0D + (1.0D - distanceFraction) * 1.15D + random.nextDouble() * 0.45D);
        float driftDistance = (float) (0.85D + distanceFraction * 1.8D + random.nextDouble() * 0.65D);
        float rotationX = randomBetween(random, -120.0F, 120.0F);
        float rotationY = randomBetween(random, -220.0F, 220.0F);
        float rotationZ = randomBetween(random, -120.0F, 120.0F);
        int blockLifetime = Math.max(8, lifetime + random.nextInt(Math.max(1, lifetime / 2)));

        MirrorBossFallingBlockEntity entity = new MirrorBossFallingBlockEntity(
                level,
                state,
                ground.getX() + 0.5D,
                ground.getY() + 0.5D,
                ground.getZ() + 0.5D,
                blockLifetime,
                bounce,
                rotationX,
                rotationY,
                rotationZ,
                (float) (radial.x * driftDistance),
                (float) (radial.z * driftDistance)
        );
        level.addFreshEntity(entity);
        return true;
    }

    private static BlockPos findGroundBlock(ServerLevel level, double x, double y, double z) {
        BlockPos start = BlockPos.containing(x, y, z);
        for (int offset = GROUND_SEARCH_UP; offset >= -GROUND_SEARCH_DOWN; offset--) {
            BlockPos pos = new BlockPos(start.getX(), start.getY() + offset - 1, start.getZ());
            if (isValidVisualBlock(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isValidVisualBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
            return false;
        }
        if (state.getRenderShape() != RenderShape.MODEL) {
            return false;
        }
        return !level.getBlockState(pos.above()).blocksMotion();
    }

    private static double randomBetween(RandomSource random, double min, double max) {
        return min + random.nextDouble() * (max - min);
    }

    private static float randomBetween(RandomSource random, float min, float max) {
        return min + random.nextFloat() * (max - min);
    }
}
