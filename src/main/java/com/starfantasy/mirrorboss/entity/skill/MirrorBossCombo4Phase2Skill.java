package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossSlashDriveEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo4Phase2Skill {
    private static final String NO_GRAVITY_REASON = "combo4_ph2";
    private static final float AERIAL_RAVE_A1_ROLL = -20.0F;
    private static final float AERIAL_RAVE_A2_ROLL = 150.0F;
    private static final float CIRCLE_SLASH_ROLL = 0.0F;
    private static final int RAPID_ILLUSION_WARNING_TICKS = 15;
    private static final int RAPID_ILLUSION_BACKSTEP_TICKS = 5;
    private static final int AERIAL_ILLUSION_WARNING_TICKS = 5;
    private static final int AERIAL_ILLUSION_COMBO_C_SLASH_DELAY_TICKS = 5;
    private static final int POSITION_SYNC_TICKS_AFTER_TELEPORT = 5;
    private static final int SHADOW_LIFETIME_TICKS = 260;
    private static final int SHADOW_FADE_TICKS = 10;
    private static final int CIRCLE_PREPARE_TICKS = 20;
    private static final int CIRCLE_SLASH_VULNERABLE_START_TICKS = 8;
    private static final int CIRCLE_SLASH_SHEATHE_TICKS = 36;
    private static final double SHADOW_ALPHA = 0.5D;
    private static final double RAPID_ILLUSION_BACKSTEP_DISTANCE = 5.0D;
    private static final double AERIAL_ILLUSION_DISTANCE = 5.0D;
    private static final double AERIAL_ILLUSION_DASH_THROUGH_DISTANCE = 5.0D;
    private static final double AERIAL_ILLUSION_RECTANGLE_WIDTH = 4.0D;
    private static final double AERIAL_ILLUSION_RECTANGLE_HEIGHT = 4.0D;
    private static final double AERIAL_ILLUSION_DAMAGE = 20.0D;
    private static final double FINAL_SLAM_RADIUS = 10.0D;
    private static final double FINAL_SLAM_DAMAGE = 40.0D;
    private static final int FINAL_COMBO_C_HIT_COUNT = 2;
    private static final double FINAL_COMBO_C_HIT_DAMAGE = 10.0D;
    private static final float AERIAL_ILLUSION_COMBO_C_ROLL = -35.0F;
    private static final double AERIAL_ILLUSION_COMBO_C_SLASH_SIZE = 1.3D;
    private static final int YELLOW_WARNING_COLOR = 0xFFD447;
    private static final float[] AERIAL_ILLUSION_ANGLE_OFFSETS = {-60.0F, -20.0F, 20.0F, 60.0F};

    private final MirrorBossEntity boss;
    private final MirrorBossRapidSlashDash rapidSlashDash = new MirrorBossRapidSlashDash();
    private final MirrorBossRapidSlashDash rapidIllusionBackstep = new MirrorBossRapidSlashDash();
    private final MirrorBossRapidSlashDash circleSlashDash = new MirrorBossRapidSlashDash();
    private final List<AerialIllusion> aerialIllusions = new ArrayList<>();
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
    private MirrorBossFutureShadowEntity rapidIllusion;
    private Vec3 rapidJudgementSamplePosition = Vec3.ZERO;
    private Vec3 rapidJudgementPosition = Vec3.ZERO;
    private boolean rapidJudgementHasSample;
    private boolean rapidJudgementLocked;
    private boolean rapidJudgementFired;
    private boolean circleWarningStarted;
    private boolean circleSlashStarted;
    private int circleSlashStartTick = -1;
    private int circleSlashVisualStep;
    private boolean bossCircleSlashDamageApplied;
    private boolean circleIllusionFadeStarted;
    private int finishAfterCircleFadeTick = -1;
    private int bossSyncTicks;
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();

    public MirrorBossCombo4Phase2Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        this.discardShadows();
        this.active = false;
        this.skillTick = 0;
        this.rapidSlashDash.reset();
        this.rapidIllusionBackstep.reset();
        this.circleSlashDash.reset();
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
        this.rapidIllusion = null;
        this.rapidJudgementSamplePosition = Vec3.ZERO;
        this.rapidJudgementPosition = Vec3.ZERO;
        this.rapidJudgementHasSample = false;
        this.rapidJudgementLocked = false;
        this.rapidJudgementFired = false;
        this.circleWarningStarted = false;
        this.circleSlashStarted = false;
        this.circleSlashStartTick = -1;
        this.circleSlashVisualStep = 0;
        this.bossCircleSlashDamageApplied = false;
        this.circleIllusionFadeStarted = false;
        this.finishAfterCircleFadeTick = -1;
        this.bossSyncTicks = 0;
        this.pendingSlashDamages.clear();
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
    }

    public boolean start(MirrorBossSkillConfig.Combo3 combo3,
                         MirrorBossSkillConfig.Combo4 config,
                         MirrorBossSkillConfig.Combo5 combo5,
                         MirrorBossSkillConfig.Settings settings,
                         String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 start rejected reason={} targetPresent={}.",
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
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo4_ph2 by {} target={} chargeTicks={} rapidTick={} risingTick={} aerialStart={} circleTick={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), config.chargeTicks,
                    this.rapidSlashTick(config), this.risingStarTick(config), this.aerialRaveStartTick(config),
                    this.circleSlashTick(config));
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo3 combo3,
                           MirrorBossSkillConfig.Combo4 config,
                           MirrorBossSkillConfig.Combo5 combo5,
                           MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            this.finish(config, settings, null, true, "target_invalid");
            return;
        }

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        this.applyLockedYaw();
        this.tickPositionSync();
        if (!this.isDamageRuntimeCurrent(revision, target)) return;

        if (this.skillTick < this.rapidSlashTick(config)) {
            this.lockFacingToTarget(target, settings, "charge_track");
        }
        if (this.skillTick >= this.risingStarTick(config) && !this.finalLanded) {
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        }

        this.tickRapidSlashSequence(combo3, config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickRapidJudgementIllusion(combo3, config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickRisingStarSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickAerialRaveSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickFinalSmashSequence(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickAerialIllusions(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickPostLandingCircleSequence(config, combo5, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickScriptedPositionHolds(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickSlashHitEvents(config, settings, MirrorBossSkillConfig.hitEvents(), target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (!this.tickDelayedSlashDamages(settings, target)) return;
        this.updatePreSheatheVulnerability(config, target);

        FinishCheck finishCheck = this.shouldFinishAfterCircleSlash();
        if (finishCheck.shouldFinish()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 finish detected skillTick={} circleSlashStartTick={} sheatheDetected={}.",
                        this.boss.getUUID(), this.skillTick, this.circleSlashStartTick, finishCheck.sheatheDetected());
            }
            this.finish(config, settings, target, finishCheck.sheatheDetected(), "circle_sheathe");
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

    private void tickRapidSlashSequence(MirrorBossSkillConfig.Combo3 combo3,
                                        MirrorBossSkillConfig.Combo4 config,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (this.skillTick == this.rapidSlashTick(config)) {
            this.startRapidSlashDash(combo3, config, settings, target);
        }
        this.tickRapidSlashDash(config, settings, target);
    }

    private void startRapidSlashDash(MirrorBossSkillConfig.Combo3 combo3,
                                     MirrorBossSkillConfig.Combo4 config,
                                     MirrorBossSkillConfig.Settings settings,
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
        this.spawnRapidJudgementIllusion(combo3, settings, target, this.boss.position());

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 rapid_slash dash start skillTick={} direction={} distance={} ticks={} perTick={} yaw={}.",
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
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 rapid_slash dash tick skillTick={} before={} after={} perTick={} remaining={} damaged={}.",
                    this.boss.getUUID(), this.skillTick, before, this.boss.position(),
                    this.rapidSlashDash.distancePerTick(), this.rapidSlashDash.ticksRemaining(), damaged);
        }
    }

    private void spawnRapidJudgementIllusion(MirrorBossSkillConfig.Combo3 combo3,
                                             MirrorBossSkillConfig.Settings settings,
                                             ServerPlayer target,
                                             Vec3 origin) {
        MirrorBossFutureShadowEntity shadow = this.spawnVisualShadow(origin, target,
                SHADOW_LIFETIME_TICKS, "rapid_judgement");
        if (shadow == null) {
            return;
        }

        this.rapidIllusion = shadow;
        this.rapidJudgementSamplePosition = Vec3.ZERO;
        this.rapidJudgementPosition = Vec3.ZERO;
        this.rapidJudgementHasSample = false;
        this.rapidJudgementLocked = false;
        this.rapidJudgementFired = false;
        this.faceEntityToTarget(shadow, target, settings, "rapid_judgement_prepare");
        this.playCombo(shadow, combo3.judgementChargeCombo);
        MirrorBossWarningRing.spawn(shadow, settings, RAPID_ILLUSION_WARNING_TICKS,
                "combo4_ph2", "rapid_judgement_prepare");
        this.startRapidIllusionBackstep(settings, target);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 rapid judgement illusion spawned shadow={} origin={} warningTicks={} backstepDistance={}.",
                    this.boss.getUUID(), shadow.getUUID(), origin, RAPID_ILLUSION_WARNING_TICKS,
                    RAPID_ILLUSION_BACKSTEP_DISTANCE);
        }
    }

    private void startRapidIllusionBackstep(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.rapidIllusion == null || !this.rapidIllusion.isAlive()) {
            return;
        }

        Vec3 start = this.rapidIllusion.position();
        Vec3 away = new Vec3(start.x - target.getX(), 0.0D, start.z - target.getZ());
        if (away.lengthSqr() < 1.0E-4D) {
            away = MirrorBossMovementHelper.horizontalFacingDirection(this.rapidIllusion).scale(-1.0D);
        }
        if (away.lengthSqr() < 1.0E-4D) {
            away = new Vec3(0.0D, 0.0D, 1.0D);
        }
        away = away.normalize();

        Vec3 rawDestination = start.add(away.scale(RAPID_ILLUSION_BACKSTEP_DISTANCE));
        Vec3 destination = MirrorBossMovementHelper.groundedPositionAt(
                this.rapidIllusion, rawDestination.x, target.getY() + 4.0D, rawDestination.z);
        Vec3 actual = new Vec3(destination.x - start.x, 0.0D, destination.z - start.z);
        if (actual.lengthSqr() < 1.0E-4D) {
            return;
        }

        MirrorBossRapidSlashDash.StartResult result = this.rapidIllusionBackstep.start(
                this.rapidIllusion, actual, Math.min(RAPID_ILLUSION_BACKSTEP_DISTANCE, actual.length()),
                RAPID_ILLUSION_BACKSTEP_TICKS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 rapid judgement illusion backstep start={} destination={} direction={} perTick={} ticks={}.",
                    this.boss.getUUID(), start, destination, result.direction(), result.distancePerTick(),
                    result.ticksRemaining());
        }
    }

    private void tickRapidJudgementIllusion(MirrorBossSkillConfig.Combo3 combo3,
                                            MirrorBossSkillConfig.Combo4 config,
                                            MirrorBossSkillConfig.Settings settings,
                                            ServerPlayer target) {
        if (this.rapidIllusion == null || !this.rapidIllusion.isAlive()) {
            return;
        }

        this.tickRapidIllusionBackstep(settings, target);

        int rapidTick = this.rapidSlashTick(config);
        int fireTick = rapidTick + RAPID_ILLUSION_WARNING_TICKS;
        int sampleStartTick = Math.max(rapidTick,
                fireTick - combo3.judgementPredictionReleaseDelayTicks - combo3.judgementPredictionSampleTicks);
        int lockTick = Math.max(sampleStartTick + 1, fireTick - combo3.judgementPredictionReleaseDelayTicks);
        if (this.skillTick == sampleStartTick) {
            this.rapidJudgementSamplePosition = target.position();
            this.rapidJudgementHasSample = true;
        }
        if (this.skillTick == lockTick) {
            this.rapidJudgementPosition = this.predictedJudgementPosition(combo3, settings, target,
                    sampleStartTick, lockTick);
            this.rapidJudgementLocked = true;
            this.rapidJudgementHasSample = false;
        }
        if (!this.rapidJudgementFired && this.skillTick == fireTick) {
            Vec3 position = this.rapidJudgementLocked ? this.rapidJudgementPosition : target.position();
            this.fireJudgementCut(combo3, settings, target, position, "rapid_illusion");
            this.rapidJudgementFired = true;
            this.rapidIllusion.startCombo4Phase2FadeOut(SHADOW_FADE_TICKS);
        }
    }

    private void tickRapidIllusionBackstep(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.rapidIllusion == null || !this.rapidIllusion.isAlive()
                || !this.rapidIllusionBackstep.canTick()) {
            return;
        }
        this.faceEntityToTarget(this.rapidIllusion, target, settings, "rapid_judgement_backstep");
        Vec3 before = this.rapidIllusionBackstep.tick(this.rapidIllusion);
        this.faceEntityToTarget(this.rapidIllusion, target, settings, "rapid_judgement_backstep_tick");
        this.syncEntityPositionAndMotion(this.rapidIllusion, Vec3.ZERO);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 rapid judgement illusion backstep tick before={} after={} remaining={}.",
                    this.boss.getUUID(), before, this.rapidIllusion.position(),
                    this.rapidIllusionBackstep.ticksRemaining());
        }
    }

    private Vec3 predictedJudgementPosition(MirrorBossSkillConfig.Combo3 combo3,
                                            MirrorBossSkillConfig.Settings settings,
                                            ServerPlayer target,
                                            int sampleStartTick,
                                            int lockTick) {
        Vec3 sampleStart = this.rapidJudgementHasSample ? this.rapidJudgementSamplePosition : target.position();
        Vec3 current = target.position();
        int elapsedTicks = Math.max(1, lockTick - sampleStartTick);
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

        Vec3 predicted = new Vec3(current.x + predictedOffset.x, current.y, current.z + predictedOffset.z);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 rapid judgement locked sampleStart={} current={} speed={} offset={} predicted={}.",
                    this.boss.getUUID(), sampleStart, current, speed, predictedOffset, predicted);
        }
        return predicted;
    }

    private void fireJudgementCut(MirrorBossSkillConfig.Combo3 combo3,
                                  MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target,
                                  Vec3 position,
                                  String label) {
        MirrorBossEntity visualCaster = this.rapidIllusion != null && this.rapidIllusion.isAlive()
                ? this.rapidIllusion : this.boss;
        Vec3 visualPosition = position.add(0.0D, combo3.judgementCutYOffset, 0.0D);
        SlashBladeCompat.spawnMirrorJudgementCutVisual(visualCaster, visualPosition,
                combo3.judgementCutLifetime, combo3.judgementCutColor, combo3.judgementCutScale,
                true, settings.debugLog);
        boolean damaged = false;
        if (MirrorBossAerialSmash.isInsideCircle(target.position(), position, combo3.judgementHitRadius,
                combo3.judgementHeightTolerance)) {
            damaged = SlashBladeCompat.applyMirrorDirectDamageFrom(
                    visualCaster,
                    this.boss,
                    target,
                    combo3.judgementDamage,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    "combo4_ph2_judgement_" + label
            );
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 fired judgement label={} caster={} position={} visualPosition={} damaged={}.",
                    this.boss.getUUID(), label, visualCaster.getUUID(), position, visualPosition, damaged);
        }
    }

    private void spawnAerialRaveIllusion(MirrorBossSkillConfig.Combo4 config,
                                         MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target,
                                         int raveIndex) {
        if (!(this.boss.level() instanceof ServerLevel)) {
            return;
        }
        Vec3 base = new Vec3(this.boss.getX() - target.getX(), 0.0D, this.boss.getZ() - target.getZ());
        if (base.lengthSqr() < 1.0E-4D) {
            base = MirrorBossMovementHelper.horizontalFacingDirection(this.boss).scale(-1.0D);
        }
        if (base.lengthSqr() < 1.0E-4D) {
            base = new Vec3(0.0D, 0.0D, 1.0D);
        }
        base = base.normalize();

        int angleIndex = Math.floorMod(raveIndex, AERIAL_ILLUSION_ANGLE_OFFSETS.length);
        Vec3 direction = MirrorBossMovementHelper.rotateHorizontal(base,
                Math.toRadians(AERIAL_ILLUSION_ANGLE_OFFSETS[angleIndex])).normalize();
        Vec3 rawPosition = target.position().add(direction.scale(AERIAL_ILLUSION_DISTANCE));
        Vec3 position = MirrorBossMovementHelper.groundedPassThroughPositionAt(this.boss,
                rawPosition.x, target.getY() + 4.0D, rawPosition.z);
        MirrorBossFutureShadowEntity shadow = this.spawnVisualShadow(position, target, SHADOW_LIFETIME_TICKS,
                "aerial_" + raveIndex + "_" + angleIndex);
        if (shadow == null) {
            return;
        }
        this.faceEntityToTarget(shadow, target, settings, "aerial_prepare_" + raveIndex + "_" + angleIndex);
        this.playCombo(shadow, config.chargeCombo);
        MirrorBossWarningRing.spawn(shadow, settings, AERIAL_ILLUSION_WARNING_TICKS,
                "combo4_ph2", "aerial_shadow_prepare");
        this.aerialIllusions.add(new AerialIllusion(shadow, this.skillTick, angleIndex == 0 || angleIndex == 3));
    }

    private void tickAerialIllusions(MirrorBossSkillConfig.Combo4 config,
                                     MirrorBossSkillConfig.Settings settings,
                                     ServerPlayer target) {
        int revision = this.runtimeRevision;
        Iterator<AerialIllusion> iterator = this.aerialIllusions.iterator();
        while (iterator.hasNext()) {
            AerialIllusion illusion = iterator.next();
            if (!illusion.isAlive()) {
                iterator.remove();
                continue;
            }
            if (illusion.syncTicks > 0) {
                this.syncEntityPositionAndMotion(illusion.entity, Vec3.ZERO);
                illusion.syncTicks--;
            }
            this.tickAerialIllusionFirstAttack(illusion, settings, target);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
            this.tickAerialIllusionSecondAttack(config, illusion, settings, target);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
            this.tickAerialIllusionSlashVisuals(illusion, settings);
        }
    }

    private void tickAerialIllusionFirstAttack(AerialIllusion illusion,
                                               MirrorBossSkillConfig.Settings settings,
                                               ServerPlayer target) {
        int attackTick = illusion.spawnTick + AERIAL_ILLUSION_WARNING_TICKS;
        if (this.skillTick >= illusion.spawnTick && this.skillTick < attackTick) {
            this.faceEntityToTarget(illusion.entity, target, settings, "aerial_first_prepare");
        }
        if (illusion.firstAttackStarted || this.skillTick != attackTick) {
            return;
        }
        illusion.firstAttackStarted = true;
        this.startAerialIllusionComboC(illusion, settings, target, true, "first");
    }

    private void tickAerialIllusionSecondAttack(MirrorBossSkillConfig.Combo4 config,
                                                AerialIllusion illusion,
                                                MirrorBossSkillConfig.Settings settings,
                                                ServerPlayer target) {
        if (!illusion.keepForFollowup || illusion.secondAttackStarted || !illusion.firstAttackStarted
                || this.skillTick != this.finalFallStartTick(config)) {
            return;
        }
        illusion.secondAttackStarted = true;
        this.startAerialIllusionComboC(illusion, settings, target, false, "second");
    }

    private void startAerialIllusionComboC(AerialIllusion illusion,
                                           MirrorBossSkillConfig.Settings settings,
                                           ServerPlayer target,
                                           boolean damage,
                                           String label) {
        int revision = this.runtimeRevision;
        MirrorBossFutureShadowEntity shadow = illusion.entity;
        Vec3 origin = shadow.position();
        Vec3 direction = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = MirrorBossMovementHelper.horizontalFacingDirection(shadow);
        }
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        direction = direction.normalize();
        this.faceEntityFromDirection(shadow, direction, settings, "aerial_combo_c_" + label);
        this.playCombo(shadow, "slashblade:combo_c");

        Vec3 destination = this.passThroughDestination(target, direction, AERIAL_ILLUSION_DASH_THROUGH_DISTANCE);
        double length = Math.max(AERIAL_ILLUSION_DASH_THROUGH_DISTANCE,
                new Vec3(destination.x - origin.x, 0.0D, destination.z - origin.z).length());
        if (damage) {
            this.spawnRectangleWarning(origin, direction, length, AERIAL_ILLUSION_RECTANGLE_WIDTH);
            if (this.isTargetInRectangle(target, origin, direction, length,
                    AERIAL_ILLUSION_RECTANGLE_WIDTH, AERIAL_ILLUSION_RECTANGLE_HEIGHT, shadow)) {
                SlashBladeCompat.applyMirrorDirectDamage(
                        shadow,
                        target,
                        AERIAL_ILLUSION_DAMAGE,
                        0.0D,
                        0.0D,
                        settings,
                        settings.debugLog,
                        "combo4_ph2_aerial_illusion_" + label
                );
            }
        }

        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.moveEntityTo(shadow, destination, destination.add(direction), "aerial_combo_c_" + label);
        illusion.syncTicks = Math.max(illusion.syncTicks, POSITION_SYNC_TICKS_AFTER_TELEPORT);
        illusion.pendingSlashVisualTick = this.skillTick + AERIAL_ILLUSION_COMBO_C_SLASH_DELAY_TICKS;
        illusion.pendingSlashVisualLabel = "combo4_ph2_aerial_illusion_" + label + "_" + this.skillTick;
    }

    private void tickAerialIllusionSlashVisuals(AerialIllusion illusion,
                                                MirrorBossSkillConfig.Settings settings) {
        if (illusion.pendingSlashVisualTick < 0 || this.skillTick < illusion.pendingSlashVisualTick) {
            return;
        }
        this.spawnSlashVisual(illusion.entity, settings, illusion.pendingSlashVisualLabel,
                AERIAL_ILLUSION_COMBO_C_ROLL, AERIAL_ILLUSION_COMBO_C_SLASH_SIZE);
        if (!illusion.keepForFollowup && !illusion.fadingAfterFirstComboC) {
            illusion.fadingAfterFirstComboC = true;
            illusion.entity.startCombo4Phase2FadeOut(SHADOW_FADE_TICKS);
        }
        illusion.pendingSlashVisualTick = -1;
        illusion.pendingSlashVisualLabel = "";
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
                this.spawnAerialRaveIllusion(config, settings, target, index);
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
                config.finalTelegraphColor, FINAL_SLAM_RADIUS);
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

    private void applyFinalComboCDamage(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        for (int index = 0; index < FINAL_COMBO_C_HIT_COUNT; index++) {
            SlashBladeCompat.applyMirrorDirectDamage(
                    this.boss,
                    target,
                    FINAL_COMBO_C_HIT_DAMAGE,
                    0.0D,
                    0.0D,
                    settings,
                    settings.debugLog,
                    "combo4_ph2_final_combo_c_" + (index + 1)
            );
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
        this.applyFinalComboCDamage(settings, target);
        boolean damaged = MirrorBossAerialSmash.applyLandingDamage(
                this.boss,
                target,
                this.finalLandingPosition,
                FINAL_SLAM_RADIUS,
                FINAL_SLAM_DAMAGE,
                settings,
                "combo4_ph2_final_landing"
        );
        MirrorBossLandingEffects.play(this.boss, config, this.finalLandingPosition, FINAL_SLAM_RADIUS);
        this.spawnRedWarningRing(settings, CIRCLE_PREPARE_TICKS, "circle_prepare_after_landing");
        this.circleWarningStarted = true;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 final landed tick={} damaged={} radius={} circlePrepareTicks={}.",
                    this.boss.getUUID(), this.skillTick, damaged, FINAL_SLAM_RADIUS, CIRCLE_PREPARE_TICKS);
        }
    }

    private void tickPostLandingCircleSequence(MirrorBossSkillConfig.Combo4 combo4,
                                               MirrorBossSkillConfig.Combo5 combo5,
                                               MirrorBossSkillConfig.Settings settings,
                                               ServerPlayer target) {
        int circleTick = this.circleSlashTick(combo4);
        if (this.finalLanded && this.circleWarningStarted && this.skillTick >= this.finalLandingTick(combo4)
                && this.skillTick < circleTick) {
            this.lockFacingToTarget(target, settings, "circle_prepare_track");
        }
        if (this.skillTick == circleTick) {
            this.startCircleSlash(combo5, settings, target);
        }
        this.tickCircleDash(combo5, settings);
        this.tickCircleSlashVisualSequence(combo5, settings);
        this.tickCircleSlashDamage(combo5, settings, target);
    }

    private void startCircleSlash(MirrorBossSkillConfig.Combo5 combo5,
                                  MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        if (this.circleSlashStarted) {
            return;
        }
        this.circleSlashStarted = true;
        this.circleSlashStartTick = this.skillTick;
        this.circleSlashVisualStep = 0;
        this.bossCircleSlashDamageApplied = false;
        this.startActorCircleSlash(this.boss, this.circleSlashDash, combo5, settings, target,
                "boss", true);
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (!illusion.keepForFollowup || !illusion.isAlive()) {
                continue;
            }
            illusion.circleSlashStarted = true;
            illusion.circleSlashStartTick = this.skillTick;
            illusion.circleSlashVisualStep = 0;
            illusion.circleDamageApplied = false;
            this.startActorCircleSlash(illusion.entity, illusion.circleDash, combo5, settings, target,
                    "illusion", false);
        }
    }

    private void startActorCircleSlash(MirrorBossEntity actor,
                                       MirrorBossRapidSlashDash dash,
                                       MirrorBossSkillConfig.Combo5 combo5,
                                       MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target,
                                       String label,
                                       boolean syncBoss) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Vec3 horizontalDelta = new Vec3(target.getX() - actor.getX(), 0.0D, target.getZ() - actor.getZ());
        if (horizontalDelta.lengthSqr() < 1.0E-4D) {
            horizontalDelta = MirrorBossMovementHelper.horizontalFacingDirection(actor);
        }
        this.faceEntityFromDirection(actor, horizontalDelta, settings, "circle_slash_" + label);
        dash.start(actor, horizontalDelta, combo5.circleSlashDashDistance, combo5.circleSlashDashTicks);
        this.playCombo(actor, combo5.circleSlashCombo);
        if (syncBoss && actor == this.boss) {
            this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        } else {
            this.syncEntityPositionAndMotion(actor, Vec3.ZERO);
        }
    }

    private void tickCircleDash(MirrorBossSkillConfig.Combo5 combo5,
                                MirrorBossSkillConfig.Settings settings) {
        if (this.circleSlashDash.canTick()) {
            this.applyLockedYaw();
            Vec3 before = this.boss.position();
            this.circleSlashDash.tick(this.boss);
            if (before.distanceToSqr(this.boss.position()) > 1.0E-4D) {
                this.syncBossPositionAndMotion();
            }
        }
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (!illusion.keepForFollowup || !illusion.circleDash.canTick() || !illusion.isAlive()) {
                continue;
            }
            Vec3 before = illusion.entity.position();
            illusion.circleDash.tick(illusion.entity);
            if (before.distanceToSqr(illusion.entity.position()) > 1.0E-4D) {
                illusion.syncTicks = Math.max(illusion.syncTicks, POSITION_SYNC_TICKS_AFTER_TELEPORT);
                this.syncEntityPositionAndMotion(illusion.entity, Vec3.ZERO);
            }
        }
    }

    private void tickCircleSlashVisualSequence(MirrorBossSkillConfig.Combo5 combo5,
                                               MirrorBossSkillConfig.Settings settings) {
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0 || combo5.circleDriveCount <= 0) {
            return;
        }
        int elapsed = this.skillTick - this.circleSlashStartTick;
        int firstVisualTick = Math.max(0, combo5.circleSlashFirstHitDelayTicks);
        int count = Math.max(1, combo5.circleDriveCount);
        while (this.circleSlashVisualStep < count && elapsed >= firstVisualTick + this.circleSlashVisualStep) {
            this.spawnCircleSlashSequenceStep(this.boss, combo5, settings, this.circleSlashVisualStep, count,
                    "boss", true);
            this.circleSlashVisualStep++;
        }
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (!illusion.keepForFollowup || !illusion.circleSlashStarted || !illusion.isAlive()) {
                continue;
            }
            int illusionElapsed = this.skillTick - illusion.circleSlashStartTick;
            while (illusion.circleSlashVisualStep < count
                    && illusionElapsed >= firstVisualTick + illusion.circleSlashVisualStep) {
                this.spawnCircleSlashSequenceStep(illusion.entity, combo5, settings,
                        illusion.circleSlashVisualStep, count, "illusion", false);
                illusion.circleSlashVisualStep++;
            }
        }
    }

    private void tickCircleSlashDamage(MirrorBossSkillConfig.Combo5 combo5,
                                       MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target) {
        int revision = this.runtimeRevision;
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0 || combo5.circleSlashDamage <= 0.0D) {
            return;
        }
        int elapsed = this.skillTick - this.circleSlashStartTick;
        boolean hitFrame = elapsed == combo5.circleSlashFirstHitDelayTicks
                || elapsed == combo5.circleSlashSecondHitDelayTicks;
        if (!hitFrame) {
            return;
        }
        boolean bossDamageApplied = this.applyCircleSlashDamage(this.boss, target, combo5, settings,
                this.bossCircleSlashDamageApplied, "combo4_ph2_circle_slash_boss");
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.bossCircleSlashDamageApplied = bossDamageApplied;
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (!illusion.keepForFollowup || !illusion.isAlive()) {
                continue;
            }
            boolean illusionDamageApplied = this.applyCircleSlashDamage(illusion.entity, target, combo5, settings,
                    illusion.circleDamageApplied, "combo4_ph2_circle_slash_illusion");
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
            illusion.circleDamageApplied = illusionDamageApplied;
        }
    }

    private boolean applyCircleSlashDamage(MirrorBossEntity actor,
                                           ServerPlayer target,
                                           MirrorBossSkillConfig.Combo5 combo5,
                                           MirrorBossSkillConfig.Settings settings,
                                           boolean alreadyApplied,
                                           String label) {
        if (alreadyApplied || actor == null || !actor.isAlive()
                || !this.isTargetInsideCircle(actor, target, combo5.circleSlashHitRadius,
                combo5.circleSlashHitHeightTolerance)) {
            return alreadyApplied;
        }
        return SlashBladeCompat.applyMirrorRearDamage(
                actor,
                target,
                combo5.circleSlashDamage,
                settings.knockbackHorizontal,
                settings.knockbackVertical,
                settings,
                settings.debugLog,
                label
        );
    }

    private void spawnCircleSlashSequenceStep(MirrorBossEntity actor,
                                              MirrorBossSkillConfig.Combo5 combo5,
                                              MirrorBossSkillConfig.Settings settings,
                                              int index,
                                              int count,
                                              String label,
                                              boolean spawnDrive) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        float yawOffset = this.circleSlashYawOffset(index, count);
        int color = this.circleSequenceColor(index, count);
        this.spawnCircleSlashVisual(actor, combo5, settings, yawOffset, color, index, label);
        if (spawnDrive) {
            this.spawnCircleDrive(actor, combo5, yawOffset, color, index, label);
        }
    }

    private void spawnCircleSlashVisual(MirrorBossEntity actor,
                                        MirrorBossSkillConfig.Combo5 combo5,
                                        MirrorBossSkillConfig.Settings settings,
                                        float yawOffset,
                                        int color,
                                        int index,
                                        String label) {
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo4_ph2_circle_slash_" + label + "_" + index,
                this.skillTick,
                CIRCLE_SLASH_ROLL,
                0.0D,
                true,
                false
        );
        hitEvent.slashSize = Math.max(1.0D, combo5.circleDriveSize * 0.5D);
        hitEvent.color = color;
        hitEvent.yawOffsetDegrees = (double) yawOffset - 22.5D;
        hitEvent.hitRange = combo5.circleSlashHitRadius;
        hitEvent.hitAngleDegrees = 360.0D;
        hitEvent.hitHeightTolerance = combo5.circleSlashHitHeightTolerance;
        SlashBladeCompat.spawnMirrorSlashVisualsSingle(actor, hitEvent, settings, settings.debugLog);
    }

    private void spawnCircleDrive(MirrorBossEntity actor,
                                  MirrorBossSkillConfig.Combo5 combo5,
                                  float yawOffset,
                                  int color,
                                  int index,
                                  String label) {
        if (!(actor.level() instanceof ServerLevel level)) {
            return;
        }
        float yaw = actor.getYRot() + yawOffset;
        Vec3 direction = Vec3.directionFromRotation(0.0F, yaw).normalize();
        Vec3 origin = actor.position()
                .add(0.0D, combo5.circleDriveYOffset, 0.0D)
                .add(direction.scale(0.45D));
        MirrorBossSlashDriveEntity drive = new MirrorBossSlashDriveEntity(
                actor.level(),
                actor,
                origin,
                direction,
                color,
                (float) combo5.circleDriveSize,
                (float) combo5.circleDriveHitboxSize,
                combo5.circleDriveSpeed,
                combo5.circleDriveLifetime,
                combo5.circleDriveDamage,
                0.0F,
                combo5.circleDriveDamage > 0.0D,
                "combo4_ph2_circle_drive_" + label + "_" + index
        );
        level.addFreshEntity(drive);
    }

    private float circleSlashYawOffset(int index, int count) {
        return (float) (180.0D - 360.0D * index / Math.max(1, count));
    }

    private int circleSequenceColor(int index, int count) {
        return Mth.hsvToRgb(index / (float) Math.max(1, count), 0.75F, 1.0F) & 0xFFFFFF;
    }

    private void tickScriptedPositionHolds(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                           ServerPlayer target) {
        int aerialStartTick = this.aerialRaveStartTick(config);
        int fallStartTick = this.finalFallStartTick(config);
        int landingTick = this.finalLandingTick(config);
        int circleSlashTick = this.circleSlashTick(config);
        if (this.finalPreparing && this.skillTick < fallStartTick) {
            this.lockFacingToTarget(target, settings, "final_prepare_hold");
            this.moveBossForScriptedPosition(this.finalAirPosition);
            return;
        }
        if (this.hasAerialAnchor && this.skillTick >= aerialStartTick && this.skillTick < fallStartTick && !this.finalFalling) {
            this.moveBossForScriptedPositionFacing(this.aerialAnchorPosition, target, settings, "aerial_rave_anchor_hold");
            return;
        }
        if (this.finalLanded && this.skillTick > landingTick && this.skillTick < circleSlashTick) {
            this.lockFacingToTarget(target, settings, "post_landing_circle_prepare");
            Vec3 holdPosition = this.finalBossLandingPosition == Vec3.ZERO
                    ? this.finalLandingPosition : this.finalBossLandingPosition;
            this.moveBossForScriptedPosition(holdPosition);
        }
    }

    private void tickSlashHitEvents(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                                    MirrorBossSkillConfig.HitEvents hitEvents, ServerPlayer target) {
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("rapid_slash", this.rapidSlashTick(config), config.rapidSlashCombo),
                settings, hitEvents, target, false);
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
            boolean spawned = SlashBladeCompat.spawnMirrorSlashVisuals(this.boss, hitEvent, settings, settings.debugLog);
            int damageTick = -1;
            if (hitEvent.damage > 0.0D) {
                damageTick = this.skillTick + settings.damageDelayTicks;
                this.pendingSlashDamages.add(new PendingSlashDamage(hitEvent, damageTick, "rapid_slash".equals(comboEvent.label)));
            }
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 hit visual label={} skillTick={} combo={} tickOffset={} damageTick={} spawned={}.",
                        this.boss.getUUID(), hitEvent.label, this.skillTick, comboEvent.combo, template.tickOffset,
                        damageTick, spawned);
            }
        }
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

    private FinishCheck shouldFinishAfterCircleSlash() {
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0 || !this.pendingSlashDamages.isEmpty()
                || this.circleSlashDash.canTick()) {
            return FinishCheck.NO;
        }
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (illusion.keepForFollowup && illusion.isAlive() && illusion.circleDash.canTick()) {
                return FinishCheck.NO;
            }
        }
        if (this.finishAfterCircleFadeTick >= 0) {
            return this.skillTick >= this.finishAfterCircleFadeTick
                    ? new FinishCheck(true, false)
                    : FinishCheck.NO;
        }
        int elapsedFromCircle = this.skillTick - this.circleSlashStartTick;
        if (elapsedFromCircle < 1) {
            return FinishCheck.NO;
        }

        if (elapsedFromCircle >= CIRCLE_SLASH_SHEATHE_TICKS) {
            this.startCircleIllusionFadeOut();
            this.finishAfterCircleFadeTick = this.skillTick + SHADOW_FADE_TICKS;
        }
        return FinishCheck.NO;
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo4 config, ServerPlayer target) {
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0) {
            this.boss.clearMirrorPreSheatheVulnerable("combo4_ph2:not_circle_slash");
            return;
        }
        int elapsed = this.skillTick - this.circleSlashStartTick;
        boolean vulnerable = elapsed >= CIRCLE_SLASH_VULNERABLE_START_TICKS
                && elapsed < CIRCLE_SLASH_SHEATHE_TICKS;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo4Count, vulnerable, "combo4_ph2");
    }

    private void startCircleIllusionFadeOut() {
        if (this.circleIllusionFadeStarted) {
            return;
        }
        this.circleIllusionFadeStarted = true;
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (illusion.keepForFollowup && illusion.isAlive()) {
                illusion.entity.setPhase2VisualForwardInput(0.0F);
                illusion.entity.startCombo4Phase2FadeOut(SHADOW_FADE_TICKS);
            }
        }
    }

    private void finish(MirrorBossSkillConfig.Combo4 config, MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target, boolean sheatheDetected, String reason) {
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        if (!sheatheDetected && target != null && target.isAlive() && settings.playQuickSheathSoundOnRetreat) {
            SlashBladeCompat.playMirrorQuickSheathSound(this.boss);
        }
        SlashBladeCompat.resetMirrorCombo(this.boss);
        this.boss.clearMirrorPreSheatheVulnerable("combo4_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo4_ph2 reason={}.",
                    this.boss.getUUID(), reason);
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo4Count);
    }

    private MirrorBossFutureShadowEntity spawnVisualShadow(Vec3 position, ServerPlayer target,
                                                           int lifetimeTicks, String label) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return null;
        }
        MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
        if (shadow == null) {
            return null;
        }
        shadow.moveTo(position.x, position.y, position.z, this.boss.getYRot(), 0.0F);
        shadow.configureCombo4Phase2VisualShadow(this.boss, target, lifetimeTicks, (float) SHADOW_ALPHA);
        if (!level.addFreshEntity(shadow)) {
            return null;
        }
        shadow.syncMirrorAppearanceFrom(target);
        shadow.faceMirrorYaw(this.boss.getYRot(), "combo4_ph2_shadow_spawn:" + label);
        shadow.setPhase2VisualForwardInput(0.0F);
        this.syncEntityPositionAndMotion(shadow, Vec3.ZERO);
        return shadow;
    }

    private Vec3 passThroughDestination(ServerPlayer target, Vec3 direction, double distancePastTarget) {
        Vec3 rawDestination = target.position().add(direction.scale(distancePastTarget));
        return MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss, rawDestination.x, target.getY() + 4.0D, rawDestination.z);
    }

    private void spawnRectangleWarning(Vec3 origin, Vec3 direction, double length, double width) {
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(direction);
        if (yaw == null) {
            return;
        }
        StarFantasyVfx.groundRectangleWarning(this.boss, origin.add(0.0D, 0.08D, 0.0D),
                AERIAL_ILLUSION_COMBO_C_SLASH_DELAY_TICKS, width, length, yaw,
                YELLOW_WARNING_COLOR, false, false);
    }

    private boolean isTargetInRectangle(ServerPlayer target,
                                        Vec3 origin,
                                        Vec3 direction,
                                        double length,
                                        double width,
                                        double heightTolerance,
                                        MirrorBossEntity actor) {
        Vec3 normalized = direction.lengthSqr() > 1.0E-4D ? direction.normalize() : Vec3.ZERO;
        if (normalized.lengthSqr() < 1.0E-4D) {
            return false;
        }
        Vec3 toTarget = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        double projection = toTarget.dot(normalized);
        if (projection < -0.25D || projection > length + 0.25D) {
            return false;
        }
        Vec3 closest = normalized.scale(projection);
        double perpendicular = toTarget.subtract(closest).length();
        double vertical = Math.abs((target.getY() + target.getBbHeight() * 0.5D)
                - (origin.y + actor.getBbHeight() * 0.5D));
        return perpendicular <= width * 0.5D && vertical <= heightTolerance;
    }

    private boolean isTargetInsideCircle(MirrorBossEntity actor,
                                         ServerPlayer target,
                                         double radius,
                                         double heightTolerance) {
        return MirrorBossAerialSmash.isInsideCircle(target.position(), actor.position(), radius, heightTolerance);
    }

    private void spawnSlashVisual(MirrorBossEntity actor,
                                  MirrorBossSkillConfig.Settings settings,
                                  String label,
                                  float roll,
                                  double slashSize) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                label,
                this.skillTick,
                roll,
                0.0D,
                true,
                false
        );
        hitEvent.slashSize = slashSize;
        hitEvent.hitRange = AERIAL_ILLUSION_RECTANGLE_WIDTH;
        hitEvent.hitAngleDegrees = 180.0D;
        hitEvent.hitHeightTolerance = AERIAL_ILLUSION_RECTANGLE_HEIGHT;
        SlashBladeCompat.spawnMirrorSlashVisuals(actor, hitEvent, settings, settings.debugLog);
    }

    private void discardShadows() {
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (illusion.isAlive()) {
                illusion.entity.discard();
            }
        }
        this.aerialIllusions.clear();
        if (this.rapidIllusion != null && this.rapidIllusion.isAlive()) {
            this.rapidIllusion.discard();
        }
        this.rapidIllusion = null;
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

    private void moveEntityTo(MirrorBossEntity entity, Vec3 position, Vec3 lookAtPosition, String reason) {
        if (entity == null || !entity.isAlive()) {
            return;
        }
        entity.teleportTo(position.x, position.y, position.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0.0F;
        entity.hasImpulse = true;
        Vec3 horizontal = new Vec3(lookAtPosition.x - position.x, 0.0D, lookAtPosition.z - position.z);
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontal);
        if (yaw != null) {
            entity.faceMirrorYaw(yaw, "combo4_ph2:" + reason);
        }
        this.syncEntityPositionAndMotion(entity, Vec3.ZERO);
    }

    private void tickPositionSync() {
        if (this.bossSyncTicks > 0) {
            this.syncEntityPositionAndMotion(this.boss, Vec3.ZERO);
            this.bossSyncTicks--;
        }
        for (AerialIllusion illusion : this.aerialIllusions) {
            if (illusion.syncTicks > 0 && illusion.isAlive()) {
                this.syncEntityPositionAndMotion(illusion.entity, Vec3.ZERO);
                illusion.syncTicks--;
            }
        }
        if (this.rapidIllusion != null && this.rapidIllusion.isAlive() && this.rapidIllusionBackstep.canTick()) {
            this.syncEntityPositionAndMotion(this.rapidIllusion, Vec3.ZERO);
        }
    }

    private void syncBossFor(int ticks) {
        this.bossSyncTicks = Math.max(this.bossSyncTicks, ticks);
        this.syncEntityPositionAndMotion(this.boss, Vec3.ZERO);
    }

    private void syncEntityPositionAndMotion(Entity entity, Vec3 motion) {
        if (entity == null || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        entity.setDeltaMovement(motion);
        entity.hurtMarked = true;
        serverLevel.getChunkSource().broadcast(entity, new ClientboundTeleportEntityPacket(entity));
        serverLevel.getChunkSource().broadcast(entity, new ClientboundSetEntityMotionPacket(entity));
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

    private void faceEntityToTarget(MirrorBossEntity actor,
                                    ServerPlayer target,
                                    MirrorBossSkillConfig.Settings settings,
                                    String reason) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Vec3 horizontalDelta = new Vec3(target.getX() - actor.getX(), 0.0D, target.getZ() - actor.getZ());
        this.faceEntityFromDirection(actor, horizontalDelta, settings, reason);
    }

    private void faceEntityFromDirection(MirrorBossEntity actor,
                                         Vec3 horizontalDirection,
                                         MirrorBossSkillConfig.Settings settings,
                                         String reason) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDirection);
        if (yaw == null) {
            return;
        }
        actor.faceMirrorYaw(yaw, "combo4_ph2:" + reason);
        if (actor == this.boss) {
            this.lockedYaw = yaw;
            this.hasLockedYaw = true;
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 face actor={} reason={} yaw={}.",
                    this.boss.getUUID(), actor.getUUID(), reason, yaw);
        }
    }

    private void lockYawFromDirection(Vec3 horizontalDirection, MirrorBossSkillConfig.Settings settings, String reason) {
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDirection);
        if (yaw == null) {
            return;
        }
        this.lockedYaw = yaw;
        this.hasLockedYaw = true;
        this.boss.faceMirrorYaw(yaw, "combo4_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo4_ph2 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo4_ph2:locked");
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks, "combo4_ph2", reason);
    }

    private void spawnRedWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnRed(this.boss, settings, lifetimeTicks, "combo4_ph2", reason);
    }

    private void spawnRapidSlashWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnRed(this.boss, settings, lifetimeTicks, "combo4_ph2", reason);
    }

    private void playCombo(String comboId) {
        this.playCombo(this.boss, comboId);
    }

    private void playCombo(MirrorBossEntity entity, String comboId) {
        ResourceLocation combo = this.parseComboId(comboId);
        if (combo != null && entity != null && entity.isAlive()) {
            SlashBladeCompat.playMirrorComboAnimation(entity, combo);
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

    private int circleSlashTick(MirrorBossSkillConfig.Combo4 config) {
        return this.finalLandingTick(config) + CIRCLE_PREPARE_TICKS;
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

    private static final class AerialIllusion {
        private final MirrorBossFutureShadowEntity entity;
        private final int spawnTick;
        private final boolean keepForFollowup;
        private final MirrorBossRapidSlashDash circleDash = new MirrorBossRapidSlashDash();
        private boolean firstAttackStarted;
        private boolean secondAttackStarted;
        private int pendingSlashVisualTick = -1;
        private String pendingSlashVisualLabel = "";
        private int syncTicks;
        private boolean fadingAfterFirstComboC;
        private boolean circleSlashStarted;
        private int circleSlashStartTick = -1;
        private int circleSlashVisualStep;
        private boolean circleDamageApplied;

        private AerialIllusion(MirrorBossFutureShadowEntity entity, int spawnTick, boolean keepForFollowup) {
            this.entity = entity;
            this.spawnTick = spawnTick;
            this.keepForFollowup = keepForFollowup;
        }

        private boolean isAlive() {
            return this.entity != null && this.entity.isAlive();
        }
    }

    private record PendingSlashDamage(MirrorBossSkillConfig.SlashHitEvent hitEvent, int damageTick, boolean rearOrigin) {
    }

    private record FinishCheck(boolean shouldFinish, boolean sheatheDetected) {
        private static final FinishCheck NO = new FinishCheck(false, false);
    }
}
