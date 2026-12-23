package com.starfantasy.bosses.entity.voidworm;

public final class VoidWormCoreLayout {
    public static final int CENTER = 10;
    public static final int NODE_COUNT = 3;
    public static final int FIRST = CENTER - NODE_COUNT / 2;
    public static final int LAST = CENTER + NODE_COUNT / 2;
    public static final double RADIUS = VoidWormTuning.CORE_RADIUS;
    public static final double CENTER_DISTANCE = VoidWormTuning.FIRST_BODY + (CENTER - 1) * VoidWormTuning.SPACING;
    public static final double VISUAL_RADIUS = RADIUS * 1.5;
    public static final float INNER_ALPHA = 0.5F;
    public static final float INNER_RADIUS_RATIO = 0.70F;
    public static final float INNER_PULSE_AMPLITUDE = 0.04F;
    public static final int INNER_PULSE_TICKS = 20;
    public static final int ARMOR_BANDS = 3;
    public static final int SHARDS_PER_BAND = 6;

    public static float innerRadiusRatio(float age) {
        return INNER_RADIUS_RATIO + INNER_PULSE_AMPLITUDE * (float)Math.sin(age * Math.PI * 2 / INNER_PULSE_TICKS);
    }

    public static float armorRotationDegrees(int band, float age) {
        float rate = switch (band) {
            case 0, 2 -> 4.5F;
            case 1 -> -4.5F;
            default -> throw new IllegalArgumentException("Unknown armor band: " + band);
        };
        return band * 47 + age * rate;
    }

    public static boolean replaces(int bodyIndex) { return bodyIndex >= FIRST && bodyIndex <= LAST; }

    public static float emergenceScale(double travelled) {
        return envelope(travelled - CENTER_DISTANCE);
    }

    public static float retreatScale(double travelledPastPortal, float scaleAtRetreat) {
        return Math.min(scaleAtRetreat, envelope(CENTER_DISTANCE - travelledPastPortal));
    }

    private static float envelope(double centerDistanceOutside) {
        double t = Math.max(0, Math.min(1, (centerDistanceOutside + RADIUS) / (2 * RADIUS)));
        return (float)(t * t);
    }

    private VoidWormCoreLayout() {}
}
