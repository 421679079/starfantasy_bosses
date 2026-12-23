package com.starfantasy.mirrorboss.entity;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.library.combat.CombatHealthEntity;
import com.starfantasy.library.combat.CombatHealthProtection;

import com.starfantasy.library.combat.StarFantasyTrueKillHelper;
import com.starfantasy.bosses.effect.DivineShacklesMobEffect;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.block.PowerChairBlock;
import com.starfantasy.mirrorboss.compat.MirrorBossSkyBridge;
import com.starfantasy.mirrorboss.compat.ysm.YsmCompat;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossMovementHelper;
import com.starfantasy.mirrorboss.entity.ai.MirrorBossOrbitGoal;
import com.starfantasy.mirrorboss.entity.furniture.PowerChairSeatEntity;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossPhase2PhantomSwordSkill;
import com.starfantasy.mirrorboss.network.MirrorBossNetwork;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class MirrorBossEntity extends PathfinderMob implements CombatHealthEntity, com.starfantasy.library.combat.EncounterDeathInventory.Encounter {
    @Override
    public boolean isInventoryProtectedParticipant(ServerPlayer player) {
        return !this.isMirrorPredictionShadow() && !this.isMirrorUnengaged()
                && !this.isMirrorCombatPausedForCreative() && this.isMirrorTarget(player);
    }

    private final CombatHealthProtection healthProtection = new CombatHealthProtection();
    private DamageSource combatDamageSource;
    private static final EntityDataAccessor<Optional<UUID>> MIRROR_TARGET_UUID =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> MIRROR_TARGET_NAME =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> APPEARANCE_VERSION =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_LOCK_TICKS =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SPECIAL_INVULNERABLE_TICKS =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MIRROR_UNENGAGED =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MIRROR_FLIGHT_CENTER_STAR_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MIRROR_FLIGHT_CENTER_STAR_FIXED_COLOR =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MIRROR_FLIGHT_CENTER_STAR_ORBITAL_COLOR_START_TICK =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MIRROR_CREATIVE_FLYING_VISUAL_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MIRROR_FLIGHT_SPIN_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> MIRROR_FLIGHT_BANK_DEGREES =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MIRROR_FLIGHT_ROTATION_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> MIRROR_FLIGHT_YAW =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> MIRROR_FLIGHT_PITCH =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MIRROR_RENDER_HIDDEN =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> MIRROR_RENDER_ALPHA =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> MIRROR_WEAPON_HIDDEN =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> MIRROR_BOW_VISUAL_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MIRROR_PHASE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MIRROR_FINALE_SKILL_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MIRROR_OUTLINE_COLOR =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MIRROR_COMBAT_MUSIC_ACTIVE =
            SynchedEntityData.defineId(MirrorBossEntity.class, EntityDataSerializers.BOOLEAN);

    private static final String TAG_TARGET_UUID = "MirrorTargetUuid";
    private static final String TAG_TARGET_NAME = "MirrorTargetName";
    private static final String TAG_APPEARANCE_VERSION = "AppearanceVersion";
    private static final String TAG_ACTION_LOCK_TICKS = "ActionLockTicks";
    private static final String TAG_SPECIAL_INVULNERABLE_TICKS = "SpecialInvulnerableTicks";
    private static final String TAG_MIRROR_UNENGAGED = "MirrorUnengaged";
    private static final String TAG_MIRROR_PHASE = "MirrorPhase";
    private static final String TAG_GUARD_CHANCE = "GuardChance";
    private static final String TAG_FORCED_SKILL_ID = "ForcedSkillId";
    private static final String TAG_PENDING_PHASE_TRANSITION = "PendingPhaseTransition";
    private static final String TAG_PENDING_PHASE_DEFLECT_TICKS = "PendingPhaseDeflectTicks";
    private static final String TAG_FINALE_DEATH_SEQUENCE = "FinaleDeathSequence";
    private static final String TAG_TEST_SKILL_SELECTION_ORDER = "TestSkillSelectionOrder";
    private static final String TAG_POWER_CHAIR_X = "MirrorPowerChairX";
    private static final String TAG_POWER_CHAIR_Y = "MirrorPowerChairY";
    private static final String TAG_POWER_CHAIR_Z = "MirrorPowerChairZ";
    private static final String TAG_POWER_CHAIR_FACING = "MirrorPowerChairFacing";
    private static final String TAG_POWER_CHAIR_BOUND = "MirrorPowerChairBound";
    private static final String TAG_UNENGAGED_TICKS = "MirrorUnengagedTicks";
    private static final String TAG_WAITING_FOR_DEAD_TARGET_RETURN = "WaitingForDeadTargetReturn";
    private static final String TAG_DEAD_TARGET_RETURN_WAIT_TICKS = "DeadTargetReturnWaitTicks";
    private static final String TAG_DIVINE_SHACKLE_KILL_STACKS = "MirrorDivineShackleKillStacks";
    private static final int JUST_GUARD_ACTION_LOCK_TICKS = 20;
    private static final int JUST_GUARD_INVULNERABLE_TICKS = 30;
    private static final int POST_LOAD_REBIND_DELAY_TICKS = 5;
    private static final int RECOVERY_HURT_ANIMATION_REPLAY_DELAY_TICKS = 1;
    private static final int PHASE_RECOVERY_CHECK_INTERVAL_TICKS = 100;
    private static final int TARGET_DEATH_RETURN_TIMEOUT_TICKS = 1200;
    private static final int UNENGAGED_POWER_CHAIR_TIMEOUT_TICKS = 1200;
    private static final int UNENGAGED_POWER_CHAIR_SYNC_INTERVAL_TICKS = 20;
    private static final int MIRROR_DEATH_REMOVE_TICKS = 1;
    private static final int MIRROR_SKY_CHECK_INTERVAL_TICKS = 100;
    private static final int PHASE_TWO_MOVING_TRIGGER_MIN_TICKS = 50;
    private static final int PHASE_TWO_MOVING_TRIGGER_MAX_TICKS = 80;
    private static final int PHASE_THREE_MOVING_TRIGGER_MIN_TICKS = 40;
    private static final int PHASE_THREE_MOVING_TRIGGER_MAX_TICKS = 60;
    private static final int MIRROR_DEATH_EXPLOSION_PARTICLE_COUNT = 1000;
    private static final double MIRROR_DEATH_EXPLOSION_PARTICLE_SPEED = 1.0D;
    private static final int MIRROR_FORCED_CHUNK_RADIUS = 2;
    private static final int MIRROR_ESCAPE_PUSH_COOLDOWN_TICKS = 10;
    private int nextMirrorEscapePushTick;
    private boolean mirrorCreativeTargetPaused;
    private static final double MIRROR_ABYSS_HEIGHT_ALLOWANCE = 3.0D;
    private static final double MIRROR_ABYSS_FALL_ACCELERATION = 0.35D;
    private static final double MIRROR_ABYSS_MAX_FORCED_FALL_SPEED = -2.5D;
    private static final int DIVINE_SHACKLES_DURATION_TICKS = -1;
    private static final int DIVINE_SHACKLES_TRUE_KILL_STACKS = 20;
    private static final int DIVINE_SHACKLES_MAX_EFFECT_STACKS = 19;
    private static final String DIVINE_SHACKLES_TRUE_KILL_REASON = "divine_shackles";
    private static final byte RECOVERY_CLEAR_HURT_ANIMATION_EVENT = 60;
    private static final double PHASE_TWO_HEALTH_THRESHOLD = 0.75D;
    private static final double PHASE_THREE_HEALTH_THRESHOLD = 0.5D;
    private static final float PHASE_LOCK_MIN_HEALTH = 1.0F;
    private static final double RENDER_DISTANCE = 128.0D;
    private static final double CULLING_HORIZONTAL_RADIUS = 64.0D;
    private static final double CULLING_VERTICAL_RADIUS = 64.0D;
    public static final int MIRROR_YELLOW_OUTLINE_COLOR = 0xFFE28A;
    public static final double JUST_GUARD_DIRECT_PLAYER_PUSH_HORIZONTAL = 2.4D;
    public static final double JUST_GUARD_DIRECT_PLAYER_PUSH_UPWARD = 0.45D;
    private static final String UNENGAGED_NO_GRAVITY_REASON = "unengaged_power_chair";
    private final ServerBossEvent mirrorBossEvent = new ServerBossEvent(
            Component.translatable("entity.starfantasy_bosses.mirror_boss"),
            BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private enum MirrorRecoveryState {
        NONE,
        VULNERABLE,
        HURT,
        DEFLECT
    }

    private float guardChance;
    private int postLoadRebindTicks = -1;
    private int mirrorOrbitSign;
    private final Set<String> mirrorNoGravityReasons = new HashSet<>();
    private final MirrorBossSkillSet mirrorSkills = new MirrorBossSkillSet(this);
    private final MirrorBossSkillSelector mirrorSkillSelector = new MirrorBossSkillSelector(this, this.mirrorSkills);
    private final MirrorBossPhase2PhantomSwordSkill phase2PhantomSwordSkill =
            new MirrorBossPhase2PhantomSwordSkill(this);
    private boolean queuedMirrorSkillAfterJustGuard;
    private int mirrorMovingSkillTicks;
    private int mirrorMovingSkillTriggerTicks;
    private MirrorRecoveryState mirrorRecoveryState = MirrorRecoveryState.NONE;
    private int mirrorRecoveryVulnerableTicksRemaining;
    private int mirrorRecoveryHurtTicks;
    private int mirrorRecoveryHurtIdleTicks;
    private int mirrorRecoveryHurtAnimationCooldownTicks;
    private int mirrorRecoveryPendingHurtAnimationTicks;
    private float mirrorRecoveryDamageTaken;
    private boolean mirrorRecoveryDeflectReady;
    private int mirrorRecoveryDeflectTicksRemaining;
    private UUID mirrorRecoveryTargetUuid;
    private double mirrorRecoveryRetreatDistance;
    private int mirrorRecoveryAfterimageCount;
    private double mirrorRecoveryPreviousKnockbackResistance = Double.NaN;
    private boolean scriptedMirrorPlayerKillDamage;
    private String forcedMirrorSkillId = "";
    private String pendingMirrorPhaseSkillId = "";
    private int pendingMirrorPhaseTransition;
    private int pendingMirrorPhaseDeflectTicks;
    private boolean mirrorFinaleDeathSequenceActive;
    private boolean mirrorComboEndRewardDeath;
    private int mirrorPhaseRecoveryCheckTicks;
    private boolean mirrorTestSkillSelectionOrder;
    private final Set<Long> mirrorForcedChunkKeys = new HashSet<>();
    private int mirrorForcedChunkCenterX = Integer.MIN_VALUE;
    private int mirrorForcedChunkCenterZ = Integer.MIN_VALUE;
    private boolean waitingForDeadTargetReturn;
    private int deadTargetReturnWaitTicks;
    private int mirrorDivineShackleKillStacks;
    private boolean mirrorSkyDefaultRestored;
    private BlockPos mirrorPowerChairPos;
    private Direction mirrorPowerChairFacing = Direction.NORTH;
    private boolean mirrorPowerChairBound;
    private int mirrorUnengagedTicks;

    public MirrorBossEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
        this.healthProtection.enable();
    }

    @Override
    public CombatHealthProtection combatHealthProtection() {
        return this.isMirrorPredictionShadow() ? null : this.healthProtection;
    }

    @Override
    public double combatDamageCap() {
        return MirrorBossSkillConfig.settings().damageCap;
    }

    @Override
    public int combatHitInvulnerabilityTicks() {
        return MirrorBossSkillConfig.settings().hitInvulnerabilityTicks;
    }

    @Override
    public boolean combatHealthLocked() {
        return this.isInvulnerable() || this.isMirrorUnengaged() || this.isMirrorCombatPausedForCreative()
                || this.isMirrorSpecialInvulnerable()
                || this.isMirrorPhaseTransitioning() || this.mirrorFinaleDeathSequenceActive
                || this.isMirrorRoamingDamageProtected();
    }

    @Override
    public float absorbCombatHealthLoss(float loss) {
        if (!this.isMirrorSkillDamageTrackingWindowActive()) {
            return loss;
        }
        double remaining = this.mirrorRecoveryDamageThreshold() - this.mirrorRecoveryDamageTaken;
        if (remaining <= 1.0E-4D) {
            this.mirrorRecoveryDeflectReady = true;
            return 0.0F;
        }
        return (float) Math.min(loss, remaining);
    }

    @Override
    public boolean handleCombatHealthLoss(float loss) {
        if (this.shouldUseMirrorPhaseLock(this.combatDamageSource, loss)) {
            int nextPhase = this.nextMirrorPhaseForDamage(loss);
            if (nextPhase > this.getMirrorPhase() && nextPhase < 4) {
                this.startMirrorPhaseTransition(nextPhase,
                        Math.max(PHASE_LOCK_MIN_HEALTH, this.getMaxHealth() * mirrorHealthThreshold(nextPhase)),
                        this.combatDamageSource);
                this.healthProtection.setInvulnerabilityTicks(this.combatHitInvulnerabilityTicks());
                return true;
            }
        }
        if (this.getHealth() - loss <= 0.0F
                && this.shouldStartMirrorFinaleDeathSequence(this.combatDamageSource)) {
            this.startMirrorFinaleDeathSequence(this.combatDamageSource);
            this.healthProtection.setInvulnerabilityTicks(this.combatHitInvulnerabilityTicks());
            return true;
        }
        this.recordMirrorRecoveryHit(loss);
        return false;
    }

    private void setScriptedHealth(float health) {
        this.healthProtection.beginRestore();
        try {
            this.setHealth(health);
        } finally {
            this.healthProtection.endRestore();
        }
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        DamageSource previousSource = this.combatDamageSource;
        this.combatDamageSource = source;
        boolean administrativeKill = this.scriptedMirrorPlayerKillDamage || isMirrorKillDamage(source);
        if (administrativeKill) {
            this.healthProtection.beginRestore();
        }
        try {
            super.actuallyHurt(source, amount);
        } finally {
            if (administrativeKill) {
                this.healthProtection.endRestore();
            }
            this.combatDamageSource = previousSource;
        }
    }


    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 10.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MirrorBossOrbitGoal(this));
    }

    private static final net.minecraft.network.syncher.EntityDataAccessor<net.minecraft.nbt.CompoundTag> BLADE_MOTION =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MirrorBossEntity.class, net.minecraft.network.syncher.EntityDataSerializers.COMPOUND_TAG);

    public net.minecraft.nbt.CompoundTag getBladeMotion() { return this.entityData.get(BLADE_MOTION); }
    public void setBladeMotion(net.minecraft.nbt.CompoundTag data) { this.entityData.set(BLADE_MOTION, data); }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(BLADE_MOTION, new net.minecraft.nbt.CompoundTag());
        super.defineSynchedData();
        this.entityData.define(MIRROR_TARGET_UUID, Optional.empty());
        this.entityData.define(MIRROR_TARGET_NAME, "");
        this.entityData.define(APPEARANCE_VERSION, 0);
        this.entityData.define(ACTION_LOCK_TICKS, 0);
        this.entityData.define(SPECIAL_INVULNERABLE_TICKS, 0);
        this.entityData.define(MIRROR_UNENGAGED, false);
        this.entityData.define(MIRROR_FLIGHT_CENTER_STAR_ACTIVE, false);
        this.entityData.define(MIRROR_FLIGHT_CENTER_STAR_FIXED_COLOR, -1);
        this.entityData.define(MIRROR_FLIGHT_CENTER_STAR_ORBITAL_COLOR_START_TICK, -1);
        this.entityData.define(MIRROR_CREATIVE_FLYING_VISUAL_ACTIVE, false);
        this.entityData.define(MIRROR_FLIGHT_SPIN_ACTIVE, false);
        this.entityData.define(MIRROR_FLIGHT_BANK_DEGREES, 0.0F);
        this.entityData.define(MIRROR_FLIGHT_ROTATION_ACTIVE, false);
        this.entityData.define(MIRROR_FLIGHT_YAW, 0.0F);
        this.entityData.define(MIRROR_FLIGHT_PITCH, 0.0F);
        this.entityData.define(MIRROR_RENDER_HIDDEN, false);
        this.entityData.define(MIRROR_RENDER_ALPHA, 1.0F);
        this.entityData.define(MIRROR_WEAPON_HIDDEN, false);
        this.entityData.define(MIRROR_BOW_VISUAL_ACTIVE, false);
        this.entityData.define(MIRROR_PHASE, 0);
        this.entityData.define(MIRROR_FINALE_SKILL_ACTIVE, false);
        this.entityData.define(MIRROR_OUTLINE_COLOR, 0);
        this.entityData.define(MIRROR_COMBAT_MUSIC_ACTIVE, false);
    }

    public void copyAppearanceFrom(ServerPlayer player) {
        this.copyAppearanceDataFrom(player);
        this.syncMirrorAppearanceFrom(player);
        this.debugMirror("Mirror boss {} copied appearance from target {} uuid={} at {}.",
                this.getUUID(), player.getGameProfile().getName(), player.getUUID(), this.position());
    }

    public void copyAppearanceDataFrom(ServerPlayer player) {
        this.applyConfiguredCombatAttributes();
        this.clearDivineShacklesFromMirrorTarget("target_changed");
        this.entityData.set(MIRROR_TARGET_UUID, Optional.of(player.getUUID()));
        this.entityData.set(MIRROR_TARGET_NAME, player.getGameProfile().getName());
        this.setMirrorPhase(1);
        this.bumpAppearanceVersion();
        this.setCustomName(player.getDisplayName());
        this.setCustomNameVisible(true);
        this.setHealth(this.getMaxHealth());
        SlashBladeCompat.ensureBladeEquipped(this);
    }

    public void enableMirrorTestSkillSelectionOrder() {
        this.mirrorTestSkillSelectionOrder = true;
        this.mirrorSkillSelector.resetSequence();
        this.debugMirror("Mirror boss {} enabled test skill selection order.", this.getUUID());
    }

    public boolean usesMirrorTestSkillSelectionOrder() {
        return this.mirrorTestSkillSelectionOrder;
    }

    public void configureMirrorTestPhase(int phase) {
        int clampedPhase = Mth.clamp(phase, 1, 3);
        this.setMirrorPhase(clampedPhase);
        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        float targetHealth = switch (clampedPhase) {
            case 2 -> maxHealth * (float) PHASE_TWO_HEALTH_THRESHOLD;
            case 3 -> maxHealth * (float) PHASE_THREE_HEALTH_THRESHOLD;
            default -> maxHealth;
        };
        this.setScriptedHealth(Mth.clamp(targetHealth, PHASE_LOCK_MIN_HEALTH, maxHealth));
        this.mirrorSkillSelector.resetSequence();
        this.debugMirror("Mirror boss {} configured test phase={} healthRatio={}.",
                this.getUUID(), clampedPhase, this.mirrorHealthRatio());
    }

    public void syncMirrorAppearanceFrom(ServerPlayer player) {
        SlashBladeCompat.forceMirrorBladeSync(this);
        YsmCompat.syncEntityFromPlayer(this, player);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CULLING_HORIZONTAL_RADIUS, CULLING_VERTICAL_RADIUS, CULLING_HORIZONTAL_RADIUS);
    }

    private void applyConfiguredCombatAttributes() {
        this.healthProtection.beginRestore();
        try {
            this.applyConfiguredHealthAndAttributes();
        } finally {
            this.healthProtection.endRestore();
        }
    }

    private void applyConfiguredHealthAndAttributes() {
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(settings.maxHealth);
        }
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(settings.armor);
        }
        AttributeInstance armorToughness = this.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (armorToughness != null) {
            armorToughness.setBaseValue(settings.armor);
        }
        this.xpReward = 0;
    }

    public void refreshAfterMirrorTargetRespawn(ServerPlayer player, String reason) {
        if (!this.isMirrorTarget(player)) {
            return;
        }

        this.completePendingMirrorPhaseTransitionWithoutSkill("target_" + reason);
        this.clearMirrorRuntimeState(false);
        this.completeMirrorFinaleReviveIfNeeded("target_" + reason);
        if (!this.isMirrorPhaseTransitioning()) {
            this.stabilizeMirrorPhaseToCurrentHealth("target_" + reason);
        }
        this.resumeMirrorScriptedPhaseAfterRuntimeRefresh("target_" + reason);
        SlashBladeCompat.ensureBladeEquipped(this);
        SlashBladeCompat.resetMirrorCombo(this);
        SlashBladeCompat.forceMirrorBladeSync(this);

        this.entityData.set(MIRROR_TARGET_NAME, player.getGameProfile().getName());
        this.setCustomName(player.getDisplayName());
        this.setCustomNameVisible(true);
        this.bumpAppearanceVersion();
        YsmCompat.syncEntityFromPlayer(this, player);
        this.debugMirror("Mirror boss {} refreshed after target player {} {} entityId={} targetPos={}.",
                this.getUUID(), player.getGameProfile().getName(), reason, player.getId(), player.position());
        MirrorBossNetwork.sendClientStateReset(this, player, "target_" + reason);

        if (player.isAlive() && this.level() == player.level()) {
            MirrorBossMovementHelper.correctDistanceAndStartOrbit(this, player, "target_" + reason);
        }
    }

    public Optional<UUID> getMirrorTargetUuid() {
        return this.entityData.get(MIRROR_TARGET_UUID);
    }

    public String getMirrorTargetName() {
        return this.entityData.get(MIRROR_TARGET_NAME);
    }

    public int getAppearanceVersion() {
        return this.entityData.get(APPEARANCE_VERSION);
    }

    public boolean isMirrorTarget(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        return this.getMirrorTargetUuid().map(uuid -> uuid.equals(player.getUUID())).orElse(false);
    }

    @Override
    public ItemStack getMainHandItem() {
        if (this.level().isClientSide && this.isMirrorWeaponHidden()) {
            return ItemStack.EMPTY;
        }
        return super.getMainHandItem();
    }

    public boolean isMirrorActionLocked() {
        return this.isMirrorPostSheatheRecoveryActive()
                || this.isMirrorUnengaged()
                || this.entityData.get(ACTION_LOCK_TICKS) > 0
                || this.postLoadRebindTicks >= 0;
    }

    public boolean isMirrorVisualActionLocked() {
        return this.entityData.get(ACTION_LOCK_TICKS) > 0
                || this.postLoadRebindTicks >= 0;
    }

    public boolean isMirrorUnengaged() {
        return this.entityData.get(MIRROR_UNENGAGED);
    }

    public void enterMirrorUnengaged() {
        this.clearDivineShacklesFromMirrorTarget("unengaged");
        this.clearMirrorRuntimeState();
        this.setMirrorUnengaged(true);
        this.mirrorUnengagedTicks = 0;
        this.setPose(Pose.SITTING);
        this.lockMirrorNoGravity(UNENGAGED_NO_GRAVITY_REASON);
        this.freezeMirrorMotion();
        this.setTarget(null);
        this.debugMirror("Mirror boss {} entered unengaged power-chair state.", this.getUUID());
    }

    public boolean sitOnMirrorPowerChair(BlockPos chairPos, Direction facing, String reason) {
        if (this.level().isClientSide) {
            return false;
        }
        Direction horizontalFacing = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : facing;
        this.mirrorPowerChairPos = chairPos.immutable();
        this.mirrorPowerChairFacing = horizontalFacing;
        for (PowerChairSeatEntity seat : PowerChairBlock.findSeats(this.level(), chairPos)) {
            seat.releaseAndDiscard();
        }

        PowerChairSeatEntity seat = new PowerChairSeatEntity(
                this.level(), chairPos, horizontalFacing, PowerChairBlock.seatPosition(chairPos, horizontalFacing));
        this.level().addFreshEntity(seat);

        boolean mounted = this.startRiding(seat, true);

        float yaw = horizontalFacing.toYRot();
        if (!mounted) {
            seat.discard();
            Vec3 seatPosition = PowerChairBlock.bossSeatPosition(chairPos, horizontalFacing);
            this.moveTo(seatPosition.x, seatPosition.y, seatPosition.z, yaw, 0.0F);
        }
        this.faceMirrorYaw(yaw, reason);
        return mounted;
    }

    public void bindMirrorPowerChair(BlockPos chairPos, Direction facing, String reason) {
        if (this.level().isClientSide || chairPos == null) {
            return;
        }
        Direction horizontalFacing = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : facing;
        this.mirrorPowerChairPos = chairPos.immutable();
        this.mirrorPowerChairFacing = horizontalFacing;
        this.mirrorPowerChairBound = true;
        this.debugMirror("Mirror boss {} bound power chair pos={} facing={} reason={}.",
                this.getUUID(), this.mirrorPowerChairPos, this.mirrorPowerChairFacing, reason);
    }

    private void setMirrorUnengaged(boolean unengaged) {
        if (unengaged) {
            this.setMirrorPhase(0);
            this.clearMirrorForcedChunks();
        } else if (this.getMirrorPhase() == 0) {
            this.setMirrorPhase(1);
        }
        if (this.entityData.get(MIRROR_UNENGAGED) != unengaged) {
            this.entityData.set(MIRROR_UNENGAGED, unengaged);
        }
        super.setNoAi(unengaged);
        if (unengaged) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.setPose(Pose.SITTING);
            this.lockMirrorNoGravity(UNENGAGED_NO_GRAVITY_REASON);
            this.setMirrorNoPhysics(true);
        } else {
            this.unlockMirrorNoGravity(UNENGAGED_NO_GRAVITY_REASON);
            this.setMirrorNoPhysics(false);
            if (this.getPose() == Pose.SITTING) {
                this.setPose(Pose.STANDING);
            }
        }
    }

    public boolean isMirrorFlightCenterStarActive() {
        return this.entityData.get(MIRROR_FLIGHT_CENTER_STAR_ACTIVE);
    }

    public void setMirrorFlightCenterStarActive(boolean active) {
        if (this.entityData.get(MIRROR_FLIGHT_CENTER_STAR_ACTIVE) != active) {
            this.entityData.set(MIRROR_FLIGHT_CENTER_STAR_ACTIVE, active);
        }
    }

    public int getMirrorFlightCenterStarFixedColor() {
        return this.entityData.get(MIRROR_FLIGHT_CENTER_STAR_FIXED_COLOR);
    }

    public void setMirrorFlightCenterStarFixedColor(int color) {
        int value = color < 0 ? -1 : color & 0xFFFFFF;
        if (this.entityData.get(MIRROR_FLIGHT_CENTER_STAR_FIXED_COLOR) != value) {
            this.entityData.set(MIRROR_FLIGHT_CENTER_STAR_FIXED_COLOR, value);
        }
    }

    public int getMirrorFlightCenterStarOrbitalColorStartTick() {
        return this.entityData.get(MIRROR_FLIGHT_CENTER_STAR_ORBITAL_COLOR_START_TICK);
    }

    public void setMirrorFlightCenterStarOrbitalColorStartTick(int tick) {
        int value = tick < 0 ? -1 : tick;
        if (this.entityData.get(MIRROR_FLIGHT_CENTER_STAR_ORBITAL_COLOR_START_TICK) != value) {
            this.entityData.set(MIRROR_FLIGHT_CENTER_STAR_ORBITAL_COLOR_START_TICK, value);
        }
    }

    public boolean isMirrorCreativeFlyingVisualActive() {
        return this.entityData.get(MIRROR_CREATIVE_FLYING_VISUAL_ACTIVE);
    }

    public void setMirrorCreativeFlyingVisualActive(boolean active) {
        if (this.entityData.get(MIRROR_CREATIVE_FLYING_VISUAL_ACTIVE) != active) {
            this.entityData.set(MIRROR_CREATIVE_FLYING_VISUAL_ACTIVE, active);
        }
    }

    public boolean isMirrorFlightSpinActive() {
        return this.entityData.get(MIRROR_FLIGHT_SPIN_ACTIVE);
    }

    public void setMirrorFlightSpinActive(boolean active) {
        if (this.entityData.get(MIRROR_FLIGHT_SPIN_ACTIVE) != active) {
            this.entityData.set(MIRROR_FLIGHT_SPIN_ACTIVE, active);
        }
    }

    public float getMirrorFlightBankDegrees() {
        return this.entityData.get(MIRROR_FLIGHT_BANK_DEGREES);
    }

    public void setMirrorFlightBankDegrees(float bankDegrees) {
        float clamped = Mth.clamp(bankDegrees, -80.0F, 80.0F);
        if (Math.abs(this.entityData.get(MIRROR_FLIGHT_BANK_DEGREES) - clamped) > 0.01F) {
            this.entityData.set(MIRROR_FLIGHT_BANK_DEGREES, clamped);
        }
    }

    public boolean hasMirrorFlightRotation() {
        return this.entityData.get(MIRROR_FLIGHT_ROTATION_ACTIVE);
    }

    public float getMirrorFlightYaw() {
        return this.entityData.get(MIRROR_FLIGHT_YAW);
    }

    public float getMirrorFlightPitch() {
        return this.entityData.get(MIRROR_FLIGHT_PITCH);
    }

    public void setMirrorFallFlyingVisual(boolean active) {
        this.setSharedFlag(7, active);
        if (active) {
            this.setPose(Pose.FALL_FLYING);
        } else if (this.getPose() == Pose.FALL_FLYING) {
            this.setPose(Pose.STANDING);
        }
    }

    public void setMirrorNoPhysics(boolean active) {
        this.noPhysics = active;
    }

    public boolean isMirrorRenderHidden() {
        return this.entityData.get(MIRROR_RENDER_HIDDEN);
    }

    public void setMirrorRenderHidden(boolean hidden) {
        if (this.entityData.get(MIRROR_RENDER_HIDDEN) != hidden) {
            this.entityData.set(MIRROR_RENDER_HIDDEN, hidden);
        }
    }

    public float getMirrorRenderAlpha() {
        return this.entityData.get(MIRROR_RENDER_ALPHA);
    }

    public void setMirrorRenderAlpha(float alpha) {
        float clamped = Mth.clamp(alpha, 0.0F, 1.0F);
        if (Math.abs(this.entityData.get(MIRROR_RENDER_ALPHA) - clamped) > 0.005F) {
            this.entityData.set(MIRROR_RENDER_ALPHA, clamped);
        }
    }

    public boolean isMirrorWeaponHidden() {
        return this.entityData.get(MIRROR_WEAPON_HIDDEN);
    }

    public void setMirrorWeaponHidden(boolean hidden) {
        if (this.entityData.get(MIRROR_WEAPON_HIDDEN) != hidden) {
            this.entityData.set(MIRROR_WEAPON_HIDDEN, hidden);
        }
    }

    public boolean isMirrorBowVisualActive() {
        return this.entityData.get(MIRROR_BOW_VISUAL_ACTIVE);
    }

    public int getMirrorPhase() {
        return this.entityData.get(MIRROR_PHASE);
    }

    public void setMirrorPhase(int phase) {
        int value = Mth.clamp(phase, 0, 4);
        if (this.entityData.get(MIRROR_PHASE) != value) {
            this.entityData.set(MIRROR_PHASE, value);
            this.debugMirror("Mirror boss {} phase set to {}.", this.getUUID(), value);
        }
    }

    public boolean isMirrorFinaleSkillActiveForMusic() {
        return this.entityData.get(MIRROR_FINALE_SKILL_ACTIVE);
    }

    public boolean isMirrorCombatMusicActive() {
        return this.entityData.get(MIRROR_COMBAT_MUSIC_ACTIVE);
    }

    private void updateMirrorCombatMusicState() {
        ServerPlayer target = this.getMirrorTargetPlayer();
        boolean active = this.isAlive() && !this.isRemoved() && !this.isMirrorPredictionShadow()
                && !this.isMirrorUnengaged() && !this.mirrorCreativeTargetPaused
                && target != null && target.isAlive() && !target.isRemoved()
                && target.level() == this.level() && !target.isCreative() && !target.isSpectator();
        this.entityData.set(MIRROR_COMBAT_MUSIC_ACTIVE, active);
    }

    public void setMirrorFinaleSkillActiveForMusic(boolean active) {
        if (this.entityData.get(MIRROR_FINALE_SKILL_ACTIVE) != active) {
            this.entityData.set(MIRROR_FINALE_SKILL_ACTIVE, active);
        }
    }

    public boolean hasMirrorYellowOutline() {
        return this.getMirrorOutlineColor() == MIRROR_YELLOW_OUTLINE_COLOR;
    }

    public void setMirrorYellowOutline(boolean active) {
        this.setMirrorOutlineColor(active ? MIRROR_YELLOW_OUTLINE_COLOR : 0);
    }

    public boolean hasMirrorOutline() {
        return this.getMirrorOutlineColor() != 0;
    }

    public int getMirrorOutlineColor() {
        return this.entityData.get(MIRROR_OUTLINE_COLOR);
    }

    public void setMirrorOutlineColor(int color) {
        int value = color <= 0 ? 0 : color & 0xFFFFFF;
        if (this.entityData.get(MIRROR_OUTLINE_COLOR) != value) {
            this.entityData.set(MIRROR_OUTLINE_COLOR, value);
        }
    }

    public void setMirrorBowVisualActive(boolean active) {
        if (this.entityData.get(MIRROR_BOW_VISUAL_ACTIVE) != active) {
            this.entityData.set(MIRROR_BOW_VISUAL_ACTIVE, active);
        }
        if (this.level().isClientSide) {
            return;
        }
        if (active) {
            ItemStack bow = new ItemStack(MirrorBossItemRegistry.SHINING_FINALITY_BOW.get());
            this.setItemSlot(EquipmentSlot.MAINHAND, bow);
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            this.startUsingItem(InteractionHand.MAIN_HAND);
        } else {
            if (this.isUsingItem()) {
                this.stopUsingItem();
            }
            if (this.getMirrorPhase() >= 4) {
                SlashBladeCompat.removeMirrorBlade(this);
            } else {
                SlashBladeCompat.ensureBladeEquipped(this);
                SlashBladeCompat.forceMirrorBladeSync(this);
            }
        }
    }

    public void refreshMirrorBowVisualUse() {
        if (this.level().isClientSide || !this.isMirrorBowVisualActive()) {
            return;
        }
        if (!this.getMainHandItem().is(MirrorBossItemRegistry.SHINING_FINALITY_BOW.get())) {
            ItemStack bow = new ItemStack(MirrorBossItemRegistry.SHINING_FINALITY_BOW.get());
            this.setItemSlot(EquipmentSlot.MAINHAND, bow);
            this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        if (!this.isUsingItem() || this.getUsedItemHand() != InteractionHand.MAIN_HAND) {
            this.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    public void lockMirrorAction(int ticks) {
        if (ticks <= 0) {
            return;
        }
        int currentTicks = this.entityData.get(ACTION_LOCK_TICKS);
        if (ticks > currentTicks) {
            this.entityData.set(ACTION_LOCK_TICKS, ticks);
            this.debugMirror("Mirror boss {} action lock set ticks={} previous={}.", this.getUUID(), ticks, currentTicks);
        }
        this.freezeMirrorMotion();
    }

    public void unlockMirrorAction() {
        int previousTicks = this.entityData.get(ACTION_LOCK_TICKS);
        this.entityData.set(ACTION_LOCK_TICKS, 0);
        this.freezeMirrorMotion();
        if (previousTicks > 0) {
            this.debugMirror("Mirror boss {} action lock cleared previous={}.", this.getUUID(), previousTicks);
        }
    }

    public void lockMirrorNoGravity(String reason) {
        if (reason == null || reason.isBlank()) {
            reason = "unknown";
        }
        boolean added = this.mirrorNoGravityReasons.add(reason);
        this.setNoGravity(true);
        if (added) {
            this.debugMirror("Mirror boss {} no-gravity locked reason={} activeReasons={}.",
                    this.getUUID(), reason, this.mirrorNoGravityReasons);
        }
    }

    public void unlockMirrorNoGravity(String reason) {
        if (reason == null || reason.isBlank()) {
            reason = "unknown";
        }
        boolean removed = this.mirrorNoGravityReasons.remove(reason);
        if (this.mirrorNoGravityReasons.isEmpty()) {
            this.setNoGravity(false);
        }
        if (removed) {
            this.debugMirror("Mirror boss {} no-gravity unlocked reason={} activeReasons={}.",
                    this.getUUID(), reason, this.mirrorNoGravityReasons);
        }
    }

    public void clearMirrorNoGravityLocks() {
        if (!this.mirrorNoGravityReasons.isEmpty()) {
            this.debugMirror("Mirror boss {} no-gravity cleared activeReasons={}.",
                    this.getUUID(), this.mirrorNoGravityReasons);
        }
        this.mirrorNoGravityReasons.clear();
        this.setNoGravity(false);
    }

    public void faceMirrorTarget(Entity target) {
        if (target == null) {
            return;
        }
        Vec3 delta = target.position().subtract(this.position());
        Float yaw = yawFromHorizontalDirection(delta);
        if (yaw == null) {
            return;
        }

        this.faceMirrorYaw(yaw, "target:" + target.getUUID());
    }

    public void faceMirrorYaw(float yaw, String reason) {
        float previousYRot = this.getYRot();
        float previousYRotO = this.yRotO;
        float previousBodyRot = this.yBodyRot;
        float previousBodyRotO = this.yBodyRotO;
        float previousHeadRot = this.yHeadRot;
        float previousHeadRotO = this.yHeadRotO;

        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
        this.debugMirror("Mirror boss {} hard-faced reason={} tick={} lockTicks={} yaw={} previousYaw={} previousYawO={} previousBody={} previousBodyO={} previousHead={} previousHeadO={} bossPos={} delta={}.",
                this.getUUID(), reason, this.tickCount, this.entityData.get(ACTION_LOCK_TICKS), yaw,
                previousYRot, previousYRotO, previousBodyRot, previousBodyRotO, previousHeadRot, previousHeadRotO,
                this.position(), this.getDeltaMovement());
    }

    public void setMirrorFlightRotation(float yaw, float pitch) {
        float wrappedYaw = Mth.wrapDegrees(yaw);
        float clampedPitch = Mth.clamp(pitch, -89.0F, 89.0F);
        if (!this.entityData.get(MIRROR_FLIGHT_ROTATION_ACTIVE)) {
            this.entityData.set(MIRROR_FLIGHT_ROTATION_ACTIVE, true);
        }
        if (Math.abs(Mth.wrapDegrees(this.entityData.get(MIRROR_FLIGHT_YAW) - wrappedYaw)) > 0.01F) {
            this.entityData.set(MIRROR_FLIGHT_YAW, wrappedYaw);
        }
        if (Math.abs(this.entityData.get(MIRROR_FLIGHT_PITCH) - clampedPitch) > 0.01F) {
            this.entityData.set(MIRROR_FLIGHT_PITCH, clampedPitch);
        }
        this.applyMirrorRotation(wrappedYaw, clampedPitch);
    }

    public void clearMirrorFlightRotation() {
        if (this.entityData.get(MIRROR_FLIGHT_ROTATION_ACTIVE)) {
            this.entityData.set(MIRROR_FLIGHT_ROTATION_ACTIVE, false);
        }
        this.entityData.set(MIRROR_FLIGHT_YAW, 0.0F);
        this.entityData.set(MIRROR_FLIGHT_PITCH, 0.0F);
    }

    public void applyMirrorSyncedFlightRotation() {
        if (this.hasMirrorFlightRotation()) {
            this.applyMirrorRotation(this.getMirrorFlightYaw(), this.getMirrorFlightPitch());
        }
    }

    private void applyMirrorRotation(float yaw, float pitch) {
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(pitch);
        this.xRotO = pitch;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
    }

    public static Float yawFromHorizontalDirection(Vec3 direction) {
        double horizontalDistanceSqr = direction.x * direction.x + direction.z * direction.z;
        if (horizontalDistanceSqr < 1.0E-4D) {
            return null;
        }
        return (float) (Math.atan2(direction.z, direction.x) * (180.0D / Math.PI)) - 90.0F;
    }

    public int getMirrorOrbitSign() {
        if (this.mirrorOrbitSign == 0) {
            this.randomizeMirrorOrbitDirection();
        }
        return this.mirrorOrbitSign;
    }

    public void randomizeMirrorOrbitDirection() {
        this.mirrorOrbitSign = this.getRandom().nextBoolean() ? 1 : -1;
    }

    public void resetMirrorGuardChance() {
        this.guardChance = 0.0F;
    }

    void startMirrorSkillDamageTracking(String skillId, String reason) {
        if (this.level().isClientSide) {
            return;
        }
        this.clearMirrorSkillDamageTracking();
        this.debugMirror("Mirror boss {} started skill damage tracking skill={} reason={} threshold={}.",
                this.getUUID(), skillId, reason, this.mirrorRecoveryDamageThreshold());
    }

    public void finishMirrorSkillRuntime(ServerPlayer target, double retreatDistance) {
        this.finishMirrorSkillRuntime(target, retreatDistance, MirrorBossSkillConfig.afterimage().stepCount);
    }

    public void finishMirrorSkillRuntimeAfterRecovery(ServerPlayer target, double retreatDistance,
                                                      int afterimageCount, int vulnerableTicks) {
        this.finishMirrorSkillRuntime(target, retreatDistance, afterimageCount);
    }

    public void finishMirrorSkillRuntime(ServerPlayer target, double retreatDistance, int afterimageCount) {
        this.clearMirrorPostSheatheRecovery();
        super.setNoAi(false);
        this.setPose(Pose.STANDING);
        this.unlockMirrorAction();
        this.debugMirror("Mirror boss {} finishing skill runtime target={} retreatDistance={}.",
                this.getUUID(), target == null ? "none" : target.getGameProfile().getName(), retreatDistance);
        if (target != null && target.isAlive() && retreatDistance > 0.0D) {
            Vec3 destination = MirrorBossMovementHelper.randomAroundTargetGroundedDestination(this, target, retreatDistance);
            MirrorBossMovementHelper.teleportWithEnderEffects(this, destination, afterimageCount);
            this.faceMirrorTarget(target);
        }
        this.resetMirrorGuardChance();
        this.randomizeMirrorOrbitDirection();
        this.resetMirrorMovingSkillTrigger(MirrorBossSkillConfig.settings());
        if (target != null && target.isAlive()) {
            MirrorBossMovementHelper.startOrbitPath(this, target, "skill_finish");
        }
        this.completeMirrorPhaseTransitionAfterSkill();
        this.completeMirrorFinaleReviveIfNeeded("skill_finish");
        this.phase2PhantomSwordSkill.startRandom(target);
    }

    public void finishMirrorSkillRuntime() {
        this.finishMirrorSkillRuntime(null, 0.0D);
    }

    public boolean setForcedMirrorSkill(String skillId) {
        String sanitized = sanitizeForcedMirrorSkillId(skillId);
        if (sanitized.isBlank()) {
            return false;
        }
        if (isMirrorFinaleSkill(sanitized) && this.getMirrorPhase() < 4) {
            this.debugMirror("Mirror boss {} ignored forced {} outside phase 4.", this.getUUID(), sanitized);
            return false;
        }
        this.forcedMirrorSkillId = sanitized;
        this.debugMirror("Mirror boss {} forced next skill set to {}.", this.getUUID(), sanitized);
        return true;
    }

    public void clearForcedMirrorSkill(String skillId) {
        if (this.forcedMirrorSkillId.equals(sanitizeForcedMirrorSkillId(skillId))) {
            this.forcedMirrorSkillId = "";
            this.debugMirror("Mirror boss {} forced next skill cleared for {}.", this.getUUID(), skillId);
        }
    }

    public boolean startForcedMirrorSkillNow(String skillId, String reason) {
        if (this.level().isClientSide || this.isMirrorUnengaged() || this.isMirrorCombatPausedForCreative()) {
            return false;
        }
        String sanitized = sanitizeForcedMirrorSkillId(skillId);
        if (sanitized.isBlank()) {
            return false;
        }
        if (isMirrorFinaleSkill(sanitized) && this.getMirrorPhase() < 4) {
            this.clearForcedMirrorSkill(skillId);
            return false;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        boolean started = this.mirrorSkillSelector.tryStartSpecific(sanitized,
                MirrorBossSkillConfig.combo1(),
                MirrorBossSkillConfig.combo2(),
                MirrorBossSkillConfig.combo3(),
                MirrorBossSkillConfig.combo4(),
                MirrorBossSkillConfig.combo5(),
                MirrorBossSkillConfig.comboSword(),
                MirrorBossSkillConfig.comboFly(),
                MirrorBossSkillConfig.comboFuture(),
                settings,
                reason);
        if (started) {
            this.resetMirrorMovingSkillTrigger(settings);
        }
        return started;
    }

    public void kickstartMirrorOrbit() {
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target != null && target.isAlive() && !this.isMirrorActionLocked()) {
            this.debugMirror("Mirror boss {} kickstarting orbit target={} locked=false.", this.getUUID(), target.getGameProfile().getName());
            MirrorBossMovementHelper.correctDistanceAndStartOrbit(this, target, "spawn_kickstart");
        } else {
            this.debugMirror("Mirror boss {} kickstart skipped targetPresent={} locked={}.",
                    this.getUUID(), target != null && target.isAlive(), this.isMirrorActionLocked());
        }
    }

    public boolean isMirrorSpecialInvulnerable() {
        return this.entityData.get(SPECIAL_INVULNERABLE_TICKS) > 0;
    }

    public void lockMirrorSpecialInvulnerability(int ticks) {
        if (ticks <= 0) {
            return;
        }
        int currentTicks = this.entityData.get(SPECIAL_INVULNERABLE_TICKS);
        if (ticks > currentTicks) {
            this.entityData.set(SPECIAL_INVULNERABLE_TICKS, ticks);
        }
    }

    public void clearMirrorSpecialInvulnerability() {
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, 0);
    }

    public boolean isMirrorComboFutureActive() {
        return this.mirrorSkills.isComboFutureActive();
    }

    public boolean handleMirrorFutureJumpInput(ServerPlayer player) {
        return this.mirrorSkills.handleComboFutureJumpInput(player);
    }

    public boolean handleMirrorFutureWrongShadowAttack(ServerPlayer player, MirrorBossFutureShadowEntity shadow) {
        return this.mirrorSkills.handleComboFutureWrongShadowAttack(player, shadow);
    }

    public boolean isMirrorCombo1Phase2Active() {
        return this.mirrorSkills.isCombo1Phase2Active();
    }

    public boolean isMirrorCombo2Phase2Active() {
        return this.mirrorSkills.isCombo2Phase2Active();
    }

    public boolean isMirrorCombo4Phase2Active() {
        return this.mirrorSkills.isCombo4Phase2Active();
    }

    public boolean isMirrorCombo5Phase2Active() {
        return this.mirrorSkills.isCombo5Phase2Active();
    }

    public boolean isMirrorMoving() {
        if (this.isPassenger() || this.isMirrorActionLocked()) {
            return false;
        }
        double xMove = this.getX() - this.xo;
        double zMove = this.getZ() - this.zo;
        return !this.getNavigation().isDone() || xMove * xMove + zMove * zMove > 1.0E-4D;
    }

    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        if (!this.canMirrorRideVehicle(vehicle)) {
            return false;
        }
        return super.startRiding(vehicle, force);
    }

    private boolean canMirrorRideVehicle(Entity vehicle) {
        return vehicle instanceof PowerChairSeatEntity;
    }

    private void stopIllegalMirrorVehicleRide() {
        if (this.isPassenger() && !this.canMirrorRideVehicle(this.getVehicle())) {
            this.stopRiding();
        }
    }

    public ServerPlayer getMirrorTargetPlayer() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        Optional<UUID> targetUuid = this.getMirrorTargetUuid();
        return targetUuid.map(uuid -> serverLevel.getServer().getPlayerList().getPlayer(uuid)).orElse(null);
    }

    public boolean isMirrorCombatPausedForCreative() {
        if (this.isMirrorPredictionShadow()) return false;
        ServerPlayer target = this.getMirrorTargetPlayer();
        return this.mirrorCreativeTargetPaused || target != null && target.isCreative();
    }

    private boolean tickMirrorCreativeTargetPause() {
        if (this.isMirrorUnengaged()) return false;
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target != null && target.isCreative()) {
            if (!this.mirrorCreativeTargetPaused) {
                this.mirrorCreativeTargetPaused = true;
                this.clearDivineShacklesFrom(target, "creative_pause");
                this.completePendingMirrorPhaseTransitionWithoutSkill("creative_pause");
                this.clearMirrorRuntimeState(false);
                this.clearMirrorForcedChunks();
                SlashBladeCompat.clearMirrorComboSilently(this);
                MirrorBossNetwork.sendClientStateReset(target, "creative_pause");
            }
            this.setTarget(null);
            this.getNavigation().stop();
            return true;
        }
        if (this.mirrorCreativeTargetPaused) {
            if (target != null) this.sealMirrorTargetGameMode(target);
            this.setTarget(null);
            this.getNavigation().stop();
            if (target == null || !target.isAlive() || target.level() != this.level()) return true;
            this.mirrorCreativeTargetPaused = false;
            this.refreshAfterMirrorTargetRespawn(target, "creative_exit");
        }
        return false;
    }

    private void deflectCreativePlayerMelee(DamageSource source) {
        if (this.level().isClientSide || !(source.getEntity() instanceof ServerPlayer player)
                || source.getDirectEntity() != player || !source.is(DamageTypes.PLAYER_ATTACK)) return;
        this.faceMirrorTarget(player);
        SlashBladeCompat.playMirrorComboAnimation(this, new ResourceLocation("slashblade", "combo_a1"));
        SlashBladeCompat.playMirrorJustGuardFeedback(this, player);
        this.pushDirectGuardedPlayer(player);
    }

    @Override
    public void canUpdate(boolean value) {
        super.canUpdate(value || BossControl.protects(this));
    }

    @Override
    public void setNoAi(boolean noAi) {
        if (!BossControl.protects(this)) super.setNoAi(noAi);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    @Override
    public void setRemainingFireTicks(int ticks) {
        super.setRemainingFireTicks(Math.min(ticks, 0));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.scriptedMirrorPlayerKillDamage) {
            return super.hurt(source, amount);
        }
        if (isMirrorKillDamage(source)) {
            return this.handleMirrorKillDamage(source);
        }

        if (this.isMirrorCombatPausedForCreative()
                || source.getEntity() instanceof Player player && player.isCreative()) {
            this.deflectCreativePlayerMelee(source);
            return false;
        }

        if (this.isMirrorUnengaged()) {
            if (!this.level().isClientSide) {
                this.handleMirrorUnengagedDamage(source);
            }
            return false;
        }

        if (source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL) || this.isMirrorSpecialInvulnerable()) {
            return false;
        }

        if (!this.level().isClientSide && this.healthProtection.invulnerabilityTicks() > 0) {
            return false;
        }

        Entity attacker = source.getEntity();
        if (attacker instanceof Player player && !this.isMirrorTarget(player)) {
            this.rejectNonTargetPlayer(player);
            return false;
        }
        if (this.mirrorFinaleDeathSequenceActive) {
            return false;
        }
        if (attacker instanceof ServerPlayer serverPlayer && this.isMirrorTarget(serverPlayer)) {
            boolean directPlayerDamage = source.getDirectEntity() == serverPlayer;
            boolean directPlayerAttackDamage = directPlayerDamage && source.is(DamageTypes.PLAYER_ATTACK);
            if (this.handleMirrorRecoveryAttack(serverPlayer, directPlayerAttackDamage)) {
                return false;
            }
        }
        if (this.isMirrorRoamingDamageProtected()) {
            return this.handleRoamingDamage(source);
        }

        if (this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
            this.prepareMirrorRecoveryDamage();
        }
        float adjustedAmount = this.applyMirrorIncomingDamageModifiers(source, amount);
        boolean hurt = super.hurt(source, adjustedAmount);
        if (attacker instanceof ServerPlayer serverPlayer && this.isMirrorTarget(serverPlayer)) {
            if (hurt && this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
                this.faceMirrorRecoveryHurtAttacker(serverPlayer);
                this.handleMirrorRecoveryHurtAnimationAfterDamage();
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide && !this.scriptedMirrorPlayerKillDamage && !isMirrorKillDamage(source)) {
            if (this.mirrorFinaleDeathSequenceActive) {
                this.setHealth(PHASE_LOCK_MIN_HEALTH);
                return;
            }
            if (this.shouldStartMirrorFinaleDeathSequence(source)) {
                this.startMirrorFinaleDeathSequence(source);
                return;
            }
        }

        if (!this.level().isClientSide) {
            this.clearMirrorForcedChunks();
            this.clearDivineShacklesFromMirrorTarget("death");
        }
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource damageSource, int looting, boolean hitByPlayer) {
        this.dropConfiguredDeathDrops();
        com.starfantasy.bosses.halo.CreationHaloWorldData.dropReward(this);
    }

    public void markMirrorComboEndPerfectDeathReward() {
        if (!this.level().isClientSide) {
            this.mirrorComboEndRewardDeath = true;
            this.xpReward = MirrorBossSkillConfig.settings().deathExperience;
        }
    }

    @Override
    protected void dropAllDeathLoot(DamageSource source) {
        if (!this.mirrorComboEndRewardDeath) {
            return;
        }
        this.xpReward = MirrorBossSkillConfig.settings().deathExperience;
        super.dropAllDeathLoot(source);
        this.mirrorComboEndRewardDeath = false;
        this.xpReward = 0;
    }

    private void dropConfiguredDeathDrops() {
        for (String entry : MirrorBossSkillConfig.settings().deathDrops) {
            ItemStack stack = this.parseConfiguredDeathDrop(entry);
            if (!stack.isEmpty() && !stack.is(MirrorBossItemRegistry.HALO_OF_CREATION.get())) {
                this.spawnAtLocation(stack);
            }
        }
    }

    private ItemStack parseConfiguredDeathDrop(String entry) {
        if (entry == null || entry.isBlank()) {
            return ItemStack.EMPTY;
        }

        String trimmed = entry.trim();
        String itemId = trimmed;
        int count = 1;
        int lastColon = trimmed.lastIndexOf(':');
        int firstColon = trimmed.indexOf(':');
        if (lastColon > firstColon) {
            String suffix = trimmed.substring(lastColon + 1);
            if (isDropCountSpec(suffix)) {
                itemId = trimmed.substring(0, lastColon);
                count = this.randomDropCount(suffix);
            }
        }

        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, Mth.clamp(count, 1, item.getMaxStackSize()));
    }

    private static boolean isDropCountSpec(String value) {
        return value.matches("\\d+") || value.matches("\\d+-\\d+");
    }

    private int randomDropCount(String value) {
        if (!value.contains("-")) {
            return parsePositiveInt(value, 1);
        }
        String[] parts = value.split("-", 2);
        int min = parsePositiveInt(parts[0], 1);
        int max = parsePositiveInt(parts[1], min);
        if (max < min) {
            int swap = min;
            min = max;
            max = swap;
        }
        return min + this.random.nextInt(max - min + 1);
    }

    private static int parsePositiveInt(String value, int fallback) {
        try {
            return Math.max(1, Integer.parseInt(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!this.level().isClientSide() && this.deathTime == 1) {
            this.playMirrorDeathExplosion();
        }
        if (this.deathTime >= MIRROR_DEATH_REMOVE_TICKS && !this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    private void playMirrorDeathExplosion() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        this.restoreMirrorSkyDefault("death");
        Vec3 center = this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        spawnMirrorDeathExplosionSphere(level, center, ParticleTypes.SOUL_FIRE_FLAME);
        spawnMirrorDeathExplosionSphere(level, center, ParticleTypes.FLAME);
        spawnMirrorDeathExplosionSphere(level, center, ParticleTypes.LARGE_SMOKE);
    }

    private static void spawnMirrorDeathExplosionSphere(ServerLevel level, Vec3 center, ParticleOptions particle) {
        double phi = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < MIRROR_DEATH_EXPLOSION_PARTICLE_COUNT; i++) {
            double velocityY = 1.0D - i / (MIRROR_DEATH_EXPLOSION_PARTICLE_COUNT - 1.0D) * 2.0D;
            double radius = Math.sqrt(1.0D - velocityY * velocityY);
            double theta = phi * i;
            double velocityX = Math.cos(theta) * radius * MIRROR_DEATH_EXPLOSION_PARTICLE_SPEED;
            double velocityZ = Math.sin(theta) * radius * MIRROR_DEATH_EXPLOSION_PARTICLE_SPEED;
            level.sendParticles(particle, center.x, center.y, center.z,
                    0, velocityX, velocityY * MIRROR_DEATH_EXPLOSION_PARTICLE_SPEED, velocityZ, 1.0D);
        }
    }

    public boolean applyDivineShacklesOnAcceptedDamage(LivingEntity target) {
        if (this.level().isClientSide || !(target instanceof ServerPlayer player)
                || !player.isAlive() || !this.isMirrorTarget(player)) {
            return false;
        }

        this.mirrorDivineShackleKillStacks = Mth.clamp(this.mirrorDivineShackleKillStacks + 1,
                0, DIVINE_SHACKLES_TRUE_KILL_STACKS);
        if (this.mirrorDivineShackleKillStacks >= DIVINE_SHACKLES_TRUE_KILL_STACKS) {
            int killStacks = this.mirrorDivineShackleKillStacks;
            boolean killed = StarFantasyTrueKillHelper.trueKillPlayer(
                    player,
                    DIVINE_SHACKLES_TRUE_KILL_REASON,
                    executed -> this.clearDivineShacklesFrom(executed, "true_kill")
            );
            this.debugMirror("Mirror boss {} divine shackle counter true kill target={} stacks={} killed={}.",
                    this.getUUID(), player.getGameProfile().getName(),
                    killStacks, killed);
            return killed;
        }

        int effectStacks = this.advanceDivineShacklesEffect(player);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        this.debugMirror("Mirror boss {} advanced divine shackle counter target={} killStacks={} effectStacks={}.",
                this.getUUID(), player.getGameProfile().getName(), this.mirrorDivineShackleKillStacks,
                effectStacks);
        return false;
    }

    public void clearDivineShackleProgressFor(ServerPlayer player, String reason) {
        if (player != null && this.isMirrorTarget(player)) {
            this.clearDivineShacklesFrom(player, reason);
        }
    }

    private int advanceDivineShacklesEffect(ServerPlayer player) {
        MobEffect effect = StarFantasyBossMobEffectRegistry.DIVINE_SHACKLES.get();
        MobEffectInstance current = player.getEffect(effect);
        int currentStacks = current == null ? 0 : Mth.clamp(current.getAmplifier() + 1,
                0, DIVINE_SHACKLES_MAX_EFFECT_STACKS);
        if (currentStacks >= DIVINE_SHACKLES_MAX_EFFECT_STACKS) {
            return currentStacks;
        }
        int nextStacks = currentStacks + 1;
        boolean applied = player.addEffect(new MobEffectInstance(effect, DIVINE_SHACKLES_DURATION_TICKS,
                nextStacks - 1, false, false, true));
        return applied ? nextStacks : currentStacks;
    }

    private void clearDivineShacklesFromMirrorTarget(String reason) {
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target == null) {
            this.clearDivineShackleKillCounter(reason);
            return;
        }
        this.clearDivineShacklesFrom(target, reason);
    }

    private void clearDivineShacklesFrom(ServerPlayer target, String reason) {
        this.clearDivineShackleKillCounter(reason);
        DivineShacklesMobEffect.runBossDeathCleanup(
                () -> target.removeEffect(StarFantasyBossMobEffectRegistry.DIVINE_SHACKLES.get()));
    }

    private void clearDivineShackleKillCounter(String reason) {
        if (this.mirrorDivineShackleKillStacks > 0) {
            this.debugMirror("Mirror boss {} cleared divine shackle kill counter reason={} stacks={}.",
                    this.getUUID(), reason, this.mirrorDivineShackleKillStacks);
        }
        this.mirrorDivineShackleKillStacks = 0;
    }

    protected static boolean isMirrorKillDamage(DamageSource source) {
        return source != null && source.is(DamageTypes.GENERIC_KILL);
    }

    private boolean handleMirrorKillDamage(DamageSource source) {
        if (this.level().isClientSide) {
            return true;
        }
        this.mirrorComboEndRewardDeath = false;
        this.xpReward = 0;
        this.clearMirrorRuntimeState();
        this.invulnerableTime = 0;
        this.setScriptedHealth(0.0F);
        this.die(source);
        return true;
    }

    public float clampFinalDamageForPhaseLock(DamageSource source, float amount) {
        if (this.scriptedMirrorPlayerKillDamage || isMirrorKillDamage(source) || this.isMirrorPredictionShadow()) {
            return amount;
        }
        if (this.combatHealthLocked() || this.healthProtection.invulnerabilityTicks() > 0) {
            return 0.0F;
        }
        return this.clampFinalDamageForMirrorSkillBudget(source,
                this.clampMirrorDamageCap(amount, MirrorBossSkillConfig.settings()));
    }

    private float clampFinalDamageForMirrorSkillBudget(DamageSource source, float amount) {
        if (amount <= 0.0F || !this.shouldTrackMirrorSkillDamage(source)) {
            return amount;
        }

        double threshold = this.mirrorRecoveryDamageThreshold();
        if (threshold <= 0.0D) {
            this.mirrorRecoveryDeflectReady = true;
            return 0.0F;
        }

        double remaining = threshold - this.mirrorRecoveryDamageTaken;
        if (remaining <= 1.0E-4D) {
            this.mirrorRecoveryDeflectReady = true;
            return 0.0F;
        }

        float clampedAmount = (float) Math.min(amount, remaining);
        if (clampedAmount < amount) {
            this.mirrorRecoveryDeflectReady = true;
            this.debugMirror("Mirror boss {} clamped skill damage sourceAmount={} clampedAmount={} tracked={} threshold={}.",
                    this.getUUID(), amount, clampedAmount, this.mirrorRecoveryDamageTaken, threshold);
        }
        return clampedAmount;
    }

    private boolean shouldTrackMirrorSkillDamage(DamageSource source) {
        if (!this.isMirrorSkillDamageTrackingWindowActive() || isMirrorKillDamage(source)) {
            return false;
        }
        Entity attacker = source == null ? null : source.getEntity();
        return attacker instanceof ServerPlayer player && this.isMirrorTarget(player);
    }

    private boolean isMirrorSkillDamageTrackingWindowActive() {
        return !this.level().isClientSide
                && this.isAlive()
                && !this.isMirrorUnengaged()
                && !this.scriptedMirrorPlayerKillDamage
                && !this.mirrorFinaleDeathSequenceActive
                && (this.isAnyMirrorSkillActive() || this.isMirrorPostSheatheRecoveryActive());
    }

    private double mirrorRecoveryDamageThreshold() {
        return Math.max(0.0D, this.getMaxHealth()
                * MirrorBossSkillConfig.settings().recoveryHurtDamageThresholdRatio);
    }

    private boolean shouldUseMirrorPhaseLock(DamageSource source, float amount) {
        return !this.level().isClientSide
                && this.isAlive()
                && !this.isMirrorUnengaged()
                && !this.scriptedMirrorPlayerKillDamage
                && !this.mirrorFinaleDeathSequenceActive
                && amount > 0.0F
                && !isMirrorKillDamage(source);
    }

    private int nextMirrorPhaseForDamage(float amount) {
        int currentPhase = Math.max(1, this.getMirrorPhase());
        if (currentPhase >= 3) {
            return currentPhase;
        }

        float projectedHealth = this.getHealth() - amount;
        int candidatePhase = currentPhase + 1;
        float thresholdHealth = this.getMaxHealth() * mirrorHealthThreshold(candidatePhase);
        return projectedHealth <= thresholdHealth ? candidatePhase : currentPhase;
    }

    private static float mirrorHealthThreshold(int phase) {
        return phase >= 3 ? (float) PHASE_THREE_HEALTH_THRESHOLD : (float) PHASE_TWO_HEALTH_THRESHOLD;
    }

    private void startMirrorPhaseTransition(int targetPhase, float thresholdHealth, DamageSource source) {
        int clampedPhase = Mth.clamp(targetPhase, 2, 3);
        this.clearMirrorRuntimeState();
        this.setScriptedHealth(Mth.clamp(thresholdHealth, PHASE_LOCK_MIN_HEALTH, this.getMaxHealth()));
        this.pendingMirrorPhaseTransition = clampedPhase;
        this.pendingMirrorPhaseDeflectTicks = JUST_GUARD_ACTION_LOCK_TICKS;
        this.pendingMirrorPhaseSkillId = "";
        this.startMirrorPhaseTransitionDeflect(source);
        this.debugMirror("Mirror boss {} phase transition queued targetPhase={} healthRatio={} deflectTicks={}.",
                this.getUUID(), clampedPhase, this.mirrorHealthRatio(), this.pendingMirrorPhaseDeflectTicks);
    }

    private void startMirrorPhaseTransitionDeflect(DamageSource source) {
        Entity attacker = source == null ? null : source.getEntity();
        ServerPlayer targetPlayer = attacker instanceof ServerPlayer player && this.isMirrorTarget(player)
                ? player
                : this.getMirrorTargetPlayer();
        LivingEntity guardTarget = attacker instanceof LivingEntity living
                ? living
                : targetPlayer;
        Entity pushTarget = targetPlayer != null ? targetPlayer : attacker;

        this.guardChance = 0.0F;
        this.lockMirrorAction(JUST_GUARD_ACTION_LOCK_TICKS);
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, JUST_GUARD_INVULNERABLE_TICKS);
        if (guardTarget != null) {
            this.faceMirrorTarget(guardTarget);
            SlashBladeCompat.playMirrorJustGuard(this, guardTarget);
        }
        this.pushGuardedEntity(pushTarget);
        this.freezeMirrorMotion();
        this.debugMirror("Mirror boss {} started phase transition deflect targetPhase={} guardTarget={} pushTarget={}.",
                this.getUUID(), this.pendingMirrorPhaseTransition, this.debugNameOf(guardTarget),
                this.debugNameOf(pushTarget));
    }

    private boolean isMirrorPhaseTransitioning() {
        return this.pendingMirrorPhaseTransition > 0;
    }

    private boolean shouldStartMirrorFinaleDeathSequence(DamageSource source) {
        return !this.mirrorFinaleDeathSequenceActive
                && !this.isMirrorUnengaged()
                && this.getMirrorTargetUuid().isPresent();
    }

    private void startMirrorFinaleDeathSequence(DamageSource source) {
        this.setScriptedHealth(PHASE_LOCK_MIN_HEALTH);
        this.clearMirrorRuntimeState();
        this.pendingMirrorPhaseTransition = 0;
        this.pendingMirrorPhaseDeflectTicks = JUST_GUARD_ACTION_LOCK_TICKS;
        this.pendingMirrorPhaseSkillId = "";
        this.mirrorFinaleDeathSequenceActive = true;
        this.setMirrorPhase(4);
        this.mirrorSkillSelector.resetSequence();
        this.setForcedMirrorSkill("combo_future");
        this.startMirrorPhaseTransitionDeflect(source);
        this.debugMirror("Mirror boss {} started finale death sequence source={} attacker={} deflectTicks={}.",
                this.getUUID(), source == null ? "none" : source.type().msgId(),
                source == null ? "none" : this.debugNameOf(source.getEntity()), this.pendingMirrorPhaseDeflectTicks);
    }

    private void handleMirrorUnengagedDamage(DamageSource source) {
        Entity attacker = source.getEntity();
        Entity directEntity = source.getDirectEntity();
        ServerPlayer mirrorTarget = this.getMirrorTargetPlayer();
        ServerPlayer playerAttacker = attacker instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        ServerPlayer recoveryTarget = mirrorTarget != null && mirrorTarget.isAlive() ? mirrorTarget : playerAttacker;
        LivingEntity guardTarget = attacker instanceof LivingEntity livingAttacker
                ? livingAttacker
                : directEntity instanceof LivingEntity livingDirect
                ? livingDirect
                : recoveryTarget;
        Entity pushTarget = attacker != null ? attacker : directEntity;
        if (pushTarget == null) {
            pushTarget = guardTarget;
        }

        BlockPos chairPos = this.findMirrorPowerChairBlockPos();
        this.stopRiding();
        this.moveOutOfMirrorPowerChairForCombat(chairPos);
        boolean destroyedBoundPowerChair = this.destroyBoundMirrorPowerChairForCombat();
        this.setMirrorUnengaged(false);
        this.mirrorUnengagedTicks = 0;
        this.clearMirrorRuntimeState();
        super.setNoAi(false);
        this.setPose(Pose.STANDING);
        this.setMirrorNoPhysics(false);
        MirrorBossSkyBridge.showBossSky(this, MirrorBossSkyBridge.SKY_AURORA);

        this.mirrorRecoveryTargetUuid = recoveryTarget != null ? recoveryTarget.getUUID() : null;
        this.mirrorRecoveryRetreatDistance = MirrorBossMovementHelper.TELEPORT_DISTANCE;
        this.mirrorRecoveryAfterimageCount = MirrorBossSkillConfig.afterimage().stepCount;
        this.performMirrorRecoveryDeflect(guardTarget, pushTarget, true, this.debugNameOf(guardTarget));

        this.debugMirror("Mirror boss {} left unengaged state after damage source={} attacker={} direct={} recoveryTarget={} retreatDistance={} destroyedBoundPowerChair={}.",
                this.getUUID(), source.type().msgId(), this.debugNameOf(attacker), this.debugNameOf(directEntity),
                this.debugNameOf(recoveryTarget), this.mirrorRecoveryRetreatDistance, destroyedBoundPowerChair);
    }

    private boolean destroyBoundMirrorPowerChairForCombat() {
        if (this.level().isClientSide || !this.mirrorPowerChairBound || this.mirrorPowerChairPos == null) {
            return false;
        }

        BlockPos chairPos = this.mirrorPowerChairPos;
        boolean destroyed = false;
        if (this.level().getBlockState(chairPos).getBlock() instanceof PowerChairBlock) {
            destroyed = this.level().destroyBlock(chairPos, false, this);
        }
        if (!destroyed) {
            for (PowerChairSeatEntity seat : PowerChairBlock.findSeats(this.level(), chairPos)) {
                seat.releaseAndDiscard();
            }
        }
        this.mirrorPowerChairBound = false;
        this.mirrorPowerChairPos = null;
        this.debugMirror("Mirror boss {} destroyed bound power chair pos={} destroyed={}.",
                this.getUUID(), chairPos, destroyed);
        return destroyed;
    }

    private void moveOutOfMirrorPowerChairForCombat() {
        this.moveOutOfMirrorPowerChairForCombat(this.findMirrorPowerChairBlockPos());
    }

    private void moveOutOfMirrorPowerChairForCombat(BlockPos chairPos) {
        Direction facing = Direction.fromYRot(this.getYRot());
        Vec3 forward = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 origin = chairPos == null
                ? this.position().add(forward.scale(0.95D))
                : PowerChairBlock.bossCombatExitPosition(chairPos, facing, this.getY());

        Vec3 destination = this.findMirrorPowerChairExitDestination(origin, forward);
        this.moveTo(destination.x, destination.y, destination.z, this.getYRot(), this.getXRot());
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.debugMirror("Mirror boss {} moved out of power chair for combat chairPos={} facing={} destination={}.",
                this.getUUID(), chairPos, facing, destination);
    }

    private BlockPos findMirrorPowerChairBlockPos() {
        if (this.getVehicle() instanceof PowerChairSeatEntity seat) {
            return seat.getChairPos();
        }
        if (this.mirrorPowerChairPos != null
                && this.level().getBlockState(this.mirrorPowerChairPos).getBlock() instanceof PowerChairBlock) {
            return this.mirrorPowerChairPos;
        }
        BlockPos origin = BlockPos.containing(this.position());
        BlockPos[] candidates = new BlockPos[]{
                origin,
                origin.below(),
                BlockPos.containing(this.getX(), this.getY() - 0.5D, this.getZ())
        };
        for (BlockPos candidate : candidates) {
            BlockState state = this.level().getBlockState(candidate);
            if (state.getBlock() instanceof PowerChairBlock) {
                return candidate;
            }
        }
        return null;
    }

    private Vec3 findMirrorPowerChairExitDestination(Vec3 origin, Vec3 forward) {
        double[] extraDistances = new double[]{0.0D, 0.2D, 0.4D, 0.65D};
        for (double extraDistance : extraDistances) {
            Vec3 candidate = origin.add(forward.scale(extraDistance));
            if (this.canMirrorOccupy(candidate)) {
                return candidate;
            }
        }
        return origin.add(forward.scale(extraDistances[extraDistances.length - 1]));
    }

    private boolean canMirrorOccupy(Vec3 position) {
        return this.level().noCollision(this, this.getBoundingBox().move(position.subtract(this.position())));
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource source) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.updateMirrorBossBar();
        this.mirrorBossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.mirrorBossEvent.removePlayer(player);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == RECOVERY_CLEAR_HURT_ANIMATION_EVENT) {
            this.hurtTime = 0;
            this.hurtDuration = 0;
            return;
        }
        super.handleEntityEvent(id);
    }

    private void rejectNonTargetPlayer(Player player) {
        Vec3 away = player.position().subtract(this.position());
        if (away.lengthSqr() < 1.0E-4D) {
            away = new Vec3(player.getRandom().nextDouble() - 0.5D, 0.0D, player.getRandom().nextDouble() - 0.5D);
        }
        Vec3 push = away.normalize().scale(2.8D).add(0.0D, 0.75D, 0.0D);
        player.setDeltaMovement(push);
        player.hurtMarked = true;
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        }
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            this.healthProtection.tick();
            this.updateMirrorCombatMusicState();
        }
        boolean creativePaused = !this.level().isClientSide && !this.isMirrorPredictionShadow()
                && this.tickMirrorCreativeTargetPause();
        if (!creativePaused) com.starfantasy.mirrorboss.animation.MirrorBladeMotion.tick(this);
        super.tick();
        if (!this.level().isClientSide) {
            this.updateMirrorBossBar();
            if (creativePaused) return;
            if (this.isMirrorPredictionShadow()) {
                this.tickMirrorPredictionShadowRuntime();
                return;
            }
            this.stopIllegalMirrorVehicleRide();
            this.tickMirrorPostLoadRebind();
            if (this.isMirrorUnengaged()) {
                this.clearMirrorForcedChunks();
                this.tickMirrorUnengaged();
                if (this.tickCount % 20 == 0) {
                    SlashBladeCompat.ensureBladeEquipped(this);
                }
                return;
            }
            this.updateMirrorForcedChunks();
            if (this.tickDeadTargetReturnWait()) {
                return;
            }
            if (this.tickMirrorTargetContainment()) {
                return;
            }
            this.tickMirrorAbyssFall();
            this.tickMirrorActionLock();
            this.tickMirrorSpecialInvulnerability();
            this.phase2PhantomSwordSkill.tick();
            this.tickMirrorPostSheatheRecovery();
            this.debugMirrorYawSnapshot("server_before_skill");
            this.tickMirrorSkillSystem();
            this.tickMirrorSkyCheck();
            this.tickMirrorOrbitWatchdog();
            this.updateMirrorForcedChunks();
            this.debugMirrorYawSnapshot("server_tick_after_skill");
            if (this.tickCount % 20 == 0 && !this.isMirrorBowVisualActive()) {
                SlashBladeCompat.ensureBladeEquipped(this);
            }
            if (this.tickCount % 100 == 0) {
                this.refreshMirrorTarget();
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide) {
            if (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED) {
                this.restoreMirrorSkyDefault("remove_" + reason.name().toLowerCase());
            }
            this.clearDivineShacklesFromMirrorTarget("remove_" + reason.name().toLowerCase());
            this.clearMirrorForcedChunks();
            this.clearMirrorRuntimeState();
            this.mirrorBossEvent.removeAllPlayers();
        }
        super.remove(reason);
    }

    public boolean isMirrorPredictionShadow() {
        return false;
    }

    protected void tickMirrorPredictionShadowRuntime() {
    }

    private void tickMirrorUnengaged() {
        this.mirrorUnengagedTicks++;
        super.setNoAi(true);
        this.setPose(Pose.SITTING);
        this.lockMirrorNoGravity(UNENGAGED_NO_GRAVITY_REASON);
        this.setMirrorNoPhysics(true);
        this.getNavigation().stop();
        this.setTarget(null);
        this.setSpeed(0.0F);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        if (this.mirrorUnengagedTicks == 1
                || this.tickCount % UNENGAGED_POWER_CHAIR_SYNC_INTERVAL_TICKS == 0) {
            this.syncMirrorPowerChairSeat();
        }
        if (this.mirrorUnengagedTicks >= UNENGAGED_POWER_CHAIR_TIMEOUT_TICKS) {
            this.discardUnengagedMirrorBossAfterTimeout();
        }
    }

    private void syncMirrorPowerChairSeat() {
        if (this.level().isClientSide) {
            return;
        }
        BlockPos chairPos = this.mirrorPowerChairBound && this.mirrorPowerChairPos != null
                ? this.mirrorPowerChairPos
                : this.findMirrorPowerChairBlockPos();
        if (chairPos == null) {
            return;
        }
        BlockState state = this.level().getBlockState(chairPos);
        if (!(state.getBlock() instanceof PowerChairBlock)) {
            return;
        }
        Direction facing = state.getValue(PowerChairBlock.FACING);
        this.mirrorPowerChairPos = chairPos.immutable();
        this.mirrorPowerChairFacing = facing;
        if (this.getVehicle() instanceof PowerChairSeatEntity seat && seat.isForChair(chairPos)) {
            seat.setPos(PowerChairBlock.seatPosition(chairPos, facing));
            seat.setYRot(facing.toYRot());
            this.faceMirrorYaw(facing.toYRot(), "power_chair_sync");
            return;
        }
        this.sitOnMirrorPowerChair(chairPos, facing, "power_chair_resync");
    }

    private void discardUnengagedMirrorBossAfterTimeout() {
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target != null) {
            target.displayClientMessage(Component.translatable("message.starfantasy_bosses.mirror_boss.presence_faded",
                    Component.translatable("entity.starfantasy_bosses.mirror_boss"))
                    .withStyle(ChatFormatting.GREEN), false);
        }
        this.destroyBoundMirrorPowerChairForCombat();
        this.restoreMirrorSkyDefault("unengaged_timeout");
        this.discard();
    }

    private boolean tickDeadTargetReturnWait() {
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (!this.waitingForDeadTargetReturn) {
            if (target != null && !target.isAlive()) {
                this.startDeadTargetReturnWait(target, "target_dead");
                return true;
            }
            return false;
        }

        if (target != null && target.isAlive() && target.level() == this.level()) {
            this.waitingForDeadTargetReturn = false;
            this.deadTargetReturnWaitTicks = 0;
            this.refreshAfterMirrorTargetRespawn(target, "return_wait");
            this.debugMirror("Mirror boss {} target={} returned to boss dimension; resumed containment.",
                    this.getUUID(), target.getGameProfile().getName());
            return false;
        }

        this.deadTargetReturnWaitTicks++;
        if (this.deadTargetReturnWaitTicks >= TARGET_DEATH_RETURN_TIMEOUT_TICKS) {
            this.discardAfterDeadTargetReturnTimeout(target);
            return true;
        }

        return true;
    }

    private void startDeadTargetReturnWait(ServerPlayer target, String reason) {
        this.clearDivineShacklesFrom(target, "dead_target_" + reason);
        this.completePendingMirrorPhaseTransitionWithoutSkill("dead_target_" + reason);
        this.clearMirrorRuntimeState(false);
        if (!this.isMirrorPhaseTransitioning()) {
            this.stabilizeMirrorPhaseToCurrentHealth("dead_target_" + reason);
        }
        MirrorBossNetwork.sendClientStateReset(this, target, "dead_target_" + reason);
        this.waitingForDeadTargetReturn = true;
        this.deadTargetReturnWaitTicks = 0;
        this.debugMirror("Mirror boss {} waiting for dead target={} to return reason={}.",
                this.getUUID(), target.getGameProfile().getName(), reason);
    }

    private void discardAfterDeadTargetReturnTimeout(ServerPlayer target) {
        if (target != null) {
            target.sendSystemMessage(Component.translatable("message.starfantasy_bosses.mirror_boss.presence_faded",
                    Component.translatable("entity.starfantasy_bosses.mirror_boss"))
                    .withStyle(ChatFormatting.GREEN));
        }
        this.debugMirror("Mirror boss {} discarded after target return timeout target={} waitTicks={}.",
                this.getUUID(), target == null ? "offline" : target.getGameProfile().getName(),
                this.deadTargetReturnWaitTicks);
        this.restoreMirrorSkyDefault("dead_target_timeout");
        this.clearMirrorForcedChunks();
        this.discard();
    }

    private void restoreMirrorSkyDefault(String reason) {
        if (this.isMirrorPredictionShadow()) {
            return;
        }
        if (this.mirrorSkyDefaultRestored) {
            return;
        }
        this.mirrorSkyDefaultRestored = true;
        int sent = MirrorBossSkyBridge.showBossSkyForAllPlayers(
                this, MirrorBossSkyBridge.SKY_DEFAULT);
        if (sent > 0) {
            this.debugMirror("Mirror boss {} restored out world sky to default reason={} sent={}.",
                    this.getUUID(), reason, sent);
        }
    }

    private boolean tickMirrorTargetContainment() {
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (target.level() != this.level()) {
            this.eraseMirrorTargetForDimensionEscape(target);
            return true;
        }

        this.sealMirrorTargetGameMode(target);
        this.returnEscapingMirrorTarget(target);
        return false;
    }

    private void tickMirrorAbyssFall() {
        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target == null || !target.isAlive() || target.level() != this.level()) {
            return;
        }

        double heightAboveGround = mirrorTargetHeightAboveGround(target);
        double allowedHeight = mirrorTargetEstimatedJumpHeight(target) + MIRROR_ABYSS_HEIGHT_ALLOWANCE;
        if (heightAboveGround > allowedHeight) {
            forceMirrorTargetQuickFall(target);
        }
    }

    private static double mirrorTargetHeightAboveGround(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int x = player.getBlockX();
        int z = player.getBlockZ();
        int startY = Math.min(level.getMaxBuildHeight() - 1, player.getBlockY() - 1);
        int minY = level.getMinBuildHeight();

        for (int y = startY; y >= minY; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
                return player.getY() - (y + 1.0D);
            }
        }
        return Double.MAX_VALUE;
    }

    private static double mirrorTargetEstimatedJumpHeight(ServerPlayer player) {
        double velocity = 0.42D;
        MobEffectInstance jump = player.getEffect(MobEffects.JUMP);
        if (jump != null) {
            velocity += 0.1D * (jump.getAmplifier() + 1);
        }

        double height = 0.0D;
        double motion = velocity;
        for (int i = 0; i < 64 && motion > 0.0D; i++) {
            height += motion;
            motion = (motion - 0.08D) * 0.98D;
        }
        return height;
    }

    private static void forceMirrorTargetQuickFall(ServerPlayer player) {
        Vec3 movement = player.getDeltaMovement();
        double nextY = Math.max(MIRROR_ABYSS_MAX_FORCED_FALL_SPEED,
                movement.y - MIRROR_ABYSS_FALL_ACCELERATION);
        player.setDeltaMovement(movement.x * 0.25D, nextY, movement.z * 0.25D);
        player.fallDistance = 0.0F;
        player.hurtMarked = true;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private void sealMirrorTargetGameMode(ServerPlayer target) {
        if (!target.isSpectator()) {
            return;
        }
        target.setGameMode(GameType.SURVIVAL);
        target.displayClientMessage(
                Component.translatable("message.starfantasy_bosses.mirror_boss.powers_sealed").withStyle(ChatFormatting.DARK_PURPLE),
                true
        );
        this.debugMirror("Mirror boss {} sealed target game mode target={}.",
                this.getUUID(), target.getGameProfile().getName());
    }

    private void returnEscapingMirrorTarget(ServerPlayer target) {
        if (target.isCreative() || this.tickCount < this.nextMirrorEscapePushTick) return;
        Vec3 motion = MirrorBossContainment.returnVelocity(this.position(), target.position());
        if (motion == Vec3.ZERO) return;
        this.nextMirrorEscapePushTick = this.tickCount + MIRROR_ESCAPE_PUSH_COOLDOWN_TICKS;
        target.setDeltaMovement(motion);
        target.fallDistance = 0.0F;
        target.hurtMarked = true;
        target.hasImpulse = true;
        target.connection.send(new ClientboundSetEntityMotionPacket(target));
        target.displayClientMessage(
                Component.translatable("message.starfantasy_bosses.mirror_boss.cannot_escape").withStyle(ChatFormatting.DARK_PURPLE),
                true
        );
        this.debugMirror("Mirror boss {} pushed escaping target={} motion={} cooldown={}.",
                this.getUUID(), target.getGameProfile().getName(), motion, MIRROR_ESCAPE_PUSH_COOLDOWN_TICKS);
    }

    private void eraseMirrorTargetForDimensionEscape(ServerPlayer target) {
        if (target.isCreative()) return;
        this.sealMirrorTargetGameMode(target);
        boolean killed = StarFantasyTrueKillHelper.trueKillPlayer(
                target,
                "mirror_boss_dimension_escape",
                executed -> this.startDeadTargetReturnWait(executed, "dimension_escape_kill")
        );
        this.debugMirror("Mirror boss {} erased dimension-escaping target={} killed={} targetLevel={} bossLevel={}.",
                this.getUUID(), target.getGameProfile().getName(), killed,
                target.level().dimension().location(), this.level().dimension().location());
    }

    private void updateMirrorForcedChunks() {
        if (!(this.level() instanceof ServerLevel serverLevel)
                || this.isMirrorPredictionShadow()
                || this.isMirrorUnengaged()
                || !this.isAlive()
                || this.getMirrorTargetUuid().isEmpty()) {
            this.clearMirrorForcedChunks();
            return;
        }

        ChunkPos center = this.chunkPosition();
        if (center.x == this.mirrorForcedChunkCenterX
                && center.z == this.mirrorForcedChunkCenterZ
                && !this.mirrorForcedChunkKeys.isEmpty()) {
            return;
        }

        Set<Long> desiredChunks = new HashSet<>();
        for (int dx = -MIRROR_FORCED_CHUNK_RADIUS; dx <= MIRROR_FORCED_CHUNK_RADIUS; dx++) {
            for (int dz = -MIRROR_FORCED_CHUNK_RADIUS; dz <= MIRROR_FORCED_CHUNK_RADIUS; dz++) {
                desiredChunks.add(ChunkPos.asLong(center.x + dx, center.z + dz));
            }
        }

        for (Long chunkKey : new HashSet<>(this.mirrorForcedChunkKeys)) {
            if (!desiredChunks.contains(chunkKey)) {
                this.forceMirrorChunk(serverLevel, chunkKey, false);
                this.mirrorForcedChunkKeys.remove(chunkKey);
            }
        }
        for (Long chunkKey : desiredChunks) {
            if (this.mirrorForcedChunkKeys.add(chunkKey)) {
                this.forceMirrorChunk(serverLevel, chunkKey, true);
            }
        }
        this.mirrorForcedChunkCenterX = center.x;
        this.mirrorForcedChunkCenterZ = center.z;
    }

    private void clearMirrorForcedChunks() {
        if (this.mirrorForcedChunkKeys.isEmpty()) {
            this.mirrorForcedChunkCenterX = Integer.MIN_VALUE;
            this.mirrorForcedChunkCenterZ = Integer.MIN_VALUE;
            return;
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            for (Long chunkKey : new HashSet<>(this.mirrorForcedChunkKeys)) {
                this.forceMirrorChunk(serverLevel, chunkKey, false);
            }
        }
        this.mirrorForcedChunkKeys.clear();
        this.mirrorForcedChunkCenterX = Integer.MIN_VALUE;
        this.mirrorForcedChunkCenterZ = Integer.MIN_VALUE;
    }

    private void forceMirrorChunk(ServerLevel level, long chunkKey, boolean add) {
        ChunkPos chunk = new ChunkPos(chunkKey);
        ForgeChunkManager.forceChunk(level, StarFantasyMirrorBossMod.MODID, this, chunk.x, chunk.z, add, true);
    }

    private void updateMirrorBossBar() {
        float maxHealth = Math.max(1.0F, this.getMaxHealth());
        this.updateMirrorBossBarName();
        this.mirrorBossEvent.setProgress(Mth.clamp(this.getHealth() / maxHealth, 0.0F, 1.0F));
        this.mirrorBossEvent.setColor(BossEvent.BossBarColor.BLUE);
        this.mirrorBossEvent.setOverlay(BossEvent.BossBarOverlay.PROGRESS);
        this.mirrorBossEvent.setVisible(this.isAlive() && !this.isRemoved()
                && !this.isMirrorPredictionShadow()
                && !this.isMirrorUnengaged());
    }

    private void updateMirrorBossBarName() {
        Component name = this.getCustomName();
        if (name == null) {
            String targetName = this.getMirrorTargetName();
            name = targetName == null || targetName.isBlank()
                    ? Component.translatable("entity.starfantasy_bosses.mirror_boss")
                    : Component.literal(targetName);
        }
        if (!this.mirrorBossEvent.getName().equals(name)) {
            this.mirrorBossEvent.setName(name);
        }
    }

    private void refreshMirrorTarget() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Optional<UUID> targetUuid = this.getMirrorTargetUuid();
        if (targetUuid.isEmpty()) {
            return;
        }
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(targetUuid.get());
        if (player == null) {
            return;
        }
        String currentName = player.getGameProfile().getName();
        if (!currentName.equals(this.getMirrorTargetName())) {
            this.entityData.set(MIRROR_TARGET_NAME, currentName);
        }
        this.setCustomName(player.getDisplayName());
        this.setCustomNameVisible(true);
        this.bumpAppearanceVersion();
        if (!this.isMirrorBowVisualActive() && this.getMirrorPhase() < 4) {
            SlashBladeCompat.forceMirrorBladeSync(this);
        }
        YsmCompat.syncEntityFromPlayer(this, player);
    }

    private void bumpAppearanceVersion() {
        this.entityData.set(APPEARANCE_VERSION, this.entityData.get(APPEARANCE_VERSION) + 1);
    }

    private void tickMirrorActionLock() {
        int ticks = this.entityData.get(ACTION_LOCK_TICKS);
        if (ticks <= 0) {
            return;
        }
        if (!this.level().isClientSide) {
            this.freezeMirrorMotion();
            this.entityData.set(ACTION_LOCK_TICKS, ticks - 1);
        }
    }

    private void tickMirrorSpecialInvulnerability() {
        int ticks = this.entityData.get(SPECIAL_INVULNERABLE_TICKS);
        if (ticks <= 0) {
            return;
        }
        if (!this.level().isClientSide) {
            this.entityData.set(SPECIAL_INVULNERABLE_TICKS, ticks - 1);
        }
    }

    private void tickMirrorPostLoadRebind() {
        if (this.postLoadRebindTicks < 0) {
            return;
        }

        this.clearMirrorRuntimeState(false);
        this.resumeMirrorScriptedPhaseAfterRuntimeRefresh("post_load_rebind");
        if (this.postLoadRebindTicks-- > 0) {
            return;
        }

        this.postLoadRebindTicks = -1;
        SlashBladeCompat.ensureBladeEquipped(this);
        SlashBladeCompat.forceMirrorBladeSync(this);
        this.refreshMirrorTarget();
        this.debugMirror("Mirror boss {} post-load rebind completed.", this.getUUID());
    }

    private void clearMirrorRuntimeState() {
        this.clearMirrorRuntimeState(true);
    }

    private void clearMirrorRuntimeState(boolean clearPhaseQueue) {
        this.redirectInterruptedForcedComboEndToFuture("clear_runtime_state");
        if (this.getMirrorPhase() < 4 && isMirrorFinaleSkill(this.forcedMirrorSkillId)) {
            this.forcedMirrorSkillId = "";
        }
        this.entityData.set(ACTION_LOCK_TICKS, 0);
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, 0);
        this.freezeMirrorMotion();
        this.setTarget(null);
        this.mirrorSkills.resetRuntime();
        this.phase2PhantomSwordSkill.resetRuntime();
        this.setMirrorFlightCenterStarActive(false);
        this.setMirrorFlightCenterStarFixedColor(-1);
        this.setMirrorFlightCenterStarOrbitalColorStartTick(-1);
        this.setMirrorCreativeFlyingVisualActive(false);
        this.setMirrorFallFlyingVisual(false);
        this.setMirrorFlightSpinActive(false);
        this.setMirrorFlightBankDegrees(0.0F);
        this.clearMirrorFlightRotation();
        this.setMirrorRenderHidden(false);
        this.setMirrorRenderAlpha(1.0F);
        this.setMirrorWeaponHidden(false);
        this.setMirrorBowVisualActive(false);
        this.setMirrorNoPhysics(false);
        this.clearMirrorPostSheatheRecovery();
        this.clearMirrorNoGravityLocks();
        this.queuedMirrorSkillAfterJustGuard = false;
        if (clearPhaseQueue) {
            this.pendingMirrorPhaseSkillId = "";
            this.pendingMirrorPhaseTransition = 0;
            this.pendingMirrorPhaseDeflectTicks = 0;
        }
        this.resetMirrorMovingSkillTrigger(MirrorBossSkillConfig.settings());
    }

    public void killMirrorAsPlayer(ServerPlayer player, String reason) {
        if (player == null || this.level().isClientSide || !this.isAlive()) {
            return;
        }
        this.debugMirror("Mirror boss {} scripted player kill reason={} player={}.",
                this.getUUID(), reason, player.getGameProfile().getName());
        this.clearMirrorRuntimeState();
        this.invulnerableTime = 0;
        this.scriptedMirrorPlayerKillDamage = true;
        this.healthProtection.beginRestore();
        try {
            boolean hurt = this.hurt(this.damageSources().playerAttack(player),
                    Math.max(1000000.0F, this.getMaxHealth() * 1000.0F));
            if (!hurt && this.isAlive()) {
                this.setHealth(0.0F);
                this.die(this.damageSources().playerAttack(player));
            }
        } finally {
            this.healthProtection.endRestore();
            this.scriptedMirrorPlayerKillDamage = false;
        }
    }

    private boolean isMirrorPostSheatheRecoveryActive() {
        return this.mirrorRecoveryState != MirrorRecoveryState.NONE;
    }

    public void setMirrorPreSheatheVulnerable(ServerPlayer target, double retreatDistance, int afterimageCount,
                                              boolean vulnerable, String reason) {
        if (this.mirrorRecoveryState == MirrorRecoveryState.HURT
                || this.mirrorRecoveryState == MirrorRecoveryState.DEFLECT) {
            return;
        }
        if (!vulnerable || target == null || !target.isAlive()) {
            this.clearMirrorPreSheatheVulnerable(reason);
            return;
        }

        boolean firstTick = this.mirrorRecoveryState != MirrorRecoveryState.VULNERABLE;
        this.mirrorRecoveryState = MirrorRecoveryState.VULNERABLE;
        this.mirrorRecoveryVulnerableTicksRemaining = 0;
        this.mirrorRecoveryHurtTicks = 0;
        this.mirrorRecoveryHurtIdleTicks = 0;
        this.clearMirrorRecoveryHurtAnimationReplayState();
        this.mirrorRecoveryDeflectTicksRemaining = 0;
        this.mirrorRecoveryTargetUuid = target.getUUID();
        this.mirrorRecoveryRetreatDistance = retreatDistance;
        this.mirrorRecoveryAfterimageCount = afterimageCount;
        if (firstTick) {
            this.resetMirrorGuardChance();
            this.debugMirror("Mirror boss {} entered pre-sheathe vulnerable window reason={} target={} retreatDistance={} afterimageCount={}.",
                    this.getUUID(), reason, target.getGameProfile().getName(), retreatDistance, afterimageCount);
        }
    }

    public void clearMirrorPreSheatheVulnerable(String reason) {
        if (this.mirrorRecoveryState != MirrorRecoveryState.VULNERABLE) {
            return;
        }
        this.debugMirror("Mirror boss {} cleared pre-sheathe vulnerable window reason={}.", this.getUUID(), reason);
        this.clearMirrorPostSheatheRecovery(!this.isAnyMirrorSkillActive());
    }

    private void tickMirrorPostSheatheRecovery() {
        if (!this.isMirrorPostSheatheRecoveryActive()) {
            return;
        }

        if (this.mirrorRecoveryState == MirrorRecoveryState.VULNERABLE) {
            if (!this.isAnyMirrorSkillActive()) {
                this.clearMirrorPostSheatheRecovery();
            }
            return;
        }

        if (this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
            this.stopMirrorNavigationForRecovery();
            this.tickMirrorRecoveryHurtAnimationReplay();
            MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
            this.mirrorRecoveryHurtTicks++;
            this.mirrorRecoveryHurtIdleTicks++;
            if (this.mirrorRecoveryHurtTicks > settings.recoveryHurtMaxTicks) {
                this.mirrorRecoveryDeflectReady = true;
            }
            if (this.mirrorRecoveryHurtIdleTicks > settings.recoveryHurtIdleTimeoutTicks) {
                this.completeMirrorPostSheatheRecovery("hurt_idle_timeout");
            }
            return;
        }

        if (this.mirrorRecoveryState == MirrorRecoveryState.DEFLECT) {
            this.freezeMirrorMotion();
            this.mirrorRecoveryDeflectTicksRemaining--;
            if (this.mirrorRecoveryDeflectTicksRemaining <= 0) {
                this.completeMirrorPostSheatheRecovery("deflect_animation_finished");
            }
        }
    }

    private boolean handleMirrorRecoveryAttack(ServerPlayer attacker, boolean playerAttackDamage) {
        if (!this.isMirrorPostSheatheRecoveryActive()) {
            return false;
        }
        if (!playerAttackDamage) {
            return false;
        }
        if (this.mirrorRecoveryState == MirrorRecoveryState.VULNERABLE) {
            this.enterMirrorRecoveryHurt(attacker);
            if (this.mirrorRecoveryDeflectReady) {
                this.performMirrorRecoveryDeflect(attacker, playerAttackDamage);
                return true;
            }
            return false;
        }
        if (this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
            if (this.mirrorRecoveryDeflectReady) {
                this.performMirrorRecoveryDeflect(attacker, playerAttackDamage);
                return true;
            }
            this.refreshMirrorRecoveryHurtIdleTicks();
        }
        return false;
    }

    private void enterMirrorRecoveryHurt(ServerPlayer attacker) {
        this.mirrorRecoveryState = MirrorRecoveryState.HURT;
        this.mirrorRecoveryVulnerableTicksRemaining = 0;
        this.mirrorRecoveryHurtTicks = 0;
        this.mirrorRecoveryHurtIdleTicks = 0;
        this.clearMirrorRecoveryHurtAnimationReplayState();
        this.mirrorRecoveryDeflectTicksRemaining = 0;
        this.interruptMirrorSkillsForRecovery();
        SlashBladeCompat.interruptMirrorComboForRecoveryHurt(this);
        this.entityData.set(ACTION_LOCK_TICKS, 0);
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, 0);
        this.applyMirrorRecoveryKnockbackResistance(MirrorBossSkillConfig.settings());
        this.stopMirrorNavigationForRecovery();
        this.debugMirror("Mirror boss {} entered recovery hurt state attacker={} knockbackResistance={}.",
                this.getUUID(), attacker.getGameProfile().getName(),
                MirrorBossSkillConfig.settings().recoveryHurtKnockbackResistance);
    }

    private void prepareMirrorRecoveryDamage() {
        this.invulnerableTime = 0;
    }

    private void handleMirrorRecoveryHurtAnimationAfterDamage() {
        this.invulnerableTime = 0;
        SlashBladeCompat.interruptMirrorComboForRecoveryHurt(this);
        if (this.mirrorRecoveryHurtAnimationCooldownTicks > 0) {
            return;
        }

        this.clearMirrorRecoveryHurtAnimation();
        this.mirrorRecoveryPendingHurtAnimationTicks = RECOVERY_HURT_ANIMATION_REPLAY_DELAY_TICKS;
        this.mirrorRecoveryHurtAnimationCooldownTicks = MirrorBossSkillConfig.settings().recoveryHurtAnimationReplayIntervalTicks;
    }

    private void tickMirrorRecoveryHurtAnimationReplay() {
        if (this.mirrorRecoveryHurtAnimationCooldownTicks > 0) {
            this.mirrorRecoveryHurtAnimationCooldownTicks--;
        }
        if (this.mirrorRecoveryPendingHurtAnimationTicks <= 0) {
            return;
        }

        this.mirrorRecoveryPendingHurtAnimationTicks--;
        if (this.mirrorRecoveryPendingHurtAnimationTicks <= 0 && this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
            this.playMirrorRecoveryHurtAnimationNow();
        }
    }

    private void clearMirrorRecoveryHurtAnimation() {
        this.hurtTime = 0;
        this.hurtDuration = 0;
        this.hurtMarked = true;
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.broadcastEntityEvent(this, RECOVERY_CLEAR_HURT_ANIMATION_EVENT);
        }
    }

    public void playMirrorScriptedHurtAnimation() {
        this.playMirrorRecoveryHurtAnimationNow();
    }

    private void playMirrorRecoveryHurtAnimationNow() {
        this.hurtDuration = 10;
        this.hurtTime = this.hurtDuration;
        this.invulnerableTime = 0;
        this.hurtMarked = true;
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.broadcastEntityEvent(this, (byte) 2);
        }
    }

    private void faceMirrorRecoveryHurtAttacker(ServerPlayer attacker) {
        if (!MirrorBossSkillConfig.settings().recoveryHurtFaceAttackerOnHit) {
            return;
        }
        this.faceMirrorTarget(attacker);
    }

    private void recordMirrorRecoveryHit(float damageTaken) {
        if (!this.isMirrorSkillDamageTrackingWindowActive()) {
            return;
        }
        if (this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
            this.refreshMirrorRecoveryHurtIdleTicks();
        }
        if (damageTaken <= 0.0F) {
            return;
        }

        double threshold = this.mirrorRecoveryDamageThreshold();
        if (threshold <= 0.0D) {
            this.mirrorRecoveryDeflectReady = true;
            return;
        }
        this.mirrorRecoveryDamageTaken = (float) Math.min(threshold, this.mirrorRecoveryDamageTaken + damageTaken);
        if (this.mirrorRecoveryDamageTaken + 1.0E-4D >= threshold) {
            this.mirrorRecoveryDeflectReady = true;
        }
        this.debugMirror("Mirror boss {} skill damage tracked damageTaken={} total={} threshold={} deflectReady={}.",
                this.getUUID(), damageTaken, this.mirrorRecoveryDamageTaken, threshold, this.mirrorRecoveryDeflectReady);
    }

    private void refreshMirrorRecoveryHurtIdleTicks() {
        if (this.mirrorRecoveryHurtTicks <= MirrorBossSkillConfig.settings().recoveryHurtMaxTicks) {
            this.mirrorRecoveryHurtIdleTicks = 0;
        }
    }

    private void performMirrorRecoveryDeflect(ServerPlayer attacker, boolean directPlayerDamage) {
        this.performMirrorRecoveryDeflect(attacker, attacker, directPlayerDamage, attacker.getGameProfile().getName());
    }

    private void performMirrorRecoveryDeflect(LivingEntity guardTarget, Entity pushTarget,
                                              boolean directPlayerDamage, String attackerLabel) {
        this.guardChance = 0.0F;
        this.restoreMirrorRecoveryKnockbackResistance();
        this.clearMirrorRecoveryHurtAnimationReplayState();
        this.mirrorRecoveryState = MirrorRecoveryState.DEFLECT;
        this.mirrorRecoveryDeflectTicksRemaining = JUST_GUARD_ACTION_LOCK_TICKS;
        this.entityData.set(ACTION_LOCK_TICKS, JUST_GUARD_ACTION_LOCK_TICKS);
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, JUST_GUARD_INVULNERABLE_TICKS);
        this.faceMirrorTarget(guardTarget);
        SlashBladeCompat.playMirrorJustGuard(this, guardTarget);
        this.pushGuardedEntity(pushTarget);
        this.freezeMirrorMotion();
        this.debugMirror("Mirror boss {} recovery deflected attacker={} directPlayerDamage={}.",
                this.getUUID(), attackerLabel, directPlayerDamage);
    }

    private void completeMirrorPostSheatheRecovery(String reason) {
        UUID targetUuid = this.mirrorRecoveryTargetUuid;
        double retreatDistance = this.mirrorRecoveryRetreatDistance;
        int afterimageCount = this.mirrorRecoveryAfterimageCount;
        this.clearMirrorPostSheatheRecovery();
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, 0);
        SlashBladeCompat.resetMirrorCombo(this);
        ServerPlayer target = this.getServerPlayerByUuid(targetUuid);
        this.debugMirror("Mirror boss {} completed post-sheathe recovery reason={} targetPresent={}.",
                this.getUUID(), reason, target != null && target.isAlive());
        this.finishMirrorSkillRuntime(target, retreatDistance, afterimageCount);
    }

    private void clearMirrorPostSheatheRecovery() {
        this.clearMirrorPostSheatheRecovery(true);
    }

    private void clearMirrorPostSheatheRecovery(boolean clearDamageTracking) {
        this.restoreMirrorRecoveryKnockbackResistance();
        this.mirrorRecoveryState = MirrorRecoveryState.NONE;
        this.mirrorRecoveryVulnerableTicksRemaining = 0;
        this.mirrorRecoveryHurtTicks = 0;
        this.mirrorRecoveryHurtIdleTicks = 0;
        this.clearMirrorRecoveryHurtAnimationReplayState();
        if (clearDamageTracking) {
            this.clearMirrorSkillDamageTracking();
        }
        this.mirrorRecoveryDeflectTicksRemaining = 0;
        this.mirrorRecoveryTargetUuid = null;
        this.mirrorRecoveryRetreatDistance = 0.0D;
        this.mirrorRecoveryAfterimageCount = 0;
    }

    private void clearMirrorSkillDamageTracking() {
        this.mirrorRecoveryDamageTaken = 0.0F;
        this.mirrorRecoveryDeflectReady = false;
    }

    private void clearMirrorRecoveryHurtAnimationReplayState() {
        this.mirrorRecoveryHurtAnimationCooldownTicks = 0;
        this.mirrorRecoveryPendingHurtAnimationTicks = 0;
    }

    private void interruptMirrorSkillsForRecovery() {
        this.redirectInterruptedForcedComboEndToFuture("recovery_interrupt");
        this.mirrorSkills.resetRuntime();
        this.setMirrorFlightCenterStarActive(false);
        this.setMirrorFlightCenterStarFixedColor(-1);
        this.setMirrorFlightCenterStarOrbitalColorStartTick(-1);
        this.setMirrorCreativeFlyingVisualActive(false);
        this.setMirrorFallFlyingVisual(false);
        this.setMirrorFlightSpinActive(false);
        this.setMirrorFlightBankDegrees(0.0F);
        this.clearMirrorFlightRotation();
        this.setMirrorRenderHidden(false);
        this.setMirrorRenderAlpha(1.0F);
        this.setMirrorWeaponHidden(false);
        this.setMirrorBowVisualActive(false);
        this.setMirrorNoPhysics(false);
        this.clearMirrorNoGravityLocks();
        this.queuedMirrorSkillAfterJustGuard = false;
        this.setTarget(null);
    }

    private void redirectInterruptedForcedComboEndToFuture(String reason) {
        if (!"combo_end".equals(this.forcedMirrorSkillId)) {
            return;
        }
        if (this.getMirrorPhase() < 4) {
            this.forcedMirrorSkillId = "";
            this.debugMirror("Mirror boss {} cleared interrupted combo_end outside phase 4 reason={}.",
                    this.getUUID(), reason);
            return;
        }
        this.forcedMirrorSkillId = "combo_future";
        this.debugMirror("Mirror boss {} redirected interrupted combo_end chain to combo_future reason={}.",
                this.getUUID(), reason);
    }

    private boolean isAnyMirrorSkillActive() {
        return this.mirrorSkills.isAnyActive();
    }

    private ServerPlayer getServerPlayerByUuid(UUID uuid) {
        if (uuid == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(uuid);
    }

    private void applyMirrorRecoveryKnockbackResistance(MirrorBossSkillConfig.Settings settings) {
        AttributeInstance attribute = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (attribute == null) {
            return;
        }
        if (Double.isNaN(this.mirrorRecoveryPreviousKnockbackResistance)) {
            this.mirrorRecoveryPreviousKnockbackResistance = attribute.getBaseValue();
        }
        attribute.setBaseValue(settings.recoveryHurtKnockbackResistance);
    }

    private void restoreMirrorRecoveryKnockbackResistance() {
        if (Double.isNaN(this.mirrorRecoveryPreviousKnockbackResistance)) {
            return;
        }
        AttributeInstance attribute = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (attribute != null) {
            attribute.setBaseValue(this.mirrorRecoveryPreviousKnockbackResistance);
        }
        this.mirrorRecoveryPreviousKnockbackResistance = Double.NaN;
    }

    private void tickMirrorSkillSystem() {
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        MirrorBossSkillConfig.Combo1 combo1 = MirrorBossSkillConfig.combo1();
        MirrorBossSkillConfig.Combo2 combo2 = MirrorBossSkillConfig.combo2();
        MirrorBossSkillConfig.Combo3 combo3 = MirrorBossSkillConfig.combo3();
        MirrorBossSkillConfig.Combo4 combo4 = MirrorBossSkillConfig.combo4();
        MirrorBossSkillConfig.Combo5 combo5 = MirrorBossSkillConfig.combo5();
        MirrorBossSkillConfig.ComboSword comboSword = MirrorBossSkillConfig.comboSword();
        MirrorBossSkillConfig.ComboFly comboFly = MirrorBossSkillConfig.comboFly();
        MirrorBossSkillConfig.ComboFuture comboFuture = MirrorBossSkillConfig.comboFuture();

        if (this.mirrorSkills.tickActive(combo1, combo2, combo3, combo4, combo5, comboSword, comboFly, comboFuture,
                settings)) {
            return;
        }

        if (this.tickMirrorPhaseTransitionDeflect()) {
            return;
        }

        this.tickMirrorPhaseRecovery();

        if (!this.forcedMirrorSkillId.isBlank()) {
            if (!this.isMirrorActionLocked()) {
                this.startForcedMirrorSkillNow(this.forcedMirrorSkillId, "forced_resume");
            }
            return;
        }

        if (!this.pendingMirrorPhaseSkillId.isBlank()) {
            if (this.isMirrorActionLocked()) {
                return;
            }
            String skillId = this.pendingMirrorPhaseSkillId;
            boolean started = this.mirrorSkillSelector.tryStartSpecific(skillId, combo1, combo2, combo3, combo4,
                    combo5, comboSword, comboFly, comboFuture, settings, "phase_entry");
            this.debugMirror("Mirror boss {} phase entry skill={} started={}.", this.getUUID(), skillId, started);
            if (started) {
                this.pendingMirrorPhaseSkillId = "";
                this.resetMirrorMovingSkillTrigger(settings);
            } else if (!this.isMirrorPhaseTransitioning() && !this.mirrorFinaleDeathSequenceActive) {
                this.pendingMirrorPhaseSkillId = "";
            }
            return;
        }

        if (this.queuedMirrorSkillAfterJustGuard) {
            if (!settings.triggerAfterJustGuard) {
                this.queuedMirrorSkillAfterJustGuard = false;
                this.debugMirror("Mirror boss {} dropped queued just-guard skill because trigger is disabled.", this.getUUID());
                return;
            }
            if (!this.isMirrorActionLocked() && this.mirrorSkillSelector.tryStart(combo1, combo2, combo3, combo4,
                    combo5, comboSword, comboFly, comboFuture, settings, "just_guard")) {
                this.queuedMirrorSkillAfterJustGuard = false;
                this.debugMirror("Mirror boss {} consumed queued just-guard skill.", this.getUUID());
            }
            return;
        }

        if (!settings.triggerAfterMoving) {
            return;
        }

        if (this.mirrorMovingSkillTriggerTicks <= 0) {
            this.resetMirrorMovingSkillTrigger(settings);
        }
        if (this.isMirrorActionLocked()) {
            return;
        }

        this.mirrorMovingSkillTicks++;
        if (this.mirrorMovingSkillTicks >= this.mirrorMovingSkillTriggerTicks) {
            boolean started = this.mirrorSkillSelector.tryStart(combo1, combo2, combo3, combo4, combo5, comboSword,
                    comboFly, comboFuture, settings, "moving");
            this.debugMirror("Mirror boss {} moving trigger reached ticks={} threshold={} started={}.",
                    this.getUUID(), this.mirrorMovingSkillTicks, this.mirrorMovingSkillTriggerTicks, started);
        }
    }

    private void tickMirrorSkyCheck() {
        if (this.tickCount % MIRROR_SKY_CHECK_INTERVAL_TICKS != 0 || this.isMirrorPhaseTransitioning()) {
            return;
        }
        String skyModeId = this.desiredMirrorSkyMode();
        if (skyModeId.isBlank()) {
            return;
        }
        int sent = MirrorBossSkyBridge.ensureBossSky(this, skyModeId);
        if (sent > 0) {
            this.debugMirror("Mirror boss {} ensured out world sky phase={} sky={} sent={}.",
                    this.getUUID(), this.getMirrorPhase(), skyModeId, sent);
        }
    }

    private String desiredMirrorSkyMode() {
        int phase = Math.max(1, this.getMirrorPhase());
        if (phase >= 4) {
            return MirrorBossSkyBridge.SKY_STARFIELD;
        }
        if (phase >= 3) {
            return MirrorBossSkyBridge.SKY_TRIPLE_MOON;
        }
        if (phase >= 2) {
            return MirrorBossSkyBridge.SKY_BLOOD_MOON;
        }
        return MirrorBossSkyBridge.SKY_AURORA;
    }

    private void tickMirrorPhaseRecovery() {
        if (this.isMirrorUnengaged()
                || this.mirrorFinaleDeathSequenceActive
                || this.isMirrorPhaseTransitioning()) {
            return;
        }
        this.mirrorPhaseRecoveryCheckTicks++;
        if (this.mirrorPhaseRecoveryCheckTicks < PHASE_RECOVERY_CHECK_INTERVAL_TICKS) {
            return;
        }
        this.mirrorPhaseRecoveryCheckTicks = 0;

        this.rollbackMirrorPhaseToCurrentHealth("health_recovery_tick");
    }

    private boolean tickMirrorPhaseTransitionDeflect() {
        if (this.pendingMirrorPhaseDeflectTicks <= 0
                || this.pendingMirrorPhaseTransition <= 0 && !this.mirrorFinaleDeathSequenceActive) {
            return false;
        }

        this.freezeMirrorMotion();
        this.pendingMirrorPhaseDeflectTicks--;
        if (this.pendingMirrorPhaseDeflectTicks <= 0) {
            if (this.pendingMirrorPhaseTransition > 0) {
                this.pendingMirrorPhaseSkillId = this.phaseTransitionSkillId();
                this.debugMirror("Mirror boss {} phase transition deflect finished targetPhase={}; queued {}.",
                        this.getUUID(), this.pendingMirrorPhaseTransition, this.pendingMirrorPhaseSkillId);
            } else if (this.mirrorFinaleDeathSequenceActive) {
                this.setForcedMirrorSkill("combo_future");
                this.debugMirror("Mirror boss {} finale deflect finished; queued combo_future.",
                        this.getUUID());
            }
        }
        return true;
    }

    private void resumeMirrorScriptedPhaseAfterRuntimeRefresh(String reason) {
        if (this.isMirrorUnengaged()) {
            return;
        }

        if (this.pendingMirrorPhaseTransition > 0) {
            if (this.pendingMirrorPhaseDeflectTicks > 0) {
                this.lockMirrorAction(this.pendingMirrorPhaseDeflectTicks);
                this.entityData.set(SPECIAL_INVULNERABLE_TICKS, Math.max(
                        this.entityData.get(SPECIAL_INVULNERABLE_TICKS),
                        Math.min(JUST_GUARD_INVULNERABLE_TICKS, this.pendingMirrorPhaseDeflectTicks)
                ));
            } else if (this.pendingMirrorPhaseSkillId.isBlank()) {
                this.pendingMirrorPhaseSkillId = this.phaseTransitionSkillId();
            }
            this.debugMirror("Mirror boss {} resumed pending phase transition reason={} targetPhase={} deflectTicks={} pendingSkill={}.",
                    this.getUUID(), reason, this.pendingMirrorPhaseTransition, this.pendingMirrorPhaseDeflectTicks,
                    this.pendingMirrorPhaseSkillId.isBlank() ? "none" : this.pendingMirrorPhaseSkillId);
            return;
        }

        if (!this.mirrorFinaleDeathSequenceActive) {
            return;
        }

        this.setMirrorPhase(4);
        if (this.pendingMirrorPhaseDeflectTicks > 0) {
            this.lockMirrorAction(this.pendingMirrorPhaseDeflectTicks);
            this.entityData.set(SPECIAL_INVULNERABLE_TICKS, Math.max(
                    this.entityData.get(SPECIAL_INVULNERABLE_TICKS),
                    Math.min(JUST_GUARD_INVULNERABLE_TICKS, this.pendingMirrorPhaseDeflectTicks)
            ));
        } else if (this.forcedMirrorSkillId.isBlank()) {
            this.setForcedMirrorSkill("combo_future");
        }
        this.debugMirror("Mirror boss {} resumed finale sequence reason={} deflectTicks={} forcedSkill={}.",
                this.getUUID(), reason, this.pendingMirrorPhaseDeflectTicks,
                this.forcedMirrorSkillId.isBlank() ? "none" : this.forcedMirrorSkillId);
    }

    private void completeMirrorPhaseTransitionAfterSkill() {
        this.completePendingMirrorPhaseTransition("skill_finish", false);
    }

    private boolean completePendingMirrorPhaseTransitionWithoutSkill(String reason) {
        return this.completePendingMirrorPhaseTransition(reason, true);
    }

    private boolean completePendingMirrorPhaseTransition(String reason, boolean withoutSkill) {
        if (this.pendingMirrorPhaseTransition <= 0) {
            this.pendingMirrorPhaseSkillId = "";
            return false;
        }

        int targetPhase = this.pendingMirrorPhaseTransition;
        this.pendingMirrorPhaseTransition = 0;
        this.pendingMirrorPhaseSkillId = "";
        this.pendingMirrorPhaseDeflectTicks = 0;
        if (this.getMirrorPhase() >= targetPhase) {
            return false;
        }

        int previousPhase = Math.max(1, this.getMirrorPhase());
        this.setMirrorPhase(targetPhase);
        this.restoreMirrorWeaponForNonFinalPhase();
        this.resetMirrorSkillSequenceIfPoolChanged(previousPhase, targetPhase, reason);
        this.resetMirrorMovingSkillTrigger(MirrorBossSkillConfig.settings());
        this.debugMirror("Mirror boss {} completed phase transition to {} reason={} withoutSkill={} healthRatio={}.",
                this.getUUID(), targetPhase, reason, withoutSkill, this.mirrorHealthRatio());
        return true;
    }

    public void completeMirrorFinaleReviveIfNeeded(String reason) {
        if ((!this.mirrorFinaleDeathSequenceActive && this.getMirrorPhase() < 4)
                || this.getHealth() <= PHASE_LOCK_MIN_HEALTH) {
            return;
        }

        this.mirrorFinaleDeathSequenceActive = false;
        this.forcedMirrorSkillId = "";
        this.pendingMirrorPhaseSkillId = "";
        this.pendingMirrorPhaseTransition = 0;
        this.pendingMirrorPhaseDeflectTicks = 0;
        this.rollbackMirrorPhaseToCurrentHealth(reason);
        this.debugMirror("Mirror boss {} revived from finale death sequence reason={} healthRatio={}.",
                this.getUUID(), reason, this.mirrorHealthRatio());
    }

    private void rollbackMirrorPhaseToCurrentHealth(String reason) {
        int currentPhase = Math.max(1, this.getMirrorPhase());
        if (currentPhase >= 4 && this.getHealth() <= PHASE_LOCK_MIN_HEALTH) {
            return;
        }
        int desiredPhase = this.mirrorPhaseForCurrentHealth();
        if (desiredPhase >= currentPhase) {
            return;
        }

        this.setMirrorPhase(desiredPhase);
        this.restoreMirrorWeaponForNonFinalPhase();
        this.forcedMirrorSkillId = "";
        this.pendingMirrorPhaseSkillId = "";
        this.pendingMirrorPhaseTransition = 0;
        this.pendingMirrorPhaseDeflectTicks = 0;
        this.resetMirrorSkillSequenceIfPoolChanged(currentPhase, desiredPhase, reason);
        this.resetMirrorMovingSkillTrigger(MirrorBossSkillConfig.settings());
        this.debugMirror("Mirror boss {} rolled phase back {} -> {} reason={} healthRatio={}.",
                this.getUUID(), currentPhase, desiredPhase, reason, this.mirrorHealthRatio());
    }

    private void stabilizeMirrorPhaseToCurrentHealth(String reason) {
        if (this.mirrorFinaleDeathSequenceActive || this.isMirrorUnengaged()) {
            return;
        }
        int currentPhase = Math.max(1, this.getMirrorPhase());
        int desiredPhase = this.mirrorPhaseForCurrentHealth();
        if (desiredPhase == currentPhase) {
            this.pendingMirrorPhaseSkillId = "";
            this.pendingMirrorPhaseTransition = 0;
            this.pendingMirrorPhaseDeflectTicks = 0;
            return;
        }

        this.setMirrorPhase(desiredPhase);
        this.restoreMirrorWeaponForNonFinalPhase();
        this.forcedMirrorSkillId = "";
        this.pendingMirrorPhaseSkillId = "";
        this.pendingMirrorPhaseTransition = 0;
        this.pendingMirrorPhaseDeflectTicks = 0;
        this.resetMirrorSkillSequenceIfPoolChanged(currentPhase, desiredPhase, reason);
        this.resetMirrorMovingSkillTrigger(MirrorBossSkillConfig.settings());
        this.debugMirror("Mirror boss {} stabilized phase {} -> {} reason={} healthRatio={}.",
                this.getUUID(), currentPhase, desiredPhase, reason, this.mirrorHealthRatio());
    }

    private void resetMirrorSkillSequenceIfPoolChanged(int previousPhase, int nextPhase, String reason) {
        if (this.usesMirrorTestSkillSelectionOrder()
                || mirrorSkillSequencePool(previousPhase) == mirrorSkillSequencePool(nextPhase)) {
            return;
        }
        this.mirrorSkillSelector.resetSequence();
        this.debugMirror("Mirror boss {} reset skill sequence after phase pool change {} -> {} reason={}.",
                this.getUUID(), previousPhase, nextPhase, reason);
    }

    private static int mirrorSkillSequencePool(int phase) {
        int clampedPhase = Mth.clamp(phase, 1, 4);
        if (clampedPhase >= 4) {
            return 3;
        }
        if (clampedPhase >= 3) {
            return 2;
        }
        return 1;
    }

    private String phaseTransitionSkillId() {
        return this.pendingMirrorPhaseTransition == 2 ? "combo_sword" : "combo_fly";
    }

    private int mirrorPhaseForCurrentHealth() {
        double healthRatio = this.mirrorHealthRatio();
        if (healthRatio > PHASE_TWO_HEALTH_THRESHOLD) {
            return 1;
        }
        if (healthRatio > PHASE_THREE_HEALTH_THRESHOLD) {
            return 2;
        }
        return 3;
    }

    private void restoreMirrorWeaponForNonFinalPhase() {
        if (this.level().isClientSide || this.getMirrorPhase() >= 4) {
            return;
        }
        this.setMirrorBowVisualActive(false);
        this.setMirrorWeaponHidden(false);
        SlashBladeCompat.ensureBladeEquipped(this);
        SlashBladeCompat.forceMirrorBladeSync(this);
    }

    private double mirrorHealthRatio() {
        return this.getHealth() / Math.max(1.0F, this.getMaxHealth());
    }

    private void resetMirrorMovingSkillTrigger(MirrorBossSkillConfig.Settings settings) {
        int phase = Math.max(1, this.getMirrorPhase());
        int min = phase >= 3 ? PHASE_THREE_MOVING_TRIGGER_MIN_TICKS
                : phase >= 2 ? PHASE_TWO_MOVING_TRIGGER_MIN_TICKS
                : Math.max(0, settings.movingTriggerMinTicks);
        int max = phase >= 3 ? PHASE_THREE_MOVING_TRIGGER_MAX_TICKS
                : phase >= 2 ? PHASE_TWO_MOVING_TRIGGER_MAX_TICKS
                : Math.max(min, settings.movingTriggerMaxTicks);
        max = Math.max(min, max);
        this.mirrorMovingSkillTriggerTicks = min == max ? min : min + this.getRandom().nextInt(max - min + 1);
        this.mirrorMovingSkillTicks = 0;
        this.debugMirror("Mirror boss {} moving trigger reset phase={} min={} max={} nextThreshold={}.",
                this.getUUID(), phase, min, max, this.mirrorMovingSkillTriggerTicks);
    }

    private void tickMirrorOrbitWatchdog() {
        if (this.tickCount % MirrorBossMovementHelper.DISTANCE_CHECK_INTERVAL != 0) {
            return;
        }
        if (this.isMirrorActionLocked() || this.mirrorSkills.isAnyActive()) {
            return;
        }

        ServerPlayer target = this.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            return;
        }

        Vec3 radial = MirrorBossMovementHelper.horizontalOffsetFromTarget(this, target);
        double distance = radial.length();
        if (distance < MirrorBossMovementHelper.MIN_DISTANCE || distance > MirrorBossMovementHelper.MAX_DISTANCE) {
            this.debugMirror("Mirror boss {} orbit watchdog correcting distance={} min={} max={} target={}.",
                    this.getUUID(), distance, MirrorBossMovementHelper.MIN_DISTANCE, MirrorBossMovementHelper.MAX_DISTANCE,
                    target.getGameProfile().getName());
            MirrorBossMovementHelper.correctDistanceAndStartOrbit(this, target, "orbit_watchdog");
        } else if (this.getNavigation().isDone()) {
            this.debugMirror("Mirror boss {} orbit watchdog restarting path distance={} target={}.",
                    this.getUUID(), distance, target.getGameProfile().getName());
            MirrorBossMovementHelper.startOrbitPath(this, target, "orbit_watchdog_nav_done");
        }
    }

    private boolean handleMovingDefense(ServerPlayer attacker, boolean directPlayerDamage) {
        if (this.guardChance > 0.0F && this.getRandom().nextFloat() < this.guardChance) {
            this.performMirrorJustGuard(attacker, directPlayerDamage);
            return false;
        }
        this.performMirrorDodge(attacker);
        double chanceIncrement = MirrorBossSkillConfig.settings().movingGuardChanceIncrement;
        this.guardChance = (float) Math.min(1.0D, this.guardChance + chanceIncrement);
        return false;
    }

    private boolean isMirrorRoamingDamageProtected() {
        return !this.isMirrorActionLocked() && !this.isAnyMirrorSkillActive();
    }

    private boolean handleRoamingDamage(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer serverPlayer && this.isMirrorTarget(serverPlayer)) {
            boolean directPlayerDamage = source.getDirectEntity() == serverPlayer;
            return this.handleMovingDefense(serverPlayer, directPlayerDamage);
        }

        this.debugMirror("Mirror boss {} cancelled roaming damage source={} attacker={} direct={}.",
                this.getUUID(), source.type().msgId(), this.debugNameOf(attacker),
                this.debugNameOf(source.getDirectEntity()));
        return false;
    }

    private float applyMirrorIncomingDamageModifiers(DamageSource source, float amount) {
        if (amount <= 0.0F) {
            return amount;
        }

        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        float adjustedAmount = amount;
        adjustedAmount = this.applyMirrorMagicDamageReduction(source, adjustedAmount, settings);
        adjustedAmount = this.applyMirrorFixedDamageReduction(adjustedAmount, settings);
        adjustedAmount = this.applyMirrorNormalDamageTakenMultiplier(adjustedAmount, settings);
        adjustedAmount = this.clampMirrorDamageCap(adjustedAmount, settings);
        return adjustedAmount;
    }

    private float applyMirrorMagicDamageReduction(DamageSource source, float amount,
                                                  MirrorBossSkillConfig.Settings settings) {
        if (amount <= 0.0F || source == null || !source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            return amount;
        }

        double reduction = Mth.clamp(settings.magicDamageReduction, 0.0D, 1.0D);
        float adjustedAmount = (float) (amount * (1.0D - reduction));
        this.debugMirror("Mirror boss {} magic damage reduction sourceAmount={} reduction={} adjustedAmount={}.",
                this.getUUID(), amount, reduction, adjustedAmount);
        return adjustedAmount;
    }

    private float applyMirrorFixedDamageReduction(float amount, MirrorBossSkillConfig.Settings settings) {
        if (amount <= 0.0F) {
            return amount;
        }

        double reduction = Mth.clamp(settings.fixedDamageReduction, 0.0D, 1.0D);
        if (reduction <= 0.0D) {
            return amount;
        }

        float adjustedAmount = (float) (amount * (1.0D - reduction));
        this.debugMirror("Mirror boss {} fixed damage reduction sourceAmount={} reduction={} adjustedAmount={}.",
                this.getUUID(), amount, reduction, adjustedAmount);
        return adjustedAmount;
    }

    private float applyMirrorNormalDamageTakenMultiplier(float amount, MirrorBossSkillConfig.Settings settings) {
        if (amount <= 0.0F || this.mirrorRecoveryState == MirrorRecoveryState.HURT) {
            return amount;
        }

        double multiplier = Mth.clamp(settings.damageTakenMultiplier, 0.0D, 1000.0D);
        if (multiplier == 1.0D) {
            return amount;
        }

        float adjustedAmount = (float) (amount * multiplier);
        this.debugMirror("Mirror boss {} normal damage taken multiplier sourceAmount={} multiplier={} adjustedAmount={}.",
                this.getUUID(), amount, multiplier, adjustedAmount);
        return adjustedAmount;
    }

    private float clampMirrorDamageCap(float amount, MirrorBossSkillConfig.Settings settings) {
        if (amount <= 0.0F) {
            return amount;
        }

        double cap = Mth.clamp(settings.damageCap, 0.0D, 100000.0D);
        if (cap <= 0.0D) {
            return amount;
        }

        float adjustedAmount = Math.min(amount, (float) cap);
        this.debugMirror("Mirror boss {} damage cap sourceAmount={} cap={} adjustedAmount={}.",
                this.getUUID(), amount, cap, adjustedAmount);
        return adjustedAmount;
    }

    private void performMirrorDodge(ServerPlayer attacker) {
        Vec3 destination = MirrorBossMovementHelper.dodgeDestinationOneSecondAhead(this, attacker);
        this.debugMirror("Mirror boss {} dodging attacker={} destination={}.",
                this.getUUID(), attacker.getGameProfile().getName(), destination);
        MirrorBossMovementHelper.teleportWithEnderEffects(this, destination);
    }

    private void performMirrorJustGuard(ServerPlayer attacker, boolean directPlayerDamage) {
        this.guardChance = 0.0F;
        this.lockMirrorAction(JUST_GUARD_ACTION_LOCK_TICKS);
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, JUST_GUARD_INVULNERABLE_TICKS);
        this.faceMirrorTarget(attacker);
        SlashBladeCompat.playMirrorJustGuard(this, attacker);
        this.queuedMirrorSkillAfterJustGuard = true;
        this.debugMirror("Mirror boss {} just-guard attacker={} directPlayerDamage={} queuedSkill=true.",
                this.getUUID(), attacker.getGameProfile().getName(), directPlayerDamage);
        if (directPlayerDamage) {
            this.pushDirectGuardedPlayer(attacker);
        }
    }

    private void pushDirectGuardedPlayer(ServerPlayer player) {
        this.pushGuardedEntity(player);
    }

    private void pushGuardedEntity(Entity entity) {
        if (entity == null) {
            return;
        }
        Vec3 away = entity.position().subtract(this.position());
        if (away.lengthSqr() < 1.0E-4D) {
            away = entity.getLookAngle().scale(-1.0D);
        }
        Vec3 push = away.normalize()
                .scale(JUST_GUARD_DIRECT_PLAYER_PUSH_HORIZONTAL)
                .add(0.0D, JUST_GUARD_DIRECT_PLAYER_PUSH_UPWARD, 0.0D);
        entity.setDeltaMovement(push);
        entity.hurtMarked = true;
        if (entity instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }

    private void freezeMirrorMotion() {
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
        this.setSpeed(0.0F);
        this.setDeltaMovement(Vec3.ZERO);
    }

    private void stopMirrorNavigationForRecovery() {
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
        this.setSpeed(0.0F);
    }

    void debugMirror(String message, Object... args) {
        if (MirrorBossSkillConfig.settings().debugLog) {
            StarFantasyMirrorBossMod.LOGGER.info(message, args);
        }
    }

    private void debugMirrorYawSnapshot(String reason) {
        if (!MirrorBossSkillConfig.settings().debugLog) {
            return;
        }
        boolean comboFlyActive = this.mirrorSkills.isComboFlyActive();
        boolean comboSwordActive = this.mirrorSkills.isComboSwordActive();
        boolean comboFutureActive = this.mirrorSkills.isComboFutureActive();
        if (!this.isMirrorActionLocked() && !this.mirrorSkills.isAnyActive()) {
            return;
        }
        int interval = comboSwordActive || comboFlyActive || comboFutureActive ? 2 : 5;
        if (this.tickCount % interval != 0) {
            return;
        }

        float yawBodyDiff = Mth.wrapDegrees(this.getYRot() - this.yBodyRot);
        float yawHeadDiff = Mth.wrapDegrees(this.getYRot() - this.yHeadRot);
        ServerPlayer target = this.getMirrorTargetPlayer();
        Float targetYaw = target == null ? null : yawFromHorizontalDirection(target.position().subtract(this.position()));
        Float motionYaw = yawFromHorizontalDirection(this.getDeltaMovement());
        StarFantasyMirrorBossMod.LOGGER.info("Mirror boss {} FACING_DIAG server reason={} tick={} combo1Active={} combo2Active={} combo3Active={} combo4Active={} combo5Active={} comboSwordActive={} comboFlyActive={} comboFutureActive={} locked={} lockTicks={} flightActive={} flightYaw={} flightPitch={} yRot={} yRotO={} xRot={} xRotO={} body={} bodyO={} head={} headO={} yawBodyDiff={} yawHeadDiff={} targetYaw={} motionYaw={} targetPos={} pos={} delta={}.",
                this.getUUID(), reason, this.tickCount, this.mirrorSkills.isCombo1Active(), this.mirrorSkills.isCombo2Active(),
                this.mirrorSkills.isCombo3Active(), this.mirrorSkills.isCombo4Active(), this.mirrorSkills.isCombo5Active(),
                comboSwordActive, comboFlyActive, comboFutureActive, this.isMirrorActionLocked(),
                this.entityData.get(ACTION_LOCK_TICKS), this.hasMirrorFlightRotation(), this.getMirrorFlightYaw(),
                this.getMirrorFlightPitch(), this.getYRot(), this.yRotO, this.getXRot(), this.xRotO,
                this.yBodyRot, this.yBodyRotO, this.yHeadRot, this.yHeadRotO, yawBodyDiff, yawHeadDiff,
                targetYaw, motionYaw, target == null ? "none" : target.position(), this.position(),
                this.getDeltaMovement());
    }

    private String debugNameOf(Entity entity) {
        if (entity == null) {
            return "none";
        }
        if (entity instanceof ServerPlayer player) {
            return player.getGameProfile().getName();
        }
        return entity.getType() + ":" + entity.getUUID();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("CombatHitInvulnerabilityTicks", this.healthProtection.invulnerabilityTicks());
        super.addAdditionalSaveData(tag);
        this.getMirrorTargetUuid().ifPresent(uuid -> tag.putUUID(TAG_TARGET_UUID, uuid));
        tag.putString(TAG_TARGET_NAME, this.getMirrorTargetName());
        tag.putInt(TAG_APPEARANCE_VERSION, this.getAppearanceVersion());
        tag.putInt(TAG_ACTION_LOCK_TICKS, this.entityData.get(ACTION_LOCK_TICKS));
        tag.putInt(TAG_SPECIAL_INVULNERABLE_TICKS, this.entityData.get(SPECIAL_INVULNERABLE_TICKS));
        tag.putBoolean(TAG_MIRROR_UNENGAGED, this.isMirrorUnengaged());
        tag.putBoolean("MirrorCreativeTargetPaused", this.mirrorCreativeTargetPaused);
        tag.putInt(TAG_MIRROR_PHASE, this.getMirrorPhase());
        tag.putFloat(TAG_GUARD_CHANCE, this.guardChance);
        tag.putBoolean(TAG_TEST_SKILL_SELECTION_ORDER, this.mirrorTestSkillSelectionOrder);
        if (this.pendingMirrorPhaseTransition > 0) {
            tag.putInt(TAG_PENDING_PHASE_TRANSITION, this.pendingMirrorPhaseTransition);
        }
        if (this.pendingMirrorPhaseDeflectTicks > 0) {
            tag.putInt(TAG_PENDING_PHASE_DEFLECT_TICKS, this.pendingMirrorPhaseDeflectTicks);
        }
        tag.putBoolean(TAG_FINALE_DEATH_SEQUENCE, this.mirrorFinaleDeathSequenceActive);
        tag.putInt(TAG_UNENGAGED_TICKS, this.mirrorUnengagedTicks);
        tag.putBoolean(TAG_WAITING_FOR_DEAD_TARGET_RETURN, this.waitingForDeadTargetReturn);
        if (this.deadTargetReturnWaitTicks > 0) {
            tag.putInt(TAG_DEAD_TARGET_RETURN_WAIT_TICKS, this.deadTargetReturnWaitTicks);
        }
        if (!this.isMirrorUnengaged() && this.mirrorDivineShackleKillStacks > 0) {
            tag.putInt(TAG_DIVINE_SHACKLE_KILL_STACKS, this.mirrorDivineShackleKillStacks);
        }
        if (this.mirrorPowerChairPos != null) {
            tag.putInt(TAG_POWER_CHAIR_X, this.mirrorPowerChairPos.getX());
            tag.putInt(TAG_POWER_CHAIR_Y, this.mirrorPowerChairPos.getY());
            tag.putInt(TAG_POWER_CHAIR_Z, this.mirrorPowerChairPos.getZ());
            tag.putString(TAG_POWER_CHAIR_FACING, this.mirrorPowerChairFacing.getName());
            tag.putBoolean(TAG_POWER_CHAIR_BOUND, this.mirrorPowerChairBound);
        }
        if (!this.forcedMirrorSkillId.isBlank()) {
            tag.putString(TAG_FORCED_SKILL_ID, this.forcedMirrorSkillId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.healthProtection.beginRestore();
        try {
            this.readCombatSaveData(tag);
        } finally {
            this.healthProtection.endRestore();
        }
    }

    private void readCombatSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.clearFire();
        if (tag.hasUUID(TAG_TARGET_UUID)) {
            this.entityData.set(MIRROR_TARGET_UUID, Optional.of(tag.getUUID(TAG_TARGET_UUID)));
        } else {
            this.entityData.set(MIRROR_TARGET_UUID, Optional.empty());
        }
        this.entityData.set(MIRROR_TARGET_NAME, tag.getString(TAG_TARGET_NAME));
        this.entityData.set(APPEARANCE_VERSION, tag.getInt(TAG_APPEARANCE_VERSION));
        this.entityData.set(ACTION_LOCK_TICKS, 0);
        this.entityData.set(SPECIAL_INVULNERABLE_TICKS, 0);
        int savedPhase = tag.contains(TAG_MIRROR_PHASE)
                ? Mth.clamp(tag.getInt(TAG_MIRROR_PHASE), 0, 4)
                : (tag.getBoolean(TAG_MIRROR_UNENGAGED) ? 0 : 1);
        boolean unengaged = tag.getBoolean(TAG_MIRROR_UNENGAGED);
        int savedPendingPhaseTransition = Mth.clamp(tag.getInt(TAG_PENDING_PHASE_TRANSITION), 0, 3);
        int savedPendingPhaseDeflectTicks = Mth.clamp(tag.getInt(TAG_PENDING_PHASE_DEFLECT_TICKS), 0,
                JUST_GUARD_ACTION_LOCK_TICKS);
        boolean savedFinaleDeathSequence = tag.getBoolean(TAG_FINALE_DEATH_SEQUENCE);
        boolean savedWaitingForDeadTargetReturn = tag.getBoolean(TAG_WAITING_FOR_DEAD_TARGET_RETURN);
        int savedDeadTargetReturnWaitTicks = Mth.clamp(tag.getInt(TAG_DEAD_TARGET_RETURN_WAIT_TICKS), 0,
                TARGET_DEATH_RETURN_TIMEOUT_TICKS);
        int savedDivineShackleKillStacks = Mth.clamp(tag.getInt(TAG_DIVINE_SHACKLE_KILL_STACKS),
                0, DIVINE_SHACKLES_TRUE_KILL_STACKS - 1);
        this.mirrorUnengagedTicks = Math.max(0, tag.getInt(TAG_UNENGAGED_TICKS));
        this.mirrorPowerChairPos = null;
        this.mirrorPowerChairFacing = Direction.NORTH;
        this.mirrorPowerChairBound = false;
        if (tag.contains(TAG_POWER_CHAIR_X) && tag.contains(TAG_POWER_CHAIR_Y) && tag.contains(TAG_POWER_CHAIR_Z)) {
            this.mirrorPowerChairPos = new BlockPos(tag.getInt(TAG_POWER_CHAIR_X), tag.getInt(TAG_POWER_CHAIR_Y),
                    tag.getInt(TAG_POWER_CHAIR_Z));
            this.mirrorPowerChairFacing = Direction.byName(tag.getString(TAG_POWER_CHAIR_FACING));
            if (this.mirrorPowerChairFacing == null || this.mirrorPowerChairFacing.getAxis() == Direction.Axis.Y) {
                this.mirrorPowerChairFacing = Direction.NORTH;
            }
            this.mirrorPowerChairBound = tag.contains(TAG_POWER_CHAIR_BOUND)
                    ? tag.getBoolean(TAG_POWER_CHAIR_BOUND)
                    : unengaged;
        }
        this.mirrorTestSkillSelectionOrder = tag.getBoolean(TAG_TEST_SKILL_SELECTION_ORDER);
        this.guardChance = Math.max(0.0F, Math.min(1.0F, tag.getFloat(TAG_GUARD_CHANCE)));
        String savedForcedMirrorSkillId = sanitizeForcedMirrorSkillId(tag.getString(TAG_FORCED_SKILL_ID));
        this.postLoadRebindTicks = POST_LOAD_REBIND_DELAY_TICKS;
        this.clearMirrorRuntimeState();
        this.setMirrorUnengaged(unengaged);
        this.mirrorFinaleDeathSequenceActive = false;
        if (!unengaged) {
            this.setMirrorPhase(savedPhase <= 0 ? 1 : savedPhase);
            this.pendingMirrorPhaseTransition = savedPendingPhaseTransition;
            if (this.pendingMirrorPhaseTransition > 0) {
                this.pendingMirrorPhaseDeflectTicks = savedPendingPhaseDeflectTicks;
                if (this.pendingMirrorPhaseDeflectTicks <= 0) {
                    this.pendingMirrorPhaseSkillId = this.phaseTransitionSkillId();
                }
            }
            this.mirrorFinaleDeathSequenceActive = savedFinaleDeathSequence && this.getMirrorPhase() >= 4;
            if (this.getMirrorPhase() >= 4) {
                this.forcedMirrorSkillId = savedForcedMirrorSkillId;
            }
            if (this.mirrorFinaleDeathSequenceActive) {
                if (this.pendingMirrorPhaseTransition <= 0) {
                    this.pendingMirrorPhaseDeflectTicks = savedPendingPhaseDeflectTicks;
                }
                if (this.forcedMirrorSkillId.isBlank()) {
                    this.forcedMirrorSkillId = "combo_future";
                }
            }
        }
        this.waitingForDeadTargetReturn = !unengaged
                && savedWaitingForDeadTargetReturn
                && this.getMirrorTargetUuid().isPresent();
        this.deadTargetReturnWaitTicks = this.waitingForDeadTargetReturn ? savedDeadTargetReturnWaitTicks : 0;
        this.mirrorDivineShackleKillStacks = !unengaged && this.getMirrorTargetUuid().isPresent()
                ? savedDivineShackleKillStacks
                : 0;
        this.mirrorCreativeTargetPaused = !unengaged && tag.getBoolean("MirrorCreativeTargetPaused");
        this.healthProtection.setInvulnerabilityTicks(tag.getInt("CombatHitInvulnerabilityTicks"));
    }

    private static String sanitizeForcedMirrorSkillId(String skillId) {
        if ("combo1".equalsIgnoreCase(skillId)) {
            return "combo1";
        }
        if ("combo1_ph2".equalsIgnoreCase(skillId)) {
            return "combo1_ph2";
        }
        if ("combo2".equalsIgnoreCase(skillId)) {
            return "combo2";
        }
        if ("combo2_ph2".equalsIgnoreCase(skillId)) {
            return "combo2_ph2";
        }
        if ("combo3".equalsIgnoreCase(skillId)) {
            return "combo3";
        }
        if ("combo3_ph2".equalsIgnoreCase(skillId)) {
            return "combo3_ph2";
        }
        if ("combo4".equalsIgnoreCase(skillId)) {
            return "combo4";
        }
        if ("combo4_ph2".equalsIgnoreCase(skillId)) {
            return "combo4_ph2";
        }
        if ("combo5".equalsIgnoreCase(skillId)) {
            return "combo5";
        }
        if ("combo5_ph2".equalsIgnoreCase(skillId)) {
            return "combo5_ph2";
        }
        if ("combo_sword".equalsIgnoreCase(skillId)) {
            return "combo_sword";
        }
        if ("combo_fly".equalsIgnoreCase(skillId)) {
            return "combo_fly";
        }
        if ("combo_future".equalsIgnoreCase(skillId)) {
            return "combo_future";
        }
        if ("combo_end".equalsIgnoreCase(skillId)) {
            return "combo_end";
        }
        return "";
    }

    public static boolean isSupportedMirrorSkillId(String skillId) {
        return !sanitizeForcedMirrorSkillId(skillId).isBlank();
    }

    private static boolean isMirrorFinaleSkill(String skillId) {
        return "combo_future".equals(skillId) || "combo_end".equals(skillId);
    }
}
