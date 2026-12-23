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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class MirrorBossTelegraphEntity extends Entity {
    public static final int FADE_OUT_TICKS = 10;

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(MirrorBossTelegraphEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(MirrorBossTelegraphEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(MirrorBossTelegraphEntity.class, EntityDataSerializers.INT);

    public MirrorBossTelegraphEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossTelegraphEntity(Level level, Vec3 position, int duration, int color, float radius) {
        this(MirrorBossEntityRegistry.TELEGRAPH.get(), level);
        this.entityData.set(RADIUS, Math.max(0.1F, radius));
        this.entityData.set(COLOR, color);
        this.entityData.set(DURATION, Math.max(1, duration));
        this.setPos(position);
    }

    public static void spawn(Level level, Vec3 position, int duration, int color, float radius) {
        if (level.isClientSide()) {
            return;
        }
        level.addFreshEntity(new MirrorBossTelegraphEntity(level, position, duration, color, radius));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(RADIUS, 0.1F);
        this.entityData.define(COLOR, 0xFF2020);
        this.entityData.define(DURATION, 1);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.tickCount >= this.getDuration() + FADE_OUT_TICKS) {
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
        double radius = this.getRadius();
        double renderDistance = Math.max(64.0D, radius * 8.0D);
        return distance < renderDistance * renderDistance;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(RADIUS, tag.getFloat("Radius"));
        this.entityData.set(COLOR, tag.getInt("Color"));
        this.entityData.set(DURATION, tag.getInt("Duration"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Radius", this.getRadius());
        tag.putInt("Color", this.getColor());
        tag.putInt("Duration", this.getDuration());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    public int getColor() {
        return this.entityData.get(COLOR);
    }

    public int getDuration() {
        return this.entityData.get(DURATION);
    }
}
