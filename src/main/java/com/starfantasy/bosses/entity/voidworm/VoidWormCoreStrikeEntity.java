package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormCoreStrikeEntity extends Entity {
    public static final double RADIUS = 3, HEIGHT = 40;
    public static final float DAMAGE = 12;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(VoidWormCoreStrikeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> WARNING_TICKS = SynchedEntityData.defineId(VoidWormCoreStrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HIT_RADIUS = SynchedEntityData.defineId(VoidWormCoreStrikeEntity.class, EntityDataSerializers.FLOAT);
    private VoidWormCoreLaserEntity cast;
    private VoidWormEntity owner;
    private LivingEntity lockedTarget;
    private boolean warned, fired;

    public VoidWormCoreStrikeEntity(EntityType<? extends VoidWormCoreStrikeEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public VoidWormCoreStrikeEntity(ServerLevel level, VoidWormCoreLaserEntity cast, VoidWormEntity owner, Vec3 at, long start) {
        this(level,cast,owner,at,start,null);
    }
    public VoidWormCoreStrikeEntity(ServerLevel level, VoidWormCoreLaserEntity cast, VoidWormEntity owner, Vec3 at, long start,LivingEntity target) {
        this(StarFantasyBossEntityRegistry.VOID_WORM_CORE_STRIKE.get(), level);
        lockedTarget=target;
        this.cast = cast; this.owner = owner; setPos(at); entityData.set(START, start);
        entityData.set(WARNING_TICKS,VoidWormCoreLaser.innerWarningTicks(cast.combatPhase()));
        entityData.set(HIT_RADIUS,cast.combatPhase()>=3?6F:(float)RADIUS);
    }
    @Override protected void defineSynchedData() { entityData.define(START, 0L);entityData.define(WARNING_TICKS,VoidWormCoreLaser.INNER_WARNING_TICKS);entityData.define(HIT_RADIUS,(float)RADIUS); }
    public float radius(){return entityData.get(HIT_RADIUS);}
    LivingEntity lockedTarget(){return lockedTarget;}
    public int warningTicks(){return entityData.get(WARNING_TICKS);}
    public float age(float partial) { return Math.max(0, level().getGameTime() - entityData.get(START) + partial); }
    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (cast == null || cast.isRemoved() || owner == null || !owner.ownsCoreLaser(cast) || age(0) >= warningTicks()+30) { discard(); return; }
        if (!warned) {
            warned = true;
            int remaining = warningTicks() - (int)age(0);
            if (remaining > 0) VoidWormCoreLaserEntity.sendWarning(level, this, position().subtract(0, .06, 0), remaining, radius(), WarningColor.PURPLE);
        }
        if (fired || age(0) < warningTicks()) return;
        fired = true;
        StarFantasyVfx.clearWarningsForOwner(this);
        if(cast.combatPhase()>=3)owner.emitCoreStrikeRing(this);
        for (var player : level.players()) if (player.distanceToSqr(this) <= 128*128)
            player.playNotifySound(StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get(), SoundSource.HOSTILE, 3, 1);
        DamageSource damage = new DamageSource(damageSources().fellOutOfWorld().typeHolder(), this, owner);
        double radius=radius();
        AABB area = new AABB(getX()-radius, getY()-.25, getZ()-radius, getX()+radius, getY()+HEIGHT, getZ()+radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, VoidWormCoreLaserEntity::eligible)) {
            if (target.position().subtract(position()).horizontalDistanceSqr() <= radius*radius) VoidWormDamage.hurt(target,damage,DAMAGE,.1F);
        }
    }
    @Override public void remove(RemovalReason reason) {
        if (!isRemoved() && !level().isClientSide) StarFantasyVfx.clearWarningsForOwner(this);
        super.remove(reason);
    }
    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 512*512; }
    @Override public AABB getBoundingBoxForCulling() { return new AABB(getX()-radius()-3,getY()-1,getZ()-radius()-3,getX()+radius()+3,getY()+HEIGHT+2,getZ()+radius()+3); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
