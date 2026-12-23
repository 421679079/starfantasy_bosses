package com.starfantasy.mirrorboss.entity.skill;

import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossWorldWillEntity;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossAfterimages;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossOrbitalCannonEntity;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossStarArrowEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossComboEndSkill {
    private static final String NO_GRAVITY_REASON = "combo_end";
    private static final int CLOCKWISE_SIGN = -1;
    private static final int COMBO_END_DIVE_ROUNDS = 2;
    private static final int DRAW_TICKS = 10;
    private static final float DRAW_BODY_PITCH = 62.0F;
    private static final int BOSS_KILL_DELAY_AFTER_EXPLOSION = 40;
    private static final int STAR_ARROW_LAUNCH_SOUND_INTERVAL = 4;
    private static final double STAR_ARROW_LAUNCH_SOUND_PLAYER_DISTANCE = 6.0D;
    private static final ResourceLocation COMBO_END_ADVANCEMENT =
            StarFantasyMirrorBossMod.id("combo_end");

    private enum Phase {
        NONE,
        UNFOLD,
        DIVE_TRACK,
        DIVE,
        RETURN_TO_ORBIT,
        ORBIT,
        FINAL_CLIMB,
        DRAW,
        CANNON
    }

    private final MirrorBossEntity boss;
    private boolean active;
    private Phase phase = Phase.NONE;
    private int skillTick;
    private int phaseTick;
    private int ordinaryDiveCount;
    private int orbitDirection = CLOCKWISE_SIGN;
    private int hitCooldownTicks;
    private int travelTicks;
    private double orbitAngle;
    private Vec3 castStartPosition = Vec3.ZERO;
    private Vec3 cannonSourcePosition = Vec3.ZERO;
    private Vec3 cannonGroundPosition = Vec3.ZERO;
    private Vec3 previousFlightPosition = Vec3.ZERO;
    private Vec3 diveStartPosition = Vec3.ZERO;
    private Vec3 diveEndPosition = Vec3.ZERO;
    private Vec3 diveTrackDirection = new Vec3(1.0D, 0.0D, 0.0D);
    private Vec3 lastDiveDirection = new Vec3(1.0D, 0.0D, 0.0D);
    private Vec3 travelStartPosition = Vec3.ZERO;
    private Vec3 travelEndPosition = Vec3.ZERO;
    private Vec3 lastFlightMotion = Vec3.ZERO;
    private float lastFlightYaw;
    private float lastFlightPitch;
    private boolean hasFlightRotation;
    private boolean hasPreviousFlightPosition;
    private boolean diveTrackEnteredSuccessRadius;
    private boolean cannonSpawned;
    private boolean explosionDamageApplied;
    private boolean finalKillApplied;
    private boolean finalClimbWarningSent;
    private boolean orbitalBurstSurvivedWithWorldBlessing;
    private MirrorBossWorldWillEntity worldWill;
    private int orbitalTick;
    private int orbitStarArrowLaunchSoundCounter;
    private int lastCannonCountdownSecond;
    private int finalClimbCenterStarFromColor = -1;
    private int finalClimbCenterStarTicks = 1;
    private String pendingDiveLabel = "orbit";

    public MirrorBossComboEndSkill(MirrorBossEntity boss) {
        this.boss = boss;
    }

    public boolean isActive() {
        return this.active;
    }

    public void resetRuntime() {
        this.active = false;
        this.phase = Phase.NONE;
        this.skillTick = 0;
        this.phaseTick = 0;
        this.ordinaryDiveCount = 0;
        this.orbitDirection = CLOCKWISE_SIGN;
        this.hitCooldownTicks = 0;
        this.travelTicks = 0;
        this.orbitAngle = 0.0D;
        this.castStartPosition = Vec3.ZERO;
        this.cannonSourcePosition = Vec3.ZERO;
        this.cannonGroundPosition = Vec3.ZERO;
        this.previousFlightPosition = Vec3.ZERO;
        this.diveStartPosition = Vec3.ZERO;
        this.diveEndPosition = Vec3.ZERO;
        this.diveTrackDirection = new Vec3(1.0D, 0.0D, 0.0D);
        this.lastDiveDirection = new Vec3(1.0D, 0.0D, 0.0D);
        this.travelStartPosition = Vec3.ZERO;
        this.travelEndPosition = Vec3.ZERO;
        this.lastFlightMotion = Vec3.ZERO;
        this.lastFlightYaw = 0.0F;
        this.lastFlightPitch = 0.0F;
        this.hasFlightRotation = false;
        this.hasPreviousFlightPosition = false;
        this.diveTrackEnteredSuccessRadius = false;
        this.cannonSpawned = false;
        this.explosionDamageApplied = false;
        this.finalKillApplied = false;
        this.finalClimbWarningSent = false;
        this.orbitalBurstSurvivedWithWorldBlessing = false;
        this.discardWorldWill();
        this.orbitalTick = 0;
        this.orbitStarArrowLaunchSoundCounter = 0;
        this.lastCannonCountdownSecond = -1;
        this.finalClimbCenterStarFromColor = -1;
        this.finalClimbCenterStarTicks = 1;
        this.pendingDiveLabel = "orbit";
        this.boss.setMirrorFinaleSkillActiveForMusic(false);
        this.boss.setMirrorFlightCenterStarActive(false);
        this.boss.setMirrorFlightCenterStarFixedColor(-1);
        this.boss.setMirrorFlightCenterStarOrbitalColorStartTick(-1);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.clearMirrorFlightRotation();
        this.boss.setMirrorBowVisualActive(false);
        this.boss.setMirrorNoPhysics(false);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setDeltaMovement(Vec3.ZERO);
    }

    public boolean start(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                         String reason) {
        if (this.active) {
            return false;
        }
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (!this.isValidTarget(target)) {
            return false;
        }

        this.resetRuntime();
        this.active = true;
        this.phase = Phase.UNFOLD;
        this.skillTick = 0;
        this.phaseTick = 0;
        this.castStartPosition = this.boss.position();
        this.boss.setForcedMirrorSkill("combo_end");
        this.boss.setMirrorPhase(4);
        this.boss.setMirrorFinaleSkillActiveForMusic(true);

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
        this.boss.setMirrorFlightCenterStarActive(true);
        this.boss.setMirrorFlightCenterStarFixedColor(-1);
        this.boss.setMirrorFlightCenterStarOrbitalColorStartTick(-1);
        this.boss.setMirrorCreativeFlyingVisualActive(config.unfoldCreativeFlyingVisualEnabled);
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.clearMirrorFlightRotation();
        this.boss.setMirrorBowVisualActive(false);
        SlashBladeCompat.removeMirrorBlade(this.boss);
        this.boss.getNavigation().stop();

        Vec3 takeoff = this.airPositionOverBoss(this.castStartPosition, config.flightHeight);
        this.playTakeoffShockwave(config, settings, this.castStartPosition);
        this.previousFlightPosition = this.castStartPosition;
        this.hasPreviousFlightPosition = true;
        MirrorBossAfterimages.spawnTrail(this.boss, this.castStartPosition, takeoff,
                settings, config.takeoffAfterimageCount);
        MirrorBossMovementHelper.playTeleportEffects(this.boss, this.castStartPosition);
        this.moveBossForFlight(takeoff, settings, "takeoff");
        MirrorBossMovementHelper.playTeleportEffects(this.boss, takeoff);
        this.previousFlightPosition = takeoff;
        this.faceTargetDuringUnfold(target);

        this.debug(settings, "Mirror boss {} started combo_end fly prelude reason={} target={} takeoff={} unfoldTicks={} diveRounds={} orbitRadius={} orbitSpeed={}.",
                this.boss.getUUID(), reason, target.getGameProfile().getName(), takeoff,
                config.unfoldTicks, COMBO_END_DIVE_ROUNDS, config.orbitRadius, config.orbitSpeed);
        return true;
    }

    public void tickActive(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings) {
        if (!this.active) {
            return;
        }
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (!this.isValidTarget(target)) {
            this.finishInterrupted(settings, "target_invalid");
            return;
        }

        this.skillTick++;
        this.phaseTick++;
        if (this.hitCooldownTicks > 0) {
            this.hitCooldownTicks--;
        }

        this.boss.lockMirrorAction(settings.actionLockRefreshTicks);
        this.boss.lockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setMirrorNoPhysics(true);
        this.boss.setMirrorFlightCenterStarActive(true);
        this.boss.setMirrorFlightCenterStarFixedColor(-1);
        this.boss.setMirrorCreativeFlyingVisualActive(this.phase == Phase.UNFOLD
                && config.unfoldCreativeFlyingVisualEnabled);
        this.refreshFallFlyingVisual(config);
        this.updateFlightRollVisual(config);
        this.boss.setMirrorBowVisualActive(this.phase == Phase.DRAW || this.phase == Phase.CANNON);
        if (this.phase == Phase.DRAW || this.phase == Phase.CANNON) {
            this.boss.refreshMirrorBowVisualUse();
        } else {
            SlashBladeCompat.removeMirrorBlade(this.boss);
        }
        this.boss.getNavigation().stop();
        this.boss.fallDistance = 0.0F;

        switch (this.phase) {
            case UNFOLD -> this.tickUnfold(config, settings, target);
            case DIVE_TRACK -> this.tickDiveTrack(config, settings, target);
            case DIVE -> this.tickDive(config, settings, target);
            case RETURN_TO_ORBIT -> this.tickReturnToOrbit(config, settings, target);
            case ORBIT -> this.tickOrbit(config, settings, target);
            case FINAL_CLIMB -> this.tickFinalClimb(config, settings, target);
            case DRAW -> this.tickDraw(settings);
            case CANNON -> this.tickCannon(settings, target);
            case NONE -> this.finishInterrupted(settings, "phase_none");
        }
    }

    private void tickUnfold(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                            ServerPlayer target) {
        this.moveBossForFlight(this.boss.position(), settings, "unfold_hold");
        this.faceTargetDuringUnfold(target);
        if (this.phaseTick >= config.unfoldTicks) {
            this.startOrdinaryDive(config, settings, target, "initial");
        }
    }

    private void faceTargetDuringUnfold(ServerPlayer target) {
        Vec3 delta = target.position().subtract(this.boss.position());
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(delta);
        if (yaw == null) {
            yaw = this.hasFlightRotation ? this.lastFlightYaw : this.boss.getYRot();
        }
        this.lastFlightYaw = yaw;
        this.lastFlightPitch = 0.0F;
        this.hasFlightRotation = true;
        this.boss.setMirrorFlightRotation(yaw, 0.0F);
    }

    private void startOrdinaryDive(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target, String label) {
        this.phase = Phase.DIVE;
        this.phaseTick = 0;
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.diveStartPosition = this.boss.position();
        Vec3 targetCenter = this.targetCenter(target);
        Vec3 horizontal = new Vec3(targetCenter.x - this.diveStartPosition.x, 0.0D,
                targetCenter.z - this.diveStartPosition.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = this.horizontalFallbackDirection(target);
        }
        this.lastDiveDirection = horizontal.normalize();
        Vec3 impact = MirrorBossMovementHelper.groundedTargetPosition(this.boss, target)
                .add(0.0D, config.diveTargetYOffset, 0.0D);
        this.diveEndPosition = this.clampedFlightPosition(
                impact.add(this.lastDiveDirection.scale(config.diveOvershootDistance)));
        this.previousFlightPosition = this.diveStartPosition;
        this.boss.setMirrorFallFlyingVisual(true);
        this.debug(settings, "Mirror boss {} combo_end dive start label={} completedDives={} from={} to={} direction={} ticks={}.",
                this.boss.getUUID(), label, this.ordinaryDiveCount, this.diveStartPosition, this.diveEndPosition,
                this.lastDiveDirection, config.diveTicks);
    }

    private void startTrackingDive(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target, String label) {
        this.phase = Phase.DIVE_TRACK;
        this.phaseTick = 0;
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.pendingDiveLabel = label;
        Vec3 start = this.boss.position();
        Vec3 targetCenter = this.targetCenter(target);
        Vec3 horizontal = new Vec3(targetCenter.x - start.x, 0.0D, targetCenter.z - start.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = this.horizontalFallbackDirection(target);
        }
        this.lastDiveDirection = horizontal.normalize();

        Vec3 currentDirection = this.lastFlightMotion.lengthSqr() < 1.0E-4D
                ? this.horizontalRight(this.lastDiveDirection).scale(this.orbitDirection)
                : this.lastFlightMotion;
        if (currentDirection.lengthSqr() < 1.0E-4D) {
            currentDirection = this.lastDiveDirection;
        }
        this.diveTrackDirection = currentDirection.normalize();
        this.diveTrackEnteredSuccessRadius = false;
        this.previousFlightPosition = start;
        this.boss.setMirrorFallFlyingVisual(true);
        this.debug(settings, "Mirror boss {} combo_end tracking dive start label={} completedDives={} from={} direction={} target={} speed={} turnDegrees={} successDistance={} maxTicks={}.",
                this.boss.getUUID(), label, this.ordinaryDiveCount, start, this.diveTrackDirection,
                target.position(), config.diveTrackSpeed, config.diveTrackTurnDegreesPerTick,
                config.diveTrackSuccessDistance, config.diveTrackMaxTicks);
    }

    private void tickDiveTrack(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                               ServerPlayer target) {
        Vec3 current = this.boss.position();
        Vec3 previous = this.previousFlightPosition;
        Vec3 targetCenter = this.targetCenter(target);
        Vec3 groundedTarget = MirrorBossMovementHelper.groundedTargetPosition(this.boss, target)
                .add(0.0D, config.diveTargetYOffset, 0.0D);
        double horizontalDistance = horizontalDistance(current, targetCenter);
        double successRadius = Math.max(0.1D, config.diveTrackSuccessDistance);
        double heightDistance = Math.max(successRadius + 0.1D, config.diveTrackHeightDistance);
        double heightFactor = Mth.clamp((horizontalDistance - successRadius) / (heightDistance - successRadius),
                0.0D, 1.0D);
        double desiredY = groundedTarget.y + config.flightHeight * heightFactor;
        double nextYTarget = Math.min(current.y, desiredY);
        Vec3 seekPoint = new Vec3(targetCenter.x, nextYTarget, targetCenter.z);
        Vec3 desiredDirection = seekPoint.subtract(current);
        if (desiredDirection.lengthSqr() < 1.0E-4D) {
            desiredDirection = this.lastDiveDirection;
        }
        this.diveTrackDirection = this.rotateDirectionToward(this.diveTrackDirection, desiredDirection.normalize(),
                Math.toRadians(config.diveTrackTurnDegreesPerTick));
        Vec3 position = this.clampedFlightPosition(current.add(this.diveTrackDirection.scale(config.diveTrackSpeed)));
        if (position.y > current.y) {
            position = new Vec3(position.x, current.y, position.z);
        }
        this.moveBossForFlight(position, settings, "dive_track");
        this.tryDiveDamage(config, settings, target, previous, position);
        double successHorizontalDistance = horizontalDistance(position, targetCenter);
        if (successHorizontalDistance <= successRadius) {
            this.diveTrackEnteredSuccessRadius = true;
        }
        double heightGap = position.y - groundedTarget.y;
        boolean heightReached = heightGap <= config.diveTrackSuccessHeightTolerance;
        boolean success = heightReached && (this.diveTrackEnteredSuccessRadius
                || successHorizontalDistance <= successRadius);
        boolean timedOut = this.phaseTick >= config.diveTrackMaxTicks;
        if (success || timedOut) {
            this.ordinaryDiveCount++;
            Vec3 passThroughDirection = this.horizontalDirection(this.diveTrackDirection, this.lastDiveDirection);
            this.startReturnToOrbit(config, settings, target, passThroughDirection);
        }
    }

    private void tickDive(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                          ServerPlayer target) {
        double progress = this.ordinaryDiveProgress(Mth.clamp(this.phaseTick / (double) config.diveTicks,
                0.0D, 1.0D));
        Vec3 position = this.diveStartPosition.lerp(this.diveEndPosition, progress);
        Vec3 previous = this.previousFlightPosition;
        this.moveBossForFlight(position, settings, "dive");
        this.tryDiveDamage(config, settings, target, previous, position);
        if (this.phaseTick >= config.diveTicks) {
            this.ordinaryDiveCount++;
            this.startReturnToOrbit(config, settings, target);
        }
    }

    private void startReturnToOrbit(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target) {
        this.startReturnToOrbit(config, settings, target, null);
    }

    private void startReturnToOrbit(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                                    ServerPlayer target, Vec3 preferredRadialDirection) {
        this.phase = Phase.RETURN_TO_ORBIT;
        this.phaseTick = 0;
        this.travelStartPosition = this.boss.position();
        Vec3 radial = preferredRadialDirection == null ? Vec3.ZERO
                : new Vec3(preferredRadialDirection.x, 0.0D, preferredRadialDirection.z);
        if (radial.lengthSqr() < 1.0E-4D) {
            radial = new Vec3(this.travelStartPosition.x - target.getX(), 0.0D,
                    this.travelStartPosition.z - target.getZ());
        }
        if (radial.lengthSqr() < 1.0E-4D) {
            radial = this.lastDiveDirection;
        }
        Vec3 orbitPoint = new Vec3(
                target.getX() + radial.normalize().x * config.orbitRadius,
                target.getY() + config.flightHeight,
                target.getZ() + radial.normalize().z * config.orbitRadius
        );
        this.travelEndPosition = this.clampedFlightPosition(orbitPoint);
        this.travelTicks = this.ticksForDistance(this.travelStartPosition.distanceTo(this.travelEndPosition),
                config.returnSpeed);
        this.orbitDirection = this.orbitDirectionForCompletedDives();
        MirrorBossAfterimages.spawnTrail(this.boss, this.travelStartPosition, this.travelEndPosition,
                settings, config.returnAfterimageCount);
        this.debug(settings, "Mirror boss {} combo_end return to orbit completedDives={} from={} to={} travelTicks={} orbitDirection={}.",
                this.boss.getUUID(), this.ordinaryDiveCount, this.travelStartPosition, this.travelEndPosition,
                this.travelTicks, this.orbitDirection);
    }

    private void tickReturnToOrbit(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                                   ServerPlayer target) {
        double progress = Mth.clamp(this.phaseTick / (double) this.travelTicks, 0.0D, 1.0D);
        Vec3 position = this.travelStartPosition.lerp(this.travelEndPosition, progress);
        this.moveBossForFlight(position, settings, "return_to_orbit");
        if (this.phaseTick >= this.travelTicks) {
            this.orbitAngle = this.angleAroundTarget(target, this.boss.position());
            this.phase = Phase.ORBIT;
            this.phaseTick = 0;
        }
    }

    private void tickOrbit(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                           ServerPlayer target) {
        double angularSpeed = config.orbitSpeed / Math.max(0.1D, config.orbitRadius);
        this.orbitAngle += this.orbitDirection * angularSpeed;
        Vec3 position = new Vec3(
                target.getX() + Math.cos(this.orbitAngle) * config.orbitRadius,
                target.getY() + config.flightHeight,
                target.getZ() + Math.sin(this.orbitAngle) * config.orbitRadius
        );
        this.moveBossForFlight(this.clampedFlightPosition(position), settings, "orbit");
        this.tickOrbitStarArrowVolley(config, settings, target);
        this.warnBeforeFinalClimb(config, target);
        if (this.phaseTick >= config.orbitTicks) {
            if (this.ordinaryDiveCount < COMBO_END_DIVE_ROUNDS) {
                this.startTrackingDive(config, settings, target, "orbit_" + this.ordinaryDiveCount);
            } else {
                this.startFinalClimb(config, settings);
            }
        }
    }

    private void startFinalClimb(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings) {
        this.phase = Phase.FINAL_CLIMB;
        this.phaseTick = 0;
        this.travelStartPosition = this.boss.position();
        this.updateCannonPositionsFromBossXz(this.travelStartPosition);
        this.travelEndPosition = this.cannonSourcePosition;
        this.travelTicks = this.ticksForDistance(this.travelStartPosition.distanceTo(this.travelEndPosition),
                config.finalClimbSpeed);
        this.finalClimbCenterStarFromColor = defaultCenterStarColor(this.boss.tickCount);
        this.finalClimbCenterStarTicks = Math.max(1, this.travelTicks);
        this.boss.setMirrorFlightCenterStarOrbitalColorStartTick(-1);
        this.debug(settings, "Mirror boss {} combo_end final climb from={} to={} ground={} ticks={}.",
                this.boss.getUUID(), this.travelStartPosition, this.travelEndPosition,
                this.cannonGroundPosition, this.travelTicks);
    }

    private void tickFinalClimb(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                                ServerPlayer target) {
        double progress = Mth.clamp(this.phaseTick / (double) this.travelTicks, 0.0D, 1.0D);
        Vec3 position = this.travelStartPosition.lerp(this.travelEndPosition, progress);
        this.moveBossForFlight(position, settings, "final_climb");
        this.updateFinalClimbCenterStarColor();
        if (this.phaseTick >= this.travelTicks) {
            this.boss.setMirrorFlightCenterStarFixedColor(MirrorBossOrbitalCannonTuning.current().colorPink());
            this.startDraw(settings, target);
        }
    }

    private void startDraw(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.phase = Phase.DRAW;
        this.phaseTick = 0;
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.setMirrorFallFlyingVisual(true);
        this.boss.setMirrorBowVisualActive(true);
        this.boss.setMirrorFlightCenterStarOrbitalColorStartTick(this.boss.tickCount + DRAW_TICKS);
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(target.position().subtract(this.boss.position()));
        if (yaw != null) {
            this.lastFlightYaw = yaw;
        }
        this.lastFlightPitch = DRAW_BODY_PITCH;
        this.hasFlightRotation = true;
        this.moveBossForCannon(this.cannonSourcePosition);
        this.debug(settings, "Mirror boss {} combo_end reached cannon source={} ground={}.",
                this.boss.getUUID(), this.cannonSourcePosition, this.cannonGroundPosition);
    }

    private void tickDraw(MirrorBossSkillConfig.Settings settings) {
        this.boss.setMirrorFallFlyingVisual(true);
        this.boss.setMirrorBowVisualActive(true);
        this.boss.refreshMirrorBowVisualUse();
        this.moveBossForCannon(this.cannonSourcePosition);
        if (this.phaseTick >= DRAW_TICKS) {
            this.startCannon(settings);
        }
    }

    private void startCannon(MirrorBossSkillConfig.Settings settings) {
        this.spawnOrbitalCannon(settings);
        this.spawnWorldWill(settings);
        this.phase = Phase.CANNON;
        this.phaseTick = 0;
        this.orbitalTick = 0;
    }

    private void tickCannon(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.boss.setMirrorFallFlyingVisual(true);
        this.boss.setMirrorBowVisualActive(true);
        this.boss.refreshMirrorBowVisualUse();
        this.moveBossForCannon(this.cannonSourcePosition);
        this.orbitalTick++;
        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        this.tickCannonCountdown(target, tuning);
        int bossKillTick = tuning.explosionStartTick() + BOSS_KILL_DELAY_AFTER_EXPLOSION;
        if (!this.explosionDamageApplied && this.orbitalTick >= tuning.explosionStartTick()) {
            this.explosionDamageApplied = true;
            this.resolveOrbitalExplosion(settings, target);
            if (!this.active) {
                return;
            }
        }
        if (!this.finalKillApplied && this.orbitalTick >= bossKillTick) {
            this.finalKillApplied = true;
            if (target.isAlive()) {
                this.awardComboEndAdvancement(target);
                this.boss.clearForcedMirrorSkill("combo_end");
                if (this.orbitalBurstSurvivedWithWorldBlessing) {
                    this.boss.markMirrorComboEndPerfectDeathReward();
                }
                this.boss.killMirrorAsPlayer(target, "combo_end_survived");
                return;
            }
        }
        if (this.orbitalTick > Math.max(tuning.totalLifetimeTicks(), bossKillTick)) {
            this.finish(settings, target);
        }
    }

    private void updateCannonPositionsFromBossXz(Vec3 bossPosition) {
        Vec3 ground = MirrorBossMovementHelper.groundedPositionAt(
                this.boss,
                bossPosition.x,
                bossPosition.y + 2.0D,
                bossPosition.z
        );
        double sourceYOffset = MirrorBossOrbitalCannonTuning.current().sourceYOffset();
        this.cannonGroundPosition = new Vec3(ground.x, ground.y, ground.z);
        this.cannonSourcePosition = this.clampedFlightPosition(new Vec3(ground.x, ground.y + sourceYOffset, ground.z));
    }

    private void spawnOrbitalCannon(MirrorBossSkillConfig.Settings settings) {
        if (this.cannonSpawned || !(this.boss.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        this.cannonSpawned = true;
        MirrorBossOrbitalCannonEntity effect = new MirrorBossOrbitalCannonEntity(
                serverLevel,
                this.cannonSourcePosition,
                new Vec3(0.0D, -1.0D, 0.0D),
                this.boss.getRandom().nextInt()
        );
        serverLevel.addFreshEntity(effect);
        this.debug(settings, "Mirror boss {} combo_end spawned orbital cannon at {}.",
                this.boss.getUUID(), this.cannonSourcePosition);
    }

    private void spawnWorldWill(MirrorBossSkillConfig.Settings settings) {
        if (this.worldWill != null || !(this.boss.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        MirrorBossWorldWillEntity entity = MirrorBossEntityRegistry.WORLD_WILL.get().create(serverLevel);
        if (entity == null) {
            return;
        }
        Vec3 position = this.cannonGroundPosition;
        entity.moveTo(position.x, position.y, position.z, this.boss.getYRot(), 0.0F);
        entity.configure(this.boss, settings.worldWillHealth);
        if (serverLevel.addFreshEntity(entity)) {
            this.worldWill = entity;
            this.showWorldWillMessages();
        }
        this.debug(settings, "Mirror boss {} combo_end spawned world will entity={} pos={} health={}.",
                this.boss.getUUID(), entity.getUUID(), position, settings.worldWillHealth);
    }

    private void resolveOrbitalExplosion(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.discardWorldWill();
        if (target.isCreative() || target.isSpectator()) {
            return;
        }

        if (target.hasEffect(StarFantasyBossMobEffectRegistry.WORLD_BLESSING.get())) {
            target.removeEffect(StarFantasyBossMobEffectRegistry.WORLD_BLESSING.get());
            this.orbitalBurstSurvivedWithWorldBlessing = true;
            this.debug(settings, "Mirror boss {} combo_end orbital burst consumed world blessing target={}.",
                    this.boss.getUUID(), target.getGameProfile().getName());
            return;
        }

        StarFantasyTrueKillHelper.trueKillPlayer(target, "combo_end_orbital_burst");
        this.boss.setHealth(this.boss.getMaxHealth());
        this.boss.completeMirrorFinaleReviveIfNeeded("combo_end_orbital_burst_punish");
        this.debug(settings, "Mirror boss {} combo_end orbital burst true-killed target={} and restored boss health to {}.",
                this.boss.getUUID(), target.getGameProfile().getName(), this.boss.getHealth());
        this.finishInterrupted(settings, "orbital_burst_target_killed");
    }

    private void discardWorldWill() {
        if (this.worldWill != null && this.worldWill.isAlive()) {
            this.worldWill.discard();
        }
        this.worldWill = null;
    }

    private static float scaledDamage(double baseDamage, MirrorBossSkillConfig.Settings settings) {
        double multiplier = settings == null ? 1.0D : Mth.clamp(settings.damageMultiplier, 0.0D, 1000.0D);
        return (float) Math.max(0.0D, baseDamage * multiplier);
    }

    private void playTakeoffShockwave(MirrorBossSkillConfig.ComboFly config,
                                      MirrorBossSkillConfig.Settings settings, Vec3 center) {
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
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.HOSTILE,
                1.9F,
                0.78F + this.boss.getRandom().nextFloat() * 0.08F);
        this.debug(settings, "Mirror boss {} combo_end takeoff shockwave center={} radius={} affectedPlayers={} durationTicks={}.",
                this.boss.getUUID(), center, config.takeoffShockwaveRadius, affectedPlayers,
                config.takeoffShockwaveDurationTicks);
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

    private void tryDiveDamage(MirrorBossSkillConfig.ComboFly config, MirrorBossSkillConfig.Settings settings,
                               ServerPlayer target, Vec3 previous, Vec3 current) {
        if (this.hitCooldownTicks > 0 || !this.targetNearSegment(target, previous, current, config.diveHitRadius)) {
            return;
        }

        this.hitCooldownTicks = config.damageCooldownTicks;
        MirrorBossParryVisuals.playFutureCounterParry(this.boss, target);
        this.debug(settings, "Mirror boss {} combo_end dive parry visual triggered cooldown={} targetPos={} bossSegmentStart={} bossSegmentEnd={}.",
                this.boss.getUUID(), this.hitCooldownTicks, target.position(), previous, current);
    }

    private boolean targetNearSegment(ServerPlayer target, Vec3 from, Vec3 to, double radius) {
        Vec3 targetCenter = this.targetCenter(target);
        Vec3 segment = to.subtract(from);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0E-6D) {
            return targetCenter.distanceTo(to) <= radius + target.getBbWidth() * 0.5D;
        }
        double progress = Mth.clamp(targetCenter.subtract(from).dot(segment) / lengthSqr, 0.0D, 1.0D);
        Vec3 closest = from.add(segment.scale(progress));
        return targetCenter.distanceTo(closest) <= radius + target.getBbWidth() * 0.5D;
    }

    private void refreshFallFlyingVisual(MirrorBossSkillConfig.ComboFly config) {
        boolean fallFlying = this.isFallFlyingPhase();
        if (fallFlying || this.phaseTick % config.elytraRefreshIntervalTicks == 0) {
            this.boss.setMirrorFallFlyingVisual(fallFlying);
        }
    }

    private boolean isFallFlyingPhase() {
        return this.phase == Phase.DIVE_TRACK
                || this.phase == Phase.DIVE
                || this.phase == Phase.RETURN_TO_ORBIT
                || this.phase == Phase.ORBIT
                || this.phase == Phase.FINAL_CLIMB
                || this.phase == Phase.DRAW
                || this.phase == Phase.CANNON;
    }

    private void updateFlightRollVisual(MirrorBossSkillConfig.ComboFly config) {
        boolean spin = this.shouldSpin(config);
        float bank = 0.0F;
        if (!spin && (this.phase == Phase.ORBIT || this.phase == Phase.DIVE_TRACK)) {
            bank = (float) (-this.orbitDirection * config.orbitBankDegrees);
        }
        this.boss.setMirrorFlightSpinActive(spin);
        this.boss.setMirrorFlightBankDegrees(bank);
    }

    private boolean shouldSpin(MirrorBossSkillConfig.ComboFly config) {
        if (config.diveSpinEnabled && this.phase == Phase.DIVE) {
            return true;
        }
        if (!config.orbitSpinEnabled || this.phase != Phase.ORBIT || config.orbitSpinDurationTicks <= 0) {
            return false;
        }
        return this.phaseTick % config.orbitSpinIntervalTicks < config.orbitSpinDurationTicks;
    }

    private double ordinaryDiveProgress(double rawProgress) {
        double clamped = Mth.clamp(rawProgress, 0.0D, 1.0D);
        return clamped * clamped;
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private Vec3 rotateDirectionToward(Vec3 current, Vec3 target, double maxRadians) {
        Vec3 from = current.lengthSqr() < 1.0E-6D ? target : current.normalize();
        Vec3 to = target.lengthSqr() < 1.0E-6D ? from : target.normalize();
        double dot = Mth.clamp(from.dot(to), -1.0D, 1.0D);
        double angle = Math.acos(dot);
        if (angle <= maxRadians || angle < 1.0E-4D) {
            return to;
        }
        double sin = Math.sin(angle);
        if (Math.abs(sin) < 1.0E-4D) {
            return from.lerp(to, maxRadians / angle).normalize();
        }
        double t = maxRadians / angle;
        return from.scale(Math.sin((1.0D - t) * angle) / sin)
                .add(to.scale(Math.sin(t * angle) / sin))
                .normalize();
    }

    private void tickOrbitStarArrowVolley(MirrorBossSkillConfig.ComboFly config,
                                          MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        if (!config.orbitStarArrowEnabled || !(this.boss.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int tick = this.phaseTick;
        if (tick < config.orbitStarArrowStartTick || tick > config.orbitStarArrowEndTick) {
            return;
        }
        if ((tick - config.orbitStarArrowStartTick) % config.orbitStarArrowIntervalTicks != 0) {
            return;
        }

        RandomSource random = this.boss.getRandom();
        Vec3 sourceBase = this.boss.position().add(0.0D, config.orbitStarArrowSpawnYOffset, 0.0D);
        Vec3 targetBase = this.targetCenter(target);
        Vec3 forward = targetBase.subtract(sourceBase);
        if (forward.lengthSqr() < 1.0E-6D) {
            forward = this.boss.getLookAngle();
        }
        if (forward.lengthSqr() < 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        forward = forward.normalize();

        Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
        if (right.lengthSqr() < 1.0E-6D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        }
        right = right.normalize();
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        double baseAngle = random.nextDouble() * Math.PI * 2.0D;

        for (int i = 0; i < config.orbitStarArrowCount; i++) {
            double fraction = (i + 0.5D) / config.orbitStarArrowCount;
            double angle = baseAngle + fraction * Math.PI * 2.0D;
            double spawnRadius = config.orbitStarArrowSpawnSpread * (0.75D + random.nextDouble() * 0.35D);
            Vec3 spawn = sourceBase
                    .add(right.scale(Math.cos(angle) * spawnRadius))
                    .add(up.scale(Math.sin(angle) * spawnRadius * 0.65D));

            double targetRadius = config.orbitStarArrowTargetSpread * (0.35D + random.nextDouble() * 0.65D);
            double targetAngle = angle + (random.nextDouble() - 0.5D) * 0.85D;
            double verticalOffset = (random.nextDouble() - random.nextDouble()) * config.orbitStarArrowVerticalSpread;
            Vec3 targetPoint = targetBase.add(
                    Math.cos(targetAngle) * targetRadius,
                    verticalOffset,
                    Math.sin(targetAngle) * targetRadius
            );
            Vec3 targetOffset = targetPoint.subtract(targetBase);

            Vec3 centerDirection = targetPoint.subtract(spawn);
            if (centerDirection.lengthSqr() < 1.0E-6D) {
                centerDirection = forward;
            }
            centerDirection = centerDirection.normalize();
            Vec3 launchRight = this.horizontalRight(centerDirection);
            Vec3 launchUp = launchRight.cross(centerDirection);
            if (launchUp.lengthSqr() < 1.0E-6D) {
                launchUp = up;
            } else {
                launchUp = launchUp.normalize();
            }
            Vec3 direction = config.orbitStarArrowCurveEnabled
                    ? this.starArrowCurveLaunchDirection(centerDirection, angle, i, config, random)
                    : this.spreadDirection(centerDirection, launchRight, launchUp, angle,
                            config.orbitStarArrowCount, config.orbitStarArrowSpreadDegrees, random);
            MirrorBossStarArrowEntity arrow = new MirrorBossStarArrowEntity(
                    serverLevel,
                    this.boss,
                    spawn,
                    direction,
                    this.randomBrightColor(random),
                    (float) config.orbitStarArrowVisualScale,
                    (float) config.orbitStarArrowHitboxSize,
                    config.orbitStarArrowSpeed,
                    config.orbitStarArrowLifetime,
                    config.orbitStarArrowHomingTicks,
                    targetOffset,
                    0.0D,
                    "combo_end_star_arrow"
            ).configureBlockImpactDamageRadius(0.0D);
            if (config.orbitStarArrowCurveEnabled) {
                int randomDelay = config.orbitStarArrowCurveDelayRandomTicks <= 0
                        ? 0
                        : random.nextInt(config.orbitStarArrowCurveDelayRandomTicks);
                arrow.configureStarArrowCurve(true,
                        config.orbitStarArrowCurveDelayMinTicks + randomDelay,
                        config.orbitStarArrowCurveTurnFactor,
                        config.orbitStarArrowCurveAccelerationTicks,
                        config.orbitStarArrowCurveTargetSpeed);
            }
            serverLevel.addFreshEntity(arrow);
            this.playStarArrowLaunchSoundIfDue(serverLevel, target, spawn);
        }

        this.debug(settings, "Mirror boss {} combo_end orbit star arrows tick={} count={} homingTicks={} spreadDegrees={} curve={} source={} target={}.",
                this.boss.getUUID(), tick, config.orbitStarArrowCount, config.orbitStarArrowHomingTicks,
                config.orbitStarArrowSpreadDegrees, config.orbitStarArrowCurveEnabled, sourceBase, targetBase);
    }

    private void playStarArrowLaunchSoundIfDue(ServerLevel level, ServerPlayer target, Vec3 arrowSpawn) {
        this.orbitStarArrowLaunchSoundCounter++;
        if (this.orbitStarArrowLaunchSoundCounter % STAR_ARROW_LAUNCH_SOUND_INTERVAL != 0) {
            return;
        }

        Vec3 playerCenter = this.targetCenter(target);
        Vec3 direction = arrowSpawn.subtract(playerCenter);
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = this.boss.position().subtract(playerCenter);
        }
        if (direction.lengthSqr() < 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 soundPosition = playerCenter.add(direction.normalize().scale(STAR_ARROW_LAUNCH_SOUND_PLAYER_DISTANCE));
        level.playSound(null, soundPosition.x, soundPosition.y, soundPosition.z,
                SoundEvents.WITHER_SHOOT,
                SoundSource.HOSTILE,
                1.0F,
                1.0F);
    }

    private Vec3 starArrowCurveLaunchDirection(Vec3 centerDirection, double angle, int index,
                                               MirrorBossSkillConfig.ComboFly config, RandomSource random) {
        Vec3 horizontalForward = new Vec3(centerDirection.x, 0.0D, centerDirection.z);
        if (horizontalForward.lengthSqr() < 1.0E-6D) {
            horizontalForward = new Vec3(this.boss.getLookAngle().x, 0.0D, this.boss.getLookAngle().z);
        }
        if (horizontalForward.lengthSqr() < 1.0E-6D) {
            horizontalForward = new Vec3(0.0D, 0.0D, 1.0D);
        }
        horizontalForward = horizontalForward.normalize();

        Vec3 right = this.horizontalRight(horizontalForward);
        double sideSign = config.orbitStarArrowCount <= 1
                ? (random.nextBoolean() ? 1.0D : -1.0D)
                : (index % 2 == 0 ? -1.0D : 1.0D);
        Vec3 base = horizontalForward.scale(config.orbitStarArrowCurveLaunchForwardWeight)
                .add(right.scale(sideSign * config.orbitStarArrowCurveLaunchSideWeight))
                .add(new Vec3(0.0D, config.orbitStarArrowCurveLaunchUpWeight, 0.0D));
        if (base.lengthSqr() < 1.0E-6D) {
            base = centerDirection;
        }
        base = base.normalize();

        Vec3 spreadRight = this.horizontalRight(base);
        Vec3 spreadUp = spreadRight.cross(base);
        if (spreadUp.lengthSqr() < 1.0E-6D) {
            spreadUp = new Vec3(0.0D, 1.0D, 0.0D);
        } else {
            spreadUp = spreadUp.normalize();
        }
        return this.spreadDirection(base, spreadRight, spreadUp, angle,
                config.orbitStarArrowCount, config.orbitStarArrowSpreadDegrees, random);
    }

    private Vec3 spreadDirection(Vec3 centerDirection, Vec3 right, Vec3 up, double angle, int count,
                                 double spreadDegrees, RandomSource random) {
        double maxSpread = Math.toRadians(Math.max(0.0D, spreadDegrees));
        if (count <= 1 || maxSpread <= 1.0E-4D) {
            return centerDirection;
        }
        double spread = maxSpread * (0.65D + random.nextDouble() * 0.35D);
        Vec3 radial = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
        if (radial.lengthSqr() < 1.0E-6D) {
            return centerDirection;
        }
        Vec3 direction = centerDirection.scale(Math.cos(spread))
                .add(radial.normalize().scale(Math.sin(spread)));
        return direction.lengthSqr() < 1.0E-6D ? centerDirection : direction.normalize();
    }

    private Vec3 targetCenter(ServerPlayer target) {
        return target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
    }

    private Vec3 airPositionOverBoss(Vec3 bossPosition, double height) {
        return this.clampedFlightPosition(new Vec3(bossPosition.x, bossPosition.y + height, bossPosition.z));
    }

    private Vec3 clampedFlightPosition(Vec3 position) {
        double minY = this.boss.level().getMinBuildHeight() + 0.5D;
        double maxY = this.boss.level().getMaxBuildHeight() - this.boss.getBbHeight() - 1.0D;
        return new Vec3(position.x, Mth.clamp(position.y, minY, maxY), position.z);
    }

    private int ticksForDistance(double distance, double speed) {
        return Math.max(1, Mth.ceil(distance / Math.max(0.1D, speed)));
    }

    private int orbitDirectionForCompletedDives() {
        return this.ordinaryDiveCount % 2 == 1 ? CLOCKWISE_SIGN : -CLOCKWISE_SIGN;
    }

    private double angleAroundTarget(ServerPlayer target, Vec3 position) {
        return Math.atan2(position.z - target.getZ(), position.x - target.getX());
    }

    private Vec3 horizontalFallbackDirection(ServerPlayer target) {
        Vec3 look = target.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = this.lastDiveDirection;
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(1.0D, 0.0D, 0.0D);
        }
        return horizontal.normalize();
    }

    private Vec3 horizontalRight(Vec3 direction) {
        Vec3 right = new Vec3(-direction.z, 0.0D, direction.x);
        if (right.lengthSqr() < 1.0E-6D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        }
        return right.normalize();
    }

    private Vec3 horizontalDirection(Vec3 direction, Vec3 fallback) {
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(fallback.x, 0.0D, fallback.z);
        }
        if (horizontal.lengthSqr() < 1.0E-4D) {
            horizontal = new Vec3(1.0D, 0.0D, 0.0D);
        }
        return horizontal.normalize();
    }

    private int randomBrightColor(RandomSource random) {
        int red = 64 + random.nextInt(192);
        int green = 64 + random.nextInt(192);
        int blue = 64 + random.nextInt(192);
        return (red << 16) | (green << 8) | blue;
    }

    private void updateFinalClimbCenterStarColor() {
        int from = this.finalClimbCenterStarFromColor < 0
                ? defaultCenterStarColor(this.boss.tickCount)
                : this.finalClimbCenterStarFromColor;
        int to = MirrorBossOrbitalCannonTuning.current().colorPink();
        float progress = smoothProgress(Mth.clamp(this.phaseTick / (float) Math.max(1, this.finalClimbCenterStarTicks),
                0.0F, 1.0F));
        this.boss.setMirrorFlightCenterStarFixedColor(lerpRgb(from, to, progress));
    }

    private static int defaultCenterStarColor(int tickCount) {
        float hue = (tickCount * 0.0095F) % 1.0F;
        if (hue < 0.0F) {
            hue += 1.0F;
        }
        return Mth.hsvToRgb(hue, 0.82F, 1.0F) & 0xFFFFFF;
    }

    private static int lerpRgb(int from, int to, float progress) {
        int red = Mth.clamp(Math.round(Mth.lerp(progress, (from >> 16) & 0xFF, (to >> 16) & 0xFF)), 0, 255);
        int green = Mth.clamp(Math.round(Mth.lerp(progress, (from >> 8) & 0xFF, (to >> 8) & 0xFF)), 0, 255);
        int blue = Mth.clamp(Math.round(Mth.lerp(progress, from & 0xFF, to & 0xFF)), 0, 255);
        return red << 16 | green << 8 | blue;
    }

    private static float smoothProgress(float progress) {
        float clamped = Mth.clamp(progress, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private void warnBeforeFinalClimb(MirrorBossSkillConfig.ComboFly config, ServerPlayer target) {
        if (this.finalClimbWarningSent || this.ordinaryDiveCount < COMBO_END_DIVE_ROUNDS) {
            return;
        }
        if (this.phaseTick < Math.max(0, config.orbitTicks - 40)) {
            return;
        }
        this.finalClimbWarningSent = true;
        sendActionBarAndChat(target,
                Component.translatable("message.starfantasy_bosses.combo_end.challenge").withStyle(ChatFormatting.RED));
    }

    private void showWorldWillMessages() {
        ServerPlayer target = this.boss.getMirrorTargetPlayer();
        if (!this.isValidTarget(target)) {
            return;
        }
        Component worldWillName = Component.translatable("entity.starfantasy_bosses.world_will");
        target.displayClientMessage(Component.translatable("message.starfantasy_bosses.combo_end.world_will_actionbar", worldWillName,
                Component.translatable("effect.star_fantasy.world_blessing"))
                .withStyle(ChatFormatting.GREEN), true);
        target.sendSystemMessage(Component.translatable("message.starfantasy_bosses.combo_end.world_will_chat", worldWillName,
                Component.translatable("effect.star_fantasy.world_blessing"),
                Component.translatable("entity.starfantasy_bosses.orbital_cannon"))
                .withStyle(ChatFormatting.GREEN));
    }

    private void tickCannonCountdown(ServerPlayer target, MirrorBossOrbitalCannonTuning.Snapshot tuning) {
        int remainingTicks = tuning.fireStartTick() - this.orbitalTick;
        if (remainingTicks <= 0) {
            return;
        }
        int seconds = Mth.ceil(remainingTicks / 20.0D);
        if (seconds < 1 || seconds > 5 || seconds == this.lastCannonCountdownSecond) {
            return;
        }
        this.lastCannonCountdownSecond = seconds;
        sendActionBarAndChat(target,
                Component.translatable("message.starfantasy_bosses.combo_end.countdown",
                        Component.translatable("entity.starfantasy_bosses.orbital_cannon"), seconds).withStyle(ChatFormatting.RED));
    }

    private static void sendActionBarAndChat(ServerPlayer target, Component message) {
        target.displayClientMessage(message, true);
        target.sendSystemMessage(message.copy());
    }

    private void moveBossForFlight(Vec3 position, MirrorBossSkillConfig.Settings settings, String reason) {
        Vec3 clamped = this.clampedFlightPosition(position);
        Vec3 previous = this.hasPreviousFlightPosition ? this.previousFlightPosition : this.boss.position();
        Vec3 motion = clamped.subtract(previous);
        this.boss.teleportTo(clamped.x, clamped.y, clamped.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.boss.setOnGround(false);
        this.previousFlightPosition = clamped;
        this.hasPreviousFlightPosition = true;
        this.lastFlightMotion = motion;
        this.lockFlightRotation(motion, settings, reason);
        this.syncBossPositionAndMotion();
    }

    private void moveBossForCannon(Vec3 position) {
        Vec3 clamped = this.clampedFlightPosition(position);
        this.boss.teleportTo(clamped.x, clamped.y, clamped.z);
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.fallDistance = 0.0F;
        this.boss.hasImpulse = true;
        this.boss.setOnGround(false);
        this.previousFlightPosition = clamped;
        this.hasPreviousFlightPosition = true;
        this.lastFlightMotion = Vec3.ZERO;
        this.boss.setMirrorFlightRotation(this.lastFlightYaw, DRAW_BODY_PITCH);
        this.syncBossPositionAndMotion();
    }

    private void lockFlightRotation(Vec3 motion, MirrorBossSkillConfig.Settings settings, String reason) {
        if (motion.lengthSqr() < 1.0E-6D) {
            if (this.hasFlightRotation) {
                this.boss.setMirrorFlightRotation(this.lastFlightYaw, this.lastFlightPitch);
            }
            return;
        }

        Vec3 direction = motion.normalize();
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        Float yaw = MirrorBossEntity.yawFromHorizontalDirection(horizontal);
        if (yaw == null) {
            yaw = this.hasFlightRotation ? this.lastFlightYaw : this.boss.getYRot();
        }
        double horizontalDistance = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float pitch = (float) (-Mth.atan2(direction.y, horizontalDistance) * (180.0D / Math.PI));
        this.lastFlightYaw = yaw;
        this.lastFlightPitch = pitch;
        this.hasFlightRotation = true;
        this.boss.setMirrorFlightRotation(yaw, pitch);
        if (settings.debugLog && this.skillTick % 10 == 0) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} FACING_DIAG combo_end_lock reason={} skillTick={} phaseTick={} phase={} yaw={} pitch={} pos={} motion={}.",
                    this.boss.getUUID(), reason, this.skillTick, this.phaseTick, this.phase, yaw, pitch,
                    this.boss.position(), motion);
        }
    }

    private void syncBossPositionAndMotion() {
        if (this.boss.level() instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundTeleportEntityPacket(this.boss));
            serverLevel.getChunkSource().broadcast(this.boss, new ClientboundSetEntityMotionPacket(this.boss));
        }
    }

    private void finish(MirrorBossSkillConfig.Settings settings, ServerPlayer target) {
        this.boss.setMirrorFlightCenterStarActive(false);
        this.boss.setMirrorFlightCenterStarFixedColor(-1);
        this.boss.setMirrorFlightCenterStarOrbitalColorStartTick(-1);
        this.boss.setMirrorCreativeFlyingVisualActive(false);
        this.boss.setMirrorFallFlyingVisual(false);
        this.boss.setMirrorFlightSpinActive(false);
        this.boss.setMirrorFlightBankDegrees(0.0F);
        this.boss.clearMirrorFlightRotation();
        this.boss.setMirrorBowVisualActive(false);
        this.boss.setMirrorNoPhysics(false);
        this.boss.unlockMirrorNoGravity(NO_GRAVITY_REASON);
        this.boss.setDeltaMovement(Vec3.ZERO);
        SlashBladeCompat.resetMirrorCombo(this.boss);
        this.resetRuntime();
        this.boss.finishMirrorSkillRuntime(target, MirrorBossMovementHelper.TELEPORT_DISTANCE,
                MirrorBossSkillConfig.afterimage().comboFlyCount);
    }

    private void finishInterrupted(MirrorBossSkillConfig.Settings settings, String reason) {
        this.debug(settings, "Mirror boss {} combo_end interrupted reason={} phase={} skillTick={} phaseTick={}; requesting combo_future restart if phase 4 remains active.",
                this.boss.getUUID(), reason, this.phase, this.skillTick, this.phaseTick);
        this.boss.setForcedMirrorSkill("combo_future");
        this.finish(settings, null);
    }

    private boolean isValidTarget(ServerPlayer target) {
        return target != null && target.isAlive() && target.level() == this.boss.level();
    }

    private void awardComboEndAdvancement(ServerPlayer player) {
        Advancement advancement = player.server.getAdvancements().getAdvancement(COMBO_END_ADVANCEMENT);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "survived_combo_end");
        }
    }

    private void debug(MirrorBossSkillConfig.Settings settings, String message, Object... args) {
        if (settings != null && settings.debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info(message, args);
        }
    }
}
