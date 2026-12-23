package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormChargeLinkEntity extends Entity {
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> TARGET=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> X=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> Y=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> Z=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GREEN=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> HOLD_TICKS=SynchedEntityData.defineId(VoidWormChargeLinkEntity.class,EntityDataSerializers.INT);
    private VoidWormEntity owner;
    private VoidWormWormholeChargeSkill cast;

    public VoidWormChargeLinkEntity(EntityType<? extends VoidWormChargeLinkEntity> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);}
    VoidWormChargeLinkEntity(ServerLevel level,VoidWormEntity owner,VoidWormWormholeChargeSkill cast,Vec3 at,float radius,LivingEntity target,boolean first) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_CHARGE_LINK.get(),level);this.owner=owner;this.cast=cast;
        setPos(at);entityData.set(START,level.getGameTime());entityData.set(RADIUS,radius);
        entityData.set(HOLD_TICKS,first?VoidWormWormholeChargeSkill.FIRST_LOCK_TICKS:VoidWormWormholeChargeSkill.LOCK_TICKS);
        track(target,first||VoidWormWormholeChargeSkill.isGreen(at,target.position()));
    }
    @Override protected void defineSynchedData() {
        entityData.define(START,0L);entityData.define(TARGET,-1);entityData.define(X,0F);entityData.define(Y,0F);entityData.define(Z,0F);
        entityData.define(RADIUS,10F);entityData.define(GREEN,false);
        entityData.define(HOLD_TICKS,VoidWormWormholeChargeSkill.LOCK_TICKS);
    }
    void track(LivingEntity target,boolean green) {
        entityData.set(TARGET,target.getId());entityData.set(X,(float)target.getX());
        entityData.set(Y,(float)(target.getY()+target.getBbHeight()*.5));entityData.set(Z,(float)target.getZ());entityData.set(GREEN,green);
    }
    public boolean green(){return entityData.get(GREEN);}
    public float portalRadius(){return entityData.get(RADIUS);}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public int holdTicks(){return entityData.get(HOLD_TICKS);}
    public static float opacityAt(float age,int holdTicks){return 1-Mth.clamp((age-holdTicks)/VoidWormWormholeChargeSkill.FADE_TICKS,0,1);}
    public float opacity(float partial){return opacityAt(age(partial),holdTicks());}
    public Vec3 targetPosition(float partial) {
        Entity target=level().getEntity(entityData.get(TARGET));
        if(target instanceof LivingEntity&&target.isAlive())return new Vec3(Mth.lerp(partial,target.xo,target.getX()),
                Mth.lerp(partial,target.yo,target.getY())+target.getBbHeight()*.5,Mth.lerp(partial,target.zo,target.getZ()));
        return new Vec3(entityData.get(X),entityData.get(Y),entityData.get(Z));
    }
    @Override public void tick(){super.tick();if(!level().isClientSide&&(owner==null||!owner.ownsWormholeCharge(cast)))discard();}
    @Override public AABB getBoundingBoxForCulling(){return new AABB(position(),targetPosition(1)).inflate(2);}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<512*512;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
