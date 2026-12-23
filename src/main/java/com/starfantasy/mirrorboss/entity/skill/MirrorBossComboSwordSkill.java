package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.combat.StarFantasyTrueKillHelper;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.MirrorBossSkyBridge;
import com.starfantasy.mirrorboss.compat.MirrorBossOrbitalCannonScreenEffects;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossComboSwordFormationEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossLandingEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

public final class MirrorBossComboSwordSkill {
    private static final String NO_GRAVITY_REASON = "combo_sword";
    private static final double AREA_DAMAGE_HEIGHT_TOLERANCE = 3.0D;
    private static final double FINAL_DAMAGE_HEIGHT_TOLERANCE = 48.0D;
    private static final double GIANT_CLIENT_SOUND_RANGE = 128.0D;

    private final MirrorBossEntity boss;
    private boolean active;
    private int skillTick;
    private boolean anchorFrozen;
    private boolean finalStarted;
    private boolean b4Started;
    private boolean giantFallStarted;
    private boolean giantLanded;
    private boolean giantSecondExplosionDone;
    private Vec3 startPosition = Vec3.ZERO;
    private Vec3 currentAnchor = Vec3.ZERO;
    private Vec3 finalAnchor = Vec3.ZERO;
    private Vec3 finalBossPosition = Vec3.ZERO;
    private MirrorBossComboSwordFormationEntity outerRing;
    private MirrorBossComboSwordFormationEntity downRing1;
    private MirrorBossComboSwordFormationEntity downRing2;
    private MirrorBossComboSwordFormationEntity downRing3;
    private MirrorBossComboSwordFormationEntity giantSword;

    public MirrorBossComboSwordSkill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.resetRuntimeState(true);
    }

    public boolean start(MirrorBossSkillConfig.ComboSword config, MirrorBossSkillConfig.Settings settings,
                         String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword start rejected reason={} targetPresent={} sameLevel={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive(),
                        target != null && target.level() == this.boss.level());
            }
            return false;
        }

        this.resetRuntimeState(true);
        this.active = true;
        this.skillTick = 0;
        this.startPosition = this.boss.position();
        this.currentAnchor = this.groundedAnchorFor(target);
        this.refreshLocks(settings);
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.setMirrorWeaponHidden(true);
        this.boss.setMirrorFlightCenterStarActive(true);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.getNavigation().stop();
        this.playTakeoffShockwave(config, settings, this.startPosition);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo_sword by {} target={} anchor={} fadeTicks={} finalTick={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), this.currentAnchor,
                    config.fadeTicks, this.finishTick(config));
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.ComboSword config, MirrorBossSkillConfig.Settings settings) {
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            this.finishInterrupted(settings, "target_invalid");
            return;
        }

        this.refreshLocks(settings);
        this.boss.getNavigation().stop();
        this.boss.fallDistance = 0.0F;
        this.boss.setDeltaMovement(Vec3.ZERO);

        if (!this.anchorFrozen && this.skillTick <= this.freezeTick(config)) {
            this.currentAnchor = this.groundedAnchorFor(target);
        }

        if (this.skillTick <= config.fadeTicks) {
            this.tickTakeoff(config, settings, target);
        } else if (!this.finalStarted) {
            this.holdBossHiddenAt(target, config);
        }

        this.updateFormationAnchors();
        this.tickScript(config, settings, target);
        if (this.finalStarted && this.skillTick < this.finishTick(config)) {
            this.holdFinalBossPosition(settings, target);
        }

        if (!this.active) {
            return;
        }
        this.skillTick++;
    }

    private void tickScript(MirrorBossSkillConfig.ComboSword config,
                            MirrorBossSkillConfig.Settings settings,
                            ServerPlayer target) {
        if (this.skillTick == config.fadeTicks) {
            this.spawnOuterRing(config, settings, target);
        }
        if (this.skillTick == this.downRing1SpawnTick(config)) {
            this.spawnDownRing1(config, settings, target);
        }
        if (this.skillTick == this.downRing2SpawnTick(config)) {
            this.spawnDownRing2(config, settings, target);
        }
        if (this.skillTick == this.downRing3SpawnTick(config)) {
            this.spawnDownRing3(config, settings, target);
        }
        if (this.skillTick == this.freezeTick(config)) {
            this.freezeAnchorAndFormations(config, settings);
        }
        if (this.skillTick == this.outerLaunchTick(config)) {
            this.launchOuterRingAndDamageAnchor(config, settings, target);
        }
        if (this.skillTick == this.downRing1DropStartTick(config)) {
            this.startDownRingDrop(this.downRing1, target);
        }
        if (this.skillTick == this.downRing2DropStartTick(config)) {
            this.startDownRingDrop(this.downRing2, target);
        }
        if (this.skillTick == this.downRing3DropStartTick(config)) {
            this.startDownRingDrop(this.downRing3, target);
        }
        if (this.skillTick == this.downRing1ImpactTick(config)) {
            this.playDownRingImpact(this.downRing1, config, settings, target, "combo_sword_down_ring_1");
        }
        if (this.skillTick == this.downRing2ImpactTick(config)) {
            this.playDownRingImpact(this.downRing2, config, settings, target, "combo_sword_down_ring_2");
        }
        if (this.skillTick == this.downRing3ImpactTick(config)) {
            this.playDownRingImpact(this.downRing3, config, settings, target, "combo_sword_down_ring_3");
        }
        if (this.skillTick == this.finalStartTick(config)) {
            this.startFinalAttack(config, settings, target);
        }
        if (this.skillTick == this.b4StartTick(config)) {
            this.startAerialRaveB4(config, settings);
        }
        if (this.skillTick == this.giantFallStartTick(config)) {
            this.startGiantSwordFall(settings);
        }
        if (this.skillTick == this.giantLandTick(config)) {
            this.landGiantSword(config, settings);
        }
        if (this.skillTick == this.giantSecondExplosionTick(config)) {
            this.explodeGiantSword(config, settings);
        }
        if (this.skillTick >= this.finishTick(config)) {
            this.finish(config, settings, target);
        }
    }

    private void tickTakeoff(MirrorBossSkillConfig.ComboSword config,
                             MirrorBossSkillConfig.Settings settings,
                             ServerPlayer target) {
        double progress = Mth.clamp(this.skillTick / (double) Math.max(1, config.fadeTicks), 0.0D, 1.0D);
        Vec3 position = this.airPositionAbove(this.startPosition,
                Math.sin(progress * Math.PI * 0.5D) * config.takeoffHeight);
        this.moveBossForScriptedPosition(position);
        this.boss.faceMirrorTarget(target);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha((float) (1.0D - progress));
        this.boss.setMirrorWeaponHidden(true);
        this.boss.setMirrorFlightCenterStarActive(progress < 1.0D);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        if (progress >= 1.0D) {
            this.holdBossHiddenAt(target, config);
        }
        if (settings.debugLog && this.skillTick % 5 == 0) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword takeoff tick={} progress={} position={} alpha={}.",
                    this.boss.getUUID(), this.skillTick, progress, position, this.boss.getMirrorRenderAlpha());
        }
    }

    private void holdBossHidden() {
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
        this.boss.setMirrorRenderAlpha(0.0F);
        this.boss.setMirrorRenderHidden(true);
        this.boss.setMirrorWeaponHidden(true);
        this.boss.setMirrorFlightCenterStarActive(false);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.clearMirrorFlightRotation();
        this.boss.setDeltaMovement(Vec3.ZERO);
    }

    private void holdBossHiddenAt(ServerPlayer target, MirrorBossSkillConfig.ComboSword config) {
        this.holdBossHidden();
        this.moveBossForScriptedPosition(this.hiddenHoverPositionFor(target, config));
    }

    private void spawnOuterRing(MirrorBossSkillConfig.ComboSword config,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.outerRing = this.spawnFormation(this.currentAnchor,
                new MirrorBossComboSwordFormationEntity(this.boss.level()).configureAimRing(
                        config.outerSwordCount,
                        config.outerRadiusStart,
                        config.outerRadiusEnd,
                        config.outerExpandTicks,
                        config.outerYOffset,
                        config.outerAimYOffset,
                        degreesPerTick(config.outerRotationDegreesPerSecond, false),
                        config.outerLaunchSpeed,
                        config.outerLaunchLifetimeTicks,
                        (float) config.outerVisualScale,
                        this.boss.getRandom().nextInt(),
                        this.formationLifetimeFromNow(config, config.fadeTicks)
                ), settings, "outer");
        if (this.outerRing != null) {
            this.outerRing.bindVisualAnchor(target);
            this.playFormationSummonSound(target);
        }
    }

    private void spawnDownRing1(MirrorBossSkillConfig.ComboSword config,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.downRing1 = this.spawnDownRing(config.downRing1Count, config.downRing1Radius,
                config.downRing1YOffset, degreesPerTick(config.downRing1RotationDegreesPerSecond, true),
                config, settings, target, "down_1");
    }

    private void spawnDownRing2(MirrorBossSkillConfig.ComboSword config,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.downRing2 = this.spawnDownRing(config.downRing2Count, config.downRing2Radius,
                config.downRing2YOffset, degreesPerTick(config.downRing2RotationDegreesPerSecond, false),
                config, settings, target, "down_2");
    }

    private void spawnDownRing3(MirrorBossSkillConfig.ComboSword config,
                                MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        this.downRing3 = this.spawnDownRing(config.downRing3Count, config.downRing3Radius,
                config.downRing3YOffset, degreesPerTick(config.downRing3RotationDegreesPerSecond, true),
                config, settings, target, "down_3");
    }

    private MirrorBossComboSwordFormationEntity spawnDownRing(int count,
                                                             double radius,
                                                             double yOffset,
                                                             double rotationDegreesPerTick,
                                                             MirrorBossSkillConfig.ComboSword config,
                                                             MirrorBossSkillConfig.Settings settings,
                                                             ServerPlayer target,
                                                             String label) {
        MirrorBossComboSwordFormationEntity ring = this.spawnFormation(this.currentAnchor,
                new MirrorBossComboSwordFormationEntity(this.boss.level()).configureDownRing(
                        count,
                        radius,
                        config.downRingStartYOffset,
                        yOffset,
                        config.downRingRiseTicks,
                        config.downRingFadeInTicks,
                        rotationDegreesPerTick,
                        config.downRingDropTicks,
                        (float) config.downRingVisualScale,
                        this.boss.getRandom().nextInt(),
                        this.boss.getRandom().nextDouble() * 360.0D,
                        this.formationLifetimeFromNow(config, this.skillTick)
                ), settings, label);
        if (ring != null) {
            ring.bindVisualAnchor(target);
            this.playFormationSummonSound(target);
        }
        return ring;
    }

    private MirrorBossComboSwordFormationEntity spawnFormation(Vec3 anchor,
                                                              MirrorBossComboSwordFormationEntity formation,
                                                              MirrorBossSkillConfig.Settings settings,
                                                              String label) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return null;
        }
        formation.moveAnchor(anchor);
        boolean spawned = level.addFreshEntity(formation);
        if (spawned) {
            this.playFormationSpawnParticles(level, anchor.add(0.0D, 1.0D, 0.0D));
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword spawned formation label={} spawned={} anchor={} count={}.",
                    this.boss.getUUID(), label, spawned, anchor, formation.getSwordCount());
        }
        return spawned ? formation : null;
    }

    private void freezeAnchorAndFormations(MirrorBossSkillConfig.ComboSword config,
                                           MirrorBossSkillConfig.Settings settings) {
        this.anchorFrozen = true;
        this.freezeFormation(this.outerRing);
        this.freezeFormation(this.downRing1);
        this.freezeFormation(this.downRing2);
        this.freezeFormation(this.downRing3);
        StarFantasyVfx.redGroundWarningCircle(this.boss,
                this.currentAnchor,
                config.anchorWarningTicks,
                config.anchorWarningRadius);
        this.warnDownRingLandings(this.downRing1, this.downRing1ImpactTick(config), config);
        this.warnDownRingLandings(this.downRing2, this.downRing2ImpactTick(config), config);
        this.warnDownRingLandings(this.downRing3, this.downRing3ImpactTick(config), config);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword froze anchor={} warningTicks={} warningRadius={}.",
                    this.boss.getUUID(), this.currentAnchor, config.anchorWarningTicks, config.anchorWarningRadius);
        }
    }

    private void warnDownRingLandings(MirrorBossComboSwordFormationEntity ring, int impactTick,
                                      MirrorBossSkillConfig.ComboSword config) {
        if (ring == null || !ring.isAlive()) {
            return;
        }
        int ticksUntilDrop = Math.max(0, impactTick - config.downRingDropTicks - this.skillTick);
        for (int index = 0; index < ring.getSwordCount(); index++) {
            Vec3 sword = ring.projectedFrozenSwordPosition(index, ticksUntilDrop);
            StarFantasyVfx.redGroundWarningCircle(this.boss,
                    new Vec3(sword.x, this.currentAnchor.y, sword.z),
                    Math.max(1, impactTick - this.skillTick), config.downRingDamageRadius);
        }
    }

    private void launchOuterRingAndDamageAnchor(MirrorBossSkillConfig.ComboSword config,
                                                MirrorBossSkillConfig.Settings settings,
                                                ServerPlayer target) {
        boolean launched = false;
        if (this.outerRing != null && this.outerRing.isAlive()) {
            this.outerRing.launchVisual();
            launched = true;
        }
        if (launched) {
            this.playFormationShotSound(target);
        }
        int damaged = this.applyGroundCylinderDamage(this.currentAnchor, config.anchorWarningRadius,
                config.anchorWarningHitHeight, config.anchorWarningDamage, settings, "combo_sword_anchor_wave");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword launched outer ring anchor={} damaged={}.",
                    this.boss.getUUID(), this.currentAnchor, damaged);
        }
    }

    private void startDownRingDrop(MirrorBossComboSwordFormationEntity ring, ServerPlayer target) {
        if (ring != null && ring.isAlive()) {
            ring.startDrop();
            this.playFormationShotSound(target);
        }
    }

    private void playDownRingImpact(MirrorBossComboSwordFormationEntity ring,
                                    MirrorBossSkillConfig.ComboSword config,
                                    MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target,
                                    String label) {
        if (ring == null || !ring.isAlive()) {
            return;
        }
        Set<Integer> damagedTargets = new HashSet<>();
        int damaged = 0;
        double maxDistance = 0.0D;
        for (int index = 0; index < ring.getSwordCount(); index++) {
            Vec3 swordPosition = ring.swordWorldPosition(index);
            Vec3 impact = new Vec3(swordPosition.x, this.currentAnchor.y, swordPosition.z);
            MirrorBossLandingEffects.playGroundSlamShockwave(this.boss, impact,
                    Math.max(1.0D, config.downRingDamageRadius));
            maxDistance = Math.max(maxDistance, impact.subtract(this.currentAnchor).horizontalDistance());
            damaged += this.applyCircleDamage(impact, config.downRingDamageRadius, AREA_DAMAGE_HEIGHT_TOLERANCE,
                    config.downRingDamage, false, settings, label, damagedTargets);
        }
        StarFantasyVfx.areaShake(this.boss, this.currentAnchor,
                Math.max(18.0D, maxDistance + config.downRingDamageRadius + 6.0D), 5, 1.0F);
        if (target != null) {
            StarFantasyVfx.stomp(this.boss, target.position(), 1.0F, 1.0F);
        }
        ring.startFade(config.downRingFadeTicks);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword down ring impact label={} count={} damaged={}.",
                    this.boss.getUUID(), label, ring.getSwordCount(), damaged);
        }
    }

    private void startFinalAttack(MirrorBossSkillConfig.ComboSword config,
                                  MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        this.finalStarted = true;
        this.finalAnchor = this.groundedAnchorFor(target);
        this.finalBossPosition = this.finalBossPositionFor(target, config);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.setMirrorWeaponHidden(false);
        this.boss.setMirrorFlightCenterStarActive(false);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        SlashBladeCompat.ensureBladeEquipped(this.boss);
        this.moveBossForScriptedPosition(this.finalBossPosition);
        this.lockFacingToTarget(target, settings, "final_b3");
        this.playCombo(config.aerialRaveB3Combo);
        StarFantasyVfx.purpleGroundWarningCircle(this.boss,
                this.finalAnchor,
                config.finalWarningTicks,
                config.finalWarningRadius);
        this.spawnGiantSword(config, settings);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword final attack started anchor={} bossPos={} b3={} warningTicks={} warningRadius={}.",
                    this.boss.getUUID(), this.finalAnchor, this.finalBossPosition, config.aerialRaveB3Combo,
                    config.finalWarningTicks, config.finalWarningRadius);
        }
    }

    private void spawnGiantSword(MirrorBossSkillConfig.ComboSword config,
                                 MirrorBossSkillConfig.Settings settings) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        MirrorBossComboSwordFormationEntity sword = new MirrorBossComboSwordFormationEntity(this.boss.level())
                .configureGiantXDrive(
                        config.giantSwordCount,
                        this.finalBossPosition.x - this.finalAnchor.x,
                        config.giantSwordYOffset,
                        this.finalBossPosition.z - this.finalAnchor.z,
                        config.giantSwordSideSpacing,
                        config.giantSwordLandingSideSpacing,
                        config.giantSwordGrowTicks,
                        config.giantSwordFallTicks,
                        (float) config.giantSwordScaleStart,
                        (float) config.giantSwordScaleEnd,
                        MirrorBossOrbitalCannonTuning.current().colorBlue(),
                        config.giantSwordGrowTicks + config.giantSwordFallDelayAfterB4Ticks
                                + config.giantSwordFallTicks + config.finalSecondWarningTicks
                                + config.giantSwordFadeTicks + 60
                );
        sword.moveAnchor(this.finalAnchor);
        boolean spawned = level.addFreshEntity(sword);
        this.giantSword = spawned ? sword : null;
        if (spawned) {
            this.playClientLightningAround(level, this.finalAnchor);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword giant sword spawned={} anchor={} yOffset={} scaleEnd={}.",
                    this.boss.getUUID(), spawned, this.finalAnchor, config.giantSwordYOffset,
                    config.giantSwordScaleEnd);
        }
    }

    private void startAerialRaveB4(MirrorBossSkillConfig.ComboSword config,
                                   MirrorBossSkillConfig.Settings settings) {
        if (this.b4Started) {
            return;
        }
        this.b4Started = true;
        this.playCombo(config.aerialRaveB4Combo);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword b4 started combo={} tick={}.",
                    this.boss.getUUID(), config.aerialRaveB4Combo, this.skillTick);
        }
    }

    private void startGiantSwordFall(MirrorBossSkillConfig.Settings settings) {
        if (this.giantFallStarted) {
            return;
        }
        this.giantFallStarted = true;
        if (this.giantSword != null && this.giantSword.isAlive()) {
            this.giantSword.startFall();
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword giant sword fall started tick={}.",
                    this.boss.getUUID(), this.skillTick);
        }
    }

    private void landGiantSword(MirrorBossSkillConfig.ComboSword config,
                                MirrorBossSkillConfig.Settings settings) {
        if (this.giantLanded) {
            return;
        }
        this.giantLanded = true;
        MirrorBossLandingEffects.play(this.boss, config, this.finalAnchor);
        int damaged = this.applyCircleDamage(this.finalAnchor, config.finalWarningRadius,
                FINAL_DAMAGE_HEIGHT_TOLERANCE, config.finalSlamDamage, true, settings,
                "combo_sword_giant_slam", null);
        StarFantasyVfx.purpleGroundWarningCircle(this.boss,
                this.finalAnchor,
                config.finalSecondWarningTicks,
                config.finalSecondWarningRadius);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword giant sword landed anchor={} damaged={} secondWarningTicks={} secondWarningRadius={}.",
                    this.boss.getUUID(), this.finalAnchor, damaged, config.finalSecondWarningTicks,
                    config.finalSecondWarningRadius);
        }
    }

    private void explodeGiantSword(MirrorBossSkillConfig.ComboSword config,
                                   MirrorBossSkillConfig.Settings settings) {
        if (this.giantSecondExplosionDone) {
            return;
        }
        this.giantSecondExplosionDone = true;
        int damaged = this.executeFinalExplosion(config);
        if (this.boss.level() instanceof ServerLevel level) {
            MirrorBossSkyBridge.showBossSky(this.boss, MirrorBossSkyBridge.SKY_BLOOD_MOON);
            this.playClientLightningAround(level, this.finalAnchor);
            MirrorBossOrbitalCannonScreenEffects.playImpact(level, this.finalAnchor, config.effectRange);
            int shakeHoldTicks = Math.min(40, config.shakeTicks);
            int shakeFadeTicks = Math.max(0, config.shakeTicks - shakeHoldTicks);
            StarFantasyVfx.areaImpactShake(this.boss, this.finalAnchor, config.effectRange,
                    0, shakeHoldTicks, shakeFadeTicks,
                    (float) config.shakeAmplitude);
            if (config.finalScreenShakeTicks > 0) {
                StarFantasyVfx.areaShake(this.boss, this.finalAnchor, config.finalScreenShakeRadius,
                        config.finalScreenShakeTicks, (float) config.finalScreenShakeIntensity);
            }
            level.playSound(null, this.finalAnchor.x, this.finalAnchor.y + 1.0D, this.finalAnchor.z,
                    StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            StarFantasyVfx.finalExplosion(level, this.finalAnchor, 0x9DEBFF, 0.76F,
                    config.finalExplosionBurstScale, true, config.finalExplosionBurstLifetime);
        }
        if (this.giantSword != null && this.giantSword.isAlive()) {
            this.giantSword.startFade(config.giantSwordFadeTicks);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword giant sword second explosion anchor={} damaged={} fadeTicks={}.",
                    this.boss.getUUID(), this.finalAnchor, damaged, config.giantSwordFadeTicks);
        }
    }

    private int executeFinalExplosion(MirrorBossSkillConfig.ComboSword config) {
        if (!(this.boss.level() instanceof ServerLevel level) || config.finalSecondWarningRadius <= 0.0D) {
            return 0;
        }
        double radius = config.finalSecondWarningRadius;
        AABB bounds = new AABB(this.finalAnchor, this.finalAnchor)
                .inflate(radius, FINAL_DAMAGE_HEIGHT_TOLERANCE, radius);
        int killed = 0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative())) {
            if (!this.intersectsHorizontalCircle(player, this.finalAnchor, radius)
                    || Math.abs(player.getY() - this.finalAnchor.y) > FINAL_DAMAGE_HEIGHT_TOLERANCE) {
                continue;
            }
            if (StarFantasyTrueKillHelper.trueKillPlayer(player,
                    "combo_sword_giant_second_explosion")) {
                killed++;
            }
        }
        return killed;
    }

    private void playFormationSpawnParticles(ServerLevel level, Vec3 position) {
        level.sendParticles(ParticleTypes.CRIT,
                position.x, position.y, position.z,
                16,
                0.5D, 0.5D, 0.5D,
                0.25D);
    }

    private void playFormationSummonSound(ServerPlayer target) {
        this.playWorldSoundAtTarget(target, StarFantasyBossSoundRegistry.SWORD_SUMMON.get(), 1.0F, 1.0F);
    }

    private void playFormationShotSound(ServerPlayer target) {
        this.playWorldSoundAtTarget(target, StarFantasyBossSoundRegistry.SWORD_SHOT.get(), 1.0F, 1.0F);
    }

    private void playWorldSoundAtTarget(ServerPlayer target, SoundEvent sound, float volume, float pitch) {
        if (sound == null || !(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                sound, SoundSource.HOSTILE, volume, pitch);
    }

    private void playClientLightningAround(ServerLevel level, Vec3 center) {
        this.playNotifySoundAround(level, center, StarFantasyBossSoundRegistry.LIGHTNING_BOLT.get(), 1.0F, 1.0F);
    }

    private void playNotifySoundAround(ServerLevel level, Vec3 center, SoundEvent sound, float volume, float pitch) {
        if (sound == null) {
            return;
        }
        AABB bounds = new AABB(center, center).inflate(GIANT_CLIENT_SOUND_RANGE);
        double rangeSqr = GIANT_CLIENT_SOUND_RANGE * GIANT_CLIENT_SOUND_RANGE;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator()
                        && player.position().distanceToSqr(center) <= rangeSqr)) {
            player.playNotifySound(sound, SoundSource.HOSTILE, volume, pitch);
        }
    }

    private void holdFinalBossPosition(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (this.finalBossPosition == Vec3.ZERO) {
            return;
        }
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
        this.moveBossForScriptedPosition(this.finalBossPosition);
        this.lockFacingToTarget(target, settings, "final_hold");
    }

    private void updateFormationAnchors() {
        if (this.anchorFrozen || this.currentAnchor == Vec3.ZERO) {
            return;
        }
        this.moveFormation(this.outerRing, this.currentAnchor);
        this.moveFormation(this.downRing1, this.currentAnchor);
        this.moveFormation(this.downRing2, this.currentAnchor);
        this.moveFormation(this.downRing3, this.currentAnchor);
    }

    private void moveFormation(MirrorBossComboSwordFormationEntity formation, Vec3 anchor) {
        if (formation != null && formation.isAlive()) {
            formation.moveAnchor(anchor);
        }
    }

    private void freezeFormation(MirrorBossComboSwordFormationEntity formation) {
        if (formation != null && formation.isAlive()) {
            formation.moveAnchor(this.currentAnchor);
            formation.freezeFormation();
        }
    }

    private int applyGroundCylinderDamage(Vec3 center,
                                          double radius,
                                          double height,
                                          double damage,
                                          MirrorBossSkillConfig.Settings settings,
                                          String label) {
        if (!(this.boss.level() instanceof ServerLevel level) || damage <= 0.0D || radius <= 0.0D) {
            return 0;
        }
        double clampedHeight = Math.max(0.05D, height);
        AABB bounds = new AABB(center.x - radius, center.y, center.z - radius,
                center.x + radius, center.y + clampedHeight, center.z + radius);
        int damaged = 0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative())) {
            if (!this.intersectsHorizontalCircle(player, center, radius)
                    || player.getBoundingBox().minY > center.y + clampedHeight
                    || player.getBoundingBox().maxY < center.y) {
                continue;
            }
            if (SlashBladeCompat.applyMirrorRearDamage(this.boss, player, damage,
                    0.0D, 0.0D, settings, settings.debugLog, label)) {
                damaged++;
            }
        }
        return damaged;
    }

    private int applyCircleDamage(Vec3 center,
                                  double radius,
                                  double heightTolerance,
                                  double damage,
                                  boolean voidDamage,
                                  MirrorBossSkillConfig.Settings settings,
                                  String label,
                                  Set<Integer> alreadyDamaged) {
        if (!(this.boss.level() instanceof ServerLevel level) || damage <= 0.0D || radius <= 0.0D) {
            return 0;
        }
        double vertical = Math.max(0.0D, heightTolerance);
        AABB bounds = new AABB(center, center).inflate(radius, vertical, radius);
        int damaged = 0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator() && !player.isCreative())) {
            if (alreadyDamaged != null && alreadyDamaged.contains(player.getId())) {
                continue;
            }
            if (!this.intersectsHorizontalCircle(player, center, radius)
                    || Math.abs(player.getY() - center.y) > vertical) {
                continue;
            }
            boolean hurt = voidDamage
                    ? SlashBladeCompat.applyMirrorDirectVoidDamage(this.boss, player, damage,
                    settings, settings.debugLog, label)
                    : SlashBladeCompat.applyMirrorRearDamage(this.boss, player, damage,
                    0.0D, 0.0D, settings, settings.debugLog, label);
            if (hurt) {
                damaged++;
                if (alreadyDamaged != null) {
                    alreadyDamaged.add(player.getId());
                }
            }
        }
        return damaged;
    }

    private boolean intersectsHorizontalCircle(ServerPlayer player, Vec3 center, double radius) {
        AABB box = player.getBoundingBox();
        double closestX = Mth.clamp(center.x, box.minX, box.maxX);
        double closestZ = Mth.clamp(center.z, box.minZ, box.maxZ);
        double dx = closestX - center.x;
        double dz = closestZ - center.z;
        return dx * dx + dz * dz <= radius * radius;
    }

    private void playTakeoffShockwave(MirrorBossSkillConfig.ComboSword config,
                                      MirrorBossSkillConfig.Settings settings,
                                      Vec3 center) {
        if (!config.takeoffShockwaveEnabled || config.takeoffShockwaveRadius <= 0.0D
                || !(this.boss.level() instanceof ServerLevel level)) {
            return;
        }

        int affectedPlayers = this.pushPlayersInTakeoffShockwave(level, center, config.takeoffShockwaveRadius);
        if (config.takeoffShockwaveDurationTicks > 0) {
            StarFantasyVfx.horizontalRoarWave(this.boss,
                    new Vec3(center.x, center.y + 0.03D, center.z),
                    0.35D,
                    config.takeoffShockwaveDurationTicks,
                    config.takeoffShockwaveRadius);
        }
        float pitch = 0.78F + this.boss.getRandom().nextFloat() * 0.08F;
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.HOSTILE,
                1.9F,
                pitch);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword takeoff shockwave center={} radius={} affectedPlayers={} durationTicks={}.",
                    this.boss.getUUID(), center, config.takeoffShockwaveRadius, affectedPlayers,
                    config.takeoffShockwaveDurationTicks);
        }
    }

    private int pushPlayersInTakeoffShockwave(ServerLevel level, Vec3 center, double radius) {
        double radiusSqr = radius * radius;
        AABB bounds = new AABB(center, center).inflate(radius);
        int affected = 0;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator())) {
            if (player.position().distanceToSqr(center) > radiusSqr) {
                continue;
            }
            Vec3 away = player.position().subtract(center);
            Vec3 horizontalAway = new Vec3(away.x, 0.0D, away.z);
            if (horizontalAway.lengthSqr() < 1.0E-4D) {
                horizontalAway = Vec3.directionFromRotation(0.0F, this.boss.getYRot());
            }
            if (horizontalAway.lengthSqr() < 1.0E-4D) {
                horizontalAway = new Vec3(0.0D, 0.0D, 1.0D);
            }

            Vec3 push = horizontalAway.normalize()
                    .scale(MirrorBossEntity.JUST_GUARD_DIRECT_PLAYER_PUSH_HORIZONTAL)
                    .add(0.0D, MirrorBossEntity.JUST_GUARD_DIRECT_PLAYER_PUSH_UPWARD, 0.0D);
            player.setDeltaMovement(push);
            player.fallDistance = 0.0F;
            player.setOnGround(false);
            player.hasImpulse = true;
            player.hurtMarked = true;
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            affected++;
        }
        return affected;
    }

    private Vec3 finalBossPositionFor(ServerPlayer target, MirrorBossSkillConfig.ComboSword config) {
        Vec3 viewForward = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (viewForward.lengthSqr() < 1.0E-4D) {
            viewForward = Vec3.directionFromRotation(0.0F, target.getYRot());
        }
        if (viewForward.lengthSqr() < 1.0E-4D) {
            viewForward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 offset = viewForward.normalize().scale(config.finalTeleportDistance);
        return this.clampedAirPosition(new Vec3(
                this.finalAnchor.x + offset.x,
                this.finalAnchor.y + config.finalTeleportHeight,
                this.finalAnchor.z + offset.z
        ));
    }

    private Vec3 hiddenHoverPositionFor(ServerPlayer target, MirrorBossSkillConfig.ComboSword config) {
        return this.clampedAirPosition(new Vec3(
                target.getX(),
                target.getY() + config.takeoffHeight,
                target.getZ()
        ));
    }

    private Vec3 groundedAnchorFor(ServerPlayer target) {
        return MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss,
                target.getX(),
                target.getY() + 4.0D,
                target.getZ()
        );
    }

    private Vec3 airPositionAbove(Vec3 base, double height) {
        return this.clampedAirPosition(new Vec3(base.x, base.y + height, base.z));
    }

    private Vec3 clampedAirPosition(Vec3 position) {
        double minY = this.boss.level().getMinBuildHeight() + 0.5D;
        double maxY = this.boss.level().getMaxBuildHeight() - this.boss.getBbHeight() - 1.0D;
        return new Vec3(position.x, Mth.clamp(position.y, minY, maxY), position.z);
    }

    private void moveBossForScriptedPosition(Vec3 position) {
        Vec3 clamped = this.clampedAirPosition(position);
        this.boss.teleportTo(clamped.x, clamped.y, clamped.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.boss.setOnGround(false);
        this.syncBossPositionAndMotion();
    }

    private void syncBossPositionAndMotion() {
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundSetEntityMotionPacket(this.boss));
        }
    }

    private void lockFacingToTarget(ServerPlayer target, MirrorBossSkillConfig.Settings settings, String reason) {
        Vec3 horizontalDelta = new Vec3(target.getX() - this.boss.getX(), 0.0D, target.getZ() - this.boss.getZ());
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontalDelta);
        if (yaw == null) {
            return;
        }
        this.boss.faceMirrorYaw(yaw, "combo_sword:" + reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword locked facing reason={} yaw={}.",
                    this.boss.getUUID(), reason, yaw);
        }
    }

    private void refreshLocks(MirrorBossSkillConfig.Settings settings) {
        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.lockMirrorSpecialInvulnerability(settings.actionLockRefreshTicks + 2);
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
    }

    private void finishInterrupted(MirrorBossSkillConfig.Settings settings, String reason) {
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_sword interrupted reason={} tick={}.",
                    this.boss.getUUID(), reason, this.skillTick);
        }
        this.resetRuntimeState(true);
        this.boss.finishMirrorSkillRuntime();
    }

    private void finish(MirrorBossSkillConfig.ComboSword config,
                        MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target) {
        SlashBladeCompat.resetMirrorCombo(this.boss);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo_sword tick={} target={}.",
                    this.boss.getUUID(), this.skillTick,
                    target == null ? "none" : target.getGameProfile().getName());
        }
        this.resetRuntimeState(false);
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().comboFlyCount);
    }

    private void resetRuntimeState(boolean discardVisuals) {
        if (discardVisuals) {
            this.discardVisuals();
        }
        this.active = false;
        this.skillTick = 0;
        this.anchorFrozen = false;
        this.finalStarted = false;
        this.b4Started = false;
        this.giantFallStarted = false;
        this.giantLanded = false;
        this.giantSecondExplosionDone = false;
        this.startPosition = Vec3.ZERO;
        this.currentAnchor = Vec3.ZERO;
        this.finalAnchor = Vec3.ZERO;
        this.finalBossPosition = Vec3.ZERO;
        this.outerRing = null;
        this.downRing1 = null;
        this.downRing2 = null;
        this.downRing3 = null;
        this.giantSword = null;
        this.boss.setMirrorFlightCenterStarActive(false);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.clearMirrorFlightRotation();
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.setMirrorWeaponHidden(false);
        this.boss.setMirrorNoPhysics(false);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.clearMirrorSpecialInvulnerability();
        this.boss.setDeltaMovement(Vec3.ZERO);
        SlashBladeCompat.ensureBladeEquipped(this.boss);
    }

    private void discardVisuals() {
        this.discardFormation(this.outerRing);
        this.discardFormation(this.downRing1);
        this.discardFormation(this.downRing2);
        this.discardFormation(this.downRing3);
        this.discardFormation(this.giantSword);
    }

    private void discardFormation(MirrorBossComboSwordFormationEntity formation) {
        if (formation != null && formation.isAlive()) {
            formation.discard();
        }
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

    private int downRing1SpawnTick(MirrorBossSkillConfig.ComboSword config) {
        return config.fadeTicks + config.outerExpandTicks;
    }

    private int downRing2SpawnTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing1SpawnTick(config) + config.downRingRiseTicks;
    }

    private int downRing3SpawnTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing2SpawnTick(config) + config.downRingRiseTicks;
    }

    private int freezeTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing3SpawnTick(config) + config.downRingRiseTicks + config.downRingHoldTicks;
    }

    private int outerLaunchTick(MirrorBossSkillConfig.ComboSword config) {
        return this.freezeTick(config) + config.anchorWarningTicks;
    }

    private int downRing1DropStartTick(MirrorBossSkillConfig.ComboSword config) {
        return this.outerLaunchTick(config) + config.downRingDropDelayAfterOuterLaunchTicks;
    }

    private int downRing2DropStartTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing1DropStartTick(config) + config.downRingDropIntervalTicks;
    }

    private int downRing3DropStartTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing2DropStartTick(config) + config.downRingDropIntervalTicks;
    }

    private int downRing1ImpactTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing1DropStartTick(config) + config.downRingDropTicks;
    }

    private int downRing2ImpactTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing2DropStartTick(config) + config.downRingDropTicks;
    }

    private int downRing3ImpactTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing3DropStartTick(config) + config.downRingDropTicks;
    }

    private int finalStartTick(MirrorBossSkillConfig.ComboSword config) {
        return this.downRing3ImpactTick(config);
    }

    private int b4StartTick(MirrorBossSkillConfig.ComboSword config) {
        return this.finalStartTick(config) + config.giantSwordGrowTicks;
    }

    private int giantFallStartTick(MirrorBossSkillConfig.ComboSword config) {
        return this.b4StartTick(config) + config.giantSwordFallDelayAfterB4Ticks;
    }

    private int giantLandTick(MirrorBossSkillConfig.ComboSword config) {
        return this.giantFallStartTick(config) + config.giantSwordFallTicks;
    }

    private int giantSecondExplosionTick(MirrorBossSkillConfig.ComboSword config) {
        return this.giantLandTick(config) + config.finalSecondWarningTicks;
    }

    private int finishTick(MirrorBossSkillConfig.ComboSword config) {
        return this.b4StartTick(config) + config.finishAfterB4Ticks;
    }

    private int formationLifetimeFromNow(MirrorBossSkillConfig.ComboSword config, int spawnTick) {
        return Math.max(40, this.finishTick(config) + config.giantSwordFadeTicks + 40 - spawnTick);
    }

    private static double degreesPerTick(double degreesPerSecond, boolean clockwise) {
        double value = Math.max(0.0D, degreesPerSecond) / 20.0D;
        return clockwise ? -value : value;
    }

}
