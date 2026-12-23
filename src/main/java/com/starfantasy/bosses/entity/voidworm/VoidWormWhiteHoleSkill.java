package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static com.starfantasy.bosses.entity.voidworm.VoidWormEntity.Phase.*;

public final class VoidWormWhiteHoleSkill {
    public static final float SOUND_VOLUME=10F, RIPPLE_SOUND_VOLUME=15F, BLAST_SOUND_VOLUME=15F;
    public static final double ANCHOR_OFFSET=20, ANCHOR_HEIGHT=40, ORBIT_RADIUS=25, HOLE_RADIUS=15, SPEED_MULTIPLIER=4;
    public static final int GROW_TICKS=30, WAIT_TICKS=30, FIRE_TICKS=120, PAUSE_TICKS=50, RECALL_TICKS=80,
            CLOSE_TICKS=20, EXIT_TICKS=40, FIRE_START=GROW_TICKS+WAIT_TICKS,
            RECALL_START=FIRE_START+FIRE_TICKS+PAUSE_TICKS,
            CLOSE_START=RECALL_START+RECALL_TICKS, END_TICKS=CLOSE_START+CLOSE_TICKS,
            RIPPLE_START=FIRE_START+FIRE_TICKS+30, RIPPLE_TICKS=30,
            SHOT_INTERVAL=4, ANGLE_STEP=12, SHOTS_PER_ROUND=16, SHOT_LIFETIME_TICKS=300;
    public static double speed(){return VoidWormTuning.SPEED*SPEED_MULTIPLIER;}
    private final VoidWormEntity head;
    private final Vec3 anchor;
    private VoidWormFlightRoute route, orbit;
    private double travelled;
    private Vec3 exitDirection;
    private VoidWormWhiteHoleEntity cast;

    public VoidWormWhiteHoleSkill(VoidWormEntity head,ServerPlayer target) {
        this.head=head;
        Vec3 toward=VoidWormRoaming.horizontal(head.position().subtract(target.position()),target.getYRot());
        anchor=VoidWormPlacement.ground((ServerLevel)head.level(),target.position().add(toward.scale(ANCHOR_OFFSET))).add(0,ANCHOR_HEIGHT,0);
    }
    public Vec3 anchor(){return anchor;}
    public VoidWormWhiteHoleEntity cast(){return cast;}
    private void prepareRoute() {
        Vec3 radial=VoidWormRoaming.horizontal(head.position().subtract(anchor),head.getYRot());
        orbit=orbitRoute(anchor,radial,head.flightDirection());
        Vec3 end=orbit.at(0), tangent=orbit.forward(0);
        double handle=Math.min(40,Math.max(8,head.position().distanceTo(end)*.4));
        route=new VoidWormFlightRoute(head.position()).curve(head.position().add(head.flightDirection().scale(handle)),end.subtract(tangent.scale(handle)),end);
    }
    public static VoidWormFlightRoute orbitRoute(Vec3 center,Vec3 radial,Vec3 heading) {
        Vec3 flat=VoidWormRoaming.horizontal(radial,0);
        Vec3 side=new Vec3(-flat.z,0,flat.x);
        double sign=heading.dot(side)<0?-1:1;
        Vec3 tilted=side.scale(sign*Math.cos(Math.toRadians(70))).add(0,Math.sin(Math.toRadians(70)),0);
        var route=new VoidWormFlightRoute(center.add(flat.scale(ORBIT_RADIUS)));
        for(int i=1;route.length()<(END_TICKS+2)*speed();i++) {
            double angle=i*.01;
            Vec3 offset=flat.scale(Math.cos(angle)).add(tilted.scale(Math.sin(angle))).yRot((float)(sign*angle*.28));
            route.add(center.add(offset.scale(ORBIT_RADIUS)));
        }
        return route;
    }
    private boolean fly(double speed) {
        double previous=travelled;travelled=Math.min(route.length(),travelled+speed);
        head.followWebRoute(route,previous,travelled);
        return travelled>=route.length()-1e-6;
    }
    public void tick(ServerPlayer target,int age) {
        switch(head.phase()) {
            case WHITE_HOLE_ENTRY -> {
                if(route==null)prepareRoute();
                if(fly(speed())) {
                    route=orbit;travelled=0;
                    cast=new VoidWormWhiteHoleEntity((ServerLevel)head.level(),head,anchor);
                    if(!head.level().addFreshEntity(cast)){cast=null;head.webPhase(CHASE);return;}
                    VoidWormSounds.playAt(cast,com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_SUMMON.get(),SOUND_VOLUME);
                    head.whiteHoleCoreClock(head.level().getGameTime());
                    head.webPhase(WHITE_HOLE_ORBIT);
                }
            }
            case WHITE_HOLE_ORBIT -> {
                fly(speed());
                if(cast==null||cast.isRemoved()||cast.age(0)>=CLOSE_START) {
                    head.webPhase(WHITE_HOLE_CLOSE);
                }
            }
            case WHITE_HOLE_CLOSE -> {
                double speed=speed()+(VoidWormTuning.SPEED-speed())*(age+1.0)/CLOSE_TICKS;
                fly(speed);
                if(age+1>=CLOSE_TICKS){
                    if(cast!=null)cast.finish();cast=null;
                    exitDirection=VoidWormRoaming.horizontal(target.position().subtract(head.position().add(head.getDeltaMovement())),head.getYRot());
                    head.webPhase(WHITE_HOLE_EXIT);
                }
            }
            case WHITE_HOLE_EXIT -> {
                head.webMove(exitDirection,VoidWormTuning.SPEED);
                if(age+1>=EXIT_TICKS)head.webPhase(CHASE);
            }
            default -> {}
        }
    }
    public void cancel(){if(cast!=null)cast.discard();cast=null;}
}
