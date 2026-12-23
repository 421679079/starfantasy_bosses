package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

public final class DeniaLaserNetEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_FAN_YAW =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PRIMARY_PARALLEL_YAW =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SECONDARY_PARALLEL_YAW =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FAN_BURST_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PARALLEL_BURST_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SECONDARY_PARALLEL_DELAY_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PARALLEL_LAYER_COUNT =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PARALLEL_VISUAL_LAYER_COUNT =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PARALLEL_LINE_COUNT =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PARALLEL_HORIZONTAL_SPACING =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PARALLEL_VERTICAL_SPACING =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_BURST_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TRACKING_ENABLED =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_TRACKING_START_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TRACKING_WARNING_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_TRACKING_WARNING_RADIUS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_VERTICAL_PARALLEL_ENABLED =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_VERTICAL_PARALLEL_DELAY_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VERTICAL_PARALLEL_BURST_TICKS =
            SynchedEntityData.defineId(DeniaLaserNetEntity.class, EntityDataSerializers.INT);

    public static final int DEFAULT_COLOR = 21503;
    public static final int DEFAULT_WARNING_TICKS = 60;
    public static final int DEFAULT_BURST_TICKS = 16;
    public static final int PARALLEL_LAYER_COUNT = 18;
    public static final int PARALLEL_VISUAL_LAYER_COUNT = 12;
    public static final int PARALLEL_LINE_COUNT = 36;
    public static final double PARALLEL_HORIZONTAL_SPACING = 2.0D;
    public static final double PARALLEL_VERTICAL_SPACING = 2.0D;
    public static final double PARALLEL_LENGTH = 70.0D;
    public static final double VERTICAL_PARALLEL_LENGTH = 50.0D;
    public static final double VERTICAL_PARALLEL_BASE_Y_OFFSET = 0.0D;
    public static final double BASE_Y_OFFSET = 1.0D;
    public static final double FAN_BASE_Y_OFFSET = 1.0D;
    public static final int FAN_LINE_COUNT = 7;
    public static final double FAN_ANGLE_STEP_DEGREES = 15.0D;
    public static final int FAN_PITCH_STEPS = 12;
    public static final double FAN_PITCH_STEP_DEGREES = 15.0D;
    public static final double FAN_LENGTH = 140.0D;
    public static final double HIT_RADIUS = 0.1D;
    public static final float DAMAGE = 15.0F;
    public static final double LASER_SOUND_RADIUS = 40.0D;
    public static final double RENDER_DISTANCE = 128.0D;
    private static final int PHASE_2_TRACKING_START_TICKS = 5;
    private static final int PHASE_2_TRACKING_WARNING_TICKS = 55;
    private static final int PHASE_3_TRACKING_START_TICKS = 10;
    private static final int PHASE_3_TRACKING_WARNING_TICKS = 50;
    private static final int PHASE_3_VERTICAL_PARALLEL_DELAY_TICKS = 10;
    private static final int PHASE_3_VERTICAL_PARALLEL_BURST_TICKS = 60;
    public static final double TRACKING_WARNING_RADIUS = 4.0D;
    private static final double PHASE_3_TRACKING_WARNING_RADIUS = 6.0D;
    private static final double TRACKING_WARNING_SPEED = 0.1D;
    private static final int TRACKING_WARNING_ANCHOR_EXTRA_LIFETIME_TICKS = 8;
    private static final double TRACKING_LASER_LENGTH = 40.0D;
    private static final ParallelGrid PHASE_2_PARALLEL_GRID = new ParallelGrid(12, 8, 24, 3.0F, 1.5F);
    private static final ParallelGrid PHASE_3_PARALLEL_GRID = new ParallelGrid(18, 12, 36, 2.0F, 1.0F);

    private UUID ownerUuid;
    private UUID trackingTargetUuid;
    private int attackInstanceId;
    private Vec3 trackingCenter = Vec3.ZERO;
    private boolean trackingCenterInitialized;
    private boolean fanDamageDone;
    private boolean parallelDamageDone;
    private boolean trackingDamageDone;
    private boolean verticalParallelDamageDone;
    private boolean secondaryParallelSummonSoundPlayed;
    private boolean trackingGroupSummonSoundPlayed;
    private UUID trackingWarningAnchorUuid;
    private boolean trackingWarningVisualSpawned;

    public DeniaLaserNetEntity(EntityType<? extends DeniaLaserNetEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, DeniaEntity owner, Vec3 center, float yawDegrees) {
        spawnPhase1(level, owner, owner == null ? null : owner.getTarget(), center, yawDegrees);
    }

    public static void spawnPhase1(ServerLevel level, DeniaEntity owner, Vec3 center, float yawDegrees) {
        spawnPhase1(level, owner, owner == null ? null : owner.getTarget(), center, yawDegrees);
    }

    public static void spawnPhase1(ServerLevel level, DeniaEntity owner, LivingEntity target,
                                   Vec3 center, float yawDegrees) {
        spawnConfigured(level, owner, target, center, yawDegrees, yawDegrees, yawDegrees + 90.0F,
                PHASE_2_TRACKING_START_TICKS, 55, DEFAULT_WARNING_TICKS, false,
                PHASE_2_TRACKING_START_TICKS, PHASE_2_TRACKING_WARNING_TICKS,
                TRACKING_WARNING_RADIUS, false, 0, DEFAULT_WARNING_TICKS, PHASE_2_PARALLEL_GRID);
    }

    public static void spawnPhase2First(ServerLevel level, DeniaEntity owner, LivingEntity target,
                                        Vec3 center, float yawDegrees) {
        spawnPhase2Round(level, owner, target, center, yawDegrees);
    }

    public static void spawnPhase2Second(ServerLevel level, DeniaEntity owner, LivingEntity target,
                                         Vec3 center, float yawDegrees) {
        spawnPhase2Round(level, owner, target, center, yawDegrees);
    }

    private static void spawnPhase2Round(ServerLevel level, DeniaEntity owner, LivingEntity target,
                                         Vec3 center, float yawDegrees) {
        spawnConfigured(level, owner, target, center, yawDegrees, yawDegrees, yawDegrees + 90.0F,
                PHASE_2_TRACKING_START_TICKS, 55, DEFAULT_WARNING_TICKS, true,
                PHASE_2_TRACKING_START_TICKS, PHASE_2_TRACKING_WARNING_TICKS,
                TRACKING_WARNING_RADIUS, false, 0, DEFAULT_WARNING_TICKS, PHASE_2_PARALLEL_GRID);
    }

    public static void spawnPhase3Round(ServerLevel level, DeniaEntity owner, LivingEntity target,
                                        Vec3 center, float yawDegrees) {
        spawnConfigured(level, owner, target, center, yawDegrees, yawDegrees + 45.0F, yawDegrees - 45.0F,
                5, 50, 55, true, PHASE_3_TRACKING_START_TICKS, PHASE_3_TRACKING_WARNING_TICKS,
                PHASE_3_TRACKING_WARNING_RADIUS, true, PHASE_3_VERTICAL_PARALLEL_DELAY_TICKS,
                PHASE_3_VERTICAL_PARALLEL_BURST_TICKS, PHASE_3_PARALLEL_GRID);
    }

    private static void spawnConfigured(ServerLevel level, DeniaEntity owner, LivingEntity trackingTarget,
                                        Vec3 center, float fanYawDegrees, float primaryParallelYawDegrees,
                                        float secondaryParallelYawDegrees, int secondaryParallelDelayTicks,
                                        int fanBurstTicks, int parallelBurstTicks, boolean trackingEnabled,
                                        int trackingStartTicks, int trackingWarningTicks,
                                        double trackingWarningRadius,
                                        boolean verticalParallelEnabled, int verticalParallelDelayTicks,
                                        int verticalParallelBurstTicks, ParallelGrid parallelGrid) {
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            return;
        }
        DeniaLaserNetEntity net = new DeniaLaserNetEntity(StarFantasyBossEntityRegistry.DENIA_LASER_NET.get(), level);
        net.ownerUuid = owner.getUUID();
        net.trackingTargetUuid = trackingTarget == null ? null : trackingTarget.getUUID();
        net.attackInstanceId = owner.currentAttackInstanceId();
        net.setPos(center);
        net.trackingCenter = trackingTarget == null ? center : trackingTarget.position();
        net.trackingCenterInitialized = true;
        net.entityData.set(DATA_FAN_YAW, fanYawDegrees);
        net.entityData.set(DATA_PRIMARY_PARALLEL_YAW, primaryParallelYawDegrees);
        net.entityData.set(DATA_SECONDARY_PARALLEL_YAW, secondaryParallelYawDegrees);
        net.entityData.set(DATA_COLOR, DEFAULT_COLOR);
        net.entityData.set(DATA_FAN_BURST_TICKS, Math.max(1, fanBurstTicks));
        net.entityData.set(DATA_PARALLEL_BURST_TICKS, Math.max(1, parallelBurstTicks));
        net.entityData.set(DATA_SECONDARY_PARALLEL_DELAY_TICKS, secondaryParallelDelayTicks);
        net.entityData.set(DATA_PARALLEL_LAYER_COUNT, Math.max(1, parallelGrid.logicalLayerCount()));
        net.entityData.set(DATA_PARALLEL_VISUAL_LAYER_COUNT, Math.max(1, parallelGrid.visualLayerCount()));
        net.entityData.set(DATA_PARALLEL_LINE_COUNT, Math.max(1, parallelGrid.lineCount()));
        net.entityData.set(DATA_PARALLEL_HORIZONTAL_SPACING, Math.max(0.1F, parallelGrid.horizontalSpacing()));
        net.entityData.set(DATA_PARALLEL_VERTICAL_SPACING, Math.max(0.1F, parallelGrid.verticalSpacing()));
        net.entityData.set(DATA_BURST_TICKS, DEFAULT_BURST_TICKS);
        net.entityData.set(DATA_TRACKING_ENABLED, trackingEnabled);
        net.entityData.set(DATA_TRACKING_START_TICKS, Math.max(0, trackingStartTicks));
        net.entityData.set(DATA_TRACKING_WARNING_TICKS, Math.max(1, trackingWarningTicks));
        net.entityData.set(DATA_TRACKING_WARNING_RADIUS, (float) Math.max(0.1D, trackingWarningRadius));
        net.entityData.set(DATA_VERTICAL_PARALLEL_ENABLED, verticalParallelEnabled);
        net.entityData.set(DATA_VERTICAL_PARALLEL_DELAY_TICKS, Math.max(0, verticalParallelDelayTicks));
        net.entityData.set(DATA_VERTICAL_PARALLEL_BURST_TICKS, Math.max(1, verticalParallelBurstTicks));
        level.addFreshEntity(net);
        net.playLaserSummonSound(center);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FAN_YAW, 0.0F);
        this.entityData.define(DATA_PRIMARY_PARALLEL_YAW, 0.0F);
        this.entityData.define(DATA_SECONDARY_PARALLEL_YAW, 0.0F);
        this.entityData.define(DATA_COLOR, DEFAULT_COLOR);
        this.entityData.define(DATA_FAN_BURST_TICKS, DEFAULT_WARNING_TICKS);
        this.entityData.define(DATA_PARALLEL_BURST_TICKS, DEFAULT_WARNING_TICKS);
        this.entityData.define(DATA_SECONDARY_PARALLEL_DELAY_TICKS, -1);
        this.entityData.define(DATA_PARALLEL_LAYER_COUNT, PARALLEL_LAYER_COUNT);
        this.entityData.define(DATA_PARALLEL_VISUAL_LAYER_COUNT, PARALLEL_VISUAL_LAYER_COUNT);
        this.entityData.define(DATA_PARALLEL_LINE_COUNT, PARALLEL_LINE_COUNT);
        this.entityData.define(DATA_PARALLEL_HORIZONTAL_SPACING, (float) PARALLEL_HORIZONTAL_SPACING);
        this.entityData.define(DATA_PARALLEL_VERTICAL_SPACING, (float) PARALLEL_VERTICAL_SPACING);
        this.entityData.define(DATA_BURST_TICKS, DEFAULT_BURST_TICKS);
        this.entityData.define(DATA_TRACKING_ENABLED, false);
        this.entityData.define(DATA_TRACKING_START_TICKS, PHASE_2_TRACKING_START_TICKS);
        this.entityData.define(DATA_TRACKING_WARNING_TICKS, PHASE_2_TRACKING_WARNING_TICKS);
        this.entityData.define(DATA_TRACKING_WARNING_RADIUS, (float) TRACKING_WARNING_RADIUS);
        this.entityData.define(DATA_VERTICAL_PARALLEL_ENABLED, false);
        this.entityData.define(DATA_VERTICAL_PARALLEL_DELAY_TICKS, 0);
        this.entityData.define(DATA_VERTICAL_PARALLEL_BURST_TICKS, DEFAULT_WARNING_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);

        if (!this.level().isClientSide) {
            DeniaEntity owner = this.owner();
            if (owner == null || !owner.isAlive() || owner.isRemoved()
                    || owner.isAttackInstanceInterrupted(this.attackInstanceId)) {
                this.discardTrackingWarningAnchor();
                this.discard();
                return;
            }
            this.tickTrackingWarning();
            this.tickDelayedLaserSummonSounds();
            this.tickLaserBursts();
        }

        if (this.tickCount >= this.durationTicks()) {
            this.discardTrackingWarningAnchor();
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
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double radius = RENDER_DISTANCE;
        return new AABB(
                this.getX() - radius,
                this.getY() - radius,
                this.getZ() - radius,
                this.getX() + radius,
                this.getY() + radius,
                this.getZ() + radius
        );
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_FAN_YAW, tag.contains("FanYaw") ? tag.getFloat("FanYaw") : tag.getFloat("Yaw"));
        this.entityData.set(DATA_PRIMARY_PARALLEL_YAW, tag.contains("PrimaryParallelYaw")
                ? tag.getFloat("PrimaryParallelYaw")
                : this.baseYawDegrees());
        this.entityData.set(DATA_SECONDARY_PARALLEL_YAW, tag.getFloat("SecondaryParallelYaw"));
        this.entityData.set(DATA_COLOR, tag.contains("Color") ? tag.getInt("Color") : DEFAULT_COLOR);
        this.entityData.set(DATA_FAN_BURST_TICKS, tag.contains("FanBurstTicks")
                ? Math.max(1, tag.getInt("FanBurstTicks"))
                : DEFAULT_WARNING_TICKS);
        this.entityData.set(DATA_PARALLEL_BURST_TICKS, tag.contains("ParallelBurstTicks")
                ? Math.max(1, tag.getInt("ParallelBurstTicks"))
                : DEFAULT_WARNING_TICKS);
        this.entityData.set(DATA_SECONDARY_PARALLEL_DELAY_TICKS, tag.contains("SecondaryParallelDelayTicks")
                ? tag.getInt("SecondaryParallelDelayTicks")
                : -1);
        this.entityData.set(DATA_PARALLEL_LAYER_COUNT, tag.contains("ParallelLayerCount")
                ? Math.max(1, tag.getInt("ParallelLayerCount"))
                : PARALLEL_LAYER_COUNT);
        this.entityData.set(DATA_PARALLEL_VISUAL_LAYER_COUNT, tag.contains("ParallelVisualLayerCount")
                ? Math.max(1, tag.getInt("ParallelVisualLayerCount"))
                : Math.min(this.parallelLayerCount(), PARALLEL_VISUAL_LAYER_COUNT));
        this.entityData.set(DATA_PARALLEL_LINE_COUNT, tag.contains("ParallelLineCount")
                ? Math.max(1, tag.getInt("ParallelLineCount"))
                : PARALLEL_LINE_COUNT);
        this.entityData.set(DATA_PARALLEL_HORIZONTAL_SPACING, tag.contains("ParallelHorizontalSpacing")
                ? Math.max(0.1F, tag.getFloat("ParallelHorizontalSpacing"))
                : (float) PARALLEL_HORIZONTAL_SPACING);
        this.entityData.set(DATA_PARALLEL_VERTICAL_SPACING, tag.contains("ParallelVerticalSpacing")
                ? Math.max(0.1F, tag.getFloat("ParallelVerticalSpacing"))
                : (float) PARALLEL_VERTICAL_SPACING);
        this.entityData.set(DATA_BURST_TICKS, tag.contains("BurstTicks")
                ? Math.max(1, tag.getInt("BurstTicks"))
                : DEFAULT_BURST_TICKS);
        this.entityData.set(DATA_TRACKING_ENABLED, tag.getBoolean("TrackingEnabled"));
        this.entityData.set(DATA_TRACKING_START_TICKS, tag.contains("TrackingStartTicks")
                ? Math.max(0, tag.getInt("TrackingStartTicks"))
                : PHASE_2_TRACKING_START_TICKS);
        this.entityData.set(DATA_TRACKING_WARNING_TICKS, tag.contains("TrackingWarningTicks")
                ? Math.max(1, tag.getInt("TrackingWarningTicks"))
                : PHASE_2_TRACKING_WARNING_TICKS);
        this.entityData.set(DATA_TRACKING_WARNING_RADIUS, tag.contains("TrackingWarningRadius")
                ? Math.max(0.1F, tag.getFloat("TrackingWarningRadius"))
                : (float) TRACKING_WARNING_RADIUS);
        this.entityData.set(DATA_VERTICAL_PARALLEL_ENABLED, tag.getBoolean("VerticalParallelEnabled"));
        this.entityData.set(DATA_VERTICAL_PARALLEL_DELAY_TICKS, tag.contains("VerticalParallelDelayTicks")
                ? Math.max(0, tag.getInt("VerticalParallelDelayTicks"))
                : 0);
        this.entityData.set(DATA_VERTICAL_PARALLEL_BURST_TICKS, tag.contains("VerticalParallelBurstTicks")
                ? Math.max(1, tag.getInt("VerticalParallelBurstTicks"))
                : DEFAULT_WARNING_TICKS);
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        if (tag.hasUUID("TrackingTarget")) {
            this.trackingTargetUuid = tag.getUUID("TrackingTarget");
        }
        this.attackInstanceId = tag.getInt("AttackInstanceId");
        if (tag.contains("TrackingCenterX")) {
            this.trackingCenter = new Vec3(
                    tag.getDouble("TrackingCenterX"),
                    tag.getDouble("TrackingCenterY"),
                    tag.getDouble("TrackingCenterZ")
            );
            this.trackingCenterInitialized = true;
        }
        this.fanDamageDone = tag.getBoolean("FanDamageDone");
        this.parallelDamageDone = tag.getBoolean("ParallelDamageDone");
        this.trackingDamageDone = tag.getBoolean("TrackingDamageDone");
        this.verticalParallelDamageDone = tag.getBoolean("VerticalParallelDamageDone");
        this.secondaryParallelSummonSoundPlayed = tag.getBoolean("SecondaryParallelSummonSoundPlayed");
        this.trackingGroupSummonSoundPlayed = tag.getBoolean("TrackingGroupSummonSoundPlayed");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("FanYaw", this.baseYawDegrees());
        tag.putFloat("PrimaryParallelYaw", this.primaryParallelYawDegrees());
        tag.putFloat("SecondaryParallelYaw", this.secondaryParallelYawDegrees());
        tag.putInt("Color", this.color());
        tag.putInt("FanBurstTicks", this.fanBurstTicks());
        tag.putInt("ParallelBurstTicks", this.parallelBurstTicks());
        tag.putInt("SecondaryParallelDelayTicks", this.secondaryParallelDelayTicks());
        tag.putInt("ParallelLayerCount", this.parallelLayerCount());
        tag.putInt("ParallelVisualLayerCount", this.parallelVisualLayerCount());
        tag.putInt("ParallelLineCount", this.parallelLineCount());
        tag.putFloat("ParallelHorizontalSpacing", (float) this.parallelHorizontalSpacing());
        tag.putFloat("ParallelVerticalSpacing", (float) this.parallelVerticalSpacing());
        tag.putInt("BurstTicks", this.burstTicks());
        tag.putBoolean("TrackingEnabled", this.hasTrackingLaser());
        tag.putInt("TrackingStartTicks", this.trackingStartTicks());
        tag.putInt("TrackingWarningTicks", this.trackingWarningTicks());
        tag.putFloat("TrackingWarningRadius", (float) this.trackingWarningRadius());
        tag.putBoolean("VerticalParallelEnabled", this.hasVerticalParallelLasers());
        tag.putInt("VerticalParallelDelayTicks", this.verticalParallelDelayTicks());
        tag.putInt("VerticalParallelBurstTicks", this.verticalParallelBurstTicks());
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        if (this.trackingTargetUuid != null) {
            tag.putUUID("TrackingTarget", this.trackingTargetUuid);
        }
        tag.putInt("AttackInstanceId", this.attackInstanceId);
        tag.putDouble("TrackingCenterX", this.trackingCenter.x);
        tag.putDouble("TrackingCenterY", this.trackingCenter.y);
        tag.putDouble("TrackingCenterZ", this.trackingCenter.z);
        tag.putBoolean("FanDamageDone", this.fanDamageDone);
        tag.putBoolean("ParallelDamageDone", this.parallelDamageDone);
        tag.putBoolean("TrackingDamageDone", this.trackingDamageDone);
        tag.putBoolean("VerticalParallelDamageDone", this.verticalParallelDamageDone);
        tag.putBoolean("SecondaryParallelSummonSoundPlayed", this.secondaryParallelSummonSoundPlayed);
        tag.putBoolean("TrackingGroupSummonSoundPlayed", this.trackingGroupSummonSoundPlayed);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public float baseYawDegrees() {
        return this.entityData.get(DATA_FAN_YAW);
    }

    public float primaryParallelYawDegrees() {
        return this.entityData.get(DATA_PRIMARY_PARALLEL_YAW);
    }

    public float secondaryParallelYawDegrees() {
        return this.entityData.get(DATA_SECONDARY_PARALLEL_YAW);
    }

    public int color() {
        return this.entityData.get(DATA_COLOR);
    }

    public int fanBurstTicks() {
        return Math.max(1, this.entityData.get(DATA_FAN_BURST_TICKS));
    }

    public int parallelBurstTicks() {
        return Math.max(1, this.entityData.get(DATA_PARALLEL_BURST_TICKS));
    }

    public int secondaryParallelDelayTicks() {
        return this.entityData.get(DATA_SECONDARY_PARALLEL_DELAY_TICKS);
    }

    public boolean hasSecondaryParallel() {
        return this.secondaryParallelDelayTicks() >= 0;
    }

    public int parallelLayerCount() {
        return Math.max(1, this.entityData.get(DATA_PARALLEL_LAYER_COUNT));
    }

    public int parallelVisualLayerCount() {
        return Math.max(1, this.entityData.get(DATA_PARALLEL_VISUAL_LAYER_COUNT));
    }

    public int parallelLineCount() {
        return Math.max(1, this.entityData.get(DATA_PARALLEL_LINE_COUNT));
    }

    public double parallelHorizontalSpacing() {
        return Math.max(0.1D, this.entityData.get(DATA_PARALLEL_HORIZONTAL_SPACING));
    }

    public double parallelVerticalSpacing() {
        return Math.max(0.1D, this.entityData.get(DATA_PARALLEL_VERTICAL_SPACING));
    }

    public int burstTicks() {
        return Math.max(1, this.entityData.get(DATA_BURST_TICKS));
    }

    public boolean hasTrackingLaser() {
        return this.entityData.get(DATA_TRACKING_ENABLED);
    }

    public int trackingStartTicks() {
        return Math.max(0, this.entityData.get(DATA_TRACKING_START_TICKS));
    }

    public int trackingWarningTicks() {
        return Math.max(1, this.entityData.get(DATA_TRACKING_WARNING_TICKS));
    }

    public double trackingWarningRadius() {
        return Math.max(0.1D, this.entityData.get(DATA_TRACKING_WARNING_RADIUS));
    }

    public int trackingBurstTicks() {
        return this.trackingStartTicks() + this.trackingWarningTicks();
    }

    public boolean hasVerticalParallelLasers() {
        return this.entityData.get(DATA_VERTICAL_PARALLEL_ENABLED);
    }

    public int verticalParallelDelayTicks() {
        return Math.max(0, this.entityData.get(DATA_VERTICAL_PARALLEL_DELAY_TICKS));
    }

    public int verticalParallelBurstTicks() {
        return Math.max(1, this.entityData.get(DATA_VERTICAL_PARALLEL_BURST_TICKS));
    }

    public int durationTicks() {
        return this.finalBurstTick() + this.burstTicks();
    }

    public int finalBurstTick() {
        int finalBurstTick = Math.max(this.fanBurstTicks(), this.parallelBurstTicks());
        if (this.hasTrackingLaser()) {
            finalBurstTick = Math.max(finalBurstTick, this.trackingBurstTicks());
        }
        if (this.hasVerticalParallelLasers()) {
            finalBurstTick = Math.max(finalBurstTick, this.verticalParallelBurstTicks());
        }
        return finalBurstTick;
    }

    private void tickDelayedLaserSummonSounds() {
        boolean playedThisTick = false;
        if (this.hasSecondaryParallel()
                && !this.secondaryParallelSummonSoundPlayed
                && this.secondaryParallelDelayTicks() > 0
                && this.tickCount >= this.secondaryParallelDelayTicks()) {
            this.playLaserSummonSound(this.position());
            this.secondaryParallelSummonSoundPlayed = true;
            playedThisTick = true;
        }

        int specialStartTick = this.specialLaserGroupStartTicks();
        if (!this.trackingGroupSummonSoundPlayed
                && specialStartTick > 0
                && this.tickCount >= specialStartTick) {
            if (!playedThisTick) {
                this.ensureTrackingCenter();
                this.playLaserSummonSound(this.hasTrackingLaser() ? this.trackingCenter : this.position());
            }
            this.trackingGroupSummonSoundPlayed = true;
        }
    }

    private int specialLaserGroupStartTicks() {
        int startTick = Integer.MAX_VALUE;
        if (this.hasTrackingLaser()) {
            startTick = Math.min(startTick, this.trackingStartTicks());
        }
        if (this.hasVerticalParallelLasers()) {
            startTick = Math.min(startTick, this.verticalParallelDelayTicks());
        }
        return startTick == Integer.MAX_VALUE ? -1 : startTick;
    }

    private void tickTrackingWarning() {
        if (!this.hasTrackingLaser()
                || this.tickCount < this.trackingStartTicks()
                || this.tickCount >= this.trackingBurstTicks()) {
            return;
        }

        this.ensureTrackingCenter();
        LivingEntity target = this.trackingTarget();
        if (target != null && target.isAlive()) {
            if (!this.trackingWarningVisualSpawned) {
                this.trackingCenter = this.groundCenterAt(target.getX(), target.getZ(), target.getY());
            } else {
                Vec3 toTarget = new Vec3(target.getX() - this.trackingCenter.x, 0.0D,
                        target.getZ() - this.trackingCenter.z);
                double distance = toTarget.length();
                if (distance > 1.0E-4D) {
                    double step = Math.min(TRACKING_WARNING_SPEED, distance);
                    this.trackingCenter = this.trackingCenter.add(toTarget.normalize().scale(step));
                }
                this.trackingCenter = this.groundCenterAt(
                        this.trackingCenter.x, this.trackingCenter.z, target.getY());
            }
        }

        this.ensureTrackingGroundWarningVisual();
        this.moveTrackingWarningAnchor();
    }

    private void tickLaserBursts() {
        boolean fanDue = !this.fanDamageDone && this.tickCount >= this.fanBurstTicks();
        boolean parallelDue = !this.parallelDamageDone && this.tickCount >= this.parallelBurstTicks();
        boolean trackingDue = this.hasTrackingLaser()
                && !this.trackingDamageDone
                && this.tickCount >= this.trackingBurstTicks();
        boolean verticalParallelDue = this.hasVerticalParallelLasers()
                && !this.verticalParallelDamageDone
                && this.tickCount >= this.verticalParallelBurstTicks();
        if (!fanDue && !parallelDue && !trackingDue && !verticalParallelDue) {
            return;
        }

        if (trackingDue) {
            this.ensureTrackingCenter();
            this.spawnTrackingLaserVisual();
        }
        if (fanDue || parallelDue || verticalParallelDue) {
            this.playLaserHitSoundForNearbyPlayers(this.position());
        }
        if (trackingDue) {
            this.playLaserHitSoundForNearbyPlayers(this.trackingCenter);
        }

        this.damageLaserBurst(fanDue, parallelDue, trackingDue, verticalParallelDue);
        this.fanDamageDone |= fanDue;
        this.parallelDamageDone |= parallelDue;
        this.trackingDamageDone |= trackingDue;
        this.verticalParallelDamageDone |= verticalParallelDue;
    }

    private void spawnTrackingLaserVisual() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        DeniaEntity owner = this.owner();
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            return;
        }
        DeniaLaserEntity.spawn(level, owner, this.trackingCenter.add(0.0D, 0.08D, 0.0D),
                new Vec3(0.0D, 1.0D, 0.0D),
                this.trackingWarningRadius() * 2.0D, TRACKING_LASER_LENGTH,
                DeniaLaserEntity.DEFAULT_DURATION_TICKS, DeniaLaserEntity.OPAQUE_ALPHA);
    }

    private void damageLaserBurst(boolean includeFan, boolean includeParallel,
                                  boolean includeTracking, boolean includeVerticalParallel) {
        DeniaEntity owner = this.owner();
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            return;
        }
        double topParallelOffset = BASE_Y_OFFSET + (this.parallelLayerCount() - 1) * this.parallelVerticalSpacing();
        double reach = Math.max(PARALLEL_LENGTH, FAN_LENGTH) * 0.5D
                + Math.max(Math.max(Math.max(FAN_BASE_Y_OFFSET, topParallelOffset), TRACKING_LASER_LENGTH),
                VERTICAL_PARALLEL_LENGTH)
                + this.trackingWarningRadius() + HIT_RADIUS + 2.0D;
        AABB area = new AABB(
                this.getX() - reach,
                this.getY() - reach,
                this.getZ() - reach,
                this.getX() + reach,
                this.getY() + reach,
                this.getZ() + reach
        );

        for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, area,
                target -> this.canDamageTarget(owner, target))) {
            boolean hit = false;
            if (includeFan && this.isHitByFanLasers(entity)) {
                hit = true;
            }
            if (!hit && includeParallel && this.isHitByParallelLasers(entity)) {
                hit = true;
            }
            if (!hit && includeTracking && this.isHitByTrackingLaser(entity)) {
                hit = true;
            }
            if (!hit && includeVerticalParallel && this.isHitByVerticalParallelLasers(entity)) {
                hit = true;
            }
            if (!hit) {
                continue;
            }

            float damage = owner.scaledDamage(DAMAGE);
            entity.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(entity, this.damageSources().fellOutOfWorld(), damage);
        }
    }

    private boolean isHitByParallelLasers(LivingEntity entity) {
        if (!this.intersectsParallelHeight(entity)) {
            return false;
        }

        AABB box = entity.getBoundingBox();
        if (this.boxHitsParallelSet(box, this.primaryParallelYawDegrees())) {
            return true;
        }
        return this.hasSecondaryParallel()
                && this.secondaryParallelDelayTicks() <= this.parallelBurstTicks()
                && this.boxHitsParallelSet(box, this.secondaryParallelYawDegrees());
    }

    private boolean intersectsParallelHeight(LivingEntity entity) {
        double minY = this.getY() + BASE_Y_OFFSET - HIT_RADIUS;
        double maxY = this.getY() + BASE_Y_OFFSET
                + (this.parallelLayerCount() - 1) * this.parallelVerticalSpacing()
                + HIT_RADIUS;
        AABB box = entity.getBoundingBox();
        return box.maxY >= minY && box.minY <= maxY;
    }

    private boolean boxHitsParallelSet(AABB box, float yawDegrees) {
        Vec3 center = new Vec3(this.getX(), 0.0D, this.getZ());
        Vec3 forward = horizontalForward(yawDegrees);
        Vec3 right = horizontalRight(forward);
        AABB horizontalBox = new AABB(box.minX, 0.0D, box.minZ, box.maxX, 0.0D, box.maxZ);
        for (int line = 0; line < this.parallelLineCount(); line++) {
            double sideOffset = this.parallelOffset(line);
            Vec3 lineCenter = center.add(right.scale(sideOffset));
            if (this.boxHitsSegment(horizontalBox, lineCenter, forward, PARALLEL_LENGTH)) {
                return true;
            }
        }
        return false;
    }

    private boolean isHitByVerticalParallelLasers(LivingEntity entity) {
        if (!this.hasVerticalParallelLasers() || !this.intersectsVerticalParallelHeight(entity)) {
            return false;
        }

        AABB box = entity.getBoundingBox();
        Vec3 primaryForward = horizontalForward(this.primaryParallelYawDegrees());
        Vec3 secondaryForward = horizontalForward(this.secondaryParallelYawDegrees());
        Vec3 primaryRight = horizontalRight(primaryForward);
        Vec3 secondaryRight = horizontalRight(secondaryForward);
        Vec3 verticalDirection = new Vec3(0.0D, 1.0D, 0.0D);
        for (int primaryLine = 0; primaryLine < this.parallelLineCount(); primaryLine++) {
            double primaryOffset = this.parallelOffset(primaryLine);
            for (int secondaryLine = 0; secondaryLine < this.parallelLineCount(); secondaryLine++) {
                double secondaryOffset = this.parallelOffset(secondaryLine);
                Vec3 intersection = horizontalIntersectionForOffsets(primaryOffset, secondaryOffset,
                        primaryRight, secondaryRight);
                if (intersection == null
                        || Math.abs(intersection.dot(primaryForward)) > PARALLEL_LENGTH * 0.5D + HIT_RADIUS
                        || Math.abs(intersection.dot(secondaryForward)) > PARALLEL_LENGTH * 0.5D + HIT_RADIUS) {
                    continue;
                }

                Vec3 beamCenter = new Vec3(
                        this.getX() + intersection.x,
                        this.getY() + VERTICAL_PARALLEL_BASE_Y_OFFSET + VERTICAL_PARALLEL_LENGTH * 0.5D,
                        this.getZ() + intersection.z);
                if (this.boxHitsSegment(box, beamCenter, verticalDirection, VERTICAL_PARALLEL_LENGTH)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean intersectsVerticalParallelHeight(LivingEntity entity) {
        double minY = this.getY() + VERTICAL_PARALLEL_BASE_Y_OFFSET - HIT_RADIUS;
        double maxY = this.getY() + VERTICAL_PARALLEL_BASE_Y_OFFSET
                + VERTICAL_PARALLEL_LENGTH
                + HIT_RADIUS;
        AABB box = entity.getBoundingBox();
        return box.maxY >= minY && box.minY <= maxY;
    }

    private double parallelOffset(int lineIndex) {
        return (lineIndex - (this.parallelLineCount() - 1) * 0.5D) * this.parallelHorizontalSpacing();
    }

    private boolean isHitByFanLasers(LivingEntity entity) {
        AABB box = entity.getBoundingBox();
        Vec3 center = this.position();
        Vec3 fanCenter = center.add(0.0D, FAN_BASE_Y_OFFSET, 0.0D);
        for (int pitchIndex = 0; pitchIndex < FAN_PITCH_STEPS; pitchIndex++) {
            double pitchRadians = Math.toRadians(pitchIndex * FAN_PITCH_STEP_DEGREES);
            double horizontalScale = Math.cos(pitchRadians);
            double verticalScale = Math.sin(pitchRadians);
            for (int line = 0; line < FAN_LINE_COUNT; line++) {
                double yaw = this.baseYawDegrees()
                        + (line - (FAN_LINE_COUNT - 1) * 0.5D) * FAN_ANGLE_STEP_DEGREES;
                Vec3 horizontal = horizontalForward((float) yaw);
                Vec3 direction = new Vec3(
                        horizontal.x * horizontalScale,
                        verticalScale,
                        horizontal.z * horizontalScale
                );
                if (this.boxHitsSegment(box, fanCenter, direction, FAN_LENGTH)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean isHitByTrackingLaser(LivingEntity entity) {
        this.ensureTrackingCenter();
        AABB box = entity.getBoundingBox();
        double dx = distanceToRange(this.trackingCenter.x, box.minX, box.maxX);
        double dz = distanceToRange(this.trackingCenter.z, box.minZ, box.maxZ);
        double radius = this.trackingWarningRadius();
        return dx * dx + dz * dz <= radius * radius
                && box.maxY >= this.trackingCenter.y - 0.25D
                && box.minY <= this.trackingCenter.y + TRACKING_LASER_LENGTH;
    }

    private boolean boxHitsSegment(AABB box, Vec3 center, Vec3 direction, double length) {
        if (direction.lengthSqr() <= 1.0E-6D) {
            return false;
        }

        Vec3 normalized = direction.normalize();
        Vec3 start = center.subtract(normalized.scale(length * 0.5D));
        Vec3 end = center.add(normalized.scale(length * 0.5D));
        AABB hitBox = box.inflate(HIT_RADIUS);
        return hitBox.contains(start) || hitBox.contains(end) || hitBox.clip(start, end).isPresent();
    }

    private static double distanceToRange(double value, double min, double max) {
        if (value < min) {
            return min - value;
        }
        return value > max ? value - max : 0.0D;
    }

    private boolean canDamageTarget(DeniaEntity owner, LivingEntity target) {
        return owner != null && owner.isAlive() && !owner.isRemoved() && owner.canDamageWithAttack(target);
    }

    private DeniaEntity owner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }

        Entity entity = level.getEntity(this.ownerUuid);
        return entity instanceof DeniaEntity denia ? denia : null;
    }

    private LivingEntity trackingTarget() {
        if (this.trackingTargetUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }

        Entity entity = level.getEntity(this.trackingTargetUuid);
        return entity instanceof LivingEntity living ? living : null;
    }

    private void ensureTrackingCenter() {
        if (this.trackingCenterInitialized) {
            return;
        }

        this.trackingCenter = this.position();
        this.trackingCenterInitialized = true;
    }

    private void ensureTrackingGroundWarningVisual() {
        if (this.trackingWarningVisualSpawned || !(this.level() instanceof ServerLevel level)) {
            return;
        }

        int remainingTicks = this.trackingBurstTicks() - this.tickCount;
        if (remainingTicks <= 0) {
            return;
        }

        DeniaTrackingWarningAnchorEntity anchor = DeniaTrackingWarningAnchorEntity.spawn(level, this.trackingCenter,
                remainingTicks + TRACKING_WARNING_ANCHOR_EXTRA_LIFETIME_TICKS);
        this.trackingWarningAnchorUuid = anchor.getUUID();
        this.trackingWarningVisualSpawned = true;
        StarFantasyVfx.blueGroundWarningCircleTrackingGround(anchor, remainingTicks, this.trackingWarningRadius());
    }

    private void moveTrackingWarningAnchor() {
        DeniaTrackingWarningAnchorEntity anchor = this.trackingWarningAnchor();
        if (anchor != null && anchor.isAlive()) {
            anchor.moveAnchorTo(this.trackingCenter);
        }
    }

    private DeniaTrackingWarningAnchorEntity trackingWarningAnchor() {
        if (this.trackingWarningAnchorUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }

        Entity entity = level.getEntity(this.trackingWarningAnchorUuid);
        return entity instanceof DeniaTrackingWarningAnchorEntity anchor ? anchor : null;
    }

    private void discardTrackingWarningAnchor() {
        DeniaTrackingWarningAnchorEntity anchor = this.trackingWarningAnchor();
        if (anchor != null && anchor.isAlive()) {
            anchor.discard();
        }
        this.trackingWarningAnchorUuid = null;
    }

    private Vec3 groundCenterAt(double x, double z, double nearY) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        int startY = Math.min(this.level().getMaxBuildHeight() - 1, Mth.floor(nearY) + 4);
        int minY = this.level().getMinBuildHeight() + 1;
        for (int y = startY; y >= minY; --y) {
            BlockPos feet = new BlockPos(blockX, y, blockZ);
            if (this.level().getBlockState(feet.below()).isFaceSturdy(this.level(), feet.below(), Direction.UP)
                    && !this.level().getBlockState(feet).blocksMotion()) {
                return new Vec3(x, y, z);
            }
        }
        return new Vec3(x, nearY, z);
    }

    private void playLaserSummonSound(Vec3 center) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get(),
                SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    private void playLaserHitSoundForNearbyPlayers(Vec3 center) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        double maxDistanceSqr = LASER_SOUND_RADIUS * LASER_SOUND_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(center) <= maxDistanceSqr) {
                player.playNotifySound(StarFantasyBossSoundRegistry.DENIA_LASER_HIT.get(),
                        SoundSource.HOSTILE, 1.0F, 1.0F);
            }
        }
    }

    public static Vec3 horizontalForward(float yawDegrees) {
        double radians = Math.toRadians(yawDegrees);
        Vec3 forward = new Vec3(Math.cos(radians), 0.0D, Math.sin(radians));
        return forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
    }

    public static Vec3 horizontalRight(Vec3 forward) {
        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        return right.lengthSqr() > 1.0E-6D ? right.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    public static Vec3 horizontalIntersectionForOffsets(double firstOffset, double secondOffset,
                                                        Vec3 firstRight, Vec3 secondRight) {
        double determinant = firstRight.x * secondRight.z - firstRight.z * secondRight.x;
        if (Math.abs(determinant) <= 1.0E-6D) {
            return null;
        }

        double x = (firstOffset * secondRight.z - firstRight.z * secondOffset) / determinant;
        double z = (firstRight.x * secondOffset - firstOffset * secondRight.x) / determinant;
        return new Vec3(x, 0.0D, z);
    }

    private record ParallelGrid(int logicalLayerCount, int visualLayerCount, int lineCount,
                                float horizontalSpacing, float verticalSpacing) {
    }
}
