package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class MirrorBossSlashVisualEntity extends Entity {
    public static final int LIFETIME = 10;
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(
            MirrorBossSlashVisualEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(
            MirrorBossSlashVisualEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(
            MirrorBossSlashVisualEntity.class, EntityDataSerializers.FLOAT);
    private boolean muted;
    private boolean critical;

    public MirrorBossSlashVisualEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossSlashVisualEntity(Level level, Vec3 position, float yaw, float roll,
                                      int color, float scale, boolean critical, boolean muted) {
        this(MirrorBossEntityRegistry.SLASH_VISUAL.get(), level);
        this.setPos(position);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.entityData.set(COLOR, color & 0xFFFFFF);
        this.entityData.set(SCALE, safeScale(scale));
        this.entityData.set(ROLL, Float.isFinite(roll) ? roll : 0.0F);
        this.critical = critical;
        this.muted = muted;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(COLOR, 0x54CFFF);
        this.entityData.define(SCALE, 1.0F);
        this.entityData.define(ROLL, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount == 2) {
            if (this.muted) {
                this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F,
                        0.4F / (this.random.nextFloat() * 0.4F + 0.8F));
            } else {
                this.playSound(SoundEvents.TRIDENT_THROW, 0.8F, 0.625F + 0.1F * this.random.nextFloat());
            }
            if (this.critical) {
                this.playSound(SoundEvents.WITHER_HURT, 0.2F, 0.4F + 0.25F * this.random.nextFloat());
            }
        }
        if (this.tickCount > LIFETIME) {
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
        return distance < 96.0D * 96.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(4.35D * this.getScale());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Color")) this.entityData.set(COLOR, tag.getInt("Color") & 0xFFFFFF);
        if (tag.contains("Scale")) this.entityData.set(SCALE, safeScale(tag.getFloat("Scale")));
        float roll = tag.getFloat("Roll");
        this.entityData.set(ROLL, Float.isFinite(roll) ? roll : 0.0F);
        this.muted = tag.getBoolean("Muted");
        this.critical = tag.getBoolean("Critical");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Color", this.getColor());
        tag.putFloat("Scale", this.getScale());
        tag.putFloat("Roll", this.getRoll());
        tag.putBoolean("Muted", this.muted);
        tag.putBoolean("Critical", this.critical);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public int getColor() { return this.entityData.get(COLOR); }
    public float getScale() { return this.entityData.get(SCALE); }
    public float getRoll() { return this.entityData.get(ROLL); }

    private static float safeScale(float scale) {
        return Float.isFinite(scale) ? Mth.clamp(scale, 0.1F, 32.0F) : 1.0F;
    }
}
