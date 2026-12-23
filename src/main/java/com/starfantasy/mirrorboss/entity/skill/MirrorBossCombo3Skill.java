package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossCombo3Skill {
    private static final String NO_GRAVITY_REASON = "combo3";

    private final MirrorBossEntity boss;
    private boolean active;
    private int skillTick;
    private Vec3 recordedTargetCutPosition = Vec3.ZERO;
    private Vec3 judgementPredictionSamplePosition = Vec3.ZERO;
    private boolean hasRecordedTargetCutPosition;
    private boolean hasJudgementPredictionSample;
    private Vec3 finalLandingPosition = Vec3.ZERO;
    private Vec3 finalBossLandingPosition = Vec3.ZERO;
    private Vec3 finalAirPosition = Vec3.ZERO;
    private Vec3 risingStarAnchorPosition = Vec3.ZERO;
    private boolean finalFalling;
    private boolean finalLanded;
    private boolean hasLockedYaw;
    private float lockedYaw;
    private int pendingComboTick = -1;
    private String pendingComboId = "";

    public MirrorBossCombo3Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.active = false;
        this.skillTick = 0;
        this.recordedTargetCutPosition = Vec3.ZERO;
        this.judgementPredictionSamplePosition = Vec3.ZERO;
        this.hasRecordedTargetCutPosition = false;
        this.hasJudgementPredictionSample = false;
        this.finalLandingPosition = Vec3.ZERO;
        this.finalBossLandingPosition = Vec3.ZERO;
        this.finalAirPosition = Vec3.ZERO;
        this.risingStarAnchorPosition = Vec3.ZERO;
        this.finalFalling = false;
        this.finalLanded = false;
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.pendingComboTick = -1;
        this.pendingComboId = "";
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
    }

    public boolean start(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings, String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 start rejected reason={} targetPresent={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        this.backstepForInitialCharge(config, settings, target);
        this.lockFacingToTarget(target, settings, "judgement_initial_charge");
        this.breakAndScheduleCombo(config.judgementChargeCombo);
        this.spawnWarningRing(settings, config.initialChargeTicks, "judgement_initial_charge");

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo3 by {} target={} initialCharge={} followupCharge={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(),
                    config.initialChargeTicks, config.followupChargeTicks);
        }
        return true;
    }

    private void backstepForInitialCharge(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target) {
        if (config.initialBackstepDistance <= 0.0D) {
            return;
        }

        Vec3 from = this.boss.position();
        double currentDistance = MirrorBossMovementHelper.horizontalOffsetFromTarget(this.boss, target).length();
        double actualBackstepDistance = config.initialBackstepDistance;
        if (currentDistance + actualBackstepDistance < config.initialBackstepMinDistance) {
            actualBackstepDistance = Math.max(0.0D, config.initialBackstepMinDistance - currentDistance);
        }
        if (actualBackstepDistance <= 0.0D) {
            return;
        }

        Vec3 destination = MirrorBossMovementHelper.backstepFromCurrentGroundedDestination(
                this.boss,
                target,
                actualBackstepDistance
        );
        MirrorBossMovementHelper.teleportWithEnderEffects(this.boss, destination, config.initialBackstepAfterimageCount);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 initial backstep from={} to={} currentDistance={} preferredDistance={} minDistance={} actualDistance={} afterimages={}.",
                    this.boss.getUUID(), from, destination, currentDistance, config.initialBackstepDistance,
                    config.initialBackstepMinDistance, actualBackstepDistance, config.initialBackstepAfterimageCount);
        }
    }

    public void tickActive(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings) {
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            this.finish(config, settings, null);
            return;
        }

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        if (!this.finalLanded && this.skillTick >= this.finalAirPrepareTick(config)) {
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        }
        this.applyLockedYaw();

        if (this.skillTick <= this.finalJudgementFireTick(config)) {
            this.lockFacingToTarget(target, settings, "judgement_charge");
        }

        this.tickPendingComboAnimation(settings);
        this.tickJudgementSequence(config, settings, target);
        this.tickRisingSequence(config, settings, target);
        this.tickFinalAerialSequence(config, settings, target);
        this.updatePreSheatheVulnerability(config, target);

        if (this.skillTick >= this.finishTick(config)) {
            this.finish(config, settings, target);
            return;
        }

        this.skillTick++;
    }

    private void tickJudgementSequence(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target) {
        for (int index = 0; index < config.judgementCutCount; index++) {
            int sampleStartTick = this.judgementPredictionSampleStartTick(config, index);
            int sampleLockTick = this.judgementPredictionLockTick(config, index);
            int fireTick = this.judgementFireTick(config, index);
            if (this.skillTick == sampleStartTick) {
                this.startJudgementPredictionSample(target);
            }
            if (this.skillTick == sampleLockTick) {
                this.lockJudgementPrediction(config, settings, target, index);
            }
            if (this.skillTick == fireTick) {
                this.firePredictedJudgement(config, settings, target, index);
                this.beginNextJudgementCharge(config, settings, index);
            }
        }
    }

    private void startJudgementPredictionSample(ServerPlayer target) {
        this.judgementPredictionSamplePosition = target.position();
        this.hasJudgementPredictionSample = true;
    }

    private void lockJudgementPrediction(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target, int index) {
        Vec3 sampleStart = this.hasJudgementPredictionSample ? this.judgementPredictionSamplePosition : target.position();
        Vec3 current = target.position();
        int elapsedTicks = Math.max(1, this.judgementPredictionLockTick(config, index)
                - this.judgementPredictionSampleStartTick(config, index));
        Vec3 horizontalVelocity = new Vec3(
                (current.x - sampleStart.x) / elapsedTicks,
                0.0D,
                (current.z - sampleStart.z) / elapsedTicks
        );
        double speed = horizontalVelocity.length();
        Vec3 predictedOffset = Vec3.ZERO;
        if (speed >= config.judgementPredictionMinSpeed) {
            predictedOffset = horizontalVelocity.scale(config.judgementPredictionTicks);
            double maxDistance = Math.max(0.0D, config.judgementPredictionMaxDistance);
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
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 locked predicted judgement index={} sampleStart={} current={} speed={} offset={} predicted={}.",
                    this.boss.getUUID(), index, sampleStart, current, speed, predictedOffset, this.recordedTargetCutPosition);
        }
    }

    private void firePredictedJudgement(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target, int index) {
        Vec3 position = this.hasRecordedTargetCutPosition ? this.recordedTargetCutPosition : target.position();
        this.fireTargetJudgement(config, settings, target, position, "prediction_" + (index + 1));
        this.recordedTargetCutPosition = Vec3.ZERO;
        this.hasRecordedTargetCutPosition = false;
    }

    private void beginNextJudgementCharge(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                          int index) {
        if (index + 1 >= config.judgementCutCount) {
            return;
        }
        this.breakAndScheduleCombo(config.judgementChargeCombo);
        this.spawnWarningRing(settings, this.judgementChargeTicks(config, index + 1),
                "judgement_prediction_" + (index + 2) + "_charge");
    }

    private void tickRisingSequence(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target) {
        int teleportTick = this.behindTeleportTick(config);
        int risingTick = this.risingStarTick(config);
        int finalAirPrepareTick = this.finalAirPrepareTick(config);
        if (this.skillTick == teleportTick) {
            this.teleportBehindTarget(config, settings, target);
            this.playCombo(config.risingChargeCombo);
            this.spawnWarningRing(settings, config.risingChargeTicks, "rising_star_charge");
        }
        if (this.skillTick >= teleportTick && this.skillTick < finalAirPrepareTick) {
            String reason = this.skillTick < risingTick ? "rising_star_charge" : "rising_star_track";
            this.lockFacingToTarget(target, settings, reason);
        }
        if (config.risingStarStationary && this.skillTick >= teleportTick && this.skillTick < risingTick) {
            this.holdRisingStarAnchor(true);
        }
        if (this.skillTick == risingTick) {
            this.lockFacingToTarget(target, settings, "rising_star");
            if (this.risingStarAnchorPosition == Vec3.ZERO) {
                this.risingStarAnchorPosition = this.boss.position();
            }
            this.playCombo(config.risingStarCombo);
            this.startRisingStarMotion(config);
            if (config.risingStarStationary) {
                this.holdRisingStarAnchor(true);
            }
            this.spawnRisingStarSlash(config, settings, target, "rising_star_1");
        }
        if (this.skillTick > risingTick && this.skillTick < risingTick + 3) {
            this.startRisingStarMotion(config);
        }
        if (config.risingStarStationary && this.skillTick > risingTick && this.skillTick < finalAirPrepareTick) {
            this.holdRisingStarAnchor(true);
        }
        if (this.skillTick == risingTick + config.risingSecondHitTick) {
            this.lockFacingToTarget(target, settings, "rising_star_second");
            this.spawnRisingStarSlash(config, settings, target, "rising_star_2");
        }
    }

    private void tickFinalAerialSequence(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target) {
        int airPrepareTick = this.finalAirPrepareTick(config);
        int cleaveTick = this.finalCleaveTick(config);
        int landingTick = this.finalLandingTick(config);

        if (this.skillTick == airPrepareTick) {
            this.startFinalAirPrepare(config, settings, target);
        }
        if (this.skillTick >= airPrepareTick && this.skillTick < cleaveTick) {
            this.lockFacingToTarget(target, settings, "final_air_prepare");
            this.moveBossForScriptedPosition(this.finalAirPosition);
        }
        if (this.skillTick == cleaveTick) {
            this.startFinalFall(config, settings, target);
        }
        if (this.skillTick == landingTick) {
            this.landFinalSmash(config, settings, target);
        }
        if (this.finalLanded && this.skillTick > landingTick && this.skillTick < this.finishTick(config)) {
            Vec3 holdPosition = this.finalBossLandingPosition == Vec3.ZERO
                    ? this.finalLandingPosition : this.finalBossLandingPosition;
            this.moveBossForScriptedPosition(holdPosition);
        }
    }

    private void teleportBehindTarget(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target) {
        Vec3 from = this.boss.position();
        Vec3 destination = MirrorBossMovementHelper.targetBackGroundedDestination(this.boss, target,
                config.risingTeleportDistance);
        this.lockFacingToTarget(target, settings, "behind_teleport");
        MirrorBossAfterimages.spawnTrail(this.boss, from, destination, settings, config.risingTeleportAfterimageCount);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
        this.moveBossForScriptedPosition(destination);
        this.risingStarAnchorPosition = destination;
        MirrorBossMovementHelper.playTeleportEffects(this.boss, destination);
        this.lockFacingToTarget(target, settings, "behind_teleport_arrive");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 teleported behind target={} from={} to={}.",
                    this.boss.getUUID(), target.getUUID(), from, destination);
        }
    }

    private void startRisingStarMotion(MirrorBossSkillConfig.Combo3 config) {
        MirrorBossRisingStar.startVerticalMotion(this.boss, config.risingStarVerticalMotion, true);
    }

    private void holdRisingStarAnchor(boolean forceSync) {
        if (this.risingStarAnchorPosition == Vec3.ZERO) {
            return;
        }
        MirrorBossRisingStar.holdAnchor(this.boss, this.risingStarAnchorPosition, forceSync,
                this::syncBossPositionAndMotion);
    }

    private void spawnRisingStarSlash(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target, String label) {
        MirrorBossRisingStar.spawnSlash(this.boss, target, settings, this.skillTick,
                new MirrorBossRisingStar.Params(config.risingStarDamage, config.risingStarHitRange,
                        config.risingStarHitAngleDegrees, config.risingStarHeightTolerance, config.risingSlashSize),
                label, "combo3");
    }

    private void startFinalAirPrepare(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target) {
        this.finalLandingPosition = MirrorBossAerialSmash.targetGroundedLandingPosition(this.boss, target);
        this.finalAirPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.finalLandingPosition, config.airHeight);
        Vec3 from = this.boss.position();

        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.lockFacingToTarget(target, settings, "final_air_prepare_start");
        MirrorBossAfterimages.spawnTrail(this.boss, from, this.finalAirPosition,
                settings, MirrorBossSkillConfig.afterimage().combo3Count);
        this.moveBossForScriptedPosition(this.finalAirPosition);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, this.finalAirPosition);
        this.playCombo(config.finalPrepareCombo);
        int landingDelayTicks = MirrorBossAerialSmash.landingDelayTicks(config.finalAirPrepareTicks);
        this.spawnWarningRing(settings, landingDelayTicks, "final_air_prepare");
        MirrorBossAerialSmash.spawnTelegraph(this.boss, this.finalLandingPosition, landingDelayTicks,
                config.finalTelegraphColor, config.finalLandingRadius);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 final air prepare landing={} air={} prepareTicks={} actionLeadTicks={} landingDelayTicks={}.",
                    this.boss.getUUID(), this.finalLandingPosition, this.finalAirPosition, config.finalAirPrepareTicks,
                    MirrorBossAerialSmash.ACTION_LEAD_TICKS, landingDelayTicks);
        }
    }

    private void startFinalFall(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.finalFalling = true;
        Vec3 fallStartPosition = this.boss.position();
        this.lockFacingToTarget(target, settings, "final_aerial_cleave");
        this.playCombo(MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        MirrorBossAfterimages.spawnTrail(this.boss, fallStartPosition, this.finalLandingPosition,
                settings, MirrorBossAerialSmash.AFTERIMAGE_COUNT);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 final aerial cleave action tick={} start={} landing={} leadTicks={}.",
                    this.boss.getUUID(), this.skillTick, fallStartPosition,
                    this.finalLandingPosition, MirrorBossAerialSmash.ACTION_LEAD_TICKS);
        }
    }

    private void landFinalSmash(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.finalFalling = false;
        this.finalLanded = true;
        this.finalBossLandingPosition = MirrorBossAerialSmash.bossLandingPosition(this.boss, target,
                this.finalLandingPosition, MirrorBossAerialSmash.DEFAULT_BOSS_LANDING_TARGET_DISTANCE);
        this.moveBossForScriptedPosition(this.finalBossLandingPosition);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.lockFacingToTarget(target, settings, "final_landing");
        boolean damaged = MirrorBossAerialSmash.applyLandingDamage(
                this.boss,
                target,
                this.finalLandingPosition,
                config.finalLandingRadius,
                config.finalLandingDamage,
                settings,
                "combo3_final_landing"
        );
        MirrorBossLandingEffects.play(this.boss, config, this.finalLandingPosition);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 final landed tick={} damaged={} radius={}.",
                    this.boss.getUUID(), this.skillTick, damaged, config.finalLandingRadius);
        }
    }

    private void fireTargetJudgement(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings,
                                     ServerPlayer target, Vec3 position, String label) {
        Vec3 visualPosition = position.add(0.0D, config.judgementCutYOffset, 0.0D);
        SlashBladeCompat.spawnMirrorJudgementCutVisual(this.boss, visualPosition, config.judgementCutLifetime,
                config.judgementCutColor, config.judgementCutScale, true, settings.debugLog);
        boolean damaged = false;
        if (isInsideCircle(target.position(), position, config.judgementHitRadius, config.judgementHeightTolerance)) {
            damaged = SlashBladeCompat.applyMirrorDirectDamage(
                    this.boss,
                    target,
                    config.judgementDamage,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    "combo3_judgement_" + label
            );
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 fired target judgement label={} position={} visualPosition={} damaged={}.",
                    this.boss.getUUID(), label, position, visualPosition, damaged);
        }
    }

    private void moveBossForScriptedPosition(Vec3 position) {
        this.boss.teleportTo(position.x, position.y, position.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.syncBossPosition();
    }

    private void syncBossPositionAndMotion() {
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundSetEntityMotionPacket(this.boss));
        }
    }

    private void syncBossPosition() {
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
        }
    }

    private void lockFacingToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, reason);
    }

    private void lockYawFromDirection(Vec3 horizontalDirection, MirrorBossSkillConfig.Settings settings, String reason) {
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDirection);
        if (yaw == null) {
            return;
        }
        this.lockedYaw = yaw;
        this.hasLockedYaw = true;
        this.boss.faceMirrorYaw(yaw, "combo3:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo3:locked");
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks, "combo3", reason);
    }

    private void playCombo(String comboId) {
        ResourceLocation combo = parseComboId(comboId);
        if (combo != null) {
            SlashBladeCompat.playMirrorComboAnimation(this.boss, combo);
        }
    }

    private void breakAndScheduleCombo(String comboId) {
        SlashBladeCompat.resetMirrorCombo(this.boss);
        this.pendingComboId = comboId;
        this.pendingComboTick = this.skillTick + 1;
    }

    private void tickPendingComboAnimation(MirrorBossSkillConfig.Settings settings) {
        if (this.pendingComboTick < 0 || this.skillTick < this.pendingComboTick) {
            return;
        }
        String comboId = this.pendingComboId;
        this.pendingComboTick = -1;
        this.pendingComboId = "";
        if (comboId == null || comboId.isBlank()) {
            return;
        }
        this.playCombo(comboId);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo3 played scheduled combo={} tick={}.",
                    this.boss.getUUID(), comboId, this.skillTick);
        }
    }

    private void finish(MirrorBossSkillConfig.Combo3 config, MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo3.", this.boss.getUUID());
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo3Count);
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo3 config, ServerPlayer target) {
        int vulnerableTicks = config.preSheatheVulnerableTicks;
        int finishTick = this.finishTick(config);
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= finishTick - vulnerableTicks
                && this.skillTick < finishTick;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo3Count, vulnerable, "combo3");
    }

    private ResourceLocation parseComboId(String comboId) {
        try {
            return new ResourceLocation(comboId);
        } catch (RuntimeException exception) {
            StarFantasyMirrorBossMod.LOGGER.warn("Ignoring invalid mirror boss combo id '{}'.", comboId);
            return null;
        }
    }

    private int initialFireTick(MirrorBossSkillConfig.Combo3 config) {
        return config.initialChargeTicks;
    }

    private int judgementChargeStartTick(MirrorBossSkillConfig.Combo3 config, int index) {
        if (index <= 0) {
            return 0;
        }
        return this.initialFireTick(config) + (index - 1) * config.followupChargeTicks;
    }

    private int judgementChargeTicks(MirrorBossSkillConfig.Combo3 config, int index) {
        return index <= 0 ? config.initialChargeTicks : config.followupChargeTicks;
    }

    private int judgementFireTick(MirrorBossSkillConfig.Combo3 config, int index) {
        return this.judgementChargeStartTick(config, index) + this.judgementChargeTicks(config, index);
    }

    private int judgementPredictionLockTick(MirrorBossSkillConfig.Combo3 config, int index) {
        int chargeStart = this.judgementChargeStartTick(config, index);
        int fireTick = this.judgementFireTick(config, index);
        return Math.max(chargeStart + 1, fireTick - config.judgementPredictionReleaseDelayTicks);
    }

    private int judgementPredictionSampleStartTick(MirrorBossSkillConfig.Combo3 config, int index) {
        int chargeStart = this.judgementChargeStartTick(config, index);
        int lockTick = this.judgementPredictionLockTick(config, index);
        return Math.max(chargeStart, lockTick - config.judgementPredictionSampleTicks);
    }

    private int finalJudgementFireTick(MirrorBossSkillConfig.Combo3 config) {
        return this.judgementFireTick(config, Math.max(0, config.judgementCutCount - 1));
    }

    private int behindTeleportTick(MirrorBossSkillConfig.Combo3 config) {
        return this.finalJudgementFireTick(config) + config.waitAfterJudgementTicks;
    }

    private int risingStarTick(MirrorBossSkillConfig.Combo3 config) {
        return this.behindTeleportTick(config) + config.risingChargeTicks;
    }

    private int finalAirPrepareTick(MirrorBossSkillConfig.Combo3 config) {
        return this.risingStarTick(config) + config.risingToAirPrepareDelayTicks;
    }

    private int finalCleaveTick(MirrorBossSkillConfig.Combo3 config) {
        return MirrorBossAerialSmash.actionTick(this.finalAirPrepareTick(config), config.finalAirPrepareTicks);
    }

    private int finalLandingTick(MirrorBossSkillConfig.Combo3 config) {
        return MirrorBossAerialSmash.landingTick(this.finalAirPrepareTick(config), config.finalAirPrepareTicks);
    }

    private int finalLandingDelayTicks(MirrorBossSkillConfig.Combo3 config) {
        return MirrorBossAerialSmash.landingDelayTicks(config.finalAirPrepareTicks);
    }

    private int finishTick(MirrorBossSkillConfig.Combo3 config) {
        return this.finalLandingTick(config) + config.finishDelayTicks;
    }

    private static boolean isInsideCircle(Vec3 target, Vec3 center, double radius, double heightTolerance) {
        return horizontalDistance(target, center) <= radius
                && Math.abs(target.y - center.y) <= heightTolerance;
    }

    private static double horizontalDistance(Vec3 first, Vec3 second) {
        double dx = first.x - second.x;
        double dz = first.z - second.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
