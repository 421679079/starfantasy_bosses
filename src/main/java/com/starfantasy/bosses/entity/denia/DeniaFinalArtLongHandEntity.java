package com.starfantasy.bosses.entity.denia;

import com.starfantasy.library.vfx.api.LongHandAttack;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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

public final class DeniaFinalArtLongHandEntity extends Entity implements GeoEntity {
    public static final int OUTLINE_COLOR = 0xA63DFF;

    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(DeniaFinalArtLongHandEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DATA_START_GAME_TIME =
            SynchedEntityData.defineId(DeniaFinalArtLongHandEntity.class, EntityDataSerializers.LONG);

    private static final RawAnimation ATTACK_1_SLOW = RawAnimation.begin().thenPlay(LongHandAttack.SLOW_LEFT_CLIP);
    private static final int WARNING_TICKS = 21;
    private static final int FLIGHT_START_TICK = WARNING_TICKS - 5;
    private static final int FLIGHT_TICKS = 10;
    private static final int[] PLAYER_LOCKED_TRAIL_MOVEMENT_TICKS = {2, 4, 6, 8};
    private static final int[] HOME_LOCKED_TRAIL_MOVEMENT_TICKS = {1, 3, 5, 7, 9};
    private static final int LAST_TRAIL_MOVEMENT_TICK = 9;
    private static final int TRAIL_WARNING_TICKS = 20;
    private static final int END_TICK = FLIGHT_START_TICK + LAST_TRAIL_MOVEMENT_TICK - 1
            + TRAIL_WARNING_TICKS + 1;
    private static final int RED_WARNING_COLOR = 0xFF2D2D;
    private static final double ATTACK_WIDTH = 4.0D;
    private static final double ATTACK_LENGTH = 50.0D;
    private static final double ATTACK_HEIGHT = 6.0D;
    private static final float ATTACK_DAMAGE = 40.0F;
    private static final double TRAIL_RADIUS = 3.0D;
    private static final double TRAIL_LASER_LENGTH = 40.0D;
    private static final float TRAIL_DAMAGE = 30.0F;
    private static final double RENDER_DISTANCE = 128.0D;
    private static final double CULLING_INFLATION = ATTACK_LENGTH + 8.0D;
    private static final double ANIMATION_SPEED = 1.0D;
    private static final int VISUAL_TRAIL_POINTS = 22;
    private static final double VISUAL_TRAIL_Y_OFFSET = 1.5D;
    private static final double VISUAL_TRAIL_RESET_DISTANCE_SQR = 64.0D;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid;
    private int attackInstanceId;
    private Vec3 attackStart = Vec3.ZERO;
    private Vec3 attackEnd = Vec3.ZERO;
    private Vec3 attackForward = new Vec3(0.0D, 0.0D, 1.0D);
    private boolean flightStarted;
    private boolean attackPerformed;
    private boolean playerLockedTrailPattern;
    private int nextTrailMovementIndex;
    private final List<PendingTrailStrike> pendingTrailStrikes = new ArrayList<>();
    private int clientLerpSteps;
    private double clientLerpX;
    private double clientLerpY;
    private double clientLerpZ;
    private final double[] visualTrailX = new double[VISUAL_TRAIL_POINTS];
    private final double[] visualTrailY = new double[VISUAL_TRAIL_POINTS];
    private final double[] visualTrailZ = new double[VISUAL_TRAIL_POINTS];
    private boolean visualTrailInitialized;

    public DeniaFinalArtLongHandEntity(EntityType<? extends DeniaFinalArtLongHandEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaFinalArtLongHandEntity spawn(ServerLevel level, DeniaEntity owner,
                                                     Vec3 start, Vec3 aimPosition,
                                                     boolean playerLockedTrailPattern) {
        if (owner == null || start == null || aimPosition == null
                || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }
        Vec3 forward = new Vec3(
                aimPosition.x - start.x, 0.0D, aimPosition.z - start.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        DeniaFinalArtLongHandEntity longHand = new DeniaFinalArtLongHandEntity(
                StarFantasyBossEntityRegistry.DENIA_FINAL_ART_LONG_HAND.get(), level);
        longHand.ownerUuid = owner.getUUID();
        longHand.attackInstanceId = owner.currentAttackInstanceId();
        longHand.attackStart = start;
        longHand.attackForward = forward;
        longHand.attackEnd = start.add(forward.scale(ATTACK_LENGTH));
        longHand.playerLockedTrailPattern = playerLockedTrailPattern;
        longHand.setPos(start);
        longHand.entityData.set(DATA_START_GAME_TIME, level.getGameTime());
        longHand.setAttackForward(forward);
        level.addFreshEntity(longHand);
        longHand.spawnRectangleWarning();
        longHand.playSummonSound(owner);
        return longHand;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_START_GAME_TIME, 0L);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.applySyncedYaw();

        if (this.level().isClientSide) {
            this.tickClientInterpolation();
            this.recordVisualTrail();
            return;
        }

        DeniaEntity owner = this.liveOwner();
        if (owner == null || !owner.isComboFinalArtActive()
                || owner.isAttackInstanceInterrupted(this.attackInstanceId)) {
            this.discardForSkillEnd();
            return;
        }

        int age = this.entityAgeTicks();
        if (!this.flightStarted && age >= FLIGHT_START_TICK) {
            this.flightStarted = true;
            this.beginFlight();
        }
        if (!this.attackPerformed && age >= WARNING_TICKS) {
            this.attackPerformed = true;
            this.performRectangleHit(owner);
            this.playClawSound(owner);
        }
        if (this.flightStarted) {
            this.spawnDueTrailWarnings(age);
        }
        this.tickPendingTrailStrikes(owner);

        if (age >= END_TICK) {
            this.discardForSkillEnd();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot,
                       int interpolationSteps, boolean teleport) {
        if (this.level().isClientSide && this.entityAge(0.0F) >= FLIGHT_START_TICK - 1.0D) {
            this.clientLerpX = x;
            this.clientLerpY = y;
            this.clientLerpZ = z;
            this.clientLerpSteps = FLIGHT_TICKS;
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, interpolationSteps, teleport);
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
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.attackInstanceId = tag.getInt("AttackInstance");
        this.attackStart = readVec3(tag, "Start");
        this.attackEnd = readVec3(tag, "End");
        this.attackForward = readVec3(tag, "Forward");
        if (this.attackForward.lengthSqr() <= 1.0E-6D) {
            this.attackForward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            this.attackForward = this.attackForward.normalize();
        }
        this.flightStarted = tag.getBoolean("FlightStarted");
        this.attackPerformed = tag.getBoolean("AttackPerformed");
        this.playerLockedTrailPattern = tag.getBoolean("PlayerLockedTrailPattern");
        this.nextTrailMovementIndex = tag.getInt("NextTrailMovementIndex");
        this.setAttackForward(this.attackForward);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putInt("AttackInstance", this.attackInstanceId);
        writeVec3(tag, "Start", this.attackStart);
        writeVec3(tag, "End", this.attackEnd);
        writeVec3(tag, "Forward", this.attackForward);
        tag.putBoolean("FlightStarted", this.flightStarted);
        tag.putBoolean("AttackPerformed", this.attackPerformed);
        tag.putBoolean("PlayerLockedTrailPattern", this.playerLockedTrailPattern);
        tag.putInt("NextTrailMovementIndex", this.nextTrailMovementIndex);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new SpawnSynchronizedAnimationController(
                this, "body", 0,
                state -> {
                    state.setAnimation(ATTACK_1_SLOW);
                    return PlayState.CONTINUE;
                }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    @Override
    public double getTick(Object relatedObject) {
        return this.entityAge(0.0F);
    }

    public float syncedYaw() {
        return this.entityData.get(DATA_YAW);
    }

    public float renderAlpha(float partialTick) {
        return 0.55F;
    }

    public int visualTrailPointCount() {
        return VISUAL_TRAIL_POINTS;
    }

    public Vec3 visualTrailPoint(int index) {
        if (!this.visualTrailInitialized) {
            this.resetVisualTrail(this.position().add(0.0D, VISUAL_TRAIL_Y_OFFSET, 0.0D));
        }
        int clamped = Mth.clamp(index, 0, VISUAL_TRAIL_POINTS - 1);
        if (clamped > 0) {
            return new Vec3(
                    (this.visualTrailX[clamped] + this.visualTrailX[clamped - 1]) * 0.5D,
                    (this.visualTrailY[clamped] + this.visualTrailY[clamped - 1]) * 0.5D,
                    (this.visualTrailZ[clamped] + this.visualTrailZ[clamped - 1]) * 0.5D);
        }
        return new Vec3(this.visualTrailX[0], this.visualTrailY[0], this.visualTrailZ[0]);
    }

    public void discardForSkillEnd() {
        if (!this.level().isClientSide) {
            StarFantasyVfx.clearWarningsForOwner(this);
            this.pendingTrailStrikes.clear();
        }
        this.discard();
    }

    private void beginFlight() {
        if (!(this.level() instanceof ServerLevel)) {
            return;
        }
        this.teleportTo(this.attackEnd.x, this.attackEnd.y, this.attackEnd.z);
        this.setOldPosAndRot();
        this.hasImpulse = true;
    }

    private void performRectangleHit(DeniaEntity owner) {
        Vec3 right = new Vec3(this.attackForward.z, 0.0D, -this.attackForward.x);
        double halfWidth = ATTACK_WIDTH * 0.5D;
        AABB area = new AABB(
                this.attackStart.x - ATTACK_LENGTH - ATTACK_WIDTH,
                this.attackStart.y - 0.5D,
                this.attackStart.z - ATTACK_LENGTH - ATTACK_WIDTH,
                this.attackStart.x + ATTACK_LENGTH + ATTACK_WIDTH,
                this.attackStart.y + ATTACK_HEIGHT,
                this.attackStart.z + ATTACK_LENGTH + ATTACK_WIDTH);
        for (LivingEntity target : this.level().getEntitiesOfClass(
                LivingEntity.class, area, owner::canDamageWithAttack)) {
            Vec3 offset = new Vec3(
                    target.getX() - this.attackStart.x, 0.0D, target.getZ() - this.attackStart.z);
            double forwardDistance = offset.dot(this.attackForward);
            double sideDistance = Math.abs(offset.dot(right));
            if (forwardDistance < 0.0D || forwardDistance > ATTACK_LENGTH || sideDistance > halfWidth) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(
                    target, owner.finalArtFixedDamageSource(target, false),
                    owner.scaledDamage(ATTACK_DAMAGE));
        }
    }

    private void spawnDueTrailWarnings(int age) {
        int currentMovementTick = age - FLIGHT_START_TICK + 1;
        int[] movementTicks = this.trailMovementTicks();
        while (this.nextTrailMovementIndex < movementTicks.length
                && movementTicks[this.nextTrailMovementIndex] <= currentMovementTick) {
            int movementTick = movementTicks[this.nextTrailMovementIndex++];
            this.spawnTrailWarning(movementTick, age);
        }
    }

    private void spawnTrailWarning(int movementTick, int age) {
        double progress = movementTick / (double) FLIGHT_TICKS;
        Vec3 center = this.attackStart.lerp(this.attackEnd, progress).add(0.0D, 0.06D, 0.0D);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this, center.subtract(0.0D, 0.06D, 0.0D), TRAIL_WARNING_TICKS, TRAIL_RADIUS, WarningColor.RED);
        this.pendingTrailStrikes.add(new PendingTrailStrike(
                center, age + TRAIL_WARNING_TICKS, movementTick));
    }

    private void tickPendingTrailStrikes(DeniaEntity owner) {
        for (int index = this.pendingTrailStrikes.size() - 1; index >= 0; index--) {
            PendingTrailStrike pending = this.pendingTrailStrikes.get(index);
            if (this.entityAgeTicks() < pending.hitAge) {
                continue;
            }
            if (pending.movementTick == this.trailMovementTicks()[0]) {
                owner.playFinalArtLaserHitSoundOnce();
            }
            this.performTrailStrike(owner, pending.center);
            this.pendingTrailStrikes.remove(index);
        }
    }

    private void performTrailStrike(DeniaEntity owner, Vec3 center) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        DeniaLaserEntity.spawn(
                level,
                owner,
                center.add(0.0D, 0.08D, 0.0D),
                new Vec3(0.0D, 1.0D, 0.0D),
                TRAIL_RADIUS * 2.0D,
                TRAIL_LASER_LENGTH,
                DeniaLaserEntity.DEFAULT_DURATION_TICKS);

        double radiusSqr = TRAIL_RADIUS * TRAIL_RADIUS;
        AABB area = new AABB(
                center.x - TRAIL_RADIUS, center.y - 0.25D, center.z - TRAIL_RADIUS,
                center.x + TRAIL_RADIUS, center.y + TRAIL_LASER_LENGTH, center.z + TRAIL_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, area, owner::canDamageWithAttack)) {
            double offsetX = target.getX() - center.x;
            double offsetZ = target.getZ() - center.z;
            if (offsetX * offsetX + offsetZ * offsetZ > radiusSqr) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(
                    target, owner.finalArtFixedDamageSource(target, true),
                    owner.scaledDamage(TRAIL_DAMAGE));
        }
    }

    private void playClawSound(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 home = owner.comboFinalArtHomePosition();
        level.playSound(null, home.x, home.y, home.z,
                LongHandAttack.LEFT.sound(),
                SoundSource.HOSTILE, 3.0F, 1.0F);
    }

    private int[] trailMovementTicks() {
        return this.playerLockedTrailPattern
                ? PLAYER_LOCKED_TRAIL_MOVEMENT_TICKS
                : HOME_LOCKED_TRAIL_MOVEMENT_TICKS;
    }

    private void playSummonSound(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 home = owner.comboFinalArtHomePosition();
        level.playSound(null, home.x, home.y, home.z,
                StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get(),
                SoundSource.HOSTILE, 3.0F, 1.0F);
    }

    private void spawnRectangleWarning() {
        StarFantasyVfx.groundRectangleWarning(
                this,
                this.attackStart.add(0.0D, 0.06D, 0.0D),
                WARNING_TICKS,
                ATTACK_WIDTH,
                ATTACK_LENGTH,
                this.syncedYaw(),
                RED_WARNING_COLOR,
                false,
                false);
    }

    private DeniaEntity liveOwner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(this.ownerUuid);
        return entity instanceof DeniaEntity denia && denia.isAlive() && !denia.isRemoved() ? denia : null;
    }

    private int entityAgeTicks() {
        return Mth.floor(this.entityAge(0.0F));
    }

    private double entityAge(float partialTick) {
        long startGameTime = this.entityData.get(DATA_START_GAME_TIME);
        if (startGameTime <= 0L) {
            return Math.max(0.0D, this.tickCount + partialTick);
        }
        return Math.max(0.0D, this.level().getGameTime() - startGameTime + partialTick);
    }

    private void tickClientInterpolation() {
        if (this.clientLerpSteps <= 0) {
            return;
        }
        double steps = this.clientLerpSteps;
        this.setPos(
                this.getX() + (this.clientLerpX - this.getX()) / steps,
                this.getY() + (this.clientLerpY - this.getY()) / steps,
                this.getZ() + (this.clientLerpZ - this.getZ()) / steps);
        this.clientLerpSteps--;
        if (this.clientLerpSteps <= 0) {
            this.setPos(this.clientLerpX, this.clientLerpY, this.clientLerpZ);
        }
    }

    private void resetVisualTrail(Vec3 position) {
        for (int index = 0; index < VISUAL_TRAIL_POINTS; index++) {
            this.visualTrailX[index] = position.x;
            this.visualTrailY[index] = position.y;
            this.visualTrailZ[index] = position.z;
        }
        this.visualTrailInitialized = true;
    }

    private void recordVisualTrail() {
        Vec3 point = new Vec3(
                Mth.lerp(0.5D, this.xOld, this.getX()),
                Mth.lerp(0.5D, this.yOld, this.getY()) + VISUAL_TRAIL_Y_OFFSET,
                Mth.lerp(0.5D, this.zOld, this.getZ()));
        if (!this.visualTrailInitialized
                || point.distanceToSqr(this.visualTrailX[0], this.visualTrailY[0], this.visualTrailZ[0])
                > VISUAL_TRAIL_RESET_DISTANCE_SQR) {
            this.resetVisualTrail(point);
            return;
        }
        for (int index = VISUAL_TRAIL_POINTS - 1; index > 0; index--) {
            this.visualTrailX[index] = this.visualTrailX[index - 1];
            this.visualTrailY[index] = this.visualTrailY[index - 1];
            this.visualTrailZ[index] = this.visualTrailZ[index - 1];
        }
        this.visualTrailX[0] = point.x;
        this.visualTrailY[0] = point.y;
        this.visualTrailZ[0] = point.z;
    }

    private void setAttackForward(Vec3 forward) {
        this.attackForward = forward.lengthSqr() > 1.0E-6D
                ? forward.normalize()
                : new Vec3(0.0D, 0.0D, 1.0D);
        float yaw = (float) (Mth.atan2(this.attackForward.z, this.attackForward.x) * Mth.RAD_TO_DEG) - 90.0F;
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

    private static void writeVec3(CompoundTag tag, String key, Vec3 value) {
        tag.putDouble(key + "X", value.x);
        tag.putDouble(key + "Y", value.y);
        tag.putDouble(key + "Z", value.z);
    }

    private static Vec3 readVec3(CompoundTag tag, String key) {
        return new Vec3(tag.getDouble(key + "X"), tag.getDouble(key + "Y"), tag.getDouble(key + "Z"));
    }

    private record PendingTrailStrike(Vec3 center, int hitAge, int movementTick) {
    }

    private static final class SpawnSynchronizedAnimationController
            extends AnimationController<DeniaFinalArtLongHandEntity> {
        private SpawnSynchronizedAnimationController(
                DeniaFinalArtLongHandEntity animatable,
                String name,
                int transitionLength,
                AnimationStateHandler<DeniaFinalArtLongHandEntity> stateHandler) {
            super(animatable, name, transitionLength, stateHandler);
        }

        @Override
        protected double adjustTick(double tick) {
            this.shouldResetTick = false;
            this.tickOffset = 0.0D;
            return ANIMATION_SPEED * Math.max(0.0D, tick);
        }
    }
}
