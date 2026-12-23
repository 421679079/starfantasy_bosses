package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry;
import com.starfantasy.library.vfx.particle.AttackWarningRingOptions;
import com.starfantasy.library.vfx.particle.WarningColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import java.util.ArrayList;
import net.minecraft.world.phys.Vec3;

public final class VoidWormAssault {
    public static final int CHARGES = 3, WARNING_TICKS = 24, BRAKE_TICKS = WARNING_TICKS, LEAD_TICKS = 30;
    public static final int AIM_TICKS = WARNING_TICKS / 2;
    public static final int DASH_TICKS = 30, CLOSE_TICKS = 18, TRAIL_INTERVAL = 3, TRAIL_TICKS = 20;
    public static final double SPEED_MULTIPLIER = 1.5, DASH_MULTIPLIER = 2;
    public static final double RANGE = 40, TURN_DEGREES = 10, WARNING_RANGE = 100;
    public static final double UNDERGROUND_CLEARANCE = 20;
    public static final double ENTRY_PASS_RANGE = 60, ENTRY_PASS_EXIT = 60;
    public static final double MIN_RISE = 24;
    public static final int MAX_LIFT_TICKS = 60, MAX_APPROACH_TICKS = 120;
    public static final float WARNING_SIZE = 20, TRAIL_START_SIZE = 1.5F, TRAIL_END_SIZE = 30;
    public static double speed() { return speed(1); }
    public static double speed(int phase) { return VoidWormTuning.SPEED * (SPEED_MULTIPLIER + .25 * (Mth.clamp(phase,1,3)-1)); }
    public static double riseAboveTarget(int phase) { return 36 + speed(phase) * (BRAKE_TICKS - 1) / 2; }
    public static double dashSpeed() { return dashSpeed(1); }
    public static double dashSpeed(int phase) { return speed(phase) * (DASH_MULTIPLIER + .5 * (Mth.clamp(phase,1,3)-1)); }
    public static int charges(int phase) { return CHARGES; }
    public static float contactDamage(int phase) { return switch(Mth.clamp(phase,1,3)){case 1->30;case 2->50;default->60;}; }
    public static float contactHealthFraction(int phase) { return .1F*(Mth.clamp(phase,1,3)+1); }
    public static WarningColor warningColor(int phase) { return phase>=3 ? WarningColor.PURPLE : WarningColor.RED; }
    public static final int BARRAGE_COUNT=12, MAX_BUFF_TICKS=100*60*20;
    public static int barrageFlightTicks(int phase) { return phase>=3 ? 80 : 40; }
    public static final double BARRAGE_SPEED=.5;
    public static Vec3 ringDirection(Vec3 axis, double offset, int index) {
        Vec3 forward=axis.normalize();
        if(forward.lengthSqr()<1e-8)forward=new Vec3(0,0,1);
        Vec3 right=forward.cross(Math.abs(forward.y)<.9?new Vec3(0,1,0):new Vec3(1,0,0)).normalize();
        Vec3 up=forward.cross(right);
        double angle=offset+index*Math.PI*2/BARRAGE_COUNT;
        return right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
    }
    public static boolean edible(MobEffectInstance effect) {
        return effect.getEffect().isBeneficial() && effect.getDuration()>0 && effect.getDuration()<=MAX_BUFF_TICKS;
    }
    public static int devour(VoidWormEntity head, LivingEntity victim, int phase) {
        var candidates=new ArrayList<>(victim.getActiveEffects().stream().filter(VoidWormAssault::edible).toList());
        int eaten=0,limit=phase==1?1:Integer.MAX_VALUE;
        while(!candidates.isEmpty()&&eaten<limit) {
            var effect=candidates.remove(head.getRandom().nextInt(candidates.size()));
            if(!head.canBeAffected(effect))continue;
            if(!victim.removeEffect(effect.getEffect()))continue;
            var existing=head.getEffect(effect.getEffect());
            if(existing==null || existing.getDuration()!=-1) {
                int duration=(int)Math.min(Integer.MAX_VALUE,(long)effect.getDuration()+(existing==null?0:Math.max(0,existing.getDuration())));
                int amplifier=existing==null?effect.getAmplifier():Math.max(existing.getAmplifier(),effect.getAmplifier());
                head.addEffect(new MobEffectInstance(effect.getEffect(),duration,amplifier,effect.isAmbient(),
                        effect.isVisible(),effect.showIcon()),victim);
            }
            eaten++;
        }
        return eaten;
    }
    public static VoidWormFlightRoute entryFlyby(Vec3 start,Vec3 heading,Vec3 playerPosition) {
        Vec3 focus=playerPosition.add(0,VoidWormRoaming.centerAboveGround(),0);
        Vec3 forward=VoidWormRoaming.horizontal(heading,0);
        Vec3 toward=focus.subtract(start).multiply(1,0,1);
        toward=toward.lengthSqr()<1e-8?forward:toward.normalize();
        var route=new VoidWormFlightRoute(start);
        if(forward.dot(toward)<-.3) {
            Vec3 side=new Vec3(-forward.z,0,forward.x);
            if(side.dot(toward)<0)side=side.scale(-1);
            Vec3 bend=start.add(forward.scale(24)).add(side.scale(32));
            route.curve(start.add(heading.scale(16)),bend.subtract(side.scale(16)),bend);
            toward=VoidWormRoaming.horizontal(focus.subtract(bend),0);
            route.curve(bend.add(side.scale(20)),focus.subtract(toward.scale(16)),focus);
        } else {
            double handle=Math.max(8,Math.min(16,start.distanceTo(focus)/3));
            route.curve(start.add(heading.scale(handle)),focus.subtract(toward.scale(handle)),focus);
        }
        return route.add(focus.add(toward.scale(ENTRY_PASS_EXIT)));
    }
    public static Vec3 turnUnderground(Vec3 heading,Vec3 aim,RandomSource random) {
        Vec3 flat=VoidWormChaseTurn.turnHorizontal(heading,aim,TURN_DEGREES,random);
        double pitch=Math.atan2(heading.y,heading.horizontalDistance());
        double targetPitch=flat.dot(VoidWormRoaming.horizontal(aim,0))<.5?0:Math.atan2(aim.y,aim.horizontalDistance());
        pitch+=Mth.clamp(targetPitch-pitch,-Math.toRadians(TURN_DEGREES),Math.toRadians(TURN_DEGREES));
        return flat.scale(Math.cos(pitch)).add(0,Math.sin(pitch),0);
    }
    public static boolean entersRange(Vec3 start, Vec3 end, Vec3 target) {
        Vec3 step=end.subtract(start);
        double t=step.lengthSqr()<1e-10?0:Math.max(0,Math.min(1,target.subtract(start).dot(step)/step.lengthSqr()));
        return start.add(step.scale(t)).distanceToSqr(target)<=RANGE*RANGE;
    }
    public static Vec3 predict(LivingEntity target, Vec3 horizontalVelocity) {
        return target.getEyePosition().add(horizontalVelocity.multiply(1,0,1).scale(LEAD_TICKS));
    }
    public static void warning(VoidWormEntity head) {
        var level = (ServerLevel)head.level();
        var options = new AttackWarningRingOptions(WARNING_TICKS,WARNING_SIZE,warningColor(head.assaultPhase()),head.getId(),0);
        for (var player : level.players()) if (player.distanceToSqr(head) <= 256 * 256)
            level.sendParticles(player,options,true,head.getX(),head.getY(),head.getZ(),0,0,0,0,1);
    }
    public static void trail(VoidWormEntity head, Vec3 direction) {
        var level = (ServerLevel)head.level();
        for (var player : level.players()) if (player.distanceToSqr(head) <= 256 * 256)
            level.sendParticles(player,StarFantasyBossParticleRegistry.VOID_WORM_CHARGE_TRAIL.get(),true,
                    head.getX(),head.getY(),head.getZ(),0,direction.x,direction.y,direction.z,1);
    }
    private VoidWormAssault() {}
}
