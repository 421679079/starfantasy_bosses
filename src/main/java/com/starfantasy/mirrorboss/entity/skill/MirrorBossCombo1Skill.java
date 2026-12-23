package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MirrorBossCombo1Skill {
    private final MirrorBossEntity boss;
    private boolean active;
    private int runtimeRevision;
    private int skillTick;
    private int finalComboTick = -1;
    private String finalCombo = "";
    private final MirrorBossApproachStep approachStep = new MirrorBossApproachStep();
    private boolean hasLockedYaw;
    private float lockedYaw;
    private final List<PendingSlashDamage> pendingSlashDamages = new ArrayList<>();
    private boolean a5ExCrossSpawned;

    public MirrorBossCombo1Skill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        this.active = false;
        this.skillTick = 0;
        this.finalComboTick = -1;
        this.finalCombo = "";
        this.approachStep.reset();
        this.hasLockedYaw = false;
        this.lockedYaw = 0.0F;
        this.pendingSlashDamages.clear();
        this.a5ExCrossSpawned = false;
    }

    public boolean start(MirrorBossSkillConfig.Combo1 config, MirrorBossSkillConfig.Settings settings, String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 start rejected reason={} targetPresent={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive());
            }
            return false;
        }

        this.active = true;
        this.skillTick = 0;
        this.finalComboTick = -1;
        this.finalCombo = "";

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.getNavigation().stop();

        Vec3 destination = MirrorBossMovementHelper.behindTargetGroundedDestination(this.boss, target, config.behindTargetDistance);
        MirrorBossMovementHelper.teleportWithEnderEffects(this.boss, destination, MirrorBossSkillConfig.afterimage().combo1Count);
        this.lockFacingToTarget(target, settings, "prepare");
        this.playCombo(config.prepareCombo);
        this.spawnWarningRing(settings, config.prepareTicks, "prepare");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo1 by {} target={} destination={} prepareCombo={} prepareTicks={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), destination, config.prepareCombo, config.prepareTicks);
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.Combo1 config, MirrorBossSkillConfig.Settings settings) {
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
        this.applyLockedYaw();

        for (MirrorBossSkillConfig.ComboEvent event : config.comboEvents) {
            if (config.prepareTicks + event.tick != this.skillTick) {
                continue;
            }
            this.startComboStep(settings, event, target);
            this.playCombo(event.combo);
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 event label={} skillTick={} combo={} stepTicksRemaining={} stepDistancePerTick={}.",
                        this.boss.getUUID(), event.label, this.skillTick, event.combo,
                        this.approachStep.ticksRemaining(), this.approachStep.distancePerTick());
            }
            this.finalComboTick = this.skillTick;
            this.finalCombo = event.combo;
        }

        this.tickComboStep(settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickSlashHitEvents(config, settings, MirrorBossSkillConfig.hitEvents(), target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        if (!this.tickDelayedSlashDamages(settings, target)) return;
        this.updatePreSheatheVulnerability(config, settings, target);

        if (this.finalComboTick >= 0 && this.isFinalCombo(config, this.finalCombo)
                && this.pendingSlashDamages.isEmpty()
                && this.shouldRetreatAfterSheathe(config, settings)) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 sheathe/finish detected skillTick={} finalComboTick={} finalCombo={}.",
                        this.boss.getUUID(), this.skillTick, this.finalComboTick, this.finalCombo);
            }
            this.finish(config, settings, target);
            return;
        }

        this.skillTick++;
    }

    private void tickSlashHitEvents(MirrorBossSkillConfig.Combo1 config, MirrorBossSkillConfig.Settings settings,
                                    MirrorBossSkillConfig.HitEvents hitEvents, ServerPlayer target) {
        for (MirrorBossSkillConfig.ComboEvent comboEvent : config.comboEvents) {
            for (MirrorBossSkillConfig.SlashHitTemplate template : hitTemplatesFor(config, hitEvents, comboEvent)) {
                MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(comboEvent);
                if (config.prepareTicks + hitEvent.tick != this.skillTick) {
                    continue;
                }
                this.lockFacingToTarget(target, settings, "hit:" + hitEvent.label);
                this.startA5ExCrossIfNeeded(comboEvent, hitEvent, settings, target);
                boolean spawned = SlashBladeCompat.spawnMirrorSlashVisuals(
                        this.boss,
                        hitEvent,
                        settings,
                        settings.debugLog
                );
                int damageTick = -1;
                if (hitEvent.damage > 0.0D) {
                    damageTick = this.skillTick + settings.damageDelayTicks;
                    this.pendingSlashDamages.add(new PendingSlashDamage(hitEvent, damageTick));
                }
                if (settings.debugLog) {
                    StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 hit visual label={} skillTick={} comboLabel={} combo={} tickOffset={} roll={} damage={} damageDelayTicks={} damageTick={} spawned={}.",
                            this.boss.getUUID(), hitEvent.label, this.skillTick, comboEvent.label, comboEvent.combo,
                            template.tickOffset, hitEvent.roll, hitEvent.damage, settings.damageDelayTicks,
                            damageTick, spawned);
                }
            }
        }
    }

    private void startA5ExCrossIfNeeded(MirrorBossSkillConfig.ComboEvent comboEvent,
                                        MirrorBossSkillConfig.SlashHitEvent hitEvent,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        if (!"a5ex".equalsIgnoreCase(comboEvent.label) || hitEvent.damage <= 0.0D || this.a5ExCrossSpawned) {
            return;
        }
        this.a5ExCrossSpawned = true;
        MirrorBossA5ExCrossSwords.spawn(this.boss, settings, target, "combo1_a5ex_cross");
    }

    private List<MirrorBossSkillConfig.SlashHitTemplate> hitTemplatesFor(MirrorBossSkillConfig.Combo1 config,
                                                                         MirrorBossSkillConfig.HitEvents hitEvents,
                                                                         MirrorBossSkillConfig.ComboEvent comboEvent) {
        List<MirrorBossSkillConfig.SlashHitTemplate> overrideByLabel = config.hitEventOverrides.get(comboEvent.label);
        if (overrideByLabel != null) {
            return overrideByLabel;
        }

        List<MirrorBossSkillConfig.SlashHitTemplate> overrideByCombo = config.hitEventOverrides.get(comboEvent.combo);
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
            boolean damaged = SlashBladeCompat.applyMirrorSlashDamage(
                    this.boss,
                    target,
                    pending.hitEvent,
                    settings,
                    settings.debugLog
            );
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 delayed damage label={} skillTick={} scheduledTick={} damage={} damaged={}.",
                        this.boss.getUUID(), pending.hitEvent.label, this.skillTick, pending.damageTick,
                        pending.hitEvent.damage, damaged);
            }
            if (!this.isDamageRuntimeCurrent(revision, target)) return false;
        }
        return this.isDamageRuntimeCurrent(revision, target);
    }

    private boolean isDamageRuntimeCurrent(int revision, ServerPlayer target) {
        return revision == this.runtimeRevision && this.active && this.boss.isAlive() && !this.boss.isRemoved()
                && target != null && target.isAlive() && !target.isRemoved() && target.level() == this.boss.level();
    }

    private void startComboStep(MirrorBossSkillConfig.Settings settings, MirrorBossSkillConfig.ComboEvent event,
                                ServerPlayer target) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDelta);
        if (yaw != null) {
            this.lockedYaw = yaw;
            this.hasLockedYaw = true;
            this.boss.faceMirrorYaw(yaw, "combo1:" + event.label);
        }

        MirrorBossApproachStep.StartResult step = this.approachStep.start(horizontalDelta, settings, event.label);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 step start label={} bossPos={} targetPos={} horizontalDelta={} distance={} targetDistance={} ticks={} perTick={} yaw={}.",
                    this.boss.getUUID(), event.label, this.boss.position(), target.position(), horizontalDelta,
                    step.currentDistance(), step.targetDistance(), step.ticksRemaining(), step.distancePerTick(),
                    this.hasLockedYaw ? this.lockedYaw : "none");
        }
    }

    private void tickComboStep(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!this.approachStep.canTick()) {
            return;
        }

        this.trackFacingDuringStep(target, settings);
        double requestedDistance = this.approachStep.distancePerTick();
        double actualDistance = this.approachStep.tick(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 step tick label={} skillTick={} requested={} actual={} remaining={} yaw={}.",
                    this.boss.getUUID(), this.approachStep.label(), this.skillTick, requestedDistance, actualDistance,
                    this.approachStep.ticksRemaining(), this.hasLockedYaw ? this.lockedYaw : "none");
        }
    }

    private void trackFacingDuringStep(ServerPlayer target, MirrorBossSkillConfig.Settings settings) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDelta);
        if (yaw == null) {
            return;
        }

        float previousYaw = this.lockedYaw;
        this.lockedYaw = yaw;
        this.hasLockedYaw = true;
        this.boss.faceMirrorYaw(yaw, "combo1:step_track:" + this.approachStep.label());
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 step tracking facing label={} skillTick={} yaw={} previousYaw={} bossPos={} targetPos={} horizontalDelta={}.",
                    this.boss.getUUID(), this.approachStep.label(), this.skillTick, yaw, previousYaw,
                    this.boss.position(), target.position(), horizontalDelta);
        }
    }

    private void lockFacingToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDelta);
        if (yaw == null) {
            return;
        }
        this.lockedYaw = yaw;
        this.hasLockedYaw = true;
        this.boss.faceMirrorYaw(yaw, "combo1:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo1 locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void applyLockedYaw() {
        if (this.hasLockedYaw) {
            this.boss.faceMirrorYaw(this.lockedYaw, "combo1:locked");
        }
    }

    private boolean shouldRetreatAfterSheathe(MirrorBossSkillConfig.Combo1 config, MirrorBossSkillConfig.Settings settings) {
        int elapsedFromFinalCombo = this.skillTick - this.finalComboTick;
        if (elapsedFromFinalCombo < 1) {
            return false;
        }

        return elapsedFromFinalCombo >= settings.sheatheFallbackTicks;
    }

    private void updatePreSheatheVulnerability(MirrorBossSkillConfig.Combo1 config,
                                               MirrorBossSkillConfig.Settings settings,
                                               ServerPlayer target) {
        if (this.finalComboTick < 0 || !this.isFinalCombo(config, this.finalCombo)) {
            this.boss.clearMirrorPreSheatheVulnerable("combo1:not_final_combo");
            return;
        }
        int vulnerableTicks = config.preSheatheVulnerableTicks;
        int sheatheTick = this.finalComboTick + settings.sheatheFallbackTicks;
        boolean vulnerable = vulnerableTicks > 0
                && this.skillTick >= sheatheTick - vulnerableTicks
                && this.skillTick < sheatheTick;
        this.boss.setMirrorPreSheatheVulnerable(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo1Count, vulnerable, "combo1");
    }

    private boolean isFinalCombo(MirrorBossSkillConfig.Combo1 config, String combo) {
        if (config.comboEvents.isEmpty()) {
            return false;
        }
        String lastCombo = config.comboEvents.get(config.comboEvents.size() - 1).combo;
        return lastCombo != null && lastCombo.equals(combo);
    }

    private void finish(MirrorBossSkillConfig.Combo1 config, MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (target != null && target.isAlive()) {
            if (settings.playQuickSheathSoundOnRetreat) {
                SlashBladeCompat.playMirrorQuickSheathSound(this.boss);
            }
        }

        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo1.", this.boss.getUUID());
        }
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().combo1Count);
    }

    private void playCombo(String comboId) {
        ResourceLocation combo = parseComboId(comboId);
        if (combo != null) {
            SlashBladeCompat.playMirrorComboAnimation(this.boss, combo);
        }
    }

    private void spawnWarningRing(MirrorBossSkillConfig.Settings settings, int lifetimeTicks, String reason) {
        if (!settings.warningEnabled || lifetimeTicks <= 0) {
            return;
        }

        StarFantasyVfx.warningRing(this.boss, lifetimeTicks, settings.warningRadius, settings.warningHeight);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} spawned warning reason={} radius={} height={} lifetimeTicks={} entityId={}.",
                    this.boss.getUUID(), reason, settings.warningRadius, settings.warningHeight, lifetimeTicks, this.boss.getId());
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

    private record PendingSlashDamage(MirrorBossSkillConfig.SlashHitEvent hitEvent, int damageTick) {
    }

}
