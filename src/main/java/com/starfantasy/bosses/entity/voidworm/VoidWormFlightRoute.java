package com.starfantasy.bosses.entity.voidworm;

import java.util.ArrayList;
import net.minecraft.world.phys.Vec3;

public final class VoidWormFlightRoute {
    private final ArrayList<Vec3> points = new ArrayList<>();
    private final ArrayList<Double> distances = new ArrayList<>();
    public VoidWormFlightRoute(Vec3 start) { add(start); }
    public VoidWormFlightRoute add(Vec3 point) {
        if (!points.isEmpty() && point.distanceToSqr(points.get(points.size()-1)) < 1e-12) return this;
        distances.add(points.isEmpty()?0:length()+point.distanceTo(points.get(points.size()-1)));
        points.add(point);return this;
    }
    public VoidWormFlightRoute curve(Vec3 controlA,Vec3 controlB,Vec3 end) {
        Vec3 start=at(length());
        int samples=Math.max(32,(int)Math.ceil((start.distanceTo(controlA)+controlA.distanceTo(controlB)+controlB.distanceTo(end))*2));
        for(int i=1;i<=samples;i++) {
            double t=i/(double)samples,u=1-t;
            add(start.scale(u*u*u).add(controlA.scale(3*u*u*t)).add(controlB.scale(3*u*t*t)).add(end.scale(t*t*t)));
        }
        return this;
    }
    public double length(){return distances.get(distances.size()-1);}
    public Vec3 at(double distance) {
        if(distance<=0)return points.get(0);
        if(distance>=length())return points.get(points.size()-1);
        int lo=1,hi=points.size()-1;
        while(lo<hi){int mid=(lo+hi)>>>1;if(distances.get(mid)<distance)lo=mid+1;else hi=mid;}
        double before=distances.get(lo-1);
        return points.get(lo-1).lerp(points.get(lo),(distance-before)/(distances.get(lo)-before));
    }
    public Vec3 forward(double distance){return at(Math.min(length(),distance+.2)).subtract(at(Math.max(0,distance-.2))).normalize();}
}
