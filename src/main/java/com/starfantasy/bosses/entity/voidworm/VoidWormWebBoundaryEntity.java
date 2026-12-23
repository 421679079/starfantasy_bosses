package com.starfantasy.bosses.entity.voidworm;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class VoidWormWebBoundaryEntity extends Entity {
    public static final double RADIUS = 24;
    public static final float HEIGHT = 4;
    public static final double RENDER_DISTANCE = 256;
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(VoidWormWebBoundaryEntity.class, EntityDataSerializers.LONG);
    private VoidWormEntity owner;

    public VoidWormWebBoundaryEntity(EntityType<? extends VoidWormWebBoundaryEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static VoidWormWebBoundaryEntity spawn(VoidWormEntity owner, Vec3 anchor) {
        var wall = new VoidWormWebBoundaryEntity(StarFantasyBossEntityRegistry.VOID_WORM_WEB_BOUNDARY.get(), owner.level());
        wall.owner = owner;
        wall.setPos(anchor);
        wall.entityData.set(START, owner.level().getGameTime());
        if(!owner.level().addFreshEntity(wall))return null;
        VoidWormWebArena.open(owner,wall.getUUID(),anchor);
        return wall;
    }

    @Override protected void defineSynchedData() { entityData.define(START, 0L); }
    public float age(float partialTick) { return level().getGameTime()-entityData.get(START)+partialTick; }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel)) return;
        if (owner == null || owner.isRemoved() || !owner.isAlive() || !owner.holdsWebArena()) {
            discard();
            return;
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public void remove(RemovalReason reason) {
        if(!level().isClientSide)VoidWormWebArena.close(level(),getUUID());
        super.remove(reason);
    }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < RENDER_DISTANCE*RENDER_DISTANCE; }
    @Override public AABB getBoundingBoxForCulling() {
        double half = RADIUS/.87890625;
        return new AABB(getX()-half,getY(),getZ()-half,getX()+half,getY()+HEIGHT+.1,getZ()+half);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
