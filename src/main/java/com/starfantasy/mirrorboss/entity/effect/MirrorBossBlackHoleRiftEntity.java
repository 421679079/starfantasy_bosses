package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class MirrorBossBlackHoleRiftEntity extends Entity {
    public static final int FORM_GROUND = 0;
    public static final int FORM_AIR = 1;

    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> APPEAR_TICKS =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHRINK_START_TICK =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHRINK_TICKS =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SHRINK_TARGET_SCALE =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SEED =
            SynchedEntityData.defineId(MirrorBossBlackHoleRiftEntity.class, EntityDataSerializers.FLOAT);

    public MirrorBossBlackHoleRiftEntity(EntityType<? extends MirrorBossBlackHoleRiftEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossBlackHoleRiftEntity(Level level, Vec3 center, float size, int lifetimeTicks,
                                         int appearTicks, int shrinkStartTick, int shrinkTicks,
                                         float shrinkTargetScale) {
        this(MirrorBossEntityRegistry.BLACK_HOLE_RIFT.get(), level);
        this.moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
        this.configure(FORM_AIR, size, lifetimeTicks, appearTicks, shrinkStartTick, shrinkTicks, shrinkTargetScale);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FORM, FORM_AIR);
        this.entityData.define(SIZE, 8.0F);
        this.entityData.define(LIFETIME, 140);
        this.entityData.define(APPEAR_TICKS, 20);
        this.entityData.define(SHRINK_START_TICK, 110);
        this.entityData.define(SHRINK_TICKS, 10);
        this.entityData.define(SHRINK_TARGET_SCALE, 0.1F);
        this.entityData.define(SEED, this.random.nextFloat() * 1000.0F);
    }

    public void configure(int form, float size, int lifetimeTicks, int appearTicks, int shrinkStartTick,
                          int shrinkTicks, float shrinkTargetScale) {
        this.setForm(form);
        this.setRiftSize(size);
        this.setLifetime(lifetimeTicks);
        this.setAppearTicks(appearTicks);
        this.setShrink(shrinkStartTick, shrinkTicks, shrinkTargetScale);
        this.setSeed(this.random.nextFloat() * 1000.0F);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide() && this.getLifetime() > 0 && this.tickCount > this.getLifetime()) {
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    public int getForm() {
        return this.entityData.get(FORM);
    }

    public void setForm(int form) {
        this.entityData.set(FORM, form == FORM_GROUND ? FORM_GROUND : FORM_AIR);
        this.refreshDimensions();
    }

    public float getRiftSize() {
        return this.entityData.get(SIZE);
    }

    public void setRiftSize(float size) {
        this.entityData.set(SIZE, Math.max(0.1F, size));
        this.refreshDimensions();
    }

    public int getLifetime() {
        return this.entityData.get(LIFETIME);
    }

    public void setLifetime(int lifetimeTicks) {
        this.entityData.set(LIFETIME, Math.max(1, lifetimeTicks));
    }

    public int getAppearTicks() {
        return Math.max(0, this.entityData.get(APPEAR_TICKS));
    }

    public void setAppearTicks(int ticks) {
        this.entityData.set(APPEAR_TICKS, Math.max(0, ticks));
    }

    public int getShrinkStartTick() {
        return this.entityData.get(SHRINK_START_TICK);
    }

    public int getShrinkTicks() {
        return Math.max(0, this.entityData.get(SHRINK_TICKS));
    }

    public float getShrinkTargetScale() {
        return Mth.clamp(this.entityData.get(SHRINK_TARGET_SCALE), 0.01F, 1.0F);
    }

    public void setShrink(int startTick, int ticks, float targetScale) {
        this.entityData.set(SHRINK_START_TICK, startTick);
        this.entityData.set(SHRINK_TICKS, Math.max(0, ticks));
        this.entityData.set(SHRINK_TARGET_SCALE, Mth.clamp(targetScale, 0.01F, 1.0F));
    }

    public float getSeed() {
        return this.entityData.get(SEED);
    }

    public void setSeed(float seed) {
        this.entityData.set(SEED, seed);
    }

    public float getLifeProgress(float partialTick) {
        int lifetime = Math.max(1, this.getLifetime());
        return Math.min(1.0F, ((float) this.tickCount + partialTick) / (float) lifetime);
    }

    public float getVisualScaleFactor(float partialTick) {
        float age = Math.max(0.0F, this.tickCount + partialTick);
        float appearFactor = this.getAppearTicks() <= 0
                ? 1.0F
                : smoothstep(Mth.clamp(age / (float) this.getAppearTicks(), 0.0F, 1.0F));

        int shrinkStart = this.getShrinkStartTick();
        int shrinkTicks = this.getShrinkTicks();
        float shrinkFactor = 1.0F;
        if (shrinkStart >= 0 && shrinkTicks > 0 && age >= shrinkStart) {
            float progress = Mth.clamp((age - shrinkStart) / (float) shrinkTicks, 0.0F, 1.0F);
            shrinkFactor = Mth.lerp(smoothstep(progress), 1.0F, this.getShrinkTargetScale());
        }
        return Math.max(0.0F, appearFactor * shrinkFactor);
    }

    public float getVisualSize(float partialTick) {
        return this.getRiftSize() * this.getVisualScaleFactor(partialTick);
    }

    public float getVisualAlpha(float partialTick) {
        float scale = this.getVisualScaleFactor(partialTick);
        return Mth.clamp(scale, 0.0F, 1.0F);
    }

    private static float smoothstep(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float size = this.getRiftSize();
        return EntityDimensions.scalable(size, size);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double radius = Math.max(16.0D, this.getRiftSize() * 2.0D);
        return new AABB(
                this.getX() - radius,
                this.getY() - radius,
                this.getZ() - radius,
                this.getX() + radius,
                this.getY() + radius,
                this.getZ() + radius
        );
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FORM.equals(key) || SIZE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setForm(tag.getInt("Form"));
        this.setRiftSize(tag.contains("Size") ? tag.getFloat("Size") : 8.0F);
        this.setLifetime(tag.contains("Lifetime") ? tag.getInt("Lifetime") : 140);
        this.setAppearTicks(tag.contains("AppearTicks") ? tag.getInt("AppearTicks") : 20);
        this.setShrink(
                tag.contains("ShrinkStartTick") ? tag.getInt("ShrinkStartTick") : 110,
                tag.contains("ShrinkTicks") ? tag.getInt("ShrinkTicks") : 10,
                tag.contains("ShrinkTargetScale") ? tag.getFloat("ShrinkTargetScale") : 0.1F
        );
        this.setSeed(tag.contains("Seed") ? tag.getFloat("Seed") : this.random.nextFloat() * 1000.0F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Form", this.getForm());
        tag.putFloat("Size", this.getRiftSize());
        tag.putInt("Lifetime", this.getLifetime());
        tag.putInt("AppearTicks", this.getAppearTicks());
        tag.putInt("ShrinkStartTick", this.getShrinkStartTick());
        tag.putInt("ShrinkTicks", this.getShrinkTicks());
        tag.putFloat("ShrinkTargetScale", this.getShrinkTargetScale());
        tag.putFloat("Seed", this.getSeed());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double visibleDistance = 128.0D + (double) this.getRiftSize() * 32.0D;
        return distance < visibleDistance * visibleDistance;
    }
}
