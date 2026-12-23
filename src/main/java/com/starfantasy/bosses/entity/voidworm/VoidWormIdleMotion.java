package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.util.Mth;

public final class VoidWormIdleMotion {
    public record Motion(double lift,double sideways,float yaw,float scale) {}
    private static final Motion STILL=new Motion(0,0,0,1);
    public static Motion sample(int node,float age) {
        if(age<0||VoidWormCoreLayout.replaces(node))return STILL;
        double fade=Mth.clamp(age/20,0,1);
        double breath=Math.sin(age*Math.PI/40-node*.10)*fade;
        double root=Mth.clamp(Math.abs(node-VoidWormCoreLayout.CENTER)/8.0,0,1);
        int tailStart=VoidWormTuning.BODY_COUNT-12;
        double tail=Mth.clamp((node-tailStart)/13.0,0,1);
        double tip=Mth.clamp((node-(VoidWormTuning.BODY_COUNT-6))/7.0,0,1);
        double amplitude=2.5*(tail*tail+tip*tip*(3-2*tip));
        double amplitudeSlope=2.5*(2*tail/13+6*tip*(1-tip)/7);
        double wave=age*Math.PI/50-(node-tailStart)*.10;
        double sideways=amplitude*Math.sin(wave)*fade;
        double derivative=(amplitudeSlope*Math.sin(wave)-amplitude*.10*Math.cos(wave))/VoidWormTuning.SPACING;
        float yaw=(float)Math.toDegrees(Math.atan(derivative))* (float)fade;
        boolean upper=node<VoidWormCoreLayout.CENTER;
        return new Motion(breath*root*(upper?.35:.45),sideways,yaw,(float)(1+breath*root*(upper?.006:.015)));
    }
    private VoidWormIdleMotion(){}
}
