package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static com.starfantasy.bosses.entity.voidworm.VoidWormEntity.Phase.*;

public final class VoidWormWebSkill {
    public static final double RADIUS=30, ORBIT_RISE=3, SPEED_MULTIPLIER=4;
    public static final int HOLD_TICKS=20, OPEN_TICKS=24, CLOSE_TICKS=20, RECOVER_TICKS=40, ROUNDS=3;
    public static double speed(){return VoidWormTuning.SPEED*SPEED_MULTIPLIER;}
    public static double orbitDistance(){return Math.max(Math.PI*2*RADIUS,VoidWormTuning.TAIL_DISTANCE+2*VoidWormTuning.TAIL_CLEARANCE);}
    public static double orbitAngle(){return orbitDistance()/RADIUS;}
    public static int riseTicks(){return 20;}
    public static int brakeTicks(){return 20;}
    public static double riseSpeed(int age){return speed()+(VoidWormTuning.SPEED-speed())*(age+1.0)/riseTicks();}
    private final VoidWormEntity head;
    private final Vec3 anchor;
    private final int combatPhase;
    private final int warningTicks;
    private final double angle, sign;
    private VoidWormFlightRoute route;
    private double travelled;
    private int rounds;
    private Vec3 exitDirection;
    private VoidWormWebEntity cast;
    private VoidWormWebBoundaryEntity boundary;

    public VoidWormWebSkill(VoidWormEntity head,ServerPlayer target) {
        this.head=head;
        combatPhase=head.combatPhase();
        warningTicks=com.starfantasy.bosses.config.VoidWormConfig.laserWebWarningTicks();
        anchor=VoidWormPlacement.ground((ServerLevel)head.level(),target.position());
        Vec3 radial=head.position().subtract(anchor).multiply(1,0,1);
        if(radial.lengthSqr()<1e-8)radial=new Vec3(1,0,0);
        radial=radial.normalize();angle=Math.atan2(radial.z,radial.x);
        Vec3 tangent=new Vec3(-radial.z,0,radial.x);
        sign=head.flightDirection().dot(tangent)<0?-1:1;tangent=tangent.scale(sign);
        Vec3 end=point(0);double handle=Math.min(48,Math.max(16,head.position().distanceTo(end)*.4));
        route=new VoidWormFlightRoute(head.position()).curve(head.position().add(head.flightDirection().scale(handle)),end.subtract(tangent.scale(handle)),end);
    }
    public Vec3 anchor(){return anchor;}
    public VoidWormWebEntity cast(){return cast;}
    public VoidWormWebBoundaryEntity boundary(){return boundary;}
    void syncBoundary() {
        if(head.holdsWebArena()) {
            if(boundary==null || boundary.isRemoved())boundary=VoidWormWebBoundaryEntity.spawn(head,anchor);
        } else {
            if(boundary!=null)boundary.discard();
            boundary=null;
        }
    }
    private Vec3 point(double progress) {
        double a=angle+sign*progress;
        return anchor.add(Math.cos(a)*RADIUS,VoidWormRoaming.centerAboveGround()+ORBIT_RISE*progress/orbitAngle(),Math.sin(a)*RADIUS);
    }
    private boolean flyRoute() {
        double previous=travelled;travelled=Math.min(route.length(),travelled+speed());
        head.followWebRoute(route,previous,travelled);
        return travelled>=route.length()-1e-6;
    }
    private void facePoint(Vec3 point,double speed,double turn) {
        Vec3 aim=point.subtract(head.position());
        head.webMove(VoidWormPath.turnTowards(head.flightDirection(),aim,turn),speed);
    }
    public void tick(ServerPlayer target,int age) {
        switch(head.phase()) {
            case WEB_ENTRY -> {
                if(flyRoute()) {
                    route=new VoidWormFlightRoute(point(0));
                    int samples=(int)Math.ceil(orbitAngle()/(Math.PI*2)*720);
                    for(int i=1;i<=samples;i++)route.add(point(orbitAngle()*i/samples));
                    travelled=0;head.webPhase(WEB_ORBIT);
                }
            }
            case WEB_ORBIT -> {if(flyRoute())head.webPhase(WEB_RISE);}
            case WEB_RISE -> {
                double progress=(age+1.0)/riseTicks(),pitch=Math.PI*.5*Math.pow(progress,1.5),v=riseSpeed(age);
                double azimuth=Math.atan2(head.getZ()-anchor.z,head.getX()-anchor.x)+sign*v*Math.cos(pitch)/RADIUS;
                Vec3 next=new Vec3(anchor.x+Math.cos(azimuth)*RADIUS,head.getY()+v*Math.sin(pitch),anchor.z+Math.sin(azimuth)*RADIUS);
                var segment=new VoidWormFlightRoute(head.position()).add(next);
                head.followWebRoute(segment,0,segment.length());
                if(age+1>=riseTicks())head.webPhase(WEB_BRAKE);
            }
            case WEB_BRAKE -> {
                facePoint(target.getEyePosition(),VoidWormTuning.SPEED*(1-(age+1.0)/brakeTicks()),VoidWormTuning.COMMIT_TURN_DEGREES);
                if(age+1>=brakeTicks())head.webPhase(WEB_HOLD);
            }
            case WEB_HOLD -> {
                facePoint(target.getEyePosition(),0,45);
                if(age+1>=HOLD_TICKS)head.webPhase(WEB_OPEN);
            }
            case WEB_OPEN -> {
                facePoint(target.getEyePosition(),0,45);
                if(age+1>=OPEN_TICKS) {
                    cast=new VoidWormWebEntity((ServerLevel)head.level(),head,target,anchor,combatPhase,warningTicks);
                    if(!head.level().addFreshEntity(cast)){cast=null;exitDirection=VoidWormRoaming.horizontal(head.flightDirection(),head.getYRot());head.webPhase(WEB_RECOVER);return;}
                    head.webPhase(WEB_CAST);
                }
            }
            case WEB_CAST -> {
                facePoint(combatPhase==1||cast==null?target.getEyePosition():cast.trackingPoint(),0,45);
                if(cast==null||cast.isRemoved()||cast.age(0)>=cast.closeTick()){
                    rounds=ROUNDS;head.webPhase(WEB_CLOSE);
                }
            }
            case WEB_CLOSE -> {
                head.webMove(head.flightDirection(),0);
                if(age+1>=CLOSE_TICKS) {
                    if(rounds<ROUNDS)head.webPhase(WEB_OPEN);
                    else {
                        if(cast!=null)cast.discard();cast=null;
                        exitDirection=VoidWormRoaming.horizontal(head.flightDirection(),head.getYRot());head.webPhase(WEB_RECOVER);
                    }
                }
            }
            case WEB_RECOVER -> {
                head.webMove(exitDirection,VoidWormTuning.SPEED*(age+1.0)/RECOVER_TICKS);
                if(age+1>=RECOVER_TICKS)head.webPhase(CHASE);
            }
            default -> {}
        }
    }
    public void cancel(){
        if(cast!=null)cast.discard();cast=null;
        if(boundary!=null)boundary.discard();boundary=null;
    }
}
