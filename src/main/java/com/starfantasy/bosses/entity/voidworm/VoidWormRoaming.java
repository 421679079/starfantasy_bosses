package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class VoidWormRoaming {
    public enum Leg { ALIGN, PASS, ORBIT, DONE }
    private Leg leg=Leg.ALIGN;
    private VoidWormFlightRoute route;
    private double travelled;
    private Vec3 center, passDirection;
    private int passes;
    public Leg leg(){return leg;}
    public int passes(){return passes;}
    public boolean finished(){return leg==Leg.DONE;}
    public double progress(){return travelled;}
    public VoidWormFlightRoute route(){return route;}

    public void plan(Vec3 position,Vec3 heading,Vec3 focus,RandomSource random) {
        if(route==null)align(position,heading,focus,random);
        else if(travelled>=route.length()-1e-6) {
            switch(leg) {
                case ALIGN -> {
                    center=focus;
                    passDirection=center.subtract(position).horizontalDistanceSqr()<1e-8?horizontal(heading,0):horizontal(center.subtract(position),0);
                    double handle=Math.min(12,position.distanceTo(center)/3);
                    Vec3 entry=center.subtract(passDirection.scale(handle));
                    Vec3 exit=center.add(passDirection.scale(VoidWormTuning.ROAM_PASS_EXIT));
                    route=new VoidWormFlightRoute(position).curve(position.add(heading.scale(handle)),entry,center).add(exit);
                    leg=Leg.PASS;travelled=0;
                }
                case PASS -> {
                    passes++;
                    if(passes>=2){leg=Leg.DONE;return;}
                    orbit(position,heading,focus,random);
                }
                case ORBIT -> align(position,heading,focus,random);
                default -> {}
            }
        }
        else if(leg==Leg.ALIGN && focus.distanceToSqr(center)>24*24)align(position,heading,focus,random);
    }
    private void align(Vec3 start,Vec3 heading,Vec3 focus,RandomSource random) {
        center=focus;
        Vec3 toward=horizontal(focus.subtract(start),0);
        double angle=passes==0?0:(random.nextBoolean()?1:-1)*(.45+random.nextDouble()*.45);
        passDirection=new Vec3(toward.x*Math.cos(angle)-toward.z*Math.sin(angle),0,
                toward.x*Math.sin(angle)+toward.z*Math.cos(angle));
        double lead=Math.min(VoidWormTuning.ROAM_PASS_LEAD,Math.max(0,start.subtract(focus).horizontalDistance()-16));
        Vec3 entry=focus.subtract(passDirection.scale(lead));
        double handle=Math.min(36,Math.max(14,start.distanceTo(entry)*.4));
        route=new VoidWormFlightRoute(start);
        if(heading.dot(toward)<-.3) {
            Vec3 flat=horizontal(heading,0),side=new Vec3(-flat.z,0,flat.x).scale(random.nextBoolean()?1:-1);
            Vec3 bend=start.add(flat.scale(30)).add(side.scale(36));
            Vec3 corner=bend.add(side.scale(32)).subtract(flat.scale(32));
            passDirection=horizontal(focus.subtract(corner),0);
            entry=focus.subtract(passDirection.scale(VoidWormTuning.ROAM_PASS_LEAD));
            route.curve(start.add(heading.scale(24)),bend.subtract(side.scale(20)),bend)
                    .curve(bend.add(side.scale(18)),corner.add(flat.scale(18)),corner)
                    .curve(corner.subtract(flat.scale(16)),entry.subtract(passDirection.scale(16)),entry);
        } else route.curve(start.add(heading.scale(handle)),entry.subtract(passDirection.scale(handle)),entry);
        travelled=0;leg=Leg.ALIGN;
    }
    private void orbit(Vec3 start,Vec3 heading,Vec3 focus,RandomSource random) {
        center=focus;
        double radius=VoidWormTuning.ROAM_SPHERE_RADIUS;
        double angle=Math.atan2(start.z-focus.z,start.x-focus.x),sign=random.nextBoolean()?1:-1;
        angle+=sign*.85;
        double tilt=.45+random.nextDouble()*.25,phase=random.nextDouble()*Math.PI*2;
        double sweep=Math.toRadians(220+random.nextDouble()*40);
        Vec3 entry=sphere(focus,radius,angle,0,tilt,phase);
        Vec3 tangent=sphere(focus,radius,angle+sign*.01,.01,tilt,phase).subtract(entry).normalize();
        route=new VoidWormFlightRoute(start).curve(start.add(heading.scale(22)),entry.subtract(tangent.scale(22)),entry);
        for(int i=1;i<=400;i++) {
            double t=sweep*i/400.0;
            route.add(sphere(focus,radius,angle+sign*t,t,tilt,phase));
        }
        travelled=0;leg=Leg.ORBIT;
    }
    private static Vec3 sphere(Vec3 focus,double radius,double azimuth,double progress,double tilt,double phase) {
        double latitude=tilt*Math.sin(progress*1.15+phase),r=radius+6*Math.sin(progress*.8+phase);
        return focus.add(r*Math.cos(latitude)*Math.cos(azimuth),r*Math.sin(latitude),r*Math.cos(latitude)*Math.sin(azimuth));
    }
    public double advance(double speed){travelled=Math.min(route.length(),travelled+speed);return travelled;}
    public static double playerHeight(ServerLevel level,Player player){return player.getY()-VoidWormPlacement.ground(level,player.position()).y;}
    public static boolean safeGroundPlayer(ServerLevel level,Player player){return playerHeight(level,player)<=VoidWormTuning.ROAM_SAFE_PLAYER_HEIGHT;}
    public static double centerAboveGround(){return VoidWormTuning.ROAM_GROUND_PLAYER_HEIGHT+VoidWormTuning.ROAM_HEAD_CLEARANCE+14.0/16*VoidWormTuning.MODEL_SCALE;}
    public static Vec3 horizontal(Vec3 direction,float fallbackYaw) {
        Vec3 flat=direction.multiply(1,0,1);
        if(flat.lengthSqr()<1e-8){double yaw=Math.toRadians(fallbackYaw);return new Vec3(-Math.sin(yaw),0,Math.cos(yaw));}
        return flat.normalize();
    }
}
