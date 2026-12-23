package com.starfantasy.bosses.entity.ruingrader;

import com.starfantasy.library.vfx.GroundSurfaceLocator;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.starfantasy.bosses.entity.ruingrader.GraderPose.*;
import static com.starfantasy.bosses.entity.ruingrader.GraderMove.ease;

record GraderMotion(Vec3 from, Vec3 to, Vec3 point, float yaw, float endYaw,
                    int lock, int depart, int arrive, int tick, int radius, int index) {
    private static final int[] PUNCH = {28,49,69,96};
    private static final int[] START = {0,34,55,75};
    private static final int[] LAND = {25,47,67,94};
    static final int FIRST_KICK_LOCK = 53, SECOND_KICK_LOCK = 140;
    static final int KICK_WARNING = 18;
    private static final int KICK_TRAVEL = 6;

    static Vec3 ground(RuinGraderEntity boss, Vec3 p) {
        Vec3 floor = GroundSurfaceLocator.find(boss.level(),boss,p.x,p.z,p.y-4,p.y+1);
        return floor == null ? p : floor;
    }

    static double clearance(RuinGraderEntity boss, Vec3 direction, double length) {
        Vec3 p=boss.position(), end=p.add(direction.scale(length));
        double half=boss.getBbWidth()*.5, height=boss.getBbHeight(), limit=length;
        AABB sweep=boss.getBoundingBox().expandTowards(direction.scale(length)).deflate(.0001);
        if (!boss.level().getWorldBorder().isWithinBounds(sweep)) return 0;
        for (var shape : boss.level().getBlockCollisions(boss,sweep)) {
            for (AABB b : shape.toAabbs()) {
                if (b.maxY <= p.y+.001 || b.minY >= p.y+height-.001) continue;
                AABB expanded = new AABB(b.minX-half+.0001,p.y-1,b.minZ-half+.0001,
                        b.maxX+half-.0001,p.y+1,b.maxZ+half-.0001);
                if (expanded.contains(p)) return 0;
                var hit = expanded.clip(p,end);
                if (hit.isPresent()) limit=Math.min(limit,Math.max(0,p.distanceTo(hit.get())-.025));
            }
        }
        return limit;
    }

    static Vec3 forward(float yaw) { return Vec3.directionFromRotation(0,yaw); }
    static Vec3 toward(Vec3 from, Vec3 target, float fallback) {
        Vec3 d=flat(target.subtract(from));
        return d.lengthSqr()<1e-8 ? forward(fallback) : d.normalize();
    }
    static GraderMotion punch(RuinGraderEntity boss, Vec3 target, int i, float yaw) {
        int t=PUNCH[i],lock=i==0 ? 0 : PUNCH[i-1];
        Vec3 from=boss.position(), dir=toward(from,target,yaw);
        Vec3 local=strike(GraderMove.ARM,i,t);
        double reach=local.length();
        double step=i==0 ? 0 : Mth.clamp(flat(target.subtract(from)).length()-reach,0,4);
        if (step>0 && clearance(boss,dir,step+reach)<step+reach) step=0;
        Vec3 to=from.add(dir.scale(step));
        float heading=GraderPose.yaw(dir)-GraderPose.yaw(world(local,0));
        Vec3 point=ground(boss,to.add(world(local,heading)));
        return new GraderMotion(from,to,point,yaw,heading,lock,START[i],LAND[i],t,i==3?9:6,i);
    }
    static GraderMotion kick(RuinGraderEntity boss,Vec3 target,int i,float yaw) {
        int lock=i==0 ? FIRST_KICK_LOCK : SECOND_KICK_LOCK;
        int impact=lock+KICK_WARNING;
        Vec3 from=boss.position(),dir=toward(from,target,yaw);
        double desired=Mth.clamp(flat(target.subtract(from)).length(),7,40);
        double travel=Math.max(0,clearance(boss,dir,desired+2.62)-2.62);
        Vec3 to=from.add(dir.scale(travel));
        float heading=GraderPose.yaw(dir);
        Vec3 point=ground(boss,to.add(world(sole(true,i),heading)));
        return new GraderMotion(from,to,point,heading,heading,lock,impact-KICK_TRAVEL,impact,impact,6,i);
    }
    static GraderMotion standing(RuinGraderEntity boss,GraderMove move,int i,float yaw) {
        int t=i==0?27:70;
        Vec3 p=boss.position(), point=ground(boss,p.add(world(strike(move,i,t),yaw)));
        return new GraderMotion(p,p,point,yaw,yaw,i==0?12:27,t,t,t,move==GraderMove.SWIPE?4:i==0?6:9,i);
    }

    float advance(RuinGraderEntity boss,int now,boolean linear) {
        if (now>depart && now<=arrive && !from.equals(to)) {
            double f=(now-depart)/(double)(arrive-depart);
            Vec3 step=flat(from.lerp(to,linear?f:ease(f)).subtract(boss.position()));
            if (step.lengthSqr()>1e-8 && clearance(boss,step.normalize(),step.length())>=step.length()-.001) {
                boss.move(MoverType.SELF,step);
                boss.hasImpulse=true;
            }
        }
        return linear ? endYaw : Mth.rotLerp((float)ease((now-lock-2.0)/(arrive-lock-2)),yaw,endYaw);
    }
}
