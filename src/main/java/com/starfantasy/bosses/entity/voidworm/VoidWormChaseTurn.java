package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class VoidWormChaseTurn {
    public static Vec3 turnHorizontal(Vec3 current,Vec3 desired,double rate,RandomSource random) {
        Vec3 forward=VoidWormRoaming.horizontal(current,0);
        if(desired.horizontalDistanceSqr()<1e-8)return forward;
        double yaw=Math.atan2(forward.z,forward.x);
        double delta=Mth.wrapDegrees(Math.toDegrees(Math.atan2(desired.z,desired.x)-yaw));
        if(Math.abs(delta)>=VoidWormTuning.CHASE_REVERSAL_THRESHOLD_DEGREES) {
            rate=VoidWormTuning.CHASE_REVERSAL_MIN_DEGREES+random.nextDouble()
                    *(VoidWormTuning.CHASE_REVERSAL_MAX_DEGREES-VoidWormTuning.CHASE_REVERSAL_MIN_DEGREES);
            delta=random.nextBoolean()?rate:-rate;
        }
        double next=yaw+Math.toRadians(Mth.clamp(delta,-rate,rate));
        return new Vec3(Math.cos(next),0,Math.sin(next));
    }
    public static Vec3 turn(Vec3 current, Vec3 desired, RandomSource random) {
        if (current.lengthSqr() < 1.0E-8 || desired.lengthSqr() < 1.0E-8) {
            return VoidWormPath.turnTowards(current, desired, VoidWormTuning.TURN_DEGREES);
        }
        Vec3 forward = current.normalize();
        double alignment = forward.dot(desired.normalize());
        if (alignment > Math.cos(Math.toRadians(VoidWormTuning.CHASE_REVERSAL_THRESHOLD_DEGREES))) {
            return VoidWormPath.turnTowards(current, desired, VoidWormTuning.TURN_DEGREES);
        }

        Vec3 reference = Math.abs(forward.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 side = forward.cross(reference).normalize();
        Vec3 up = side.cross(forward).normalize();
        double azimuth = random.nextDouble() * Math.PI * 2;
        Vec3 tangent = side.scale(Math.cos(azimuth)).add(up.scale(Math.sin(azimuth)));
        double angle = Math.toRadians(VoidWormTuning.CHASE_REVERSAL_MIN_DEGREES
                + random.nextDouble() * (VoidWormTuning.CHASE_REVERSAL_MAX_DEGREES
                - VoidWormTuning.CHASE_REVERSAL_MIN_DEGREES));
        return forward.scale(Math.cos(angle)).add(tangent.scale(Math.sin(angle))).normalize();
    }

    private VoidWormChaseTurn() {}
}
