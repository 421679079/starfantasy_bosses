package com.starfantasy.mirrorboss.entity.skill;

public final class MirrorBossOrbitalCannonTuning {
    private static final Snapshot CURRENT = new Snapshot(
            30.0D,
            0.0D,
            20,
            240,
            256.0D,
            96.0D,
            0xFC99E5,
            0xFFE66D,
            0x8BFDA7,
            0x9DEBFF,
            80,
            80,
            80,
            1.22D,
            0.32D,
            new double[]{3.0D, 6.0D, 9.0D, 12.0D},
            new double[]{20.0D, 16.0D, 12.0D, 8.0D},
            0.82D,
            60.0D,
            15.0D,
            2.22D,
            0.65D,
            3.0D,
            10,
            20,
            2.0D,
            2.0D,
            3.0D,
            10,
            20.0D,
            0.75D,
            20,
            20,
            20,
            20,
            5,
            60.0D,
            0.9D,
            4,
            128.0D,
            0.045D,
            50,
            6.0D,
            100.0D,
            80,
            1.0D,
            5.0D,
            200,
            18.0D,
            5,
            1.0D,
            4,
            34,
            27.0D,
            0.20D,
            0.72D
    );

    private MirrorBossOrbitalCannonTuning() {
    }

    public static Snapshot current() {
        return CURRENT;
    }

    public record Snapshot(double sourceYOffset,
                           double forwardTiltDegrees,
                           int deployTicks,
                           int chargeTicks,
                           double renderDistance,
                           double renderBoundsRadius,
                           int colorPink,
                           int colorYellow,
                           int colorGreen,
                           int colorBlue,
                           int colorPinkToYellowTicks,
                           int colorYellowToGreenTicks,
                           int colorGreenToBlueTicks,
                           double glowScale,
                           double glowAlpha,
                           double[] circleDistances,
                           double[] circleScales,
                           double circleAlpha,
                           double circleRotationDegreesPerSecond,
                           double beamLength,
                           double beamRadius,
                           double beamAlpha,
                           double beamGlowRadiusMultiplier,
                           int releaseTicks,
                           int releaseHoldTicks,
                           double releaseCoreScaleMultiplier,
                           double releaseCircleScaleMultiplier,
                           double releaseBeamRadiusMultiplier,
                           int releaseRingGrowthTicks,
                           double releaseRingSize,
                           double releaseRingAlpha,
                           int beamFadeTicks,
                           int circleFadeTicks,
                           int explosionGrowthTicks,
                           int explosionFadeDelayTicks,
                           int explosionFadeTicks,
                           double explosionSize,
                           double explosionAlpha,
                           int explosionRingCount,
                           double effectRange,
                           double chromaticStrength,
                           int chromaticTicks,
                           double shakeAmplitude,
                           double shakeFrequency,
                           int shakeTicks,
                           double coreStartScale,
                           double coreEndScale,
                           int coreGrowthTicks,
                           double coreRotationDegreesPerTick,
                           int coreCubeLayers,
                           double coreCubeAlpha,
                           int trailParticlesPerTick,
                           int trailLifetimeTicks,
                           double trailSpawnRadius,
                           double trailWidth,
                           double trailAlpha) {
        public int fireStartTick() {
            return deployTicks + chargeTicks;
        }

        public int explosionStartTick() {
            return fireStartTick() + releaseTicks + releaseHoldTicks;
        }

        public int totalLifetimeTicks() {
            return explosionStartTick() + explosionFadeDelayTicks + explosionFadeTicks + 5;
        }
    }

    public static int animatedColor(float age) {
        Snapshot tuning = current();
        float colorAge = Math.max(0.0F, age - tuning.deployTicks());
        int pinkToYellow = Math.max(1, tuning.colorPinkToYellowTicks());
        int yellowToGreen = Math.max(1, tuning.colorYellowToGreenTicks());
        if (colorAge < pinkToYellow) {
            return lerpRgb(tuning.colorPink(), tuning.colorYellow(), smoothProgress(colorAge, pinkToYellow));
        }
        colorAge -= pinkToYellow;
        if (colorAge < yellowToGreen) {
            return lerpRgb(tuning.colorYellow(), tuning.colorGreen(), smoothProgress(colorAge, yellowToGreen));
        }
        colorAge -= yellowToGreen;
        return lerpRgb(tuning.colorGreen(), tuning.colorBlue(),
                smoothProgress(colorAge, Math.max(1, tuning.colorGreenToBlueTicks())));
    }

    private static int lerpRgb(int from, int to, float progress) {
        int r = Math.round(lerp((from >> 16) & 0xFF, (to >> 16) & 0xFF, progress));
        int g = Math.round(lerp((from >> 8) & 0xFF, (to >> 8) & 0xFF, progress));
        int b = Math.round(lerp(from & 0xFF, to & 0xFF, progress));
        return (r << 16) | (g << 8) | b;
    }

    private static float lerp(float from, float to, float progress) {
        return from + (to - from) * progress;
    }

    private static float smoothProgress(float value, int durationTicks) {
        float clamped = Math.max(0.0F, Math.min(1.0F, value / Math.max(1.0F, durationTicks)));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }
}
