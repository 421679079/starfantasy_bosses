package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.library.vfx.TimeStopOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class VoidWormSupportTimeline {
    public static final int ROAR=60, OPEN=0, REWIND_DURATION=400;
    public static final int ROAR_SHAKE_FADE=10, ROAR_WAVE_INTERVAL=5, BIND_TURN_START=40, CAMERA_BLEND_TICKS=5;
    public static final double BIND_TURN_DISTANCE=Math.PI*VoidWormFinalSkill.ORBIT_RADIUS/2;
    public static final int BIND=BIND_TURN_START+(int)Math.ceil(BIND_TURN_DISTANCE/VoidWormFinalSkill.speed());
    public static final int DEATH_DURATION=VoidWormDeathTimeline.HOPE_END;
    public static final double CLOCK_RADIUS=VoidWormFinalSkill.CLOCK_RADIUS;
    public static final double CHAIN_LENGTH=60, NECK_HEIGHT=VoidWormCoreLayout.CENTER_DISTANCE-6;
    public static final Timing SOLO=new Timing(false), DENIA=new Timing(true);
    public static Timing timing(boolean deniaSupport){return deniaSupport?DENIA:SOLO;}
    public record Shot(Vec3 position,Vec3 focus){}
    public static double smooth(double x){x=Mth.clamp(x,0,1);return x*x*(3-2*x);}
    public static Vec3 right(Vec3 outward){return new Vec3(outward.z,0,-outward.x);}

    public static final class Timing {
        public final int CAMERA_PULL,POSITION,FLIGHT,CUT,FILTER_END,SLASH_START,SLASH_END,RETURN;
        public final int FLIGHT_END,CAMERA_END,CAMERA_FOLLOW_START,CAMERA_RETURN_START,CLOCK_BURST,CLOCK_END,CHAINS_END;
        public final int MUSIC_FADE_START,END,CLOCK_STOP,ANIMATION_FREEZE;
        public final TimeStopOptions REWIND_OPTIONS;
        private Timing(boolean deniaSupport) {
            CAMERA_PULL=deniaSupport?BIND+30:BIND;
            POSITION=deniaSupport?CAMERA_PULL+CAMERA_BLEND_TICKS:CAMERA_PULL;
            FLIGHT=POSITION+10;CUT=FLIGHT+25;SLASH_START=FLIGHT+20;SLASH_END=FLIGHT+30;
            RETURN=SLASH_END+10;FLIGHT_END=RETURN+10;CAMERA_RETURN_START=FLIGHT_END;CAMERA_END=CAMERA_RETURN_START+CAMERA_BLEND_TICKS;
            CAMERA_FOLLOW_START=RETURN-5;
            CLOCK_BURST=FLIGHT_END+20;CLOCK_END=CLOCK_BURST+10;CHAINS_END=CLOCK_BURST+20;
            MUSIC_FADE_START=CLOCK_BURST;END=CLOCK_BURST+DEATH_DURATION;
            FILTER_END=deniaSupport?60:POSITION;CLOCK_STOP=deniaSupport?BIND:CUT;ANIMATION_FREEZE=deniaSupport?SLASH_END:CUT;
            REWIND_OPTIONS=new TimeStopOptions(15,FILTER_END-OPEN-15,0,.3136F);
        }
        public float clockProgress(float age){return Mth.clamp(age-OPEN,0,CLOCK_STOP-OPEN)/REWIND_DURATION;}
        public Vec3 flightCamera(Vec3 home,Vec3 landing,Vec3 clock,Vec3 outward,double age) {
            return flight(home,landing,clock,outward,age).add(outward.scale(24)).add(0,10.9,0);
        }
        public Shot shot(Vec3 home,Vec3 landing,Vec3 clock,Vec3 outward,double age) {
            Vec3 wide=clock.add(outward.scale(CLOCK_RADIUS*2.4));
            Vec3 follow=flightCamera(home,landing,clock,outward,age);
            Vec3 player=flight(home,landing,clock,outward,age).add(0,.9,0);
            double pull=smooth((age-CAMERA_PULL)/(double)CAMERA_BLEND_TICKS);
            Vec3 position=wide.lerp(follow,pull),focus=clock.lerp(player,pull);
            double reveal=smooth((age-SLASH_START)/(CUT-SLASH_START))*(1-smooth((age-CAMERA_FOLLOW_START)/(RETURN-CAMERA_FOLLOW_START)));
            position=position.lerp(wide,reveal);focus=focus.lerp(clock,reveal);
            focus=focus.lerp(clock,cameraReturn(age));
            return new Shot(position,focus);
        }
        public float riftOpen(double age) {
            return (float)(Mth.clamp((age-CUT)/3,0,1)*(1-smooth((age-CLOCK_BURST)/(CLOCK_END-CLOCK_BURST))));
        }
        public double cameraReturn(double age){return smooth((age-CAMERA_RETURN_START)/(CAMERA_END-CAMERA_RETURN_START));}
        public boolean flying(double age){return age>=POSITION&&age<FLIGHT_END;}
        public Vec3 flight(Vec3 home,Vec3 landing,Vec3 clock,Vec3 outward,double age) {
            double t=age-FLIGHT;
            if(t<=0)return home.lerp(landing,smooth((age-POSITION)/(FLIGHT-POSITION)));
            if(age>=FLIGHT_END)return landing;
            Vec3 right=right(outward),center=clock.add(outward.scale(1.2)).add(0,-.9,0);
            double size=CLOCK_RADIUS/18;
            Vec3 high=center.add(right.scale(24*size)).add(0,20*size,0),low=center.add(right.scale(-24*size)).add(0,-20*size,0);
            if(t<10) {
                double p=1-Math.pow(1-t/10,3);
                return bezier(landing,landing.add(outward.scale(-8)).add(0,14,0),high.add(right.scale(4)).add(0,-8,0),high,p);
            }
            if(t<20)return bezier(high,high.add(right.scale(4)).add(0,5,0),high.add(right.scale(-1)).add(0,6,0),high,t/10-1);
            if(t<30) {
                double p=smooth((t-20)/10);
                return high.lerp(low,p);
            }
            if(age<RETURN)return bezier(low,low.add(right.scale(-4)).add(0,-5,0),low.add(right).add(0,-6,0),low,(age-SLASH_END)/10);
            return bezier(low,low.add(right.scale(-8)).add(outward.scale(7)),landing.add(right.scale(-9)).add(0,8,0),landing,smooth((age-RETURN)/10));
        }
        private Vec3 bezier(Vec3 a,Vec3 b,Vec3 c,Vec3 d,double t) {
            double q=1-t;return a.scale(q*q*q).add(b.scale(3*q*q*t)).add(c.scale(3*q*t*t)).add(d.scale(t*t*t));
        }
    }
    public static double poseAge(double age){return Math.min(age,DENIA.SLASH_END);}
    public static double orbitStep(int age) {
        double speed=VoidWormFinalSkill.speed();
        return age<BIND_TURN_START?speed:Mth.clamp(BIND_TURN_DISTANCE-(age-BIND_TURN_START)*speed,0,speed);
    }
    public static Vec3 core(Vec3 center,Vec3 outward){return center.subtract(right(outward).scale(VoidWormFinalSkill.ORBIT_RADIUS));}
    public static Vec3 struggle(Vec3 right,Vec3 outward,double age) {
        return right.scale(Math.sin((poseAge(age)-BIND)*.19)*8);
    }
    public static VoidWormPath.Sample boundPose(Vec3 center,Vec3 outward,double distance,double age) {
        Vec3 core=core(center,outward);
        if(distance<=VoidWormCoreLayout.CENTER_DISTANCE)
            return new VoidWormPath.Sample(boundPoint(core.add(0,NECK_HEIGHT,0),outward,age,6-distance),boundDirection(outward));
        double angle=(distance-VoidWormCoreLayout.CENTER_DISTANCE)/VoidWormFinalSkill.ORBIT_RADIUS;
        Vec3 at=center.add(right(outward).scale(-Math.cos(angle)*VoidWormFinalSkill.ORBIT_RADIUS))
                .add(0,-Math.sin(angle)*VoidWormFinalSkill.ORBIT_RADIUS,0);
        return new VoidWormPath.Sample(at,right(outward).scale(-Math.sin(angle)).add(0,Math.cos(angle),0));
    }
    public static Vec3 boundPoint(Vec3 neck,Vec3 outward,double age,double height) {
        double f=Mth.clamp((NECK_HEIGHT+height)/VoidWormCoreLayout.CENTER_DISTANCE,0,1);
        return neck.add(0,height,0).add(struggle(right(outward),outward,age).scale(f*f));
    }
    public static Vec3 boundDirection(Vec3 outward){return outward.scale(.12).add(0,1,0).normalize();}
    public static float landingYaw(Vec3 outward){return (float)Math.toDegrees(Math.atan2(outward.x,-outward.z));}
    public static float landingPitch(Vec3 landing,Vec3 clock){
        Vec3 aim=clock.subtract(landing.add(0,1.62,0));
        return (float)-Math.toDegrees(Math.atan2(aim.y,aim.horizontalDistance()));
    }
    private VoidWormSupportTimeline(){}
}
