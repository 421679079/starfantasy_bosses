package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormEffectEntity extends Entity {
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CLOSE = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> BURST_SCALE = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BURST_ROTATION = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.FLOAT);
    private Entity owner;
    private static final EntityDataAccessor<Float> PORTAL_RADIUS = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> GROW_TICKS = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CLOSE_TICKS = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CLOSE_SCALE = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LENS = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PERSISTENT_ALEPH = SynchedEntityData.defineId(VoidWormEffectEntity.class, EntityDataSerializers.BOOLEAN);
    public VoidWormEffectEntity(EntityType<? extends VoidWormEffectEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public void initialize(Entity owner, Vec3 position, Vec3 forward) {
        this.owner = owner; setPos(position);
        setYRot((float)Math.toDegrees(Math.atan2(-forward.x, forward.z)));
        setXRot((float)-Math.toDegrees(Math.atan2(forward.y, forward.horizontalDistance())));
        entityData.set(START, level().getGameTime());
    }
    @Override protected void defineSynchedData() { entityData.define(START, 0L); entityData.define(CLOSE, -1L); entityData.define(BURST_SCALE, 1F); entityData.define(BURST_ROTATION, 0F); entityData.define(PORTAL_RADIUS, VoidWormTuning.PORTAL_RADIUS); entityData.define(GROW_TICKS, VoidWormTuning.PORTAL_GROW_TICKS); entityData.define(CLOSE_TICKS, VoidWormTuning.PORTAL_CLOSE_TICKS); entityData.define(CLOSE_SCALE, 1F); entityData.define(LENS, true); entityData.define(PERSISTENT_ALEPH,false); }
    public void setPersistentAleph(boolean persistent){entityData.set(PERSISTENT_ALEPH,persistent);}
    public void setPortalClosingTicks(int ticks) { entityData.set(CLOSE_TICKS, Math.max(1,ticks)); }
    public void setPortalGrowthTicks(int ticks) { entityData.set(GROW_TICKS, Math.max(1,ticks)); }
    public int portalGrowthTicks() { return entityData.get(GROW_TICKS); }
    public void setLensEnabled(boolean enabled) { entityData.set(LENS, enabled); }
    public boolean hasLens() { return isWormhole() && entityData.get(LENS); }
    public void setPortalRadius(float radius) { entityData.set(PORTAL_RADIUS, radius); }
    public float fullRadius() { return entityData.get(PORTAL_RADIUS); }
    public boolean isDeathBurst() { return getType() == StarFantasyBossEntityRegistry.VOID_WORM_DEATH_BURST.get(); }
    public boolean isWormhole() { return getType() == StarFantasyBossEntityRegistry.VOID_WORMHOLE.get(); }
    public float burstScale() { return entityData.get(BURST_SCALE); }
    public float burstRotation() { return entityData.get(BURST_ROTATION); }
    public void initializeBurst(Vec3 position, float scale) {
        setPos(position);
        entityData.set(START, level().getGameTime());
        entityData.set(BURST_SCALE, scale);
        entityData.set(BURST_ROTATION, random.nextFloat() * 360F);
    }
    public boolean isAleph() { return getType() == StarFantasyBossEntityRegistry.ALEPH1.get(); }
    public float age(float partialTick) { return Math.max(0, level().getGameTime() - entityData.get(START) + partialTick); }
    public void startClosing() {
        if (entityData.get(CLOSE) < 0) {
            entityData.set(CLOSE_SCALE, Mth.clamp(age(0) / portalGrowthTicks(), 0, 1));
            entityData.set(CLOSE, level().getGameTime());
        }
    }
    public void fullyOpen() {
        entityData.set(START, level().getGameTime() - portalGrowthTicks());
        entityData.set(CLOSE, -1L);
    }
    public float radius(float partialTick) {
        if (!isWormhole()) return 0;
        float scale = Mth.clamp(age(partialTick) / portalGrowthTicks(), 0, 1);
        long close = entityData.get(CLOSE);
        if (close >= 0) scale = entityData.get(CLOSE_SCALE) * (1 - Mth.clamp((level().getGameTime() - close + partialTick) / entityData.get(CLOSE_TICKS), 0, 1));
        return fullRadius() * scale;
    }
    public int frame(float partialTick) {
        int age = (int)age(partialTick);
        if (!entityData.get(PERSISTENT_ALEPH)&&age >= VoidWormTuning.ALEPH_TICKS) return Math.max(0, 12 - (age - VoidWormTuning.ALEPH_TICKS));
        return age < 13 ? age : 13 + (age - 13) % 7;
    }
    @Override public void tick() {
        super.tick();
        if (isDeathBurst()) {
            if (!level().isClientSide && age(0) >= VoidWormTuning.DEATH_BURST_TICKS) discard();
            return;
        }
        if (!level().isClientSide && (owner == null || owner.isRemoved()
                || isAleph() && !entityData.get(PERSISTENT_ALEPH) && age(0) >= VoidWormTuning.ALEPH_TICKS + VoidWormTuning.ALEPH_CLOSE_TICKS
                || !isAleph() && entityData.get(CLOSE) >= 0 && radius(0) <= 0)) discard();
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 512 * 512; }
    @Override public AABB getBoundingBoxForCulling() {
        if (isDeathBurst()) return getBoundingBox().inflate(burstScale());
        return getBoundingBox().inflate(isAleph() ? VoidWormTuning.ALEPH_HALF_SIZE * 1.5 : fullRadius() * 4);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
