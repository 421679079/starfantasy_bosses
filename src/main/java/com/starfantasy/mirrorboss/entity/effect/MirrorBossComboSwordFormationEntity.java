package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class MirrorBossComboSwordFormationEntity extends Entity {
    public static final int TYPE_AIM_RING = 0;
    public static final int TYPE_DOWN_RING = 1;
    public static final int TYPE_GIANT = 2;
    public static final int TYPE_STORM = 3;
    public static final int TYPE_GIANT_X_DRIVE = 4;

    public static final int STATE_FORMING = 0;
    public static final int STATE_FROZEN = 1;
    public static final int STATE_LAUNCHED = 2;
    public static final int STATE_DROPPING = 3;
    public static final int STATE_FADING = 4;

    private static final double MIN_RENDER_DISTANCE = 128.0D;
    private static final double CULLING_PADDING = 48.0D;
    private static final double FROZEN_ROTATION_SPEED_MULTIPLIER = 0.5D;
    private static final double FROZEN_ROTATION_SLOWDOWN_TICKS = 20.0D;
    private static final int GIANT_X_DRIVE_BLADE_COUNT = 2;
    private static final int GIANT_X_DRIVE_SECOND_BLADE_DELAY_TICKS = 10;
    private static final int GIANT_X_DRIVE_GROW_TICKS = 10;
    private static final float GIANT_X_DRIVE_VISUAL_SCALE = 0.84F;
    private static final double GIANT_X_DRIVE_START_Y_ADJUSTMENT = -5.0D;
    private static final double GIANT_X_DRIVE_LANDING_Y_OFFSET = 2.0D;
    private static final int[] GIANT_SWORD_COLORS = {
            0xFFE45C,
            0xB86BFF,
            0x58FF72,
            0x55A8FF,
            0xFF4A4A
    };
    private static final int STORM_ROTATION_SLOWDOWN_START_TICK = 20;
    private static final int STORM_ROTATION_STOP_TICK = 37;
    private static final EntityDataAccessor<Integer> FORMATION_TYPE =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VISUAL_ANCHOR_ENTITY_ID =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COUNT =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR_SEED =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM_TICKS =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_START_TICK =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_TICKS =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FREEZE_TICK =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FADE_IN_TICKS =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FADE_TICKS =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GROW_TICKS =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_LIFETIME =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS_START =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS_END =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> Y_OFFSET_START =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> Y_OFFSET_END =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_Y_OFFSET =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROTATION_DEGREES_PER_TICK =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BASE_ANGLE_DEGREES =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_X_OFFSET =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z_OFFSET =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GIANT_SIDE_SPACING =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GIANT_LANDING_SIDE_SPACING =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GIANT_ROLL_OFFSET_DEGREES =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LOCKED_POSE_AGE =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED_PER_TICK =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VISUAL_SCALE_START =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> VISUAL_SCALE_END =
            SynchedEntityData.defineId(MirrorBossComboSwordFormationEntity.class, EntityDataSerializers.FLOAT);

    public MirrorBossComboSwordFormationEntity(EntityType<? extends MirrorBossComboSwordFormationEntity> type,
                                               Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossComboSwordFormationEntity(Level level) {
        this(MirrorBossEntityRegistry.COMBO_SWORD_FORMATION.get(), level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FORMATION_TYPE, TYPE_AIM_RING);
        this.entityData.define(VISUAL_ANCHOR_ENTITY_ID, -1);
        this.entityData.define(STATE, STATE_FORMING);
        this.entityData.define(COUNT, 1);
        this.entityData.define(COLOR_SEED, 1);
        this.entityData.define(FORM_TICKS, 1);
        this.entityData.define(ACTION_START_TICK, -1);
        this.entityData.define(ACTION_TICKS, 20);
        this.entityData.define(FREEZE_TICK, -1);
        this.entityData.define(FADE_IN_TICKS, 0);
        this.entityData.define(FADE_TICKS, 20);
        this.entityData.define(GROW_TICKS, 1);
        this.entityData.define(MAX_LIFETIME, 260);
        this.entityData.define(RADIUS_START, 0.0F);
        this.entityData.define(RADIUS_END, 0.0F);
        this.entityData.define(Y_OFFSET_START, 0.0F);
        this.entityData.define(Y_OFFSET_END, 0.0F);
        this.entityData.define(AIM_Y_OFFSET, 0.0F);
        this.entityData.define(ROTATION_DEGREES_PER_TICK, 0.0F);
        this.entityData.define(BASE_ANGLE_DEGREES, 0.0F);
        this.entityData.define(START_X_OFFSET, 0.0F);
        this.entityData.define(START_Z_OFFSET, 0.0F);
        this.entityData.define(GIANT_SIDE_SPACING, 0.0F);
        this.entityData.define(GIANT_LANDING_SIDE_SPACING, 0.0F);
        this.entityData.define(GIANT_ROLL_OFFSET_DEGREES, 0.0F);
        this.entityData.define(LOCKED_POSE_AGE, -1.0F);
        this.entityData.define(SPEED_PER_TICK, 0.0F);
        this.entityData.define(VISUAL_SCALE_START, 1.0F);
        this.entityData.define(VISUAL_SCALE_END, 1.0F);
    }

    public MirrorBossComboSwordFormationEntity configureAimRing(int count,
                                                                double radiusStart,
                                                                double radiusEnd,
                                                                int expandTicks,
                                                                double yOffset,
                                                                double aimYOffset,
                                                                double rotationDegreesPerTick,
                                                                double launchSpeed,
                                                                int launchLifetime,
                                                                float visualScale,
                                                                int colorSeed,
                                                                int maxLifetime) {
        this.entityData.set(FORMATION_TYPE, TYPE_AIM_RING);
        this.entityData.set(COUNT, Math.max(1, count));
        this.entityData.set(COLOR_SEED, colorSeed == 0 ? 1 : colorSeed);
        this.entityData.set(FORM_TICKS, Math.max(1, expandTicks));
        this.entityData.set(ACTION_TICKS, Math.max(1, launchLifetime));
        this.entityData.set(MAX_LIFETIME, Math.max(1, maxLifetime));
        this.entityData.set(START_X_OFFSET, 0.0F);
        this.entityData.set(START_Z_OFFSET, 0.0F);
        this.entityData.set(GIANT_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_LANDING_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_ROLL_OFFSET_DEGREES, 0.0F);
        this.entityData.set(RADIUS_START, (float) Math.max(0.0D, radiusStart));
        this.entityData.set(RADIUS_END, (float) Math.max(0.0D, radiusEnd));
        this.entityData.set(Y_OFFSET_START, (float) yOffset);
        this.entityData.set(Y_OFFSET_END, (float) yOffset);
        this.entityData.set(AIM_Y_OFFSET, (float) aimYOffset);
        this.entityData.set(ROTATION_DEGREES_PER_TICK, (float) rotationDegreesPerTick);
        this.entityData.set(SPEED_PER_TICK, (float) Math.max(0.0D, launchSpeed));
        this.entityData.set(FADE_IN_TICKS, 0);
        this.entityData.set(VISUAL_SCALE_START, Math.max(0.1F, visualScale));
        this.entityData.set(VISUAL_SCALE_END, Math.max(0.1F, visualScale));
        this.entityData.set(STATE, STATE_FORMING);
        this.entityData.set(ACTION_START_TICK, -1);
        this.entityData.set(FREEZE_TICK, -1);
        this.entityData.set(LOCKED_POSE_AGE, -1.0F);
        return this;
    }

    public MirrorBossComboSwordFormationEntity configureStormRing(int count,
                                                                  double radius,
                                                                  double yOffset,
                                                                  double aimYOffset,
                                                                  double rotationDegreesPerTick,
                                                                  double launchSpeed,
                                                                  int launchLifetime,
                                                                  float visualScale,
                                                                  int colorSeed,
                                                                  int maxLifetime) {
        this.entityData.set(FORMATION_TYPE, TYPE_STORM);
        this.entityData.set(COUNT, Math.max(1, count));
        this.entityData.set(COLOR_SEED, colorSeed == 0 ? 1 : colorSeed);
        this.entityData.set(FORM_TICKS, 10);
        this.entityData.set(ACTION_TICKS, Math.max(1, launchLifetime));
        this.entityData.set(MAX_LIFETIME, Math.max(1, maxLifetime));
        this.entityData.set(START_X_OFFSET, 0.0F);
        this.entityData.set(START_Z_OFFSET, 0.0F);
        this.entityData.set(GIANT_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_LANDING_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_ROLL_OFFSET_DEGREES, 0.0F);
        this.entityData.set(RADIUS_START, 0.1F);
        this.entityData.set(RADIUS_END, (float) Math.max(0.0D, radius));
        this.entityData.set(Y_OFFSET_START, (float) yOffset);
        this.entityData.set(Y_OFFSET_END, (float) yOffset);
        this.entityData.set(AIM_Y_OFFSET, (float) aimYOffset);
        this.entityData.set(ROTATION_DEGREES_PER_TICK, (float) rotationDegreesPerTick);
        this.entityData.set(SPEED_PER_TICK, (float) Math.max(0.0D, launchSpeed));
        this.entityData.set(FADE_IN_TICKS, 5);
        this.entityData.set(VISUAL_SCALE_START, Math.max(0.1F, visualScale));
        this.entityData.set(VISUAL_SCALE_END, Math.max(0.1F, visualScale));
        this.entityData.set(STATE, STATE_FORMING);
        this.entityData.set(ACTION_START_TICK, -1);
        this.entityData.set(FREEZE_TICK, -1);
        this.entityData.set(LOCKED_POSE_AGE, -1.0F);
        return this;
    }

    public MirrorBossComboSwordFormationEntity configureDownRing(int count,
                                                                 double radius,
                                                                 double startYOffset,
                                                                 double targetYOffset,
                                                                 int riseTicks,
                                                                 int fadeInTicks,
                                                                 double rotationDegreesPerTick,
                                                                 int dropTicks,
                                                                 float visualScale,
                                                                 int colorSeed,
                                                                 double baseAngleDegrees,
                                                                 int maxLifetime) {
        this.entityData.set(FORMATION_TYPE, TYPE_DOWN_RING);
        this.entityData.set(COUNT, Math.max(1, count));
        this.entityData.set(COLOR_SEED, colorSeed == 0 ? 1 : colorSeed);
        this.entityData.set(FORM_TICKS, Math.max(1, riseTicks));
        this.entityData.set(MAX_LIFETIME, Math.max(1, maxLifetime));
        this.entityData.set(RADIUS_START, (float) Math.max(0.0D, radius));
        this.entityData.set(RADIUS_END, (float) Math.max(0.0D, radius));
        this.entityData.set(Y_OFFSET_START, (float) startYOffset);
        this.entityData.set(Y_OFFSET_END, (float) Math.max(0.0D, targetYOffset));
        this.entityData.set(AIM_Y_OFFSET, 0.0F);
        this.entityData.set(ROTATION_DEGREES_PER_TICK, (float) rotationDegreesPerTick);
        this.entityData.set(BASE_ANGLE_DEGREES, (float) baseAngleDegrees);
        this.entityData.set(ACTION_TICKS, Math.max(1, dropTicks));
        this.entityData.set(START_X_OFFSET, 0.0F);
        this.entityData.set(START_Z_OFFSET, 0.0F);
        this.entityData.set(GIANT_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_LANDING_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_ROLL_OFFSET_DEGREES, 0.0F);
        this.entityData.set(LOCKED_POSE_AGE, -1.0F);
        this.entityData.set(SPEED_PER_TICK, 0.0F);
        this.entityData.set(FADE_IN_TICKS, Math.max(0, fadeInTicks));
        this.entityData.set(VISUAL_SCALE_START, Math.max(0.1F, visualScale));
        this.entityData.set(VISUAL_SCALE_END, Math.max(0.1F, visualScale));
        this.entityData.set(STATE, STATE_FORMING);
        this.entityData.set(ACTION_START_TICK, -1);
        this.entityData.set(FREEZE_TICK, -1);
        return this;
    }

    public MirrorBossComboSwordFormationEntity configureGiant(int count,
                                                              double startXOffset,
                                                              double yOffset,
                                                              double startZOffset,
                                                              double sideSpacing,
                                                              double landingSideSpacing,
                                                              int growTicks,
                                                              int fallTicks,
                                                              float scaleStart,
                                                              float scaleEnd,
                                                              int color,
                                                              int maxLifetime) {
        return this.configureGiant(count, startXOffset, yOffset, startZOffset, sideSpacing, landingSideSpacing,
                growTicks, fallTicks, scaleStart, scaleEnd, color, maxLifetime, 0);
    }

    public MirrorBossComboSwordFormationEntity configureGiant(int count,
                                                              double startXOffset,
                                                              double yOffset,
                                                              double startZOffset,
                                                              double sideSpacing,
                                                              double landingSideSpacing,
                                                              int growTicks,
                                                              int fallTicks,
                                                              float scaleStart,
                                                              float scaleEnd,
                                                              int color,
                                                              int maxLifetime,
                                                              int fadeInTicks) {
        return this.configureGiant(count, startXOffset, yOffset, startZOffset, sideSpacing, landingSideSpacing,
                growTicks, fallTicks, scaleStart, scaleEnd, color, maxLifetime, fadeInTicks, 0.0F);
    }

    public MirrorBossComboSwordFormationEntity configureGiant(int count,
                                                              double startXOffset,
                                                              double yOffset,
                                                              double startZOffset,
                                                              double sideSpacing,
                                                              double landingSideSpacing,
                                                              int growTicks,
                                                              int fallTicks,
                                                              float scaleStart,
                                                              float scaleEnd,
                                                              int color,
                                                              int maxLifetime,
                                                              int fadeInTicks,
                                                              float rollOffsetDegrees) {
        this.entityData.set(FORMATION_TYPE, TYPE_GIANT);
        this.entityData.set(COUNT, Math.max(1, count));
        this.entityData.set(COLOR_SEED, color & 0xFFFFFF);
        this.entityData.set(FORM_TICKS, Math.max(1, growTicks));
        this.entityData.set(GROW_TICKS, Math.max(1, growTicks));
        this.entityData.set(ACTION_TICKS, Math.max(1, fallTicks));
        this.entityData.set(MAX_LIFETIME, Math.max(1, maxLifetime));
        this.entityData.set(RADIUS_START, 0.0F);
        this.entityData.set(RADIUS_END, 0.0F);
        this.entityData.set(Y_OFFSET_START, (float) Math.max(0.0D, yOffset));
        this.entityData.set(Y_OFFSET_END, (float) Math.max(0.0D, yOffset));
        this.entityData.set(AIM_Y_OFFSET, 0.0F);
        this.entityData.set(ROTATION_DEGREES_PER_TICK, 0.0F);
        this.entityData.set(BASE_ANGLE_DEGREES, 0.0F);
        this.entityData.set(START_X_OFFSET, (float) startXOffset);
        this.entityData.set(START_Z_OFFSET, (float) startZOffset);
        this.entityData.set(GIANT_SIDE_SPACING, (float) Math.max(0.0D, sideSpacing));
        this.entityData.set(GIANT_LANDING_SIDE_SPACING, (float) Math.max(0.0D, landingSideSpacing));
        this.entityData.set(GIANT_ROLL_OFFSET_DEGREES, rollOffsetDegrees);
        this.entityData.set(LOCKED_POSE_AGE, -1.0F);
        this.entityData.set(SPEED_PER_TICK, 0.0F);
        this.entityData.set(FADE_IN_TICKS, Math.max(0, fadeInTicks));
        this.entityData.set(VISUAL_SCALE_START, Math.max(0.1F, scaleStart));
        this.entityData.set(VISUAL_SCALE_END, Math.max(0.1F, scaleEnd));
        this.entityData.set(STATE, STATE_FORMING);
        this.entityData.set(ACTION_START_TICK, -1);
        this.entityData.set(FREEZE_TICK, -1);
        return this;
    }

    public MirrorBossComboSwordFormationEntity configureGiantXDrive(int count,
                                                                    double startXOffset,
                                                                    double yOffset,
                                                                    double startZOffset,
                                                                    double sideSpacing,
                                                                    double landingSideSpacing,
                                                                    int growTicks,
                                                                    int fallTicks,
                                                                    float scaleStart,
                                                                    float scaleEnd,
                                                                    int color,
                                                                    int maxLifetime) {
        this.entityData.set(FORMATION_TYPE, TYPE_GIANT_X_DRIVE);
        this.entityData.set(COUNT, GIANT_X_DRIVE_BLADE_COUNT);
        this.entityData.set(COLOR_SEED, color & 0xFFFFFF);
        this.entityData.set(FORM_TICKS, Math.max(1, growTicks));
        this.entityData.set(GROW_TICKS, Math.max(1, growTicks));
        this.entityData.set(ACTION_TICKS, Math.max(1, fallTicks));
        this.entityData.set(MAX_LIFETIME, Math.max(1, maxLifetime));
        this.entityData.set(RADIUS_START, 0.0F);
        this.entityData.set(RADIUS_END, 0.0F);
        this.entityData.set(Y_OFFSET_START, (float) Math.max(0.0D, yOffset));
        this.entityData.set(Y_OFFSET_END, (float) Math.max(0.0D, yOffset));
        this.entityData.set(AIM_Y_OFFSET, 0.0F);
        this.entityData.set(ROTATION_DEGREES_PER_TICK, 0.0F);
        this.entityData.set(BASE_ANGLE_DEGREES, 0.0F);
        this.entityData.set(START_X_OFFSET, (float) startXOffset);
        this.entityData.set(START_Z_OFFSET, (float) startZOffset);
        this.entityData.set(GIANT_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_LANDING_SIDE_SPACING, 0.0F);
        this.entityData.set(GIANT_ROLL_OFFSET_DEGREES, 0.0F);
        this.entityData.set(LOCKED_POSE_AGE, -1.0F);
        this.entityData.set(SPEED_PER_TICK, 0.0F);
        this.entityData.set(FADE_IN_TICKS, 0);
        this.entityData.set(VISUAL_SCALE_START, Math.max(0.1F, scaleStart));
        this.entityData.set(VISUAL_SCALE_END, Math.max(0.1F, scaleEnd));
        this.entityData.set(STATE, STATE_FORMING);
        this.entityData.set(ACTION_START_TICK, -1);
        this.entityData.set(FREEZE_TICK, -1);
        return this;
    }

    public void moveAnchor(Vec3 anchor) {
        if (anchor == null || this.isRemoved()) {
            return;
        }
        this.setPos(anchor.x, anchor.y, anchor.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
    }

    public void bindVisualAnchor(Entity anchor) {
        this.entityData.set(VISUAL_ANCHOR_ENTITY_ID, anchor == null ? -1 : anchor.getId());
    }

    public void clearVisualAnchor() {
        this.entityData.set(VISUAL_ANCHOR_ENTITY_ID, -1);
    }

    public Vec3 visualAnchorRenderOffset(float partialTick) {
        int anchorId = this.entityData.get(VISUAL_ANCHOR_ENTITY_ID);
        Entity anchor = anchorId < 0 ? null : this.level().getEntity(anchorId);
        if (anchor == null || !anchor.isAlive()) {
            return Vec3.ZERO;
        }
        Vec3 anchorPosition = anchor.getPosition(partialTick);
        Vec3 formationPosition = this.getPosition(partialTick);
        return new Vec3(anchorPosition.x - formationPosition.x, 0.0D,
                anchorPosition.z - formationPosition.z);
    }

    public void freezeFormation() {
        this.clearVisualAnchor();
        if (this.getFreezeTick() < 0) {
            this.entityData.set(FREEZE_TICK, this.tickCount);
        }
        this.entityData.set(LOCKED_POSE_AGE, -1.0F);
        this.entityData.set(STATE, STATE_FROZEN);
    }

    public void launchVisual() {
        if (this.getFormationType() == TYPE_STORM) {
            this.clearVisualAnchor();
            this.entityData.set(LOCKED_POSE_AGE, (float) this.stormRotationPoseAge(this.tickCount));
            this.entityData.set(STATE, STATE_LAUNCHED);
            this.entityData.set(ACTION_START_TICK, this.tickCount);
            return;
        }
        this.freezeFormation();
        this.lockFormationPose();
        this.entityData.set(STATE, STATE_LAUNCHED);
        this.entityData.set(ACTION_START_TICK, this.tickCount);
    }

    public void startDrop() {
        this.freezeFormation();
        this.lockFormationPose();
        this.entityData.set(STATE, STATE_DROPPING);
        this.entityData.set(ACTION_START_TICK, this.tickCount);
    }

    public void startFall() {
        this.entityData.set(STATE, STATE_DROPPING);
        this.entityData.set(ACTION_START_TICK, this.tickCount);
    }

    public void startFade(int fadeTicks) {
        this.entityData.set(STATE, STATE_FADING);
        this.entityData.set(ACTION_START_TICK, this.tickCount);
        this.entityData.set(FADE_TICKS, Math.max(1, fadeTicks));
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide()) {
            this.tickLifetime();
        }
    }

    private void tickLifetime() {
        int maxLifetime = this.getMaxLifetime();
        if (maxLifetime > 0 && this.tickCount >= maxLifetime) {
            this.discard();
            return;
        }
        int state = this.getFormationState();
        int actionStart = this.getActionStartTick();
        if (actionStart < 0) {
            return;
        }
        int elapsed = this.tickCount - actionStart;
        if (state == STATE_LAUNCHED && elapsed >= this.getActionTicks()) {
            this.discard();
        } else if (state == STATE_FADING && elapsed >= this.getFadeTicks()) {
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
        double renderDistance = Math.max(MIN_RENDER_DISTANCE, this.renderBoundsRadius() * 3.0D);
        return distance < renderDistance * renderDistance;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(this.renderBoundsRadius());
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

    public int getFormationType() {
        return this.entityData.get(FORMATION_TYPE);
    }

    public int getFormationState() {
        return this.entityData.get(STATE);
    }

    public int getSwordCount() {
        return Math.max(1, this.entityData.get(COUNT));
    }

    public int getActionTicks() {
        return Math.max(1, this.entityData.get(ACTION_TICKS));
    }

    public int getActionStartTick() {
        return this.entityData.get(ACTION_START_TICK);
    }

    public int getFadeTicks() {
        return Math.max(1, this.entityData.get(FADE_TICKS));
    }

    public int getFreezeTick() {
        return this.entityData.get(FREEZE_TICK);
    }

    public int getMaxLifetime() {
        return this.entityData.get(MAX_LIFETIME);
    }

    public Vec3 swordWorldPosition(int index) {
        return this.position().add(this.renderInfo(index, 0.0F).offset());
    }

    public Vec3 projectedFrozenSwordPosition(int index, int ticksUntilDrop) {
        return this.position().add(this.renderInfo(index, Math.max(0, ticksUntilDrop)).offset());
    }

    public SwordRenderInfo renderInfo(int index, float partialTick) {
        int type = this.getFormationType();
        int count = this.getSwordCount();
        int clampedIndex = Math.floorMod(index, count);
        double age = Math.max(0.0D, this.tickCount + partialTick);
        if (type == TYPE_GIANT) {
            return this.giantSwordRenderInfo(clampedIndex, count, age);
        }
        if (type == TYPE_GIANT_X_DRIVE) {
            return this.giantXDriveRenderInfo(clampedIndex, count, age);
        }

        double poseAge = type == TYPE_STORM && this.getFormationState() == STATE_FORMING
                ? this.stormRotationPoseAge(age)
                : this.poseAge(age);
        double angle = Math.toRadians(this.entityData.get(BASE_ANGLE_DEGREES)
                + this.entityData.get(ROTATION_DEGREES_PER_TICK) * poseAge
                + 360.0D * clampedIndex / count);
        double radius = this.radiusAt(poseAge);
        double yOffset = this.yOffsetAt(poseAge);
        Vec3 offset = new Vec3(Math.cos(angle) * radius, yOffset, Math.sin(angle) * radius);
        Vec3 aimOffset = new Vec3(0.0D, this.entityData.get(AIM_Y_OFFSET), 0.0D);
        Vec3 direction = type == TYPE_DOWN_RING
                ? new Vec3(0.0D, -1.0D, 0.0D)
                : aimOffset.subtract(offset);

        int state = this.getFormationState();
        if (state == STATE_LAUNCHED) {
            Vec3 travelDirection = normalizeOrDown(direction);
            double launchTicks = Math.max(0.0D, age - Math.max(0, this.getActionStartTick()));
            offset = offset.add(travelDirection.scale(this.entityData.get(SPEED_PER_TICK) * launchTicks));
            direction = travelDirection;
        } else if (state == STATE_DROPPING) {
            double dropTicks = Math.max(0.0D, age - Math.max(0, this.getActionStartTick()));
            double progress = Mth.clamp(dropTicks / Math.max(1.0D, this.getActionTicks()), 0.0D, 1.0D);
            double dropStartY = this.yOffsetAt(poseAge);
            yOffset = Mth.lerp(progress, dropStartY, 0.0D);
            offset = new Vec3(offset.x, yOffset, offset.z);
            direction = new Vec3(0.0D, -1.0D, 0.0D);
        } else if (state == STATE_FADING && type == TYPE_DOWN_RING) {
            offset = new Vec3(offset.x, 0.0D, offset.z);
            direction = new Vec3(0.0D, -1.0D, 0.0D);
        }

        direction = normalizeOrDown(direction);
        return new SwordRenderInfo(offset, yawFromDirection(direction), pitchFromDirection(direction),
                this.rollFor(clampedIndex, count), this.entityData.get(VISUAL_SCALE_END),
                this.colorFor(clampedIndex, count), this.alphaAt(age));
    }

    public Vec3 giantTravelOffsetAt(double fallTicks) {
        Vec3 startOffset = this.giantXDriveStartOffset();
        Vec3 landingOffset = this.giantXDriveLandingOffset();
        double progress = Mth.clamp(fallTicks / Math.max(1.0D, this.getActionTicks()), 0.0D, 1.0D);
        return startOffset.lerp(landingOffset, progress);
    }

    public Vec3 giantTravelDirection() {
        return normalizeOrDown(this.giantXDriveLandingOffset().subtract(this.giantXDriveStartOffset()));
    }

    private SwordRenderInfo giantSwordRenderInfo(int index, int count, double age) {
        int state = this.getFormationState();
        Vec3 startOffset = this.giantSwordStartOffset(index, count);
        Vec3 landingOffset = this.giantSwordLandingOffset(index, count);
        Vec3 offset = startOffset;
        if (state == STATE_DROPPING) {
            double fallTicks = Math.max(0.0D, age - Math.max(0, this.getActionStartTick()));
            double progress = Mth.clamp(fallTicks / Math.max(1.0D, this.getActionTicks()), 0.0D, 1.0D);
            offset = startOffset.lerp(landingOffset, progress);
        } else if (state == STATE_FADING) {
            offset = landingOffset;
        }
        double growProgress = Mth.clamp(age / Math.max(1.0D, this.entityData.get(GROW_TICKS)), 0.0D, 1.0D);
        float scale = (float) Mth.lerp(growProgress, this.entityData.get(VISUAL_SCALE_START),
                this.entityData.get(VISUAL_SCALE_END));
        Vec3 direction = normalizeOrDown(landingOffset.subtract(startOffset));
        return new SwordRenderInfo(offset,
                yawFromDirection(direction), pitchFromDirection(direction),
                this.entityData.get(GIANT_ROLL_OFFSET_DEGREES), scale,
                this.giantSwordColorFor(index, count), this.alphaAt(age));
    }

    private SwordRenderInfo giantXDriveRenderInfo(int index, int count, double age) {
        int state = this.getFormationState();
        Vec3 startOffset = this.giantXDriveStartOffset();
        Vec3 landingOffset = this.giantXDriveLandingOffset();
        Vec3 offset = startOffset;
        if (state == STATE_DROPPING) {
            double fallTicks = Math.max(0.0D, age - Math.max(0, this.getActionStartTick()));
            double progress = Mth.clamp(fallTicks / Math.max(1.0D, this.getActionTicks()), 0.0D, 1.0D);
            offset = startOffset.lerp(landingOffset, progress);
        } else if (state == STATE_FADING) {
            offset = landingOffset;
        }
        Vec3 direction = normalizeOrDown(landingOffset.subtract(startOffset));
        double bladeAge = age - (index == 0 ? 0.0D : GIANT_X_DRIVE_SECOND_BLADE_DELAY_TICKS);
        boolean visible = bladeAge >= 0.0D;
        float alpha = visible ? this.alphaAt(age) : 0.0F;
        float growProgress = (float) Mth.clamp(bladeAge / GIANT_X_DRIVE_GROW_TICKS, 0.0D, 1.0D);
        float scale = GIANT_X_DRIVE_VISUAL_SCALE * growProgress;
        float roll = index == 0 ? 45.0F : -45.0F;
        return new SwordRenderInfo(offset,
                yawFromDirection(direction), pitchFromDirection(direction),
                roll, scale, this.entityData.get(COLOR_SEED) & 0xFFFFFF, alpha);
    }

    private Vec3 giantSwordStartOffset(int index, int count) {
        Vec3 baseOffset = new Vec3(
                this.entityData.get(START_X_OFFSET),
                this.entityData.get(Y_OFFSET_END),
                this.entityData.get(START_Z_OFFSET)
        );
        double spacing = this.entityData.get(GIANT_SIDE_SPACING);
        return count <= 1 || spacing <= 0.0D
                ? baseOffset
                : baseOffset.add(this.giantSwordSideOffset(index, count, baseOffset, spacing));
    }

    private Vec3 giantSwordLandingOffset(int index, int count) {
        Vec3 baseOffset = new Vec3(
                this.entityData.get(START_X_OFFSET),
                this.entityData.get(Y_OFFSET_END),
                this.entityData.get(START_Z_OFFSET)
        );
        double spacing = this.entityData.get(GIANT_LANDING_SIDE_SPACING);
        return count <= 1 || spacing <= 0.0D
                ? Vec3.ZERO
                : this.giantSwordSideOffset(index, count, baseOffset, spacing);
    }

    private Vec3 giantSwordSideOffset(int index, int count, Vec3 baseOffset, double spacing) {
        Vec3 horizontal = new Vec3(baseOffset.x, 0.0D, baseOffset.z);
        Vec3 side = horizontal.lengthSqr() < 1.0E-6D
                ? new Vec3(1.0D, 0.0D, 0.0D)
                : new Vec3(-horizontal.z, 0.0D, horizontal.x).normalize();
        double slot = index - (count - 1) * 0.5D;
        return side.scale(slot * spacing);
    }

    private Vec3 giantXDriveStartOffset() {
        return new Vec3(
                this.entityData.get(START_X_OFFSET),
                this.entityData.get(Y_OFFSET_END) + GIANT_X_DRIVE_START_Y_ADJUSTMENT,
                this.entityData.get(START_Z_OFFSET)
        );
    }

    private Vec3 giantXDriveLandingOffset() {
        return new Vec3(0.0D, GIANT_X_DRIVE_LANDING_Y_OFFSET, 0.0D);
    }

    private void lockFormationPose() {
        this.entityData.set(LOCKED_POSE_AGE, (float) this.poseAge(this.tickCount));
    }

    private double poseAge(double age) {
        int state = this.getFormationState();
        if (state == STATE_FORMING) {
            return age;
        }
        float lockedPoseAge = this.entityData.get(LOCKED_POSE_AGE);
        if (lockedPoseAge >= 0.0F && (state == STATE_LAUNCHED || state == STATE_DROPPING || state == STATE_FADING)) {
            return lockedPoseAge;
        }
        int freezeTick = this.getFreezeTick();
        if (freezeTick >= 0 && state == STATE_FROZEN) {
            return this.slowedFrozenPoseAge(age, freezeTick);
        }
        if (freezeTick >= 0) {
            return freezeTick;
        }
        return age;
    }

    private double slowedFrozenPoseAge(double age, int freezeTick) {
        double elapsed = Math.max(0.0D, age - freezeTick);
        double rampTicks = Math.min(elapsed, FROZEN_ROTATION_SLOWDOWN_TICKS);
        double slowdown = 1.0D - FROZEN_ROTATION_SPEED_MULTIPLIER;
        double rampPoseTicks = rampTicks
                - slowdown * rampTicks * rampTicks / (2.0D * FROZEN_ROTATION_SLOWDOWN_TICKS);
        double settledTicks = Math.max(0.0D, elapsed - FROZEN_ROTATION_SLOWDOWN_TICKS)
                * FROZEN_ROTATION_SPEED_MULTIPLIER;
        return freezeTick + rampPoseTicks + settledTicks;
    }

    private double stormRotationPoseAge(double age) {
        double clampedAge = Math.max(0.0D, age);
        if (clampedAge <= STORM_ROTATION_SLOWDOWN_START_TICK) {
            return clampedAge;
        }
        double slowdownDuration = STORM_ROTATION_STOP_TICK - STORM_ROTATION_SLOWDOWN_START_TICK;
        double slowdownAge = Math.min(clampedAge - STORM_ROTATION_SLOWDOWN_START_TICK, slowdownDuration);
        return STORM_ROTATION_SLOWDOWN_START_TICK
                + slowdownAge
                - slowdownAge * slowdownAge / (2.0D * slowdownDuration);
    }

    private double radiusAt(double age) {
        double progress = Mth.clamp(age / Math.max(1.0D, this.entityData.get(FORM_TICKS)), 0.0D, 1.0D);
        return Mth.lerp(progress, this.entityData.get(RADIUS_START), this.entityData.get(RADIUS_END));
    }

    private double yOffsetAt(double age) {
        double progress = Mth.clamp(age / Math.max(1.0D, this.entityData.get(FORM_TICKS)), 0.0D, 1.0D);
        return Mth.lerp(progress, this.entityData.get(Y_OFFSET_START), this.entityData.get(Y_OFFSET_END));
    }

    private float alphaAt(double age) {
        float alpha = 1.0F;
        if (this.getFormationState() == STATE_FORMING) {
            int fadeInTicks = this.entityData.get(FADE_IN_TICKS);
            if (fadeInTicks > 0) {
                alpha = Math.min(alpha, (float) Mth.clamp(age / Math.max(1.0D, fadeInTicks), 0.0D, 1.0D));
            }
        }
        if (this.getFormationState() == STATE_FADING && this.getActionStartTick() >= 0) {
            double elapsed = Math.max(0.0D, age - this.getActionStartTick());
            alpha = Math.min(alpha, (float) Mth.clamp(1.0D - elapsed / Math.max(1.0D, this.getFadeTicks()),
                    0.0D, 1.0D));
        }
        return alpha;
    }

    private int colorFor(int index, int count) {
        int seed = this.entityData.get(COLOR_SEED);
        RandomSource random = RandomSource.create(seed * 31L + index * 0x9E3779B9L);
        float hue = (index / (float) Math.max(1, count) + random.nextFloat() * 0.16F) % 1.0F;
        float saturation = 0.68F + random.nextFloat() * 0.26F;
        float value = 0.86F + random.nextFloat() * 0.14F;
        return Mth.hsvToRgb(hue, saturation, value) & 0xFFFFFF;
    }

    private int giantSwordColorFor(int index, int count) {
        if (count <= 1) {
            return this.entityData.get(COLOR_SEED) & 0xFFFFFF;
        }
        return GIANT_SWORD_COLORS[Math.floorMod(index, GIANT_SWORD_COLORS.length)];
    }

    private float rollFor(int index, int count) {
        return 360.0F * index / Math.max(1, count);
    }

    private double renderBoundsRadius() {
        double radius = Math.max(this.entityData.get(RADIUS_START), this.entityData.get(RADIUS_END));
        double height = Math.max(this.entityData.get(Y_OFFSET_START), this.entityData.get(Y_OFFSET_END));
        double startHorizontalOffset = Math.sqrt(
                this.entityData.get(START_X_OFFSET) * this.entityData.get(START_X_OFFSET)
                        + this.entityData.get(START_Z_OFFSET) * this.entityData.get(START_Z_OFFSET)
        );
        double sideSpacing = Math.max(this.entityData.get(GIANT_SIDE_SPACING),
                this.entityData.get(GIANT_LANDING_SIDE_SPACING));
        double sideSpread = Math.max(0.0D, sideSpacing)
                * Math.max(0.0D, (this.getSwordCount() - 1) * 0.5D);
        double launchDistance = this.entityData.get(SPEED_PER_TICK) * this.getActionTicks();
        double scaleBounds = this.entityData.get(VISUAL_SCALE_END) * 8.0D;
        if (this.getFormationType() == TYPE_GIANT_X_DRIVE) {
            scaleBounds = Math.max(scaleBounds, 14.0D * GIANT_X_DRIVE_VISUAL_SCALE);
        }
        return CULLING_PADDING + radius + height + startHorizontalOffset + sideSpread + launchDistance + scaleBounds;
    }

    private static Vec3 normalizeOrDown(Vec3 direction) {
        return direction.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, -1.0D, 0.0D) : direction.normalize();
    }

    private static float yawFromDirection(Vec3 direction) {
        return (float) (Mth.atan2(direction.x, direction.z) * (180.0D / Math.PI));
    }

    private static float pitchFromDirection(Vec3 direction) {
        double horizontalDistance = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        return (float) (Mth.atan2(direction.y, horizontalDistance) * (180.0D / Math.PI));
    }

    public record SwordRenderInfo(Vec3 offset, float yaw, float pitch, float roll,
                                  float scale, int color, float alpha) {
    }
}
