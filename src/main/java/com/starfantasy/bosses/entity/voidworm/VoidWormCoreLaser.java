package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class VoidWormCoreLaser {
    public static final int LAUNCH_TICKS = 20, ACCEL_TICKS = 160;
    public static final int END_TICKS = 300, FADE_TICKS = 10, RECOVER_TICKS = 60;
    public static final int BURST_LOOP_INTERVAL = 30;
    public static final int RECOVER_ACCEL_TICKS = 60;
    public static final double ORBIT_RADIUS = 20, IMPACT_RADIUS = 30, DAMAGE_RADIUS = 4, FIELD_RADIUS = 40;
    public static final int FIELD_FORM_TICKS = 120;
    public static final double ARENA_OFFSET = 20, BEAM_END_LIFT = 1.0;
    public static final double MOVEMENT_SPEED_MULTIPLIER = 2;
    public static double movementSpeedCap() { return VoidWormTuning.SPEED * MOVEMENT_SPEED_MULTIPLIER; }
    public static final int EXPAND_TICKS = 200;
    public static final int INNER_INTERVAL = 30, INNER_WARNING_TICKS = 30, MAX_EXTRA_TARGETS = 10;
    public static int innerInterval(int phase){return INNER_INTERVAL;}
    public static int innerWarningTicks(int phase){return INNER_WARNING_TICKS;}
    public static final double MAX_EXPANSION = 20, SATELLITE_ANGLE = Math.PI / 6, BEAM_RADIUS = 1.65;
    public static final float DAMAGE = 50, SATELLITE_SCALE = 0.5F;
    public static boolean firing(float age) { return age >= LAUNCH_TICKS && age < END_TICKS; }
    public static float fade(float age) { return Mth.clamp((END_TICKS + FADE_TICKS - age) / FADE_TICKS, 0, 1); }
    public static float charge(float age) { return age < 0 || age >= END_TICKS ? 0 : 1; }
    public static float armorExpansion(float age) {
        return age < 0 ? 0 : Mth.clamp(age / 10, 0, 1) * fade(age);
    }
    public static float heart(float age, float normalAge) {
        return charge(age) == 0 ? VoidWormCoreLayout.innerRadiusRatio(normalAge)
                : 0.7F + 0.2F * (float)Math.sin(age * Math.PI / 5);
    }
    public static double angularSpeed(float age) {
        return Math.toRadians(18) * Mth.clamp((age - LAUNCH_TICKS) / ACCEL_TICKS, 0, 1);
    }
    public static double rotation(float age) {
        double t = Math.max(0, Math.min(age, END_TICKS) - LAUNCH_TICKS);
        double ramp = Math.min(t, ACCEL_TICKS);
        return Math.toRadians(18) * (ramp * ramp / (2 * ACCEL_TICKS) + Math.max(0, t - ACCEL_TICKS));
    }
    public static Vec3 offset(int index, float age, float initialAngle) {
        return radialOffset(index, age, initialAngle + (float)SATELLITE_ANGLE, satelliteRadius(age));
    }
    public static Vec3 impactOffset(int index, float age, float initialAngle) {
        return radialOffset(index, age, initialAngle, impactRadius(age));
    }
    public static double expansion(float age) { return MAX_EXPANSION * Mth.clamp((age - LAUNCH_TICKS) / EXPAND_TICKS, 0, 1); }
    public static double satelliteRadius(float age) { return (ORBIT_RADIUS + expansion(age)) * Mth.clamp(age / LAUNCH_TICKS, 0, 1); }
    public static double impactRadius(float age) { return IMPACT_RADIUS + expansion(age); }
    private static Vec3 radialOffset(int index, float age, float initialAngle, double distance) {
        double angle = initialAngle + index * Math.PI / 2 + rotation(age);
        return new Vec3(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
    }
    public static boolean hits(Vec3 center, Vec3 target) {
        return center.distanceToSqr(target) <= DAMAGE_RADIUS * DAMAGE_RADIUS;
    }
    public static double beamLength(Vec3 satellite, Vec3 impact) {
        Vec3 delta = impact.subtract(satellite);
        double length = delta.length();
        return Math.max(0, length - BEAM_END_LIFT / Math.max(.1, Math.abs(delta.y) / Math.max(length, 1e-6)));
    }
    public static float fieldAlpha(float age) { return Mth.clamp(age / FIELD_FORM_TICKS, 0, 1) * fade(age); }
    public static boolean fieldActive(float age) { return age >= FIELD_FORM_TICKS && age < END_TICKS + FADE_TICKS; }
    private VoidWormCoreLaser() {}
}
