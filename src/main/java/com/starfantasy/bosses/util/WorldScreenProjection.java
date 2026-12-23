package com.starfantasy.bosses.util;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class WorldScreenProjection {
    public record Point(float x,float y){}
    public static Point project(Vec3 world,Vec3 camera,Matrix4f view,Matrix4f projection){
        Vec3 relative=world.subtract(camera);
        Vector4f clip=new Vector4f((float)relative.x,(float)relative.y,(float)relative.z,1).mul(view).mul(projection);
        if(!clip.isFinite()||clip.w<=1e-5F)return null;
        return new Point(.5F+.5F*clip.x/clip.w,.5F+.5F*clip.y/clip.w);
    }
    private WorldScreenProjection(){}
}
