package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormBarrageEntity extends Projectile implements IEntityAdditionalSpawnData {
    public static final int FLIGHT_TICKS = 40, FADE_TICKS = 5;
    public static final double SPEED = 1, RADIUS = 3, SPAWN_HEIGHT = .65;
    public static final float DAMAGE = 40, LIGHTNING_DAMAGE = 25, BURST_SCALE = 10, VISUAL_SCALE = 2, ENERGY_VISUAL_SCALE = 6;
    private static final EntityDimensions WHITE_HOLE_DIMENSIONS = EntityDimensions.fixed(4,4);
    public enum Payload { LIGHTNING, ENERGY }
    private Payload payload=Payload.LIGHTNING;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(VoidWormBarrageEntity.class, EntityDataSerializers.LONG);
    private VoidWormCoreLaserEntity cast;
    private VoidWormFinalCoreEntity finalCore;
    private boolean finalCoreShot;
    private Vec3 coreRingOffset=Vec3.ZERO;
    private VoidWormWhiteHoleEntity whiteHole;
    private VoidWormWormholeChargeSkill chargeCast;
    private boolean chargeGreen;
    private VoidWormWhiteHoleTrajectory whiteTrajectory;
    private Vec3 whiteCenter=Vec3.ZERO;
    private int recallAge;
    private Vec3 origin = Vec3.ZERO, direction = Vec3.ZERO;
    private boolean initialized;
    private int flightTicks=FLIGHT_TICKS, assaultInstance=-1;
    private int coreStrikeInstance=-1;
    private boolean coreStrikeShot;
    private double speed=SPEED;

    public VoidWormBarrageEntity(EntityType<? extends VoidWormBarrageEntity> type, Level level) {
        super(type, level); setNoGravity(true);
    }
    public VoidWormBarrageEntity(ServerLevel level, VoidWormCoreLaserEntity cast, VoidWormEntity owner, Vec3 impact) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(), level);
        this.cast = cast; payload=Payload.ENERGY; setOwner(owner);
        origin = impact.add(0, SPAWN_HEIGHT, 0);
        Vec3 radial = impact.subtract(cast.fieldCenter());
        direction = new Vec3(radial.x, 0, radial.z).normalize();
        setPos(origin); setDeltaMovement(direction.scale(SPEED));
        entityData.set(START, level.getGameTime()); initialized = true;
    }
    public VoidWormBarrageEntity(ServerLevel level, VoidWormEntity owner, int instance, Vec3 origin, Vec3 radial) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(),level);
        setOwner(owner);assaultInstance=instance;
        this.origin=origin;direction=radial.normalize();
        speed=VoidWormAssault.BARRAGE_SPEED;flightTicks=VoidWormAssault.barrageFlightTicks(owner.assaultPhase());
        setPos(origin);setDeltaMovement(direction.scale(speed));
        entityData.set(START,level.getGameTime());initialized=true;
    }
    public int flightTicks() { return flightTicks; }
    public boolean isFinalCoreShot(){return finalCoreShot;}
    public boolean isFinalCoreRingShot(){return finalCoreShot&&coreRingOffset.lengthSqr()>0;}
    public VoidWormBarrageEntity(ServerLevel level,VoidWormFinalCoreEntity core,VoidWormEntity owner,Vec3 origin,Vec3 direction) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(),level);
        finalCore=core;finalCoreShot=true;setOwner(owner);this.origin=origin;this.direction=direction.normalize();
        flightTicks=VoidWormFinalCoreEntity.SHOT_LIFETIME;speed=VoidWormFinalCoreEntity.SHOT_SPEED;
        setPos(origin);setDeltaMovement(this.direction.scale(speed));entityData.set(START,level.getGameTime());initialized=true;
    }
    public VoidWormBarrageEntity(ServerLevel level,VoidWormFinalCoreEntity core,VoidWormEntity owner,Vec3 origin,Vec3 direction,Vec3 ringOffset) {
        this(level,core,owner,origin,direction);coreRingOffset=ringOffset;
        setPos(flightPosition(0));
    }
    public VoidWormBarrageEntity(ServerLevel level,VoidWormCoreStrikeEntity strike,VoidWormEntity owner,int instance,Vec3 radial) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(),level);
        setOwner(owner);payload=Payload.LIGHTNING;coreStrikeInstance=instance;coreStrikeShot=true;
        origin=strike.position().add(0,SPAWN_HEIGHT,0);direction=radial.normalize();flightTicks=80;speed=.5;
        refreshDimensions();setPos(origin);setDeltaMovement(direction.scale(speed));
        entityData.set(START,level.getGameTime());initialized=true;
    }
    public VoidWormBarrageEntity(ServerLevel level,VoidWormEntity owner,VoidWormWormholeChargeSkill cast,Vec3 origin,Vec3 radial,boolean green) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(),level);
        setOwner(owner);chargeCast=cast;chargeGreen=green;
        this.origin=origin;direction=radial.normalize();speed=VoidWormAssault.BARRAGE_SPEED;
        flightTicks=VoidWormWormholeChargeSkill.SHOT_TICKS;
        setPos(origin);setDeltaMovement(direction.scale(speed));entityData.set(START,level.getGameTime());initialized=true;
    }
    public VoidWormBarrageEntity(ServerLevel level,VoidWormWhiteHoleEntity cast,VoidWormEntity owner,Vec3 radial) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_BARRAGE.get(),level);
        whiteHole=cast;payload=Payload.ENERGY;setOwner(owner);whiteCenter=cast.position();direction=radial.normalize();
        origin=whiteCenter.add(direction);recallAge=(int)(cast.recallTime()-level.getGameTime());
        flightTicks=VoidWormWhiteHoleSkill.SHOT_LIFETIME_TICKS;speed=VoidWormWhiteHoleTrajectory.INITIAL_SPEED;
        whiteTrajectory=new VoidWormWhiteHoleTrajectory(whiteCenter,direction,recallAge);
        refreshDimensions();
        setPos(origin);setDeltaMovement(direction.scale(speed));entityData.set(START,level.getGameTime());initialized=true;
    }
    public boolean isWhiteHoleShot(){return whiteTrajectory!=null;}
    public boolean usesWhiteHoleEnergy(){return isWhiteHoleShot();}
    private int fadeTicks(){return coreStrikeShot?10:FADE_TICKS;}
    @Override public EntityDimensions getDimensions(Pose pose){return usesWhiteHoleEnergy()?WHITE_HOLE_DIMENSIONS:super.getDimensions(pose);}
    @Override protected AABB makeBoundingBox(){return usesWhiteHoleEnergy()?new AABB(position(),position()).inflate(WHITE_HOLE_DIMENSIONS.width/2.0):super.makeBoundingBox();}
    public boolean isEnergyShot(){return payload==Payload.ENERGY;}
    public boolean hasLightningArcs(){return !isEnergyShot();}
    public float visualScale(){return isEnergyShot()?ENERGY_VISUAL_SCALE:VISUAL_SCALE;}
    public double flightSpeed() { return speed; }
    @Override protected void defineSynchedData() { entityData.define(START, 0L); }
    public float age(float partial) { return Math.max(0, level().getGameTime() - entityData.get(START) + partial); }
    public float opacity(float partial) { return isWhiteHoleShot()?1:1 - Mth.clamp((age(partial) - flightTicks) / fadeTicks(), 0, 1); }
    public Vec3 flightPosition(float age) {
        if(isWhiteHoleShot())return whiteTrajectory.position(Mth.clamp(age,0,flightTicks));
        Vec3 forward=origin.add(direction.scale(speed*Mth.clamp(age,0,flightTicks+(coreStrikeShot?fadeTicks():0))));
        return forward.add(coreRingOffset);
    }
    @Override public void tick() {
        if(isRemoved())return;
        super.tick();
        if (!initialized) return;
        float age = age(0);
        if(finalCoreShot&&age>=flightTicks){discard();return;}
        if(isWhiteHoleShot()&&age>=VoidWormWhiteHoleSkill.SHOT_LIFETIME_TICKS){discard();return;}
        if (level().isClientSide) { setPos(flightPosition(age)); return; }
        if(chargeCast!=null&&age>=VoidWormWormholeChargeSkill.SHOT_TICKS){discard();return;}
        if (!(getOwner() instanceof VoidWormEntity worm) || !worm.isAlive() || worm.isDying()
                || (finalCoreShot?finalCore==null||!finalCore.owns(worm):coreStrikeInstance>=0?!worm.ownsCoreStrikeShot(coreStrikeInstance):chargeCast!=null?!worm.ownsWormholeCharge(chargeCast):isWhiteHoleShot()?whiteHole==null||!whiteHole.owns(worm):assaultInstance>=0 ? !worm.ownsAssaultShot(assaultInstance) :
                    cast==null || cast.isRemoved() || !worm.ownsCoreLaser(cast))
                || (isWhiteHoleShot()?age>flightTicks:age>=flightTicks+fadeTicks())) { discard(); return; }
        if (coreStrikeShot?age<flightTicks:age<=flightTicks) {
            Vec3 next = flightPosition(age);
            boolean absorbing=isWhiteHoleShot()&&whiteTrajectory.absorbed(age);
            if(absorbing){
                double from=position().distanceTo(whiteCenter);
                double to=next.distanceTo(whiteCenter);
                if(from<=VoidWormWhiteHoleTrajectory.ABSORB_RADIUS){discard();return;}
                double fraction=Mth.clamp((from-VoidWormWhiteHoleTrajectory.ABSORB_RADIUS)/(from-to),0,1);
                next=position().lerp(next,fraction);
            }
            setDeltaMovement(next.subtract(position()));
            HitResult hit = usesWhiteHoleEnergy()
                    ? whiteHoleHit(next)
                    : isEnergyShot()?ProjectileUtil.getHitResultOnMoveVector(this,this::canHitEntity)
                    : ProjectileUtil.getEntityHitResult(level(),this,position(),next,
                            getBoundingBox().expandTowards(getDeltaMovement()).inflate(1),this::canHitEntity);
            if (hit!=null && hit.getType() != HitResult.Type.MISS) {
                setPos(hit.getLocation());
                if(isEnergyShot())detonate((ServerLevel)level(),worm);
                else {
                    if(hit instanceof EntityHitResult entityHit) {
                        DamageSource source=new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                                .getHolderOrThrow(DamageTypes.LIGHTNING_BOLT),this,worm);
                        if(chargeCast!=null&&entityHit.getEntity() instanceof LivingEntity living)
                            source=VoidWormDamageSources.chargeFacing(living,source,chargeGreen);
                        else source=VoidWormDamageSources.bypassShield(source);
                        VoidWormDamage.hurt(entityHit.getEntity(),source,LIGHTNING_DAMAGE,.1F);
                    }
                    discard();
                }
                return;
            }
            setPos(next);
            if(absorbing||isWhiteHoleShot()&&age>=flightTicks)discard();
        } else {
            Vec3 next=flightPosition(coreStrikeShot?age:flightTicks);
            setDeltaMovement(next.subtract(position()));setPos(next);
        }
    }
    private EntityHitResult whiteHoleHit(Vec3 next) {
        Vec3 start=position();EntityHitResult nearest=null;double distance=Double.POSITIVE_INFINITY;
        for(Entity target:level().getEntities(this,getBoundingBox().expandTowards(next.subtract(start)),this::canHitEntity)){
            AABB expanded=target.getBoundingBox().inflate(WHITE_HOLE_DIMENSIONS.width/2.0);
            Vec3 contact=expanded.contains(start)?start:expanded.clip(start,next).orElse(null);
            if(contact!=null&&start.distanceToSqr(contact)<distance){
                distance=start.distanceToSqr(contact);nearest=new EntityHitResult(target,contact);
            }
        }
        return nearest;
    }
    @Override protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && VoidWormCoreLaserEntity.eligible(entity) && entity.isPickable();
    }
    private void detonate(ServerLevel level, VoidWormEntity owner) {
        if (isRemoved()) return;
        DamageSource source = VoidWormDamageSources.bypassShield(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.EXPLOSION), this, owner));
        for (Entity victim : level.getEntities(this, getBoundingBox().inflate(RADIUS), VoidWormCoreLaserEntity::eligible)) {
            AABB box = victim.getBoundingBox();
            Vec3 nearest = new Vec3(Mth.clamp(getX(), box.minX, box.maxX), Mth.clamp(getY(), box.minY, box.maxY), Mth.clamp(getZ(), box.minZ, box.maxZ));
            if (nearest.distanceToSqr(position()) <= RADIUS * RADIUS) VoidWormDamage.hurt(victim,source,DAMAGE,.1F);
        }
        var burst = StarFantasyBossEntityRegistry.VOID_WORM_DEATH_BURST.get().create(level);
        burst.initializeBurst(position(), BURST_SCALE); level.addFreshEntity(burst);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1, 1);
        discard();
    }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (!initialized) super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
    }
    @Override public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeLong(entityData.get(START));
        buffer.writeDouble(origin.x); buffer.writeDouble(origin.y); buffer.writeDouble(origin.z);
        buffer.writeDouble(direction.x); buffer.writeDouble(direction.y); buffer.writeDouble(direction.z);
        buffer.writeDouble(speed);buffer.writeVarInt(flightTicks);
        buffer.writeEnum(payload);
        buffer.writeBoolean(coreStrikeShot);
        buffer.writeBoolean(finalCoreShot);
        if(finalCoreShot){buffer.writeDouble(coreRingOffset.x);buffer.writeDouble(coreRingOffset.y);buffer.writeDouble(coreRingOffset.z);}
        buffer.writeBoolean(isWhiteHoleShot());
        if(isWhiteHoleShot()){buffer.writeDouble(whiteCenter.x);buffer.writeDouble(whiteCenter.y);buffer.writeDouble(whiteCenter.z);buffer.writeVarInt(recallAge);}
    }
    @Override public void readSpawnData(FriendlyByteBuf buffer) {
        entityData.set(START, buffer.readLong());
        origin = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        direction = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        speed=buffer.readDouble();flightTicks=buffer.readVarInt();initialized = true;
        payload=buffer.readEnum(Payload.class);
        coreStrikeShot=buffer.readBoolean();
        finalCoreShot=buffer.readBoolean();
        if(finalCoreShot)coreRingOffset=new Vec3(buffer.readDouble(),buffer.readDouble(),buffer.readDouble());
        if(buffer.readBoolean()){
            whiteCenter=new Vec3(buffer.readDouble(),buffer.readDouble(),buffer.readDouble());recallAge=buffer.readVarInt();
            whiteTrajectory=new VoidWormWhiteHoleTrajectory(whiteCenter,direction,recallAge);
        }
        refreshDimensions();
        setPos(flightPosition(age(0))); xo = xOld = getX(); yo = yOld = getY(); zo = zOld = getZ();
    }
    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 512*512; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(1.5 * visualScale()); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
