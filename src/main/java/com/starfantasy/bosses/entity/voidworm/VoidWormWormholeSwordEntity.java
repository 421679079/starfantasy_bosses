package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormWormholeSwordEntity extends Entity {
    public static final float SCALE=8, DAMAGE=10;
    public static final double HITBOX_INFLATION=1;
    private static final EntityDataAccessor<Boolean> FIRED=SynchedEntityData.defineId(VoidWormWormholeSwordEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RETURNING=SynchedEntityData.defineId(VoidWormWormholeSwordEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RETURN_YAW=SynchedEntityData.defineId(VoidWormWormholeSwordEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RETURN_PITCH=SynchedEntityData.defineId(VoidWormWormholeSwordEntity.class,EntityDataSerializers.FLOAT);
    private VoidWormEntity owner;
    private VoidWormWormholeSkill cast;
    private ServerPlayer reflector;
    private LivingEntity hitInProgress;
    private ShieldBlockEvent shieldBlock;
    private final Set<UUID> hitTargets=new HashSet<>();
    private int flightTicks,lerpSteps;
    private Vec3 lerpPosition=Vec3.ZERO;
    private float lerpYaw,lerpPitch;

    public VoidWormWormholeSwordEntity(EntityType<?> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);}
    VoidWormWormholeSwordEntity(ServerLevel level,VoidWormEntity owner,VoidWormWormholeSkill cast) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_WORMHOLE_SWORD.get(),level);this.owner=owner;this.cast=cast;
    }
    @Override protected void defineSynchedData(){entityData.define(FIRED,false);entityData.define(RETURNING,false);entityData.define(RETURN_YAW,0F);entityData.define(RETURN_PITCH,0F);}
    public boolean fired(){return entityData.get(FIRED);}
    public boolean returning(){return entityData.get(RETURNING);}
    public int color(){return returning()?VoidWormWormholeSkill.REFLECTED_COLOR:VoidWormWormholeSkill.COLOR;}
    public int flightTicks(){return flightTicks;}
    public float renderYaw(float partial){return returning()?entityData.get(RETURN_YAW):Mth.rotLerp(partial,yRotO,getYRot());}
    public float renderPitch(float partial){return returning()?entityData.get(RETURN_PITCH):Mth.lerp(partial,xRotO,getXRot());}
    public static boolean eligible(LivingEntity target) {
        return target.isAlive()&&!target.isSpectator()&&!(target instanceof VoidWormEntity)
                &&(!(target instanceof Player player)||!player.isCreative());
    }
    void orbit(Vec3 center,double offset,int age,LivingEntity target) {
        double angle=offset+VoidWormWormholeSkill.ringAngle(age),radius=VoidWormWormholeSkill.ringRadius(age);
        setPos(center.add(Math.cos(angle)*radius,0,Math.sin(angle)*radius));
        face(age>=VoidWormWormholeSkill.EXPAND_TICKS+VoidWormWormholeSkill.HOLD_TICKS
                ?cast.swordAim(target).subtract(position()):new Vec3(0,-1,0));
        setDeltaMovement(Vec3.ZERO);
        if(tickCount==0){xo=getX();yo=getY();zo=getZ();yRotO=getYRot();xRotO=getXRot();}
    }
    void fire(LivingEntity target) {
        if(fired()||isRemoved())return;
        entityData.set(FIRED,true);flightTicks=0;
        Vec3 direction=cast.swordAim(target).subtract(position()).normalize();
        setDeltaMovement(direction.scale(VoidWormWormholeSkill.SHOT_SPEED));face(direction);hasImpulse=true;
    }
    public void observeShieldBlock(ShieldBlockEvent event) {
        if(hitInProgress==event.getEntity()&&event.getDamageSource().getDirectEntity()==this)shieldBlock=event;
    }
    public boolean reflectFromGuard(ServerPlayer player) {
        if(level().isClientSide||player!=hitInProgress||returning()||!fired()||owner==null||!owner.ownsWormhole(cast))return false;
        reflector=player;flightTicks=0;
        setDeltaMovement(cast.center().subtract(position()).normalize().scale(VoidWormWormholeSkill.SHOT_SPEED));
        face(getDeltaMovement());
        entityData.set(RETURN_YAW,getYRot());entityData.set(RETURN_PITCH,getXRot());entityData.set(RETURNING,true);
        hasImpulse=true;return true;
    }
    @Override public void tick() {
        if(isRemoved())return;
        super.tick();
        if(level().isClientSide) {
            if(lerpSteps>0) {
                setPos(position().lerp(lerpPosition,1.0/lerpSteps));
                setYRot(Mth.rotLerp(1F/lerpSteps,getYRot(),lerpYaw));setXRot(Mth.lerp(1F/lerpSteps,getXRot(),lerpPitch));--lerpSteps;
            } else if(fired())setPos(position().add(getDeltaMovement()));
            return;
        }
        if(owner==null||!owner.ownsWormhole(cast)){discard();return;}
        if(!fired())return;
        if(flightTicks>=VoidWormWormholeSkill.SHOT_LIFETIME){discard();return;}
        ++flightTicks;
        if(returning())tickReturning();else tickFlying();
        if(flightTicks>=VoidWormWormholeSkill.SHOT_LIFETIME&&!isRemoved())discard();
    }
    private void tickReturning() {
        Vec3 delta=cast.center().subtract(position());
        double distance=delta.length();
        if(distance<=VoidWormWormholeSkill.PORTAL_RADIUS+VoidWormWormholeSkill.SHOT_SPEED) {
            discard();owner.receiveWormholeReflection(cast,reflector);return;
        }
        Vec3 motion=delta.normalize().scale(VoidWormWormholeSkill.SHOT_SPEED);
        setDeltaMovement(motion);setPos(position().add(motion));face(motion);hasImpulse=true;
    }
    private void tickFlying() {
        Vec3 start=position(),end=start.add(getDeltaMovement());
        record Hit(LivingEntity target,Vec3 point){}
        var hits=level().getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(HITBOX_INFLATION),
                        target->eligible(target)&&!hitTargets.contains(target.getUUID()))
                .stream().map(e->new Hit(e,e.getBoundingBox().inflate(HITBOX_INFLATION).contains(start)?start:
                        e.getBoundingBox().inflate(HITBOX_INFLATION).clip(start,end).orElse(null)))
                .filter(h->h.point()!=null).sorted(Comparator.comparingDouble(h->start.distanceToSqr(h.point()))).toList();
        for(var hit:hits) {
            if(!eligible(hit.target())||!hitTargets.add(hit.target().getUUID()))continue;
            setPos(hit.point());
            DamageSource source=new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(DamageTypes.INDIRECT_MAGIC),this,owner,start) {
                @Override public boolean is(TagKey<DamageType> tag){
                    return DamageTypeTags.IS_PROJECTILE.equals(tag)||(!DamageTypeTags.BYPASSES_SHIELD.equals(tag)&&super.is(tag));
                }
            };
            hitInProgress=hit.target();shieldBlock=null;
            try {
                hit.target().invulnerableTime=0;
                VoidWormDamage.hurt(hit.target(),source,DAMAGE,.1F);
                if(shieldBlock!=null&&!shieldBlock.isCanceled()&&shieldBlock.getBlockedDamage()>0&&hit.target() instanceof ServerPlayer player)
                    reflectFromGuard(player);
            } finally {hit.target().invulnerableTime=0;hitInProgress=null;shieldBlock=null;}
            if(isRemoved()||returning())return;
            if(!owner.ownsWormhole(cast)){discard();return;}
        }
        setPos(end);hasImpulse=true;
    }
    private void face(Vec3 direction) {
        if(direction.lengthSqr()<1e-8)return;
        setYRot((float)Math.toDegrees(Math.atan2(direction.x,direction.z)));
        setXRot((float)Math.toDegrees(Math.atan2(direction.y,direction.horizontalDistance())));
    }
    @Override protected void onBelowWorld(){}
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport) {
        lerpPosition=new Vec3(x,y,z);lerpYaw=yaw;lerpPitch=pitch;lerpSteps=teleport?0:Math.min(2,Math.max(1,steps));
        if(lerpSteps==0){setPos(lerpPosition);setYRot(yaw);setXRot(pitch);}
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(32);}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
