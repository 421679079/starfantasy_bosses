package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaSlamEchoEntity extends Entity {
    public static final int FADE_IN_TICKS = 5, HOLD_TICKS = 10, FADE_OUT_TICKS = 5;
    public static final int EXPAND_TICKS = 5, SHELL_FADE_TICKS = 10, LIFETIME = 20;
    public static final float RADIUS_SCALE = 1.25F, SHELL_RADIUS_SCALE = 1.5F, GROUND_ALPHA = .95F, SHELL_ALPHA = .25F;
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(DeniaSlamEchoEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(DeniaSlamEchoEntity.class, EntityDataSerializers.LONG);
    private UUID ownerId;

    public DeniaSlamEchoEntity(EntityType<? extends DeniaSlamEchoEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static DeniaSlamEchoEntity spawn(DeniaEntity owner, Vec3 center, double damageRadius) {
        if (!(owner.level() instanceof ServerLevel level) || !Double.isFinite(damageRadius) || damageRadius <= 0) return null;
        var effect = StarFantasyBossEntityRegistry.DENIA_SLAM_ECHO.get().create(level);
        if (effect == null) return null;
        effect.ownerId = owner.getUUID();
        effect.setPos(center);
        effect.entityData.set(RADIUS, (float) damageRadius * RADIUS_SCALE);
        effect.entityData.set(START, level.getGameTime());
        level.addFreshEntity(effect);
        return effect;
    }

    @Override protected void defineSynchedData() {
        entityData.define(RADIUS, 5F);
        entityData.define(START, 0L);
    }

    public float age(float partialTick) { return Math.max(0, level().getGameTime() - entityData.get(START) + partialTick); }
    public float radius() { return entityData.get(RADIUS); }
    public static float groundOpacity(float age) {
        float fadeIn = Mth.clamp(age / FADE_IN_TICKS, 0, 1);
        float fadeOut = Mth.clamp((LIFETIME - age) / FADE_OUT_TICKS, 0, 1);
        return GROUND_ALPHA * fadeIn * fadeOut;
    }
    public static float shellOpacity(float age) {
        return age < 0 ? 0 : SHELL_ALPHA * Mth.clamp((EXPAND_TICKS + SHELL_FADE_TICKS - age) / SHELL_FADE_TICKS, 0, 1);
    }
    public float shellRadius(float age) {
        return radius() * (SHELL_RADIUS_SCALE / RADIUS_SCALE) * Mth.sin(Mth.clamp(age / EXPAND_TICKS, 0, 1) * Mth.HALF_PI);
    }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (age(0) >= LIFETIME) { discard(); return; }
        if (level() instanceof ServerLevel level) {
            Entity owner = ownerId == null ? null : level.getEntity(ownerId);
            if (!(owner instanceof DeniaEntity denia) || !denia.isAlive() || !denia.isArenaActive()) discard();
        }
    }

    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }
    @Override public AABB getBoundingBoxForCulling() { return new AABB(position(), position()).inflate(Math.max(radius(), shellRadius(EXPAND_TICKS)) + .15); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        entityData.set(RADIUS, Mth.clamp(tag.getFloat("Radius"), .1F, 128F));
        entityData.set(START, tag.getLong("Start"));
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putFloat("Radius", radius());
        tag.putLong("Start", entityData.get(START));
    }
}
