package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo2Skill {
    private static final String NO_GRAVITY_REASON = "combo2";
    private static final int RAPID_SLASH_CROSS_FIRST_TICK = 2;
    private static final int RAPID_SLASH_CROSS_SECOND_TICK = 4;
    private static final double RAPID_SLASH_CROSS_ANCHOR_DISTANCE = 1.0D;
    private static final int RAPID_SLASH_CROSS_MIN_PHASE = 2;

    private final MirrorBossEntity boss;
    private boolean active;
    private int runtimeRevision;
    private int skillTick;
    private Vec3 landingPosition = Vec3.ZERO;
    private Vec3 bossLandingPosition = Vec3.ZERO;
    private Vec3 airPosition = Vec3.ZERO;
    private Vec3 fallStartPosition = Vec3.ZERO;
    private boolean falling;
    private boolean landed;
    private final MirrorBossApproachStep approachStep = new MirrorBossApproachStep();
    private final MirrorBossRapidSlashDash rapidSlashDash = new MirrorBossRapidSlashDash();
    private boolean hasLockedYaw;
    private float lockedYaw;
    private int finalComboTick = -1;
    private String finalCombo = "";
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();

    public MirrorBossCombo2Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        this.active = false;
        this.skillTick = 0;
        this.landingPosition = Vec3.ZERO;
        this.bossLandingPosition = Vec3.ZERO;
        this.airPosition = Vec3.ZERO;
        this.fallStartPosition = Vec3.ZERO;
        this.falling = false;
        this.landed = false;
        this.approachStep.reset();
        this.rapidSlashDash.reset();
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.finalComboTick = -1;
        this.finalCombo = "";
        this.pendingSlashDamages.clear();
        this.boss.setInvisible(false);
    }

    public boolean start(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings, String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 start rejected reason={} targetPresent={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.landingPosition = MirrorBossMovementHelper.randomAroundTargetGroundedDestination(this.boss, target, config.spawnDistance);
        this.airPosition = MirrorBossAerialSmash.airPositionAbove(this.boss, this.landingPosition, config.airHeight);
        Vec3 takeoffStartPosition = this.boss.position();

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.getNavigation().stop();
        this.lockFacingToTarget(target, settings, "air_prepare");
        MirrorBossAfterimages.spawnTrail(this.boss, takeoffStartPosition, this.airPosition,
                settings, MirrorBossSkillConfig.afterimage().combo2Count);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, takeoffStartPosition);
        this.moveBossForScriptedPosition(this.airPosition);
        this.playPrepareCombo(config, settings, target);
        this.spawnWarningRing(settings, config.prepareTicks, "air_prepare");
        MirrorBossAerialSmash.spawnTelegraph(this.boss, this.landingPosition, config.prepareTicks,
                config.groundTelegraphColor, this.landingRadius(config));

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo2 by {} target={} landing={} air={} takeoffStart={} prepareCombo={} prepareTicks={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), this.landingPosition, this.airPosition,
                    takeoffStartPosition, config.prepareCombo, config.prepareTicks);
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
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
        if (!this.landed) {
            this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        }
        this.applyLockedYaw();

        if (this.skillTick == this.aerialCleaveTick(config)) {
            this.startFalling(config, settings, target);
        }

        if (this.skillTick == this.landingTick(config)) {
            this.landAndSmash(config, settings, target);
        }
        this.tickLandingHoldSync(config, settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (this.skillTick == config.a1Tick) {
            this.startApproachStep(settings, target, "a1");
            this.playCombo(config.a1Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a1Combo;
        }
        if (this.skillTick == config.a2Tick) {
            this.startApproachStep(settings, target, "a2");
            this.playCombo(config.a2Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a2Combo;
        }
        if (this.skillTick == config.a3Tick) {
            this.startApproachStep(settings, target, "a3");
            this.playCombo(config.a3Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a3Combo;
        }
        if (this.skillTick == config.a4Tick) {
            this.startApproachStep(settings, target, "a4");
            this.playCombo(config.a4Combo);
            this.finalComboTick = this.skillTick;
            this.finalCombo = config.a4Combo;
        }
        this.tickRapidSlashWarning(config, settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (this.skillTick == config.rapidSlashTick) {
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

        if (this.finalComboTick >= 0 && config.rapidSlashCombo.equals(this.finalCombo)
                && this.pendingSlashDamages.isEmpty()
                && this.rapidSlashDash.ticksRemaining() <= 0
                && this.shouldRetreatAfterSheathe(config, settings)) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 sheathe/finish detected skillTick={} finalComboTick={} finalCombo={}.",
                        this.boss.getUUID(), this.skillTick, this.finalComboTick, this.finalCombo);
            }
            this.finish(config, settings, target);
            return;
        }

        this.skillTick++;
    }

    private void tickRapidSlashWarning(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        if (config.rapidSlashWarningTicks <= 0) {
            return;
        }
        int warningTick = Math.max(0, config.rapidSlashTick - config.rapidSlashWarningTicks);
        if (this.skillTick == warningTick) {
            this.spawnRapidSlashWarningRing(settings, config.rapidSlashWarningTicks, "rapid_slash");
        }
    }

    private void startFalling(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
                              ServerPlayer target) {
        this.falling = true;
        this.fallStartPosition = this.boss.position();
        this.lockFacingToTarget(target, settings, "aerial_cleave");
        this.playCombo(MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        MirrorBossAfterimages.spawnTrail(this.boss, this.fallStartPosition, this.landingPosition,
                settings, MirrorBossAerialSmash.AFTERIMAGE_COUNT);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 aerial smash action skillTick={} fallStart={} landing={} leadTicks={} combo={}.",
                    this.boss.getUUID(), this.skillTick, this.fallStartPosition, this.landingPosition,
                    MirrorBossAerialSmash.ACTION_LEAD_TICKS, MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        }
    }

    private void playPrepareCombo(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        this.lockFacingToTarget(target, settings, "prepare");
        this.playCombo(config.prepareCombo);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 prepare combo start skillTick={} combo={}.",
                    this.boss.getUUID(), this.skillTick, config.prepareCombo);
        }
    }

    private void landAndSmash(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
                              ServerPlayer target) {
        this.falling = false;
        this.landed = true;
        this.bossLandingPosition = MirrorBossAerialSmash.bossLandingPosition(this.boss, target, this.landingPosition,
                MirrorBossAerialSmash.DEFAULT_BOSS_LANDING_TARGET_DISTANCE);
        this.moveBossForScriptedPosition(this.bossLandingPosition);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.lockFacingToTarget(target, settings, "landing");
        boolean damaged = MirrorBossAerialSmash.applyLandingDamage(
                this.boss,
                target,
                this.landingPosition,
                this.landingRadius(config),
                config.landingDamage,
                settings,
                "combo2_landing"
        );
        MirrorBossLandingEffects.play(this.boss, config, this.landingPosition);
        this.spawnWarningRing(settings, config.postLandingWarningTicks, "post_landing");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 landed skillTick={} damaged={} landingRadius={}.",
                    this.boss.getUUID(), this.skillTick, damaged, this.landingRadius(config));
        }
    }

    private void tickLandingHoldSync(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        int landingTick = this.landingTick(config);
        if (!this.landed || this.falling || config.postLandingWarningTicks <= 0 || this.skillTick <= landingTick) {
            return;
        }

        int syncEndTick = landingTick + config.postLandingWarningTicks;
        if (config.a1Tick > landingTick) {
            syncEndTick = Math.min(syncEndTick, config.a1Tick);
        }
        if (this.skillTick >= syncEndTick) {
            return;
        }

        Vec3 holdPosition = this.bossLandingPosition == Vec3.ZERO ? this.landingPosition : this.bossLandingPosition;
        this.moveBossForScriptedPosition(holdPosition);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 landing hold sync skillTick={} landing={} bossLanding={} syncEndTick={}.",
                    this.boss.getUUID(), this.skillTick, this.landingPosition, holdPosition, syncEndTick);
        }
    }

    private void moveBossForScriptedPosition(Vec3 position) {
        this.boss.teleportTo(position.x, position.y, position.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
        }
    }

    private void startApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target, String label) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "step:" + label);

        MirrorBossApproachStep.StartResult step = this.approachStep.start(horizontalDelta, settings, label);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 approach step start label={} distance={} targetDistance={} ticks={} perTick={} direction={}.",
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
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 approach step tick label={} skillTick={} requested={} actual={} remaining={}.",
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
        this.playCombo(config.rapidSlashCombo);
        this.finalComboTick = this.skillTick;
        this.finalCombo = config.rapidSlashCombo;

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 rapid_slash dash start skillTick={} direction={} distance={} ticks={} perTick={} yaw={}.",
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
        this.spawnRapidSlashCrossSwordIfDue(settings, target, this.rapidSlashDash.ticksElapsed());
        boolean damaged = this.rapidSlashDash.tryApplyDamage(
                this.boss,
                target,
                config.rapidSlashDamage,
                config.rapidSlashHitWidth,
                config.rapidSlashHitHeightTolerance,
                settings,
                "combo2_rapid_slash"
        );
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 rapid_slash dash tick skillTick={} before={} after={} perTick={} remaining={} damaged={}.",
                    this.boss.getUUID(), this.skillTick, before, this.boss.position(),
                    this.rapidSlashDash.distancePerTick(), this.rapidSlashDash.ticksRemaining(), damaged);
        }
    }

    private void spawnRapidSlashCrossSwordIfDue(MirrorBossSkillConfig.Settings settings, ServerPlayer target,
                                                int dashTick) {
        if (dashTick != RAPID_SLASH_CROSS_FIRST_TICK && dashTick != RAPID_SLASH_CROSS_SECOND_TICK) {
            return;
        }
        MirrorBossA5ExCrossSwords.spawn(this.boss, settings, target, "combo2_rapid_slash_cross_" + dashTick,
                RAPID_SLASH_CROSS_ANCHOR_DISTANCE, RAPID_SLASH_CROSS_MIN_PHASE);
    }

    private void tickSlashHitEvents(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings,
                                    MirrorBossSkillConfig.HitEvents hitEvents, ServerPlayer target) {
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a1", config.a1Tick, config.a1Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a2", config.a2Tick, config.a2Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a3", config.a3Tick, config.a3Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("a4", config.a4Tick, config.a4Combo), settings, hitEvents, target, true);
        this.tickSlashHitEvent(new MirrorBossSkillConfig.ComboEvent("rapid_slash", config.rapidSlashTick, config.rapidSlashCombo), settings, hitEvents, target, false);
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
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 hit visual label={} skillTick={} combo={} tickOffset={} damageTick={} spawned={}.",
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

    private boolean shouldRetreatAfterSheathe(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings) {
        int elapsedFromFinalCombo = this.skillTick - this.finalComboTick;
        if (elapsedFromFinalCombo < 1) {
            return false;
        }

        return elapsedFromFinalCombo >= config.sheatheFallbackTicks;
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo2 config, ServerPlayer target) {
        if (this.finalComboTick < 0 || !config.rapidSlashCombo.equals(this.finalCombo)) {
            this.boss.clearMirrorPreSheatheVulnerable("combo2:not_final_combo");
            return;
        }
        int vulnerableTicks = config.preSheatheVulnerableTicks;
        int sheatheTick = this.finalComboTick + config.sheatheFallbackTicks;
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= sheatheTick - vulnerableTicks
                && this.skillTick < sheatheTick;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo2Count, vulnerable, "combo2");
    }

    private void finish(MirrorBossSkillConfig.Combo2 config, MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo2.", this.boss.getUUID());
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo2Count);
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
        this.boss.faceMirrorYaw(yaw, "combo2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo2 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo2:locked");
        }
    }

    private void playCombo(String comboId) {
        ResourceLocation combo = parseComboId(comboId);
        if (combo != null) {
            SlashBladeCompat.playMirrorComboAnimation(this.boss, combo);
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks, "combo2", reason);
    }

    private void spawnRapidSlashWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        MirrorBossWarningRing.spawnRed(this.boss, settings, lifetimeTicks, "combo2", reason);
    }

    private ResourceLocation parseComboId(String comboId) {
        try {
            return new ResourceLocation(comboId);
        } catch (RuntimeException exception) {
            StarFantasyMirrorBossMod.LOGGER.warn("Ignoring invalid mirror boss combo id '{}'.", comboId);
            return null;
        }
    }

    private int aerialCleaveTick(MirrorBossSkillConfig.Combo2 config) {
        return MirrorBossAerialSmash.actionTick(0, config.prepareTicks);
    }

    private int landingTick(MirrorBossSkillConfig.Combo2 config) {
        return MirrorBossAerialSmash.landingTick(0, config.prepareTicks);
    }

    private double landingRadius(MirrorBossSkillConfig.Combo2 config) {
        return Math.max(0.1D, config.landingRadius);
    }

    private record PendingSlashDamage(MirrorBossSkillConfig.SlashHitEvent hitEvent, int damageTick, boolean rearOrigin) {
    }
}
