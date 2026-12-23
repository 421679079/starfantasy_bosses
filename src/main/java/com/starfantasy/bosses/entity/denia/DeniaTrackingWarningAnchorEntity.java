package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaTrackingWarningAnchorEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_LIFETIME =
            SynchedEntityData.defineId(DeniaTrackingWarningAnchorEntity.class, EntityDataSerializers.INT);

    public DeniaTrackingWarningAnchorEntity(EntityType<? extends DeniaTrackingWarningAnchorEntity> entityType,
                                            Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
    }

    public static DeniaTrackingWarningAnchorEntity spawn(ServerLevel level, Vec3 position, int lifetimeTicks) {
        DeniaTrackingWarningAnchorEntity anchor = new DeniaTrackingWarningAnchorEntity(
                StarFantasyBossEntityRegistry.DENIA_TRACKING_WARNING_ANCHOR.get(), level);
        anchor.entityData.set(DATA_LIFETIME, Math.max(1, lifetimeTicks));
        anchor.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        level.addFreshEntity(anchor);
        return anchor;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_LIFETIME, 80);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        if (!this.level().isClientSide() && this.tickCount >= this.lifetimeTicks()) {
            this.discard();
        }
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_LIFETIME, tag.contains("Lifetime") ? Math.max(1, tag.getInt("Lifetime")) : 80);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Lifetime", this.lifetimeTicks());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public void moveAnchorTo(Vec3 position) {
        this.setPos(position.x, position.y, position.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
    }

    private int lifetimeTicks() {
        return Math.max(1, this.entityData.get(DATA_LIFETIME));
    }
}
