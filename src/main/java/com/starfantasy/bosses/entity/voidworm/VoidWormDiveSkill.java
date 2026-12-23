package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import com.starfantasy.mirrorboss.combat.MirrorBossDamageSources;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.starfantasy.bosses.entity.voidworm.VoidWormEntity.Phase.*;

public final class VoidWormDiveSkill {
    public static final int EXIT_TICKS=20, SHAKE_TICKS=20;
    public static final double HEIGHT=45, IMPACT_RADIUS=6, HORIZONTAL_KNOCKBACK=1.1, VERTICAL_KNOCKBACK=1.1, SLAM_SCALE=2.0;
    public static final float IMPACT_DAMAGE=40;
    private final VoidWormEntity head;
    private final int strikes, legTicks;
    private final List<VoidWormDiveWaveEntity> waves=new ArrayList<>();
    private VoidWormFlightRoute route;
    private Vec3 landing, exitDirection;
    private int completed, legAge, exitAge;
    private double travelled, exitSpeed;
    private VoidWormDiveWaveEntity wave;

    public VoidWormDiveSkill(VoidWormEntity head,ServerPlayer target) {
        this.head=head;strikes=strikesForPhase(head.combatPhase());legTicks=legTicksForPhase(head.combatPhase());
        prepare(target,head.position().add(head.getDeltaMovement()),true);
    }
    public static int strikesForPhase(int phase){return phase>=3?6:4;}
    public static int legTicksForPhase(int phase){return phase>=2?30:40;}
    public int legTicks(){return legTicks;}
    public Vec3 landing(){return landing;}
    public int completed(){return completed;}
    public int strikes(){return strikes;}
    public VoidWormDiveWaveEntity wave(){return wave;}

    public static VoidWormFlightRoute arc(Vec3 start,Vec3 end,Vec3 heading,boolean below) {
        Vec3 incoming=VoidWormRoaming.horizontal(heading,0);
        Vec3 chord=end.subtract(start).multiply(1,0,1);
        Vec3 outgoing=chord.lengthSqr()<1?incoming:chord.normalize();
        double handle=Math.max(12,chord.length()/3),offset=(below?-1:1)*HEIGHT*4/3;
        Vec3 a=start.add(incoming.scale(handle));
        Vec3 b=end.subtract(outgoing.scale(handle));
        a=new Vec3(a.x,start.y+(end.y-start.y)/3+offset,a.z);
        b=new Vec3(b.x,start.y+(end.y-start.y)*2/3+offset,b.z);
        return new VoidWormFlightRoute(start).curve(a,b,end);
    }
    private void prepare(ServerPlayer target,Vec3 start,boolean first) {
        landing=VoidWormPlacement.ground((ServerLevel)head.level(),target.position());
        route=arc(start,landing,head.flightDirection(),!first&&completed%2==1);
        travelled=0;legAge=0;
        VoidWormCoreLaserEntity.sendWarning((ServerLevel)head.level(),head,landing,legTicks,IMPACT_RADIUS,WarningColor.PURPLE);
    }
    public void tick(ServerPlayer target) {
        if(head.phase()==DIVE_EXIT) {
            head.webMove(exitDirection,exitSpeed);
            if(++exitAge>=EXIT_TICKS) {
                waves.forEach(VoidWormDiveWaveEntity::releaseFromSkill);waves.clear();wave=null;
                head.webPhase(CHASE);
            }
            return;
        }
        double previous=travelled;
        travelled=route.length()*Math.min(++legAge,legTicks)/legTicks;
        head.followWebRoute(route,previous,travelled);
        if(legAge<legTicks)return;
        StarFantasyVfx.clearWarningsForOwner(head);
        impact((ServerLevel)head.level(),head,landing);
        waves.removeIf(VoidWormDiveWaveEntity::isRemoved);
        wave=new VoidWormDiveWaveEntity((ServerLevel)head.level(),head,this,landing);
        if(head.level().addFreshEntity(wave)){waves.add(wave);wave.activate();}else wave=null;
        completed++;
        if(completed>=strikes) {
            exitDirection=head.flightDirection();exitSpeed=route.length()/legTicks;
            head.webPhase(DIVE_EXIT);
        } else prepare(target,landing,false);
    }
    public static boolean intersectsImpact(Vec3 center,AABB box) {
        Vec3 nearest=new Vec3(Mth.clamp(center.x,box.minX,box.maxX),Mth.clamp(center.y,box.minY,box.maxY),Mth.clamp(center.z,box.minZ,box.maxZ));
        return nearest.distanceToSqr(center)<=IMPACT_RADIUS*IMPACT_RADIUS;
    }
    static void impact(ServerLevel level,VoidWormEntity head,Vec3 center) {
        for(LivingEntity target:level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(IMPACT_RADIUS),VoidWormCoreLaserEntity::eligible)) {
            if(!intersectsImpact(center,target.getBoundingBox()))continue;
            if(VoidWormDamage.hurt(target,MirrorBossDamageSources.rear(target,head.damageSources().mobAttack(head)),IMPACT_DAMAGE,.5F)
                    &&target instanceof ServerPlayer player)launchPlayer(head,player,center);
        }
        StarFantasyVfx.slamShockwave(head,center,IMPACT_RADIUS,10,SLAM_SCALE);
        StarFantasyVfx.stomp(head,center,4F,1F);
        StarFantasyVfx.areaShake(head,center,333,SHAKE_TICKS,1F);
    }
    private static void launchPlayer(VoidWormEntity head,ServerPlayer player,Vec3 center) {
        Vec3 away=player.position().subtract(center).multiply(1,0,1);
        away=away.lengthSqr()<1E-8?VoidWormRoaming.horizontal(head.flightDirection(),head.getYRot()):away.normalize();
        player.setDeltaMovement(away.x*HORIZONTAL_KNOCKBACK,VERTICAL_KNOCKBACK,away.z*HORIZONTAL_KNOCKBACK);
        player.hasImpulse=true;player.hurtMarked=true;
        if(player.connection!=null)player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }
    public void cancel() {
        StarFantasyVfx.clearWarningsForOwner(head);
        waves.forEach(VoidWormDiveWaveEntity::discard);waves.clear();wave=null;
    }
}
