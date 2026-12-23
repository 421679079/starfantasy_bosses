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
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo2Phase2Skill {
    private static final String NO_GRAVITY_REASON = "combo2_ph2";
    private static final int SHADOW_COUNT = 3;
    private static final int SHADOW_LIFETIME_TICKS = 220;
    private static final int ORBIT_ANCHOR_SETTLE_TICKS = 5;
    private static final int ORBIT_DAMAGE_TICK = 40;
    private static final int ORBIT_SHADOW_COMBO_C_TICK = 35;
    private static final int ORBIT_MOVEMENT_TICKS = ORBIT_SHADOW_COMBO_C_TICK - ORBIT_ANCHOR_SETTLE_TICKS;
    private static final int ORBIT_COLLAPSE_TICK = ORBIT_DAMAGE_TICK;
    private static final int SLAM_PREPARE_TICKS = 20;
    private static final int SLAM_ACTION_LEAD_TICKS = 3;
    private static final int SHADOW_COMBO_C_SLASH_DELAY_TICKS = 5;
    private static final int SHADOW_COMBO_C_FADE_START_TICKS = 15;
    private static final int SHADOW_FADE_TICKS = 10;
    private static final int DUEL_WARNING_TICKS = 10;
    private static final int DUEL_COMBO_B_WARNING_TICKS = 10;
    private static final int DUEL_B7_WARNING_TICKS = 10;
    private static final int DUEL_B7_FLURRY_SLASH_INTERVAL_TICKS = 2;
    private static final int DUEL_B7_HIT_DELAY_TICKS = 13;
    private static final int DUEL_B7_FINAL_SLASH_VISUAL_DELAY_TICKS = 5;
    private static final int DUEL_B7_NATURAL_SHEATHE_TICKS = 36;
    private static final int DUEL_B7_VULNERABLE_DELAY_TICKS = 3;
    private static final int DUEL_ILLUSION_SYNC_TICKS = 5;
    private static final int POSITION_SYNC_TICKS_AFTER_TELEPORT = 5;
    private static final double SHADOW_ALPHA = 0.5D;
    private static final double ORBIT_FINAL_RADIUS = 5.0D;
    private static final double ORBIT_COLLAPSE_RADIUS = 4.0D;
    private static final double BOSS_SLAM_RADIUS = 8.0D;
    private static final double YELLOW_DAMAGE = 30.0D;
    private static final double BOSS_SLAM_DAMAGE = 40.0D;
    private static final double SHADOW_DASH_THROUGH_DISTANCE = 5.0D;
    private static final double SHADOW_SLASH_SIZE = 1.3D;
    private static final double SHADOW_HIT_RANGE = 6.0D;
    private static final double CIRCLE_HIT_HEIGHT_TOLERANCE = 5.0D;
    private static final double DUEL_COMBO_B_DAMAGE = 10.0D;
    private static final double DUEL_COMBO_B_HIT_RANGE = 4.0D;
    private static final double DUEL_COMBO_B7_DAMAGE = 30.0D;
    private static final double DUEL_COMBO_B7_DASH_THROUGH_DISTANCE = 3.0D;
    private static final double DUEL_COMBO_B7_RECTANGLE_WIDTH = 6.0D;
    private static final double DUEL_COMBO_B7_RECTANGLE_HEIGHT = 4.0D;
    private static final int DUEL_COMBO_B7_AFTERIMAGE_COUNT = 4;
    private static final double DUEL_COMBO_B_STEP_SPLIT_DISTANCE = 3.0D;
    private static final double DUEL_COMBO_B_FAR_STEP_DISTANCE = 0.5D;
    private static final double DUEL_COMBO_B_CLOSE_STEP_RATIO = 0.05D;
    private static final double HIDDEN_BOSS_FRONT_DISTANCE = 1.0D;
    private static final double HIDDEN_BOSS_Y_OFFSET = 10.0D;
    private static final float[] FLURRY_ROLLS = {-90.0F, 90.0F, -75.0F, 75.0F, -55.0F, 55.0F, 5.0F};
    private static final String SHADOW_COMBO_C = "slashblade:combo_c";

    private final MirrorBossEntity boss;
    private final List<MirrorBossFutureShadowEntity> shadows = new ArrayList<>();
    private final List<Vec3> shadowDashOrigins = new ArrayList<>();
    private final List<Vec3> shadowDashDirections = new ArrayList<>();
    private final MirrorBossApproachStep approachStep = new MirrorBossApproachStep();
    private final MirrorBossApproachStep duelIllusionApproachStep = new MirrorBossApproachStep();
    private final MirrorBossRapidSlashDash rapidSlashDash = new MirrorBossRapidSlashDash();
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();
    private final List<PendingB7SlashVisual> pendingB7SlashVisuals = new ArrayList<>();
    private boolean active;
    private int runtimeRevision;
    private int skillTick;
    private int orbitSign = 1;
    private Vec3 orbitAnchorPosition = Vec3.ZERO;
    private Vec3 landingPosition = Vec3.ZERO;
    private Vec3 bossLandingPosition = Vec3.ZERO;
    private Vec3 airPosition = Vec3.ZERO;
    private boolean yellowResolved;
    private boolean slamStarted;
    private boolean slamActionStarted;
    private boolean slamLanded;
    private boolean shadowComboStarted;
    private boolean shadowSlashResolved;
    private boolean shadowsFading;
    private boolean rapidWarningSpawned;
    private boolean hasLockedYaw;
    private float lockedYaw;
    private int finalComboTick = -1;
    private String finalCombo = "";
    private int bossSyncTicks;
    private MirrorBossFutureShadowEntity duelIllusion;
    private int duelIllusionSyncTicks;
    private int duelPrepareStartTick = -1;
    private int duelChainStartTick = -1;
    private int duelComboBWarningStartTick = -1;
    private int duelComboBStartTick = -1;
    private int duelComboB7ComboTick = -1;
    private int duelComboB7HitTick = -1;
    private int duelFinishFadeStartTick = -1;
    private int duelFinishTick = -1;
    private boolean duelPrepareWarningsSpawned;
    private boolean duelComboBWarningSpawned;
    private boolean duelComboB7WarningSpawned;
    private boolean duelComboB7Resolved;
    private int lastDuelComboB7FlurrySlashTick = -1;

    public MirrorBossCombo2Phase2Skill(MirrorBossEntity boss) {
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
        this.orbitSign = 1;
        this.orbitAnchorPosition = Vec3.ZERO;
        this.landingPosition = Vec3.ZERO;
        this.bossLandingPosition = Vec3.ZERO;
        this.airPosition = Vec3.ZERO;
        this.yellowResolved = false;
        this.slamStarted = false;
        this.slamActionStarted = false;
        this.slamLanded = false;
        this.shadowComboStarted = false;
        this.shadowSlashResolved = false;
        this.shadowsFading = false;
        this.rapidWarningSpawned = false;
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.finalComboTick = -1;
        this.finalCombo = "";
        this.bossSyncTicks = 0;
        this.duelIllusion = null;
        this.duelIllusionSyncTicks = 0;
        this.duelPrepareStartTick = -1;
        this.duelChainStartTick = -1;
        this.duelComboBWarningStartTick = -1;
        this.duelComboBStartTick = -1;
        this.duelComboB7ComboTick = -1;
        this.duelComboB7HitTick = -1;
        this.duelFinishFadeStartTick = -1;
        this.duelFinishTick = -1;
        this.duelPrepareWarningsSpawned = false;
        this.duelComboBWarningSpawned = false;
        this.duelComboB7WarningSpawned = false;
        this.duelComboB7Resolved = false;
        this.lastDuelComboB7FlurrySlashTick = -1;
        this.shadowDashOrigins.clear();
        this.shadowDashDirections.clear();
        this.approachStep.reset();
        this.duelIllusionApproachStep.reset();
        this.rapidSlashDash.reset();
        this.pendingSlashDamages.clear();
        this.pendingB7SlashVisuals.clear();
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.setMirrorNoPhysics(false);
        this.boss.clearMirrorSpecialInvulnerability();
    }

    public boolean start(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings, String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 start rejected reason={} targetPresent={} sameLevel={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive(),
                        target != null && target.level() == this.boss.level());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.orbitSign = this.boss.getRandom().nextBoolean() ? 1 : -1;
        this.orbitAnchorPosition = MirrorBossMovementHelper.groundedPositionAt(this.boss,
                this.boss.getX(), this.boss.getY() + 4.0D, this.boss.getZ());
        this.landingPosition = MirrorBossMovementHelper.groundedTargetPosition(this.boss, target);
        this.airPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.landingPosition, config.airHeight);

        this.refreshLocks(settings);
        this.boss.setMirrorRenderHidden(true);
        this.tickHiddenBossAnchor(settings, target);
        this.spawnOrbitShadows(settings, target);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo2_ph2 by {} target={} anchorStart={} air={} orbitSign={} shadowCount={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), this.orbitAnchorPosition,
                    this.airPosition, this.orbitSign, this.shadows.size());
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            this.finish(config, settings, null, "target_invalid");
            return;
        }

        this.refreshLocks(settings);
        this.tickHiddenBossAnchor(settings, target);
        this.tickPositionSync();
        if (!this.slamLanded) {
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        }

        if (this.skillTick < ORBIT_SHADOW_COMBO_C_TICK) {
            this.tickOrbitShadows(target);
            this.applyLockedYaw();
        }

        if (this.skillTick == ORBIT_SHADOW_COMBO_C_TICK) {
            this.startShadowComboC(config, settings, target);
        }

        if (this.skillTick == ORBIT_COLLAPSE_TICK) {
            this.resolveOrbitCollapse(config, settings, target);
        }

        this.tickShadowComboC(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickSlam(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickPostSlamCombo2(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;

        if (!this.active) {
            return;
        }
        this.skillTick++;
    }

    private void refreshLocks(MirrorBossSkillConfig.Settings settings) {
        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();
        this.boss.setDeltaMovement(Vec3.ZERO);
    }

    private void tickHiddenBossAnchor(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!this.boss.isMirrorRenderHidden()) {
            return;
        }
        this.boss.lockMirrorSpecialInvulnerability(settings.actionLockRefreshTicks + 2);
        this.boss.setMirrorNoPhysics(true);
        Vec3 position = this.hiddenBossPosition(target);
        this.moveBossForScriptedPosition(position);
        this.boss.faceMirrorTarget(target);
    }

    private Vec3 hiddenBossPosition(ServerPlayer target) {
        Vec3 forward = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (forward.lengthSqr() < 1.0E-4D) {
            double yawRadians = Math.toRadians(target.getYRot());
            forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        }
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 offset = forward.normalize().scale(HIDDEN_BOSS_FRONT_DISTANCE);
        return new Vec3(target.getX() + offset.x, target.getY() + HIDDEN_BOSS_Y_OFFSET, target.getZ() + offset.z);
    }

    private void resolveOrbitCollapse(MirrorBossSkillConfig.Combo2 config,
                                      MirrorBossSkillConfig.Settings settings,
                                      ServerPlayer target) {
        if (this.yellowResolved) {
            return;
        }
        this.yellowResolved = true;
        this.freezeOrbitLandingPosition(config);
        if (!this.isProtectedPlayer(target)
                && MirrorBossAerialSmash.isInsideCircle(target.position(), this.landingPosition,
                ORBIT_COLLAPSE_RADIUS, CIRCLE_HIT_HEIGHT_TOLERANCE)) {
            SlashBladeCompat.applyMirrorDirectDamage(
                    this.boss,
                    target,
                    YELLOW_DAMAGE,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    "combo2_ph2_orbit_collapse"
            );
        }

        this.startBossSlam(config, settings, target);
    }

    private void startBossSlam(MirrorBossSkillConfig.Combo2 config,
                               MirrorBossSkillConfig.Settings settings,
                               ServerPlayer target) {
        this.slamStarted = true;
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorNoPhysics(false);
        this.boss.clearMirrorSpecialInvulnerability();
        this.moveBossForScriptedPosition(this.airPosition);
        this.lockFacingToTarget(target, settings, "slam_prepare");
        this.playCombo(this.boss, config.prepareCombo);
        StarFantasyVfx.groundWarningCircle(this.boss,
                this.landingPosition, SLAM_PREPARE_TICKS, BOSS_SLAM_RADIUS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 slam prepare start tick={} landing={} air={}.",
                    this.boss.getUUID(), this.skillTick, this.landingPosition, this.airPosition);
        }
    }

    private void tickSlam(MirrorBossSkillConfig.Combo2 config,
                          MirrorBossSkillConfig.Settings settings,
                          ServerPlayer target) {
        if (!this.slamStarted || this.slamLanded) {
            return;
        }
        int elapsed = this.skillTick - ORBIT_COLLAPSE_TICK;
        if (!this.slamActionStarted && elapsed >= Math.max(0, SLAM_PREPARE_TICKS - SLAM_ACTION_LEAD_TICKS)) {
            this.slamActionStarted = true;
            this.applyLockedYaw();
            this.playCombo(this.boss, MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
            MirrorBossAfterimages.spawnTrail(this.boss, this.boss.position(), this.landingPosition,
                    settings, MirrorBossAerialSmash.AFTERIMAGE_COUNT);
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 aerial cleave start tick={} landing={}.",
                        this.boss.getUUID(), this.skillTick, this.landingPosition);
            }
        }
        if (elapsed >= SLAM_PREPARE_TICKS) {
            this.landAndSlam(config, settings, target);
        }
    }

    private void landAndSlam(MirrorBossSkillConfig.Combo2 config,
                             MirrorBossSkillConfig.Settings settings,
                             ServerPlayer target) {
        this.slamLanded = true;
        this.bossLandingPosition = MirrorBossAerialSmash.bossLandingPosition(this.boss, target, this.landingPosition,
                MirrorBossAerialSmash.DEFAULT_BOSS_LANDING_TARGET_DISTANCE);
        this.moveBossForScriptedPosition(this.bossLandingPosition);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.applyLockedYaw();
        if (!this.isProtectedPlayer(target)
                && MirrorBossAerialSmash.isInsideCircle(target.position(), this.landingPosition,
                BOSS_SLAM_RADIUS, CIRCLE_HIT_HEIGHT_TOLERANCE)) {
            SlashBladeCompat.applyMirrorDirectDamage(
                    this.boss,
                    target,
                    BOSS_SLAM_DAMAGE,
                    settings.knockbackHorizontal,
                    settings.knockbackVertical,
                    settings,
                    settings.debugLog,
                    "combo2_ph2_slam"
            );
        }
        MirrorBossLandingEffects.play(this.boss, config, this.landingPosition, BOSS_SLAM_RADIUS);
        this.spawnWarningRing(settings, config.postLandingWarningTicks, "post_landing");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 landed tick={} landing={} radius={} damage={}.",
                    this.boss.getUUID(), this.skillTick, this.landingPosition, BOSS_SLAM_RADIUS, BOSS_SLAM_DAMAGE);
        }
    }

    private void tickPostSlamCombo2(MirrorBossSkillConfig.Combo2 config,
                                    MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target) {
        int revision = this.runtimeRevision;
        if (!this.slamLanded) {
            return;
        }

        if (this.duelPrepareStartTick >= 0) {
            this.tickDuelFollowup(config, MirrorBossSkillConfig.combo1(), MirrorBossSkillConfig.combo5(),
                    settings, target);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
            if (!this.tickDelayedSlashDamages(settings, target)) return;
            return;
        }

        if (this.skillTick == this.shiftedTick(config, config.a1Tick)) {
            this.startApproachStep(settings, target, "a1");
            this.playCombo(this.boss, config.a1Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a1Combo;
        }
        if (this.skillTick == this.shiftedTick(config, config.a2Tick)) {
            this.startApproachStep(settings, target, "a2");
            this.playCombo(this.boss, config.a2Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a2Combo;
        }
        if (this.skillTick == this.shiftedTick(config, config.a3Tick)) {
            this.startApproachStep(settings, target, "a3");
            this.playCombo(this.boss, config.a3Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a3Combo;
        }
        if (this.skillTick == this.shiftedTick(config, config.a4Tick)) {
            this.startApproachStep(settings, target, "a4");
            this.playCombo(this.boss, config.a4Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a4Combo;
        }

        this.tickRapidSlashWarning(config, settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (this.skillTick == this.shiftedTick(config, config.rapidSlashTick)) {
            this.startRapidSlashDash(config, settings, target);
        }

        this.tickApproachStep(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickRapidSlashDash(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickSlashHitEvents(config, settings, MirrorBossSkillConfig.hitEvents(), target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (!this.tickDelayedSlashDamages(settings, target)) return;
        this.updatePreSheatheVulnerability(config, target);

        if (this.duelPrepareStartTick < 0
                && this.finalComboTick >= 0 && config.rapidSlashCombo.equals(this.finalCombo)
                && this.pendingSlashDamages.isEmpty()
                && this.rapidSlashDash.ticksRemaining() <= 0
                && this.shouldRetreatAfterSheathe(config, settings)) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 sheathe/finish detected skillTick={} finalComboTick={} finalCombo={}.",
                        this.boss.getUUID(), this.skillTick, this.finalComboTick, this.finalCombo);
            }
            this.finish(config, settings, target, "sheathe");
        }
    }

    private void tickRapidSlashWarning(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        if (this.rapidWarningSpawned || config.rapidSlashWarningTicks <= 0) {
            return;
        }
        int warningTick = Math.max(0, this.shiftedTick(config, config.rapidSlashTick) - config.rapidSlashWarningTicks);
        if (this.skillTick == warningTick) {
            this.rapidWarningSpawned = true;
            this.spawnRapidSlashWarningRing(settings, config.rapidSlashWarningTicks, "rapid_slash");
        }
    }

    private void startApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target, String label) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "step:" + label);
        MirrorBossApproachStep.StartResult step = this.approachStep.start(horizontalDelta, settings, label);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 approach step start label={} distance={} targetDistance={} ticks={} perTick={} direction={}.",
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
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 approach step tick label={} skillTick={} requested={} actual={} remaining={}.",
                    this.boss.getUUID(), this.approachStep.label(), this.skillTick, requestedDistance, actualDistance,
                    this.approachStep.ticksRemaining());
        }
    }

    private void startRapidSlashDash(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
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
        this.playCombo(this.boss, config.rapidSlashCombo);
        this.finalComboTick = this.skillTick;
        this.finalCombo = config.rapidSlashCombo;
        this.spawnDuelIllusion(settings, target);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 rapid_slash dash start skillTick={} direction={} distance={} ticks={} perTick={} yaw={}.",
                    this.boss.getUUID(), this.skillTick, dash.direction(), config.rapidSlashDashDistance,
                    dash.ticksRemaining(), dash.distancePerTick(), this.lockedYaw);
        }
    }

    private void tickRapidSlashDash(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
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
                "combo2_ph2_rapid_slash"
        );
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 rapid_slash dash tick skillTick={} before={} after={} perTick={} remaining={} damaged={}.",
                    this.boss.getUUID(), this.skillTick, before, this.boss.position(),
                    this.rapidSlashDash.distancePerTick(), this.rapidSlashDash.ticksRemaining(), damaged);
        }
        if (this.rapidSlashDash.ticksRemaining() <= 0 && this.duelPrepareStartTick < 0) {
            this.duelPrepareStartTick = this.skillTick + 1;
            this.duelChainStartTick = this.duelPrepareStartTick + DUEL_WARNING_TICKS;
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 duel prepare scheduled prepareStart={} chainStart={}.",
                        this.boss.getUUID(), this.duelPrepareStartTick, this.duelChainStartTick);
            }
        }
    }

    private void tickSlashHitEvents(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
                                    MirrorBossSkillConfig.HitEvents hitEvents, ServerPlayer target) {
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a1", this.shiftedTick(config, config.a1Tick), config.a1Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a2", this.shiftedTick(config, config.a2Tick), config.a2Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a3", this.shiftedTick(config, config.a3Tick), config.a3Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a4", this.shiftedTick(config, config.a4Tick), config.a4Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("rapid_slash", this.shiftedTick(config, config.rapidSlashTick), config.rapidSlashCombo), settings, hitEvents, target, false);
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
                this.pendingSlashDamages.add(new PendingSlashDamage(this.boss, hitEvent, damageTick, "rapid_slash".equals(comboEvent.label)));
            }
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 hit visual label={} skillTick={} combo={} tickOffset={} damageTick={} spawned={}.",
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
            MirrorBossEntity actor = pending.actor != null && pending.actor.isAlive() ? pending.actor : this.boss;
            SlashBladeCompat.applyMirrorSlashDamage(actor, target, pending.hitEvent, settings, settings.debugLog, pending.rearOrigin);
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
        }
        return this.isDamageRuntimeCurrent(revision, target);
    }

    private boolean isDamageRuntimeCurrent(int revision, ServerPlayer target) {
        return revision == this.runtimeRevision && this.active && this.boss.isAlive() && !this.boss.isRemoved()
                && target != null && target.isAlive() && !target.isRemoved() && target.level() == this.boss.level();
    }

    private void tickDuelFollowup(MirrorBossSkillConfig.Combo2 combo2,
                                  MirrorBossSkillConfig.Combo1 combo1,
                                  MirrorBossSkillConfig.Combo5 combo5,
                                  MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        if (this.duelFinishTick >= 0) {
            if (this.skillTick >= this.duelFinishTick) {
                this.finish(combo2, settings, target, "duel_b7_sheathe");
            }
            return;
        }

        if (!this.duelPrepareWarningsSpawned && this.skillTick == this.duelPrepareStartTick) {
            this.duelPrepareWarningsSpawned = true;
            MirrorBossWarningRing.spawn(this.boss, settings, DUEL_WARNING_TICKS,
                    "combo2_ph2", "duel_prepare_boss");
            if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                this.faceDuelActorToTarget(this.duelIllusion, target, settings, "duel_prepare_illusion");
                this.playCombo(this.duelIllusion, combo1.prepareCombo);
                MirrorBossWarningRing.spawn(this.duelIllusion, settings, DUEL_WARNING_TICKS,
                        "combo2_ph2", "duel_prepare_illusion");
            }
        }

        if (this.skillTick >= this.duelPrepareStartTick && this.skillTick < this.duelChainStartTick) {
            if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                this.faceDuelActorToTarget(this.duelIllusion, target, settings, "duel_prepare_track_illusion");
            }
        }

        if (this.skillTick == this.duelChainStartTick) {
            this.scheduleDuelComboB(combo1, combo5, settings);
        }

        this.tickDuelStarterCombos(combo1, settings, target);
        this.tickDuelComboB(combo5, settings, target);
        this.tickPendingB7SlashVisuals(settings);
        this.tickDuelApproachSteps(settings, target);
        this.tickDuelStarterHitEvents(combo1, settings, MirrorBossSkillConfig.hitEvents(), target);
        this.tickDuelComboBWarning(combo5, settings, target);
        this.updateDuelB7Vulnerability(combo2, target);

        if (this.duelComboB7Resolved && this.duelFinishFadeStartTick < 0
                && this.shouldFinishDuelAfterB7(combo5, settings)) {
            this.startDuelFinishFade(settings);
        }
    }

    private void scheduleDuelComboB(MirrorBossSkillConfig.Combo1 combo1,
                                    MirrorBossSkillConfig.Combo5 combo5,
                                    MirrorBossSkillConfig.Settings settings) {
        this.duelComboBWarningStartTick = this.duelChainStartTick + this.duelA3SecondDamageOffset(combo1, settings);
        this.duelComboBStartTick = this.duelComboBWarningStartTick + DUEL_COMBO_B_WARNING_TICKS;
        int lastIndex = Math.max(0, combo5.comboBComboIds.size() - 1);
        this.duelComboB7ComboTick = this.duelComboBStartTick + lastIndex * Math.max(1, combo5.comboBIntervalTicks);
        this.duelComboB7HitTick = this.duelComboB7ComboTick + DUEL_B7_HIT_DELAY_TICKS;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 duel chain scheduled chainStart={} comboBWarning={} comboBStart={} b7Combo={} b7Hit={}.",
                    this.boss.getUUID(), this.duelChainStartTick, this.duelComboBWarningStartTick,
                    this.duelComboBStartTick, this.duelComboB7ComboTick, this.duelComboB7HitTick);
        }
    }

    private void tickDuelComboBWarning(MirrorBossSkillConfig.Combo5 combo5,
                                       MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target) {
        if (this.duelComboBWarningStartTick < 0 || this.duelComboBStartTick < 0
                || this.skillTick < this.duelComboBWarningStartTick
                || this.skillTick >= this.duelComboBStartTick
                || this.duelFinishFadeStartTick >= 0) {
            return;
        }

        if (!this.duelComboBWarningSpawned && this.skillTick == this.duelComboBWarningStartTick) {
            this.duelComboBWarningSpawned = true;
            MirrorBossWarningRing.spawnRed(this.boss, settings, DUEL_COMBO_B_WARNING_TICKS,
                    "combo2_ph2", "duel_combo_b_prepare_boss");
            if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                MirrorBossWarningRing.spawnRed(this.duelIllusion, settings, DUEL_COMBO_B_WARNING_TICKS,
                        "combo2_ph2", "duel_combo_b_prepare_illusion");
            }
        }
    }

    private void tickDuelStarterCombos(MirrorBossSkillConfig.Combo1 combo1,
                                       MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target) {
        if (this.duelChainStartTick < 0 || this.skillTick < this.duelChainStartTick) {
            return;
        }
        for (MirrorBossSkillConfig.ComboEvent event : combo1.comboEvents) {
            if (!this.isDuelStarterEvent(event) || this.duelChainStartTick + event.tick != this.skillTick) {
                continue;
            }
            this.startDuelApproachSteps(settings, target, event.label, -1.0D);
            this.playCombo(this.boss, event.combo);
            if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                this.playCombo(this.duelIllusion, event.combo);
            }
        }
    }

    private void tickDuelStarterHitEvents(MirrorBossSkillConfig.Combo1 combo1,
                                          MirrorBossSkillConfig.Settings settings,
                                          MirrorBossSkillConfig.HitEvents hitEvents,
                                          ServerPlayer target) {
        if (this.duelChainStartTick < 0 || this.skillTick < this.duelChainStartTick) {
            return;
        }
        for (MirrorBossSkillConfig.ComboEvent comboEvent : combo1.comboEvents) {
            if (!this.isDuelStarterEvent(comboEvent)) {
                continue;
            }
            for (MirrorBossSkillConfig.SlashHitTemplate template : this.duelHitTemplatesFor(combo1, hitEvents, comboEvent)) {
                MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(new MirrorBossSkillConfig.ComboEvent(
                        comboEvent.label,
                        this.duelChainStartTick + comboEvent.tick,
                        comboEvent.combo
                ));
                if (hitEvent.tick != this.skillTick) {
                    continue;
                }
                this.applyDuelSlashVisualAndQueuedDamage(this.boss, hitEvent, settings, target,
                        "duel_starter_boss:" + hitEvent.label);
                if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                    this.applyDuelSlashVisualAndQueuedDamage(this.duelIllusion, hitEvent, settings, target,
                            "duel_starter_illusion:" + hitEvent.label);
                }
            }
        }
    }

    private void tickDuelComboB(MirrorBossSkillConfig.Combo5 combo5,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        if (this.duelComboBStartTick < 0 || this.skillTick < this.duelComboBStartTick
                || this.duelFinishFadeStartTick >= 0) {
            return;
        }

        int lastIndex = Math.max(0, combo5.comboBComboIds.size() - 1);
        int warningTick = this.duelComboB7HitTick - DUEL_B7_WARNING_TICKS;
        if (!this.duelComboB7WarningSpawned && this.skillTick == warningTick) {
            this.duelComboB7WarningSpawned = true;
            MirrorBossWarningRing.spawn(this.boss, settings, DUEL_B7_WARNING_TICKS,
                    "combo2_ph2", "duel_combo_b7_boss");
            if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                MirrorBossWarningRing.spawn(this.duelIllusion, settings, DUEL_B7_WARNING_TICKS,
                        "combo2_ph2", "duel_combo_b7_illusion");
            }
        }

        for (int index = 0; index < combo5.comboBComboIds.size(); index++) {
            int comboTick = this.duelComboBTick(combo5, index, lastIndex);
            int hitDelay = index == lastIndex ? DUEL_B7_HIT_DELAY_TICKS : combo5.comboBHitDelayTicks;
            if (this.skillTick == comboTick) {
                if (index == lastIndex) {
                    this.faceDuelActorsToTarget(target, settings, "combo_b7");
                    this.advanceDuelComboBStep(this.boss, target, true);
                    if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                        this.advanceDuelComboBStep(this.duelIllusion, target, false);
                    }
                } else {
                    this.faceDuelActorsToTarget(target, settings, "combo_b_" + (index + 1));
                    this.advanceDuelComboBStep(this.boss, target, true);
                    if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                        this.advanceDuelComboBStep(this.duelIllusion, target, false);
                    }
                }

                String comboId = combo5.comboBComboIds.get(index);
                this.playCombo(this.boss, comboId, index == lastIndex);
                if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                    this.playCombo(this.duelIllusion, comboId, index == lastIndex);
                }
                if (index != lastIndex) {
                    SlashBladeCompat.spawnMirrorComboBSlashBurst(this.boss, index,
                            combo5.comboBSlashSize, settings.debugLog);
                    if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                        SlashBladeCompat.spawnMirrorComboBSlashBurst(this.duelIllusion, index,
                                combo5.comboBSlashSize, settings.debugLog);
                    }
                }
            }

            if (this.skillTick == comboTick + hitDelay) {
                if (index == lastIndex) {
                    this.resolveDuelComboBFinal(combo5, settings, target);
                } else {
                    this.applyDuelComboBHit(this.boss, combo5, settings, target, index);
                    if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
                        this.applyDuelComboBHit(this.duelIllusion, combo5, settings, target, index);
                    }
                }
            }
        }
        this.tickDuelComboB7FlurryVisuals(combo5, settings, target);
    }

    private int duelComboBTick(MirrorBossSkillConfig.Combo5 combo5, int index, int lastIndex) {
        if (index == lastIndex) {
            return this.duelComboB7ComboTick;
        }
        return this.duelComboBStartTick + index * Math.max(1, combo5.comboBIntervalTicks);
    }

    private void applyDuelSlashVisualAndQueuedDamage(MirrorBossEntity actor,
                                                     MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                                     MirrorBossSkillConfig.Settings settings,
                                                     ServerPlayer target,
                                                     String reason) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        this.faceDuelActorToTarget(actor, target, settings, reason);
        SlashBladeCompat.spawnMirrorSlashVisuals(actor, hitEvent, settings, settings.debugLog);
        if (hitEvent.damage > 0.0D) {
            this.pendingSlashDamages.add(new PendingSlashDamage(actor, hitEvent,
                    this.skillTick + settings.damageDelayTicks));
        }
    }

    private void applyDuelComboBHit(MirrorBossEntity actor,
                                    MirrorBossSkillConfig.Combo5 combo5,
                                    MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target,
                                    int index) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        this.faceDuelActorToTarget(actor, target, settings, "combo_b_hit_" + (index + 1));
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo2_ph2_combo_b_" + (index + 1),
                this.skillTick,
                FLURRY_ROLLS[index % FLURRY_ROLLS.length],
                DUEL_COMBO_B_DAMAGE,
                false,
                false
        );
        hitEvent.slashSize = combo5.comboBSlashSize;
        hitEvent.hitRange = DUEL_COMBO_B_HIT_RANGE;
        hitEvent.hitAngleDegrees = combo5.comboBHitAngleDegrees;
        hitEvent.hitHeightTolerance = combo5.comboBHitHeightTolerance;
        hitEvent.knockbackHorizontal = 0.0D;
        hitEvent.knockbackVertical = 0.0D;
        SlashBladeCompat.applyMirrorSlashDamage(actor, target, hitEvent, settings, settings.debugLog, true);
    }

    private void tickDuelComboB7FlurryVisuals(MirrorBossSkillConfig.Combo5 combo5,
                                              MirrorBossSkillConfig.Settings settings,
                                              ServerPlayer target) {
        if (this.duelComboB7ComboTick < 0 || this.duelComboB7HitTick < 0
                || this.skillTick < this.duelComboB7ComboTick
                || this.skillTick >= this.duelComboB7HitTick
                || this.duelComboB7Resolved
                || this.skillTick == this.lastDuelComboB7FlurrySlashTick) {
            return;
        }
        int elapsed = this.skillTick - this.duelComboB7ComboTick;
        if (elapsed % DUEL_B7_FLURRY_SLASH_INTERVAL_TICKS != 0) {
            return;
        }
        this.lastDuelComboB7FlurrySlashTick = this.skillTick;
        int slashIndex = elapsed / DUEL_B7_FLURRY_SLASH_INTERVAL_TICKS;
        this.faceDuelActorsToTarget(target, settings, "combo_b7_flurry_" + slashIndex);
        SlashBladeCompat.spawnMirrorComboBRushSlash(this.boss, slashIndex, combo5.comboBSlashSize, settings.debugLog);
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            SlashBladeCompat.spawnMirrorComboBRushSlash(this.duelIllusion, slashIndex,
                    combo5.comboBSlashSize, settings.debugLog);
        }
    }

    private void resolveDuelComboBFinal(MirrorBossSkillConfig.Combo5 combo5,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (this.duelComboB7Resolved) {
            return;
        }
        this.duelComboB7Resolved = true;
        this.faceDuelActorsToTarget(target, settings, "combo_b7_hit");
        this.applyDuelB7Hit(this.boss, combo5, settings, target, "boss");
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.applyDuelB7Hit(this.duelIllusion, combo5, settings, target, "illusion");
        }
    }

    private void applyDuelB7Hit(MirrorBossEntity actor,
                                MirrorBossSkillConfig.Combo5 combo5,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target,
                                String labelSuffix) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Vec3 origin = actor.position();
        Vec3 direction = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = MirrorBossMovementHelper.horizontalFacingDirection(actor);
        }
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        direction = direction.normalize();
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(direction);
        if (yaw != null) {
            actor.faceMirrorYaw(yaw, "combo2_ph2:combo_b7_" + labelSuffix);
        }
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo2_ph2_combo_b7_" + labelSuffix,
                this.skillTick,
                5.0F,
                0.0D,
                true,
                false
        );
        hitEvent.slashSize = Math.max(1.0D, combo5.finalHitSlashSize);
        hitEvent.hitRange = DUEL_COMBO_B_HIT_RANGE;
        hitEvent.hitAngleDegrees = combo5.comboBHitAngleDegrees;
        hitEvent.hitHeightTolerance = combo5.comboBHitHeightTolerance;
        hitEvent.knockbackHorizontal = 0.0D;
        hitEvent.knockbackVertical = 0.0D;
        this.pendingB7SlashVisuals.add(new PendingB7SlashVisual(actor, hitEvent,
                this.skillTick + DUEL_B7_FINAL_SLASH_VISUAL_DELAY_TICKS));

        Vec3 rawDestination = target.position().add(direction.scale(DUEL_COMBO_B7_DASH_THROUGH_DISTANCE));
        Vec3 destination = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss, rawDestination.x, target.getY() + 4.0D, rawDestination.z);
        double length = Math.max(DUEL_COMBO_B7_DASH_THROUGH_DISTANCE,
                new Vec3(destination.x - origin.x, 0.0D, destination.z - origin.z).length());
        if (this.isTargetInDuelRectangle(target, origin, direction, length,
                DUEL_COMBO_B7_RECTANGLE_WIDTH, DUEL_COMBO_B7_RECTANGLE_HEIGHT, actor)) {
            SlashBladeCompat.applyMirrorDirectDamage(
                    actor,
                    target,
                    DUEL_COMBO_B7_DAMAGE,
                    0.0D,
                    0.0D,
                    settings,
                    settings.debugLog,
                    "combo2_ph2_combo_b7_" + labelSuffix
            );
        }
        if (actor == this.boss && DUEL_COMBO_B7_AFTERIMAGE_COUNT > 0) {
            MirrorBossAfterimages.spawnTrail(actor, origin, destination, settings, DUEL_COMBO_B7_AFTERIMAGE_COUNT);
        }
        this.moveEntityTo(actor, destination, destination.add(direction), "combo_b7_" + labelSuffix + "_teleport", false);
        if (actor == this.boss) {
            this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        } else if (actor == this.duelIllusion) {
            this.syncDuelIllusionFor(DUEL_ILLUSION_SYNC_TICKS);
        }
    }

    private void tickPendingB7SlashVisuals(MirrorBossSkillConfig.Settings settings) {
        Iterator<PendingB7SlashVisual> iterator = this.pendingB7SlashVisuals.iterator();
        while (iterator.hasNext()) {
            PendingB7SlashVisual pending = iterator.next();
            if (pending.visualTick > this.skillTick) {
                continue;
            }
            if (pending.actor != null && pending.actor.isAlive()) {
                SlashBladeCompat.spawnMirrorSlashVisuals(pending.actor, pending.hitEvent,
                        settings, settings.debugLog);
            }
            iterator.remove();
        }
    }

    private boolean isTargetInDuelRectangle(ServerPlayer target,
                                            Vec3 origin,
                                            Vec3 direction,
                                            double length,
                                            double width,
                                            double heightTolerance,
                                            MirrorBossEntity actor) {
        Vec3 toTarget = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        double projection = toTarget.dot(direction);
        if (projection < -0.25D || projection > length + 0.25D) {
            return false;
        }
        Vec3 closest = direction.scale(projection);
        double perpendicular = toTarget.subtract(closest).length();
        double vertical = Math.abs((target.getY() + target.getBbHeight() * 0.5D)
                - (origin.y + actor.getBbHeight() * 0.5D));
        return perpendicular <= width * 0.5D && vertical <= heightTolerance;
    }

    private void startDuelApproachSteps(MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target,
                                        String label,
                                        double maxStepDistance) {
        this.startDuelApproachStep(this.boss, this.approachStep, settings, target, label, maxStepDistance);
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.startDuelApproachStep(this.duelIllusion, this.duelIllusionApproachStep,
                    settings, target, label, maxStepDistance);
        }
    }

    private void startDuelApproachStep(MirrorBossEntity actor,
                                       MirrorBossApproachStep step,
                                       MirrorBossSkillConfig.Settings settings,
                                       ServerPlayer target,
                                       String label,
                                       double maxStepDistance) {
        Vec3 horizontalDelta = new Vec3(target.getX() - actor.getX(), 0.0D, target.getZ() - actor.getZ());
        this.faceDuelActorToTarget(actor, target, settings, "step:" + label);
        MirrorBossApproachStep.StartResult result = step.start(horizontalDelta, settings, label, maxStepDistance);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 duel approach start actor={} label={} distance={} maxOverride={} ticks={} perTick={}.",
                    this.boss.getUUID(), actor.getUUID(), label, result.currentDistance(), maxStepDistance,
                    result.ticksRemaining(), result.distancePerTick());
        }
    }

    private void tickDuelApproachSteps(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.approachStep.canTick()) {
            this.faceDuelActorToTarget(this.boss, target, settings, "step_track:" + this.approachStep.label());
            double actual = this.approachStep.tick(this.boss);
            if (actual > 0.0D) {
                this.syncBossFor(1);
            }
        }
        if (this.duelIllusion != null && this.duelIllusion.isAlive() && this.duelIllusionApproachStep.canTick()) {
            this.faceDuelActorToTarget(this.duelIllusion, target, settings,
                    "illusion_step_track:" + this.duelIllusionApproachStep.label());
            double actual = this.duelIllusionApproachStep.tick(this.duelIllusion);
            if (actual > 0.0D) {
                this.syncDuelIllusionFor(1);
            }
        }
    }

    private void advanceDuelComboBStep(MirrorBossEntity actor, ServerPlayer target, boolean bossActor) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Vec3 horizontal = new Vec3(target.getX() - actor.getX(), 0.0D, target.getZ() - actor.getZ());
        double distance = horizontal.length();
        if (distance <= 1.0E-4D) {
            return;
        }
        double stepDistance = distance > DUEL_COMBO_B_STEP_SPLIT_DISTANCE
                ? DUEL_COMBO_B_FAR_STEP_DISTANCE
                : distance * DUEL_COMBO_B_CLOSE_STEP_RATIO;
        stepDistance = Math.min(stepDistance, distance);
        MirrorBossMovementHelper.stepAlongDirection(actor, horizontal.normalize(), stepDistance);
        actor.setDeltaMovement(Vec3.ZERO);
        actor.fallDistance = 0.0F;
        actor.hasImpulse = true;
        if (bossActor) {
            this.syncBossFor(1);
        } else {
            this.syncDuelIllusionFor(1);
        }
    }

    private void updateDuelB7Vulnerability(MirrorBossSkillConfig.Combo2 combo2, ServerPlayer target) {
        int sheatheTick = this.duelComboB7ComboTick + DUEL_B7_NATURAL_SHEATHE_TICKS;
        boolean vulnerable = this.duelComboB7Resolved
                && this.duelFinishFadeStartTick < 0
                && this.skillTick >= this.duelComboB7HitTick + DUEL_B7_VULNERABLE_DELAY_TICKS
                && this.skillTick < sheatheTick;
        this.boss.setMirrorPreSheatheVulnerable(target, combo2.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo2Count, vulnerable, "combo2_ph2_duel_b7");
    }

    private boolean shouldFinishDuelAfterB7(MirrorBossSkillConfig.Combo5 combo5,
                                            MirrorBossSkillConfig.Settings settings) {
        if (this.duelComboB7ComboTick < 0 || this.duelComboB7HitTick < 0) {
            return false;
        }
        int elapsed = this.skillTick - this.duelComboB7ComboTick;
        if (elapsed <= DUEL_B7_HIT_DELAY_TICKS) {
            return false;
        }
        if (elapsed < DUEL_B7_NATURAL_SHEATHE_TICKS) {
            return false;
        }

        ResourceLocation currentCombo = SlashBladeCompat.getMirrorCombo(this.boss);
        String comboB7 = combo5.comboBComboIds.isEmpty()
                ? "slashblade:combo_b7"
                : combo5.comboBComboIds.get(combo5.comboBComboIds.size() - 1);
        if (currentCombo != null && !comboB7.equals(currentCombo.toString())) {
            return true;
        }
        return elapsed >= DUEL_B7_NATURAL_SHEATHE_TICKS;
    }

    private void startDuelFinishFade(MirrorBossSkillConfig.Settings settings) {
        this.duelFinishFadeStartTick = this.skillTick;
        this.duelFinishTick = this.skillTick + SHADOW_FADE_TICKS;
        this.boss.clearMirrorPreSheatheVulnerable("combo2_ph2_duel_finish_fade");
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.duelIllusion.startCombo2Phase2FadeOut(SHADOW_FADE_TICKS);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 duel finish fade started tick={} finishTick={}.",
                    this.boss.getUUID(), this.duelFinishFadeStartTick, this.duelFinishTick);
        }
    }

    private void faceDuelActorsToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        this.faceDuelActorToTarget(this.boss, target, settings, reason + ":boss");
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.faceDuelActorToTarget(this.duelIllusion, target, settings, reason + ":illusion");
        }
    }

    private void faceDuelActorToTarget(MirrorBossEntity actor,
                                       ServerPlayer target,
                                       MirrorBossSkillConfig.Settings settings,
                                       String reason) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Vec3 horizontalDelta = new Vec3(target.getX() - actor.getX(), 0.0D, target.getZ() - actor.getZ());
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDelta);
        if (yaw == null) {
            return;
        }
        actor.faceMirrorYaw(yaw, "combo2_ph2:" + reason);
        if (actor == this.boss) {
            this.lockedYaw = yaw;
            this.hasLockedYaw = true;
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 duel face actor={} reason={} yaw={}.",
                    this.boss.getUUID(), actor.getUUID(), reason, yaw);
        }
    }

    private List<MirrorBossSkillConfig.SlashHitTemplate> duelHitTemplatesFor(MirrorBossSkillConfig.Combo1 combo1,
                                                                             MirrorBossSkillConfig.HitEvents hitEvents,
                                                                             MirrorBossSkillConfig.ComboEvent comboEvent) {
        List<MirrorBossSkillConfig.SlashHitTemplate> overrideByLabel = combo1.hitEventOverrides.get(comboEvent.label);
        if (overrideByLabel != null) {
            return overrideByLabel;
        }
        List<MirrorBossSkillConfig.SlashHitTemplate> overrideByCombo = combo1.hitEventOverrides.get(comboEvent.combo);
        if (overrideByCombo != null) {
            return overrideByCombo;
        }
        List<MirrorBossSkillConfig.SlashHitTemplate> template = hitEvents.templates.get(comboEvent.combo);
        return template == null ? List.of() : template;
    }

    private boolean isDuelStarterEvent(MirrorBossSkillConfig.ComboEvent event) {
        return "a1".equalsIgnoreCase(event.label)
                || "a2".equalsIgnoreCase(event.label)
                || "a3".equalsIgnoreCase(event.label);
    }

    private int duelA3SecondDamageOffset(MirrorBossSkillConfig.Combo1 combo1,
                                         MirrorBossSkillConfig.Settings settings) {
        int a3Tick = 16;
        int latestHitOffset = 6;
        for (MirrorBossSkillConfig.ComboEvent event : combo1.comboEvents) {
            if (!"a3".equalsIgnoreCase(event.label)) {
                continue;
            }
            a3Tick = event.tick;
            for (MirrorBossSkillConfig.SlashHitTemplate template : this.duelHitTemplatesFor(combo1,
                    MirrorBossSkillConfig.hitEvents(), event)) {
                if (template.damage > 0.0D) {
                    latestHitOffset = Math.max(latestHitOffset, template.tickOffset);
                }
            }
            break;
        }
        return a3Tick + latestHitOffset + settings.damageDelayTicks + 1;
    }

    private boolean shouldRetreatAfterSheathe(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        int elapsedFromFinalCombo = this.skillTick - this.finalComboTick;
        if (elapsedFromFinalCombo < 1) {
            return false;
        }

        return elapsedFromFinalCombo >= config.sheatheFallbackTicks;
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo2 config, ServerPlayer target) {
        if (this.finalComboTick < 0 || !config.rapidSlashCombo.equals(this.finalCombo)) {
            this.boss.clearMirrorPreSheatheVulnerable("combo2_ph2:not_final_combo");
            return;
        }
        int vulnerableTicks = config.preSheatheVulnerableTicks;
        int sheatheTick = this.finalComboTick + config.sheatheFallbackTicks;
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= sheatheTick - vulnerableTicks
                && this.skillTick < sheatheTick;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo2Count, vulnerable, "combo2_ph2");
    }

    private void spawnOrbitShadows(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 spawn = this.orbitAnchorPosition;
        for (int index = 0; index < SHADOW_COUNT; index++) {
            MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
            if (shadow == null) {
                continue;
            }
            shadow.moveTo(spawn.x, spawn.y, spawn.z, this.boss.getYRot(), 0.0F);
            shadow.configureCombo2Phase2VisualShadow(this.boss, target, SHADOW_LIFETIME_TICKS, (float) SHADOW_ALPHA);
            if (!level.addFreshEntity(shadow)) {
                continue;
            }
            shadow.syncMirrorAppearanceFrom(target);
            shadow.faceMirrorYaw(this.boss.getYRot(), "combo2_ph2_spawn");
            shadow.setPhase2VisualForwardInput(0.0F);
            this.syncEntityPositionAndMotion(shadow, Vec3.ZERO);
            this.shadows.add(shadow);
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 spawned orbit shadow {} index={} at {}.",
                        this.boss.getUUID(), shadow.getUUID(), index, spawn);
            }
        }
    }

    private void spawnDuelIllusion(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            return;
        }
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
        if (shadow == null) {
            return;
        }
        shadow.moveTo(this.boss.getX(), this.boss.getY(), this.boss.getZ(), this.boss.getYRot(), 0.0F);
        shadow.configureCombo2Phase2VisualShadow(this.boss, target, SHADOW_LIFETIME_TICKS, (float) SHADOW_ALPHA);
        if (!level.addFreshEntity(shadow)) {
            return;
        }
        shadow.syncMirrorAppearanceFrom(target);
        shadow.faceMirrorYaw(this.boss.getYRot(), "combo2_ph2_duel_spawn");
        shadow.setPhase2VisualForwardInput(0.0F);
        this.duelIllusion = shadow;
        this.syncDuelIllusionFor(DUEL_ILLUSION_SYNC_TICKS);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 spawned duel illusion {} at {}.",
                    this.boss.getUUID(), shadow.getUUID(), shadow.position());
        }
    }

    private void tickOrbitShadows(ServerPlayer target) {
        this.updateOrbitAnchor(target);
        if (this.skillTick == ORBIT_ANCHOR_SETTLE_TICKS) {
            StarFantasyVfx.groundWarningCircleTrackingGroundThenFreeze(target,
                    Math.max(1, ORBIT_COLLAPSE_TICK - ORBIT_ANCHOR_SETTLE_TICKS),
                    Math.max(1, ORBIT_SHADOW_COMBO_C_TICK - ORBIT_ANCHOR_SETTLE_TICKS),
                    ORBIT_COLLAPSE_RADIUS, false);
        }
        if (this.shadows.isEmpty()) {
            return;
        }
        int orbitElapsed = this.skillTick - ORBIT_ANCHOR_SETTLE_TICKS;
        double progress = orbitElapsed < 0
                ? 0.0D
                : Mth.clamp((orbitElapsed + 1.0D) / Math.max(1.0D, ORBIT_MOVEMENT_TICKS), 0.0D, 1.0D);
        double radius = ORBIT_FINAL_RADIUS * progress;
        double turn = Math.PI * progress * this.orbitSign;
        for (int index = 0; index < this.shadows.size(); index++) {
            MirrorBossFutureShadowEntity shadow = this.shadows.get(index);
            if (shadow == null || !shadow.isAlive()) {
                continue;
            }
            double baseAngle = Math.PI * 2.0D * index / Math.max(1, SHADOW_COUNT);
            double angle = baseAngle + turn;
            Vec3 radial = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
            Vec3 targetPosition = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                    this.boss,
                    this.orbitAnchorPosition.x + radial.x * radius,
                    this.orbitAnchorPosition.y + 4.0D,
                    this.orbitAnchorPosition.z + radial.z * radius
            );
            Vec3 tangent = new Vec3(-radial.z * this.orbitSign, 0.0D, radial.x * this.orbitSign);
            shadow.setPhase2VisualForwardInput(1.0F);
            this.moveEntityTo(shadow, targetPosition, targetPosition.add(tangent), "orbit_" + index, true);
        }
    }

    private void updateOrbitAnchor(ServerPlayer target) {
        Vec3 targetAnchor = MirrorBossMovementHelper.groundedTargetPosition(this.boss, target);
        if (this.skillTick < ORBIT_ANCHOR_SETTLE_TICKS) {
            int remainingTicks = Math.max(1, ORBIT_ANCHOR_SETTLE_TICKS - this.skillTick);
            Vec3 delta = targetAnchor.subtract(this.orbitAnchorPosition);
            this.orbitAnchorPosition = this.orbitAnchorPosition.add(delta.scale(1.0D / remainingTicks));
            return;
        }
        this.orbitAnchorPosition = targetAnchor;
    }

    private void startShadowComboC(MirrorBossSkillConfig.Combo2 config,
                                   MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.shadowComboStarted) {
            return;
        }
        this.shadowComboStarted = true;
        this.updateOrbitAnchor(target);
        this.freezeOrbitLandingPosition(config);
        this.shadowDashOrigins.clear();
        this.shadowDashDirections.clear();
        for (MirrorBossFutureShadowEntity shadow : this.shadows) {
            if (shadow == null || !shadow.isAlive()) {
                this.shadowDashOrigins.add(Vec3.ZERO);
                this.shadowDashDirections.add(Vec3.ZERO);
                continue;
            }
            Vec3 origin = shadow.position();
            Vec3 horizontal = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
            if (horizontal.lengthSqr() < 1.0E-4D) {
                horizontal = MirrorBossMovementHelper.horizontalFacingDirection(shadow);
            }
            if (horizontal.lengthSqr() < 1.0E-4D) {
                horizontal = new Vec3(0.0D, 0.0D, 1.0D);
            }
            Vec3 direction = horizontal.normalize();
            this.shadowDashOrigins.add(origin);
            this.shadowDashDirections.add(direction);
            shadow.setPhase2VisualForwardInput(0.0F);
            shadow.faceMirrorTarget(target);
            this.playCombo(shadow, SHADOW_COMBO_C);
            this.syncEntityPositionAndMotion(shadow, Vec3.ZERO);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 shadow combo_c started count={}.",
                    this.boss.getUUID(), this.shadows.size());
        }
    }

    private void tickShadowComboC(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!this.shadowComboStarted) {
            return;
        }
        int elapsed = this.skillTick - ORBIT_SHADOW_COMBO_C_TICK;
        if (!this.shadowSlashResolved && elapsed >= SHADOW_COMBO_C_SLASH_DELAY_TICKS) {
            this.shadowSlashResolved = true;
            this.resolveShadowComboCSlashes(settings, target);
        }
        if (!this.shadowsFading && elapsed >= SHADOW_COMBO_C_FADE_START_TICKS) {
            this.shadowsFading = true;
            for (MirrorBossFutureShadowEntity shadow : this.shadows) {
                if (shadow != null && shadow.isAlive()) {
                    shadow.setPhase2VisualForwardInput(0.0F);
                    shadow.startCombo2Phase2FadeOut(SHADOW_FADE_TICKS);
                }
            }
        }
    }

    private void resolveShadowComboCSlashes(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        for (int index = 0; index < this.shadows.size(); index++) {
            MirrorBossFutureShadowEntity shadow = this.shadows.get(index);
            if (shadow == null || !shadow.isAlive()) {
                continue;
            }
            Vec3 origin = index < this.shadowDashOrigins.size() ? this.shadowDashOrigins.get(index) : shadow.position();
            Vec3 direction = index < this.shadowDashDirections.size() ? this.shadowDashDirections.get(index) : Vec3.ZERO;
            if (direction.lengthSqr() < 1.0E-4D) {
                direction = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
            }
            if (direction.lengthSqr() < 1.0E-4D) {
                direction = MirrorBossMovementHelper.horizontalFacingDirection(shadow);
            }
            if (direction.lengthSqr() < 1.0E-4D) {
                direction = new Vec3(0.0D, 0.0D, 1.0D);
            }
            direction = direction.normalize();
            Float yaw = MirrorBossEntity.yawFromHorizontalDirection(direction);
            if (yaw != null) {
                shadow.faceMirrorYaw(yaw, "combo2_ph2:shadow_combo_c_slash");
            }
            this.spawnSlashVisual(shadow, settings, "combo2_ph2_shadow_combo_c_" + index, -35.0F, SHADOW_SLASH_SIZE);
            Vec3 dashCenter = this.landingPosition == Vec3.ZERO ? target.position() : this.landingPosition;
            Vec3 rawDestination = dashCenter.add(direction.scale(SHADOW_DASH_THROUGH_DISTANCE));
            Vec3 destination = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                    this.boss, rawDestination.x, dashCenter.y + 4.0D, rawDestination.z);
            this.moveEntityTo(shadow, destination, destination.add(direction), "shadow_combo_c_dash_" + index, false);
        }
    }

    private void freezeOrbitLandingPosition(MirrorBossSkillConfig.Combo2 config) {
        Vec3 anchor = this.orbitAnchorPosition == Vec3.ZERO ? this.landingPosition : this.orbitAnchorPosition;
        this.landingPosition = MirrorBossMovementHelper.groundedPositionAt(
                this.boss, anchor.x, anchor.y + 4.0D, anchor.z);
        this.airPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.landingPosition, config.airHeight);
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
        hitEvent.hitRange = SHADOW_HIT_RANGE;
        hitEvent.hitAngleDegrees = 180.0D;
        hitEvent.hitHeightTolerance = CIRCLE_HIT_HEIGHT_TOLERANCE;
        SlashBladeCompat.spawnMirrorSlashVisuals(actor, hitEvent, settings, settings.debugLog);
    }

    private void moveBossForScriptedPosition(Vec3 position) {
        this.boss.teleportTo(position.x, position.y, position.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
    }

    private void moveEntityTo(MirrorBossEntity entity, Vec3 position, Vec3 lookAtPosition, String reason,
                              boolean walkingVisual) {
        if (entity == null || !entity.isAlive()) {
            return;
        }
        Vec3 before = entity.position();
        Vec3 delta = position.subtract(before);
        if (walkingVisual) {
            entity.move(MoverType.SELF, delta);
            entity.setDeltaMovement(Vec3.ZERO);
        } else {
            entity.teleportTo(position.x, position.y, position.z);
            entity.setDeltaMovement(Vec3.ZERO);
        }
        entity.fallDistance = 0.0F;
        entity.hasImpulse = true;
        Vec3 horizontal = new Vec3(lookAtPosition.x - position.x, 0.0D, lookAtPosition.z - position.z);
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontal);
        if (yaw != null) {
            entity.faceMirrorYaw(yaw, "combo2_ph2:" + reason);
        }
        this.syncEntityPositionAndMotion(entity, Vec3.ZERO);
    }

    private void tickPositionSync() {
        if (this.bossSyncTicks > 0) {
            this.syncEntityPositionAndMotion(this.boss, Vec3.ZERO);
            this.bossSyncTicks--;
        }
        if (this.duelIllusionSyncTicks > 0 && this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.syncEntityPositionAndMotion(this.duelIllusion, Vec3.ZERO);
            this.duelIllusionSyncTicks--;
        }
    }

    private void syncBossFor(int ticks) {
        this.bossSyncTicks = Math.max(this.bossSyncTicks, ticks);
        this.syncEntityPositionAndMotion(this.boss, Vec3.ZERO);
    }

    private void syncDuelIllusionFor(int ticks) {
        this.duelIllusionSyncTicks = Math.max(this.duelIllusionSyncTicks, ticks);
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.syncEntityPositionAndMotion(this.duelIllusion, Vec3.ZERO);
        }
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
        this.boss.faceMirrorYaw(yaw, "combo2_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2_ph2 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo2_ph2:locked");
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks, "combo2_ph2", reason);
    }

    private void spawnRapidSlashWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnRed(this.boss, settings, lifetimeTicks, "combo2_ph2", reason);
    }

    private void playCombo(MirrorBossEntity entity, String comboId) {
        this.playCombo(entity, comboId, false);
    }

    private void playCombo(MirrorBossEntity entity, String comboId, boolean clearAnimationLayer) {
        ResourceLocation combo = this.parseComboId(comboId);
        if (combo != null && entity != null && entity.isAlive()) {
            SlashBladeCompat.playMirrorComboAnimation(entity, combo, clearAnimationLayer);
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

    private int shiftedTick(MirrorBossSkillConfig.Combo2 config, int originalTick) {
        return originalTick + this.postSlamTickShift(config);
    }

    private int postSlamTickShift(MirrorBossSkillConfig.Combo2 config) {
        return ORBIT_COLLAPSE_TICK + SLAM_PREPARE_TICKS - Math.max(0, config.prepareTicks);
    }

    private boolean isProtectedPlayer(ServerPlayer player) {
        return player.isCreative() || player.isSpectator();
    }

    private void discardShadows() {
        for (MirrorBossFutureShadowEntity shadow : this.shadows) {
            if (shadow != null && shadow.isAlive()) {
                shadow.discard();
            }
        }
        this.shadows.clear();
        if (this.duelIllusion != null && this.duelIllusion.isAlive()) {
            this.duelIllusion.discard();
        }
        this.duelIllusion = null;
    }

    private void finish(MirrorBossSkillConfig.Combo2 config,
                        MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target,
                        String reason) {
        this.discardShadows();
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.clearMirrorPreSheatheVulnerable("combo2_ph2:" + reason);
        this.boss.clearMirrorPreSheatheVulnerable("combo2_ph2_duel_finish:" + reason);
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo2_ph2 reason={}.",
                    this.boss.getUUID(), reason);
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo2Count);
    }

    private record PendingSlashDamage(MirrorBossEntity actor,
                                      MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                      int damageTick, boolean rearOrigin) {
        private PendingSlashDamage(MirrorBossEntity actor, MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                   int damageTick) {
            this(actor, hitEvent, damageTick, false);
        }
    }

    private record PendingB7SlashVisual(MirrorBossEntity actor,
                                        MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                        int visualTick) {
    }
}
