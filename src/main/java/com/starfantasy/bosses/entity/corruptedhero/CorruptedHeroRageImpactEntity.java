package com.starfantasy.bosses.entity.corruptedhero;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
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
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CorruptedHeroRageImpactEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(CorruptedHeroRageImpactEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LIFETIME =
            SynchedEntityData.defineId(CorruptedHeroRageImpactEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_VISUAL_SCALE =
            SynchedEntityData.defineId(CorruptedHeroRageImpactEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_VISUAL_LENGTH =
            SynchedEntityData.defineId(CorruptedHeroRageImpactEntity.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation RAGE_IMPACT = RawAnimation.begin().thenPlay("rage_impact");
    private static final int DEFAULT_LIFETIME_TICKS = 12;
    private static final double DEFAULT_IMPACT_LENGTH = 30.0D;
    private static final double CULLING_RADIUS = 30.0D;
    private static final int ANIMATION_BLEND_TICKS = 0;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public CorruptedHeroRageImpactEntity(EntityType<? extends CorruptedHeroRageImpactEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, Entity source, Vec3 origin, Vec3 forward,
                             int shakeTicks, float shakeIntensity, float stompVolume, float stompPitch) {
        spawnInternal(level, source, origin, forward, DEFAULT_IMPACT_LENGTH, 1.0F, null,
                shakeTicks, shakeIntensity, stompVolume, stompPitch);
    }

    public static void spawn(ServerLevel level, Entity source, Vec3 origin, Vec3 forward,
                             double visualLength, float visualScale,
                             int shakeTicks, float shakeIntensity, float stompVolume, float stompPitch) {
        spawnInternal(level, source, origin, forward, visualLength, visualScale, null,
                shakeTicks, shakeIntensity, stompVolume, stompPitch);
    }

    public static void spawnWithSoundCenter(ServerLevel level, Entity source, Vec3 origin, Vec3 forward,
                                            Vec3 soundCenter,
                                            int shakeTicks, float shakeIntensity, float stompVolume, float stompPitch) {
        spawnInternal(level, source, origin, forward, DEFAULT_IMPACT_LENGTH, 1.0F, soundCenter,
                shakeTicks, shakeIntensity, stompVolume, stompPitch);
    }

    private static void spawnInternal(ServerLevel level, Entity source, Vec3 origin, Vec3 forward,
                                      double visualLength, float visualScale, Vec3 forcedSoundCenter,
                                      int shakeTicks, float shakeIntensity, float stompVolume, float stompPitch) {
        CorruptedHeroRageImpactEntity impact = new CorruptedHeroRageImpactEntity(
                StarFantasyBossEntityRegistry.CORRUPTED_HERO_RAGE_IMPACT.get(),
                level
        );
        impact.setPos(origin);
        impact.entityData.set(DATA_LIFETIME, DEFAULT_LIFETIME_TICKS);
        impact.entityData.set(DATA_VISUAL_SCALE, Mth.clamp(visualScale, 0.05F, 8.0F));
        impact.entityData.set(DATA_VISUAL_LENGTH, (float) Mth.clamp(visualLength, 1.0D, 96.0D));
        impact.setImpactForward(forward);
        level.addFreshEntity(impact);

        double impactLength = impact.visualLength();
        Vec3 soundCenter = forcedSoundCenter == null
                ? origin.add(impact.horizontalForward().scale(impactLength * 0.5D))
                : forcedSoundCenter;
        StarFantasyVfx.stomp(source, soundCenter, stompVolume, stompPitch);
        StarFantasyVfx.areaShake(source, soundCenter, Math.max(18.0D, impactLength),
                shakeTicks, shakeIntensity);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_LIFETIME, DEFAULT_LIFETIME_TICKS);
        this.entityData.define(DATA_VISUAL_SCALE, 1.0F);
        this.entityData.define(DATA_VISUAL_LENGTH, (float) DEFAULT_IMPACT_LENGTH);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.applySyncedYaw();
        if (this.tickCount >= this.lifetimeTicks()) {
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
        double renderDistance = 128.0D;
        return distance < renderDistance * renderDistance;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(
                this.getX() - CULLING_RADIUS,
                this.getY() - 4.0D,
                this.getZ() - CULLING_RADIUS,
                this.getX() + CULLING_RADIUS,
                this.getY() + 8.0D,
                this.getZ() + CULLING_RADIUS
        );
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_YAW, tag.getFloat("Yaw"));
        this.entityData.set(DATA_LIFETIME, Math.max(1, tag.getInt("Lifetime")));
        this.entityData.set(DATA_VISUAL_SCALE, tag.contains("VisualScale") ? tag.getFloat("VisualScale") : 1.0F);
        this.entityData.set(DATA_VISUAL_LENGTH, tag.contains("VisualLength")
                ? tag.getFloat("VisualLength")
                : (float) DEFAULT_IMPACT_LENGTH);
        this.applySyncedYaw();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Yaw", this.entityData.get(DATA_YAW));
        tag.putInt("Lifetime", this.lifetimeTicks());
        tag.putFloat("VisualScale", this.visualScale());
        tag.putFloat("VisualLength", (float) this.visualLength());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", ANIMATION_BLEND_TICKS, state -> {
            state.setAnimation(RAGE_IMPACT);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    public float syncedYaw() {
        return this.entityData.get(DATA_YAW);
    }

    public float visualScale() {
        return Mth.clamp(this.entityData.get(DATA_VISUAL_SCALE), 0.05F, 8.0F);
    }

    public double visualLength() {
        return Mth.clamp(this.entityData.get(DATA_VISUAL_LENGTH), 1.0F, 96.0F);
    }

    public float visualLengthScale() {
        return (float) (this.visualLength() / DEFAULT_IMPACT_LENGTH);
    }

    private int lifetimeTicks() {
        return Math.max(1, this.entityData.get(DATA_LIFETIME));
    }

    private void setImpactForward(Vec3 forward) {
        Vec3 normalized = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        float yaw = this.yawFromForward(normalized);
        this.entityData.set(DATA_YAW, yaw);
        this.applyYaw(yaw);
    }

    private void applySyncedYaw() {
        this.applyYaw(this.syncedYaw());
    }

    private void applyYaw(float yaw) {
        this.moveTo(this.getX(), this.getY(), this.getZ(), yaw, 0.0F);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
    }

    private Vec3 horizontalForward() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.entityData.get(DATA_YAW));
        forward = new Vec3(forward.x, 0.0D, forward.z);
        return forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private float yawFromForward(Vec3 forward) {
        if (forward.lengthSqr() <= 1.0E-6D) {
            return this.getYRot();
        }
        return (float) (Mth.atan2(forward.z, forward.x) * Mth.RAD_TO_DEG) - 90.0F;
    }
}
