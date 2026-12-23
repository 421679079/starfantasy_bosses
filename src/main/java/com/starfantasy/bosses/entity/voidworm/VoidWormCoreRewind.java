package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class VoidWormCoreRewind {
    public static final int WAIT_TICKS=40, OPEN_TICKS=24, REWIND_TICKS=60, RETURN_TICKS=20;
    public static final int REWIND_START=WAIT_TICKS+OPEN_TICKS, REWIND_END=REWIND_START+REWIND_TICKS;
    public static final int RETURN_START=REWIND_END+1, END=RETURN_START+RETURN_TICKS;
    public static final int PARTICLES=384, EXPAND_TICKS=10;
    public static final float EXPLOSION_RADIUS=20;
    public static float explosionScale(float age){return Mth.lerp(Mth.clamp(age/EXPAND_TICKS,0,1),1,EXPLOSION_RADIUS/(float)VoidWormCorePatrol.RADIUS);}
    public static float explosionAlpha(float age){return 1-Mth.clamp(age/EXPAND_TICKS,0,1);}
    public static Vec3 particleOffset(int index,float age) {
        double y=1-2*(index+.5)/PARTICLES,a=index*Math.PI*(3-Math.sqrt(5)),r=Math.sqrt(1-y*y);
        double t=Mth.clamp(age/REWIND_TICKS,0,1);
        double distance=4+(23+7*noise(index))*(1-Math.pow(1-t,3));
        return new Vec3(Math.cos(a)*r,y,Math.sin(a)*r).scale(distance);
    }
    public static float particleAlpha(int index,float age) {
        return Mth.clamp(age/2,0,1)*(1-Mth.clamp((age-42-6*(float)noise(index))/12,0,1));
    }
    public static float particleSize(int index,float age){return (.4F+.35F*(float)noise(index+19))*(1-.4F*Mth.clamp(age/REWIND_TICKS,0,1));}
    private static double noise(int seed){double value=Math.sin(seed*127.1+13.7)*43758.5453;return value-Math.floor(value);}
    private VoidWormCoreRewind(){}
}
