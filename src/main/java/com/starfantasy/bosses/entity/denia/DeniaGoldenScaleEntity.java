package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.Collection;
import java.util.UUID;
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
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class DeniaGoldenScaleEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<String> DATA_ANIMATION =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_LEFT_DIGIT =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RIGHT_DIGIT =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHOW_DIGITS =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SHOW_RESULT =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RESULT_LEFT =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_RESULT_DIGIT =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TILT_DIRECTION =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_TILT_START_TIME =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_HOLD_TICKS =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_TILT_DEGREES =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SLIDE_ACTIVE =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> DATA_SLIDE_PLAYERS =
            SynchedEntityData.defineId(DeniaGoldenScaleEntity.class, EntityDataSerializers.COMPOUND_TAG);

    public static final int ENTRY_TICKS = 10;
    public static final int TILT_TICKS = 10;
    public static final int RECOVER_TICKS = 10;
    public static final int HOLD_TICKS_PER_CELL = 20;
    public static final double SLIDE_DISTANCE_PER_CELL = 10.0D;
    public static final float MAX_TILT_DEGREES = 45.0F;
    public static final double RENDER_DISTANCE = 512.0D;
    public static final double CULLING_INFLATION = 96.0D;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;
    private int attackInstanceId;

    public DeniaGoldenScaleEntity(EntityType<? extends DeniaGoldenScaleEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaGoldenScaleEntity spawn(ServerLevel level, DeniaEntity owner, Vec3 position, float yaw) {
        DeniaGoldenScaleEntity scale = new DeniaGoldenScaleEntity(
                StarFantasyBossEntityRegistry.DENIA_GOLDEN_SCALE.get(), level);
        scale.ownerUuid = owner.getUUID();
        scale.attackInstanceId = owner.currentAttackInstanceId();
        scale.setPos(position);
        scale.setYRot(yaw);
        scale.yRotO = yaw;
        level.addFreshEntity(scale);
        return scale;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ANIMATION, "idle");
        this.entityData.define(DATA_LEFT_DIGIT, 0);
        this.entityData.define(DATA_RIGHT_DIGIT, 0);
        this.entityData.define(DATA_SHOW_DIGITS, false);
        this.entityData.define(DATA_SHOW_RESULT, false);
        this.entityData.define(DATA_RESULT_LEFT, false);
        this.entityData.define(DATA_RESULT_DIGIT, 0);
        this.entityData.define(DATA_TILT_DIRECTION, 0);
        this.entityData.define(DATA_TILT_START_TIME, Long.MIN_VALUE);
        this.entityData.define(DATA_HOLD_TICKS, 0);
        this.entityData.define(DATA_TILT_DEGREES, 20.0F);
        this.entityData.define(DATA_SLIDE_ACTIVE, false);
        this.entityData.define(DATA_SLIDE_PLAYERS, new CompoundTag());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            Entity ownerEntity = this.ownerUuid == null ? null : serverLevel.getEntity(this.ownerUuid);
            if (!(ownerEntity instanceof DeniaEntity owner) || !owner.isAlive()
                    || owner.isAttackInstanceInterrupted(this.attackInstanceId)
                    || !owner.isComboScaleActive()) {
                this.discard();
            }
        }
    }

    public void showDigits(int leftDigit, int rightDigit) {
        this.entityData.set(DATA_LEFT_DIGIT, Mth.clamp(leftDigit, 1, 9));
        this.entityData.set(DATA_RIGHT_DIGIT, Mth.clamp(rightDigit, 1, 9));
        this.entityData.set(DATA_SHOW_DIGITS, true);
        this.entityData.set(DATA_SHOW_RESULT, false);
    }

    public void showResult(boolean resultLeft, int resultDigit) {
        this.entityData.set(DATA_RESULT_LEFT, resultLeft);
        this.entityData.set(DATA_RESULT_DIGIT, Mth.clamp(resultDigit, 1, 9));
        this.entityData.set(DATA_SHOW_DIGITS, false);
        this.entityData.set(DATA_SHOW_RESULT, true);
    }

    public void hideDigits() {
        this.entityData.set(DATA_SHOW_DIGITS, false);
        this.entityData.set(DATA_SHOW_RESULT, false);
    }

    public void startTilt(boolean tiltLeft, int holdTicks, float tiltDegrees) {
        int direction = tiltLeft ? -1 : 1;
        this.entityData.set(DATA_TILT_DIRECTION, direction);
        this.entityData.set(DATA_TILT_START_TIME, this.level().getGameTime());
        this.entityData.set(DATA_HOLD_TICKS, Math.max(1, holdTicks));
        this.entityData.set(DATA_TILT_DEGREES, Mth.clamp(tiltDegrees, 0.0F, MAX_TILT_DEGREES));
        this.entityData.set(DATA_SLIDE_ACTIVE, true);
        this.setTiltAnimation("tilt");
    }

    public void startHold() {
        this.setTiltAnimation("hold");
    }

    public void startRecover() {
        this.setTiltAnimation("recover");
    }

    private void setTiltAnimation(String phase) {
        int nearestFiveDegrees = 5 * Math.round(this.entityData.get(DATA_TILT_DEGREES) / 5.0F);
        int degrees = Mth.clamp(nearestFiveDegrees, 20, 30);
        String side = this.tiltDirection() < 0 ? "right" : "left";
        this.setAnimation(phase + "_" + side + "_" + degrees);
    }

    void setSlidePlayers(Collection<UUID> participants) {
        CompoundTag players = new CompoundTag();
        for (UUID id : participants) {
            players.putBoolean(id.toString(), true);
        }
        this.entityData.set(DATA_SLIDE_PLAYERS, players);
    }

    public boolean isSlidingPlayer(UUID id) {
        return this.isSlideActive() && this.entityData.get(DATA_SLIDE_PLAYERS).getBoolean(id.toString());
    }

    public void finishTilt() {
        this.entityData.set(DATA_SLIDE_ACTIVE, false);
        this.entityData.set(DATA_TILT_DIRECTION, 0);
        this.entityData.set(DATA_TILT_START_TIME, Long.MIN_VALUE);
        this.setAnimation("idle");
    }

    public float balanceAngle(float partialTick) {
        int direction = this.tiltDirection();
        long start = this.entityData.get(DATA_TILT_START_TIME);
        if (direction == 0 || start == Long.MIN_VALUE) {
            return 0.0F;
        }
        double age = this.level().getGameTime() + partialTick - start;
        int holdTicks = this.entityData.get(DATA_HOLD_TICKS);
        float tiltDegrees = this.entityData.get(DATA_TILT_DEGREES);
        float magnitude;
        if (age < 0.0D) {
            magnitude = 0.0F;
        } else if (age < TILT_TICKS) {
            magnitude = (float) Mth.lerp(age / TILT_TICKS, 0.0D, tiltDegrees);
        } else if (age < TILT_TICKS + holdTicks) {
            magnitude = tiltDegrees;
        } else if (age < TILT_TICKS + holdTicks + RECOVER_TICKS) {
            magnitude = (float) Mth.lerp(
                    (age - TILT_TICKS - holdTicks) / RECOVER_TICKS,
                    tiltDegrees,
                    0.0D);
        } else {
            magnitude = 0.0F;
        }
        return magnitude * direction;
    }

    public double slideSpeedForAge(double age) {
        int holdTicks = Math.max(1, this.entityData.get(DATA_HOLD_TICKS));
        int totalTicks = TILT_TICKS + holdTicks + RECOVER_TICKS;
        if (!this.isSlideActive() || age <= 0.0D || age >= totalTicks) {
            return 0.0D;
        }
        int cells = Math.max(1, Math.round((float) holdTicks / HOLD_TICKS_PER_CELL));
        double targetDistance = cells * SLIDE_DISTANCE_PER_CELL;
        double maxSpeed = targetDistance / (holdTicks + (TILT_TICKS + RECOVER_TICKS) * 0.5D);
        if (age <= TILT_TICKS) {
            return maxSpeed * age / TILT_TICKS;
        }
        if (age <= TILT_TICKS + holdTicks) {
            return maxSpeed;
        }
        return maxSpeed * (totalTicks - age) / RECOVER_TICKS;
    }

    public Vec3 slideDirection() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 localRight = new Vec3(forward.z, 0.0D, -forward.x);
        if (localRight.lengthSqr() <= 1.0E-6D) {
            localRight = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            localRight = localRight.normalize();
        }
        return localRight.scale(this.tiltDirection() < 0 ? -1.0D : 1.0D);
    }

    public Vec3 slideVelocity(float partialTick) {
        long start = this.entityData.get(DATA_TILT_START_TIME);
        if (start == Long.MIN_VALUE || !this.isSlideActive()) {
            return Vec3.ZERO;
        }
        double age = this.level().getGameTime() + partialTick - start;
        return this.slideDirection().scale(this.slideSpeedForAge(age));
    }

    public float entryScale(float partialTick) {
        float progress = Mth.clamp((this.tickCount + partialTick) / ENTRY_TICKS, 0.0F, 1.0F);
        return 3.0F * progress * progress * (3.0F - 2.0F * progress);
    }

    public int leftDigit() {
        return this.entityData.get(DATA_LEFT_DIGIT);
    }

    public int rightDigit() {
        return this.entityData.get(DATA_RIGHT_DIGIT);
    }

    public boolean showsDigits() {
        return this.entityData.get(DATA_SHOW_DIGITS);
    }

    public boolean showsResult() {
        return this.entityData.get(DATA_SHOW_RESULT);
    }

    public boolean resultIsLeft() {
        return this.entityData.get(DATA_RESULT_LEFT);
    }

    public int resultDigit() {
        return this.entityData.get(DATA_RESULT_DIGIT);
    }

    public int tiltDirection() {
        return this.entityData.get(DATA_TILT_DIRECTION);
    }

    public boolean isSlideActive() {
        return this.entityData.get(DATA_SLIDE_ACTIVE);
    }

    private void setAnimation(String animation) {
        this.entityData.set(DATA_ANIMATION, animation);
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
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CULLING_INFLATION);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, state -> {
            String animation = this.entityData.get(DATA_ANIMATION);
            state.setAnimation("idle".equals(animation)
                    ? RawAnimation.begin().thenLoop("idle")
                    : RawAnimation.begin().thenPlayAndHold(animation));
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }
}
