package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VoidWormWormholeChargeSkill {
    public static final int PASSES=6, FIRST_LOCK_TICKS=40, LOCK_TICKS=40, FADE_TICKS=20, RING_ROUNDS=5, RING_INTERVAL=2, RING_COUNT=12, SHOT_TICKS=80;
    public static final double SPEED=10, GREEN_DISTANCE=90, EXIT_DISTANCE=30, START_DISTANCE=90, MIN_START_HEIGHT=10, MAX_START_HEIGHT=20, HOMING_STOP_DISTANCE=20;
    public static final double START_ANGLE_JITTER=Math.PI/6;
    public static final float DAMAGE=40, EXECUTION_DAMAGE=1_000_000F, PORTAL_RADIUS=10;
    public enum Stage { ENTER, LOCK, DASH, FINISH, ROAR, EXIT_DELAY }
    private final VoidWormEntity head;
    private final VoidWormRitualEntity ritual;
    private final ServerLevel level;
    private final VoidWormReturnRoute entryRoute;
    private final double returnHeight;
    private final List<VoidWormEffectEntity> portals=new ArrayList<>();
    private final List<VoidWormBarrageEntity> shots=new ArrayList<>();
    private final Map<Integer,Set<UUID>> hitTargets=new HashMap<>();
    private final VoidWormTargetMotion targetMotion=new VoidWormTargetMotion();
    private final VoidWormPath dashPath=new VoidWormPath(VoidWormTuning.TAIL_DISTANCE+VoidWormTuning.TAIL_CLEARANCE+SPEED*4);
    private VoidWormEffectEntity source,arrival,nextSource;
    private VoidWormChargeLinkEntity link;
    private LivingEntity target;
    private Stage stage=Stage.ENTER;
    private int pass,linkTicks,dashTicks,stageTicks,totalRings,skillTicks;
    private double entryDistance,entryTravel=Double.NaN,hiddenEntry;
    private double dashTravel,previousDashTravel,dashLength;
    private Vec3 dashStart=Vec3.ZERO,dashPosition=Vec3.ZERO,dashDirection=new Vec3(0,1,0);
    private boolean green,homingLocked;

    VoidWormWormholeChargeSkill(VoidWormEntity head,VoidWormRitualEntity ritual) {
        this.head=head;this.ritual=ritual;level=(ServerLevel)head.level();
        Vec3 proposed=VoidWormReturnRoute.horizontalPortalPosition(head.position(),head.flightDirection());
        Vec3 above=VoidWormPlacement.aboveGround(level,proposed);
        Vec3 center=new Vec3(above.x,Math.max(above.y,head.getY()+32),above.z);
        returnHeight=center.y-VoidWormPlacement.ground(level,center).y;
        entryRoute=new VoidWormReturnRoute(head.position(),head.flightDirection(),center);
        if(ritual.openReturnPortal(center,VoidWormWormholeSkill.PORTAL_RADIUS,10,false)) {
            source=ritual.portal();portals.add(source);
            VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),10F);
        }
    }
    public Stage stage(){return stage;}
    public int pass(){return pass;}
    public int linkTicks(){return linkTicks;}
    public int totalRings(){return totalRings;}
    public boolean green(){return green;}
    public Vec3 sourcePosition(){return source==null?entryRoute.portal():source.position();}
    public Vec3 arrivalPosition(){return arrival==null?sourcePosition():arrival.position();}
    public VoidWormChargeLinkEntity link(){return link;}
    public static boolean isGreen(Vec3 portal,Vec3 target){
        return portal.subtract(target).horizontalDistanceSqr()>GREEN_DISTANCE*GREEN_DISTANCE+1e-6;
    }
    public static Vec3 nextPosition(Vec3 previousStart,Vec3 target,boolean turnLeft,double angleOffset,double height) {
        Vec3 forward=target.subtract(previousStart).multiply(1,0,1).normalize();
        if(forward.lengthSqr()<1e-8)forward=new Vec3(0,0,1);
        double angle=(turnLeft?Math.PI/2:-Math.PI/2)+Mth.clamp(angleOffset,-START_ANGLE_JITTER,START_ANGLE_JITTER);
        double cos=Math.cos(angle),sin=Math.sin(angle);
        Vec3 offset=new Vec3(forward.x*cos-forward.z*sin,0,forward.z*cos+forward.x*sin).scale(START_DISTANCE);
        double vertical=Math.copySign(Mth.clamp(Math.abs(height),MIN_START_HEIGHT,MAX_START_HEIGHT),height);
        return target.add(offset).add(0,vertical,0);
    }
    static Boolean preferredTurn(Vec3 previousStart,Vec3 target,Vec3 velocity,double angleOffset) {
        if(velocity.horizontalDistanceSqr()<1e-6)return null;
        Vec3 left=nextPosition(previousStart,target,true,angleOffset,MIN_START_HEIGHT).subtract(target).multiply(1,0,1).normalize();
        double preference=left.dot(velocity);
        return Math.abs(preference)<1e-4?null:preference>0;
    }
    private int warningTicks(){return (pass==0?FIRST_LOCK_TICKS:LOCK_TICKS)+FADE_TICKS;}
    public void tick(LivingEntity currentTarget) {
        target=currentTarget;
        if(source==null||(source.isRemoved()&&stage!=Stage.DASH&&stage!=Stage.FINISH)||target==null||!target.isAlive()) {abort();return;}
        targetMotion.sample(target,++skillTicks);
        shots.removeIf(VoidWormBarrageEntity::isRemoved);
        if(link!=null) {
            ++linkTicks;
            link.track(target,pass==0||isGreen(link.position(),target.position()));
        }
        switch(stage) {
            case ENTER -> tickEntry();
            case LOCK -> {head.setDeltaMovement(Vec3.ZERO);if(linkTicks>=warningTicks())startDash(false);}
            case DASH, FINISH -> tickDash();
            case ROAR -> {
                VoidWormWormholeSkill.roarAt(head,sourcePosition(),target,stageTicks++);
                if(stageTicks>=VoidWormWormholeSkill.ROAR_TICKS){stage=Stage.EXIT_DELAY;stageTicks=0;}
            }
            case EXIT_DELAY -> {
                if(++stageTicks>=VoidWormWormholeSkill.EXIT_DELAY_TICKS)head.finishWormholeTransition(sourcePosition(),target,3);
            }
        }
    }
    void tickEntry() {
        if(source==null)return;
        double speed=VoidWormTuning.SPEED*4;
        if(Double.isNaN(entryTravel)) {
            double before=entryDistance;entryDistance=Math.min(entryRoute.length(),entryDistance+speed);
            head.followWormholeRoute(entryRoute,before,entryDistance);
            if(entryDistance>=entryRoute.length())entryTravel=head.travelled();
        } else {
            hiddenEntry+=speed;head.advanceHiddenWormholeBody(sourcePosition().add(0,hiddenEntry,0));
            if(hiddenEntry>=VoidWormTuning.TAIL_DISTANCE+VoidWormTuning.TAIL_CLEARANCE&&target!=null) {
                head.chargeCollapse(sourcePosition());stage=Stage.LOCK;
                head.webPhase(VoidWormEntity.Phase.WORMHOLE_CHARGE_LOCK);beginLink(source);
            }
        }
    }
    private VoidWormEffectEntity portal(Vec3 at) {
        var portal=StarFantasyBossEntityRegistry.VOID_WORMHOLE.get().create(level);
        if(portal==null)return null;
        portal.initialize(ritual,at,new Vec3(0,1,0));portal.setPortalRadius(PORTAL_RADIUS);
        portal.setPortalGrowthTicks(10);portal.setLensEnabled(false);
        if(!level.addFreshEntity(portal))return null;
        portals.add(portal);return portal;
    }
    private void beginLink(VoidWormEffectEntity from) {
        if(link!=null)link.discard();
        linkTicks=0;link=new VoidWormChargeLinkEntity(level,head,this,from.position(),from.fullRadius(),target,pass==0);
        if(!level.addFreshEntity(link)){link=null;abort();}
    }
    private void startDash(boolean finishing) {
        if(link!=null){link.discard();link=null;}
        dashStart=sourcePosition();
        green=pass==0||isGreen(dashStart,target.position());
        Vec3 aim=finishing?VoidWormPlacement.ground(level,target.position()).add(0,returnHeight,0):target.getEyePosition();
        dashDirection=aim.subtract(dashStart).normalize();
        if(dashDirection.lengthSqr()<1e-8)dashDirection=new Vec3(0,1,0);
        Vec3 end=finishing?aim:aim.add(dashDirection.scale(EXIT_DISTANCE));
        arrival=null;
        dashLength=dashStart.distanceTo(end);dashTravel=previousDashTravel=0;dashTicks=0;nextSource=null;
        dashPosition=dashStart;dashPath.reset(dashStart,dashDirection);homingLocked=green||finishing;
        if(homingLocked&&!openArrival(end,false))return;
        hitTargets.clear();if(!finishing)++pass;
        stage=finishing?Stage.FINISH:Stage.DASH;
        head.chargeStart(dashStart,dashDirection);head.webPhase(VoidWormEntity.Phase.WORMHOLE_CHARGE_DASH);
        if(!finishing) {
            VoidWormSounds.play(head,StarFantasyBossSoundRegistry.VOID_WORM_DASH_START.get());
            double angleOffset=(head.getRandom().nextDouble()*2-1)*START_ANGLE_JITTER;
            Boolean preferred=preferredTurn(dashStart,target.position(),targetMotion.horizontalVelocity(),angleOffset);
            boolean turnLeft=preferred!=null?preferred:head.getRandom().nextBoolean();
            double height=(head.getRandom().nextBoolean()?1:-1)*(MIN_START_HEIGHT+head.getRandom().nextDouble()*(MAX_START_HEIGHT-MIN_START_HEIGHT));
            nextSource=portal(nextPosition(dashStart,target.position(),turnLeft,angleOffset,height));
            if(nextSource==null){abort();return;}
            if(pass<PASSES) {
                beginLink(nextSource);
                if(!head.ownsWormholeCharge(this))return;
            }
        } else {
            for(var shot:shots)shot.discard();shots.clear();
        }
        tickDash();
    }
    private boolean openArrival(Vec3 at,boolean grow) {
        arrival=portal(at);
        if(arrival==null){abort();return false;}
        if(grow)arrival.setPortalGrowthTicks(3);
        else arrival.fullyOpen();
        return true;
    }
    private boolean lockHoming() {
        homingLocked=true;
        double remaining=Math.max(0,target.getEyePosition().subtract(dashPosition).dot(dashDirection))+EXIT_DISTANCE;
        dashLength=dashTravel+remaining;
        return openArrival(dashPosition.add(dashDirection.scale(remaining)),true);
    }
    private void tickDash() {
        if(homingLocked&&(arrival==null||arrival.isRemoved())){abort();return;}
        if(!homingLocked) {
            Vec3 aim=target.getEyePosition(),toTarget=aim.subtract(dashPosition);
            if(toTarget.lengthSqr()<=HOMING_STOP_DISTANCE*HOMING_STOP_DISTANCE) {
                if(!lockHoming())return;
            }
            else {
                dashDirection=toTarget.normalize();
                dashLength=dashTravel+toTarget.length()+EXIT_DISTANCE;
            }
        }
        previousDashTravel=dashTravel;dashTravel+=SPEED;
        dashPosition=dashPosition.add(dashDirection.scale(SPEED));dashPath.append(dashPosition,dashDirection);
        if(!homingLocked&&dashPosition.distanceToSqr(target.getEyePosition())<=HOMING_STOP_DISTANCE*HOMING_STOP_DISTANCE) {
            if(!lockHoming())return;
        }
        Vec3 visible=dashTravel<dashLength?dashPosition:arrival.position();
        head.chargeAdvance(dashPosition,visible,dashDirection,dashTravel<dashLength);
        if(stage==Stage.DASH&&!green&&dashTicks>0&&dashTicks<=RING_ROUNDS*RING_INTERVAL&&dashTicks%RING_INTERVAL==0)emitRing(visible);
        if(dashTravel<dashLength&&dashTicks%VoidWormAssault.TRAIL_INTERVAL==0)VoidWormAssault.trail(head,dashDirection);
        ++dashTicks;
        if(dashTravel>=VoidWormTuning.TAIL_DISTANCE+VoidWormTuning.TAIL_CLEARANCE+source.fullRadius())source.startClosing();
        if(dashTravel>=dashLength+VoidWormTuning.TAIL_DISTANCE+VoidWormTuning.TAIL_CLEARANCE) {
            source.startClosing();
            if(stage==Stage.FINISH) {
                source=arrival;arrival=null;ritual.adoptChargePortal(source);
                head.chargeCollapse(sourcePosition());stage=Stage.ROAR;stageTicks=0;
                head.webPhase(VoidWormEntity.Phase.WORMHOLE_CHARGE_ROAR);
            } else {
                arrival.startClosing();source=nextSource;nextSource=null;arrival=null;
                head.chargeCollapse(sourcePosition());
                if(pass>=PASSES)startDash(true);
                else {
                    stage=Stage.LOCK;head.webPhase(VoidWormEntity.Phase.WORMHOLE_CHARGE_LOCK);
                    if(linkTicks>=warningTicks())startDash(false);
                }
            }
        }
    }
    private void emitRing(Vec3 at) {
        double offset=head.getRandom().nextDouble()*Math.PI*2;
        for(int i=0;i<RING_COUNT;i++) {
            Vec3 radial=VoidWormAssault.ringDirection(dashDirection,offset,i);
            var shot=new VoidWormBarrageEntity(level,head,this,at,radial,green);
            if(level.addFreshEntity(shot))shots.add(shot);
        }
        totalRings++;
    }
    boolean partVisible(double behind) {
        if(stage==Stage.ENTER)return head.travelled()>=behind&&(Double.isNaN(entryTravel)||head.travelled()-behind<entryTravel);
        if(stage!=Stage.DASH&&stage!=Stage.FINISH)return false;
        double along=dashTravel-behind;
        return along>=0&&along<dashLength;
    }
    float coreScale() {
        if(stage==Stage.ENTER)return Double.isNaN(entryTravel)?VoidWormCoreLayout.emergenceScale(head.travelled()):VoidWormCoreLayout.retreatScale(hiddenEntry,1);
        if(stage!=Stage.DASH&&stage!=Stage.FINISH)return 0;
        return Math.min(VoidWormCoreLayout.emergenceScale(dashTravel),VoidWormCoreLayout.retreatScale(Math.max(0,dashTravel-dashLength),1));
    }
    void contacts(List<VoidWormEntity> parts) {
        if(stage!=Stage.DASH||!head.ownsWormholeCharge(this))return;
        contactNode(head,0);
        if(green)return;
        for(int i=0;i<parts.size()&&head.ownsWormholeCharge(this);i++)contactNode(parts.get(i),
                i==VoidWormTuning.BODY_COUNT?VoidWormTuning.TAIL_DISTANCE:VoidWormTuning.FIRST_BODY+i*VoidWormTuning.SPACING);
    }
    private void contactNode(VoidWormEntity node,double behind) {
        double from=previousDashTravel-behind,to=dashTravel-behind;
        if(to<=0||from>=dashLength)return;
        AABB envelope=VoidWormHitboxes.chargeEnvelope(node);
        double x=envelope.getXsize()/2,y=envelope.getYsize()/2,z=envelope.getZsize()/2;
        if(x<=0||y<=0||z<=0)return;
        Vec3 offset=envelope.getCenter().subtract(node.position());
        double first=Mth.clamp(from,0,dashLength),last=Mth.clamp(to,0,dashLength);
        var sweep=new ArrayList<Vec3>(3);
        sweep.add(pathPosition(first).add(offset));
        for(double d=(Math.floor(first/SPEED)+1)*SPEED;d<last-1e-7;d+=SPEED)sweep.add(pathPosition(d).add(offset));
        sweep.add(pathPosition(last).add(offset));
        AABB bounds=new AABB(sweep.get(0),sweep.get(0));
        for(Vec3 point:sweep)bounds=bounds.minmax(new AABB(point,point));
        var hit=hitTargets.computeIfAbsent(node.getId(),unused->new HashSet<>());
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,bounds.inflate(x,y,z),
                e->VoidWormWormholeSwordEntity.eligible(e)&&!hit.contains(e.getUUID()))) {
            if(!head.ownsWormholeCharge(this))return;
            AABB box=victim.getBoundingBox().inflate(x,y,z);
            boolean intersects=false;
            for(int i=1;i<sweep.size();i++)if(box.contains(sweep.get(i-1))||box.clip(sweep.get(i-1),sweep.get(i)).isPresent()){intersects=true;break;}
            if(!intersects)continue;
            hit.add(victim.getUUID());
            if(!green) {
                DamageSource execution=executionSource(node);
                if(victim instanceof ServerPlayer player)StarFantasyTrueKillHelper.trueKillPlayerWithSource(player,EXECUTION_DAMAGE,execution);
                else victim.hurt(execution,EXECUTION_DAMAGE);
            } else {
                DamageSource base=new DamageSource(head.damageSources().mobAttack(head).typeHolder(),node,head);
                VoidWormDamage.contact(victim,VoidWormDamageSources.chargeFacing(victim,base,true),DAMAGE,.5F,0);
            }
        }
    }
    private DamageSource executionSource(VoidWormEntity node) {
        return new DamageSource(StarFantasyTrueKillHelper.source(level).typeHolder(),node,head) {
            @Override public Component getLocalizedDeathMessage(LivingEntity victim) {
                return Component.translatableWithFallback("death.attack.starfantasy_bosses.void_worm_impale",
                        "%1$s被%2$s贯穿了",victim.getDisplayName(),head.getDisplayName());
            }
        };
    }
    private Vec3 pathPosition(double distance) {return dashPath.behind(dashTravel-distance).position();}
    private void abort() {
        if(target!=null&&target.isAlive())head.emergeWithAssault(head.position(),target);
        else {head.chargeCollapse(head.position());head.webPhase(VoidWormEntity.Phase.CHASE);}
    }
    void addChunks(Set<ChunkPos> chunks) {
        for(var portal:portals)if(!portal.isRemoved())chunks.add(portal.chunkPosition());
        if(target!=null)chunks.add(target.chunkPosition());
        if(stage==Stage.DASH||stage==Stage.FINISH) {
            for(double d=0;d<=dashLength-dashTravel;d+=16)chunks.add(new ChunkPos(BlockPos.containing(dashPosition.add(dashDirection.scale(d)))));
        }
        for(var shot:shots)if(!shot.isRemoved()) {
            chunks.add(shot.chunkPosition());chunks.add(new ChunkPos(BlockPos.containing(shot.position().add(shot.getDeltaMovement().scale(5)))));
        }
    }
    void cancel(boolean exiting) {
        if(link!=null){link.discard();link=null;}
        for(var shot:shots)shot.discard();shots.clear();
        for(var portal:portals)if(!portal.isRemoved()) {
            if(exiting&&portal==source)ritual.adoptChargePortal(portal);
            else portal.discard();
        }
        portals.clear();hitTargets.clear();
    }
}
