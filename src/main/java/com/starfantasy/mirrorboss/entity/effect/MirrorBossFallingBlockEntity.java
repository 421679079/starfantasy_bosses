package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;

public class MirrorBossFallingBlockEntity extends Entity {
    private static final EntityDataAccessor<BlockState> BLOCK_STATE =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BOUNCE =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROTATION_X =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROTATION_Y =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROTATION_Z =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DRIFT_X =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DRIFT_Z =
            SynchedEntityData.defineId(MirrorBossFallingBlockEntity.class, EntityDataSerializers.FLOAT);

    public MirrorBossFallingBlockEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossFallingBlockEntity(Level level, BlockState blockState, double x, double y, double z,
                                        int lifetime, float bounce, float rotationX, float rotationY, float rotationZ) {
        this(level, blockState, x, y, z, lifetime, bounce, rotationX, rotationY, rotationZ, 0.0F, 0.0F);
    }

    public MirrorBossFallingBlockEntity(Level level, BlockState blockState, double x, double y, double z,
                                        int lifetime, float bounce, float rotationX, float rotationY, float rotationZ,
                                        float driftX, float driftZ) {
        this(MirrorBossEntityRegistry.VISUAL_FALLING_BLOCK.get(), level);
        this.entityData.set(BLOCK_STATE, blockState);
        this.entityData.set(LIFETIME, Math.max(1, lifetime));
        this.entityData.set(BOUNCE, Math.max(0.0F, bounce));
        this.entityData.set(ROTATION_X, rotationX);
        this.entityData.set(ROTATION_Y, rotationY);
        this.entityData.set(ROTATION_Z, rotationZ);
        this.entityData.set(DRIFT_X, driftX);
        this.entityData.set(DRIFT_Z, driftZ);
        this.setPos(x, y, z);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(BLOCK_STATE, Blocks.DIRT.defaultBlockState());
        this.entityData.define(LIFETIME, 20);
        this.entityData.define(BOUNCE, 0.6F);
        this.entityData.define(ROTATION_X, 0.0F);
        this.entityData.define(ROTATION_Y, 0.0F);
        this.entityData.define(ROTATION_Z, 0.0F);
        this.entityData.define(DRIFT_X, 0.0F);
        this.entityData.define(DRIFT_Z, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(0.0D, 0.0D, 0.0D);
        if (this.tickCount >= this.getLifetime()) {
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

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(LIFETIME, Math.max(1, tag.getInt("Lifetime")));
        this.entityData.set(BOUNCE, Math.max(0.0F, tag.getFloat("Bounce")));
        this.entityData.set(ROTATION_X, tag.getFloat("RotationX"));
        this.entityData.set(ROTATION_Y, tag.getFloat("RotationY"));
        this.entityData.set(ROTATION_Z, tag.getFloat("RotationZ"));
        this.entityData.set(DRIFT_X, tag.getFloat("DriftX"));
        this.entityData.set(DRIFT_Z, tag.getFloat("DriftZ"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Lifetime", this.getLifetime());
        tag.putFloat("Bounce", this.getBounce());
        tag.putFloat("RotationX", this.getRotationX());
        tag.putFloat("RotationY", this.getRotationY());
        tag.putFloat("RotationZ", this.getRotationZ());
        tag.putFloat("DriftX", this.getDriftX());
        tag.putFloat("DriftZ", this.getDriftZ());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public BlockState getBlockState() {
        return this.entityData.get(BLOCK_STATE);
    }

    public int getLifetime() {
        return this.entityData.get(LIFETIME);
    }

    public float getBounce() {
        return this.entityData.get(BOUNCE);
    }

    public float getRotationX() {
        return this.entityData.get(ROTATION_X);
    }

    public float getRotationY() {
        return this.entityData.get(ROTATION_Y);
    }

    public float getRotationZ() {
        return this.entityData.get(ROTATION_Z);
    }

    public float getDriftX() {
        return this.entityData.get(DRIFT_X);
    }

    public float getDriftZ() {
        return this.entityData.get(DRIFT_Z);
    }
}
