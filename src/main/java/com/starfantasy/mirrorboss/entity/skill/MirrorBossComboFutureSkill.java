package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.compat.MirrorBossSkyBridge;
import com.starfantasy.mirrorboss.compat.MirrorBossOrbitalCannonScreenEffects;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossBlackHoleRiftEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossShockwaveRingEntity;
import com.starfantasy.mirrorboss.network.MirrorBossNetwork;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossParticleRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import com.starfantasy.library.posture.GuardProbeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class MirrorBossComboFutureSkill {
    private static final String NO_GRAVITY_REASON = "combo_future";
    private static final int FINAL_POSITION_SYNC_TICKS = 8;
    private static final int SHADOW_NEXT_SPAWN_GAP_TICKS = 1;
    private static final double[] SHADOW_FAN_POINT_FACTORS = {-1.0D, -0.5D, 0.0D, 0.5D, 1.0D};
    private static final int[] SHADOW_FAN_SLOT_ORDER = {0, 3, 1, 4, 2};
    private static final int FUTURE_TIP_FADE_TICKS = 10;
    private static final String FUTURE_TIP_ROUND_1 = "tip.starfantasy_bosses.combo_future.round1";
    private static final String FUTURE_TIP_ROUND_2 = "tip.starfantasy_bosses.combo_future.round2";
    private static final String FUTURE_PROPHECY_KEY = "message.starfantasy_bosses.combo_future.prophecy";
    private static final int ROUND_BLACK_HOLE_APPEAR_TICKS = 20;
    private static final int ROUND_TWO_PRE_BLACK_HOLE_TICKS = 30;
    private static final int ROUND_SCRIPT_TICKS = 110;
    private static final int ROUND_BLACK_HOLE_SHRINK_START_TICK = 85;
    private static final int ROUND_BLACK_HOLE_SHRINK_TICKS = 20;
    private static final int ROUND_BLACK_HOLE_EXPLOSION_TICK = 105;
    private static final float ROUND_BLACK_HOLE_SIZE = 8.0F;
    private static final float ROUND_BLACK_HOLE_SHRINK_TARGET_SCALE = 0.1F;
    private static final double ROUND_BLACK_HOLE_DISTANCE = 15.0D;
    private static final double ROUND_BLACK_HOLE_Y_OFFSET = 6.0D;
    private static final int SCRIPTED_SHADOW_AFTERIMAGE_COUNT = 2;
    private static final int SCRIPTED_SHADOW_FADE_TICKS = 10;
    private static final int SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS = 10;
    private static final int SCRIPTED_SHADOW_FAST_SLIDE_TICKS = 5;
    private static final int SCRIPTED_SHADOW_DASH_TICKS = 10;
    private static final double SCRIPTED_SHADOW_DIRECT_DAMAGE = 10.0D;
    private static final double SCRIPTED_SHADOW_SLAM_RADIUS = 3.0D;
    private static final int DEATH_EXPLOSION_PARTICLE_COUNT = 1000;
    private static final double DEATH_EXPLOSION_PARTICLE_SPEED = 1.0D;
    private static final double DEATH_EXPLOSION_SHAKE_RADIUS = 36.0D;
    private static final int DEATH_EXPLOSION_SHAKE_TICKS = 16;
    private static final float DEATH_EXPLOSION_SHAKE_INTENSITY = 1.3F;
    private static final int FINAL_CHROMATIC_TICKS = 60;
    private static final int FINAL_COUNTER_LAUNCH_TICKS = 20;
    private static final double FINAL_COUNTER_LAUNCH_DISTANCE = 15.0D;
    private static final double FINAL_COUNTER_LAUNCH_HEIGHT = 3.0D;
    private static final int SECOND_ROUND_EXTRA_DELAY_TICKS = 15;
    private static final double PHASE_FOUR_SOUND_RANGE = 128.0D;
    private static final ResourceLocation TRANSCEND_DESTINY_ADVANCEMENT =
            StarFantasyMirrorBossMod.id("combo_future_destiny");

    private enum Phase {
        NONE,
        FADE_OUT,
        ROUND_WARMUP,
        ROUND_SCRIPT,
        SHADOW_PREPARE,
        SHADOW_GAP,
        SHADOW_ATTACK,
        BETWEEN_ROUNDS,
        FINAL_CHARGE,
        FINAL_RECOVERY
    }

    private enum ScriptedShadowKind {
        COMBO_C,
        SLAM,
        DASH,
        A5EX
    }

    private enum FutureResponse {
        NONE,
        DEFLECT,
        EVADE
    }

    private enum EvadeInputType {
        JUMP
    }

    private final MirrorBossEntity boss;
    private final List<MirrorBossFutureShadowEntity> spawnedShadows = new ArrayList<>();
    private final List<ActiveShadowAttack> activeShadowAttacks = new ArrayList<>();
    private final List<PendingShadowHit> pendingShadowHits = new ArrayList<>();
    private final List<ScriptedShadowAttack> scriptedShadowAttacks = new ArrayList<>();
    private final FutureResponse[] firstRoundResponses = new FutureResponse[5];
    private boolean active;
    private int runtimeRevision;
    private Phase phase = Phase.NONE;
    private int skillTick;
    private int phaseTick;
    private int roundIndex;
    private int slotIndex;
    private int currentAttackFinishTick;
    private int finalPositionSyncTicks;
    private int interRoundShockSent;
    private int pendingRoundIndex;
    private int pendingShadowRoundIndex;
    private int pendingShadowSlotIndex;
    private boolean barrierOpen;
    private boolean firstRoundPunishTriggered;
    private boolean currentShadowAttackComboStarted;
    private boolean currentShadowDashStarted;
    private boolean currentShadowEvaded;
    private boolean currentShadowWrongAttack;
    private boolean finalMechanicFailed;
    private boolean finalCounterSucceeded;
    private boolean targetMarkedForFreeze;
    private boolean targetFrozen;
    private boolean finalExplosionDone;
    private boolean roundBlackHoleSpawned;
    private boolean roundBlackHoleExploded;
    private int finalCounterLaunchTick;
    private int roundWarmupPreBlackHoleTicks;
    private int roundWarmupIndex;
    private UUID targetUuid;
    private ResourceKey<Level> startDimension;
    private Vec3 startPosition = Vec3.ZERO;
    private Vec3 frozenPosition = Vec3.ZERO;
    private static final int FINAL_SCREEN_RETURN_TICKS = 40;
    private java.util.UUID finalScreenEffectId;
    private Vec3 finalSlashCenter;
    private Vec3 finalCounterLaunchStart = Vec3.ZERO;
    private Vec3 finalCounterLaunchEnd = Vec3.ZERO;
    private Vec3 currentBlackHoleCenter = Vec3.ZERO;
    private MirrorBossBlackHoleRiftEntity currentBlackHole;
    private MirrorBossFutureShadowEntity currentShadow;
    private final List<ShadowDash> activeShadowDashes = new ArrayList<>();

    public MirrorBossComboFutureSkill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.runtimeRevision++;
        if (this.boss.level() instanceof ServerLevel level) {
            MirrorBossOrbitalCannonScreenEffects.clear(level, this.finalScreenEffectId);
        }
        this.finalScreenEffectId = null;
        this.closeBarrierToStoredTarget(MirrorBossSkillConfig.comboFuture());
        this.clearFutureTipToStoredTarget();
        this.releaseFrozenTarget();
        this.discardAllShadows();
        this.activeShadowAttacks.clear();
        this.pendingShadowHits.clear();
        this.activeShadowDashes.clear();
        this.scriptedShadowAttacks.clear();
        this.discardCurrentBlackHole();
        for (int i = 0; i < this.firstRoundResponses.length; i++) {
            this.firstRoundResponses[i] = FutureResponse.NONE;
        }
        this.active = false;
        this.phase = Phase.NONE;
        this.skillTick = 0;
        this.phaseTick = 0;
        this.roundIndex = 0;
        this.slotIndex = 0;
        this.currentAttackFinishTick = 0;
        this.finalPositionSyncTicks = 0;
        this.interRoundShockSent = 0;
        this.pendingRoundIndex = 0;
        this.pendingShadowRoundIndex = 0;
        this.pendingShadowSlotIndex = 0;
        this.barrierOpen = false;
        this.firstRoundPunishTriggered = false;
        this.currentShadowAttackComboStarted = false;
        this.currentShadowDashStarted = false;
        this.currentShadowEvaded = false;
        this.currentShadowWrongAttack = false;
        this.finalMechanicFailed = false;
        this.finalCounterSucceeded = false;
        this.targetMarkedForFreeze = false;
        this.targetFrozen = false;
        this.finalExplosionDone = false;
        this.roundBlackHoleSpawned = false;
        this.roundBlackHoleExploded = false;
        this.finalCounterLaunchTick = 0;
        this.roundWarmupPreBlackHoleTicks = 0;
        this.roundWarmupIndex = 0;
        this.targetUuid = null;
        this.startDimension = null;
        this.startPosition = Vec3.ZERO;
        this.frozenPosition = Vec3.ZERO;
        this.finalSlashCenter = null;
        this.finalCounterLaunchStart = Vec3.ZERO;
        this.finalCounterLaunchEnd = Vec3.ZERO;
        this.currentBlackHoleCenter = Vec3.ZERO;
        this.currentShadow = null;
        this.boss.setMirrorFinaleSkillActiveForMusic(false);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.setMirrorWeaponHidden(false);
        this.boss.setMirrorNoPhysics(false);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.clearMirrorSpecialInvulnerability();
        this.boss.clearMirrorFlightRotation();
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.setDeltaMovement(Vec3.ZERO);
    }

    public boolean start(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                         String reason) {
        if (!config.enabled || this.active) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future start rejected reason={} enabled={} active={}.",
                        this.boss.getUUID(), reason, config.enabled, this.active);
            }
            return false;
        }

        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future start rejected reason={} targetPresent={} sameLevel={}.",
                        this.boss.getUUID(), reason, target != null && target.isAlive(),
                        target != null && target.level() == this.boss.level());
            }
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.phase = Phase.FADE_OUT;
        this.skillTick = 0;
        this.phaseTick = 0;
        this.targetUuid = target.getUUID();
        this.startDimension = this.boss.level().dimension();
        this.startPosition = this.boss.position();
        this.boss.setForcedMirrorSkill("combo_future");
        this.boss.setMirrorPhase(4);
        this.boss.setMirrorFinaleSkillActiveForMusic(true);
        this.playPhaseFourOpeningSound();

        this.refreshLocks(settings);
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
        this.boss.setMirrorWeaponHidden(true);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.faceMirrorTarget(target);
        this.openBarrier(target, config);
        MirrorBossSkyBridge.showBossSky(this.boss, MirrorBossSkyBridge.SKY_STARFIELD);
        this.playTakeoffShockwave(config, settings, this.startPosition);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} started combo_future by {} target={} fadeTicks={} shadowPrepareTicks={} finalRadius={}.",
                    this.boss.getUUID(), reason, target.getGameProfile().getName(), config.fadeTicks,
                    config.shadowPrepareTicks, config.finalSlashRadius);
        }
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings) {
        int revision = this.runtimeRevision;
        if (!this.active) {
            return;
        }

        ServerPlayer target = this.getActiveTarget();
        if (target == null) {
            this.cleanupInterrupted(config, settings, "target_invalid");
            return;
        }

        this.refreshLocks(settings);
        this.tickFrozenTarget(target);
        this.tickShadowDashes(config, target);
        this.tickActiveShadowAttacks(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.tickScriptedShadowAttacks(config, settings, target);
        if (!this.isDamageRuntimeCurrent(revision, target)) return;

        switch (this.phase) {
            case FADE_OUT -> this.tickFadeOut(config, settings, target);
            case ROUND_WARMUP -> this.tickRoundWarmup(config, settings, target);
            case ROUND_SCRIPT -> this.tickRoundScript(config, settings, target);
            case SHADOW_PREPARE -> this.tickShadowPrepare(config, settings, target);
            case SHADOW_GAP -> this.tickShadowGap(config, settings, target);
            case SHADOW_ATTACK -> this.tickShadowAttack(config, settings, target);
            case BETWEEN_ROUNDS -> this.tickBetweenRounds(config, settings, target);
            case FINAL_CHARGE -> this.tickFinalCharge(config, settings, target);
            case FINAL_RECOVERY -> this.tickFinalRecovery(config, settings, target);
            case NONE -> this.cleanupInterrupted(config, settings, "phase_none");
        }

        if (!this.active) {
            return;
        }
        if (!this.isDamageRuntimeCurrent(revision, target)) return;
        this.skillTick++;
        this.phaseTick++;
    }

    private void tickFadeOut(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                             ServerPlayer target) {
        this.boss.faceMirrorTarget(target);
        double progress = Mth.clamp(this.phaseTick / (double) Math.max(1, config.fadeTicks), 0.0D, 1.0D);
        double y = this.startPosition.y + Math.sin(progress * Math.PI * 0.5D) * config.takeoffHeight;
        this.boss.teleportTo(this.startPosition.x, y, this.startPosition.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.setMirrorRenderAlpha((float) (1.0D - progress));
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorWeaponHidden(true);
        if (this.phaseTick >= config.fadeTicks) {
            this.boss.setMirrorRenderAlpha(0.0F);
            this.boss.setMirrorRenderHidden(true);
            this.startRoundWarmup(config, settings, target, 0, 0);
        }
    }

    private void startRoundWarmup(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target, int round, int preBlackHoleTicks) {
        this.discardCurrentBlackHole();
        this.scriptedShadowAttacks.clear();
        this.roundWarmupIndex = Mth.clamp(round, 0, 1);
        this.roundWarmupPreBlackHoleTicks = Math.max(0, preBlackHoleTicks);
        this.roundBlackHoleSpawned = false;
        this.roundBlackHoleExploded = false;
        this.phase = Phase.ROUND_WARMUP;
        this.phaseTick = 0;
        this.showRoundTip(target, this.roundWarmupIndex, config);
        if (this.roundWarmupIndex == 1) {
            this.showFutureProphecyMessage(target);
        }
        if (this.roundWarmupPreBlackHoleTicks <= 0) {
            this.spawnRoundBlackHole(target, settings);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future round warmup round={} preBlackHoleTicks={}.",
                    this.boss.getUUID(), this.roundWarmupIndex, this.roundWarmupPreBlackHoleTicks);
        }
    }

    private void tickRoundWarmup(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                 ServerPlayer target) {
        this.boss.faceMirrorTarget(target);
        if (!this.roundBlackHoleSpawned && this.phaseTick >= this.roundWarmupPreBlackHoleTicks) {
            this.spawnRoundBlackHole(target, settings);
        }
        int startTick = this.roundWarmupPreBlackHoleTicks + ROUND_BLACK_HOLE_APPEAR_TICKS;
        if (this.phaseTick >= startTick) {
            this.startRoundScript(config, settings, target, this.roundWarmupIndex);
        }
    }

    private void startRoundScript(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target, int round) {
        this.roundIndex = Mth.clamp(round, 0, 1);
        this.slotIndex = 0;
        this.phase = Phase.ROUND_SCRIPT;
        this.phaseTick = 0;
        this.roundBlackHoleExploded = false;
        this.spawnScriptedShadowAttack(config, settings, target, this.roundIndex, 0, ScriptedShadowKind.COMBO_C);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future scripted round started round={} blackHoleCenter={}.",
                    this.boss.getUUID(), this.roundIndex, this.currentBlackHoleCenter);
        }
    }

    private void tickRoundScript(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                 ServerPlayer target) {
        this.boss.faceMirrorTarget(target);
        switch (this.phaseTick) {
            case 15 -> this.spawnScriptedShadowAttack(config, settings, target, this.roundIndex, 1,
                    ScriptedShadowKind.SLAM);
            case 30 -> this.spawnScriptedShadowAttack(config, settings, target, this.roundIndex, 2,
                    ScriptedShadowKind.DASH);
            case 50 -> this.spawnScriptedShadowAttack(config, settings, target, this.roundIndex, 3,
                    ScriptedShadowKind.A5EX);
            case 60 -> this.spawnScriptedShadowAttack(config, settings, target, this.roundIndex, 4,
                    ScriptedShadowKind.A5EX);
            case ROUND_BLACK_HOLE_EXPLOSION_TICK -> this.explodeRoundBlackHole(settings);
            default -> {
            }
        }
        if (this.phaseTick >= ROUND_SCRIPT_TICKS) {
            this.finishRoundScript(config, settings, target);
        }
    }

    private void finishRoundScript(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        this.discardAllScriptedShadows();
        this.discardCurrentBlackHole();
        if (this.roundIndex == 0 && !this.firstRoundPunishTriggered) {
            this.startRoundWarmup(config, settings, target, 1, ROUND_TWO_PRE_BLACK_HOLE_TICKS);
            return;
        }
        this.startFinalCharge(config, settings, target);
    }

    private void spawnRoundBlackHole(ServerPlayer target, MirrorBossSkillConfig.Settings settings) {
        if (!(this.boss.level() instanceof ServerLevel level) || this.roundBlackHoleSpawned) {
            return;
        }
        this.currentBlackHoleCenter = this.blackHoleCenterFor(target);
        MirrorBossBlackHoleRiftEntity blackHole = new MirrorBossBlackHoleRiftEntity(
                level,
                this.currentBlackHoleCenter,
                ROUND_BLACK_HOLE_SIZE,
                ROUND_BLACK_HOLE_APPEAR_TICKS + ROUND_SCRIPT_TICKS + 5,
                ROUND_BLACK_HOLE_APPEAR_TICKS,
                ROUND_BLACK_HOLE_APPEAR_TICKS + ROUND_BLACK_HOLE_SHRINK_START_TICK,
                ROUND_BLACK_HOLE_SHRINK_TICKS,
                ROUND_BLACK_HOLE_SHRINK_TARGET_SCALE
        );
        this.roundBlackHoleSpawned = level.addFreshEntity(blackHole);
        if (this.roundBlackHoleSpawned) {
            this.currentBlackHole = blackHole;
            this.moveBossToCurrentBlackHoleCenter();
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future black hole spawned={} center={}.",
                    this.boss.getUUID(), this.roundBlackHoleSpawned, this.currentBlackHoleCenter);
        }
    }

    private Vec3 blackHoleCenterFor(ServerPlayer target) {
        Vec3 forward = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (forward.lengthSqr() < 1.0E-4D) {
            double yawRadians = Math.toRadians(target.getYRot());
            forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        }
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 horizontal = forward.normalize().scale(ROUND_BLACK_HOLE_DISTANCE);
        return new Vec3(target.getX() + horizontal.x, target.getY() + ROUND_BLACK_HOLE_Y_OFFSET,
                target.getZ() + horizontal.z);
    }

    private void explodeRoundBlackHole(MirrorBossSkillConfig.Settings settings) {
        if (this.roundBlackHoleExploded) {
            return;
        }
        this.roundBlackHoleExploded = true;
        Vec3 center = this.currentBlackHoleCenter == null ? this.boss.position() : this.currentBlackHoleCenter;
        this.playDeathExplosionAt(center);
        this.discardCurrentBlackHole();
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future black hole exploded center={}.",
                    this.boss.getUUID(), center);
        }
    }

    private void spawnScriptedShadowAttack(MirrorBossSkillConfig.ComboFuture config,
                                           MirrorBossSkillConfig.Settings settings,
                                           ServerPlayer target, int round, int slot,
                                           ScriptedShadowKind kind) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
        if (shadow == null) {
            return;
        }

        Vec3 start = this.scriptedShadowStartPosition(target, slot);
        double groundY = this.scriptedShadowGroundY(target, slot, start);
        Vec3 origin = this.currentBlackHoleCenter == null || this.currentBlackHoleCenter == Vec3.ZERO
                ? this.boss.position().add(0.0D, ROUND_BLACK_HOLE_Y_OFFSET, 0.0D)
                : this.currentBlackHoleCenter;
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(target.position().subtract(origin));
        shadow.moveTo(origin.x, origin.y, origin.z, yaw == null ? target.getYRot() + 180.0F : yaw, 0.0F);
        shadow.configureFutureShadow(this.boss, target, round, slot, config.shadowMaxLifetimeTicks,
                (float) config.shadowAlpha);
        boolean spawned = level.addFreshEntity(shadow);
        if (!spawned) {
            return;
        }
        shadow.syncMirrorAppearanceFrom(target);
        this.spawnedShadows.add(shadow);
        MirrorBossAfterimages.spawnTrail(shadow, origin, start, settings, SCRIPTED_SHADOW_AFTERIMAGE_COUNT);
        this.moveScriptedShadow(shadow, start, target);

        ScriptedShadowAttack attack = ScriptedShadowAttack.create(kind, shadow, round, slot, groundY);
        this.scriptedShadowAttacks.add(attack);
        MirrorBossWarningRing.spawn(shadow, settings, attack.warningTicks, "combo_future", "scripted_shadow");
        shadow.setFutureDeflectWindow(false, this.canScriptedShadowBeDeflected(attack));
        this.playCombo(shadow, config.shadowChargeCombo);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future scripted shadow spawned round={} slot={} kind={} origin={} start={}.",
                    this.boss.getUUID(), round, slot, kind, origin, start);
        }
    }

    private Vec3 scriptedShadowStartPosition(ServerPlayer target, int slot) {
        double angleOffset;
        double distance;
        double yOffset = 0.0D;
        boolean grounded = true;
        switch (slot) {
            case 0 -> {
                angleOffset = -60.0D;
                distance = 5.0D;
            }
            case 1 -> {
                angleOffset = 0.0D;
                distance = 5.0D;
                grounded = false;
            }
            case 2 -> {
                angleOffset = 60.0D;
                distance = 10.0D;
            }
            case 3 -> {
                angleOffset = -75.0D;
                distance = 6.0D;
            }
            default -> {
                angleOffset = 75.0D;
                distance = 6.0D;
            }
        }

        Vec3 base = this.directionFromTargetToBlackHole(target);
        Vec3 direction = MirrorBossMovementHelper.rotateHorizontal(base, Math.toRadians(angleOffset));
        Vec3 raw = target.position().add(direction.scale(distance));
        if (!grounded) {
            Vec3 ground = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                    this.boss, raw.x, target.getY() + 12.0D, raw.z);
            return ground.add(0.0D, 8.0D, 0.0D);
        }
        raw = raw.add(0.0D, yOffset, 0.0D);
        return MirrorBossMovementHelper.groundedPassThroughPositionAt(this.boss, raw.x, target.getY() + 4.0D, raw.z);
    }

    private double scriptedShadowGroundY(ServerPlayer target, int slot, Vec3 start) {
        if (slot == 1) {
            return start.y - 8.0D;
        }
        return start.y;
    }

    private Vec3 directionFromTargetToBlackHole(ServerPlayer target) {
        Vec3 center = this.currentBlackHoleCenter == null || this.currentBlackHoleCenter == Vec3.ZERO
                ? this.blackHoleCenterFor(target)
                : this.currentBlackHoleCenter;
        Vec3 direction = new Vec3(center.x - target.getX(), 0.0D, center.z - target.getZ());
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        }
        if (direction.lengthSqr() < 1.0E-4D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        return direction.normalize();
    }

    private void tickScriptedShadowAttacks(MirrorBossSkillConfig.ComboFuture config,
                                           MirrorBossSkillConfig.Settings settings,
                                           ServerPlayer target) {
        int revision = this.runtimeRevision;
        Iterator<ScriptedShadowAttack> iterator = this.scriptedShadowAttacks.iterator();
        while (iterator.hasNext()) {
            ScriptedShadowAttack attack = iterator.next();
            if (attack.shadow == null || !attack.shadow.isAlive()) {
                iterator.remove();
                continue;
            }

            if (attack.fading) {
                attack.fadeAge++;
                float alpha = (float) (config.shadowAlpha
                        * (1.0D - Mth.clamp(attack.fadeAge / (double) SCRIPTED_SHADOW_FADE_TICKS, 0.0D, 1.0D)));
                attack.shadow.setMirrorRenderAlpha(alpha);
                this.syncEntityPosition(attack.shadow);
                if (attack.fadeAge >= SCRIPTED_SHADOW_FADE_TICKS) {
                    attack.shadow.discard();
                    iterator.remove();
                }
                continue;
            }

            this.tickScriptedShadowAttack(config, settings, target, attack);
            if (!this.isDamageRuntimeCurrent(revision, target)) return;
            this.syncEntityPosition(attack.shadow);
            attack.age++;
        }
    }

    private boolean isDamageRuntimeCurrent(int revision, ServerPlayer target) {
        return revision == this.runtimeRevision && this.active && this.boss.isAlive() && !this.boss.isRemoved()
                && target != null && target.isAlive() && !target.isRemoved() && target.level() == this.boss.level();
    }

    private void tickScriptedShadowAttack(MirrorBossSkillConfig.ComboFuture config,
                                          MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target,
                                          ScriptedShadowAttack attack) {
        MirrorBossFutureShadowEntity shadow = attack.shadow;
        shadow.faceMirrorTarget(target);
        this.updateScriptedShadowDeflectWindow(attack);

        switch (attack.kind) {
            case COMBO_C -> this.tickScriptedComboCShadow(config, settings, target, attack);
            case SLAM -> this.tickScriptedSlamShadow(config, settings, target, attack);
            case DASH -> this.tickScriptedDashShadow(config, settings, target, attack);
            case A5EX -> this.tickScriptedA5exShadow(config, settings, target, attack);
        }
    }

    private void tickScriptedComboCShadow(MirrorBossSkillConfig.ComboFuture config,
                                          MirrorBossSkillConfig.Settings settings,
                                          ServerPlayer target,
                                          ScriptedShadowAttack attack) {
        int slideStart = attack.warningTicks - SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS;
        int comboStart = slideStart + SCRIPTED_SHADOW_FAST_SLIDE_TICKS;
        if (attack.age >= slideStart && attack.age < comboStart) {
            this.slideScriptedShadowTowardTarget(attack.shadow, target, 2.0D,
                    comboStart - attack.age, null);
        }
        if (!attack.comboStarted && attack.age >= comboStart) {
            attack.comboStarted = true;
            this.playCombo(attack.shadow, "slashblade:combo_c");
        }
        if (!attack.damageDone && attack.age >= attack.warningTicks) {
            attack.damageDone = true;
            attack.shadow.faceMirrorTarget(target);
            this.spawnComboVisualsNow(config, settings, attack.shadow, "slashblade:combo_c");
            this.resolveScriptedShadowMechanic(config, settings, target, attack);
            attack.startFade();
        }
    }

    private void tickScriptedSlamShadow(MirrorBossSkillConfig.ComboFuture config,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target,
                                        ScriptedShadowAttack attack) {
        int slideStart = attack.warningTicks - SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS;
        int slideEnd = slideStart + SCRIPTED_SHADOW_FAST_SLIDE_TICKS;
        if (!attack.comboStarted && attack.age >= slideStart) {
            attack.comboStarted = true;
            this.playCombo(attack.shadow, MirrorBossAerialSmash.AERIAL_CLEAVE_COMBO);
        }
        if (attack.age >= slideStart && attack.age < slideEnd) {
            this.slideScriptedShadowTowardTarget(attack.shadow, target, 1.0D,
                    slideEnd - attack.age, attack.groundY);
        }
        if (!attack.damageDone && attack.age >= attack.warningTicks) {
            attack.damageDone = true;
            Vec3 center = new Vec3(attack.shadow.getX(), attack.groundY, attack.shadow.getZ());
            this.playScriptedSlamEffect(center);
            this.resolveScriptedShadowMechanic(config, settings, target, attack);
            attack.startFade();
        }
    }

    private void tickScriptedDashShadow(MirrorBossSkillConfig.ComboFuture config,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target,
                                        ScriptedShadowAttack attack) {
        int dashStart = attack.warningTicks - SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS;
        if (!attack.comboStarted && attack.age >= dashStart) {
            attack.comboStarted = true;
            this.playCombo(attack.shadow, "slashblade:rapid_slash");
            this.startScriptedDashThroughTarget(attack, target, 2.0D, SCRIPTED_SHADOW_DASH_TICKS);
        }
        this.tickScriptedDashMove(attack);
        if (!attack.damageDone && attack.age >= attack.warningTicks) {
            attack.damageDone = true;
            attack.shadow.faceMirrorTarget(target);
            this.spawnComboVisualsNow(config, settings, attack.shadow, "slashblade:rapid_slash");
            this.resolveScriptedShadowMechanic(config, settings, target, attack);
            attack.startFade();
        }
    }

    private void tickScriptedA5exShadow(MirrorBossSkillConfig.ComboFuture config,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target,
                                        ScriptedShadowAttack attack) {
        int comboStart = Math.max(0, attack.warningTicks - 15);
        int slideStart = Math.max(0, attack.warningTicks - SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS);
        int slideEnd = slideStart + SCRIPTED_SHADOW_FAST_SLIDE_TICKS;
        if (!attack.comboStarted && attack.age >= comboStart) {
            attack.comboStarted = true;
            this.playCombo(attack.shadow, "slashblade:combo_a5ex");
        }
        if (attack.age >= slideStart && attack.age < slideEnd) {
            this.slideScriptedShadowTowardTarget(attack.shadow, target, 2.0D,
                    slideEnd - attack.age, null);
        }
        if (!attack.damageDone && attack.age >= attack.warningTicks) {
            attack.damageDone = true;
            attack.shadow.faceMirrorTarget(target);
            this.spawnComboVisualsNow(config, settings, attack.shadow, "slashblade:combo_a5ex");
            this.resolveScriptedShadowMechanic(config, settings, target, attack);
            attack.startFade();
        }
    }

    private void updateScriptedShadowDeflectWindow(ScriptedShadowAttack attack) {
        int windowStart = Math.max(0, attack.warningTicks - SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS);
        boolean active = attack.age >= windowStart && attack.age < attack.warningTicks;
        this.roundIndex = attack.roundIndex;
        this.slotIndex = attack.slotIndex;
        this.currentShadow = attack.shadow;
        attack.shadow.setFutureDeflectWindow(active, this.canScriptedShadowBeDeflected(attack));
        this.currentShadow = null;
    }

    private void resolveScriptedShadowMechanic(MirrorBossSkillConfig.ComboFuture config,
                                               MirrorBossSkillConfig.Settings settings,
                                               ServerPlayer target,
                                               ScriptedShadowAttack attack) {
        this.roundIndex = attack.roundIndex;
        this.slotIndex = attack.slotIndex;
        this.currentShadow = attack.shadow;
        boolean wrongAttack = attack.wrongAttack;
        boolean evaded = attack.evaded || (!wrongAttack && this.isSlashBladeEvadingAtDamage(target));
        boolean deflected = attack.shadow.isFutureDeflected();
        if (!deflected) {
            deflected = this.tryPerfectGuardDeflect(target, attack.shadow,
                    this.canScriptedShadowBeDeflected(attack), evaded, wrongAttack);
        }
        attack.shadow.setFutureDeflectWindow(false, false);
        if (deflected) {
            SlashBladeCompat.playMirrorJustGuardFeedback(attack.shadow, target);
        }
        this.resolveShadowMechanicDamage(config, settings, target, attack.shadow, deflected, evaded, wrongAttack);
        this.currentShadow = null;
    }

    private void slideScriptedShadowTowardTarget(MirrorBossFutureShadowEntity shadow, ServerPlayer target,
                                                 double stopDistance, int remainingTicks, Double targetY) {
        int ticks = Math.max(1, remainingTicks);
        Vec3 start = shadow.position();
        Vec3 horizontal = new Vec3(target.getX() - start.x, 0.0D, target.getZ() - start.z);
        double distance = horizontal.length();
        double moveDistance = Math.max(0.0D, distance - Math.max(0.0D, stopDistance)) / ticks;
        double nextX = start.x;
        double nextZ = start.z;
        if (moveDistance > 1.0E-4D && horizontal.lengthSqr() > 1.0E-4D) {
            Vec3 direction = horizontal.normalize();
            nextX += direction.x * moveDistance;
            nextZ += direction.z * moveDistance;
        }
        double nextY = start.y;
        if (targetY != null) {
            nextY += (targetY - start.y) / ticks;
        }
        this.moveScriptedShadow(shadow, new Vec3(nextX, nextY, nextZ), target);
    }

    private void startScriptedDashThroughTarget(ScriptedShadowAttack attack, ServerPlayer target,
                                                double passDistance, int durationTicks) {
        Vec3 start = attack.shadow.position();
        Vec3 horizontal = new Vec3(target.getX() - start.x, 0.0D, target.getZ() - start.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = MirrorBossMovementHelper.horizontalFacingDirection(attack.shadow);
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 direction = horizontal.normalize();
        attack.dashStart = start;
        attack.dashEnd = new Vec3(
                target.getX() + direction.x * passDistance,
                start.y,
                target.getZ() + direction.z * passDistance
        );
        attack.dashDurationTicks = Math.max(1, durationTicks);
        attack.dashAge = 0;
        attack.dashActive = true;
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(direction);
        if (yaw != null) {
            attack.shadow.setYRot(yaw);
            attack.shadow.setYBodyRot(yaw);
            attack.shadow.setYHeadRot(yaw);
        }
    }

    private void tickScriptedDashMove(ScriptedShadowAttack attack) {
        if (!attack.dashActive || attack.dashStart == null || attack.dashEnd == null) {
            return;
        }
        attack.dashAge++;
        double progress = Mth.clamp(attack.dashAge / (double) attack.dashDurationTicks, 0.0D, 1.0D);
        Vec3 position = attack.dashStart.lerp(attack.dashEnd, progress);
        this.moveScriptedShadow(attack.shadow, position, null);
        if (progress >= 1.0D) {
            attack.dashActive = false;
        }
    }

    private void moveScriptedShadow(MirrorBossFutureShadowEntity shadow, Vec3 position, ServerPlayer faceTarget) {
        shadow.teleportTo(position.x, position.y, position.z);
        shadow.setDeltaMovement(Vec3.ZERO);
        shadow.fallDistance = 0.0F;
        shadow.hurtMarked = true;
        if (faceTarget != null) {
            shadow.faceMirrorTarget(faceTarget);
        }
        this.syncEntityPosition(shadow);
    }

    private void syncEntityPosition(MirrorBossEntity entity) {
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        serverLevel.getChunkSource().broadcast(entity, new ClientboundTeleportEntityPacket(entity));
        serverLevel.getChunkSource().broadcast(entity, new ClientboundSetEntityMotionPacket(entity));
    }

    private void spawnComboVisualsNow(MirrorBossSkillConfig.ComboFuture config,
                                      MirrorBossSkillConfig.Settings settings,
                                      MirrorBossFutureShadowEntity shadow,
                                      String comboId) {
        MirrorBossSkillConfig.ComboEvent comboEvent =
                new MirrorBossSkillConfig.ComboEvent("future_scripted_" + shadow.getFutureRoundIndex()
                        + "_" + shadow.getFutureSlotIndex(), 0, comboId);
        for (MirrorBossSkillConfig.SlashHitTemplate template : this.hitTemplatesFor(config, comboId)) {
            MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(comboEvent);
            SlashBladeCompat.spawnMirrorSlashVisuals(shadow, hitEvent, settings, settings.debugLog);
        }
    }

    private void playScriptedSlamEffect(Vec3 center) {
        StarFantasyVfx.stomp(this.boss, center, 0.8F, 1.05F);
        StarFantasyVfx.slamShockwave(this.boss, center, SCRIPTED_SHADOW_SLAM_RADIUS, 10, 1.0D);
    }

    private void playDeathExplosionAt(Vec3 center) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        spawnDeathExplosionSphere(level, center, ParticleTypes.SOUL_FIRE_FLAME);
        spawnDeathExplosionSphere(level, center, ParticleTypes.SOUL);
        spawnDeathExplosionSphere(level, center, ParticleTypes.LARGE_SMOKE);
        StarFantasyVfx.areaShake(this.boss, center, DEATH_EXPLOSION_SHAKE_RADIUS,
                DEATH_EXPLOSION_SHAKE_TICKS, DEATH_EXPLOSION_SHAKE_INTENSITY);
    }

    private static void spawnDeathExplosionSphere(ServerLevel level, Vec3 center, ParticleOptions particle) {
        double phi = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < DEATH_EXPLOSION_PARTICLE_COUNT; i++) {
            double velocityY = 1.0D - i / (DEATH_EXPLOSION_PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - velocityY * velocityY);
            double theta = phi * i;
            double velocityX = Math.cos(theta) * radius * DEATH_EXPLOSION_PARTICLE_SPEED;
            double velocityZ = Math.sin(theta) * radius * DEATH_EXPLOSION_PARTICLE_SPEED;
            level.sendParticles(particle, center.x, center.y, center.z,
                    0, velocityX, velocityY * DEATH_EXPLOSION_PARTICLE_SPEED, velocityZ, 1.0D);
        }
    }

    private void discardCurrentBlackHole() {
        if (this.currentBlackHole != null && this.currentBlackHole.isAlive()) {
            this.currentBlackHole.discard();
        }
        this.currentBlackHole = null;
    }

    private void moveBossToCurrentBlackHoleCenter() {
        if (this.currentBlackHoleCenter == null) {
            return;
        }
        Vec3 center = this.currentBlackHoleCenter;
        this.boss.teleportTo(center.x, center.y, center.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.syncBossPositionToClients();
    }

    private void discardAllScriptedShadows() {
        for (ScriptedShadowAttack attack : this.scriptedShadowAttacks) {
            if (attack.shadow != null && attack.shadow.isAlive()) {
                attack.shadow.discard();
            }
        }
        this.scriptedShadowAttacks.clear();
    }

    private void startShadowPrepare(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target, int round, int slot) {
        this.discardCurrentShadow();
        this.roundIndex = round;
        this.slotIndex = slot;
        this.phase = Phase.SHADOW_PREPARE;
        this.phaseTick = 0;
        this.currentAttackFinishTick = 0;
        this.currentShadowAttackComboStarted = false;
        this.currentShadowDashStarted = false;
        this.currentShadowEvaded = false;
        this.currentShadowWrongAttack = false;
        this.currentShadow = this.spawnShadow(config, settings, target, round, slot);
        if (this.currentShadow == null) {
            this.cleanupInterrupted(config, settings, "shadow_spawn_failed");
            return;
        }
        boolean canDeflect = this.canCurrentShadowBeDeflected();
        this.currentShadow.setFutureDeflectWindow(false, canDeflect);
        this.playCombo(this.currentShadow, config.shadowChargeCombo);
        this.spawnWarningRing(config, settings, this.currentShadow, canDeflect);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future shadow prepare round={} slot={} canDeflect={} expectedResponse={} combo={} pos={}.",
                    this.boss.getUUID(), round, slot, canDeflect, this.expectedFutureResponseLabel(round, slot),
                    this.shadowComboId(config, slot), this.currentShadow.position());
        }
    }

    private void startRoundWarning(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target, int round) {
        this.phase = Phase.BETWEEN_ROUNDS;
        this.phaseTick = 0;
        this.interRoundShockSent = 0;
        this.pendingRoundIndex = Mth.clamp(round, 0, 1);
        this.showRoundTip(target, this.pendingRoundIndex, config);
        if (this.pendingRoundIndex == 1) {
            this.showFutureProphecyMessage(target);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future starts round warning round={} shockCount={} interval={}.",
                    this.boss.getUUID(), this.pendingRoundIndex, config.interRoundShockCount,
                    config.interRoundShockIntervalTicks);
        }
    }

    private void tickShadowPrepare(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.currentShadow == null || !this.currentShadow.isAlive()) {
            this.cleanupInterrupted(config, settings, "shadow_missing_prepare");
            return;
        }
        String comboId = this.shadowComboId(config, this.slotIndex);
        this.currentShadow.faceMirrorTarget(target);
        this.startCurrentShadowDashIfDue(config, target, comboId, false);
        this.startCurrentShadowAttackAnimationIfDue(config, comboId, false);
        boolean windowActive = this.phaseTick >= Math.max(0, config.shadowPrepareTicks - config.shadowDeflectWindowTicks)
                && this.phaseTick < config.shadowPrepareTicks;
        this.currentShadow.setFutureDeflectWindow(windowActive, this.canCurrentShadowBeDeflected());
        if (this.phaseTick >= config.shadowPrepareTicks) {
            this.startShadowAttack(config, settings, target);
        }
    }

    private void startShadowAttack(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.currentShadow == null || !this.currentShadow.isAlive()) {
            this.cleanupInterrupted(config, settings, "shadow_missing_attack_start");
            return;
        }
        String comboId = this.shadowComboId(config, this.slotIndex);
        boolean wrongAttack = this.currentShadowWrongAttack;
        boolean evaded = this.currentShadowEvaded || (!wrongAttack && this.isSlashBladeEvadingAtDamage(target));
        boolean deflected = this.currentShadow.isFutureDeflected();
        if (!deflected) {
            deflected = this.tryPerfectGuardDeflect(target, this.currentShadow,
                    this.canCurrentShadowBeDeflected(), evaded, wrongAttack);
        }
        this.currentShadow.setFutureDeflectWindow(false, false);
        this.currentShadow.faceMirrorTarget(target);
        if (deflected) {
            SlashBladeCompat.playMirrorJustGuardFeedback(this.currentShadow, target);
        }
        MirrorBossFutureShadowEntity attackingShadow = this.currentShadow;
        this.startCurrentShadowDashIfDue(config, target, comboId, true);
        this.startCurrentShadowAttackAnimationIfDue(config, comboId, true);
        boolean damaged = this.resolveShadowMechanicDamage(config, settings, target, attackingShadow, deflected, evaded,
                wrongAttack);
        int attackFinishTick = this.scheduleShadowVisuals(config, settings, attackingShadow, comboId);
        this.activeShadowAttacks.add(new ActiveShadowAttack(attackingShadow, attackFinishTick));
        this.currentShadow = null;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future shadow attack round={} slot={} combo={} deflected={} evaded={} wrongAttack={} damaged={} expectedResponse={} firstRoundResponse={} finishTick={}.",
                    this.boss.getUUID(), this.roundIndex, this.slotIndex, comboId, deflected,
                    evaded, wrongAttack, damaged, this.expectedFutureResponseLabel(this.roundIndex, this.slotIndex),
                    this.firstRoundResponse(this.slotIndex),
                    this.currentAttackFinishTick);
        }
        this.advanceAfterShadowAttackStarted(config, settings, target);
    }

    private boolean resolveShadowMechanicDamage(MirrorBossSkillConfig.ComboFuture config,
                                                MirrorBossSkillConfig.Settings settings,
                                                ServerPlayer target,
                                                MirrorBossFutureShadowEntity shadow,
                                                boolean deflected,
                                                boolean evaded,
                                                boolean wrongAttack) {
        String reason;
        boolean shouldDamage;
        FutureResponse response = wrongAttack ? FutureResponse.NONE : this.resolveFutureResponse(deflected, evaded);
        if (wrongAttack) {
            shouldDamage = true;
            reason = "wrong_attack_void";
        } else if (this.roundIndex == 0) {
            shouldDamage = response == FutureResponse.NONE;
            reason = response == FutureResponse.DEFLECT ? "round1_deflect"
                    : response == FutureResponse.EVADE ? "round1_evade" : "round1_no_response";
        } else {
            FutureResponse expected = this.expectedSecondRoundResponse(this.slotIndex);
            shouldDamage = response != expected;
            reason = response == expected ? "round2_opposite_response"
                    : "round2_expected_" + this.futureResponseLabel(expected)
                    + "_got_" + this.futureResponseLabel(response);
        }

        if (!shouldDamage) {
            if (this.roundIndex == 0) {
                this.recordFirstRoundResponse(this.slotIndex, response);
            }
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future shadow mechanic avoided round={} slot={} reason={} response={} evaded={} wrongAttack={}.",
                        this.boss.getUUID(), this.roundIndex, this.slotIndex, reason,
                        this.futureResponseLabel(response), evaded, wrongAttack);
            }
            return false;
        }

        if (target.isCreative() || target.isSpectator()) {
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future shadow mechanic ignored protected player round={} slot={} reason={} creative={} spectator={}.",
                        this.boss.getUUID(), this.roundIndex, this.slotIndex, reason, target.isCreative(),
                        target.isSpectator());
            }
            return false;
        }
        if (this.roundIndex == 0) {
            this.firstRoundPunishTriggered = true;
        }
        this.finalMechanicFailed = true;
        this.targetMarkedForFreeze = true;
        boolean hurt = SlashBladeCompat.applyMirrorDirectVoidDamage(
                shadow,
                target,
                config.secondRoundPunishDamage,
                settings,
                settings.debugLog,
                "combo_future_shadow_mechanic_" + this.roundIndex + "_" + this.slotIndex + "_" + reason
        );
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future shadow mechanic failed round={} slot={} reason={} response={} evaded={} wrongAttack={} hurt={} markedForFinalKill=true.",
                    this.boss.getUUID(), this.roundIndex, this.slotIndex, reason,
                    this.futureResponseLabel(response), evaded, wrongAttack, hurt);
        }
        return hurt;
    }

    public boolean handleJumpInput(ServerPlayer player) {
        return this.handleEvadeInput(player, "jump", EvadeInputType.JUMP);
    }

    public boolean handleWrongShadowAttack(ServerPlayer player, MirrorBossFutureShadowEntity shadow) {
        if (!this.isActiveTargetPlayer(player) || shadow == null) {
            return false;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        MirrorBossSkillConfig.ComboFuture config = MirrorBossSkillConfig.comboFuture();
        return this.markCurrentShadowWrongAttack(config, settings, shadow)
                || this.markScriptedShadowWrongAttack(settings, shadow);
    }

    private boolean handleEvadeInput(ServerPlayer player, String reason, EvadeInputType inputType) {
        if (!this.isActiveTargetPlayer(player)) {
            return false;
        }
        MirrorBossSkillConfig.ComboFuture config = MirrorBossSkillConfig.comboFuture();
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        boolean currentMarked = this.markCurrentShadowEvaded(config, settings, reason, inputType);
        boolean scriptedMarked = this.markScriptedShadowEvaded(settings, reason, inputType);
        return currentMarked || scriptedMarked;
    }

    private boolean isActiveTargetPlayer(ServerPlayer player) {
        return this.active
                && player != null
                && this.targetUuid != null
                && this.targetUuid.equals(player.getUUID())
                && player.level() == this.boss.level();
    }

    private boolean markCurrentShadowEvaded(MirrorBossSkillConfig.ComboFuture config,
                                            MirrorBossSkillConfig.Settings settings,
                                            String reason,
                                            EvadeInputType inputType) {
        if (!this.isCurrentShadowEvadeWindow(config, settings, inputType)
                || !this.canCurrentShadowBeEvaded()) {
            return false;
        }
        this.currentShadowEvaded = true;
        if (MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future current shadow evaded round={} slot={} reason={}.",
                    this.boss.getUUID(), this.roundIndex, this.slotIndex, reason);
        }
        return true;
    }

    private boolean markScriptedShadowEvaded(MirrorBossSkillConfig.Settings settings,
                                             String reason,
                                             EvadeInputType inputType) {
        boolean marked = false;
        for (ScriptedShadowAttack attack : this.scriptedShadowAttacks) {
            if (attack.shadow == null || !attack.shadow.isAlive()
                    || !this.isScriptedShadowEvadeWindow(attack, settings, inputType)
                    || !this.canScriptedShadowBeEvaded(attack)
                    || attack.evaded) {
                continue;
            }
            attack.evaded = true;
            marked = true;
            if (MirrorBossSkillConfig.settings().debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future scripted shadow evaded round={} slot={} reason={}.",
                        this.boss.getUUID(), attack.roundIndex, attack.slotIndex, reason);
            }
        }
        return marked;
    }

    private boolean markCurrentShadowWrongAttack(MirrorBossSkillConfig.ComboFuture config,
                                                 MirrorBossSkillConfig.Settings settings,
                                                 MirrorBossFutureShadowEntity shadow) {
        if (this.phase != Phase.SHADOW_PREPARE
                || this.currentShadow != shadow
                || shadow.isFutureDeflected()
                || this.currentShadowWrongAttack) {
            return false;
        }
        this.currentShadowWrongAttack = true;
        shadow.lockFutureMechanicFailure();
        this.spawnFutureWrongAttackWarning(shadow, settings, Math.max(1, config.shadowPrepareTicks - this.phaseTick),
                "current_wrong_attack");
        return true;
    }

    private boolean markScriptedShadowWrongAttack(MirrorBossSkillConfig.Settings settings,
                                                  MirrorBossFutureShadowEntity shadow) {
        for (ScriptedShadowAttack attack : this.scriptedShadowAttacks) {
            if (attack.shadow != shadow
                    || attack.shadow == null
                    || !attack.shadow.isAlive()
                    || attack.shadow.isFutureDeflected()
                    || attack.wrongAttack
                    || attack.damageDone
                    || attack.fading) {
                continue;
            }
            attack.wrongAttack = true;
            attack.shadow.lockFutureMechanicFailure();
            this.spawnFutureWrongAttackWarning(attack.shadow, settings, Math.max(1, attack.warningTicks - attack.age),
                    "scripted_wrong_attack");
            return true;
        }
        return false;
    }

    private void spawnFutureWrongAttackWarning(MirrorBossFutureShadowEntity shadow,
                                               MirrorBossSkillConfig.Settings settings,
                                               int ticks,
                                               String reason) {
        MirrorBossWarningRing.spawnPurple(shadow, settings, ticks, "combo_future", reason);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future shadow locked by wrong attack reason={} ticks={} shadow={}.",
                    this.boss.getUUID(), reason, ticks, shadow.getUUID());
        }
    }

    private boolean isCurrentShadowInputWindow(MirrorBossSkillConfig.ComboFuture config) {
        int windowStart = Math.max(0, config.shadowPrepareTicks - config.shadowDeflectWindowTicks);
        return this.phase == Phase.SHADOW_PREPARE
                && this.currentShadow != null
                && this.currentShadow.isAlive()
                && this.phaseTick >= windowStart
                && this.phaseTick < config.shadowPrepareTicks;
    }

    private boolean isScriptedShadowInputWindow(ScriptedShadowAttack attack) {
        int windowStart = Math.max(0, attack.warningTicks - SCRIPTED_SHADOW_DEFLECT_WINDOW_TICKS);
        return !attack.damageDone
                && !attack.fading
                && attack.age >= windowStart
                && attack.age < attack.warningTicks;
    }

    private boolean isCurrentShadowEvadeWindow(MirrorBossSkillConfig.ComboFuture config,
                                               MirrorBossSkillConfig.Settings settings,
                                               EvadeInputType inputType) {
        int windowTicks = Mth.clamp(settings.comboFutureJumpEvadeWindowTicks, 0, 10);
        if (windowTicks <= 0) {
            return false;
        }
        int windowStart = Math.max(0, config.shadowPrepareTicks - windowTicks);
        return this.phase == Phase.SHADOW_PREPARE
                && this.currentShadow != null
                && this.currentShadow.isAlive()
                && this.phaseTick >= windowStart
                && this.phaseTick < config.shadowPrepareTicks;
    }

    private boolean isScriptedShadowEvadeWindow(ScriptedShadowAttack attack,
                                                MirrorBossSkillConfig.Settings settings,
                                                EvadeInputType inputType) {
        int windowTicks = Mth.clamp(settings.comboFutureJumpEvadeWindowTicks, 0, 10);
        if (windowTicks <= 0) {
            return false;
        }
        int windowStart = Math.max(0, attack.warningTicks - windowTicks);
        return !attack.damageDone
                && !attack.fading
                && attack.age >= windowStart
                && attack.age < attack.warningTicks;
    }

    private boolean isSlashBladeEvadingAtDamage(ServerPlayer target) {
        return SlashBladeCompat.hasActiveSlashBladeUntouchable(target);
    }

    private void startCurrentShadowDashIfDue(MirrorBossSkillConfig.ComboFuture config, ServerPlayer target,
                                             String comboId, boolean force) {
        if (this.currentShadowDashStarted || this.currentShadow == null || !this.currentShadow.isAlive()) {
            return;
        }
        if (config.shadowDashTicks <= 0) {
            this.currentShadowDashStarted = true;
            return;
        }
        if (!force && this.phaseTick < this.shadowDashStartTick(config, comboId)) {
            return;
        }
        this.currentShadowDashStarted = true;
        this.startShadowDash(config, this.currentShadow, target);
    }

    private void startCurrentShadowAttackAnimationIfDue(MirrorBossSkillConfig.ComboFuture config, String comboId,
                                                       boolean force) {
        if (this.currentShadowAttackComboStarted || this.currentShadow == null || !this.currentShadow.isAlive()) {
            return;
        }
        if (!force && this.phaseTick < this.shadowAttackAnimationStartTick(config, comboId)) {
            return;
        }
        this.currentShadowAttackComboStarted = true;
        this.playCombo(this.currentShadow, comboId);
    }

    private int shadowAttackAnimationStartTick(MirrorBossSkillConfig.ComboFuture config, String comboId) {
        return Math.max(0, config.shadowPrepareTicks - this.firstHitOffsetFor(config, comboId));
    }

    private int shadowDashStartTick(MirrorBossSkillConfig.ComboFuture config, String comboId) {
        return Math.min(5, Math.max(0, config.shadowPrepareTicks));
    }

    private int firstHitOffsetFor(MirrorBossSkillConfig.ComboFuture config, String comboId) {
        int fallback = 0;
        boolean hasFallback = false;
        for (MirrorBossSkillConfig.SlashHitTemplate template : this.hitTemplatesFor(config, comboId)) {
            int offset = Math.max(0, template.tickOffset);
            if (!hasFallback) {
                fallback = offset;
                hasFallback = true;
            }
            if ("hit_1".equals(template.label)) {
                return offset;
            }
        }
        return hasFallback ? fallback : 0;
    }

    private void tickShadowAttack(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        if (this.activeShadowAttacks.isEmpty() && this.pendingShadowHits.isEmpty()) {
            this.startFinalCharge(config, settings, target);
        }
    }

    private void startShadowDash(MirrorBossSkillConfig.ComboFuture config, MirrorBossFutureShadowEntity shadow,
                                 ServerPlayer target) {
        Vec3 start = shadow.position();
        Vec3 horizontal = new Vec3(target.getX() - start.x, 0.0D, target.getZ() - start.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = MirrorBossMovementHelper.horizontalFacingDirection(shadow);
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }

        Vec3 direction = horizontal.normalize();
        double distanceToTarget = Math.sqrt(horizontal.lengthSqr());
        double travelDistance = Math.max(0.0D, distanceToTarget - config.shadowDashStopDistance);
        if (travelDistance <= 1.0E-4D) {
            shadow.faceMirrorTarget(target);
            return;
        }

        Vec3 rawDestination = start.add(direction.scale(travelDistance));
        Vec3 groundedDestination = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss, rawDestination.x, target.getY() + 4.0D, rawDestination.z)
                .add(0.0D, config.shadowYOffset, 0.0D);
        this.removeShadowDash(shadow);
        this.activeShadowDashes.add(new ShadowDash(shadow, start, groundedDestination,
                Math.max(1, config.shadowDashTicks)));
    }

    private void tickShadowDashes(MirrorBossSkillConfig.ComboFuture config, ServerPlayer target) {
        Iterator<ShadowDash> iterator = this.activeShadowDashes.iterator();
        while (iterator.hasNext()) {
            ShadowDash dash = iterator.next();
            if (dash.shadow == null || !dash.shadow.isAlive()) {
                iterator.remove();
                continue;
            }
            dash.tick++;
            double progress = Mth.clamp(dash.tick / (double) Math.max(1, dash.durationTicks), 0.0D, 1.0D);
            Vec3 position = dash.startPosition.lerp(dash.destination, progress);
            dash.shadow.teleportTo(position.x, position.y, position.z);
            dash.shadow.setDeltaMovement(Vec3.ZERO);
            dash.shadow.fallDistance = 0.0F;
            dash.shadow.hurtMarked = true;
            dash.shadow.faceMirrorTarget(target);
            if (progress >= 1.0D) {
                iterator.remove();
            }
        }
    }

    private void removeShadowDash(MirrorBossFutureShadowEntity shadow) {
        this.activeShadowDashes.removeIf(dash -> dash.shadow == shadow);
    }

    private void advanceAfterShadowAttackStarted(MirrorBossSkillConfig.ComboFuture config,
                                                 MirrorBossSkillConfig.Settings settings,
                                                 ServerPlayer target) {
        if (this.slotIndex < 4) {
            this.startShadowGap(this.roundIndex, this.slotIndex + 1);
            return;
        }
        if (this.roundIndex == 0) {
            if (this.firstRoundPunishTriggered) {
                this.phase = Phase.SHADOW_ATTACK;
                this.phaseTick = 0;
                if (settings.debugLog) {
                    StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future skips second shadow round after first-round punish.",
                            this.boss.getUUID());
                }
                return;
            }
            this.startRoundWarning(config, settings, target, 1);
            return;
        }
        this.phase = Phase.SHADOW_ATTACK;
        this.phaseTick = 0;
    }

    private void startShadowGap(int round, int slot) {
        this.pendingShadowRoundIndex = round;
        this.pendingShadowSlotIndex = slot;
        this.phase = Phase.SHADOW_GAP;
        this.phaseTick = 0;
    }

    private void tickShadowGap(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                               ServerPlayer target) {
        if (this.phaseTick >= SHADOW_NEXT_SPAWN_GAP_TICKS) {
            this.startShadowPrepare(config, settings, target, this.pendingShadowRoundIndex,
                    this.pendingShadowSlotIndex);
        }
    }

    private void tickActiveShadowAttacks(MirrorBossSkillConfig.ComboFuture config,
                                         MirrorBossSkillConfig.Settings settings,
                                         ServerPlayer target) {
        Iterator<PendingShadowHit> iterator = this.pendingShadowHits.iterator();
        while (iterator.hasNext()) {
            PendingShadowHit pending = iterator.next();
            if (pending.shadow == null || !pending.shadow.isAlive()) {
                iterator.remove();
                continue;
            }
            pending.shadow.faceMirrorTarget(target);
            if (!pending.visualDone && this.skillTick >= pending.visualTick) {
                pending.visualDone = true;
                SlashBladeCompat.spawnMirrorSlashVisuals(pending.shadow, pending.hitEvent,
                        settings, settings.debugLog);
            }
            if (pending.visualDone) {
                iterator.remove();
            }
        }

        Iterator<ActiveShadowAttack> attackIterator = this.activeShadowAttacks.iterator();
        while (attackIterator.hasNext()) {
            ActiveShadowAttack attack = attackIterator.next();
            if (attack.shadow == null || !attack.shadow.isAlive()
                    || (this.skillTick >= attack.finishTick && !this.hasPendingHitFor(attack.shadow))) {
                if (attack.shadow != null && attack.shadow.isAlive()) {
                    attack.shadow.discard();
                }
                attackIterator.remove();
            }
        }
    }

    private boolean hasPendingHitFor(MirrorBossFutureShadowEntity shadow) {
        for (PendingShadowHit pending : this.pendingShadowHits) {
            if (pending.shadow == shadow) {
                return true;
            }
        }
        return false;
    }

    private void tickBetweenRounds(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.interRoundShockSent < config.interRoundShockCount
                && this.phaseTick % Math.max(1, config.interRoundShockIntervalTicks) == 0) {
            this.interRoundShockSent++;
        }
        int endTick = config.interRoundShockCount * Math.max(1, config.interRoundShockIntervalTicks)
                + config.interRoundDelayTicks;
        if (this.pendingRoundIndex == 1) {
            endTick += SECOND_ROUND_EXTRA_DELAY_TICKS;
        }
        if (this.phaseTick >= endTick && this.activeShadowAttacks.isEmpty() && this.pendingShadowHits.isEmpty()) {
            this.startShadowPrepare(config, settings, target, this.pendingRoundIndex, 0);
        }
    }

    private void startFinalCharge(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                  ServerPlayer target) {
        this.discardAllShadows();
        this.closeBarrier(target, config);
        this.boss.setMirrorRenderHidden(false);
        this.boss.setMirrorRenderAlpha(1.0F);
        this.boss.setMirrorWeaponHidden(false);
        this.boss.setMirrorNoPhysics(false);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);

        Vec3 destination = MirrorBossMovementHelper.randomAroundTargetGroundedDestination(
                this.boss, target, config.finalTeleportDistance);
        MirrorBossMovementHelper.teleportWithEnderEffects(this.boss, destination,
                MirrorBossSkillConfig.afterimage().stepCount);
        this.boss.faceMirrorTarget(target);
        this.finalPositionSyncTicks = FINAL_POSITION_SYNC_TICKS;
        this.syncBossPositionToClients();
        this.finalSlashCenter = target.position();
        this.freezeTarget(target);
        this.spawnDimensionSlashVfx(config, settings, this.finalSlashCenter);
        if (this.boss.level() instanceof ServerLevel level) {
            MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
            this.finalScreenEffectId = MirrorBossOrbitalCannonScreenEffects.playCrackAndChromatic(level, this.finalSlashCenter,
                    Math.max(config.finalSlashRadius, tuning.effectRange()),
                    tuning.chromaticStrength(),
                    FINAL_CHROMATIC_TICKS, FINAL_SCREEN_RETURN_TICKS);
            MirrorBossOrbitalCannonScreenEffects.playImpact(level, this.finalSlashCenter,
                    Math.max(config.finalSlashRadius, tuning.effectRange()));
            level.playSound(null, this.finalSlashCenter.x, this.finalSlashCenter.y, this.finalSlashCenter.z,
                    StarFantasyBossSoundRegistry.DIMENSIONAL_SLASH_1.get(), SoundSource.PLAYERS, 1.35F, 1.0F);
        }
        this.playCombo(this.boss, config.finalCombo);
        this.phase = Phase.FINAL_CHARGE;
        this.phaseTick = 0;
        this.finalExplosionDone = false;
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future final charge target={} markedForFreeze={} destination={} slashCenter={} radius={}.",
                    this.boss.getUUID(), target.getGameProfile().getName(), this.targetMarkedForFreeze, destination,
                    this.finalSlashCenter, config.finalSlashRadius);
        }
    }

    private void tickFinalCharge(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                 ServerPlayer target) {
        this.boss.faceMirrorTarget(target);
        if (this.finalPositionSyncTicks > 0) {
            this.syncBossPositionToClients();
            this.finalPositionSyncTicks--;
        }
        if (!this.finalExplosionDone && this.shouldExplodeFinalSlash(config)) {
            this.explodeFinalSlash(config, settings, target);
            this.phase = Phase.FINAL_RECOVERY;
            this.phaseTick = 0;
        }
    }

    private void tickFinalRecovery(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        if (this.finalCounterSucceeded) {
            this.boss.setMirrorWeaponHidden(true);
            SlashBladeCompat.removeMirrorBlade(this.boss);
        }
        if (this.isFinalCounterLaunchActive()) {
            this.tickFinalCounterLaunch(config, settings, target);
            return;
        }
        this.boss.faceMirrorTarget(target);
        if (this.phaseTick >= config.finalFinishDelayTicks) {
            this.finish(config, settings, target);
        }
    }

    private boolean shouldExplodeFinalSlash(MirrorBossSkillConfig.ComboFuture config) {
        int sheathTick = com.starfantasy.mirrorboss.animation.MirrorBladeMotion.sheathStartTicks(config.finalCombo);
        if (sheathTick < 0) return this.phaseTick >= config.finalSlashExplosionFallbackTicks;
        return this.phaseTick >= sheathTick
                && (com.starfantasy.mirrorboss.animation.MirrorBladeMotion.hasStartedSheath(this.boss)
                || this.phaseTick >= Math.max(sheathTick, config.finalSlashExplosionFallbackTicks) + 20);
    }

    private void explodeFinalSlash(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        this.finalExplosionDone = true;
        if (!(this.boss.level() instanceof ServerLevel level)) {
            this.releaseFrozenTarget();
            return;
        }
        Vec3 center = this.finalSlashCenter == null ? target.position() : this.finalSlashCenter;
        this.releaseFrozenTarget();
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.DIMENSIONAL_SLASH_2.get(), SoundSource.PLAYERS, 1.45F, 1.0F);
        MirrorBossNetwork.sendJudgementCutShockwave(target);
        if (this.finalMechanicFailed || this.targetMarkedForFreeze) {
            boolean killed = StarFantasyTrueKillHelper.trueKillPlayer(target,
                    "combo_future_final_slash");
            this.boss.setHealth(this.boss.getMaxHealth());
            this.boss.completeMirrorFinaleReviveIfNeeded("combo_future_final_slash_punish");
            if (settings.debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future final slash punished target={} killed={} and restored boss health to {}.",
                        this.boss.getUUID(), target.getGameProfile().getName(), killed, this.boss.getHealth());
            }
            return;
        }

        this.stopPhaseFourOpeningAndPlayCounterSound(center);
        this.playFutureCounterSuccess(level, target, center, settings);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future final slash countered center={} radius={} target={}.",
                    this.boss.getUUID(), center, config.finalSlashRadius, target.getGameProfile().getName());
        }
    }

    private void finish(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                        ServerPlayer target) {
        SlashBladeCompat.resetMirrorCombo(this.boss);
        this.boss.clearForcedMirrorSkill("combo_future");
        this.resetRuntime();
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} finished combo_future.", this.boss.getUUID());
        }
        this.boss.finishMirrorSkillRuntime(target, config.retreatDistance,
                MirrorBossSkillConfig.afterimage().stepCount);
    }

    private void cleanupInterrupted(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                    String reason) {
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future cleanup interrupted reason={} phase={} skillTick={} phaseTick={}.",
                    this.boss.getUUID(), reason, this.phase, this.skillTick, this.phaseTick);
        }
        this.stopPhaseFourOpeningSoundAround(this.boss.position());
        SlashBladeCompat.resetMirrorCombo(this.boss);
        this.resetRuntime();
    }

    private void refreshLocks(MirrorBossSkillConfig.Settings settings) {
        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.lockMirrorSpecialInvulnerability(settings.actionLockRefreshTicks + 2);
        this.boss.getNavigation().stop();
        this.boss.setTarget(null);
        this.boss.setSpeed(0.0F);
        this.boss.setDeltaMovement(Vec3.ZERO);
    }

    private void syncBossPositionToClients() {
        if (!(this.boss.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.hurtMarked = true;
        serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
        serverLevel.getChunkSource().broadcast(this.boss, new ClientboundSetEntityMotionPacket(this.boss));
    }

    private ServerPlayer getActiveTarget() {
        if (!(this.boss.level() instanceof ServerLevel serverLevel) || this.targetUuid == null) {
            return null;
        }
        if (this.startDimension != null && this.boss.level().dimension() != this.startDimension) {
            return null;
        }
        ServerPlayer target = serverLevel.getServer().getPlayerList().getPlayer(this.targetUuid);
        if (target == null || !target.isAlive() || target.level() != this.boss.level()) {
            return null;
        }
        return target;
    }

    private ServerPlayer getStoredTargetAnyLevel() {
        if (!(this.boss.level() instanceof ServerLevel serverLevel) || this.targetUuid == null) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(this.targetUuid);
    }

    private MirrorBossFutureShadowEntity spawnShadow(MirrorBossSkillConfig.ComboFuture config,
                                                     MirrorBossSkillConfig.Settings settings,
                                                     ServerPlayer target, int round, int slot) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return null;
        }
        MirrorBossFutureShadowEntity shadow = MirrorBossEntityRegistry.FUTURE_SHADOW.get().create(level);
        if (shadow == null) {
            return null;
        }
        Vec3 position = this.shadowSpawnPosition(config, target, slot);
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(target.position().subtract(position));
        shadow.moveTo(position.x, position.y, position.z, yaw == null ? target.getYRot() + 180.0F : yaw, 0.0F);
        shadow.configureFutureShadow(this.boss, target, round, slot, config.shadowMaxLifetimeTicks,
                (float) config.shadowAlpha);
        boolean spawned = level.addFreshEntity(shadow);
        if (!spawned) {
            return null;
        }
        shadow.syncMirrorAppearanceFrom(target);
        shadow.faceMirrorTarget(target);
        this.spawnedShadows.add(shadow);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future spawned shadow entity={} round={} slot={} pos={}.",
                    this.boss.getUUID(), shadow.getUUID(), round, slot, position);
        }
        return shadow;
    }

    private Vec3 shadowSpawnPosition(MirrorBossSkillConfig.ComboFuture config, ServerPlayer target, int slot) {
        Vec3 forward = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (forward.lengthSqr() < 1.0E-4D) {
            double yawRadians = Math.toRadians(target.getYRot());
            forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        }
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        double angle = this.shadowFanAngle(config, slot);
        Vec3 direction = MirrorBossMovementHelper.rotateHorizontal(forward.normalize(), Math.toRadians(angle));
        Vec3 raw = target.position().add(direction.scale(config.shadowSpawnDistance));
        Vec3 grounded = MirrorBossMovementHelper.groundedPassThroughPositionAt(
                this.boss, raw.x, target.getY() + 4.0D, raw.z);
        return grounded.add(0.0D, config.shadowYOffset, 0.0D);
    }

    private double shadowFanAngle(MirrorBossSkillConfig.ComboFuture config, int slot) {
        int orderedSlot = SHADOW_FAN_SLOT_ORDER[Mth.clamp(slot, 0, SHADOW_FAN_SLOT_ORDER.length - 1)];
        double factor = SHADOW_FAN_POINT_FACTORS[Mth.clamp(orderedSlot, 0, SHADOW_FAN_POINT_FACTORS.length - 1)];
        return config.shadowFanDegrees * factor;
    }

    private void spawnWarningRing(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                  MirrorBossFutureShadowEntity shadow, boolean canDeflect) {
        if (!settings.warningEnabled || settings.warningRadius <= 0.0D || config.shadowPrepareTicks <= 0) {
            return;
        }
        MirrorBossWarningRing.spawn(shadow, settings, config.shadowPrepareTicks,
                "combo_future", "shadow_prepare");
    }

    private boolean tryPerfectGuardDeflect(ServerPlayer target,
                                             MirrorBossFutureShadowEntity shadow,
                                             boolean canDeflect,
                                             boolean evaded,
                                             boolean wrongAttack) {
        if (!canDeflect || evaded || wrongAttack || target == null || shadow == null || !shadow.isAlive()
                || shadow.isFutureDeflected()) {
            return shadow != null && shadow.isFutureDeflected();
        }

        shadow.setFutureDeflectWindow(true, true);
        DamageSource source = this.futureGuardDamageSource(target, shadow);
        GuardProbeEvent event = new GuardProbeEvent(target, source);
        MinecraftForge.EVENT_BUS.post(event);
        return shadow.isFutureDeflected();
    }

    private DamageSource futureGuardDamageSource(ServerPlayer target, MirrorBossFutureShadowEntity shadow) {
        DamageSource base = shadow.damageSources().mobAttack(shadow);
        Vec3 sourcePosition = target.position().add(
                Vec3.directionFromRotation(0.0F, target.getYRot()).scale(2.0D));
        return new DamageSource(base.typeHolder(), shadow, shadow, sourcePosition);
    }

    private int scheduleShadowVisuals(MirrorBossSkillConfig.ComboFuture config, MirrorBossSkillConfig.Settings settings,
                                      MirrorBossFutureShadowEntity shadow, String comboId) {
        this.currentAttackFinishTick = config.shadowPostAttackTicks;
        int attackStartTick = this.skillTick;
        int firstHitOffset = this.firstHitOffsetFor(config, comboId);
        MirrorBossSkillConfig.ComboEvent comboEvent =
                new MirrorBossSkillConfig.ComboEvent("future_" + this.roundIndex + "_" + this.slotIndex, 0, comboId);
        for (MirrorBossSkillConfig.SlashHitTemplate template : this.hitTemplatesFor(config, comboId)) {
            MirrorBossSkillConfig.SlashHitEvent hitEvent = template.resolve(comboEvent);
            int visualTick = Math.max(0, hitEvent.tick - firstHitOffset);
            this.pendingShadowHits.add(new PendingShadowHit(
                    shadow,
                    hitEvent,
                    attackStartTick + visualTick
            ));
            int endTick = visualTick + config.shadowPostAttackTicks;
            this.currentAttackFinishTick = Math.max(this.currentAttackFinishTick, endTick);
        }
        return attackStartTick + this.currentAttackFinishTick;
    }

    private List<MirrorBossSkillConfig.SlashHitTemplate> hitTemplatesFor(MirrorBossSkillConfig.ComboFuture config,
                                                                         String comboId) {
        List<MirrorBossSkillConfig.SlashHitTemplate> override = config.hitEventOverrides.get(comboId);
        if (override != null) {
            return override;
        }
        List<MirrorBossSkillConfig.SlashHitTemplate> templates = MirrorBossSkillConfig.hitEvents().templates.get(comboId);
        return templates == null ? List.of() : templates;
    }

    private boolean canCurrentShadowBeDeflected() {
        return !this.currentShadowWrongAttack && this.canRoundSlotAcceptDeflect(this.roundIndex, this.slotIndex);
    }

    private boolean canScriptedShadowBeDeflected(ScriptedShadowAttack attack) {
        return attack != null
                && !attack.wrongAttack
                && this.canRoundSlotAcceptDeflect(attack.roundIndex, attack.slotIndex);
    }

    private boolean canCurrentShadowBeEvaded() {
        return this.canRoundSlotAcceptEvade(this.roundIndex, this.slotIndex);
    }

    private boolean canScriptedShadowBeEvaded(ScriptedShadowAttack attack) {
        return attack != null && this.canRoundSlotAcceptEvade(attack.roundIndex, attack.slotIndex);
    }

    private boolean canRoundSlotAcceptDeflect(int round, int slot) {
        return round <= 0 || this.expectedSecondRoundResponse(slot) == FutureResponse.DEFLECT;
    }

    private boolean canRoundSlotAcceptEvade(int round, int slot) {
        return round <= 0 || this.expectedSecondRoundResponse(slot) == FutureResponse.EVADE;
    }

    private FutureResponse resolveFutureResponse(boolean deflected, boolean evaded) {
        if (deflected) {
            return FutureResponse.DEFLECT;
        }
        if (evaded) {
            return FutureResponse.EVADE;
        }
        return FutureResponse.NONE;
    }

    private void recordFirstRoundResponse(int slot, FutureResponse response) {
        int index = Mth.clamp(slot, 0, this.firstRoundResponses.length - 1);
        this.firstRoundResponses[index] = response;
    }

    private FutureResponse firstRoundResponse(int slot) {
        int index = Mth.clamp(slot, 0, this.firstRoundResponses.length - 1);
        FutureResponse response = this.firstRoundResponses[index];
        return response == null ? FutureResponse.NONE : response;
    }

    private FutureResponse expectedSecondRoundResponse(int slot) {
        return switch (this.firstRoundResponse(slot)) {
            case DEFLECT -> FutureResponse.EVADE;
            case EVADE -> FutureResponse.DEFLECT;
            case NONE -> FutureResponse.NONE;
        };
    }

    private String expectedFutureResponseLabel(int round, int slot) {
        if (round <= 0) {
            return "deflect_or_evade";
        }
        return "opposite_of_" + this.futureResponseLabel(this.firstRoundResponse(slot))
                + ":" + this.futureResponseLabel(this.expectedSecondRoundResponse(slot));
    }

    private String futureResponseLabel(FutureResponse response) {
        return switch (response == null ? FutureResponse.NONE : response) {
            case DEFLECT -> "deflect";
            case EVADE -> "evade";
            case NONE -> "none";
        };
    }

    private String shadowComboId(MirrorBossSkillConfig.ComboFuture config, int slot) {
        return config.shadowAttackCombos.get(Mth.clamp(slot, 0, config.shadowAttackCombos.size() - 1));
    }

    private void playCombo(MirrorBossEntity entity, String comboId) {
        ResourceLocation combo = this.parseComboId(comboId);
        if (combo != null) {
            SlashBladeCompat.playMirrorComboAnimation(entity, combo);
        }
    }

    private ResourceLocation parseComboId(String comboId) {
        try {
            return new ResourceLocation(comboId);
        } catch (RuntimeException exception) {
            StarFantasyMirrorBossMod.LOGGER.warn("Ignoring invalid mirror boss combo_future combo id '{}'.", comboId);
            return null;
        }
    }

    private void playTakeoffShockwave(MirrorBossSkillConfig.ComboFuture config,
                                      MirrorBossSkillConfig.Settings settings, Vec3 center) {
        if (!config.takeoffShockwaveEnabled || config.takeoffShockwaveRadius <= 0.0D
                || !(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        int affectedPlayers = this.pushPlayersInShockwave(level, center, config.takeoffShockwaveRadius);
        if (config.takeoffShockwaveDurationTicks > 0) {
            MirrorBossShockwaveRingEntity.spawn(level,
                    new Vec3(center.x, center.y + 0.03D, center.z),
                    config.takeoffShockwaveDurationTicks,
                    (float) config.takeoffShockwaveRadius);
        }
        float pitch = 0.78F + this.boss.getRandom().nextFloat() * 0.08F;
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.HOSTILE,
                1.9F,
                pitch);
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future takeoff shockwave center={} radius={} affectedPlayers={}.",
                    this.boss.getUUID(), center, config.takeoffShockwaveRadius, affectedPlayers);
        }
    }

    private int pushPlayersInShockwave(ServerLevel level, Vec3 center, double radius) {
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

    private void openBarrier(ServerPlayer target, MirrorBossSkillConfig.ComboFuture config) {
        MirrorBossNetwork.sendOpenRedBarrier(target, config.redBarrierOpenTicks,
                (float) config.redBarrierShockScale,
                (float) config.redBarrierShockStrength,
                (float) config.redBarrierStrength);
        this.barrierOpen = true;
    }

    private void closeBarrier(ServerPlayer target, MirrorBossSkillConfig.ComboFuture config) {
        if (!this.barrierOpen || target == null) {
            this.barrierOpen = false;
            return;
        }
        MirrorBossNetwork.sendCloseRedBarrier(target, config.redBarrierCloseTicks);
        this.barrierOpen = false;
    }

    private void closeBarrierToStoredTarget(MirrorBossSkillConfig.ComboFuture config) {
        if (!this.barrierOpen) {
            return;
        }
        this.closeBarrier(this.getStoredTargetAnyLevel(), config);
    }

    private void showRoundTip(ServerPlayer target, int round, MirrorBossSkillConfig.ComboFuture config) {
        String key = round == 1 ? FUTURE_TIP_ROUND_2 : FUTURE_TIP_ROUND_1;
        MirrorBossNetwork.sendFutureTip(target, key, config.futureTipDurationTicks, FUTURE_TIP_FADE_TICKS);
    }

    private void showFutureProphecyMessage(ServerPlayer target) {
        Component message = Component.translatable(FUTURE_PROPHECY_KEY).withStyle(ChatFormatting.RED);
        target.displayClientMessage(message, true);
        target.sendSystemMessage(message);
    }

    private void clearFutureTipToStoredTarget() {
        MirrorBossNetwork.sendClearFutureTip(this.getStoredTargetAnyLevel());
    }

    private void freezeTarget(ServerPlayer target) {
        this.targetFrozen = true;
        this.frozenPosition = target.position();
        this.tickFrozenTarget(target);
    }

    private void tickFrozenTarget(ServerPlayer target) {
        if (!this.targetFrozen || target == null || !target.isAlive() || target.level() != this.boss.level()) {
            return;
        }
        target.teleportTo(this.frozenPosition.x, this.frozenPosition.y, this.frozenPosition.z);
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;
        target.hurtMarked = true;
        target.connection.send(new ClientboundSetEntityMotionPacket(target));
    }

    private void releaseFrozenTarget() {
        ServerPlayer target = this.getStoredTargetAnyLevel();
        if (target != null) {
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
            target.connection.send(new ClientboundSetEntityMotionPacket(target));
        }
        this.targetFrozen = false;
        this.frozenPosition = Vec3.ZERO;
    }

    private void spawnDimensionSlashVfx(MirrorBossSkillConfig.ComboFuture config,
                                        MirrorBossSkillConfig.Settings settings,
                                        Vec3 slashCenter) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = slashCenter.add(0.0D, config.dimensionSlashParticleYOffset, 0.0D);
        boolean vfxSpawned = false;
        if (config.dimensionSlashVfxEnabled) {
            level.sendParticles(MirrorBossParticleRegistry.DIMENSION_SLASH.get(), center.x, center.y, center.z,
                    0, config.dimensionSlashEffectRangeScale,
                    config.dimensionSlashFineLineCount + 1.0D, config.dimensionSlashHeroLineCount + 1.0D, 1.0D);
            vfxSpawned = true;
        }
        if (!vfxSpawned && config.fallbackJudgementCutEnabled) {
            SlashBladeCompat.spawnMirrorJudgementCutVisual(this.boss, center, config.fallbackJudgementCutLifetime,
                    config.fallbackJudgementCutColor, config.fallbackJudgementCutScale, false, settings.debugLog);
        }
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future dimension slash vfx center={} internalVfxSpawned={} rangeScale={} fineLines={} heroLines={} fallbackEnabled={}.",
                    this.boss.getUUID(), center, vfxSpawned, config.dimensionSlashEffectRangeScale,
                    config.dimensionSlashFineLineCount, config.dimensionSlashHeroLineCount,
                    config.fallbackJudgementCutEnabled);
        }
    }

    private void discardCurrentShadow() {
        if (this.currentShadow != null && this.currentShadow.isAlive()) {
            this.removeShadowDash(this.currentShadow);
            this.currentShadow.discard();
        }
        this.currentShadow = null;
    }

    private void discardAllShadows() {
        this.discardCurrentShadow();
        this.discardAllScriptedShadows();
        for (ActiveShadowAttack attack : this.activeShadowAttacks) {
            if (attack.shadow != null && attack.shadow.isAlive()) {
                this.removeShadowDash(attack.shadow);
                attack.shadow.discard();
            }
        }
        this.activeShadowAttacks.clear();
        for (MirrorBossFutureShadowEntity shadow : this.spawnedShadows) {
            if (shadow != null && shadow.isAlive()) {
                this.removeShadowDash(shadow);
                shadow.discard();
            }
        }
        this.spawnedShadows.clear();
        this.activeShadowDashes.clear();
    }

    private void playFutureCounterSuccess(ServerLevel level, ServerPlayer target, Vec3 center,
                                          MirrorBossSkillConfig.Settings settings) {
        this.finalCounterSucceeded = true;
        MirrorBossParryVisuals.playFutureCounterParry(this.boss, target);
        target.addEffect(new MobEffectInstance(StarFantasyBossMobEffectRegistry.TRANSCEND_POWER.get(),
                800, 0, true, true, true));

        this.startFinalCounterLaunch(target);
        this.boss.playMirrorScriptedHurtAnimation();
        this.boss.setMirrorWeaponHidden(true);
        SlashBladeCompat.removeMirrorBlade(this.boss);
        this.showTranscendDestinyMessages(target);
        this.awardTranscendDestinyAdvancement(target);

        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future counter success center={} target={}.",
                    this.boss.getUUID(), center, target.getGameProfile().getName());
        }
    }

    private void playPhaseFourOpeningSound() {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        this.playNotifySoundAround(level, this.boss.position(),
                StarFantasyBossSoundRegistry.MIRROR_BOSS_END_1.get(), 1.0F, 1.0F, false);
    }

    private void stopPhaseFourOpeningAndPlayCounterSound(Vec3 center) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        this.playNotifySoundAround(level, center,
                StarFantasyBossSoundRegistry.MIRROR_BOSS_END_2.get(), 1.0F, 1.0F, true);
    }

    private void stopPhaseFourOpeningSoundAround(Vec3 center) {
        if (!(this.boss.level() instanceof ServerLevel level)) {
            return;
        }
        AABB bounds = new AABB(center, center).inflate(PHASE_FOUR_SOUND_RANGE);
        double rangeSqr = PHASE_FOUR_SOUND_RANGE * PHASE_FOUR_SOUND_RANGE;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.position().distanceToSqr(center) <= rangeSqr)) {
            player.connection.send(new ClientboundStopSoundPacket(
                    StarFantasyBossesMod.id("mirror_boss_end_1"), SoundSource.RECORDS));
        }
    }

    private void playNotifySoundAround(ServerLevel level, Vec3 center, SoundEvent sound,
                                       float volume, float pitch, boolean stopOpeningFirst) {
        if (sound == null) {
            return;
        }
        AABB bounds = new AABB(center, center).inflate(PHASE_FOUR_SOUND_RANGE);
        double rangeSqr = PHASE_FOUR_SOUND_RANGE * PHASE_FOUR_SOUND_RANGE;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, bounds,
                player -> player.isAlive() && !player.isSpectator()
                        && player.position().distanceToSqr(center) <= rangeSqr)) {
            if (stopOpeningFirst) {
                player.connection.send(new ClientboundStopSoundPacket(
                        StarFantasyBossesMod.id("mirror_boss_end_1"), SoundSource.RECORDS));
            }
            player.playNotifySound(sound, SoundSource.RECORDS, volume, pitch);
        }
    }

    private void startFinalCounterLaunch(ServerPlayer target) {
        Vec3 away = this.boss.position().subtract(target.position());
        Vec3 horizontalAway = new Vec3(away.x, 0.0D, away.z);
        if (horizontalAway.lengthSqr() < 1.0E-4D) {
            Vec3 look = target.getLookAngle();
            horizontalAway = new Vec3(-look.x, 0.0D, -look.z);
        }
        if (horizontalAway.lengthSqr() < 1.0E-4D) {
            horizontalAway = new Vec3(0.0D, 0.0D, 1.0D);
        }

        Vec3 start = this.boss.position();
        this.finalCounterLaunchStart = start;
        this.finalCounterLaunchEnd = start.add(horizontalAway.normalize().scale(FINAL_COUNTER_LAUNCH_DISTANCE));
        this.finalCounterLaunchTick = 0;
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.setOnGround(false);
        this.boss.hasImpulse = true;
        this.boss.hurtMarked = true;
        this.syncBossPositionToClients();
    }

    private boolean isFinalCounterLaunchActive() {
        return this.finalCounterSucceeded && this.finalCounterLaunchTick < FINAL_COUNTER_LAUNCH_TICKS
                && this.finalCounterLaunchStart != null && this.finalCounterLaunchEnd != null;
    }

    private void tickFinalCounterLaunch(MirrorBossSkillConfig.ComboFuture config,
                                        MirrorBossSkillConfig.Settings settings,
                                        ServerPlayer target) {
        this.finalCounterLaunchTick++;
        double progress = Mth.clamp(this.finalCounterLaunchTick / (double) FINAL_COUNTER_LAUNCH_TICKS, 0.0D, 1.0D);
        Vec3 horizontal = this.finalCounterLaunchStart.lerp(this.finalCounterLaunchEnd, progress);
        double arcY = FINAL_COUNTER_LAUNCH_HEIGHT * 4.0D * progress * (1.0D - progress);
        this.boss.teleportTo(horizontal.x, this.finalCounterLaunchStart.y + arcY, horizontal.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.setOnGround(false);
        this.boss.hasImpulse = true;
        this.boss.hurtMarked = true;
        this.syncBossPositionToClients();
        if (this.finalCounterLaunchTick >= FINAL_COUNTER_LAUNCH_TICKS) {
            this.startComboEndAfterCounterLaunch(config, settings, target);
        }
    }

    private void startComboEndAfterCounterLaunch(MirrorBossSkillConfig.ComboFuture config,
                                                 MirrorBossSkillConfig.Settings settings,
                                                 ServerPlayer target) {
        this.boss.clearForcedMirrorSkill("combo_future");
        this.resetRuntime();
        this.boss.setForcedMirrorSkill("combo_end");
        boolean started = this.boss.startForcedMirrorSkillNow("combo_end", "combo_future_counter_launch_end");
        if (settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} combo_future counter launch ended; combo_end started={} target={}.",
                    this.boss.getUUID(), started, target.getGameProfile().getName());
        }
    }

    private void showTranscendDestinyMessages(ServerPlayer target) {
        target.displayClientMessage(Component.translatable("message.starfantasy_bosses.combo_future.destiny_surpassed").withStyle(ChatFormatting.YELLOW), true);
        target.sendSystemMessage(Component.translatable("message.starfantasy_bosses.combo_future.transcendence",
                    Component.translatable("effect.star_fantasy.transcend_power"))
                .withStyle(ChatFormatting.YELLOW));
    }

    private void awardTranscendDestinyAdvancement(ServerPlayer target) {
        Advancement advancement = target.server.getAdvancements().getAdvancement(TRANSCEND_DESTINY_ADVANCEMENT);
        if (advancement != null) {
            target.getAdvancements().award(advancement, "transcend_destiny");
        }
    }

    private static float scaledDamage(double baseDamage, MirrorBossSkillConfig.Settings settings) {
        double multiplier = settings == null ? 1.0D : Mth.clamp(settings.damageMultiplier, 0.0D, 1000.0D);
        return (float) Math.max(0.0D, baseDamage * multiplier);
    }

    private static final class ActiveShadowAttack {
        private final MirrorBossFutureShadowEntity shadow;
        private final int finishTick;

        private ActiveShadowAttack(MirrorBossFutureShadowEntity shadow, int finishTick) {
            this.shadow = shadow;
            this.finishTick = finishTick;
        }
    }

    private static final class ShadowDash {
        private final MirrorBossFutureShadowEntity shadow;
        private final Vec3 startPosition;
        private final Vec3 destination;
        private final int durationTicks;
        private int tick;

        private ShadowDash(MirrorBossFutureShadowEntity shadow, Vec3 startPosition, Vec3 destination,
                           int durationTicks) {
            this.shadow = shadow;
            this.startPosition = startPosition;
            this.destination = destination;
            this.durationTicks = durationTicks;
            this.tick = 0;
        }
    }

    private static final class PendingShadowHit {
        private final MirrorBossFutureShadowEntity shadow;
        private final MirrorBossSkillConfig.SlashHitEvent hitEvent;
        private final int visualTick;
        private boolean visualDone;

        private PendingShadowHit(MirrorBossFutureShadowEntity shadow,
                                 MirrorBossSkillConfig.SlashHitEvent hitEvent, int visualTick) {
            this.shadow = shadow;
            this.hitEvent = hitEvent;
            this.visualTick = visualTick;
        }
    }

    private static final class ScriptedShadowAttack {
        private final ScriptedShadowKind kind;
        private final MirrorBossFutureShadowEntity shadow;
        private final int roundIndex;
        private final int slotIndex;
        private final int warningTicks;
        private final double groundY;
        private int age;
        private boolean comboStarted;
        private boolean damageDone;
        private boolean fading;
        private boolean evaded;
        private boolean wrongAttack;
        private int fadeAge;
        private boolean dashActive;
        private int dashAge;
        private int dashDurationTicks;
        private Vec3 dashStart;
        private Vec3 dashEnd;

        private ScriptedShadowAttack(ScriptedShadowKind kind, MirrorBossFutureShadowEntity shadow,
                                     int roundIndex, int slotIndex, int warningTicks, double groundY) {
            this.kind = kind;
            this.shadow = shadow;
            this.roundIndex = roundIndex;
            this.slotIndex = slotIndex;
            this.warningTicks = warningTicks;
            this.groundY = groundY;
        }

        private static ScriptedShadowAttack create(ScriptedShadowKind kind, MirrorBossFutureShadowEntity shadow,
                                                   int roundIndex, int slotIndex, double groundY) {
            int warningTicks = kind == ScriptedShadowKind.A5EX ? 25 : 20;
            return new ScriptedShadowAttack(kind, shadow, roundIndex, slotIndex, warningTicks, groundY);
        }

        private void startFade() {
            this.fading = true;
            this.fadeAge = 0;
            if (this.shadow != null) {
                this.shadow.setFutureDeflectWindow(false, false);
            }
        }
    }
}
