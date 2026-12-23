package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossPhantomSwordEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashDriveEntity;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossCombo3Phase2Skill {
    private static final String NO_GRAVITY_REASON = "combo3_ph2";
    private static final int OPENING_PREPARE_TICKS = 10;
    private static final int DRIVE_WARMUP_TICKS = 2;
    private static final int SECOND_DRIVE_WARNING_TICKS = 10;
    private static final int WAIT_AFTER_HORIZONTAL_DRIVE_TICKS = 10;
    private static final int AIR_JUDGEMENT_DELAY_AFTER_RISING_TICKS = 20;
    private static final int FIRST_AIR_JUDGEMENT_CHARGE_TICKS = 20;
    private static final int AIR_JUDGEMENT_CHARGE_TICKS = 10;
    private static final int AIR_JUDGEMENT_COUNT = 4;
    private static final int FINAL_SLAM_PREPARE_TICKS = 20;
    private static final int FINAL_SLAM_ACTION_LEAD_TICKS = 3;
    private static final double FINAL_SLAM_RADIUS = 10.0D;
    private static final int POSITION_SYNC_TICKS_AFTER_TELEPORT = 5;
    private static final int PHANTOM_SWORD_MAX_COUNT = 32;
    private static final int PHANTOM_SWORD_MIN_COUNT = 0;
    private static final int OPENING_AFTERIMAGE_COUNT = 3;
    private static final int FINAL_AFTERIMAGE_COUNT = 4;
    private static final int DRIVE_VERTICAL_COUNT = 4;
    private static final int DRIVE_HORIZONTAL_COUNT = 5;
    private static final double DRIVE_SLASH_YAW_STEP = 40.0D;
    private static final double DRIVE_SLASH_DAMAGE = 30.0D;
    private static final double DRIVE_SLASH_SPEED = 3.0D;
    private static final int DRIVE_SLASH_LIFETIME = 20;
    private static final float DRIVE_SLASH_VISUAL_SCALE = 2.0F;
    private static final float DRIVE_SLASH_HITBOX_SIZE = 1.0F;
    private static final float DRIVE_SLASH_ROLL = 90.0F;
    private static final double DRIVE_SLASH_Y_OFFSET = 0.0D;
    private static final double OPENING_TARGET_DISTANCE = 8.0D;
    private static final double AIR_DESCENT_PER_TICK = 0.045D;
    private static final double ENHANCED_RISING_STAR_DAMAGE = 15.0D;
    private static final double MIN_AIR_Y_OFFSET = 1.0D;
    private static final float PHANTOM_SWORD_ROLL = -90.0F;
    private static final int YELLOW_WARNING_COLOR = 0xFFD447;
    private static final FormationSlot[] PHANTOM_SWORD_BASE_SLOTS = {
            new FormationSlot(0.0D, 3.75D),
            new FormationSlot(-2.0D, 2.0D),
            new FormationSlot(2.0D, 2.0D),
            new FormationSlot(-3.0D, 0.75D),
            new FormationSlot(3.0D, 0.75D)
    };

    private final MirrorBossEntity boss;
    private boolean active;
    private int skillTick;
    private boolean hasLockedYaw;
    private float lockedYaw;
    private int bossSyncTicks;
    private Vec3 recordedTargetCutPosition = Vec3.ZERO;
    private Vec3 judgementPredictionSamplePosition = Vec3.ZERO;
    private boolean hasRecordedTargetCutPosition;
    private boolean hasJudgementPredictionSample;
    private boolean risingStarted;
    private boolean risingSecondHitDone;
    private Vec3 risingStarAnchorPosition = Vec3.ZERO;
    private Vec3 risingBackstepStartPosition = Vec3.ZERO;
    private Vec3 risingBackstepEndPosition = Vec3.ZERO;
    private Vec3 risingAirHoldPosition = Vec3.ZERO;
    private Vec3 finalLandingPosition = Vec3.ZERO;
    private Vec3 finalBossLandingPosition = Vec3.ZERO;
    private Vec3 finalAirPosition = Vec3.ZERO;
    private boolean finalPrepareStarted;
    private boolean finalFalling;
    private boolean finalLanded;

    public MirrorBossCombo3Phase2Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.active = false;
        this.skillTick = 0;
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.bossSyncTicks = 0;
        this.recordedTargetCutPosition = Vec3.ZERO;
        this.judgementPredictionSamplePosition = Vec3.ZERO;
        this.hasRecordedTargetCutPosition = false;
        this.hasJudgementPredictionSample = false;
        this.risingStarted = false;
        this.risingSecondHitDone = false;
        this.risingStarAnchorPosition = Vec3.ZERO;
        this.risingBackstepStartPosition = Vec3.ZERO;
        this.risingBackstepEndPosition = Vec3.ZERO;
        this.risingAirHoldPosition = Vec3.ZERO;
        this.finalLandingPosition = Vec3.ZERO;
        this.finalBossLandingPosition = Vec3.ZERO;
        this.finalAirPosition = Vec3.ZERO;
        this.finalPrepareStarted = false;
        this.finalFalling = false;
        this.finalLanded = false;
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
    }

    public boolean start(MirrorBossSkillConfig.Combo3 combo3,
                         MirrorBossSkillConfig.Combo5 combo5,
                         MirrorBossSkillConfig.Settings settings,
                         String reason) {
        if (!combo3.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, combo3.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 start rejected reason={} targetPresent={} sameLevel={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive(),
                        target != null && target.level() == this.boss.level());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.refreshLocks(settings);
        this.adjustOpeningDistance(settings, target);
        this.lockFacingToTarget(target, settings, "opening_prepare");
        this.playCombo(combo3.judgementChargeCombo);
        MirrorBossWarningRing.spawn(this.boss, settings, this.firstDriveWarningTicks(), "combo3_ph2",
                "vertical_drive_prepare");

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo3_ph2 by {} target={} verticalFire={} horizontalFire={} risingTick={} airJudgementStart={} finalPrepare={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), this.verticalFireTick(),
                    this.horizontalFireTick(), this.risingStarTick(combo3), this.airJudgementStartTick(combo3),
                    this.finalPrepareStartTick(combo3));
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo3 combo3,
                           MirrorBossSkillConfig.Combo5 combo5,
                           MirrorBossSkillConfig.Settings settings) {
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            this.finish(combo3, settings, null, "target_invalid");
            return;
        }

        this.refreshLocks(settings);
        this.tickPositionSync();
        this.tickDriveSequence(combo3, settings, target);
        this.tickRisingSequence(combo3, combo5, settings, target);
        this.tickAirJudgementSequence(combo3, settings, target);
        this.tickAirDescent(combo3);
        this.tickFinalSlamSequence(combo3, settings, target);
        this.updatePreSheatheVulnerability(combo3, target);

        if (!this.active) {
            return;
        }
        this.skillTick++;
    }

    private void refreshLocks(MirrorBossSkillConfig.Settings settings) {
        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.applyLockedYaw();
    }

    private void adjustOpeningDistance(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        Vec3 from = this.boss.position();
        Vec3 away = new Vec3(from.x - target.getX(), 0.0D, from.z - target.getZ());
        double distance = away.length();
        if (away.lengthSqr() < 1.0E-4D) {
            away = MirrorBossMovementHelper.horizontalFallbackDirection(this.boss);
        }
        Vec3 direction = away.normalize();
        Vec3 rawDestination = target.position().add(direction.scale(OPENING_TARGET_DISTANCE));
        Vec3 destination = MirrorBossMovementHelper.groundedPositionAt(this.boss, rawDestination.x,
                target.getY() + 4.0D, rawDestination.z);

        if (from.distanceToSqr(destination) > 1.0E-4D) {
            MirrorBossAfterimages.spawnTrail(this.boss, from, destination, settings, OPENING_AFTERIMAGE_COUNT);
            MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
            this.moveBossForScriptedPosition(destination);
            MirrorBossMovementHelper.playTeleportEffects(this.boss, destination);
            this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        }

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 opening teleport fixedDistance={} from={} to={} originalDistance={}.",
                    this.boss.getUUID(), OPENING_TARGET_DISTANCE, from, destination, distance);
        }
    }

    private void tickDriveSequence(MirrorBossSkillConfig.Combo3 combo3,
                                   MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.skillTick < this.risingTeleportTick(combo3)) {
            this.lockFacingToTarget(target, settings, "drive_track");
        }

        if (this.skillTick == this.verticalComboTick()) {
            this.lockFacingToTarget(target, settings, "vertical_drive_start");
            this.playCombo("slashblade:drive_vertical");
        }
        if (this.skillTick == this.verticalFireTick()) {
            this.lockFacingToTarget(target, settings, "vertical_drive_fire");
            this.fireDriveFan(settings, DRIVE_VERTICAL_COUNT, "vertical_drive");
            MirrorBossWarningRing.spawn(this.boss, settings, SECOND_DRIVE_WARNING_TICKS, "combo3_ph2",
                    "horizontal_drive_prepare");
        }
        if (this.skillTick == this.horizontalComboTick()) {
            this.lockFacingToTarget(target, settings, "horizontal_drive_start");
            this.playCombo("slashblade:drive_horizontal");
        }
        if (this.skillTick == this.horizontalFireTick()) {
            this.lockFacingToTarget(target, settings, "horizontal_drive_fire");
            this.fireDriveFan(settings, DRIVE_HORIZONTAL_COUNT, "horizontal_drive");
        }
    }

    private void tickRisingSequence(MirrorBossSkillConfig.Combo3 combo3,
                                    MirrorBossSkillConfig.Combo5 combo5,
                                    MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target) {
        int teleportTick = this.risingTeleportTick(combo3);
        int risingTick = this.risingStarTick(combo3);
        if (this.skillTick == teleportTick) {
            this.teleportBehindTarget(combo3, settings, target);
            this.playCombo(combo3.risingChargeCombo);
            MirrorBossWarningRing.spawn(this.boss, settings, combo3.risingChargeTicks, "combo3_ph2",
                    "enhanced_rising_star_prepare");
        }
        if (this.skillTick >= teleportTick && this.skillTick < risingTick) {
            this.lockFacingToTarget(target, settings, "enhanced_rising_star_charge");
            this.holdRisingStarAnchor(true);
        }
        if (this.skillTick == risingTick) {
            this.startEnhancedRisingStar(combo3, combo5, settings, target);
        }
        if (this.risingStarted) {
            int elapsed = this.skillTick - risingTick;
            if (elapsed >= 0 && elapsed < 14) {
                this.lockFacingToTarget(target, settings, "enhanced_rising_star_track");
            }
            int airStartElapsed = this.airJudgementStartTick(combo3) - risingTick;
            int risingMotionTicks = this.enhancedRisingClipTicks(combo5);
            if (elapsed >= 0 && elapsed <= airStartElapsed) {
                this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
                if (elapsed <= risingMotionTicks) {
                    this.tickEnhancedRisingBackstepArc(combo5, settings, target, elapsed);
                } else {
                    this.holdRisingAirPosition(settings, target);
                }
            }
            if (!this.risingSecondHitDone && elapsed == combo3.risingSecondHitTick) {
                this.risingSecondHitDone = true;
                this.spawnEnhancedRisingStarSlash(combo3, settings, target, "enhanced_rising_star_2");
            }
        }
    }

    private void tickAirJudgementSequence(MirrorBossSkillConfig.Combo3 combo3,
                                          MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target) {
        int startTick = this.airJudgementStartTick(combo3);
        for (int index = 0; index < AIR_JUDGEMENT_COUNT; index++) {
            int chargeTicks = this.airJudgementChargeTicks(index);
            int chargeStart = startTick + this.airJudgementElapsedBefore(index);
            int fireTick = chargeStart + chargeTicks;
            int sampleStart = Math.max(chargeStart,
                    fireTick - combo3.judgementPredictionReleaseDelayTicks - combo3.judgementPredictionSampleTicks);
            int lockTick = Math.max(sampleStart + 1, fireTick - combo3.judgementPredictionReleaseDelayTicks);

            if (this.skillTick == chargeStart) {
                this.lockFacingToTarget(target, settings, "air_judgement_charge_" + (index + 1));
                this.playCombo(combo3.judgementChargeCombo);
                MirrorBossWarningRing.spawn(this.boss, settings, chargeTicks, "combo3_ph2",
                        "air_judgement_" + (index + 1));
                this.startJudgementPredictionSample(target);
            }
            if (this.skillTick == sampleStart) {
                this.startJudgementPredictionSample(target);
            }
            if (this.skillTick == lockTick) {
                this.lockJudgementPrediction(combo3, settings, target, index);
            }
            if (this.skillTick == fireTick) {
                this.firePredictedJudgement(combo3, settings, target, index);
            }
        }
    }

    private void tickAirDescent(MirrorBossSkillConfig.Combo3 combo3) {
        if (this.skillTick < this.airJudgementStartTick(combo3)
                || this.skillTick >= this.finalPrepareStartTick(combo3)) {
            return;
        }

        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        Vec3 current = this.boss.position();
        Vec3 ground = MirrorBossMovementHelper.groundedPositionAt(this.boss, current.x, current.y, current.z);
        double minY = ground.y + MIN_AIR_Y_OFFSET;
        double nextY = Math.max(minY, current.y - AIR_DESCENT_PER_TICK);
        this.moveBossForScriptedPosition(new Vec3(current.x, nextY, current.z));
    }

    private void tickFinalSlamSequence(MirrorBossSkillConfig.Combo3 combo3,
                                       MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target) {
        int prepareTick = this.finalPrepareStartTick(combo3);
        int cleaveTick = this.finalCleaveTick(combo3);
        int landingTick = this.finalLandingTick(combo3);

        if (this.skillTick == prepareTick) {
            this.startFinalAirPrepare(combo3, settings, target);
        }
        if (this.finalPrepareStarted && this.skillTick >= prepareTick && this.skillTick < cleaveTick) {
            this.lockFacingToTarget(target, settings, "final_air_prepare");
            this.moveBossForScriptedPosition(this.finalAirPosition);
        }
        if (this.skillTick == cleaveTick) {
            this.startFinalFall(combo3, settings, target);
        }
        if (this.skillTick == landingTick) {
            this.landFinalSmash(combo3, settings, target);
        }
        if (this.finalLanded && this.skillTick > landingTick && this.skillTick < this.finishTick(combo3)) {
            Vec3 holdPosition = this.finalBossLandingPosition == Vec3.ZERO
                    ? this.finalLandingPosition : this.finalBossLandingPosition;
            this.moveBossForScriptedPosition(holdPosition);
        }
        if (this.skillTick >= this.finishTick(combo3)) {
            this.finish(combo3, settings, target, "complete");
        }
    }

    private void fireDriveFan(MirrorBossSkillConfig.Settings settings,
                              int count,
                              String label) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 origin = this.boss.position();
        int spawnedCount = 0;
        double[] yawOffsets = driveYawOffsets(count);
        for (double yawOffset : yawOffsets) {
            Vec3 direction = this.currentHorizontalForward().yRot((float) Math.toRadians(yawOffset)).normalize();
            Vec3 spawnPosition = origin.add(0.0D, DRIVE_SLASH_Y_OFFSET, 0.0D);
            MirrorBossSlashDriveEntity drive = new MirrorBossSlashDriveEntity(
                    level,
                    this.boss,
                    spawnPosition,
                    direction,
                    this.randomDriveColor(),
                    DRIVE_SLASH_VISUAL_SCALE,
                    DRIVE_SLASH_HITBOX_SIZE,
                    DRIVE_SLASH_SPEED,
                    DRIVE_SLASH_LIFETIME,
                    DRIVE_SLASH_DAMAGE,
                    DRIVE_SLASH_ROLL,
                    true,
                    "combo3_ph2_" + label,
                    false
            );
            if (level.addFreshEntity(drive)) {
                spawnedCount++;
            }
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 fired {} slash drives count={} yawStep={} spawned={}.",
                    this.boss.getUUID(), label, count, DRIVE_SLASH_YAW_STEP, spawnedCount);
        }
    }

    private int randomDriveColor() {
        float hue = this.boss.getRandom().nextFloat();
        float saturation = 0.72F + this.boss.getRandom().nextFloat() * 0.2F;
        float value = 0.9F + this.boss.getRandom().nextFloat() * 0.1F;
        return Mth.hsvToRgb(hue, saturation, value) & 0xFFFFFF;
    }

    private void teleportBehindTarget(MirrorBossSkillConfig.Combo3 combo3,
                                      MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target) {
        Vec3 from = this.boss.position();
        Vec3 destination = MirrorBossMovementHelper.targetBackGroundedDestination(this.boss, target,
                combo3.risingTeleportDistance);
        MirrorBossAfterimages.spawnTrail(this.boss, from, destination, settings,
                combo3.risingTeleportAfterimageCount);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
        this.moveBossForScriptedPosition(destination);
        this.risingStarAnchorPosition = destination;
        MirrorBossMovementHelper.playTeleportEffects(this.boss, destination);
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        this.lockFacingToTarget(target, settings, "enhanced_rising_star_teleport");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 teleported behind target={} from={} to={}.",
                    this.boss.getUUID(), target.getUUID(), from, destination);
        }
    }

    private void startEnhancedRisingStar(MirrorBossSkillConfig.Combo3 combo3,
                                         MirrorBossSkillConfig.Combo5 combo5,
                                         MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target) {
        this.risingStarted = true;
        this.risingSecondHitDone = false;
        this.lockFacingToTarget(target, settings, "enhanced_rising_star");
        if (this.risingStarAnchorPosition == Vec3.ZERO) {
            this.risingStarAnchorPosition = this.boss.position();
        }
        this.playCombo(combo3.risingStarCombo);
        this.startEnhancedRisingBackstepArc(combo5, settings, target);
        this.spawnEnhancedRisingStarSlash(combo3, settings, target, "enhanced_rising_star_1");
        this.spawnPhantomSwords(combo5, settings);
    }

    private void startEnhancedRisingBackstepArc(MirrorBossSkillConfig.Combo5 combo5,
                                                MirrorBossSkillConfig.Settings settings,
                                                ServerPlayer target) {
        Vec3 forward = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 backward = forward.normalize().scale(-1.0D);
        this.risingBackstepStartPosition = this.boss.position();
        Vec3 rawEnd = this.risingBackstepStartPosition.add(backward.scale(combo5.risingBackstepDistance));
        Vec3 groundedEnd = MirrorBossMovementHelper.groundedPositionAt(
                this.boss,
                rawEnd.x,
                this.risingBackstepStartPosition.y + combo5.risingBackstepHeight + 4.0D,
                rawEnd.z
        );
        double airY = Math.max(
                groundedEnd.y + MIN_AIR_Y_OFFSET,
                this.risingBackstepStartPosition.y + Math.max(MIN_AIR_Y_OFFSET, combo5.risingBackstepVertical)
        );
        this.risingBackstepEndPosition = new Vec3(groundedEnd.x, airY, groundedEnd.z);
        this.risingAirHoldPosition = this.risingBackstepStartPosition;
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.moveBossForScriptedPositionFacing(this.risingBackstepStartPosition, target.position(), settings,
                "enhanced_rising_backstep_start");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 enhanced rising backstep start={} end={} clipTicks={} curveTicks={} height={} verticalEnd={}.",
                    this.boss.getUUID(), this.risingBackstepStartPosition, this.risingBackstepEndPosition,
                    this.enhancedRisingClipTicks(combo5), this.enhancedRisingCurveTicks(combo5),
                    combo5.risingBackstepHeight, combo5.risingBackstepVertical);
        }
    }

    private void tickEnhancedRisingBackstepArc(MirrorBossSkillConfig.Combo5 combo5,
                                               MirrorBossSkillConfig.Settings settings,
                                               ServerPlayer target,
                                               int elapsed) {
        if (elapsed < 0 || this.risingBackstepStartPosition == Vec3.ZERO
                || this.risingBackstepEndPosition == Vec3.ZERO) {
            return;
        }

        int ticks = this.enhancedRisingCurveTicks(combo5);
        double progress = Mth.clamp(elapsed / (double) ticks, 0.0D, 1.0D);
        Vec3 base = lerp(this.risingBackstepStartPosition, this.risingBackstepEndPosition, progress);
        double arcY = combo5.risingBackstepHeight * 4.0D * progress * (1.0D - progress);
        Vec3 position = new Vec3(base.x, base.y + arcY, base.z);
        this.risingAirHoldPosition = position;
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.moveBossForScriptedPositionFacing(position, target.position(), settings,
                "enhanced_rising_backstep_arc");
    }

    private void holdRisingAirPosition(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.risingAirHoldPosition == Vec3.ZERO) {
            this.risingAirHoldPosition = this.boss.position();
        }
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.moveBossForScriptedPositionFacing(this.risingAirHoldPosition, target.position(), settings,
                "enhanced_rising_air_hold");
    }

    private void spawnEnhancedRisingStarSlash(MirrorBossSkillConfig.Combo3 combo3,
                                              MirrorBossSkillConfig.Settings settings,
                                              ServerPlayer target,
                                              String label) {
        MirrorBossRisingStar.spawnSlash(this.boss, target, settings, this.skillTick,
                new MirrorBossRisingStar.Params(ENHANCED_RISING_STAR_DAMAGE, combo3.risingStarHitRange,
                        combo3.risingStarHitAngleDegrees, combo3.risingStarHeightTolerance,
                        combo3.risingSlashSize),
                label, "combo3_ph2");
    }

    private void spawnPhantomSwords(MirrorBossSkillConfig.Combo5 combo5, MirrorBossSkillConfig.Settings settings) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        int count = Math.min(PHANTOM_SWORD_MAX_COUNT, Math.max(PHANTOM_SWORD_MIN_COUNT,
                combo5.phantomSwordCount));
        if (count <= 0) {
            return;
        }

        SlashBladeCompat.playMirrorSummonedSwordSpawnEffect(
                this.boss,
                this.phantomSwordPosition(this.phantomSwordSlot(0)),
                settings.debugLog
        );
        for (int index = 0; index < count; index++) {
            FormationSlot slot = this.phantomSwordSlot(index);
            Vec3 position = this.phantomSwordPosition(slot);
            MirrorBossPhantomSwordEntity sword = new MirrorBossPhantomSwordEntity(this.boss.level());
            sword.setPos(position.x, position.y, position.z);
            sword.configureStandby(
                    this.boss,
                    combo5.phantomSwordWarmupTicks + index,
                    combo5.phantomSwordLifetime,
                    combo5.phantomSwordSpeed,
                    combo5.phantomSwordDamage,
                    combo5.phantomSwordHitboxSize,
                    combo5.phantomSwordTargetRange,
                    (float) slot.horizontalOffset(),
                    (float) slot.verticalOffset(),
                    (float) combo5.phantomSwordVisualScale,
                    combo5.phantomSwordGrowTicks,
                    this.phantomSwordColor(index, count),
                    PHANTOM_SWORD_ROLL,
                    "combo3_ph2_phantom_sword"
            );
            level.addFreshEntity(sword);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 spawned phantom swords count={} damage={} warmup={} speed={}.",
                    this.boss.getUUID(), count, combo5.phantomSwordDamage,
                    combo5.phantomSwordWarmupTicks, combo5.phantomSwordSpeed);
        }
    }

    private FormationSlot phantomSwordSlot(int index) {
        FormationSlot base = PHANTOM_SWORD_BASE_SLOTS[Math.floorMod(index, PHANTOM_SWORD_BASE_SLOTS.length)];
        int ring = index / PHANTOM_SWORD_BASE_SLOTS.length;
        double multiplier = ring <= 0 ? 1.0D : ring + 1.0D;
        return new FormationSlot(base.horizontalOffset() * multiplier, base.verticalOffset() * multiplier);
    }

    private Vec3 phantomSwordPosition(FormationSlot slot) {
        Vec3 right = Vec3.directionFromRotation(0.0F, this.boss.getYRot() + 90.0F).normalize();
        return this.boss.position()
                .add(right.scale(slot.horizontalOffset()))
                .add(0.0D, slot.verticalOffset(), 0.0D);
    }

    private int phantomSwordColor(int index, int count) {
        float hue = (index / (float) Math.max(1, count) + this.boss.getRandom().nextFloat() * 0.06F) % 1.0F;
        float saturation = 0.72F + this.boss.getRandom().nextFloat() * 0.2F;
        float value = 0.88F + this.boss.getRandom().nextFloat() * 0.12F;
        return Mth.hsvToRgb(hue, saturation, value) & 0xFFFFFF;
    }

    private void startJudgementPredictionSample(ServerPlayer target) {
        this.judgementPredictionSamplePosition = target.position();
        this.hasJudgementPredictionSample = true;
    }

    private void lockJudgementPrediction(MirrorBossSkillConfig.Combo3 combo3,
                                         MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target,
                                         int index) {
        Vec3 sampleStart = this.hasJudgementPredictionSample ? this.judgementPredictionSamplePosition
                : target.position();
        Vec3 current = target.position();
        int elapsedTicks = Math.max(1, combo3.judgementPredictionSampleTicks);
        Vec3 horizontalVelocity = new Vec3(
                (current.x - sampleStart.x) / elapsedTicks,
                0.0D,
                (current.z - sampleStart.z) / elapsedTicks
        );
        double speed = horizontalVelocity.length();
        Vec3 predictedOffset = Vec3.ZERO;
        if (speed >= combo3.judgementPredictionMinSpeed) {
            predictedOffset = horizontalVelocity.scale(combo3.judgementPredictionTicks);
            double maxDistance = Math.max(0.0D, combo3.judgementPredictionMaxDistance);
            double distance = predictedOffset.length();
            if (distance > maxDistance && distance > 1.0E-4D) {
                predictedOffset = predictedOffset.normalize().scale(maxDistance);
            }
        }

        this.recordedTargetCutPosition = new Vec3(
                current.x + predictedOffset.x,
                current.y,
                current.z + predictedOffset.z
        );
        this.hasRecordedTargetCutPosition = true;
        this.hasJudgementPredictionSample = false;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 locked air judgement index={} sampleStart={} current={} speed={} offset={} predicted={}.",
                    this.boss.getUUID(), index, sampleStart, current, speed, predictedOffset,
                    this.recordedTargetCutPosition);
        }
    }

    private void firePredictedJudgement(MirrorBossSkillConfig.Combo3 combo3,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target,
                                        int index) {
        Vec3 position = this.hasRecordedTargetCutPosition ? this.recordedTargetCutPosition : target.position();
        this.fireTargetJudgement(combo3, settings, target, position, "air_" + (index + 1));
        this.recordedTargetCutPosition = Vec3.ZERO;
        this.hasRecordedTargetCutPosition = false;
    }

    private void fireTargetJudgement(MirrorBossSkillConfig.Combo3 combo3,
                                     MirrorBossSkillConfig.Settings settings,
                                     ServerPlayer target,
                                     Vec3 position,
                                     String label) {
        Vec3 visualPosition = position.add(0.0D, combo3.judgementCutYOffset, 0.0D);
        SlashBladeCompat.spawnMirrorJudgementCutVisual(this.boss, visualPosition, combo3.judgementCutLifetime,
                combo3.judgementCutColor, combo3.judgementCutScale, true, settings.debugLog);
        boolean damaged = false;
        if (MirrorBossAerialSmash.isInsideCircle(target.position(), position, combo3.judgementHitRadius,
                combo3.judgementHeightTolerance)) {
            damaged = SlashBladeCompat.applyMirrorDirectDamage(
                    this.boss,
                    target,
                    combo3.judgementDamage,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    "combo3_ph2_judgement_" + label
            );
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 fired judgement label={} position={} visualPosition={} damaged={}.",
                    this.boss.getUUID(), label, position, visualPosition, damaged);
        }
    }

    private void startFinalAirPrepare(MirrorBossSkillConfig.Combo3 combo3,
                                      MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target) {
        this.finalPrepareStarted = true;
        this.finalLandingPosition = MirrorBossAerialSmash.targetGroundedLandingPosition(this.boss, target);
        this.finalAirPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.finalLandingPosition,
                combo3.airHeight);
        Vec3 from = this.boss.position();

        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.lockFacingToTarget(target, settings, "final_slam_prepare_start");
        MirrorBossAfterimages.spawnTrail(this.boss, from, this.finalAirPosition, settings, FINAL_AFTERIMAGE_COUNT);
        this.moveBossForScriptedPosition(this.finalAirPosition);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, this.finalAirPosition);
        this.playCombo(combo3.finalPrepareCombo);
        MirrorBossWarningRing.spawn(this.boss, settings, FINAL_SLAM_PREPARE_TICKS, "combo3_ph2",
                "final_slam_prepare");
        MirrorBossAerialSmash.spawnTelegraph(this.boss, this.finalLandingPosition, FINAL_SLAM_PREPARE_TICKS,
                YELLOW_WARNING_COLOR, FINAL_SLAM_RADIUS);
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 final slam prepare landing={} air={} prepareTicks={}.",
                    this.boss.getUUID(), this.finalLandingPosition, this.finalAirPosition,
                    FINAL_SLAM_PREPARE_TICKS);
        }
    }

    private void startFinalFall(MirrorBossSkillConfig.Combo3 combo3,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.finalFalling = true;
        Vec3 fallStartPosition = this.boss.position();
        this.lockFacingToTarget(target, settings, "final_slam_fall");
        this.playCombo(MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        MirrorBossAfterimages.spawnTrail(this.boss, fallStartPosition, this.finalLandingPosition, settings,
                FINAL_AFTERIMAGE_COUNT);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 final slam fall start={} landing={}.",
                    this.boss.getUUID(), fallStartPosition, this.finalLandingPosition);
        }
    }

    private void landFinalSmash(MirrorBossSkillConfig.Combo3 combo3,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.finalFalling = false;
        this.finalLanded = true;
        this.finalBossLandingPosition = MirrorBossAerialSmash.bossLandingPosition(this.boss, target,
                this.finalLandingPosition, MirrorBossAerialSmash.DEFAULT_BOSS_LANDING_TARGET_DISTANCE);
        this.moveBossForScriptedPosition(this.finalBossLandingPosition);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.lockFacingToTarget(target, settings, "final_slam_land");
        boolean damaged = MirrorBossAerialSmash.applyLandingDamage(
                this.boss,
                target,
                this.finalLandingPosition,
                FINAL_SLAM_RADIUS,
                combo3.finalLandingDamage,
                settings,
                "combo3_ph2_final_slam"
        );
        MirrorBossLandingEffects.playNoFallingBlocks(this.boss, combo3, this.finalLandingPosition, FINAL_SLAM_RADIUS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 final slam landed tick={} damaged={} radius={}.",
                    this.boss.getUUID(), this.skillTick, damaged, FINAL_SLAM_RADIUS);
        }
    }

    private void holdRisingStarAnchor(boolean forceSync) {
        if (this.risingStarAnchorPosition == Vec3.ZERO) {
            return;
        }
        MirrorBossRisingStar.holdAnchor(this.boss, this.risingStarAnchorPosition, forceSync,
                this::syncBossPositionAndMotion);
    }

    private void moveBossForScriptedPosition(Vec3 position) {
        this.boss.teleportTo(position.x, position.y, position.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.syncBossPositionAndMotion();
    }

    private void moveBossForScriptedPositionFacing(Vec3 position, Vec3 lookAtPosition,
                                                   MirrorBossSkillConfig.Settings settings, String reason) {
        this.moveBossForScriptedPosition(position);
        this.lockFacingToPosition(lookAtPosition, settings, reason);
    }

    private void syncBossFor(int ticks) {
        this.bossSyncTicks = Math.max(this.bossSyncTicks, ticks);
    }

    private void tickPositionSync() {
        if (this.bossSyncTicks <= 0) {
            return;
        }
        this.syncBossPositionAndMotion();
        this.bossSyncTicks--;
    }

    private void syncBossPositionAndMotion() {
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundSetEntityMotionPacket(this.boss));
        }
    }

    private void lockFacingToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        this.lockFacingToPosition(target.position(), settings, reason);
    }

    private void lockFacingToPosition(Vec3 position, MirrorBossSkillConfig.Settings settings, String reason) {
        Vec3 horizontalDelta = new Vec3(position.x - this.boss.getX(), 0.0D, position.z - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, reason);
    }

    private void lockYawFromDirection(Vec3 horizontalDirection, MirrorBossSkillConfig.Settings settings,
                                      String reason) {
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDirection);
        if (yaw == null) {
            return;
        }
        this.lockedYaw = yaw;
        this.hasLockedYaw = true;
        this.boss.faceMirrorYaw(yaw, "combo3_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3_ph2 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo3_ph2:locked");
        }
    }

    private Vec3 currentHorizontalForward() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, this.boss.getYRot());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        return forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private void playCombo(String comboId) {
        ResourceLocation combo = this.parseComboId(comboId);
        if (combo != null) {
            SlashBladeCompat.playMirrorComboAnimation(this.boss, combo);
        }
    }

    private ResourceLocation parseComboId(String comboId) {
        try {
            return new ResourceLocation(comboId);
        } catch (RuntimeException exception) {
            StarFantasyMirrorBossMod.LOGGER.warn("Ignoring invalid mirror boss combo id '{}'.", comboId);
            return null;
        }
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo3 combo3, ServerPlayer target) {
        int vulnerableTicks = combo3.preSheatheVulnerableTicks;
        int finishTick = this.finishTick(combo3);
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= finishTick - vulnerableTicks
                && this.skillTick < finishTick;
        this.boss.setMirrorPreSheatheVulnerable(target, combo3.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo3Count, vulnerable, "combo3_ph2");
    }

    private void finish(MirrorBossSkillConfig.Combo3 combo3,
                        MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target,
                        String reason) {
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.clearMirrorPreSheatheVulnerable("combo3_ph2:" + reason);
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo3_ph2 reason={}.",
                    this.boss.getUUID(), reason);
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, combo3.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo3Count);
    }

    private int firstDriveWarningTicks() {
        return OPENING_PREPARE_TICKS + DRIVE_WARMUP_TICKS;
    }

    private int verticalComboTick() {
        return OPENING_PREPARE_TICKS;
    }

    private int verticalFireTick() {
        return OPENING_PREPARE_TICKS + DRIVE_WARMUP_TICKS;
    }

    private int horizontalComboTick() {
        return this.verticalFireTick() + Math.max(0, SECOND_DRIVE_WARNING_TICKS - DRIVE_WARMUP_TICKS);
    }

    private int horizontalFireTick() {
        return this.verticalFireTick() + SECOND_DRIVE_WARNING_TICKS;
    }

    private int risingTeleportTick(MirrorBossSkillConfig.Combo3 combo3) {
        return this.horizontalFireTick() + WAIT_AFTER_HORIZONTAL_DRIVE_TICKS;
    }

    private int risingStarTick(MirrorBossSkillConfig.Combo3 combo3) {
        return this.risingTeleportTick(combo3) + Math.max(0, combo3.risingChargeTicks);
    }

    private int airJudgementStartTick(MirrorBossSkillConfig.Combo3 combo3) {
        return this.risingStarTick(combo3) + AIR_JUDGEMENT_DELAY_AFTER_RISING_TICKS;
    }

    private int enhancedRisingClipTicks(MirrorBossSkillConfig.Combo5 combo5) {
        return Math.max(1, Math.min(combo5.risingBackstepTicks, AIR_JUDGEMENT_DELAY_AFTER_RISING_TICKS));
    }

    private int enhancedRisingCurveTicks(MirrorBossSkillConfig.Combo5 combo5) {
        return Math.max(1, combo5.risingBackstepTicks);
    }

    private int finalPrepareStartTick(MirrorBossSkillConfig.Combo3 combo3) {
        return this.airJudgementStartTick(combo3) + this.totalAirJudgementTicks() + 1;
    }

    private int airJudgementChargeTicks(int index) {
        return index == 0 ? FIRST_AIR_JUDGEMENT_CHARGE_TICKS : AIR_JUDGEMENT_CHARGE_TICKS;
    }

    private int airJudgementElapsedBefore(int index) {
        int elapsed = 0;
        for (int previous = 0; previous < index; previous++) {
            elapsed += this.airJudgementChargeTicks(previous);
        }
        return elapsed;
    }

    private int totalAirJudgementTicks() {
        return this.airJudgementElapsedBefore(AIR_JUDGEMENT_COUNT);
    }

    private int finalCleaveTick(MirrorBossSkillConfig.Combo3 combo3) {
        return Math.max(this.finalPrepareStartTick(combo3),
                this.finalLandingTick(combo3) - FINAL_SLAM_ACTION_LEAD_TICKS);
    }

    private int finalLandingTick(MirrorBossSkillConfig.Combo3 combo3) {
        return this.finalPrepareStartTick(combo3) + FINAL_SLAM_PREPARE_TICKS;
    }

    private int finishTick(MirrorBossSkillConfig.Combo3 combo3) {
        return this.finalLandingTick(combo3) + combo3.finishDelayTicks;
    }

    private static double[] driveYawOffsets(int count) {
        int safeCount = Math.max(1, count);
        double[] offsets = new double[safeCount];
        double start = -DRIVE_SLASH_YAW_STEP * (safeCount - 1) * 0.5D;
        for (int index = 0; index < safeCount; index++) {
            offsets[index] = start + index * DRIVE_SLASH_YAW_STEP;
        }
        return offsets;
    }

    private static Vec3 lerp(Vec3 from, Vec3 to, double progress) {
        return new Vec3(
                Mth.lerp(progress, from.x, to.x),
                Mth.lerp(progress, from.y, to.y),
                Mth.lerp(progress, from.z, to.z)
        );
    }

    private record FormationSlot(double horizontalOffset, double verticalOffset) {
    }
}
