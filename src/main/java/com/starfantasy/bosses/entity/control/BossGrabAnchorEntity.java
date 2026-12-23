package com.starfantasy.bosses.entity.control;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class BossGrabAnchorEntity extends Entity {
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(BossGrabAnchorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(BossGrabAnchorEntity.class, EntityDataSerializers.INT);

    public BossGrabAnchorEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
    }

    public BossGrabAnchorEntity(Level level, Vec3 position, Entity target, int lifetimeTicks) {
        this(StarFantasyBossEntityRegistry.GRAB_ANCHOR.get(), level);
        this.entityData.set(TARGET_ID, target == null ? -1 : target.getId());
        this.entityData.set(LIFETIME, Math.max(1, lifetimeTicks));
        this.setPos(position);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(TARGET_ID, -1);
        this.entityData.define(LIFETIME, 120);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        for (Entity passenger : this.getPassengers()) {
            this.holdPassenger(passenger);
        }
        if (!this.level().isClientSide()
                && (this.tickCount >= this.getLifetime() || (this.tickCount > 5 && this.getPassengers().isEmpty()))) {
            this.discard();
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger != null
                && passenger.getId() == this.getTargetId()
                && this.getPassengers().isEmpty();
    }

    @Override
    public void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        moveFunction.accept(passenger, this.getX(), this.getY(), this.getZ());
        this.holdPassenger(passenger);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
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
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(TARGET_ID, tag.getInt("TargetId"));
        this.entityData.set(LIFETIME, Math.max(1, tag.getInt("Lifetime")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("TargetId", this.getTargetId());
        tag.putInt("Lifetime", this.getLifetime());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public int getTargetId() {
        return this.entityData.get(TARGET_ID);
    }

    public int getLifetime() {
        return this.entityData.get(LIFETIME);
    }

    public void moveAnchorTo(Vec3 position) {
        this.teleportTo(position.x, position.y, position.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            serverLevel.getChunkSource().broadcast(this, new ClientboundSetEntityMotionPacket(this));
        }
    }

    public void releaseAndDiscard() {
        for (Entity passenger : this.getPassengers()) {
            passenger.stopRiding();
        }
        this.discard();
    }

    private void holdPassenger(Entity passenger) {
        passenger.setShiftKeyDown(false);
        passenger.setDeltaMovement(Vec3.ZERO);
        passenger.fallDistance = 0.0F;
    }
}
