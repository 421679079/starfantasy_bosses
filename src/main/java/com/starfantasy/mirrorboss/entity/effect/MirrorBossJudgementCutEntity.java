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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class MirrorBossJudgementCutEntity extends Entity {
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(MirrorBossJudgementCutEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(MirrorBossJudgementCutEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(MirrorBossJudgementCutEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(MirrorBossJudgementCutEntity.class, EntityDataSerializers.INT);

    public MirrorBossJudgementCutEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossJudgementCutEntity(Level level, Vec3 position, int lifetime, int color, float scale) {
        this(MirrorBossEntityRegistry.JUDGEMENT_CUT_VISUAL.get(), level);
        this.entityData.set(COLOR, color & 0xFFFFFF);
        this.entityData.set(LIFETIME, Math.max(1, lifetime));
        this.entityData.set(SCALE, Math.max(0.1F, scale));
        this.entityData.set(SEED, level.random.nextInt(360));
        this.setYRot(level.random.nextFloat() * 360.0F);
        this.yRotO = this.getYRot();
        this.setPos(position);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(COLOR, 0x3333FF);
        this.entityData.define(LIFETIME, 10);
        this.entityData.define(SCALE, 1.0F);
        this.entityData.define(SEED, 0);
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
        double renderDistance = Math.max(64.0D, this.getScale() * 96.0D);
        return distance < renderDistance * renderDistance;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(COLOR, tag.getInt("Color") & 0xFFFFFF);
        this.entityData.set(LIFETIME, Math.max(1, tag.getInt("Lifetime")));
        this.entityData.set(SCALE, Math.max(0.1F, tag.getFloat("Scale")));
        this.entityData.set(SEED, Mth.clamp(tag.getInt("Seed"), 0, 359));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Color", this.getColor());
        tag.putInt("Lifetime", this.getLifetime());
        tag.putFloat("Scale", this.getScale());
        tag.putInt("Seed", this.getSeed());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public int getColor() {
        return this.entityData.get(COLOR);
    }

    public int getLifetime() {
        return this.entityData.get(LIFETIME);
    }

    public float getScale() {
        return this.entityData.get(SCALE);
    }

    public int getSeed() {
        return this.entityData.get(SEED);
    }
}
