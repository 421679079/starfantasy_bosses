package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.world.phys.Vec3;

public final class VoidWormWhiteHoleTrajectory {
    public static final int CRUISE_TICKS=30, BRAKE_TICKS=20;
    public static final double INITIAL_SPEED=3, ABSORB_RADIUS=5;
    public static final int RETURN_TICKS=VoidWormWhiteHoleSkill.RECALL_TICKS+VoidWormWhiteHoleSkill.CLOSE_TICKS-1;
    public static final double RETURN_ACCELERATION=2*(maximumTravelDistance()-ABSORB_RADIUS)
            / (RETURN_TICKS*RETURN_TICKS);
    private final Vec3 center, direction;
    private final int recallAge;
    private final double recallDistance;
    public VoidWormWhiteHoleTrajectory(Vec3 center,Vec3 direction,int recallAge){
        this.center=center;this.direction=direction.normalize();this.recallAge=recallAge;
        recallDistance=maximumTravelDistance();
    }
    public static double maximumTravelDistance(){
        return 1+INITIAL_SPEED*CRUISE_TICKS+brakingDistance(BRAKE_TICKS);
    }
    private static double brakingDistance(int ticks){
        return INITIAL_SPEED*(ticks-ticks*(ticks+1.0)/(2*BRAKE_TICKS));
    }
    private double atTick(int tick){
        if(tick<=CRUISE_TICKS)return 1+INITIAL_SPEED*tick;
        if(tick<=CRUISE_TICKS+BRAKE_TICKS)return 1+INITIAL_SPEED*CRUISE_TICKS+brakingDistance(tick-CRUISE_TICKS);
        if(tick<=recallAge)return recallDistance;
        double elapsed=tick-recallAge;
        return recallDistance-.5*RETURN_ACCELERATION*elapsed*elapsed;
    }
    public double radialDistance(double age){
        age=Math.max(0,age);
        int tick=(int)Math.floor(age);double part=age-tick;
        double from=atTick(tick);
        return from+(atTick(tick+1)-from)*part;
    }
    public boolean absorbed(double age){return age>=recallAge&&radialDistance(age)<=ABSORB_RADIUS+1e-7;}
    public Vec3 position(double age){return center.add(direction.scale(Math.max(0,radialDistance(age))));}
}
