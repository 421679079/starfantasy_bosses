package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.config.VoidWormConfig;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormWebEntity extends Entity {
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> HEAD=SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COMBAT_PHASE=SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WARNING_TICKS=SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> PATTERN_SEED=SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.LONG);
    private static final List<EntityDataAccessor<Float>> TRACK_X=trackingCoordinates(),TRACK_Y=trackingCoordinates(),TRACK_Z=trackingCoordinates();
    public static final double TRACKING_RADIUS=3, BASE_Y_OFFSET=1, FAN_BASE_Y_OFFSET=1, RENDER_DISTANCE=256;
    public static final int BLUE_DURATION=20, FAN_LINE_COUNT=7, FAN_PITCH_STEPS=12;
    public static final double FAN_ANGLE_STEP_DEGREES=15, FAN_PITCH_STEP_DEGREES=15, FAN_LENGTH=140;
    public static final float DAMAGE=12;
    private VoidWormEntity owner;
    private ServerPlayer target;
    private int completedGroups,warnedGroups=1;
    private long cachedSeed;
    private List<List<VoidWormWebPattern.Group>> shiftedPattern;
    private final VoidWormWebAnchorEntity[] trackingWarnings=new VoidWormWebAnchorEntity[3];
    private final boolean[] trackingStarted=new boolean[3];
    private final List<HashSet<UUID>> trackingHits=List.of(new HashSet<>(),new HashSet<>(),new HashSet<>());

    private static List<EntityDataAccessor<Float>> trackingCoordinates(){
        return List.of(SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.FLOAT),
                SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.FLOAT),
                SynchedEntityData.defineId(VoidWormWebEntity.class,EntityDataSerializers.FLOAT));
    }
    public VoidWormWebEntity(EntityType<? extends VoidWormWebEntity> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);}
    public VoidWormWebEntity(ServerLevel level,VoidWormEntity owner,ServerPlayer target,Vec3 anchor,int combatPhase,int warningTicks){
        this(StarFantasyBossEntityRegistry.VOID_WORM_WEB.get(),level);this.owner=owner;this.target=target;setPos(anchor);
        entityData.set(START,level.getGameTime());entityData.set(HEAD,owner.getId());entityData.set(COMBAT_PHASE,combatPhase);
        entityData.set(WARNING_TICKS,Math.max(VoidWormConfig.MIN_WEB_WARNING_TICKS,Math.min(VoidWormConfig.MAX_WEB_WARNING_TICKS,warningTicks)));
        if(combatPhase==3)entityData.set(PATTERN_SEED,level.random.nextLong());
        Vec3 ground=VoidWormPlacement.ground(level,target.position());
        for(int wave=0;wave<3;wave++)setTrackingPoint(wave,ground);
        VoidWormSounds.play(this,StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get());
    }
    @Override protected void defineSynchedData(){
        entityData.define(START,0L);entityData.define(HEAD,-1);entityData.define(COMBAT_PHASE,1);entityData.define(PATTERN_SEED,0L);entityData.define(WARNING_TICKS,VoidWormConfig.DEFAULT_WEB_WARNING_TICKS);
        for(int wave=0;wave<3;wave++){entityData.define(TRACK_X.get(wave),0F);entityData.define(TRACK_Y.get(wave),0F);entityData.define(TRACK_Z.get(wave),0F);}
    }
    public int combatPhase(){return entityData.get(COMBAT_PHASE);}
    public boolean hasTrackingStrike(){return combatPhase()>=2;}
    public int groupsPerWave(){return VoidWormWebPattern.groupCount(combatPhase());}
    public int warningTicks(){return entityData.get(WARNING_TICKS);}
    public int burstTick(){return VoidWormWebPattern.burstTick(warningTicks());}
    public int waveInterval(){return VoidWormWebPattern.waveInterval(combatPhase(),warningTicks());}
    public int trackingGroup(){return groupsPerWave()-1;}
    public float groupAge(float age,int wave,int group){return VoidWormWebPattern.groupAge(age,combatPhase(),warningTicks(),wave,group);}
    public float trackingAge(int wave,float partial){return groupAge(age(partial),wave,trackingGroup());}
    public boolean trackingWarningActive(int wave,float partial){float a=trackingAge(wave,partial);return hasTrackingStrike()&&a>=0&&a<burstTick();}
    public boolean trackingBurstActive(int wave,float partial){float a=trackingAge(wave,partial);return hasTrackingStrike()&&a>=burstTick()&&a<burstTick()+BLUE_DURATION;}
    public int completedWaves(){return completedGroups/groupsPerWave();}
    public int completedGroups(){return completedGroups;}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public VoidWormEntity head(){Entity e=level().getEntity(entityData.get(HEAD));return e instanceof VoidWormEntity w?w:owner;}
    public Vec3 trackingPoint(){return trackingPoint(Math.max(0,Math.min(2,((int)age(0)-trackingGroup()*VoidWormWebPattern.GROUP_DELAY_TICKS)/waveInterval())));}
    public Vec3 trackingPoint(int wave){return position().add(entityData.get(TRACK_X.get(wave)),entityData.get(TRACK_Y.get(wave)),entityData.get(TRACK_Z.get(wave)));}
    private void setTrackingPoint(int wave,Vec3 point){Vec3 d=point.subtract(position());entityData.set(TRACK_X.get(wave),(float)d.x);entityData.set(TRACK_Y.get(wave),(float)d.y);entityData.set(TRACK_Z.get(wave),(float)d.z);}
    public long patternSeed(){return entityData.get(PATTERN_SEED);}
    private List<List<VoidWormWebPattern.Group>> shiftedPattern(){
        long seed=patternSeed();
        if(shiftedPattern==null||cachedSeed!=seed){shiftedPattern=VoidWormWebPattern.phaseThree(seed);cachedSeed=seed;}
        return shiftedPattern;
    }
    public List<VoidWormWebPattern.Beam> damageBeams(int wave,int group){
        return combatPhase()==3?shiftedPattern().get(wave).get(group).damage():VoidWormWebPattern.beams(combatPhase(),wave);
    }
    public List<VoidWormWebPattern.Beam> decorativeBeams(int wave,int group){
        return combatPhase()==3?shiftedPattern().get(wave).get(group).decoration():List.of();
    }
    public int burstTicks(){return 16;}
    public int closeTick(){return VoidWormWebPattern.closeTick(combatPhase(),warningTicks());}
    public int durationTicks(){return closeTick()+VoidWormWebSkill.CLOSE_TICKS;}
    @Override public void tick(){
        super.tick();if(!(level() instanceof ServerLevel server))return;
        if(owner==null||owner.isRemoved()||!owner.isAlive()||!owner.ownsWeb(this)||age(0)>=durationTicks()){discard();return;}
        int age=(int)age(0),groups=groupsPerWave(),total=VoidWormWebPattern.WAVES*groups;
        while(warnedGroups<total&&age>=VoidWormWebPattern.groupStart(combatPhase(),warningTicks(),warnedGroups/groups,warnedGroups%groups)){
            warnedGroups++;VoidWormSounds.play(this,StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get());
        }
        if(hasTrackingStrike())updateTrackingWarnings(server);
        while(completedGroups<total&&groupAge(age,completedGroups/groups,completedGroups%groups)>=burstTick()){
            int wave=completedGroups/groups,group=completedGroups%groups;
            boolean tracking=hasTrackingStrike()&&group==trackingGroup();
            var beams=damageBeams(wave,group);
            for(LivingEntity victim:server.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(128),VoidWormWebEntity::eligible)){
                boolean sphere=tracking&&sphereHits(victim.getBoundingBox(),trackingPoint(wave),TRACKING_RADIUS);
                if(sphere||VoidWormWebPattern.hits(victim.getBoundingBox(),position(),beams)){
                    victim.invulnerableTime=0;
                    if(hit(victim)&&tracking)trackingHits.get(wave).add(victim.getUUID());
                }
            }
            completedGroups++;VoidWormSounds.play(this,StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get());
        }
        if(hasTrackingStrike())for(int wave=0;wave<3;wave++)if(trackingBurstActive(wave,0)){
            Vec3 point=trackingPoint(wave);
            for(LivingEntity victim:server.getEntitiesOfClass(LivingEntity.class,new AABB(point,point).inflate(TRACKING_RADIUS),VoidWormWebEntity::eligible)){
                if(!trackingHits.get(wave).contains(victim.getUUID())&&sphereHits(victim.getBoundingBox(),point,TRACKING_RADIUS)&&hit(victim))trackingHits.get(wave).add(victim.getUUID());
            }
        }
    }
    private void updateTrackingWarnings(ServerLevel server){
        for(int wave=0;wave<3;wave++){
            if(!trackingWarningActive(wave,0)){clearTrackingWarning(wave);continue;}
            Vec3 point=trackingPoint(wave);
            if(target!=null&&target.isAlive()){
                if(!trackingStarted[wave])point=VoidWormPlacement.ground(server,target.position());
                else {Vec3 offset=target.position().subtract(point).multiply(1,0,1);point=point.add(offset.normalize().scale(Math.min(.1,offset.length())));point=VoidWormPlacement.ground(server,new Vec3(point.x,target.getY(),point.z));}
            }
            setTrackingPoint(wave,point);
            if(!trackingStarted[wave]){
                trackingStarted[wave]=true;
                int remaining=burstTick()-(int)trackingAge(wave,0);
                trackingWarnings[wave]=VoidWormWebAnchorEntity.spawn(server,point,remaining+8);
                StarFantasyVfx.blueGroundWarningCircleTrackingGround(trackingWarnings[wave],remaining,TRACKING_RADIUS);
            }
            trackingWarnings[wave].moveAnchorTo(point);
        }
    }
    private void clearTrackingWarning(int wave){
        if(trackingWarnings[wave]!=null){StarFantasyVfx.clearWarningsForOwner(trackingWarnings[wave]);trackingWarnings[wave].discard();trackingWarnings[wave]=null;}
    }
    public static boolean sphereHits(AABB box,Vec3 p,double radius){double x=Math.max(box.minX,Math.min(box.maxX,p.x)),y=Math.max(box.minY,Math.min(box.maxY,p.y)),z=Math.max(box.minZ,Math.min(box.maxZ,p.z));return p.distanceToSqr(new Vec3(x,y,z))<=radius*radius;}
    private static boolean eligible(LivingEntity victim){return victim.isAlive()&&!(victim instanceof VoidWormEntity)&&(!(victim instanceof net.minecraft.world.entity.player.Player p)||!p.isCreative()&&!p.isSpectator());}
    private boolean hit(LivingEntity victim){return VoidWormDamage.hurt(victim,new net.minecraft.world.damagesource.DamageSource(damageSources().fellOutOfWorld().typeHolder(),this,owner),DAMAGE,.1F);}
    @Override public void remove(RemovalReason reason){if(!level().isClientSide)for(int wave=0;wave<3;wave++)clearTrackingWarning(wave);super.remove(reason);}
    @Override public boolean isPickable(){return false;}
    @Override public boolean shouldRenderAtSqrDistance(double d){return d<RENDER_DISTANCE*RENDER_DISTANCE;}
    @Override public AABB getBoundingBoxForCulling(){AABB box=getBoundingBox().inflate(128);VoidWormEntity h=head();return h==null?box:box.minmax(h.getBoundingBox());}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    public static Vec3 horizontalForward(float yawDegrees){double a=Math.toRadians(yawDegrees);return new Vec3(Math.cos(a),0,Math.sin(a)).normalize();}
    public static Vec3 horizontalRight(Vec3 forward){return new Vec3(-forward.z,0,forward.x).normalize();}
}
