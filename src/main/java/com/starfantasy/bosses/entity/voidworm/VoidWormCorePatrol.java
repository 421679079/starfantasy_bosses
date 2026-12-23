package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.world.phys.Vec3;

public record VoidWormCorePatrol(Vec3 ground, Vec3 forward) {
    public static final double RADIUS=4, LENGTH=10, WIDTH=20, HEIGHT=10, SPEED=.25;
    private static final Vec3 VELOCITY=new Vec3(.27,.18,1).normalize().scale(SPEED);
    public Vec3 position(double ticks) {
        ticks=Math.max(0,ticks);
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        return ground.add(forward.scale(reflect(VELOCITY.x*ticks,LENGTH/2-RADIUS)))
                .add(side.scale(reflect(VELOCITY.z*ticks,WIDTH/2-RADIUS)))
                .add(0,HEIGHT/2+reflect(VELOCITY.y*ticks,HEIGHT/2-RADIUS),0);
    }
    private static double reflect(double distance,double extent) {
        double phase=(distance+extent)%(4*extent);
        return phase<=2*extent?phase-extent:3*extent-phase;
    }
    public boolean contains(Vec3 center) {
        Vec3 delta=center.subtract(ground),side=new Vec3(forward.z,0,-forward.x);
        return Math.abs(delta.dot(forward))<=LENGTH/2-RADIUS+1e-6
                &&Math.abs(delta.dot(side))<=WIDTH/2-RADIUS+1e-6
                &&delta.y>=RADIUS-1e-6&&delta.y<=HEIGHT-RADIUS+1e-6;
    }
}
