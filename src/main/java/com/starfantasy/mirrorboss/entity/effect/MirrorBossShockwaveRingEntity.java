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

public class MirrorBossShockwaveRingEntity extends Entity {
    public static final int STYLE_WARNING_RING = 0;
    public static final int STYLE_SLAM_SHOCKWAVE = 1;

    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(MirrorBossShockwaveRingEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(MirrorBossShockwaveRingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STYLE =
            SynchedEntityData.defineId(MirrorBossShockwaveRingEntity.class, EntityDataSerializers.INT);

    public MirrorBossShockwaveRingEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossShockwaveRingEntity(Level level, Vec3 position, int duration, float radius) {
        this(level, position, duration, radius, STYLE_WARNING_RING);
    }

    public MirrorBossShockwaveRingEntity(Level level, Vec3 position, int duration, float radius, int style) {
        this(MirrorBossEntityRegistry.SHOCKWAVE_RING.get(), level);
        this.entityData.set(RADIUS, Math.max(0.1F, radius));
        this.entityData.set(DURATION, Math.max(1, duration));
        this.entityData.set(STYLE, style);
        this.setPos(position);
    }

    public static void spawn(Level level, Vec3 position, int duration, float radius) {
        if (level.isClientSide()) {
            return;
        }
        level.addFreshEntity(new MirrorBossShockwaveRingEntity(level, position, duration, radius));
    }

    public static void spawnSlamShockwave(Level level, Vec3 position, int duration, float radius) {
        if (level.isClientSide()) {
            return;
        }
        level.addFreshEntity(new MirrorBossShockwaveRingEntity(level, position, duration, radius,
                STYLE_SLAM_SHOCKWAVE));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(RADIUS, 0.1F);
        this.entityData.define(DURATION, 1);
        this.entityData.define(STYLE, STYLE_WARNING_RING);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.tickCount >= this.getDuration()) {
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
        this.entityData.set(DURATION, tag.getInt("Duration"));
        this.entityData.set(STYLE, tag.contains("Style") ? tag.getInt("Style") : STYLE_WARNING_RING);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Radius", this.getRadius());
        tag.putInt("Duration", this.getDuration());
        tag.putInt("Style", this.getStyle());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    public int getDuration() {
        return this.entityData.get(DURATION);
    }

    public int getStyle() {
        return this.entityData.get(STYLE);
    }
}
