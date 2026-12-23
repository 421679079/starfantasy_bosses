package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class VoidWormWormholeSkill {
    public static final float PORTAL_RADIUS=15;
    public static final int COLOR=0x3366FF, REFLECTED_COLOR=0xFF9A32;
    public static final int PORTAL_GROW_TICKS=10, ARROW_TICKS=120, VOLLEY_INTERVAL=5, SWORDS_AT=60;
    public static final int EXPAND_TICKS=20, HOLD_TICKS=40, BRAKE_TICKS=20, SWORD_FIRE_AT=140;
    public static final int SHOT_INTERVAL=2, SHOT_LIFETIME=80, WAIT_TICKS=40, ROAR_TICKS=60, EXIT_DELAY_TICKS=10;
    public static final int SWORD_LEAD_TICKS=10;
    public static final double RING_RADIUS=25, ANGLE_PER_TICK=Math.toRadians(3), SHOT_SPEED=8;
    public enum Stage { ARROWS, SWORDS, WAIT, ROAR, EXIT_DELAY }
    private final VoidWormEntity head;
    private final VoidWormEffectEntity portal;
    private final VoidWormReturnRoute route;
    private final List<Entity> projectiles=new ArrayList<>();
    private final List<VoidWormWormholeSwordEntity> swords=new ArrayList<>();
    private LivingEntity target;
    private Vec3 targetPosition,targetVelocity=Vec3.ZERO;
    private double routeDistance, entryTravel=Double.NaN, hiddenTravel;
    private int round, stageTick;
    private Stage stage=Stage.ARROWS;
    private double ringOffset;

    VoidWormWormholeSkill(VoidWormEntity head,VoidWormRitualEntity ritual) {
        this.head=head;
        ServerLevel level=(ServerLevel)head.level();
        Vec3 proposed=VoidWormReturnRoute.horizontalPortalPosition(head.position(),head.flightDirection());
        Vec3 above=VoidWormPlacement.aboveGround(level,proposed);
        Vec3 center=new Vec3(above.x,Math.max(above.y,head.getY()+32),above.z);
        route=new VoidWormReturnRoute(head.position(),head.flightDirection(),center);
        portal=ritual.openReturnPortal(center,PORTAL_RADIUS,PORTAL_GROW_TICKS,false)?ritual.portal():null;
        if(portal!=null)VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),10F);
    }
    public Vec3 center(){return route.portal();}
    public LivingEntity target(){return target;}
    public Stage stage(){return stage;}
    public int round(){return round;}
    public int stageTick(){return stageTick;}
    Vec3 swordAim(LivingEntity currentTarget) {
        return currentTarget.getEyePosition().add(currentTarget==target?targetVelocity.scale(SWORD_LEAD_TICKS):Vec3.ZERO);
    }
    public static int arrowsPerVolley(int round){return 3+round;}
    public static int swordCount(int round){return 12+4*round;}
    public static double ringRadius(double age){return Mth.lerp(Mth.clamp(age/EXPAND_TICKS,0,1),PORTAL_RADIUS,RING_RADIUS);}
    public static double ringAngle(double age) {
        double full=Mth.clamp(age,0,EXPAND_TICKS+HOLD_TICKS);
        double brake=Mth.clamp(age-EXPAND_TICKS-HOLD_TICKS,0,BRAKE_TICKS);
        return ANGLE_PER_TICK*(full+brake-brake*brake/(2*BRAKE_TICKS));
    }
    public boolean hiddenPath(){return !Double.isNaN(entryTravel);}
    boolean partVisible(double behind) {
        return head.phase()==VoidWormEntity.Phase.WORMHOLE_ENTER && head.travelled()>=behind
                && (Double.isNaN(entryTravel)||head.travelled()-behind<entryTravel);
    }
    float coreScale(float emergedScale) {
        if(head.phase()!=VoidWormEntity.Phase.WORMHOLE_ENTER)return 0;
        return Double.isNaN(entryTravel)?emergedScale:VoidWormCoreLayout.retreatScale(hiddenTravel,1F);
    }
    public void tick(LivingEntity currentTarget) {
        Vec3 displacement=currentTarget==target&&targetPosition!=null?currentTarget.position().subtract(targetPosition):Vec3.ZERO;
        targetVelocity=displacement.lengthSqr()<=64*64?displacement:Vec3.ZERO;
        target=currentTarget;targetPosition=currentTarget.position();
        if(portal==null||portal.isRemoved()){head.emergeWithAssault(center(),target);return;}
        if(head.phase()==VoidWormEntity.Phase.WORMHOLE_ENTER){tickEntry();return;}
        head.setDeltaMovement(Vec3.ZERO);
        projectiles.removeIf(Entity::isRemoved);
        switch(stage) {
            case ARROWS, SWORDS -> {
                if(stageTick<ARROW_TICKS&&stageTick%VOLLEY_INTERVAL==0)fireArrows();
                if(stageTick==SWORDS_AT){stage=Stage.SWORDS;createSwords();}
                for(int i=0;i<swords.size();i++) {
                    var sword=swords.get(i);
                    if(!sword.isRemoved()&&!sword.fired()) {
                        sword.orbit(center(),ringOffset+i*Math.PI*2/swords.size(),stageTick-SWORDS_AT,target);
                        if(stageTick==SWORD_FIRE_AT+i*SHOT_INTERVAL)sword.fire(target);
                    }
                }
                if(stageTick++==SWORD_FIRE_AT+(swordCount(round)-1)*SHOT_INTERVAL) {
                    stageTick=0;
                    if(round<2){++round;stage=Stage.ARROWS;swords.clear();}
                    else stage=Stage.WAIT;
                }
            }
            case WAIT -> {
                if(++stageTick==WAIT_TICKS) {
                    stageTick=0;
                    stage=Stage.ROAR;head.webPhase(VoidWormEntity.Phase.WORMHOLE_ROAR);
                }
            }
            case ROAR -> {
                roar();
                if(++stageTick==ROAR_TICKS){stage=Stage.EXIT_DELAY;stageTick=0;}
            }
            case EXIT_DELAY -> {if(++stageTick==EXIT_DELAY_TICKS)head.finishWormholeTransition(center(),target,2);}
        }
    }
    void tickEntry() {
        if(portal==null){head.setDeltaMovement(Vec3.ZERO);return;}
        double speed=VoidWormTuning.SPEED*4;
        if(Double.isNaN(entryTravel)) {
            double previous=routeDistance;routeDistance=Math.min(route.length(),routeDistance+speed);
            head.followWormholeRoute(route,previous,routeDistance);
            if(routeDistance>=route.length())entryTravel=head.travelled();
        } else {
            hiddenTravel+=speed;
            head.advanceHiddenWormholeBody(center().add(0,hiddenTravel,0));
            if(hiddenTravel>=VoidWormTuning.TAIL_DISTANCE+VoidWormTuning.TAIL_CLEARANCE)
                head.hideInWormhole(center());
        }
    }
    private void fireArrows() {
        var cfg=MirrorBossSkillConfig.comboFly();
        var random=head.getRandom();
        Vec3 forward=target.position().subtract(center()).multiply(1,0,1).normalize();
        if(forward.lengthSqr()<1e-8)forward=new Vec3(0,0,1);
        Vec3 right=new Vec3(forward.z,0,-forward.x);
        for(int i=0;i<arrowsPerVolley(round);i++) {
            Vec3 base=forward.scale(cfg.orbitStarArrowCurveLaunchForwardWeight)
                    .add(right.scale((i%2==0?-1:1)*cfg.orbitStarArrowCurveLaunchSideWeight))
                    .add(0,cfg.orbitStarArrowCurveLaunchUpWeight,0).normalize();
            if(base.lengthSqr()<1e-8)base=new Vec3(0,1,0);
            Vec3 side=base.cross(Math.abs(base.y)<.99?new Vec3(0,1,0):new Vec3(1,0,0)).normalize();
            Vec3 up=side.cross(base).normalize();
            double angle=random.nextDouble()*Math.PI*2;
            double spread=Math.toRadians(Math.max(12,cfg.orbitStarArrowSpreadDegrees))*(.65+.35*random.nextDouble());
            Vec3 launch=base.scale(Math.cos(spread)).add(side.scale(Math.cos(angle)*Math.sin(spread)))
                    .add(up.scale(Math.sin(angle)*Math.sin(spread))).normalize();
            Vec3 offset=new Vec3((random.nextDouble()*2-1)*cfg.orbitStarArrowTargetSpread,
                    (random.nextDouble()*2-1)*cfg.orbitStarArrowVerticalSpread,(random.nextDouble()*2-1)*cfg.orbitStarArrowTargetSpread);
            var arrow=new VoidWormWormholeArrowEntity((ServerLevel)head.level(),head,this,
                    center().add(launch.scale(PORTAL_RADIUS)),launch,offset,cfg);
            if(head.level().addFreshEntity(arrow))projectiles.add(arrow);
        }
    }
    private void createSwords() {
        swords.clear();ringOffset=head.getRandom().nextDouble()*Math.PI*2;
        for(int i=0;i<swordCount(round);i++) {
            var sword=new VoidWormWormholeSwordEntity((ServerLevel)head.level(),head,this);
            sword.orbit(center(),ringOffset+i*Math.PI*2/swordCount(round),0,target);
            if(head.level().addFreshEntity(sword)){swords.add(sword);projectiles.add(sword);}
        }
    }
    private void roar() {
        roarAt(head,center(),target,stageTick);
    }
    static void roarAt(VoidWormEntity head,Vec3 center,LivingEntity target,int tick) {
        var level=(ServerLevel)head.level();
        if(tick==0) {
            VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get());
            StarFantasyVfx.areaShake(head,center,256,0,50,10,1);
            for(var player:level.players())if(player.distanceToSqr(center)<=256*256)
                StarFantasyScreenEffects.chromatic(player,head.getUUID(),VoidWormTuning.ROAR_CHROMATIC_STRENGTH,ROAR_TICKS);
        }
        if(tick%5==0) {
            Vec3 direction=target.getEyePosition().subtract(center).normalize();
            Vec3 origin=center.add(direction.scale(PORTAL_RADIUS+1));
            for(var player:level.players())level.sendParticles(player,StarFantasyBossParticleRegistry.VOID_WORM_ROAR.get(),true,
                    origin.x,origin.y,origin.z,0,direction.x,direction.y,direction.z,1);
        }
    }
    void addChunks(Set<ChunkPos> chunks) {
        chunks.add(new ChunkPos(BlockPos.containing(center())));
        for(var shot:projectiles)if(!shot.isRemoved()) {
            chunks.add(shot.chunkPosition());
            for(int ahead=1;ahead<=5;ahead++)chunks.add(new ChunkPos(BlockPos.containing(shot.position().add(shot.getDeltaMovement().scale(ahead)))));
        }
    }
    void cancel(boolean exiting) {
        for(var shot:projectiles)if(!shot.isRemoved())shot.discard();
        projectiles.clear();swords.clear();
        if(!exiting&&portal!=null&&!portal.isRemoved())portal.startClosing();
    }
}
