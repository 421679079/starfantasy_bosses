package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo1Phase2Skill {
    private static final int RED_WARNING_TICKS = 10;
    private static final int B7_WARNING_TICKS = 10;
    private static final int B7_FLURRY_SLASH_INTERVAL_TICKS = 2;
    private static final int B7_FINAL_SLASH_VISUAL_DELAY_TICKS = 5;
    private static final int COMBO_C_PREPARE_TICKS = 10;
    private static final int COMBO_C_REPEAT_COUNT = 3;
    private static final int COMBO_C_NEXT_PREPARE_DELAY_TICKS = 5;
    private static final int POSITION_SYNC_TICKS_AFTER_TELEPORT = 5;
    private static final int MERGE_DELAY_TICKS = 10;
    private static final int SHADOW_LIFETIME_TICKS = 220;
    private static final int MERGE_ILLUSION_FADE_TICKS = 10;
    private static final int COMBO_C_SLASH_DELAY_TICKS = 5;
    private static final int BOSS_DASH_AFTERIMAGE_COUNT = 4;
    private static final int ILLUSION_DASH_AFTERIMAGE_COUNT = 0;
    private static final double ILLUSION_ALPHA = 0.5D;
    private static final double DASH_THROUGH_DISTANCE = 5.0D;
    private static final double RECTANGLE_WIDTH = 6.0D;
    private static final double RECTANGLE_HEIGHT = 4.0D;
    private static final double B7_DASH_DAMAGE = 30.0D;
    private static final double B7_DASH_THROUGH_DISTANCE = 3.0D;
    private static final double COMBO_B_DAMAGE = 10.0D;
    private static final double COMBO_C_DAMAGE = 30.0D;
    private static final double COMBO_B_VISUAL_AND_RANGE_SCALE = 1.0D;
    private static final double COMBO_B_HIT_RANGE = 4.0D;
    private static final double COMBO_B_STEP_SPLIT_DISTANCE = 3.0D;
    private static final double COMBO_B_FAR_STEP_DISTANCE = 0.5D;
    private static final double COMBO_B_CLOSE_STEP_RATIO = 0.05D;
    private static final float[] FLURRY_ROLLS = {-90.0F, 90.0F, -75.0F, 75.0F, -55.0F, 55.0F, 5.0F};

    private final MirrorBossEntity boss;
    private final MirrorBossApproachStep approachStep = new MirrorBossApproachStep();
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();
    private final List<PendingB7SlashVisual> pendingB7SlashVisuals = new ArrayList<>();
    private boolean active;
    private int runtimeRevision;
    private int skillTick;
    private boolean hasLockedYaw;
    private float lockedYaw;
    private int redWarningStartTick = -1;
    private int comboBStartTick = -1;
    private int comboB7ComboTick = -1;
    private int comboB7HitTick = -1;
    private boolean comboB7WarningSpawned;
    private boolean comboB7Resolved;
    private int lastComboB7FlurrySlashTick = -1;
    private MirrorBossFutureShadowEntity illusion;
    private int comboCPrepareStartTick = -1;
    private int comboCIndex;
    private int mergeTick = -1;
    private int finalComboStartTick = -1;
    private boolean finalComboStarted;
    private int bossSyncTicks;
    private int illusionSyncTicks;
    private boolean a5ExCrossSpawned;

    public MirrorBossCombo1Phase2Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        this.discardIllusion();
        this.active = false;
        this.skillTick = 0;
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.redWarningStartTick = -1;
        this.comboBStartTick = -1;
        this.comboB7ComboTick = -1;
        this.comboB7HitTick = -1;
        this.comboB7WarningSpawned = false;
        this.comboB7Resolved = false;
        this.lastComboB7FlurrySlashTick = -1;
        this.comboCPrepareStartTick = -1;
        this.comboCIndex = 0;
        this.mergeTick = -1;
        this.finalComboStartTick = -1;
        this.finalComboStarted = false;
        this.bossSyncTicks = 0;
        this.illusionSyncTicks = 0;
        this.approachStep.reset();
        this.pendingSlashDamages.clear();
        this.pendingB7SlashVisuals.clear();
        this.a5ExCrossSpawned = false;
    }

    public boolean start(MirrorBossSkillConfig.Combo1 combo1,
                         MirrorBossSkillConfig.Combo5 combo5,
                         MirrorBossSkillConfig.Settings settings,
                         String reason) {
        if (!combo1.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, combo1.enabled, this.active);
            }
            return false;
        }
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 start rejected reason={} targetPresent={} sameLevel={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive(),
                        target != null && target.level() == this.boss.level());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.skillTick = 0;

        this.refreshLocks(settings);
        Vec3 destination = MirrorBossMovementHelper.behindTargetGroundedDestination(this.boss, target,
                combo1.behindTargetDistance);
        MirrorBossMovementHelper.teleportWithEnderEffects(this.boss, destination,
                MirrorBossSkillConfig.afterimage().combo1Count);
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        this.lockFacingToTarget(target, settings, "prepare");
        this.playCombo(this.boss, combo1.prepareCombo);
        MirrorBossWarningRing.spawn(this.boss, settings, combo1.prepareTicks, "combo1_ph2", "prepare");
        this.redWarningStartTick = this.a3SecondDamageTick(combo1, settings);
        this.comboBStartTick = this.redWarningStartTick + RED_WARNING_TICKS;
        this.comboB7ComboTick = this.comboBStartTick + this.comboB7ComboOffset(combo5);
        this.comboB7HitTick = this.comboB7ComboTick + Math.max(0, combo5.comboBFinalHitDelayTicks);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo1_ph2 by {} target={} destination={} redWarningStart={} comboBStart={} b7Hit={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), destination,
                    this.redWarningStartTick, this.comboBStartTick, this.comboB7HitTick);
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo1 combo1,
                           MirrorBossSkillConfig.Combo5 combo5,
                           MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
        if (!this.active) {
            return;
        }
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            this.finish(combo1, settings, null, "target_invalid");
            return;
        }

        this.refreshLocks(settings);
        this.tickPositionSync();
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickStarterCombos(combo1, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickApproachStep(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickStarterHitEvents(combo1, settings, MirrorBossSkillConfig.hitEvents(), target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (!this.tickDelayedSlashDamages(settings, target)) return;
        this.tickRedWarning(settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickComboB(combo5, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickPendingB7SlashVisuals(settings);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickComboC(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickMergeAndFinal(combo1, settings, target);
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
        this.applyLockedYaw();
    }

    private void tickStarterCombos(MirrorBossSkillConfig.Combo1 combo1,
                                   MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        for (MirrorBossSkillConfig.ComboEvent event : combo1.comboEvents) {
            if (!this.isStarterEvent(event) || combo1.prepareTicks + event.tick != this.skillTick) {
                continue;
            }
            this.startApproachStep(settings, event, target);
            this.playCombo(this.boss, event.combo);
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 starter event label={} tick={} combo={}.",
                        this.boss.getUUID(), event.label, this.skillTick, event.combo);
            }
        }
    }

    private void tickStarterHitEvents(MirrorBossSkillConfig.Combo1 combo1,
                                      MirrorBossSkillConfig.Settings settings,
                                      MirrorBossSkillConfig.HitEvents hitEvents,
                                      ServerPlayer target) {
        for (MirrorBossSkillConfig.ComboEvent comboEvent : combo1.comboEvents) {
            if (!this.isStarterEvent(comboEvent)) {
                continue;
            }
            for (MirrorBossSkillConfig.SlashHitTemplate template : this.hitTemplatesFor(combo1, hitEvents, comboEvent)) {
                MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(comboEvent);
                if (combo1.prepareTicks + hitEvent.tick != this.skillTick) {
                    continue;
                }
                this.lockFacingToTarget(target, settings, "starter_hit:" + hitEvent.label);
                boolean spawned = SlashBladeCompat.spawnMirrorSlashVisuals(
                        this.boss,
                        hitEvent,
                        settings,
                        settings.debugLog
                );
                if (hitEvent.damage > 0.0D) {
                    this.pendingSlashDamages.add(new PendingSlashDamage(hitEvent,
                            this.skillTick + settings.damageDelayTicks));
                }
                if (settings.debugLog) {
                    StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 starter hit label={} tick={} spawned={} damage={}.",
                            this.boss.getUUID(), hitEvent.label, this.skillTick, spawned, hitEvent.damage);
                }
            }
        }
    }

    private List<MirrorBossSkillConfig.SlashHitTemplate> hitTemplatesFor(MirrorBossSkillConfig.Combo1 combo1,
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
            SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, pending.hitEvent,
                    settings, settings.debugLog);
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
        }
        return this.isDamageRuntimeCurrent(revision, target);
    }

    private boolean isDamageRuntimeCurrent(int revision, ServerPlayer target) {
        return revision == this.runtimeRevision && this.active && this.boss.isAlive() && !this.boss.isRemoved()
                && target != null && target.isAlive() && !target.isRemoved() && target.level() == this.boss.level();
    }

    private void tickRedWarning(MirrorBossSkillConfig.Settings settings) {
        if (this.skillTick == this.redWarningStartTick) {
            MirrorBossWarningRing.spawnRed(this.boss, settings, RED_WARNING_TICKS,
                    "combo1_ph2", "after_a3");
        }
    }

    private void tickComboB(MirrorBossSkillConfig.Combo5 combo5,
                            MirrorBossSkillConfig.Settings settings,
                            ServerPlayer target) {
        if (this.comboBStartTick < 0 || this.skillTick < this.comboBStartTick || this.comboB7Resolved) {
            return;
        }
        int lastIndex = Math.max(0, combo5.comboBComboIds.size() - 1);

        for (int index = 0; index < combo5.comboBComboIds.size(); index++) {
            int comboTick = this.comboBStartTick + index * combo5.comboBIntervalTicks;
            int hitDelay = index == lastIndex ? combo5.comboBFinalHitDelayTicks : combo5.comboBHitDelayTicks;
            if (this.skillTick == comboTick) {
                if (index == lastIndex) {
                    this.advanceComboBStep(target);
                    this.spawnIllusion(settings, target);
                    if (this.illusion == null || !this.illusion.isAlive()) {
                        this.finish(MirrorBossSkillConfig.combo1(), settings, target, "illusion_missing_combo_b7");
                        return;
                    }
                    this.faceBothToTarget(target, settings, "combo_b_" + (index + 1));
                } else {
                    this.lockFacingToTarget(target, settings, "combo_b_" + (index + 1));
                    this.advanceComboBStep(target);
                }
                String comboId = combo5.comboBComboIds.get(index);
                this.playCombo(this.boss, comboId);
                if (index == lastIndex) {
                    this.playCombo(this.illusion, comboId);
                } else {
                    SlashBladeCompat.spawnMirrorComboBSlashBurst(this.boss, index,
                            combo5.comboBSlashSize * COMBO_B_VISUAL_AND_RANGE_SCALE, settings.debugLog);
                }
            }
            if (this.skillTick == comboTick + hitDelay) {
                if (index == lastIndex) {
                    this.resolveComboBFinal(settings, target);
                } else {
                    this.applyComboBHit(combo5, settings, target, index);
                }
            }
        }
        this.tickComboB7FlurryVisuals(combo5, settings, target);
        this.tickComboB7Warning(settings);
    }

    private void applyComboBHit(MirrorBossSkillConfig.Combo5 combo5,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target,
                                int index) {
        this.lockFacingToTarget(target, settings, "combo_b_hit_" + (index + 1));
        MirrorBossSkillConfig.SlashHitEvent hitEvent = new MirrorBossSkillConfig.SlashHitEvent(
                "combo1_ph2_combo_b_" + (index + 1),
                this.skillTick,
                FLURRY_ROLLS[index % FLURRY_ROLLS.length],
                COMBO_B_DAMAGE,
                false,
                false
        );
        hitEvent.slashSize = combo5.comboBSlashSize * COMBO_B_VISUAL_AND_RANGE_SCALE;
        hitEvent.hitRange = COMBO_B_HIT_RANGE;
        hitEvent.hitAngleDegrees = combo5.comboBHitAngleDegrees;
        hitEvent.hitHeightTolerance = combo5.comboBHitHeightTolerance;
        hitEvent.knockbackHorizontal = 0.0D;
        hitEvent.knockbackVertical = 0.0D;
        SlashBladeCompat.applyMirrorSlashDamage(this.boss, target, hitEvent, settings, settings.debugLog, true);
    }

    private void tickComboB7Warning(MirrorBossSkillConfig.Settings settings) {
        int warningTick = Math.max(this.comboB7ComboTick, this.comboB7HitTick - B7_WARNING_TICKS);
        if (this.comboB7WarningSpawned || this.skillTick != warningTick) {
            return;
        }
        this.comboB7WarningSpawned = true;
        int lifetimeTicks = Math.max(1, this.comboB7HitTick - this.skillTick);
        MirrorBossWarningRing.spawn(this.boss, settings, lifetimeTicks,
                "combo1_ph2", "combo_b7_boss");
        if (this.illusion != null && this.illusion.isAlive()) {
            MirrorBossWarningRing.spawn(this.illusion, settings, lifetimeTicks,
                    "combo1_ph2", "combo_b7_illusion");
        }
    }

    private void tickComboB7FlurryVisuals(MirrorBossSkillConfig.Combo5 combo5,
                                          MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target) {
        if (this.comboB7ComboTick < 0 || this.comboB7HitTick < 0
                || this.skillTick < this.comboB7ComboTick
                || this.skillTick >= this.comboB7HitTick
                || this.comboB7Resolved
                || this.skillTick == this.lastComboB7FlurrySlashTick) {
            return;
        }
        int elapsed = this.skillTick - this.comboB7ComboTick;
        if (elapsed % B7_FLURRY_SLASH_INTERVAL_TICKS != 0) {
            return;
        }
        this.lastComboB7FlurrySlashTick = this.skillTick;
        int slashIndex = elapsed / B7_FLURRY_SLASH_INTERVAL_TICKS;
        this.faceBothToTarget(target, settings, "combo_b7_flurry_" + slashIndex);
        double slashSize = combo5.comboBSlashSize * COMBO_B_VISUAL_AND_RANGE_SCALE;
        SlashBladeCompat.spawnMirrorComboBRushSlash(this.boss, slashIndex, slashSize, settings.debugLog);
        if (this.illusion != null && this.illusion.isAlive()) {
            SlashBladeCompat.spawnMirrorComboBRushSlash(this.illusion, slashIndex, slashSize, settings.debugLog);
        }
    }

    private void resolveComboBFinal(MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target) {
        this.comboB7Resolved = true;

        this.faceBothToTarget(target, settings, "combo_b7");
        this.pendingB7SlashVisuals.add(new PendingB7SlashVisual(this.boss,
                "combo1_ph2_b7_boss", 5.0F, 1.2D,
                this.skillTick + B7_FINAL_SLASH_VISUAL_DELAY_TICKS));
        if (this.illusion != null && this.illusion.isAlive()) {
            this.pendingB7SlashVisuals.add(new PendingB7SlashVisual(this.illusion,
                    "combo1_ph2_b7_illusion", 5.0F, 1.2D,
                    this.skillTick + B7_FINAL_SLASH_VISUAL_DELAY_TICKS));
        }

        this.dashThroughTarget(this.boss, target, settings, true, B7_DASH_DAMAGE,
                "combo1_ph2_b7_boss_dash", B7_DASH_THROUGH_DISTANCE);
        this.comboCPrepareStartTick = this.skillTick + 1;
        this.comboCIndex = 0;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 b7 resolved fixedBossDash=true comboCPrepareStart={}.",
                    this.boss.getUUID(), this.comboCPrepareStartTick);
        }
    }

    private void tickPendingB7SlashVisuals(MirrorBossSkillConfig.Settings settings) {
        Iterator<PendingB7SlashVisual> iterator = this.pendingB7SlashVisuals.iterator();
        while (iterator.hasNext()) {
            PendingB7SlashVisual pending = iterator.next();
            if (pending.visualTick > this.skillTick) {
                continue;
            }
            this.spawnSlashVisual(pending.actor, settings, pending.label, pending.roll, pending.slashSize);
            iterator.remove();
        }
    }

    private void tickComboC(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.comboCPrepareStartTick < 0 || this.comboCIndex >= COMBO_C_REPEAT_COUNT || this.mergeTick >= 0) {
            return;
        }
        if (this.illusion == null || !this.illusion.isAlive()) {
            this.finish(MirrorBossSkillConfig.combo1(), settings, target, "illusion_missing_combo_c");
            return;
        }

        int prepareTicks = COMBO_C_PREPARE_TICKS;
        int attackTick = this.comboCPrepareStartTick + prepareTicks;
        if (this.skillTick == this.comboCPrepareStartTick) {
            MirrorBossWarningRing.spawn(this.boss, settings, prepareTicks,
                    "combo1_ph2", "combo_c_prepare_" + this.comboCIndex);
            MirrorBossWarningRing.spawn(this.illusion, settings, prepareTicks,
                    "combo1_ph2", "combo_c_illusion_prepare_" + this.comboCIndex);
        }
        if (this.skillTick == attackTick) {
            this.lockFacingToTarget(target, settings, "combo_c_attack_" + this.comboCIndex);
            this.illusion.faceMirrorTarget(target);
            this.playCombo(this.boss, "slashblade:combo_c");
            this.playCombo(this.illusion, "slashblade:combo_c");
        }
        if (this.skillTick == attackTick + COMBO_C_SLASH_DELAY_TICKS) {
            this.lockFacingToTarget(target, settings, "combo_c_slash_" + this.comboCIndex);
            this.illusion.faceMirrorTarget(target);
            this.spawnSlashVisual(this.boss, settings, "combo1_ph2_combo_c_" + this.comboCIndex, -35.0F, 1.3D);
            this.spawnSlashVisual(this.illusion, settings, "combo1_ph2_combo_c_illusion_" + this.comboCIndex,
                    -35.0F, 1.3D);
            this.dashThroughTarget(this.boss, target, settings, true, COMBO_C_DAMAGE,
                    "combo1_ph2_combo_c_" + this.comboCIndex);
            this.dashThroughTarget(this.illusion, target, settings, false, 0.0D,
                    "combo1_ph2_combo_c_illusion_" + this.comboCIndex);
            this.comboCIndex++;
            if (this.comboCIndex >= COMBO_C_REPEAT_COUNT) {
                this.mergeTick = this.skillTick + MERGE_DELAY_TICKS;
            } else {
                this.comboCPrepareStartTick = this.skillTick + COMBO_C_NEXT_PREPARE_DELAY_TICKS;
            }
        }
    }

    private void advanceComboBStep(ServerPlayer target) {
        Vec3 horizontal = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        double distance = horizontal.length();
        if (distance <= 1.0E-4D) {
            return;
        }
        double stepDistance = distance > COMBO_B_STEP_SPLIT_DISTANCE
                ? COMBO_B_FAR_STEP_DISTANCE
                : distance * COMBO_B_CLOSE_STEP_RATIO;
        stepDistance = Math.min(stepDistance, distance);
        MirrorBossMovementHelper.stepAlongDirection(this.boss, horizontal.normalize(), stepDistance);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
    }

    private void tickMergeAndFinal(MirrorBossSkillConfig.Combo1 combo1,
                                   MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.mergeTick >= 0 && this.skillTick == this.mergeTick && !this.finalComboStarted) {
            this.mergeIllusion();
            this.finalComboStarted = true;
            this.finalComboStartTick = this.skillTick;
            this.startFinalApproachStep(settings, target);
            this.playCombo(this.boss, this.finalComboId(combo1));
            this.lockFacingToTarget(target, settings, "final_a5ex");
        }
        if (!this.finalComboStarted) {
            return;
        }

        this.lockFacingToTarget(target, settings, "final_track");
        this.tickFinalComboHits(combo1, settings, MirrorBossSkillConfig.hitEvents(), target);
        this.updateFinalVulnerability(combo1, settings, target);
        if (this.shouldFinishAfterFinalCombo(combo1, settings)) {
            this.finish(combo1, settings, target, "final_sheathe");
        }
    }

    private void tickFinalComboHits(MirrorBossSkillConfig.Combo1 combo1,
                                    MirrorBossSkillConfig.Settings settings,
                                    MirrorBossSkillConfig.HitEvents hitEvents,
                                    ServerPlayer target) {
        int revision = this.runtimeRevision;
        String finalComboId = this.finalComboId(combo1);
        MirrorBossSkillConfig.ComboEvent event = new MirrorBossSkillConfig.ComboEvent("a5ex",
                this.finalComboStartTick,
                finalComboId);
        for (MirrorBossSkillConfig.SlashHitTemplate template : hitEvents.templates.getOrDefault(finalComboId, List.of())) {
            MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(event);
            if (hitEvent.tick != this.skillTick) {
                continue;
            }
            this.lockFacingToTarget(target, settings, "final_hit:" + hitEvent.label);
            this.startA5ExCrossIfNeeded(hitEvent, settings, target);
            SlashBladeCompat.spawnMirrorSlashVisuals(this.boss, hitEvent, settings, settings.debugLog);
            if (hitEvent.damage > 0.0D) {
                this.pendingSlashDamages.add(new PendingSlashDamage(hitEvent,
                        this.skillTick + settings.damageDelayTicks));
            }
        }
        if (!this.tickDelayedSlashDamages(settings, target)) return;
    }

    private void startA5ExCrossIfNeeded(MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (hitEvent.damage <= 0.0D || this.a5ExCrossSpawned) {
            return;
        }
        this.a5ExCrossSpawned = true;
        MirrorBossA5ExCrossSwords.spawn(this.boss, settings, target, "combo1_ph2_a5ex_cross");
    }

    private void updateFinalVulnerability(MirrorBossSkillConfig.Combo1 combo1,
                                          MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target) {
        int vulnerableTicks = combo1.preSheatheVulnerableTicks;
        int sheatheTick = this.finalComboStartTick + settings.sheatheFallbackTicks;
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= sheatheTick - vulnerableTicks
                && this.skillTick < sheatheTick;
        this.boss.setMirrorPreSheatheVulnerable(target, combo1.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo1Count, vulnerable, "combo1_ph2");
    }

    private boolean shouldFinishAfterFinalCombo(MirrorBossSkillConfig.Combo1 combo1,
                                                MirrorBossSkillConfig.Settings settings) {
        if (this.finalComboStartTick < 0 || !this.pendingSlashDamages.isEmpty()) {
            return false;
        }
        int elapsed = this.skillTick - this.finalComboStartTick;
        if (elapsed < 1) {
            return false;
        }
        return elapsed >= settings.sheatheFallbackTicks;
    }

    private void mergeIllusion() {
        if (this.illusion == null || !this.illusion.isAlive()) {
            return;
        }
        this.illusion.startCombo1Phase2FadeOut(MERGE_ILLUSION_FADE_TICKS);
        this.illusion = null;
        this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
    }

    private void spawnIllusion(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
        if (shadow == null) {
            return;
        }
        shadow.moveTo(this.boss.getX(), this.boss.getY(), this.boss.getZ(), this.boss.getYRot(), 0.0F);
        shadow.configureCombo1Phase2VisualShadow(this.boss, target, SHADOW_LIFETIME_TICKS, (float) ILLUSION_ALPHA);
        boolean spawned = level.addFreshEntity(shadow);
        if (!spawned) {
            return;
        }
        shadow.syncMirrorAppearanceFrom(target);
        shadow.faceMirrorYaw(this.boss.getYRot(), "combo1_ph2_spawn");
        this.illusion = shadow;
        this.syncIllusionFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 spawned illusion {} at {}.",
                    this.boss.getUUID(), shadow.getUUID(), shadow.position());
        }
    }

    private void dashThroughTarget(MirrorBossEntity actor,
                                   ServerPlayer target,
                                   MirrorBossSkillConfig.Settings settings,
                                   boolean damage,
                                   double damageAmount,
                                   String label) {
        this.dashThroughTarget(actor, target, settings, damage, damageAmount, label, DASH_THROUGH_DISTANCE);
    }

    private void dashThroughTarget(MirrorBossEntity actor,
                                   ServerPlayer target,
                                   MirrorBossSkillConfig.Settings settings,
                                   boolean damage,
                                   double damageAmount,
                                   String label,
                                   double dashThroughDistance) {
        if (actor == null || !actor.isAlive()) {
            return;
        }
        Vec3 origin = actor.position();
        Vec3 horizontal = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = MirrorBossMovementHelper.horizontalFacingDirection(actor);
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 direction = horizontal.normalize();
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(direction);
        if (yaw != null) {
            actor.faceMirrorYaw(yaw, label);
        }

        Vec3 rawDestination = target.position().add(direction.scale(dashThroughDistance));
        Vec3 destination = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss, rawDestination.x, target.getY() + 4.0D, rawDestination.z);
        double length = Math.max(dashThroughDistance,
                new Vec3(destination.x - origin.x, 0.0D, destination.z - origin.z).length());
        if (damage && this.isTargetInRectangle(target, origin, direction, length, RECTANGLE_WIDTH, RECTANGLE_HEIGHT)) {
            SlashBladeCompat.applyMirrorDirectDamage(
                    this.boss,
                    target,
                    damageAmount,
                    0.0D,
                    0.0D,
                    settings,
                    settings.debugLog,
                    label
            );
        }
        int afterimageCount = actor == this.boss ? BOSS_DASH_AFTERIMAGE_COUNT : ILLUSION_DASH_AFTERIMAGE_COUNT;
        if (afterimageCount > 0) {
            MirrorBossAfterimages.spawnTrail(actor, origin, destination, settings, afterimageCount);
        }
        this.moveEntityTo(actor, destination, destination.add(direction), label + "_teleport");
        if (actor == this.boss) {
            this.syncBossFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        } else if (actor == this.illusion) {
            this.syncIllusionFor(POSITION_SYNC_TICKS_AFTER_TELEPORT);
        }
    }

    private boolean isTargetInRectangle(ServerPlayer target,
                                        Vec3 origin,
                                        Vec3 direction,
                                        double length,
                                        double width,
                                        double heightTolerance) {
        Vec3 toTarget = new Vec3(target.getX() - origin.x, 0.0D, target.getZ() - origin.z);
        double projection = toTarget.dot(direction);
        if (projection < -0.25D || projection > length + 0.25D) {
            return false;
        }
        Vec3 closest = direction.scale(projection);
        double perpendicular = toTarget.subtract(closest).length();
        double vertical = Math.abs((target.getY() + target.getBbHeight() * 0.5D)
                - (origin.y + this.boss.getBbHeight() * 0.5D));
        return perpendicular <= width * 0.5D && vertical <= heightTolerance;
    }

    private void stepTowardTarget(ServerPlayer target, double maxDistance, double stopDistance) {
        Vec3 horizontal = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        double distance = horizontal.length();
        if (distance <= 1.0E-4D) {
            return;
        }
        double stepDistance = Math.min(maxDistance, Math.max(0.0D, distance - Math.max(0.0D, stopDistance)));
        MirrorBossMovementHelper.stepAlongDirection(this.boss, horizontal.normalize(), stepDistance);
        this.boss.setDeltaMovement(Vec3.ZERO);
    }

    private void tickApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!this.approachStep.canTick()) {
            return;
        }
        this.trackFacingDuringStep(target, settings);
        this.approachStep.tick(this.boss);
    }

    private void startApproachStep(MirrorBossSkillConfig.Settings settings,
                                   MirrorBossSkillConfig.ComboEvent event,
                                   ServerPlayer target) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "starter:" + event.label);
        this.approachStep.start(horizontalDelta, settings, event.label);
    }

    private void startFinalApproachStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "final_step:a5ex");
        this.approachStep.start(horizontalDelta, settings, "a5ex");
    }

    private void trackFacingDuringStep(ServerPlayer target, MirrorBossSkillConfig.Settings settings) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        this.lockYawFromDirection(horizontalDelta, settings, "step_track:" + this.approachStep.label());
    }

    private void faceBothToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        this.lockFacingToTarget(target, settings, reason);
        if (this.illusion != null && this.illusion.isAlive()) {
            this.illusion.faceMirrorTarget(target);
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
        this.boss.faceMirrorYaw(yaw, "combo1_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1_ph2 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo1_ph2:locked");
        }
    }

    private void moveEntityTo(MirrorBossEntity entity, Vec3 position, Vec3 lookAtPosition, String reason) {
        entity.teleportTo(position.x, position.y, position.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0.0F;
        entity.hasImpulse = true;
        Vec3 horizontal = new Vec3(lookAtPosition.x - position.x, 0.0D, lookAtPosition.z - position.z);
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontal);
        if (yaw != null) {
            entity.faceMirrorYaw(yaw, "combo1_ph2:" + reason);
        }
        this.syncEntityPositionAndMotion(entity);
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
        hitEvent.hitRange = 6.0D;
        hitEvent.hitAngleDegrees = 180.0D;
        hitEvent.hitHeightTolerance = RECTANGLE_HEIGHT;
        SlashBladeCompat.spawnMirrorSlashVisuals(actor, hitEvent, settings, settings.debugLog);
    }

    private void tickPositionSync() {
        if (this.bossSyncTicks > 0) {
            this.syncEntityPositionAndMotion(this.boss);
            this.bossSyncTicks--;
        }
        if (this.illusionSyncTicks > 0 && this.illusion != null && this.illusion.isAlive()) {
            this.syncEntityPositionAndMotion(this.illusion);
            this.illusionSyncTicks--;
        }
    }

    private void syncBossFor(int ticks) {
        this.bossSyncTicks = Math.max(this.bossSyncTicks, ticks);
        this.syncEntityPositionAndMotion(this.boss);
    }

    private void syncIllusionFor(int ticks) {
        this.illusionSyncTicks = Math.max(this.illusionSyncTicks, ticks);
        if (this.illusion != null && this.illusion.isAlive()) {
            this.syncEntityPositionAndMotion(this.illusion);
        }
    }

    private void syncEntityPositionAndMotion(Entity entity) {
        if (entity == null || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        serverLevel.getChunkSource().broadcast(entity, new ClientboundTeleportEntityPacket(entity));
        serverLevel.getChunkSource().broadcast(entity, new ClientboundSetEntityMotionPacket(entity));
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

    private boolean isStarterEvent(MirrorBossSkillConfig.ComboEvent event) {
        return "a1".equalsIgnoreCase(event.label)
                || "a2".equalsIgnoreCase(event.label)
                || "a3".equalsIgnoreCase(event.label);
    }

    private int a3SecondDamageTick(MirrorBossSkillConfig.Combo1 combo1,
                                   MirrorBossSkillConfig.Settings settings) {
        int a3Tick = combo1.prepareTicks + 16;
        int latestHitOffset = 6;
        for (MirrorBossSkillConfig.ComboEvent event : combo1.comboEvents) {
            if (!"a3".equalsIgnoreCase(event.label)) {
                continue;
            }
            a3Tick = combo1.prepareTicks + event.tick;
            List<MirrorBossSkillConfig.SlashHitTemplate> templates = this.hitTemplatesFor(combo1,
                    MirrorBossSkillConfig.hitEvents(), event);
            for (MirrorBossSkillConfig.SlashHitTemplate template : templates) {
                if (template.damage > 0.0D) {
                    latestHitOffset = Math.max(latestHitOffset, template.tickOffset);
                }
            }
            break;
        }
        return a3Tick + latestHitOffset + settings.damageDelayTicks + 1;
    }

    private int comboB7ComboOffset(MirrorBossSkillConfig.Combo5 combo5) {
        int lastIndex = Math.max(0, combo5.comboBComboIds.size() - 1);
        return lastIndex * Math.max(1, combo5.comboBIntervalTicks);
    }

    private String finalComboId(MirrorBossSkillConfig.Combo1 combo1) {
        if (combo1.comboEvents.isEmpty()) {
            return "slashblade:combo_a5ex";
        }
        for (int index = combo1.comboEvents.size() - 1; index >= 0; index--) {
            MirrorBossSkillConfig.ComboEvent event = combo1.comboEvents.get(index);
            if ("a5ex".equalsIgnoreCase(event.label) && event.combo != null && !event.combo.isBlank()) {
                return event.combo;
            }
        }
        return combo1.comboEvents.get(combo1.comboEvents.size() - 1).combo;
    }

    private void discardIllusion() {
        if (this.illusion != null && this.illusion.isAlive()) {
            this.illusion.discard();
        }
        this.illusion = null;
    }

    private void finish(MirrorBossSkillConfig.Combo1 combo1,
                        MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target,
                        String reason) {
        this.discardIllusion();
        SlashBladeCompat.resetMirrorCombo(this.boss);
        this.boss.clearMirrorPreSheatheVulnerable("combo1_ph2:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo1_ph2 reason={}.",
                    this.boss.getUUID(), reason);
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, combo1.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo1Count);
    }

    private record PendingSlashDamage(MirrorBossSkillConfig.SlashHitEvent hitEvent, int damageTick) {
    }

    private record PendingB7SlashVisual(MirrorBossEntity actor,
                                        String label,
                                        float roll,
                                        double slashSize,
                                        int visualTick) {
    }
}
