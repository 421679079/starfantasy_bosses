package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashDriveEntity;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo4Skill {
    private static final String NO_GRAVITY_REASON = "combo4";
    private static final float AERIAL_RAVE_A1_ROLL = -20.0F;
    private static final float AERIAL_RAVE_A2_ROLL = 150.0F;
    private static final double COMBO_C_CROSS_ANCHOR_DISTANCE = 3.0D;

    private final MirrorBossEntity boss;
    private final MirrorBossRapidSlashDash rapidSlashDash = new MirrorBossRapidSlashDash();
    private final MirrorBossApproachStep approachStep = new MirrorBossApproachStep();
    private boolean active;
    private int runtimeRevision;
    private int skillTick;
    private Vec3 risingStarAnchorPosition = Vec3.ZERO;
    private boolean hasRisingStarAnchor;
    private Vec3 aerialAnchorPosition = Vec3.ZERO;
    private boolean hasAerialAnchor;
    private Vec3 finalLandingPosition = Vec3.ZERO;
    private Vec3 finalBossLandingPosition = Vec3.ZERO;
    private Vec3 finalAirPosition = Vec3.ZERO;
    private boolean finalPreparing;
    private boolean finalFalling;
    private boolean finalLanded;
    private boolean hasLockedYaw;
    private float lockedYaw;
    private int comboCStartTick = -1;
    private boolean comboCCrossSpawned;
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();

    public MirrorBossCombo4Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        this.active = false;
        this.skillTick = 0;
        this.rapidSlashDash.reset();
        this.approachStep.reset();
        this.risingStarAnchorPosition = Vec3.ZERO;
        this.hasRisingStarAnchor = false;
        this.aerialAnchorPosition = Vec3.ZERO;
        this.hasAerialAnchor = false;
        this.finalLandingPosition = Vec3.ZERO;
        this.finalBossLandingPosition = Vec3.ZERO;
        this.finalAirPosition = Vec3.ZERO;
        this.finalPreparing = false;
        this.finalFalling = false;
        this.finalLanded = false;
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.comboCStartTick = -1;
        this.comboCCrossSpawned = false;
        this.pendingSlashDamages.clear();
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
    }

    public boolean start(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings, String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 start rejected reason={} targetPresent={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        this.teleportToPlayerFront(config, settings, target);
        this.lockFacingToTarget(target, settings, "charge");
        this.playCombo(config.chargeCombo);
        this.spawnRapidSlashWarningRing(settings, config.chargeTicks, "combo4_rapid_slash_charge");

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo4 by {} target={} chargeTicks={} rapidTick={} risingTick={} aerialStart={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), config.chargeTicks,
                    this.rapidSlashTick(config), this.risingStarTick(config), this.aerialRaveStartTick(config));
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            this.finish(config, settings, null, true);
            return;
        }

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        this.applyLockedYaw();

        if (this.skillTick < this.rapidSlashTick(config)) {
            this.lockFacingToTarget(target, settings, "charge_track");
        }
        if (this.skillTick >= this.risingStarTick(config) && !this.finalLanded) {
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        }

        this.tickRapidSlashSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickRisingStarSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickAerialRaveSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickFinalSmashSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickGroundComboSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickScriptedPositionHolds(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickApproachStep(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickSlashHitEvents(config, settings, MirrorBossSkillConfig.hitEvents(), target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (!this.tickDelayedSlashDamages(settings, target)) return;
        this.updatePreSheatheVulnerability(config, target);

        FinishCheck finishCheck = this.shouldFinishAfterComboC(config);
        if (finishCheck.shouldFinish()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 finish detected skillTick={} comboCStartTick={} sheatheDetected={}.",
                        this.boss.getUUID(), this.skillTick, this.comboCStartTick, finishCheck.sheatheDetected());
            }
            this.finish(config, settings, target, finishCheck.sheatheDetected());
            return;
        }

        this.skillTick++;
    }

    private void teleportToPlayerFront(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target) {
        Vec3 from = this.boss.position();
        Vec3 destination = MirrorBossMovementHelper.targetFrontGroundedDestination(this.boss, target,
                config.frontTeleportDistance);
        MirrorBossMovementHelper.teleportWithEnderEffects(this.boss, destination, config.frontTeleportAfterimageCount);
        this.lockFacingToTarget(target, settings, "front_teleport");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 front teleport from={} to={} distance={} afterimages={}.",
                    this.boss.getUUID(), from, destination, config.frontTeleportDistance, config.frontTeleportAfterimageCount);
        }
    }

    private void tickRapidSlashSequence(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (this.skillTick == this.rapidSlashTick(config)) {
            this.startRapidSlashDash(config, settings, target);
        }
        this.tickRapidSlashDash(config, settings, target);
    }

    private void startRapidSlashDash(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                     ServerPlayer target) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        if (horizontalDelta.lengthSqr() < 1.0E-4D) {
            horizontalDelta = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        }

        this.lockYawFromDirection(horizontalDelta, settings, "rapid_slash_dash");
        MirrorBossRapidSlashDash.StartResult dash = this.rapidSlashDash.start(
                this.boss,
                horizontalDelta,
                config.rapidSlashDashDistance,
                config.rapidSlashDashTicks
        );
        this.playCombo(config.rapidSlashCombo);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 rapid_slash dash start skillTick={} direction={} distance={} ticks={} perTick={} yaw={}.",
                    this.boss.getUUID(), this.skillTick, dash.direction(), config.rapidSlashDashDistance,
                    dash.ticksRemaining(), dash.distancePerTick(), this.lockedYaw);
        }
    }

    private void tickRapidSlashDash(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target) {
        if (!this.rapidSlashDash.canTick()) {
            return;
        }

        this.applyLockedYaw();
        Vec3 before = this.rapidSlashDash.tick(this.boss);
        boolean damaged = this.rapidSlashDash.tryApplyDamage(
                this.boss,
                target,
                config.rapidSlashDamage,
                config.rapidSlashHitWidth,
                config.rapidSlashHitHeightTolerance,
                settings,
                "combo4_rapid_slash"
        );
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 rapid_slash dash tick skillTick={} before={} after={} perTick={} remaining={} damaged={}.",
                    this.boss.getUUID(), this.skillTick, before, this.boss.position(),
                    this.rapidSlashDash.distancePerTick(), this.rapidSlashDash.ticksRemaining(), damaged);
        }
    }

    private void tickRisingStarSequence(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        int risingTick = this.risingStarTick(config);
        int aerialStartTick = this.aerialRaveStartTick(config);
        if (this.skillTick >= risingTick && this.skillTick < aerialStartTick) {
            this.lockFacingToTarget(target, settings, "rising_track");
        }
        if (this.skillTick == risingTick) {
            this.lockFacingToTarget(target, settings, "rising_star");
            this.risingStarAnchorPosition = this.boss.position();
            this.hasRisingStarAnchor = true;
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
            this.playCombo(config.risingStarCombo);
            this.startRisingStarMotion(config);
            this.spawnRisingStarSlash(config, settings, target, "rising_star_1");
        }
        if (this.skillTick > risingTick && this.skillTick < risingTick + 3) {
            this.startRisingStarMotion(config);
        }
        if (this.skillTick == risingTick + 3) {
            this.boss.setDeltaMovement(Vec3.ZERO);
            this.boss.fallDistance = 0.0F;
            this.syncBossPositionAndMotion();
        }
        if (config.risingStarStationary && this.skillTick >= risingTick && this.skillTick < aerialStartTick) {
            this.holdRisingStarAnchor(true);
        }
        if (this.skillTick == risingTick + config.risingSecondHitTick) {
            this.lockFacingToTarget(target, settings, "rising_star_second");
            this.spawnRisingStarSlash(config, settings, target, "rising_star_2");
        }
    }

    private void startRisingStarMotion(MirrorBossSkillConfig.Combo4 config) {
        MirrorBossRisingStar.startVerticalMotion(this.boss, config.risingStarVerticalMotion, false);
    }

    private void holdRisingStarAnchor(boolean forceSync) {
        if (!this.hasRisingStarAnchor) {
            return;
        }
        MirrorBossRisingStar.holdAnchor(this.boss, this.risingStarAnchorPosition, forceSync,
                this::syncBossPositionAndMotion);
    }

    private void spawnRisingStarSlash(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target, String label) {
        MirrorBossRisingStar.spawnSlash(this.boss, target, settings, this.skillTick,
                new MirrorBossRisingStar.Params(config.risingStarDamage, config.risingStarHitRange,
                        config.risingStarHitAngleDegrees, config.risingStarHeightTolerance, config.risingSlashSize),
                label, "combo4");
    }

    private void tickAerialRaveSequence(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        int aerialStartTick = this.aerialRaveStartTick(config);
        int finalPrepareStartTick = this.finalPrepareStartTick(config);
        if (this.skillTick >= aerialStartTick && this.skillTick < finalPrepareStartTick) {
            this.ensureAerialAnchor();
            this.lockFacingToTarget(target, settings, "aerial_rave_track");
        }

        for (int index = 0; index < 4; index++) {
            int startTick = this.aerialRaveStartTick(config, index);
            boolean a1 = index % 2 == 0;
            if (this.skillTick == startTick) {
                this.ensureAerialAnchor();
                this.lockFacingToTarget(target, settings, "aerial_rave_" + (index + 1));
                this.playCombo(a1 ? config.aerialRaveA1Combo : config.aerialRaveA2Combo);
            }
            if (this.skillTick == startTick + config.aerialRaveHitTick) {
                this.ensureAerialAnchor();
                this.lockFacingToTarget(target, settings, "aerial_rave_hit_" + (index + 1));
                this.spawnAerialRaveSlash(config, settings, target,
                        (a1 ? "aerial_rave_a1_" : "aerial_rave_a2_") + (index / 2 + 1),
                        a1 ? AERIAL_RAVE_A1_ROLL : AERIAL_RAVE_A2_ROLL);
            }
        }
    }

    private void ensureAerialAnchor() {
        if (this.hasAerialAnchor) {
            return;
        }
        this.aerialAnchorPosition = this.boss.position();
        this.hasAerialAnchor = true;
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.syncBossPositionAndMotion();
    }

    private void spawnAerialRaveSlash(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target, String label, float roll) {
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                label,
                this.skillTick,
                roll,
                config.aerialRaveDamage,
                false,
                false
        );
        hitEvent.slashSize = config.aerialRaveSlashSize;
        hitEvent.hitRange = config.aerialRaveHitRange;
        hitEvent.hitAngleDegrees = config.aerialRaveHitAngleDegrees;
        hitEvent.hitHeightTolerance = config.aerialRaveHeightTolerance;
        SlashBladeCompat.SlashVisualsResult slashVisuals = SlashBladeCompat.spawnMirrorSlashVisualsDetailed(
                this.boss,
                hitEvent,
                settings,
                settings.debugLog
        );
        boolean spawned = slashVisuals.primaryVisualSpawned();
        boolean damaged = SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, hitEvent, settings, settings.debugLog);
        boolean driveSpawned = this.spawnAerialRaveDrives(config, settings, target, roll, label, slashVisuals);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 aerial_rave hit label={} roll={} spawned={} damaged={} driveSpawned={}.",
                    this.boss.getUUID(), label, roll, spawned, damaged, driveSpawned);
        }
    }

    private boolean spawnAerialRaveDrives(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target, float roll, String label,
                                          SlashBladeCompat.SlashVisualsResult slashVisuals) {
        if (!config.aerialRaveDriveEnabled || this.boss.level().isClientSide()) {
            return false;
        }

        Vec3 basePosition = this.boss.position().add(0.0D, config.aerialRaveDriveYOffset, 0.0D);
        Vec3 targetPosition = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        Vec3 horizontalAim = new Vec3(targetPosition.x - basePosition.x, 0.0D, targetPosition.z - basePosition.z);
        if (horizontalAim.lengthSqr() < 1.0E-4D) {
            horizontalAim = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        } else {
            horizontalAim = horizontalAim.normalize();
        }
        Vec3 position = basePosition.add(horizontalAim.scale(0.45D));
        Vec3 direction = this.aerialRaveDriveDirection(position, targetPosition, horizontalAim);

        boolean spawned = this.spawnAerialRaveDrive(
                config,
                position,
                direction,
                slashVisuals.primaryColor(),
                roll,
                true,
                "combo4_drive_" + label
        );
        if (settings.doubleSlashVisual && slashVisuals.mirroredColor() != null) {
            boolean mirroredSpawned = this.spawnAerialRaveDrive(
                    config,
                    position,
                    direction,
                    slashVisuals.mirroredColor(),
                    -roll,
                    false,
                    "combo4_drive_" + label + "_mirror"
            );
            spawned = spawned || mirroredSpawned;
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 aerial_rave drive label={} direction={} yaw={} pitch={} color={} mirroredColor={} spawned={}.",
                    this.boss.getUUID(), label, direction, MirrorBossSlashDriveEntity.yawFromMotion(direction),
                    MirrorBossSlashDriveEntity.pitchFromMotion(direction), slashVisuals.primaryColor(),
                    slashVisuals.mirroredColor(), spawned);
        }
        return spawned;
    }

    private Vec3 aerialRaveDriveDirection(Vec3 position, Vec3 targetPosition, Vec3 fallbackHorizontal) {
        Vec3 direction = targetPosition.subtract(position);
        if (direction.lengthSqr() >= 1.0E-4D) {
            return direction.normalize();
        }
        if (fallbackHorizontal.lengthSqr() >= 1.0E-4D) {
            return fallbackHorizontal.normalize();
        }
        return MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
    }

    private boolean spawnAerialRaveDrive(MirrorBossSkillConfig.Combo4 config, Vec3 position, Vec3 direction,
                                         int color, float roll, boolean damageEnabled, String label) {
        MirrorBossSlashDriveEntity drive = new MirrorBossSlashDriveEntity(
                this.boss.level(),
                this.boss,
                position,
                direction,
                color,
                (float) config.aerialRaveDriveSize,
                (float) config.aerialRaveDriveHitboxSize,
                config.aerialRaveDriveSpeed,
                config.aerialRaveDriveLifetime,
                config.aerialRaveDriveDamage,
                roll,
                damageEnabled,
                label,
                false
        );
        return this.boss.level().addFreshEntity(drive);
    }

    private void tickFinalSmashSequence(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        int prepareStartTick = this.finalPrepareStartTick(config);
        int fallStartTick = this.finalFallStartTick(config);
        int landingTick = this.finalLandingTick(config);

        if (this.skillTick == prepareStartTick) {
            this.startFinalSmashPrepare(config, settings, target);
        }
        if (this.finalPreparing && this.skillTick >= prepareStartTick && this.skillTick < fallStartTick) {
            this.lockFacingToTarget(target, settings, "final_smash_prepare");
            this.moveBossForScriptedPosition(this.finalAirPosition);
        }
        if (this.skillTick == fallStartTick) {
            this.startFinalFall(config, settings, target);
        }
        if (this.skillTick == landingTick) {
            this.landFinalSmash(config, settings, target);
        }
    }

    private void startFinalSmashPrepare(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        this.finalPreparing = true;
        this.finalLandingPosition = MirrorBossAerialSmash.targetGroundedLandingPosition(this.boss, target);
        this.finalAirPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.finalLandingPosition, config.finalAirHeight);
        Vec3 from = this.boss.position();
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.lockFacingToTarget(target, settings, "final_smash_prepare_start");
        MirrorBossAfterimages.spawnTrail(this.boss, from, this.finalAirPosition,
                settings, config.finalTeleportAfterimageCount);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
        this.moveBossForScriptedPosition(this.finalAirPosition);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, this.finalAirPosition);
        this.playCombo(config.finalPrepareCombo);
        MirrorBossAerialSmash.spawnTelegraph(this.boss, this.finalLandingPosition, config.finalPrepareTicks,
                config.finalTelegraphColor, config.finalLandingRadius);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 final smash prepare landing={} air={} prepareTicks={} actionLeadTicks={} afterimages={}.",
                    this.boss.getUUID(), this.finalLandingPosition, this.finalAirPosition,
                    config.finalPrepareTicks, MirrorBossAerialSmash.ACTION_LEAD_TICKS, config.finalTeleportAfterimageCount);
        }
    }

    private void startFinalFall(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.finalPreparing = false;
        this.finalFalling = true;
        Vec3 fallStartPosition = this.boss.position();
        this.lockFacingToTarget(target, settings, "final_aerial_cleave");
        this.playCombo(MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        MirrorBossAfterimages.spawnTrail(this.boss, fallStartPosition, this.finalLandingPosition,
                settings, MirrorBossAerialSmash.AFTERIMAGE_COUNT);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 final aerial cleave action tick={} start={} landing={} leadTicks={}.",
                    this.boss.getUUID(), this.skillTick, fallStartPosition,
                    this.finalLandingPosition, MirrorBossAerialSmash.ACTION_LEAD_TICKS);
        }
    }

    private void landFinalSmash(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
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
                "combo4_final_landing"
        );
        MirrorBossLandingEffects.play(this.boss, config, this.finalLandingPosition);
        this.spawnWarningRing(settings, config.postLandingWarningTicks, "post_final_landing");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 final landed tick={} damaged={} radius={}.",
                    this.boss.getUUID(), this.skillTick, damaged, config.finalLandingRadius);
        }
    }

    private void tickGroundComboSequence(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target) {
        int groundA1Tick = this.groundA1Tick(config);
        int groundA2Tick = this.groundA2Tick(config);
        int comboCTick = this.comboCTick(config);
        if (this.skillTick == groundA1Tick) {
            this.startApproachStep(settings, target, "ground_a1");
            this.playCombo(config.groundA1Combo);
        }
        if (this.skillTick == groundA2Tick) {
            this.startApproachStep(settings, target, "ground_a2");
            this.playCombo(config.groundA2Combo);
        }
        if (this.skillTick == comboCTick) {
            this.startApproachStep(settings, target, "combo_c");
            this.playCombo(config.comboCCombo);
            this.comboCStartTick = this.skillTick;
        }
    }

    private void tickScriptedPositionHolds(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                           ServerPlayer target) {
        int aerialStartTick = this.aerialRaveStartTick(config);
        int fallStartTick = this.finalFallStartTick(config);
        int landingTick = this.finalLandingTick(config);
        int groundA1Tick = this.groundA1Tick(config);
        if (this.finalPreparing && this.skillTick < fallStartTick) {
            this.lockFacingToTarget(target, settings, "final_prepare_hold");
            this.moveBossForScriptedPosition(this.finalAirPosition);
            return;
        }
        if (this.hasAerialAnchor && this.skillTick >= aerialStartTick && this.skillTick < fallStartTick && !this.finalFalling) {
            this.moveBossForScriptedPositionFacing(this.aerialAnchorPosition, target, settings, "aerial_rave_anchor_hold");
            return;
        }
        if (this.finalLanded && this.skillTick > landingTick && this.skillTick < groundA1Tick) {
            this.lockFacingToTarget(target, settings, "post_landing_warning");
            Vec3 holdPosition = this.finalBossLandingPosition == Vec3.ZERO
                    ? this.finalLandingPosition : this.finalBossLandingPosition;
            this.moveBossForScriptedPosition(holdPosition);
        }
    }

    private void startApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target, String label) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "step:" + label);

        MirrorBossApproachStep.StartResult step = this.approachStep.start(horizontalDelta, settings, label);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 approach step start label={} distance={} targetDistance={} ticks={} perTick={} direction={}.",
                    this.boss.getUUID(), label, step.currentDistance(), step.targetDistance(),
                    step.ticksRemaining(), step.distancePerTick(), step.direction());
        }
    }

    private void tickApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!this.approachStep.canTick()) {
            return;
        }

        this.lockFacingToTarget(target, settings, "step_track:" + this.approachStep.label());
        double requestedDistance = this.approachStep.distancePerTick();
        double actualDistance = this.approachStep.tick(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 approach step tick label={} skillTick={} requested={} actual={} remaining={}.",
                    this.boss.getUUID(), this.approachStep.label(), this.skillTick, requestedDistance, actualDistance,
                    this.approachStep.ticksRemaining());
        }
    }

    private void tickSlashHitEvents(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                    MirrorBossSkillConfig.HitEvents hitEvents, ServerPlayer target) {
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("rapid_slash", this.rapidSlashTick(config), config.rapidSlashCombo),
                settings, hitEvents, target, false);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("ground_a1", this.groundA1Tick(config), config.groundA1Combo),
                settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("ground_a2", this.groundA2Tick(config), config.groundA2Combo),
                settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("combo_c", this.comboCTick(config), config.comboCCombo),
                settings, hitEvents, target, true);
    }

    private void tickSlashHitEvent(MirrorBossSkillConfig.ComboEvent comboEvent, MirrorBossSkillConfig.Settings settings,
                                   MirrorBossSkillConfig.HitEvents hitEvents, ServerPlayer target,
                                   boolean trackTargetFacing) {
        List<MirrorBossSkillConfig.SlashHitTemplate> templates = hitEvents.templates.get(comboEvent.combo);
        if (templates == null || templates.isEmpty()) {
            return;
        }

        for (MirrorBossSkillConfig.SlashHitTemplate template : templates) {
            MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(comboEvent);
            if (hitEvent.tick != this.skillTick) {
                continue;
            }
            if (trackTargetFacing) {
                this.lockFacingToTarget(target, settings, "hit:" + hitEvent.label);
            } else {
                this.applyLockedYaw();
            }
            this.startComboCCrossIfNeeded(comboEvent, hitEvent, settings, target);
            boolean spawned = SlashBladeCompat.spawnMirrorSlashVisuals(this.boss, hitEvent, settings, settings.debugLog);
            int damageTick = -1;
            if (hitEvent.damage > 0.0D) {
                damageTick = this.skillTick + settings.damageDelayTicks;
                this.pendingSlashDamages.add(new PendingSlashDamage(hitEvent, damageTick, "rapid_slash".equals(comboEvent.label)));
            }
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 hit visual label={} skillTick={} combo={} tickOffset={} damageTick={} spawned={}.",
                        this.boss.getUUID(), hitEvent.label, this.skillTick, comboEvent.combo, template.tickOffset,
                        damageTick, spawned);
            }
        }
    }

    private void startComboCCrossIfNeeded(MirrorBossSkillConfig.ComboEvent comboEvent,
                                          MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                          MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target) {
        if (this.comboCCrossSpawned || !"combo_c".equalsIgnoreCase(comboEvent.label) || hitEvent.damage <= 0.0D) {
            return;
        }
        this.comboCCrossSpawned = true;
        MirrorBossA5ExCrossSwords.spawn(this.boss, settings, target, "combo4_combo_c_cross",
                COMBO_C_CROSS_ANCHOR_DISTANCE, 2);
    }

    private boolean tickDelayedSlashDamages(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        int revision = this.runtimeRevision;
        List<PendingSlashDamage> due = new ArrayList<>();
        Iterator<PendingSlashDamage> iterator = this.pendingSlashDamages.iterator();
        while (iterator.hasNext()) {
            PendingSlashDamage pending = iterator.next();
            if (pending.damageTick > this.skillTick) continue;
            iterator.remove();
            due.add(pending);
        }
        for (PendingSlashDamage pending : due) {
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
            SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, pending.hitEvent, settings, settings.debugLog, pending.rearOrigin);
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
        }
        return this.isDamageRuntimeCurrent(revision, target);
    }

    private boolean isDamageRuntimeCurrent(int revision, ServerPlayer target) {
        return revision == this.runtimeRevision && this.active && this.boss.isAlive() && !this.boss.isRemoved()
                && target != null && target.isAlive() && !target.isRemoved() && target.level() == this.boss.level();
    }

    private FinishCheck shouldFinishAfterComboC(MirrorBossSkillConfig.Combo4 config) {
        if (this.comboCStartTick < 0 || !this.pendingSlashDamages.isEmpty()) {
            return FinishCheck.NO;
        }
        int elapsedFromComboC = this.skillTick - this.comboCStartTick;
        if (elapsedFromComboC < 1) {
            return FinishCheck.NO;
        }

        if (elapsedFromComboC >= config.comboCSheatheFallbackTicks) {
            return new FinishCheck(true,
                    com.starfantasy.mirrorboss.animation.MirrorBladeMotion.hasPlayedSheathSound(this.boss));
        }
        return FinishCheck.NO;
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo4 config, ServerPlayer target) {
        if (this.comboCStartTick < 0) {
            this.boss.clearMirrorPreSheatheVulnerable("combo4:not_combo_c");
            return;
        }
        int vulnerableTicks = config.preSheatheVulnerableTicks;
        int sheatheTick = this.comboCStartTick + config.comboCSheatheFallbackTicks;
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= sheatheTick - vulnerableTicks
                && this.skillTick < sheatheTick;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo4Count, vulnerable, "combo4");
    }

    private void finish(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target, boolean sheatheDetected) {
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        if (!sheatheDetected && target != null && target.isAlive() && settings.playQuickSheathSoundOnRetreat) {
            SlashBladeCompat.playMirrorQuickSheathSound(this.boss);
        }
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo4.", this.boss.getUUID());
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo4Count);
    }

    private void moveBossForScriptedPosition(Vec3 position) {
        this.boss.teleportTo(position.x, position.y, position.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.syncBossPosition();
    }

    private void moveBossForScriptedPositionFacing(Vec3 position, ServerPlayer target,
                                                   MirrorBossSkillConfig.Settings settings, String reason) {
        this.boss.teleportTo(position.x, position.y, position.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.lockFacingToTarget(target, settings, reason);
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
        this.boss.faceMirrorYaw(yaw, "combo4:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo4:locked");
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks, "combo4", reason);
    }

    private void spawnRapidSlashWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnRed(this.boss, settings, lifetimeTicks, "combo4", reason);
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

    private int rapidSlashTick(MirrorBossSkillConfig.Combo4 config) {
        return config.chargeTicks;
    }

    private int risingStarTick(MirrorBossSkillConfig.Combo4 config) {
        return this.rapidSlashTick(config) + config.rapidToRisingDelayTicks;
    }

    private int aerialRaveStartTick(MirrorBossSkillConfig.Combo4 config) {
        return this.risingStarTick(config) + config.risingToAerialRaveDelayTicks;
    }

    private int aerialRaveStartTick(MirrorBossSkillConfig.Combo4 config, int index) {
        return this.aerialRaveStartTick(config) + Math.max(0, index) * config.aerialRaveIntervalTicks;
    }

    private int lastAerialRaveStartTick(MirrorBossSkillConfig.Combo4 config) {
        return this.aerialRaveStartTick(config, 3);
    }

    private int finalPrepareStartTick(MirrorBossSkillConfig.Combo4 config) {
        return this.lastAerialRaveStartTick(config) + config.finalSmashStartAfterLastAerialTicks;
    }

    private int finalFallStartTick(MirrorBossSkillConfig.Combo4 config) {
        return MirrorBossAerialSmash.actionTick(this.finalPrepareStartTick(config), config.finalPrepareTicks);
    }

    private int finalLandingTick(MirrorBossSkillConfig.Combo4 config) {
        return MirrorBossAerialSmash.landingTick(this.finalPrepareStartTick(config), config.finalPrepareTicks);
    }

    private int groundA1Tick(MirrorBossSkillConfig.Combo4 config) {
        return this.finalLandingTick(config) + config.postLandingWarningTicks;
    }

    private int groundA2Tick(MirrorBossSkillConfig.Combo4 config) {
        return this.groundA1Tick(config) + config.groundA2DelayTicks;
    }

    private int comboCTick(MirrorBossSkillConfig.Combo4 config) {
        return this.groundA2Tick(config) + config.comboA2ToComboCDelayTicks;
    }

    private record PendingSlashDamage(MirrorBossSkillConfig.SlashHitEvent hitEvent, int damageTick, boolean rearOrigin) {
    }

    private record FinishCheck(boolean shouldFinish, boolean sheatheDetected) {
        private static final FinishCheck NO = new FinishCheck(false, false);
    }
}
