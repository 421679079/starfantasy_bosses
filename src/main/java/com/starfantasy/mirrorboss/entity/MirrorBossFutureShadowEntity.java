package com.starfantasy.mirrorboss.entity;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import com.starfantasy.mirrorboss.compat.slashblade.OptionalSlashBladeHooks;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;
import java.util.UUID;

public class MirrorBossFutureShadowEntity extends MirrorBossEntity {
    private static final double HITBOX_HALF_WIDTH = 2.5D;
    private static final double HITBOX_HALF_HEIGHT = 5.0D;
    private static final int FUTURE_SHADOW_OUTLINE_COLOR = 0x1F4BFF;
    private static final EntityDataAccessor<Boolean> LARGE_FUTURE_HITBOX =
            SynchedEntityData.defineId(MirrorBossFutureShadowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> PHASE2_VISUAL_FORWARD_INPUT =
            SynchedEntityData.defineId(MirrorBossFutureShadowEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private UUID targetUuid;
    private int roundIndex;
    private int slotIndex;
    private int maxLifetimeTicks = 160;
    private boolean deflectWindowActive;
    private boolean deflectEnabled;
    private boolean deflected;
    private boolean futureMechanicFailureLocked;
    private boolean hasLoggedDeflectWindow;
    private boolean lastLoggedDeflectWindowActive;
    private boolean lastLoggedDeflectEnabled;
    private boolean combo1Phase2Visual;
    private boolean combo2Phase2Visual;
    private boolean combo4Phase2Visual;
    private boolean parryVisual;
    private boolean parryTeleported;
    private Vec3 parryDestination = Vec3.ZERO;
    private float parryDestinationYaw;
    private int parryTeleportDelayTicks;
    private int parryFadeStartTick;
    private int parryFadeTicks;
    private int phase2VisualFadeTicks;
    private int phase2VisualFadeTotalTicks;
    private float phase2VisualFadeStartAlpha;
    private boolean largeFutureHitbox;

    public MirrorBossFutureShadowEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setNoAi(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(LARGE_FUTURE_HITBOX, false);
        this.entityData.define(PHASE2_VISUAL_FORWARD_INPUT, 0.0F);
    }

    @Override
    protected AABB makeBoundingBox() {
        if (!this.largeFutureHitbox) {
            return super.makeBoundingBox();
        }
        Vec3 position = this.position();
        return new AABB(
                position.x - HITBOX_HALF_WIDTH,
                position.y - HITBOX_HALF_HEIGHT,
                position.z - HITBOX_HALF_WIDTH,
                position.x + HITBOX_HALF_WIDTH,
                position.y + HITBOX_HALF_HEIGHT,
                position.z + HITBOX_HALF_WIDTH
        );
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LARGE_FUTURE_HITBOX.equals(key)) {
            this.largeFutureHitbox = this.entityData.get(LARGE_FUTURE_HITBOX);
            this.refreshFutureShadowBoundingBox();
        }
    }

    public void configureFutureShadow(MirrorBossEntity owner, ServerPlayer target, int roundIndex,
                                      int slotIndex, int maxLifetimeTicks, float alpha) {
        this.setLargeFutureHitbox(true);
        this.ownerUuid = owner.getUUID();
        this.targetUuid = target.getUUID();
        this.setMirrorPhase(owner.getMirrorPhase());
        this.roundIndex = roundIndex;
        this.slotIndex = slotIndex;
        this.maxLifetimeTicks = Math.max(20, maxLifetimeTicks);
        this.deflectWindowActive = false;
        this.deflectEnabled = false;
        this.deflected = false;
        this.futureMechanicFailureLocked = false;
        this.hasLoggedDeflectWindow = false;
        this.lastLoggedDeflectWindowActive = false;
        this.lastLoggedDeflectEnabled = false;
        this.combo1Phase2Visual = false;
        this.combo2Phase2Visual = false;
        this.combo4Phase2Visual = false;
        this.parryVisual = false;
        this.parryTeleported = false;
        this.setMirrorOutlineColor(FUTURE_SHADOW_OUTLINE_COLOR);
        this.setPhase2VisualForwardInput(0.0F);
        this.phase2VisualFadeTicks = 0;
        this.phase2VisualFadeTotalTicks = 0;
        this.phase2VisualFadeStartAlpha = alpha;
        this.copyAppearanceDataFrom(target);
        this.setCustomNameVisible(false);
        this.setMirrorRenderAlpha(alpha);
        this.setMirrorWeaponHidden(false);
        this.setMirrorRenderHidden(false);
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setMirrorNoPhysics(false);
        this.setTarget(null);
        this.setDeltaMovement(Vec3.ZERO);
        if (this.shouldDebugFutureShadow()) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow configured shadow={} owner={} target={} round={} slot={} maxLifetime={} alpha={} attackable={} pickable={} noPhysics={} pos={} bb={}.",
                    this.describeEntity(this), this.describeEntity(owner), this.describeEntity(target),
                    this.roundIndex, this.slotIndex, this.maxLifetimeTicks, alpha,
                    this.isAttackable(), this.isPickable(), this.noPhysics,
                    this.formatVec(this.position()), this.getBoundingBox());
        }
    }

    public void configureCombo1Phase2VisualShadow(MirrorBossEntity owner, ServerPlayer target,
                                                  int maxLifetimeTicks, float alpha) {
        this.setLargeFutureHitbox(false);
        this.ownerUuid = owner.getUUID();
        this.targetUuid = target.getUUID();
        this.setMirrorPhase(owner.getMirrorPhase());
        this.roundIndex = 0;
        this.slotIndex = 0;
        this.maxLifetimeTicks = Math.max(20, maxLifetimeTicks);
        this.deflectWindowActive = false;
        this.deflectEnabled = false;
        this.deflected = false;
        this.futureMechanicFailureLocked = false;
        this.hasLoggedDeflectWindow = false;
        this.lastLoggedDeflectWindowActive = false;
        this.lastLoggedDeflectEnabled = false;
        this.combo1Phase2Visual = true;
        this.combo2Phase2Visual = false;
        this.combo4Phase2Visual = false;
        this.parryVisual = false;
        this.parryTeleported = false;
        this.setMirrorYellowOutline(false);
        this.configurePhase2VisualAppearance(target, alpha);
    }

    public void configureCombo2Phase2VisualShadow(MirrorBossEntity owner, ServerPlayer target,
                                                  int maxLifetimeTicks, float alpha) {
        this.setLargeFutureHitbox(false);
        this.ownerUuid = owner.getUUID();
        this.targetUuid = target.getUUID();
        this.setMirrorPhase(owner.getMirrorPhase());
        this.roundIndex = 0;
        this.slotIndex = 0;
        this.maxLifetimeTicks = Math.max(20, maxLifetimeTicks);
        this.deflectWindowActive = false;
        this.deflectEnabled = false;
        this.deflected = false;
        this.futureMechanicFailureLocked = false;
        this.hasLoggedDeflectWindow = false;
        this.lastLoggedDeflectWindowActive = false;
        this.lastLoggedDeflectEnabled = false;
        this.combo1Phase2Visual = false;
        this.combo2Phase2Visual = true;
        this.combo4Phase2Visual = false;
        this.parryVisual = false;
        this.parryTeleported = false;
        this.setMirrorYellowOutline(false);
        this.configurePhase2VisualAppearance(target, alpha);
    }

    public void configureCombo4Phase2VisualShadow(MirrorBossEntity owner, ServerPlayer target,
                                                  int maxLifetimeTicks, float alpha) {
        this.setLargeFutureHitbox(false);
        this.ownerUuid = owner.getUUID();
        this.targetUuid = target.getUUID();
        this.setMirrorPhase(owner.getMirrorPhase());
        this.roundIndex = 0;
        this.slotIndex = 0;
        this.maxLifetimeTicks = Math.max(20, maxLifetimeTicks);
        this.deflectWindowActive = false;
        this.deflectEnabled = false;
        this.deflected = false;
        this.futureMechanicFailureLocked = false;
        this.hasLoggedDeflectWindow = false;
        this.lastLoggedDeflectWindowActive = false;
        this.lastLoggedDeflectEnabled = false;
        this.combo1Phase2Visual = false;
        this.combo2Phase2Visual = false;
        this.combo4Phase2Visual = true;
        this.parryVisual = false;
        this.parryTeleported = false;
        this.setMirrorYellowOutline(false);
        this.configurePhase2VisualAppearance(target, alpha);
    }

    public void configureParryVisualShadow(MirrorBossEntity owner, ServerPlayer target, Vec3 destination,
                                           float destinationYaw, int maxLifetimeTicks, int teleportDelayTicks,
                                           int fadeStartTick, int fadeTicks, float alpha) {
        this.setLargeFutureHitbox(false);
        this.ownerUuid = owner.getUUID();
        this.targetUuid = target.getUUID();
        this.roundIndex = 0;
        this.slotIndex = 0;
        this.maxLifetimeTicks = Math.max(10, maxLifetimeTicks);
        this.deflectWindowActive = false;
        this.deflectEnabled = false;
        this.deflected = false;
        this.futureMechanicFailureLocked = false;
        this.hasLoggedDeflectWindow = false;
        this.lastLoggedDeflectWindowActive = false;
        this.lastLoggedDeflectEnabled = false;
        this.combo1Phase2Visual = false;
        this.combo2Phase2Visual = false;
        this.combo4Phase2Visual = false;
        this.parryVisual = true;
        this.parryTeleported = false;
        this.parryDestination = destination == null ? this.position() : destination;
        this.parryDestinationYaw = destinationYaw;
        this.parryTeleportDelayTicks = Math.max(0, teleportDelayTicks);
        this.parryFadeStartTick = Math.max(1, fadeStartTick);
        this.parryFadeTicks = Math.max(1, fadeTicks);
        this.configurePhase2VisualAppearance(target, alpha);
        this.setMirrorYellowOutline(true);
        this.setMirrorPhase(owner.getMirrorPhase());
    }

    public void startCombo1Phase2FadeOut(int fadeTicks) {
        if (!this.combo1Phase2Visual) {
            return;
        }
        this.startPhase2VisualFadeOut(fadeTicks);
    }

    public void startCombo2Phase2FadeOut(int fadeTicks) {
        if (!this.combo2Phase2Visual) {
            return;
        }
        this.startPhase2VisualFadeOut(fadeTicks);
    }

    public void startCombo4Phase2FadeOut(int fadeTicks) {
        if (!this.combo4Phase2Visual) {
            return;
        }
        this.startPhase2VisualFadeOut(fadeTicks);
    }

    public float getPhase2VisualForwardInput() {
        return this.entityData.get(PHASE2_VISUAL_FORWARD_INPUT);
    }

    public boolean hasPhase2VisualForwardInput() {
        return this.getPhase2VisualForwardInput() > 0.0F;
    }

    public void setPhase2VisualForwardInput(float input) {
        this.entityData.set(PHASE2_VISUAL_FORWARD_INPUT, Mth.clamp(input, 0.0F, 1.0F));
    }

    private void setLargeFutureHitbox(boolean active) {
        this.largeFutureHitbox = active;
        if (this.entityData.get(LARGE_FUTURE_HITBOX) != active) {
            this.entityData.set(LARGE_FUTURE_HITBOX, active);
        }
        this.refreshFutureShadowBoundingBox();
    }

    private void refreshFutureShadowBoundingBox() {
        this.setBoundingBox(this.makeBoundingBox());
    }

    private void configurePhase2VisualAppearance(ServerPlayer target, float alpha) {
        this.phase2VisualFadeTicks = 0;
        this.phase2VisualFadeTotalTicks = 0;
        this.phase2VisualFadeStartAlpha = alpha;
        this.setMirrorYellowOutline(false);
        this.setPhase2VisualForwardInput(0.0F);
        this.copyAppearanceDataFrom(target);
        this.setCustomNameVisible(false);
        this.setMirrorRenderAlpha(alpha);
        this.setMirrorWeaponHidden(false);
        this.setMirrorRenderHidden(false);
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setMirrorNoPhysics(true);
        this.setTarget(null);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void startPhase2VisualFadeOut(int fadeTicks) {
        int ticks = Math.max(1, fadeTicks);
        this.phase2VisualFadeTicks = ticks;
        this.phase2VisualFadeTotalTicks = ticks;
        this.phase2VisualFadeStartAlpha = this.getMirrorRenderAlpha();
        this.maxLifetimeTicks = Math.max(this.maxLifetimeTicks, this.tickCount + ticks + 5);
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setMirrorNoPhysics(true);
        this.setPhase2VisualForwardInput(0.0F);
        this.setDeltaMovement(Vec3.ZERO);
    }

    public void setFutureDeflectWindow(boolean active, boolean enabled) {
        if (this.futureMechanicFailureLocked) {
            active = false;
            enabled = false;
        }
        boolean changed = !this.hasLoggedDeflectWindow
                || this.lastLoggedDeflectWindowActive != active
                || this.lastLoggedDeflectEnabled != enabled;
        this.deflectWindowActive = active;
        this.deflectEnabled = enabled;
        if (changed && this.shouldDebugFutureShadow()) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow deflect window shadow={} owner={} targetUuid={} round={} slot={} active={} enabled={} deflected={} tick={} gameTime={}.",
                    this.describeEntity(this), this.ownerUuid, this.targetUuid, this.roundIndex, this.slotIndex,
                    active, enabled, this.deflected, this.tickCount, this.level().getGameTime());
        }
        this.hasLoggedDeflectWindow = true;
        this.lastLoggedDeflectWindowActive = active;
        this.lastLoggedDeflectEnabled = enabled;
    }

    public boolean isFutureDeflected() {
        return this.deflected;
    }

    public void lockFutureMechanicFailure() {
        this.futureMechanicFailureLocked = true;
        this.setFutureDeflectWindow(false, false);
    }

    public int getFutureRoundIndex() {
        return this.roundIndex;
    }

    public int getFutureSlotIndex() {
        return this.slotIndex;
    }

    @Override
    public ServerPlayer getMirrorTargetPlayer() {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.targetUuid == null) {
            return super.getMirrorTargetPlayer();
        }
        return serverLevel.getServer().getPlayerList().getPlayer(this.targetUuid);
    }

    @Override
    public boolean isMirrorTarget(Entity entity) {
        if (this.targetUuid != null && entity instanceof Player player) {
            return this.targetUuid.equals(player.getUUID());
        }
        return super.isMirrorTarget(entity);
    }

    @Override
    public boolean isMirrorPredictionShadow() {
        return true;
    }

    @Override
    protected void tickMirrorPredictionShadowRuntime() {
        this.setNoAi(true);
        this.setNoGravity(true);
        this.setMirrorNoPhysics(this.isNonInteractiveVisualShadow());
        this.getNavigation().stop();
        this.setTarget(null);
        this.setSpeed(0.0F);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.tickCount > this.maxLifetimeTicks || this.ownerUuid == null || this.targetUuid == null) {
            this.discard();
            return;
        }

        Entity owner = serverLevel.getEntity(this.ownerUuid);
        ServerPlayer target = serverLevel.getServer().getPlayerList().getPlayer(this.targetUuid);
        if (!(owner instanceof MirrorBossEntity boss) || !boss.isAlive()
                || !this.isOwnerSkillActive(boss)
                || target == null || !target.isAlive() || target.level() != this.level()) {
            this.discard();
            return;
        }
        if (this.parryVisual) {
            this.tickParryVisual(serverLevel);
            return;
        }
        if (this.isPhase2VisualShadow()) {
            this.tickPhase2VisualFadeOut();
            return;
        }
    }

    private void tickParryVisual(ServerLevel serverLevel) {
        if (!this.parryTeleported && this.tickCount >= this.parryTeleportDelayTicks) {
            this.parryTeleported = true;
            this.moveTo(this.parryDestination.x, this.parryDestination.y, this.parryDestination.z,
                    this.parryDestinationYaw, 0.0F);
            this.faceMirrorYaw(this.parryDestinationYaw, "parry_visual_dash");
            this.setDeltaMovement(Vec3.ZERO);
            this.fallDistance = 0.0F;
            this.hurtMarked = true;
            serverLevel.getChunkSource().broadcast(this, new ClientboundTeleportEntityPacket(this));
            serverLevel.getChunkSource().broadcast(this, new ClientboundSetEntityMotionPacket(this));
        }
        if (this.tickCount >= this.parryFadeStartTick && this.phase2VisualFadeTicks <= 0) {
            this.startPhase2VisualFadeOut(this.parryFadeTicks);
        }
        this.tickPhase2VisualFadeOut();
    }

    private void tickPhase2VisualFadeOut() {
        if (this.phase2VisualFadeTicks <= 0 || this.phase2VisualFadeTotalTicks <= 0) {
            return;
        }
        this.phase2VisualFadeTicks--;
        float remaining = this.phase2VisualFadeTicks / (float) this.phase2VisualFadeTotalTicks;
        this.setMirrorRenderAlpha(this.phase2VisualFadeStartAlpha * remaining);
        if (this.phase2VisualFadeTicks <= 0) {
            this.discard();
        }
    }

    private boolean isOwnerSkillActive(MirrorBossEntity boss) {
        if (this.parryVisual) {
            return true;
        }
        if (this.combo1Phase2Visual) {
            return boss.isMirrorCombo1Phase2Active();
        }
        if (this.combo2Phase2Visual) {
            return boss.isMirrorCombo2Phase2Active();
        }
        if (this.combo4Phase2Visual) {
            return boss.isMirrorCombo4Phase2Active();
        }
        return boss.isMirrorComboFutureActive();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean debugLog = this.shouldDebugFutureShadow();
        if (isMirrorKillDamage(source)) {
            return super.hurt(source, amount);
        }

        if (source.is(DamageTypes.FALL) || this.level().isClientSide) {
            if (debugLog) {
                StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow hurt ignored early shadow={} round={} slot={} source={} amount={} clientSide={} fall={}.",
                        this.describeEntity(this), this.roundIndex, this.slotIndex,
                        this.describeDamageSource(source), amount, this.level().isClientSide,
                        source.is(DamageTypes.FALL));
            }
            return false;
        }

        if (this.isPhase2VisualShadow()) {
            return false;
        }

        DamageTargetMatch match = this.findTargetPlayerMatch(source);
        if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow hurt shadow={} owner={} targetUuid={} round={} slot={} amount={} windowActive={} windowEnabled={} deflected={} source={} match={} reason={}.",
                    this.describeEntity(this), this.ownerUuid, this.targetUuid, this.roundIndex, this.slotIndex,
                    amount, this.deflectWindowActive, this.deflectEnabled, this.deflected,
                    this.describeDamageSource(source), match.matched(), match.reason);
        }

        ServerPlayer attacker = match.player;
        if (this.deflectWindowActive && this.deflectEnabled && !this.deflected
                && !this.futureMechanicFailureLocked && match.matched()) {
            this.markFutureDeflected(attacker, "damage_source:" + match.reason);
        } else if (match.matched() && this.deflectEnabled && !this.deflected && !this.futureMechanicFailureLocked) {
            this.notifyFutureWrongAttack(attacker, "wrong_window:" + match.reason);
        } else if (debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow hurt did not deflect owner={} round={} slot={} attacker={} match={} windowActive={} windowEnabled={} alreadyDeflected={}.",
                    this.ownerUuid, this.roundIndex, this.slotIndex, this.describeEntity(attacker),
                    match.matched(), this.deflectWindowActive, this.deflectEnabled, this.deflected);
        }
        return false;
    }

    public boolean tryMarkFuturePerfectGuard(ServerPlayer player) {
        if (player == null || this.deflected || this.futureMechanicFailureLocked
                || !this.deflectWindowActive || !this.deflectEnabled
                || this.matchTargetPlayer(player) == null) {
            return false;
        }
        this.markFutureDeflected(player, "perfect_guard");
        return true;
    }

    private void notifyFutureWrongAttack(ServerPlayer attacker, String reason) {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.ownerUuid == null || attacker == null) {
            return;
        }
        Entity owner = serverLevel.getEntity(this.ownerUuid);
        if (owner instanceof MirrorBossEntity boss) {
            boss.handleMirrorFutureWrongShadowAttack(attacker, this);
        }
        if (this.shouldDebugFutureShadow()) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow owner={} round={} slot={} wrong attack by {} reason={}.",
                    this.ownerUuid, this.roundIndex, this.slotIndex,
                    attacker.getGameProfile().getName(), reason);
        }
    }

    @Override
    public boolean isAttackable() {
        return !this.isNonInteractiveVisualShadow();
    }

    @Override
    public boolean isPickable() {
        return !this.isNonInteractiveVisualShadow();
    }

    private boolean isPhase2VisualShadow() {
        return this.combo1Phase2Visual || this.combo2Phase2Visual || this.combo4Phase2Visual;
    }

    private boolean isNonInteractiveVisualShadow() {
        return this.isPhase2VisualShadow() || this.parryVisual;
    }

    private DamageTargetMatch findTargetPlayerMatch(DamageSource source) {
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();

        if (!source.is(DamageTypes.PLAYER_ATTACK)) {
            return DamageTargetMatch.reject("not_player_melee direct=" + this.describeEntity(direct)
                    + " attacker=" + this.describeEntity(attacker)
                    + " directSlash=" + this.describeSlashBladeShooter(direct)
                    + " attackerSlash=" + this.describeSlashBladeShooter(attacker));
        }

        if (isExternalSlashEffect(direct)) {
            return DamageTargetMatch.reject("slash_effect_uses_touch_special_case direct="
                    + this.describeEntity(direct)
                    + " attacker=" + this.describeEntity(attacker)
                    + " directSlash=" + this.describeSlashBladeShooter(direct));
        }

        if (isExternalSlashEffect(attacker)) {
            return DamageTargetMatch.reject("slash_effect_uses_touch_special_case attacker="
                    + this.describeEntity(attacker)
                    + " attackerSlash=" + this.describeSlashBladeShooter(attacker));
        }

        ServerPlayer player = this.matchTargetPlayer(direct);
        if (player != null) {
            return DamageTargetMatch.accept(player, "direct_player_melee");
        }

        player = this.matchTargetPlayer(attacker);
        if (player != null) {
            return DamageTargetMatch.accept(player, "attacker_player_melee");
        }

        return DamageTargetMatch.reject("no_target_match direct=" + this.describeEntity(direct)
                + " attacker=" + this.describeEntity(attacker)
                + " directSlash=" + this.describeSlashBladeShooter(direct)
                + " attackerSlash=" + this.describeSlashBladeShooter(attacker));
    }

    private ServerPlayer matchTargetPlayer(Entity entity) {
        if (!(entity instanceof ServerPlayer player) || this.targetUuid == null || !this.targetUuid.equals(player.getUUID())) {
            return null;
        }
        return player;
    }

    private void markFutureDeflected(ServerPlayer attacker, String reason) {
        this.deflected = true;
        this.deflectEnabled = false;
        if (attacker != null) {
            this.faceMirrorTarget(attacker);
        }
        if (this.shouldDebugFutureShadow()) {
            StarFantasyMirrorBossMod.LOGGER.info("Mirror boss future shadow owner={} round={} slot={} deflected by {} reason={}.",
                    this.ownerUuid, this.roundIndex, this.slotIndex,
                    attacker == null ? "unknown" : attacker.getGameProfile().getName(), reason);
        }
    }

    private ServerPlayer getBoundTargetPlayer() {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.targetUuid == null) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(this.targetUuid);
    }

    private boolean shouldDebugFutureShadow() {
        return !this.level().isClientSide && MirrorBossSkillConfig.settings().debugLog;
    }

    private String describeDamageSource(DamageSource source) {
        if (source == null) {
            return "null";
        }
        return "msgId=" + source.getMsgId()
                + ",direct=" + this.describeEntity(source.getDirectEntity())
                + ",attacker=" + this.describeEntity(source.getEntity());
    }

    private static boolean isExternalSlashEffect(Entity entity) {
        return MirrorBossOptionalDependencies.isSlashBladeLoaded() && OptionalSlashBladeHooks.isSlashEffect(entity);
    }

    private String describeSlashBladeShooter(Entity entity) {
        return isExternalSlashEffect(entity) ? "slash_effect" : "not_slash_effect";
    }

    private String describeEntity(Entity entity) {
        if (entity == null) {
            return "null";
        }
        String type = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()));
        String playerName = entity instanceof ServerPlayer player
                ? ",player=" + player.getGameProfile().getName()
                : "";
        return type + "#" + entity.getId()
                + ",uuid=" + entity.getUUID()
                + playerName
                + ",alive=" + entity.isAlive()
                + ",pos=" + this.formatVec(entity.position());
    }

    private String formatVec(Vec3 position) {
        return String.format(Locale.ROOT, "%.2f,%.2f,%.2f", position.x, position.y, position.z);
    }

    private static final class DamageTargetMatch {
        private final ServerPlayer player;
        private final String reason;
        private final boolean matched;

        private DamageTargetMatch(ServerPlayer player, String reason, boolean matched) {
            this.player = player;
            this.reason = reason;
            this.matched = matched;
        }

        private static DamageTargetMatch accept(ServerPlayer player, String reason) {
            return new DamageTargetMatch(player, reason, true);
        }

        private static DamageTargetMatch reject(String reason) {
            return new DamageTargetMatch(null, reason, false);
        }

        private boolean matched() {
            return this.matched;
        }
    }
}
