package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.bosses.entity.control.BossGrabAnchorEntity;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo5Phase2Skill {
    private static final String NO_GRAVITY_REASON = "combo5_ph2";
    private static final float UPPER_SLASH_ROLL = -80.0F;
    private static final float FINAL_HIT_ROLL = 0.0F;
    private static final float CIRCLE_SLASH_ROLL = 0.0F;
    private static final float PHANTOM_SWORD_ROLL = -90.0F;
    private static final int CIRCLE_SLASH_VULNERABLE_START_TICKS = 8;
    private static final int CIRCLE_SLASH_SHEATHE_TICKS = 36;
    private static final int OPENING_PREPARE_TICKS = 10;
    private static final int RISING_WARNING_TICKS = 10;
    private static final int RISING_TO_UPPER_PREPARE_TICKS = 30;
    private static final int UPPER_PREPARE_TICKS = 12;
    private static final int UPPER_COMBO_START_TICKS = 5;
    private static final int UPPER_HIT_TICKS = 12;
    private static final int CIRCLE_PREPARE_TICKS = 15;
    private static final int POSITION_SYNC_TICKS_AFTER_TELEPORT = 5;
    private static final double SUCCESS_SLAM_RADIUS = 8.0D;
    private static final double MISS_CIRCLE_DASH_DISTANCE = 10.0D;
    private static final float[] FLURRY_ROLLS = {-90.0F, 90.0F, -75.0F, 75.0F, -55.0F, 55.0F, 5.0F};
    private static final FormationSlot[] PHANTOM_SWORD_BASE_SLOTS = {
            new FormationSlot(0.0D, 3.75D),
            new FormationSlot(-2.0D, 2.0D),
            new FormationSlot(2.0D, 2.0D),
            new FormationSlot(-3.0D, 0.75D),
            new FormationSlot(3.0D, 0.75D)
    };

    private final MirrorBossEntity boss;
    private boolean active;
    private int runtimeRevision;
    private int skillTick;
    private int risingWarningStartTick = -1;
    private int risingStartTick = -1;
    private int upperPrepareStartTick = -1;
    private int upperMissFollowupTick = -1;
    private boolean risingWarningStarted;
    private boolean upperPrepareStarted;
    private boolean upperComboStarted;
    private boolean upperResolved;
    private boolean grabStarted;
    private boolean flurryStarted;
    private boolean finalHitDone;
    private boolean slamPreparing;
    private boolean slamFalling;
    private boolean slamLanded;
    private boolean hasChargeAnchor;
    private BossGrabAnchorEntity grabAnchor;
    private Vec3 chargeAnchorPosition = Vec3.ZERO;
    private Vec3 grabStartPosition = Vec3.ZERO;
    private Vec3 grabAirPosition = Vec3.ZERO;
    private Vec3 grabPosition = Vec3.ZERO;
    private Vec3 flurryBossPosition = Vec3.ZERO;
    private Vec3 slamLandingPosition = Vec3.ZERO;
    private Vec3 slamBossLandingPosition = Vec3.ZERO;
    private Vec3 slamAirPosition = Vec3.ZERO;
    private boolean hasLockedYaw;
    private float lockedYaw;
    private boolean followupStarted;
    private int followupStartTick = -1;
    private double followupCircleDashDistance = 0.0D;
    private boolean circleWarningStarted;
    private boolean circleSlashStarted;
    private boolean circleSlashDamageApplied;
    private int circleSlashStartTick = -1;
    private int circleSlashVisualStep;
    private boolean risingStarted;
    private boolean risingSecondHitDone;
    private Vec3 risingBackstepStartPosition = Vec3.ZERO;
    private Vec3 risingBackstepEndPosition = Vec3.ZERO;
    private boolean risingBackstepLandingSynced;
    private int bossSyncTicks;
    private final MirrorBossApproachStep approachStep = new MirrorBossApproachStep();
    private final MirrorBossRapidSlashDash circleSlashDash = new MirrorBossRapidSlashDash();
    private int followupFinalComboTick = -1;
    private String followupFinalCombo = "";
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();

    public MirrorBossCombo5Phase2Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        this.releaseGrabAnchor(null);
        this.active = false;
        this.skillTick = 0;
        this.risingWarningStartTick = -1;
        this.risingStartTick = -1;
        this.upperPrepareStartTick = -1;
        this.upperMissFollowupTick = -1;
        this.risingWarningStarted = false;
        this.upperPrepareStarted = false;
        this.upperComboStarted = false;
        this.upperResolved = false;
        this.grabStarted = false;
        this.flurryStarted = false;
        this.finalHitDone = false;
        this.slamPreparing = false;
        this.slamFalling = false;
        this.slamLanded = false;
        this.hasChargeAnchor = false;
        this.chargeAnchorPosition = Vec3.ZERO;
        this.grabStartPosition = Vec3.ZERO;
        this.grabAirPosition = Vec3.ZERO;
        this.grabPosition = Vec3.ZERO;
        this.flurryBossPosition = Vec3.ZERO;
        this.slamLandingPosition = Vec3.ZERO;
        this.slamBossLandingPosition = Vec3.ZERO;
        this.slamAirPosition = Vec3.ZERO;
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.followupStarted = false;
        this.followupStartTick = -1;
        this.followupCircleDashDistance = 0.0D;
        this.circleWarningStarted = false;
        this.circleSlashStarted = false;
        this.circleSlashDamageApplied = false;
        this.circleSlashStartTick = -1;
        this.circleSlashVisualStep = 0;
        this.risingStarted = false;
        this.risingSecondHitDone = false;
        this.risingBackstepStartPosition = Vec3.ZERO;
        this.risingBackstepEndPosition = Vec3.ZERO;
        this.risingBackstepLandingSynced = false;
        this.bossSyncTicks = 0;
        this.approachStep.reset();
        this.circleSlashDash.reset();
        this.followupFinalComboTick = -1;
        this.followupFinalCombo = "";
        this.pendingSlashDamages.clear();
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
    }

    public boolean start(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings, String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 start rejected reason={} targetPresent={} sameLevel={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive(),
                        target != null && target.level() == this.boss.level());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.refreshLocks(settings);
        this.teleportBehindTarget(config, settings, target);
        this.lockFacingToTarget(target, settings, "charge_start");
        this.playCombo(config.chargeCombo);
        this.spawnWarningRing(settings, OPENING_PREPARE_TICKS, "opening_prepare");
        this.risingWarningStartTick = this.a4SecondDamageTick(config, settings);
        this.risingStartTick = this.risingWarningStartTick + RISING_WARNING_TICKS;
        this.upperPrepareStartTick = this.risingStartTick + RISING_TO_UPPER_PREPARE_TICKS;

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo5_ph2 by {} target={} openingPrepare={} risingWarningStart={} risingStart={} upperPrepare={} upperHitTick={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), OPENING_PREPARE_TICKS,
                    this.risingWarningStartTick, this.risingStartTick, this.upperPrepareStartTick,
                    this.upperHitTick(config));
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            this.finish(config, settings, null);
            return;
        }

        this.refreshLocks(settings);
        this.tickPositionSync();
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (this.followupStarted) {
            if (!this.tickFollowupSequence(config, settings, target)) {
                this.skillTick++;
            }
            return;
        }
        if (this.grabStarted && !this.slamLanded) {
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        }

        this.tickOpeningPrepareAnchor(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickOpeningCombos(config, settings, MirrorBossSkillConfig.hitEvents(), target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickApproachStep(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (!this.tickDelayedSlashDamages(settings, target)) return;
        this.tickRisingWarning(settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickEnhancedRisingStar(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickUpperPrepare(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;

        if (this.grabStarted && !this.finalHitDone) {
            if (!this.ensureGrabAnchorRiding(config, settings, target)) {
                this.finish(config, settings, target);
                return;
            }
            this.tickGrabbedTargetPosition(config, settings, target);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
            this.tickComboBFlurry(config, settings, target);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
        }

        if (this.finalHitDone) {
            this.tickSlamSequence(config, settings, target);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
        }

        if (this.slamLanded && this.skillTick >= this.slamToFollowupTick(config)) {
            this.startFollowup(config, settings, target, "slam_landed", config.circleSlashDashDistance);
            if (!this.tickFollowupSequence(config, settings, target)) {
                this.skillTick++;
            }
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

    private void tickPositionSync() {
        if (this.bossSyncTicks <= 0) {
            return;
        }
        this.syncBossPositionAndMotion();
        this.bossSyncTicks--;
    }

    private void tickOpeningPrepareAnchor(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.skillTick >= OPENING_PREPARE_TICKS) {
            return;
        }
        if (this.hasChargeAnchor) {
            this.moveBossForScriptedPositionFacing(this.chargeAnchorPosition, target.position(), settings,
                    "opening_prepare_track");
        } else {
            this.lockFacingToTarget(target, settings, "opening_prepare_track");
        }
    }

    private void syncBossFor(int ticks) {
        this.bossSyncTicks = Math.max(this.bossSyncTicks, Math.max(0, ticks));
        if (ticks > 0) {
            this.syncBossPositionAndMotion();
        }
    }

    private void tickOpeningCombos(MirrorBossSkillConfig.Combo5 config,
                                   MirrorBossSkillConfig.Settings settings,
                                   MirrorBossSkillConfig.HitEvents hitEvents,
                                   ServerPlayer target) {
        this.tryPlayOpeningCombo(OPENING_PREPARE_TICKS + config.followupA1Tick, config.followupA1Combo,
                "opening_a1", settings, target);
        this.tryPlayOpeningCombo(OPENING_PREPARE_TICKS + config.followupA2Tick, config.followupA2Combo,
                "opening_a2", settings, target);
        this.tryPlayOpeningCombo(OPENING_PREPARE_TICKS + config.followupA3Tick, config.followupA3Combo,
                "opening_a3", settings, target);
        this.tryPlayOpeningCombo(OPENING_PREPARE_TICKS + config.followupA4Tick, config.followupA4Combo,
                "opening_a4", settings, target);
        this.tickOpeningSlashHitEvents(config, settings, hitEvents, target);
    }

    private void tryPlayOpeningCombo(int eventTick, String comboId, String label,
                                     MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.skillTick != eventTick) {
            return;
        }
        this.snapBossToGround(settings, target, label);
        this.startApproachStep(settings, target, label);
        this.playCombo(comboId);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 opening combo label={} combo={} skillTick={}.",
                    this.boss.getUUID(), label, comboId, this.skillTick);
        }
    }

    private void tickOpeningSlashHitEvents(MirrorBossSkillConfig.Combo5 config,
                                           MirrorBossSkillConfig.Settings settings,
                                           MirrorBossSkillConfig.HitEvents hitEvents,
                                           ServerPlayer target) {
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("combo5_ph2_opening_a1",
                OPENING_PREPARE_TICKS + config.followupA1Tick, config.followupA1Combo), settings, hitEvents, target,
                true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("combo5_ph2_opening_a2",
                OPENING_PREPARE_TICKS + config.followupA2Tick, config.followupA2Combo), settings, hitEvents, target,
                true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("combo5_ph2_opening_a3",
                OPENING_PREPARE_TICKS + config.followupA3Tick, config.followupA3Combo), settings, hitEvents, target,
                true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("combo5_ph2_opening_a4",
                OPENING_PREPARE_TICKS + config.followupA4Tick, config.followupA4Combo), settings, hitEvents, target,
                true);
    }

    private void tickRisingWarning(MirrorBossSkillConfig.Settings settings) {
        if (this.risingWarningStartTick < 0 || this.risingWarningStarted
                || this.skillTick != this.risingWarningStartTick) {
            return;
        }
        this.risingWarningStarted = true;
        this.spawnWarningRing(settings, RISING_WARNING_TICKS, "rising_star_prepare");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 rising warning started skillTick={} duration={}.",
                    this.boss.getUUID(), this.skillTick, RISING_WARNING_TICKS);
        }
    }

    private void tickEnhancedRisingStar(MirrorBossSkillConfig.Combo5 config,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (this.risingStartTick < 0 || this.skillTick < this.risingStartTick) {
            return;
        }
        if (!this.risingStarted) {
            this.startFollowupRisingStar(config, settings, target);
        }
        this.tickFollowupRisingStar(config, settings, target);
    }

    private void tickUpperPrepare(MirrorBossSkillConfig.Combo5 config,
                                  MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        if (this.upperPrepareStartTick < 0 || this.skillTick < this.upperPrepareStartTick) {
            return;
        }

        int elapsed = this.skillTick - this.upperPrepareStartTick;
        if (!this.upperPrepareStarted) {
            this.upperPrepareStarted = true;
            this.teleportBehindTarget(config, settings, target);
            this.lockFacingToTarget(target, settings, "upper_prepare");
            this.playCombo(config.chargeCombo);
            this.spawnPurpleWarningRing(settings, UPPER_PREPARE_TICKS, "upper_prepare");
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 upper prepare started skillTick={} comboStart={} hitTick={}.",
                        this.boss.getUUID(), this.skillTick,
                        this.upperPrepareStartTick + UPPER_COMBO_START_TICKS,
                        this.upperPrepareStartTick + UPPER_HIT_TICKS);
            }
        }

        if (elapsed >= 0 && elapsed < UPPER_COMBO_START_TICKS) {
            this.lockFacingToTarget(target, settings, "upper_prepare_track");
            this.syncBossPositionAndMotion();
        }
        if (!this.upperComboStarted && elapsed == UPPER_COMBO_START_TICKS) {
            this.upperComboStarted = true;
            this.applyLockedYaw();
            this.playCombo(config.upperSlashCombo);
        }
        if (!this.upperResolved && elapsed == UPPER_HIT_TICKS) {
            this.resolveUpperHit(config, settings, target);
            if (!this.grabStarted && this.upperMissFollowupTick >= 0 && this.active) {
                this.startFollowup(config, settings, target, "upper_miss", MISS_CIRCLE_DASH_DISTANCE);
            }
        }
    }

    private void teleportBehindTarget(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target) {
        Vec3 from = this.boss.position();
        Vec3 destination = MirrorBossMovementHelper.targetBackGroundedDestination(this.boss, target,
                config.backTeleportDistance);
        MirrorBossAfterimages.spawnTrail(this.boss, from, destination, settings, config.backTeleportAfterimageCount);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
        this.moveBossForScriptedPosition(destination);
        this.chargeAnchorPosition = destination;
        this.hasChargeAnchor = true;
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, destination);
        this.lockFacingToTarget(target, settings, "back_teleport");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 back teleport from={} to={} distance={} afterimages={}.",
                    this.boss.getUUID(), from, destination, config.backTeleportDistance,
                    config.backTeleportAfterimageCount);
        }
    }

    private void resolveUpperHit(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                 ServerPlayer target) {
        this.upperResolved = true;
        this.applyLockedYaw();
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo5_upperslash",
                this.skillTick,
                UPPER_SLASH_ROLL,
                config.upperDamage,
                false,
                false
        );
        hitEvent.slashSize = config.upperSlashSize;
        hitEvent.hitRange = config.upperHitRange;
        hitEvent.hitAngleDegrees = config.upperHitAngleDegrees;
        hitEvent.hitHeightTolerance = config.upperHitHeightTolerance;
        hitEvent.knockbackHorizontal = 0.0D;
        hitEvent.knockbackVertical = 0.0D;

        boolean visualSpawned = SlashBladeCompat.spawnMirrorSlashVisuals(this.boss, hitEvent, settings, settings.debugLog);
        if (target.isCreative() || target.isSpectator()) {
            this.upperMissFollowupTick = this.skillTick;
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 upper skipped creative/spectator target={} visualSpawned={}.",
                        this.boss.getUUID(), target.getUUID(), visualSpawned);
            }
            return;
        }

        SlashBladeCompat.MirrorDamageResult damageResult = SlashBladeCompat.applyMirrorSlashVoidDamage(
                this.boss,
                target,
                hitEvent,
                config.upperDamage,
                settings,
                settings.debugLog,
                "combo5_upperslash"
        );
        if (damageResult.attempted() && target.isAlive()) {
            this.startGrab(config, settings, target);
        } else if (!damageResult.attempted()) {
            this.upperMissFollowupTick = this.skillTick;
        }

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 upper resolved visualSpawned={} attempted={} hurt={} upperMissFollowupTick={}.",
                    this.boss.getUUID(), visualSpawned, damageResult.attempted(), damageResult.hurt(),
                    this.upperMissFollowupTick);
        }
    }

    private void startGrab(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                           ServerPlayer target) {
        if (!(this.boss.level() instanceof ServerLevel serverLevel)) {
            this.upperMissFollowupTick = this.skillTick;
            return;
        }

        this.grabStarted = true;
        this.grabStartPosition = target.position();
        this.grabAirPosition = this.grabStartPosition.add(0.0D, config.grabLiftHeight, 0.0D);
        this.grabPosition = this.grabStartPosition;
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);

        BossGrabAnchorEntity anchor = new BossGrabAnchorEntity(
                this.boss.level(),
                this.grabStartPosition,
                target,
                config.grabAnchorLifetimeTicks
        );
        boolean spawned = serverLevel.addFreshEntity(anchor);
        if (!spawned) {
            this.grabStarted = false;
            this.upperMissFollowupTick = this.skillTick;
            return;
        }

        this.grabAnchor = anchor;
        this.moveGrabAnchor(this.grabStartPosition, target);
        target.setDeltaMovement(0.0D, config.upperLaunchVertical, 0.0D);
        target.hurtMarked = true;
        this.syncTargetMotion(target);
        boolean mounted = target.startRiding(anchor, true);
        target.setShiftKeyDown(false);
        target.fallDistance = 0.0F;
        if (!mounted) {
            this.releaseGrabAnchor(target);
            this.grabStarted = false;
            this.upperMissFollowupTick = this.skillTick;
        }

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 grab started target={} mounted={} start={} air={} liftTicks={} anchor={} lifetimeTicks={}.",
                    this.boss.getUUID(), target.getUUID(), mounted, this.grabStartPosition, this.grabAirPosition,
                    config.grabLiftTicks, anchor.getId(), config.grabAnchorLifetimeTicks);
        }
    }

    private boolean ensureGrabAnchorRiding(MirrorBossSkillConfig.Combo5 config,
                                           MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.grabAnchor == null || !this.grabAnchor.isAlive()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 grab anchor missing target={} lifetimeTicks={}.",
                        this.boss.getUUID(), target.getUUID(), config.grabAnchorLifetimeTicks);
            }
            return false;
        }

        target.setShiftKeyDown(false);
        if (target.getVehicle() == this.grabAnchor) {
            target.fallDistance = 0.0F;
            return true;
        }

        boolean mounted = target.startRiding(this.grabAnchor, true);
        target.setShiftKeyDown(false);
        target.fallDistance = 0.0F;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 restored target riding target={} mounted={}.",
                    this.boss.getUUID(), target.getUUID(), mounted);
        }
        return mounted || target.getVehicle() == this.grabAnchor;
    }

    private void tickGrabbedTargetPosition(MirrorBossSkillConfig.Combo5 config,
                                           MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!this.flurryStarted && this.skillTick >= this.flurryStartTick(config)) {
            this.startFlurry(config, settings, target);
        }

        if (this.flurryStarted) {
            this.grabPosition = this.grabAirPosition;
            this.moveGrabAnchor(this.grabPosition, target);
            this.moveBossForScriptedPositionFacing(this.flurryBossPosition, this.grabPosition, settings, "combo_b_hold");
            return;
        }

        int elapsed = Math.max(0, this.skillTick - this.upperHitTick(config));
        double progress = Math.min(1.0D, elapsed / (double) Math.max(1, config.grabLiftTicks));
        double eased = progress * progress * (3.0D - 2.0D * progress);
        this.grabPosition = lerp(this.grabStartPosition, this.grabAirPosition, eased);
        this.moveGrabAnchor(this.grabPosition, target);
        this.lockFacingToTarget(target, settings, "grab_lift");
    }

    private void startFlurry(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                             ServerPlayer target) {
        this.flurryStarted = true;
        this.grabPosition = this.grabAirPosition;
        Vec3 from = this.boss.position();
        Vec3 horizontal = new Vec3(this.grabPosition.x - from.x, 0.0D, this.grabPosition.z - from.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        }
        Vec3 direction = horizontal.normalize();
        this.flurryBossPosition = new Vec3(
                this.grabPosition.x - direction.x * config.flurryDistance,
                this.grabPosition.y,
                this.grabPosition.z - direction.z * config.flurryDistance
        );
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        MirrorBossAfterimages.spawnTrail(this.boss, from, this.flurryBossPosition,
                settings, MirrorBossSkillConfig.afterimage().combo5Count);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
        this.moveBossForScriptedPositionFacing(this.flurryBossPosition, this.grabPosition, settings, "combo_b_start");
        MirrorBossMovementHelper.playTeleportEffects(this.boss, this.flurryBossPosition);
        this.playCombo(config.comboBPrepareCombo);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 flurry started bossPosition={} grabbedPosition={} distance={} prepareCombo={} comboBStartDelay={}.",
                    this.boss.getUUID(), this.flurryBossPosition, this.grabPosition, config.flurryDistance,
                    config.comboBPrepareCombo, config.comboBAfterTeleportDelayTicks);
        }
    }

    private void tickComboBFlurry(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        if (!this.flurryStarted) {
            return;
        }

        int lastIndex = config.comboBComboIds.size() - 1;
        for (int index = 0; index < config.comboBComboIds.size(); index++) {
            int comboTick = this.comboBTick(config, index);
            int hitDelay = index == lastIndex ? config.comboBFinalHitDelayTicks : config.comboBHitDelayTicks;
            if (this.skillTick == comboTick) {
                this.moveBossForScriptedPositionFacing(this.flurryBossPosition, this.grabPosition,
                        settings, "combo_b_" + (index + 1));
                this.playCombo(config.comboBComboIds.get(index));
            }
            if (this.skillTick == comboTick + hitDelay) {
                if (index == lastIndex) {
                    this.finishFlurry(config, settings, target);
                } else {
                    this.applyComboBHit(config, settings, target, index);
                }
            }
        }
    }

    private void applyComboBHit(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target, int index) {
        this.moveBossForScriptedPositionFacing(this.flurryBossPosition, this.grabPosition,
                settings, "combo_b_hit_" + (index + 1));
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo5_combo_b_" + (index + 1),
                this.skillTick,
                FLURRY_ROLLS[index % FLURRY_ROLLS.length],
                config.comboBDamage,
                false,
                false
        );
        hitEvent.slashSize = config.comboBSlashSize;
        hitEvent.hitRange = config.comboBHitRange;
        hitEvent.hitAngleDegrees = config.comboBHitAngleDegrees;
        hitEvent.hitHeightTolerance = config.comboBHitHeightTolerance;
        hitEvent.knockbackHorizontal = 0.0D;
        hitEvent.knockbackVertical = 0.0D;
        boolean visualSpawned = SlashBladeCompat.spawnMirrorSlashVisuals(this.boss, hitEvent, settings, settings.debugLog);
        boolean damaged = SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, hitEvent, settings, settings.debugLog);
        this.moveGrabAnchor(this.grabPosition, target);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 combo_b hit index={} visualSpawned={} damaged={}.",
                    this.boss.getUUID(), index, visualSpawned, damaged);
        }
    }

    private void finishFlurry(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                              ServerPlayer target) {
        this.moveBossForScriptedPositionFacing(this.flurryBossPosition, this.grabPosition,
                settings, "combo_b_final");
        this.finalHitDone = true;
        this.releaseGrabAnchor(target);

        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo5_final_hit",
                this.skillTick,
                FINAL_HIT_ROLL,
                config.finalHitDamage,
                true,
                false
        );
        hitEvent.slashSize = config.finalHitSlashSize;
        hitEvent.hitRange = config.comboBHitRange;
        hitEvent.hitAngleDegrees = config.comboBHitAngleDegrees;
        hitEvent.hitHeightTolerance = config.comboBHitHeightTolerance;
        hitEvent.knockbackHorizontal = 0.0D;
        hitEvent.knockbackVertical = 0.0D;
        boolean visualSpawned = SlashBladeCompat.spawnMirrorSlashVisuals(this.boss, hitEvent, settings, settings.debugLog);
        boolean damaged = SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, hitEvent, settings, settings.debugLog);

        Vec3 launchDirection = target.position().subtract(this.boss.position());
        launchDirection = new Vec3(launchDirection.x, 0.0D, launchDirection.z);
        if (launchDirection.lengthSqr() < 1.0E-4D) {
            launchDirection = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        }
        Vec3 launch = launchDirection.normalize().scale(config.finalLaunchHorizontal)
                .add(0.0D, -config.finalLaunchDownward, 0.0D);
        if (damaged) {
            this.forceTargetVelocity(target, launch);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 final hit visualSpawned={} damaged={} forcedLaunch={}.",
                    this.boss.getUUID(), visualSpawned, damaged, damaged ? launch : Vec3.ZERO);
        }
    }

    private void tickSlamSequence(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        int prepareStartTick = this.slamPrepareStartTick(config);
        int fallStartTick = this.slamFallStartTick(config);
        int landingTick = this.slamLandingTick(config);

        if (this.skillTick == prepareStartTick) {
            this.startSlamPrepare(config, settings, target);
        }
        if (this.slamPreparing && this.skillTick >= prepareStartTick && this.skillTick < fallStartTick) {
            this.moveBossForScriptedPositionFacing(this.slamAirPosition, target.position(), settings, "slam_prepare_hold");
        }
        if (this.skillTick == fallStartTick) {
            this.startSlamFall(settings, target);
        }
        if (this.skillTick == landingTick) {
            this.landSlam(config, settings, target);
        }
    }

    private void startSlamPrepare(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        this.slamPreparing = true;
        this.slamLandingPosition = MirrorBossAerialSmash.targetGroundedLandingPosition(this.boss, target);
        this.slamAirPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.slamLandingPosition,
                config.slamAirHeight);
        Vec3 from = this.boss.position();
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        MirrorBossAfterimages.spawnTrail(this.boss, from, this.slamAirPosition,
                settings, config.slamTeleportAfterimageCount);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, from);
        this.moveBossForScriptedPositionFacing(this.slamAirPosition, target.position(), settings, "slam_prepare_start");
        MirrorBossMovementHelper.playTeleportEffects(this.boss, this.slamAirPosition);
        this.playCombo(config.slamPrepareCombo);
        MirrorBossAerialSmash.spawnTelegraph(this.boss, this.slamLandingPosition, config.slamPrepareTicks,
                config.slamTelegraphColor, SUCCESS_SLAM_RADIUS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 slam prepare landing={} air={} prepareTicks={} radius={}.",
                    this.boss.getUUID(), this.slamLandingPosition, this.slamAirPosition,
                    config.slamPrepareTicks, SUCCESS_SLAM_RADIUS);
        }
    }

    private void startSlamFall(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.slamPreparing = false;
        this.slamFalling = true;
        Vec3 fallStartPosition = this.boss.position();
        this.moveBossForScriptedPositionFacing(fallStartPosition, target.position(), settings, "slam_fall_start");
        this.playCombo(MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        MirrorBossAfterimages.spawnTrail(this.boss, fallStartPosition, this.slamLandingPosition,
                settings, MirrorBossAerialSmash.AFTERIMAGE_COUNT);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 slam fall start={} landing={}.",
                    this.boss.getUUID(), fallStartPosition, this.slamLandingPosition);
        }
    }

    private void landSlam(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                          ServerPlayer target) {
        this.slamFalling = false;
        this.slamLanded = true;
        this.slamLandingPosition = MirrorBossMovementHelper.groundedPositionNear(this.boss, this.slamLandingPosition);
        this.slamBossLandingPosition = MirrorBossAerialSmash.bossLandingPosition(this.boss, target,
                this.slamLandingPosition, MirrorBossAerialSmash.DEFAULT_BOSS_LANDING_TARGET_DISTANCE);
        this.moveBossForScriptedPositionFacing(this.slamBossLandingPosition, target.position(), settings, "slam_landing");
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        this.boss.setOnGround(true);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        boolean damaged = MirrorBossAerialSmash.applyLandingDamage(
                this.boss,
                target,
                this.slamLandingPosition,
                SUCCESS_SLAM_RADIUS,
                config.slamDamage,
                settings,
                "combo5_slam_landing"
        );
        MirrorBossLandingEffects.play(this.boss, config, this.slamLandingPosition, SUCCESS_SLAM_RADIUS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 slam landed tick={} damaged={} radius={}.",
                    this.boss.getUUID(), this.skillTick, damaged, SUCCESS_SLAM_RADIUS);
        }
    }

    private void startFollowup(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                               ServerPlayer target, String reason, double circleDashDistance) {
        this.followupStarted = true;
        this.followupStartTick = this.skillTick;
        this.followupCircleDashDistance = Math.max(0.0D, circleDashDistance);
        this.upperMissFollowupTick = -1;
        this.circleWarningStarted = false;
        this.circleSlashStarted = false;
        this.circleSlashDamageApplied = false;
        this.circleSlashStartTick = -1;
        this.circleSlashVisualStep = 0;
        this.risingStarted = false;
        this.risingSecondHitDone = false;
        this.risingStartTick = -1;
        this.risingBackstepStartPosition = Vec3.ZERO;
        this.risingBackstepEndPosition = Vec3.ZERO;
        this.risingBackstepLandingSynced = false;
        this.approachStep.reset();
        this.circleSlashDash.reset();
        this.followupFinalComboTick = -1;
        this.followupFinalCombo = "";
        this.pendingSlashDamages.clear();
        this.releaseGrabAnchor(target);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        if (!"upper_miss".equals(reason)) {
            this.snapBossToGround(settings, target, "followup_start:" + reason);
        }
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        this.lockFacingToTarget(target, settings, "followup_start:" + reason);
        this.spawnRedWarningRing(settings, CIRCLE_PREPARE_TICKS, "circle_prepare:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 followup started reason={} startTick={} prepareTicks={} circleSlashTick={} dashDistance={} circleSheatheElapsed={}.",
                    this.boss.getUUID(), reason, this.followupStartTick, CIRCLE_PREPARE_TICKS,
                    this.circleSlashTick(config), this.followupCircleDashDistance, CIRCLE_SLASH_SHEATHE_TICKS);
        }
    }

    private boolean tickFollowupSequence(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target) {
        int revision = this.runtimeRevision;
        int elapsed = this.followupElapsed();
        this.tickCirclePrepare(config, settings, target, elapsed);
        if (!this.isDamageRuntimeCurrent(revision, target)) return true;
        if (elapsed == this.circleSlashTick(config)) {
            this.startCircleSlash(config, settings, target);
        }
        this.tickApproachStep(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return true;
        this.tickCircleDash(config, settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return true;
        this.tickCircleSlashVisualSequence(config, settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return true;
        this.tickCircleSlashDamage(config, settings, target, elapsed);
        if (!this.isDamageRuntimeCurrent(revision, target)) return true;
        this.updatePreSheatheVulnerability(config, target);
        if (!this.tickDelayedSlashDamages(settings, target)) return true;

        FinishCheck finishCheck = this.followupFinishCheck(config);
        if (finishCheck.shouldFinish()
                && this.pendingSlashDamages.isEmpty()
                && !this.circleSlashDash.canTick()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 followup finish detected skillTick={} circleSlashStartTick={} sheatheDetected={} finalCombo={}.",
                        this.boss.getUUID(), this.skillTick, this.circleSlashStartTick,
                        finishCheck.sheatheDetected(), this.followupFinalCombo);
            }
            this.finish(config, settings, target);
            return true;
        }
        return false;
    }

    private void tickCirclePrepare(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target, int elapsed) {
        int prepareStart = this.circlePrepareStartTick(config);
        int circleTick = this.circleSlashTick(config);
        if (elapsed == prepareStart) {
            this.circleWarningStarted = true;
            this.lockFacingToTarget(target, settings, "circle_prepare");
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 circle prepare started skillTick={} elapsed={} duration={} keepingPreviousCombo={}.",
                        this.boss.getUUID(), this.skillTick, elapsed, CIRCLE_PREPARE_TICKS, this.followupFinalCombo);
            }
        }
        if (this.circleWarningStarted && elapsed >= prepareStart && elapsed < circleTick) {
            this.lockFacingToTarget(target, settings, "circle_prepare_track");
        }
    }

    private void startCircleSlash(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        this.circleSlashStarted = true;
        this.circleSlashStartTick = this.skillTick;
        this.circleSlashVisualStep = 0;
        this.snapBossToGround(settings, target, "circle_slash_start");
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        if (horizontalDelta.lengthSqr() < 1.0E-4D) {
            horizontalDelta = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        }
        this.lockYawFromDirection(horizontalDelta, settings, "circle_slash_dash");
        double dashDistance = this.followupCircleDashDistance > 0.0D
                ? this.followupCircleDashDistance
                : config.circleSlashDashDistance;
        MirrorBossRapidSlashDash.StartResult dash = this.circleSlashDash.start(
                this.boss,
                horizontalDelta,
                dashDistance,
                config.circleSlashDashTicks
        );
        this.playCombo(config.circleSlashCombo);
        this.followupFinalComboTick = this.skillTick;
        this.followupFinalCombo = config.circleSlashCombo;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 circle_slash started skillTick={} direction={} dashDistance={} dashTicks={} perTick={} visualSteps={}.",
                    this.boss.getUUID(), this.skillTick, dash.direction(), dashDistance,
                    dash.ticksRemaining(), dash.distancePerTick(), config.circleDriveCount);
        }
    }

    private void tickCircleSlashVisualSequence(MirrorBossSkillConfig.Combo5 config,
                                               MirrorBossSkillConfig.Settings settings) {
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0 || config.circleDriveCount <= 0) {
            return;
        }

        int elapsed = this.skillTick - this.circleSlashStartTick;
        int firstVisualTick = Math.max(0, config.circleSlashFirstHitDelayTicks);
        int count = Math.max(1, config.circleDriveCount);
        while (this.circleSlashVisualStep < count
                && elapsed >= firstVisualTick + this.circleSlashVisualStep) {
            this.spawnCircleSlashSequenceStep(config, settings, this.circleSlashVisualStep, count);
            this.circleSlashVisualStep++;
        }
    }

    private void spawnCircleSlashSequenceStep(MirrorBossSkillConfig.Combo5 config,
                                              MirrorBossSkillConfig.Settings settings,
                                              int index, int count) {
        float yawOffset = this.circleSlashYawOffset(index, count);
        int color = this.circleSequenceColor(index, count);
        SlashBladeCompat.SlashVisualsResult visuals = this.spawnCircleSlashVisual(config, settings, yawOffset, color, index);
        this.spawnCircleDrive(config, yawOffset, color, index);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 circle_slash visual step index={} count={} yawOffset={} color={} slashSpawned={} driveColor={}.",
                    this.boss.getUUID(), index, count, yawOffset, color,
                    visuals.primaryVisualSpawned() || visuals.mirroredVisualSpawned(), color);
        }
    }

    private SlashBladeCompat.SlashVisualsResult spawnCircleSlashVisual(MirrorBossSkillConfig.Combo5 config,
                                                                       MirrorBossSkillConfig.Settings settings,
                                                                       float yawOffset, int color, int index) {
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo5_circle_slash_" + index,
                this.skillTick,
                CIRCLE_SLASH_ROLL,
                0.0D,
                true,
                false
        );
        hitEvent.slashSize = Math.max(1.0D, config.circleDriveSize * 0.5D);
        hitEvent.color = color;
        hitEvent.yawOffsetDegrees = (double) yawOffset - 22.5D;
        hitEvent.hitRange = config.circleSlashHitRadius;
        hitEvent.hitAngleDegrees = 360.0D;
        hitEvent.hitHeightTolerance = config.circleSlashHitHeightTolerance;
        return SlashBladeCompat.spawnMirrorSlashVisualsDetailed(this.boss, hitEvent, settings, settings.debugLog);
    }

    private void spawnCircleDrive(MirrorBossSkillConfig.Combo5 config, float yawOffset, int color, int index) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }

        float yaw = this.boss.getYRot() + yawOffset;
        Vec3 direction = Vec3.directionFromRotation(0.0F, yaw).normalize();
        Vec3 origin = this.boss.position()
                .add(0.0D, config.circleDriveYOffset, 0.0D)
                .add(direction.scale(0.45D));
        MirrorBossSlashDriveEntity drive = new MirrorBossSlashDriveEntity(
                this.boss.level(),
                this.boss,
                origin,
                direction,
                color,
                (float) config.circleDriveSize,
                (float) config.circleDriveHitboxSize,
                config.circleDriveSpeed,
                config.circleDriveLifetime,
                config.circleDriveDamage,
                0.0F,
                config.circleDriveDamage > 0.0D,
                "combo5_circle_drive_" + index
        );
        level.addFreshEntity(drive);
    }

    private float circleSlashYawOffset(int index, int count) {
        return (float) (180.0D - 360.0D * index / Math.max(1, count));
    }

    private int circleSequenceColor(int index, int count) {
        return Mth.hsvToRgb(index / (float) Math.max(1, count), 0.75F, 1.0F) & 0xFFFFFF;
    }

    private void tickCircleDash(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings) {
        if (!this.circleSlashDash.canTick()) {
            return;
        }

        this.applyLockedYaw();
        double requestedDistance = this.circleSlashDash.distancePerTick();
        Vec3 before = this.circleSlashDash.tick(this.boss);
        double actualDistance = before.distanceTo(this.boss.position());
        if (actualDistance > 0.0D) {
            this.syncBossPositionAndMotion();
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 circle dash tick skillTick={} before={} after={} requested={} actual={} remaining={}.",
                    this.boss.getUUID(), this.skillTick, before, this.boss.position(),
                    requestedDistance, actualDistance, this.circleSlashDash.ticksRemaining());
        }
    }

    private void tickCircleSlashDamage(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target, int elapsed) {
        if (this.circleSlashDamageApplied || config.circleSlashDamage <= 0.0D) {
            return;
        }
        int circleTick = this.circleSlashTick(config);
        boolean hitFrame = elapsed == circleTick + config.circleSlashFirstHitDelayTicks
                || elapsed == circleTick + config.circleSlashSecondHitDelayTicks;
        if (!hitFrame || !this.isTargetInsideCircle(target, config.circleSlashHitRadius,
                config.circleSlashHitHeightTolerance)) {
            return;
        }

        this.circleSlashDamageApplied = SlashBladeCompat.applyMirrorRearDamage(
                this.boss,
                target,
                config.circleSlashDamage,
                settings.knockbackHorizontal,
                settings.knockbackVertical,
                settings,
                settings.debugLog,
                "combo5_circle_slash"
        );
    }

    private void startFollowupRisingStar(MirrorBossSkillConfig.Combo5 config,
                                         MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.risingStarted = true;
        this.risingSecondHitDone = false;
        this.risingStartTick = this.skillTick;
        this.lockFacingToTarget(target, settings, "followup_rising_star");
        this.playCombo(config.risingStarCombo);
        this.followupFinalComboTick = this.skillTick;
        this.followupFinalCombo = config.risingStarCombo;
        this.spawnFollowupRisingStarSlash(config, settings, target, "combo5_followup_rising_star_1");
        this.spawnPhantomSwords(config, settings);
        this.startRisingBackstepArc(config, settings, target);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 followup rising_star started skillTick={} combo={} phantomSwordCount={} backstepStart={} backstepEnd={} backstepTicks={} backstepHeight={}.",
                    this.boss.getUUID(), this.skillTick, config.risingStarCombo, config.phantomSwordCount,
                    this.risingBackstepStartPosition, this.risingBackstepEndPosition,
                    config.risingBackstepTicks, config.risingBackstepHeight);
        }
    }

    private void tickFollowupRisingStar(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (!this.risingStarted || this.risingStartTick < 0) {
            return;
        }
        int elapsed = this.skillTick - this.risingStartTick;
        if (elapsed >= 0 && elapsed < config.risingStarFacingTicks) {
            this.lockFacingToTarget(target, settings, "followup_rising_track");
        }
        this.tickRisingBackstepArc(config, settings, target, elapsed);
        if (!this.risingSecondHitDone && elapsed == config.risingSecondHitTick) {
            this.risingSecondHitDone = true;
            this.spawnFollowupRisingStarSlash(config, settings, target, "combo5_followup_rising_star_2");
        }
    }

    private void spawnFollowupRisingStarSlash(MirrorBossSkillConfig.Combo5 config,
                                              MirrorBossSkillConfig.Settings settings, ServerPlayer target,
                                              String label) {
        MirrorBossRisingStar.spawnSlash(this.boss, target, settings, this.skillTick,
                new MirrorBossRisingStar.Params(config.risingStarDamage, config.risingStarHitRange,
                        config.risingStarHitAngleDegrees, config.risingStarHeightTolerance, config.risingSlashSize),
                label, "combo5");
    }

    private void startRisingBackstepArc(MirrorBossSkillConfig.Combo5 config,
                                        MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        Vec3 forward = MirrorBossMovementHelper.horizontalFacingDirection(this.boss);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 backward = forward.normalize().scale(-1.0D);
        this.risingBackstepStartPosition = this.boss.position();
        Vec3 rawEnd = this.risingBackstepStartPosition.add(backward.scale(config.risingBackstepDistance));
        this.risingBackstepEndPosition = MirrorBossMovementHelper.groundedPositionAt(
                this.boss,
                rawEnd.x,
                this.risingBackstepStartPosition.y + config.risingBackstepHeight + 4.0D,
                rawEnd.z
        );
        this.risingBackstepLandingSynced = false;
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.moveBossForScriptedPositionFacing(this.risingBackstepStartPosition, target.position(), settings,
                "followup_rising_backstep_start");
    }

    private void tickRisingBackstepArc(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target, int elapsed) {
        if (elapsed < 0 || this.risingBackstepStartPosition == Vec3.ZERO
                || this.risingBackstepEndPosition == Vec3.ZERO) {
            return;
        }

        int ticks = Math.max(1, config.risingBackstepTicks);
        if (elapsed <= ticks) {
            double progress = Mth.clamp(elapsed / (double) ticks, 0.0D, 1.0D);
            Vec3 base = lerp(this.risingBackstepStartPosition, this.risingBackstepEndPosition, progress);
            double arcY = config.risingBackstepHeight * 4.0D * progress * (1.0D - progress);
            Vec3 position = new Vec3(base.x, base.y + arcY, base.z);
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
            this.moveBossForScriptedPositionFacing(position, target.position(), settings, "followup_rising_backstep_arc");
            if (elapsed < ticks) {
                return;
            }
        }

        if (!this.risingBackstepLandingSynced) {
            this.risingBackstepLandingSynced = true;
            this.moveBossForScriptedPositionFacing(this.risingBackstepEndPosition, target.position(), settings,
                    "followup_rising_backstep_land");
            this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
            this.boss.setOnGround(true);
        }
        this.boss.fallDistance = 0.0F;
    }

    private void spawnPhantomSwords(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        int count = Math.min(32, Math.max(0, config.phantomSwordCount));
        if (count <= 0) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 skipped phantom swords because count is 0.",
                        this.boss.getUUID());
            }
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
            int warmup = config.phantomSwordWarmupTicks + index;
            sword.configureStandby(
                    this.boss,
                    warmup,
                    config.phantomSwordLifetime,
                    config.phantomSwordSpeed,
                    config.phantomSwordDamage,
                    config.phantomSwordHitboxSize,
                    config.phantomSwordTargetRange,
                    (float) slot.horizontalOffset(),
                    (float) slot.verticalOffset(),
                    (float) config.phantomSwordVisualScale,
                    config.phantomSwordGrowTicks,
                    this.phantomSwordColor(index, count),
                    PHANTOM_SWORD_ROLL,
                    "combo5_phantom_sword"
            );
            level.addFreshEntity(sword);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 spawned phantom swords count={} baseWarmup={} sequentialInterval=1 randomWarmupIgnored={} speed={} lifetime={} scale={}.",
                    this.boss.getUUID(), count, config.phantomSwordWarmupTicks,
                    config.phantomSwordWarmupRandomTicks, config.phantomSwordSpeed,
                    config.phantomSwordLifetime, config.phantomSwordVisualScale);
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

    private void startApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target, String label) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "step:" + label);

        MirrorBossApproachStep.StartResult step = this.approachStep.start(horizontalDelta, settings, label);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 approach step start label={} distance={} targetDistance={} ticks={} perTick={} direction={}.",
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
        if (actualDistance > 0.0D) {
            this.syncBossPositionAndMotion();
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 approach step tick label={} skillTick={} requested={} actual={} remaining={}.",
                    this.boss.getUUID(), this.approachStep.label(), this.skillTick, requestedDistance, actualDistance,
                    this.approachStep.ticksRemaining());
        }
    }

    private void tickSlashHitEvent(MirrorBossSkillConfig.ComboEvent comboEvent,
                                   MirrorBossSkillConfig.Settings settings,
                                   MirrorBossSkillConfig.HitEvents hitEvents,
                                   ServerPlayer target,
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
                this.pendingSlashDamages.add(new PendingSlashDamage(hitEvent, damageTick));
            }
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 followup hit visual label={} skillTick={} combo={} tickOffset={} damageTick={} spawned={}.",
                        this.boss.getUUID(), hitEvent.label, this.skillTick, comboEvent.combo,
                        template.tickOffset, damageTick, spawned);
            }
        }
    }

    private boolean tickDelayedSlashDamages(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        int revision = this.runtimeRevision;
        List<PendingSlashDamage> due = new ArrayList<>();
        Iterator<PendingSlashDamage> iterator = this.pendingSlashDamages.iterator();
        while (iterator.hasNext()) {
            PendingSlashDamage pending = iterator.next();
            if (pending.damageTick() > this.skillTick) continue;
            iterator.remove();
            due.add(pending);
        }
        for (PendingSlashDamage pending : due) {
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
            SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, pending.hitEvent(), settings, settings.debugLog);
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
        }
        return this.isDamageRuntimeCurrent(revision, target);
    }

    private boolean isDamageRuntimeCurrent(int revision, ServerPlayer target) {
        return revision == this.runtimeRevision && this.active && this.boss.isAlive() && !this.boss.isRemoved()
                && target != null && target.isAlive() && !target.isRemoved() && target.level() == this.boss.level();
    }

    private boolean isTargetInsideCircle(ServerPlayer target, double radius, double heightTolerance) {
        Vec3 center = this.boss.position().add(0.0D, this.boss.getBbHeight() * 0.5D, 0.0D);
        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        double dx = targetCenter.x - center.x;
        double dz = targetCenter.z - center.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double vertical = Math.abs(targetCenter.y - center.y);
        return horizontal <= radius && vertical <= heightTolerance;
    }

    private FinishCheck followupFinishCheck(MirrorBossSkillConfig.Combo5 config) {
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0 || this.followupFinalComboTick < 0) {
            return new FinishCheck(false, false);
        }
        int elapsedFromCircleSlash = this.skillTick - this.circleSlashStartTick;
        if (elapsedFromCircleSlash < CIRCLE_SLASH_SHEATHE_TICKS) {
            return new FinishCheck(false, false);
        }

        return new FinishCheck(elapsedFromCircleSlash > CIRCLE_SLASH_SHEATHE_TICKS,
                com.starfantasy.mirrorboss.animation.MirrorBladeMotion.hasPlayedSheathSound(this.boss));
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo5 config, ServerPlayer target) {
        if (!this.circleSlashStarted || this.circleSlashStartTick < 0) {
            this.boss.clearMirrorPreSheatheVulnerable("combo5_ph2:not_circle_slash");
            return;
        }
        int elapsedFromCircleSlash = this.skillTick - this.circleSlashStartTick;
        boolean vulnerable = elapsedFromCircleSlash >= CIRCLE_SLASH_VULNERABLE_START_TICKS
                && elapsedFromCircleSlash <= CIRCLE_SLASH_SHEATHE_TICKS;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo5Count, vulnerable, "combo5_ph2");
    }

    private void finish(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target) {
        this.releaseGrabAnchor(target);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo5_ph2.", this.boss.getUUID());
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo5Count);
    }

    private void releaseGrabAnchor(ServerPlayer target) {
        if (this.grabAnchor != null) {
            if (this.grabAnchor.isAlive()) {
                this.grabAnchor.releaseAndDiscard();
            }
            this.grabAnchor = null;
        }
        if (target != null) {
            Entity vehicle = target.getVehicle();
            if (vehicle instanceof BossGrabAnchorEntity anchor) {
                anchor.releaseAndDiscard();
            }
        }
    }

    private void moveGrabAnchor(Vec3 position, ServerPlayer target) {
        if (this.grabAnchor != null && this.grabAnchor.isAlive()) {
            this.grabAnchor.moveAnchorTo(position);
        }
        target.setShiftKeyDown(false);
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;
        this.syncTargetMotion(target);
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

    private void snapBossToGround(MirrorBossSkillConfig.Settings settings, ServerPlayer target, String reason) {
        Vec3 before = this.boss.position();
        Vec3 grounded = MirrorBossMovementHelper.groundedPositionNear(this.boss, before);
        if (before.distanceToSqr(grounded) > 1.0E-6D) {
            this.moveBossForScriptedPositionFacing(grounded, target.position(), settings, reason);
        }
        this.boss.setOnGround(true);
        this.boss.fallDistance = 0.0F;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5 ground snap reason={} before={} after={}.",
                    this.boss.getUUID(), reason, before, this.boss.position());
        }
    }

    private void syncBossPositionAndMotion() {
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundSetEntityMotionPacket(this.boss));
        }
    }

    private void syncTargetMotion(ServerPlayer target) {
        target.connection.send(new ClientboundSetEntityMotionPacket(target));
    }

    private void forceTargetVelocity(ServerPlayer target, Vec3 velocity) {
        target.setDeltaMovement(velocity);
        target.fallDistance = 0.0F;
        target.hasImpulse = true;
        target.hurtMarked = true;
        this.syncTargetMotion(target);
    }

    private void lockFacingToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        this.lockFacingToPosition(target.position(), settings, reason);
    }

    private void lockFacingToPosition(Vec3 position, MirrorBossSkillConfig.Settings settings, String reason) {
        Vec3 horizontalDelta = new Vec3(position.x - this.boss.getX(), 0.0D, position.z - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, reason);
    }

    private void lockYawFromDirection(Vec3 horizontalDirection, MirrorBossSkillConfig.Settings settings, String reason) {
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDirection);
        if (yaw == null) {
            return;
        }
        this.lockedYaw = yaw;
        this.hasLockedYaw = true;
        this.boss.faceMirrorYaw(yaw, "combo5_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo5_ph2 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo5_ph2:locked");
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks, "combo5_ph2", reason);
    }

    private void spawnRedWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnRed(this.boss, settings, lifetimeTicks, "combo5_ph2", reason);
    }

    private void spawnPurpleWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnPurple(this.boss, settings, lifetimeTicks, "combo5_ph2", reason);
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

    private int upperHitTick(MirrorBossSkillConfig.Combo5 config) {
        return this.upperPrepareStartTick + UPPER_HIT_TICKS;
    }

    private int a4SecondDamageTick(MirrorBossSkillConfig.Combo5 config, MirrorBossSkillConfig.Settings settings) {
        int comboStartTick = OPENING_PREPARE_TICKS + config.followupA4Tick;
        int latestDamageOffset = 0;
        List<MirrorBossSkillConfig.SlashHitTemplate> templates =
                MirrorBossSkillConfig.hitEvents().templates.get(config.followupA4Combo);
        if (templates != null) {
            for (MirrorBossSkillConfig.SlashHitTemplate template : templates) {
                if (template.damage > 0.0D) {
                    latestDamageOffset = Math.max(latestDamageOffset, template.tickOffset);
                }
            }
        }
        return comboStartTick + latestDamageOffset + Math.max(0, settings.damageDelayTicks);
    }

    private int flurryStartTick(MirrorBossSkillConfig.Combo5 config) {
        return this.upperHitTick(config) + config.grabLiftTicks + config.flurryStartDelayTicks;
    }

    private int comboBTick(MirrorBossSkillConfig.Combo5 config, int index) {
        return this.comboBStartTick(config) + Math.max(0, index) * config.comboBIntervalTicks;
    }

    private int comboBStartTick(MirrorBossSkillConfig.Combo5 config) {
        return this.flurryStartTick(config) + config.comboBAfterTeleportDelayTicks;
    }

    private int finalHitTick(MirrorBossSkillConfig.Combo5 config) {
        int lastIndex = Math.max(0, config.comboBComboIds.size() - 1);
        return this.comboBTick(config, lastIndex) + config.comboBFinalHitDelayTicks;
    }

    private int slamPrepareStartTick(MirrorBossSkillConfig.Combo5 config) {
        return this.finalHitTick(config) + config.slamStartDelayTicks;
    }

    private int slamFallStartTick(MirrorBossSkillConfig.Combo5 config) {
        return MirrorBossAerialSmash.actionTick(this.slamPrepareStartTick(config), config.slamPrepareTicks);
    }

    private int slamLandingTick(MirrorBossSkillConfig.Combo5 config) {
        return MirrorBossAerialSmash.landingTick(this.slamPrepareStartTick(config), config.slamPrepareTicks);
    }

    private int slamToFollowupTick(MirrorBossSkillConfig.Combo5 config) {
        return this.slamLandingTick(config) + config.slamToFollowupDelayTicks;
    }

    private int followupElapsed() {
        return this.followupStartTick < 0 ? 0 : this.skillTick - this.followupStartTick;
    }

    private int circlePrepareStartTick(MirrorBossSkillConfig.Combo5 config) {
        return 0;
    }

    private int circleSlashTick(MirrorBossSkillConfig.Combo5 config) {
        return CIRCLE_PREPARE_TICKS;
    }

    private static Vec3 lerp(Vec3 from, Vec3 to, double progress) {
        return new Vec3(
                from.x + (to.x - from.x) * progress,
                from.y + (to.y - from.y) * progress,
                from.z + (to.z - from.z) * progress
        );
    }

    private record PendingSlashDamage(MirrorBossSkillConfig.SlashHitEvent hitEvent, int damageTick) {
    }

    private record FinishCheck(boolean shouldFinish, boolean sheatheDetected) {
    }

    private record FormationSlot(double horizontalOffset, double verticalOffset) {
    }
}
