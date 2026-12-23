package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class ThreeRealmsExostriderEntity extends Entity implements GeoEntity {
    public static final float SCALE = 20F;
    public static final double RENDER_Y_OFFSET = -5;
    public static final double CAST_SPEED = 1;
    public static final int FADE_TICKS = 20;
    private static final EntityDataAccessor<Long> BIRTH = SynchedEntityData.defineId(ThreeRealmsExostriderEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> END = SynchedEntityData.defineId(ThreeRealmsExostriderEntity.class, EntityDataSerializers.LONG);
    private static final RawAnimation CAST = RawAnimation.begin().thenPlayAndHold("cast");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public ThreeRealmsExostriderEntity(EntityType<? extends ThreeRealmsExostriderEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public ThreeRealmsExostriderEntity(ServerLevel level, Vec3 position, Vec3 target, long birth, long end) {
        this(StarFantasyBossEntityRegistry.THREE_REALMS_EXOSTRIDER.get(), level);
        Vec3 toward = target.subtract(position);
        float yaw = (float)(Mth.atan2(toward.z, toward.x) * Mth.RAD_TO_DEG) - 90F;
        moveTo(position.x, position.y, position.z, yaw, 0); yRotO = yaw;
        entityData.set(BIRTH, birth); entityData.set(END, end);
    }
    public long birth() { return entityData.get(BIRTH); }
    public long end() { return entityData.get(END); }
    public float opacity(float partialTick) {
        return Mth.clamp((end() - level().getGameTime() - partialTick) / FADE_TICKS, 0F, 1F);
    }
    @Override public double getTick(Object entity) { return Math.max(0, level().getGameTime() - birth()); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "cast", 0, state -> {
            state.getController().setAnimationSpeed(CAST_SPEED);
            return state.setAndContinue(CAST);
        }));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void tick() { super.tick(); if (level().getGameTime() >= end()) discard(); }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(100); }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256 * 256; }
    @Override public boolean isPickable() { return false; }
    @Override protected void defineSynchedData() { entityData.define(BIRTH, 0L); entityData.define(END, Long.MAX_VALUE); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
