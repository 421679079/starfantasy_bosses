package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.bosses.outworld.OutWorlds;
import com.starfantasy.library.vfx.StarFantasyScreenEffects;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.bosses.config.VoidWormConfig;
import com.starfantasy.bosses.entity.yaya.YayaEntity;
import com.starfantasy.library.combat.CombatHealthEntity;
import com.starfantasy.library.combat.CombatHealthProtection;
import com.starfantasy.library.combat.StarFantasyDamageTypeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class VoidWormEntity extends LivingEntity implements GeoEntity, CombatHealthEntity, Enemy {
    public enum Phase { ENTRY, ORBIT, BRAKE, ROAR, RECOVER, CHASE, RISE, RETREAT, DORMANT, DYING,
        CORE_SURFACE, CORE_ORBIT, CORE_LIFT, CORE_LASER, CORE_RECOVER,
        ASSAULT_APPROACH, ASSAULT_WARNING, ASSAULT_DASH, ASSAULT_CLOSE,
        WEB_ENTRY, WEB_ORBIT, WEB_RISE, WEB_BRAKE, WEB_HOLD, WEB_OPEN, WEB_CAST, WEB_CLOSE, WEB_RECOVER,
        WHITE_HOLE_ENTRY, WHITE_HOLE_ORBIT, WHITE_HOLE_CLOSE, WHITE_HOLE_EXIT, DIVE_ARC, DIVE_EXIT,
        WORMHOLE_ENTER, WORMHOLE_ATTACK, WORMHOLE_ROAR,
        WORMHOLE_CHARGE_ENTER, WORMHOLE_CHARGE_LOCK, WORMHOLE_CHARGE_DASH, WORMHOLE_CHARGE_ROAR,
        REWIND_ENTRY, REWIND_ORBIT, REWIND_CLOSE, FINAL_DESCEND, FINAL_COIL, FINAL_RISE, FINAL_IDLE, HOPE_SUPPORT, HOPE_DEATH }
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VISIBLE = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> COMBAT_MUSIC_ACTIVE = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> PHASE_START = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> BODY_INDEX = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CORE_SCALE = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> CORE_ANCHOR = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DEATH_START = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CORE_ATTACK_START = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> WHITE_HOLE_CORE_START = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> CORE_ARMOR_BONUS = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COMBAT_PHASE = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ASSAULT_PHASE = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.INT);
    private final List<VoidWormBarrageEntity> assaultShots=new ArrayList<>();
    private final List<VoidWormBarrageEntity> coreStrikeShots=new ArrayList<>();
    private int coreStrikeInstance;
    private int assaultInstance;
    private Vec3 summonGround;
    private VoidWormCoreRoute coreRoute;
    private double coreRouteDistance, coreRouteSpeed, surfaceY;
    private VoidWormCoreLaserEntity coreLaser;
    private VoidWormWebSkill webSkill;
    private VoidWormWhiteHoleSkill whiteHoleSkill;
    private VoidWormDiveSkill diveSkill;
    private VoidWormWormholeSkill wormholeSkill;
    private VoidWormWormholeChargeSkill wormholeChargeSkill;
    private VoidWormFinalSkill finalSkill;
    private VoidWormHopeReward hopeReward;
    private VoidWormSupport support;
    private Boolean deniaSupportOverride;
    private static final EntityDataAccessor<Boolean> DENIA_SUPPORT_ACTIVE = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.BOOLEAN);
    private Vec3 finalCoreDeathPosition;
    private static final EntityDataAccessor<Integer> FINAL_CINEMATIC_STAGE = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> FINAL_CINEMATIC_START = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FINAL_CORE_RETURN_START = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> CORE_REWIND_CLOCK = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> REWIND_START = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FINAL_IDLE_START = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FINAL_CORE_START = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FINAL_CLOSE_START = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> FINAL_ATTACK = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FINAL_ATTACK_ANIMATION = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CLOCK_X = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CLOCK_Y = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CLOCK_Z = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CLOCK_YAW = SynchedEntityData.defineId(VoidWormEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> WORMHOLE_EXIT = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHARGE_MOTION = SynchedEntityData.defineId(VoidWormEntity.class, EntityDataSerializers.BOOLEAN);
    private final CombatHealthProtection healthProtection = new CombatHealthProtection();
    private boolean receivingFinalCoreDamage;
    private final VoidWormCombat combat = new VoidWormCombat(this);
    private Vec3 deathVelocity = Vec3.ZERO;
    private DamageSource deathSource;
    private boolean rewardsDropped;
    private boolean deathChargePlayed, deathVisualSent;
    private ListTag savedDeathParts;
    private ListTag savedDeathPath;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final VoidWormPath path = new VoidWormPath(VoidWormTuning.TAIL_DISTANCE + 16);
    private final List<VoidWormEntity> parts = new ArrayList<>();
    private final VoidWormChunks chunks = new VoidWormChunks();
    private VoidWormEntity owner;
    private VoidWormRitualEntity ritual;
    private UUID targetUuid;
    private UUID lastTargetUuid;
    private VoidWormReturnRoute returnRoute;
    private double returnDistance;
    private double returnEntryTravel = Double.NaN;
    private Vec3 direction = new Vec3(0, 0, 1);
    private Vec3 orbitCenter;
    private double orbitAngle;
    private double brakeSpeed;
    private Vec3 committed;
    private Vec3 coreExitDirection;
    private Vec3 assaultAim, assaultDirection;
    private final VoidWormTargetMotion targetMotion = new VoidWormTargetMotion();
    private double assaultBrakeSpeed;
    private int assaultCharges;
    private boolean assaultEnteredRange;
    private VoidWormAssaultClearance assaultClearance;
    private boolean assaultSky, assaultClimbing;
    private double assaultRiseY;
    private boolean assaultEntryChecked;
    private VoidWormFlightRoute assaultEntryRoute;
    private double assaultEntryTravel;
    private VoidWormRoaming roaming;
    private UUID roamingTarget;
    private boolean roamingAirborne, roamingWindowReady;
    private int roamingTicks;
    private int nextSkillIndex,pendingPhaseTransition;
    private boolean resumeWithoutRoam;
    private int commitTicks;
    private int noPlayerTicks;
    private int phaseTicks;
    private boolean initialized;
    private boolean restorePending;
    private Vec3 savedPortal;
    private int lerpSteps;
    private Vec3 lerpPosition;
    private float lerpYaw, lerpPitch;
    private float renderYaw, renderPitch, renderYawOld, renderPitchOld;
    private boolean renderRotationInitialized;
    private float coreScaleOld, coreScaleRender, retreatCoreScale;

    public float renderYaw(float partialTick) {
        return renderRotationInitialized ? Mth.rotLerp(partialTick, renderYawOld, renderYaw) : getYRot();
    }
    public float renderPitch(float partialTick) {
        return renderRotationInitialized ? Mth.lerp(partialTick, renderPitchOld, renderPitch) : getXRot();
    }
    private void resetRenderRotation() {
        renderYaw = renderYawOld = getYRot();
        renderPitch = renderPitchOld = getXRot();
        renderRotationInitialized = true;
    }

    public VoidWormEntity(EntityType<? extends VoidWormEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        healthProtection.enable();
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }

    @Override
    public void canUpdate(boolean value) {
        super.canUpdate(value || BossControl.protects(this));
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes().add(Attributes.MAX_HEALTH, VoidWormConfig.bossHealth())
                .add(Attributes.ARMOR, VoidWormConfig.armor()).add(Attributes.ARMOR_TOUGHNESS, VoidWormConfig.armor())
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, 40);
    }
    @Override public Iterable<ItemStack> getArmorSlots() { return List.of(); }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) { return ItemStack.EMPTY; }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }
    @Override public void aiStep() {}
    @Override protected void tickDeath() {}
    @Override public CombatHealthProtection combatHealthProtection() { return healthProtection; }
    @Override public double combatDamageCap() { return VoidWormConfig.damageCap(); }
    @Override public int combatHitInvulnerabilityTicks() { return VoidWormConfig.hitInvulnerabilityTicks(); }
    private boolean hopeFinalePending;
    private UUID hopeFinisher;
    @Override public boolean combatHealthLocked() {
        if(hopeFinalePending||phase()==Phase.HOPE_SUPPORT||(isHopeRewardStage()&&phase()==Phase.ROAR))return true;
        if(pendingPhaseTransition>0)return true;
        if(phase()==Phase.FINAL_IDLE&&!receivingFinalCoreDamage)return true;
        if(isWormholeChargeSkill())return !isHead()||isInvulnerable()||phase()!=Phase.WORMHOLE_CHARGE_DASH||!emerged();
        return !isHead() || isInvulnerable() || (phase() != Phase.FINAL_IDLE && phase() != Phase.RECOVER && phase() != Phase.CHASE && !isCoreSkill() && !isAssaultSkill() && !isWebSkill() && !isWhiteHoleSkill() && !isDiveSkill());
    }
    @Override public boolean handleCombatHealthLoss(float loss) {
        if(isHopeRewardStage()) {
            if(getHealth()-loss>getMaxHealth()*.1F)return false;
            healthProtection.beginRestore();
            try{setHealth(Math.min(getHealth(),getMaxHealth()*.1F));}finally{healthProtection.endRestore();}
            hopeFinalePending=true;return true;
        }
        if(isHead()&&combatPhase()==4&&receivingFinalCoreDamage&&finalCinematicStage()==0&&finalSkill!=null
                &&getHealth()-loss<=getMaxHealth()*.5F) {
            healthProtection.beginRestore();
            try{setHealth(Math.min(getHealth(),getMaxHealth()*.5F));}finally{healthProtection.endRestore();}
            finalSkill.breakCore();return true;
        }
        if(!isHead()||!canAdvanceCombatPhase()||pendingPhaseTransition>0)return false;
        float threshold=transitionHealth();
        if(getHealth()-loss>threshold)return false;
        healthProtection.beginRestore();
        try{setHealth(Math.min(getHealth(),threshold));}finally{healthProtection.endRestore();}
        pendingPhaseTransition=combatPhase()+1;
        beginPendingPhaseTransition();
        return true;
    }
    private float transitionHealth() {
        return getMaxHealth()*(combatPhase()==1?VoidWormTuning.COMBAT_PHASE_2_HEALTH_RATIO:combatPhase()==2?VoidWormTuning.COMBAT_PHASE_3_HEALTH_RATIO:VoidWormTuning.COMBAT_PHASE_4_HEALTH_RATIO);
    }
    private boolean canAdvanceCombatPhase() {
        return combatPhase()<(VoidWormConfig.includeCinematicStages()?4:3);
    }
    private void applyCinematicSetting() {
        if(VoidWormConfig.includeCinematicStages()||!isHead()||isDying()
                ||combatPhase()<4&&pendingPhaseTransition!=4&&finalCinematicStage()==0&&!isFinalSequence())return;
        boolean wasCinematic=finalCinematicStage()>0;
        clearHopeReward();
        entityData.set(COMBAT_PHASE,3);pendingPhaseTransition=0;nextSkillIndex=0;
        resetFinalCinematic(0);finalCoreDeathPosition=null;
        if(isFinalSequence()||wasCinematic&&!isDisengaged()&&!entryAnimation()) {
            setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);
        }
        if(wasCinematic&&level() instanceof ServerLevel server)for(var player:server.players())
            com.starfantasy.bosses.effect.OppressionMobEffect.clearAfterCinematic(player);
    }
    public int pendingCombatPhase(){return pendingPhaseTransition;}
    private VoidWormSkills.Step scheduledStep(){return isHopeRewardStage()?VoidWormSkills.hopeStep(nextSkillIndex):VoidWormSkills.step(combatPhase(),nextSkillIndex);}
    public VoidWormSkills.Skill nextScheduledSkill(){return scheduledStep().skill();}
    private boolean entryAnimation() {
        return phase()==Phase.ENTRY||phase()==Phase.ORBIT||phase()==Phase.RISE||phase()==Phase.BRAKE||phase()==Phase.ROAR;
    }
    private void beginPendingPhaseTransition() {
        discardHealedPendingTransition();
        if(pendingPhaseTransition==4&&!VoidWormConfig.includeCinematicStages()){pendingPhaseTransition=0;return;}
        if(pendingPhaseTransition==0||entryAnimation()||isDisengaged()||isDying())return;
        if(pendingPhaseTransition==2&&ownsWormhole(wormholeSkill)||pendingPhaseTransition==3&&ownsWormholeCharge(wormholeChargeSkill))return;
        if(pendingPhaseTransition==4&&isFinalSequence()&&finalSkill!=null)return;
        cancelCoreSkill();clearAssaultShots();StarFantasyVfx.clearWarningsForOwner(this);
        if(ritual==null||ritual.isRemoved()){setPhase(Phase.CHASE);return;}
        if(pendingPhaseTransition==4) {
            ServerPlayer target=findTarget((ServerLevel)level());
            if(target!=null)beginFinalSequence(target,true);
        }else if(pendingPhaseTransition==2)beginWormholeSkill();else beginWormholeChargeSkill();
    }
    public float reduceIncomingDamage(DamageSource source, float amount) {
        if (isCommandKill(source, amount)) return amount;
        amount *= (float)(1 - VoidWormConfig.fixedDamageReduction());
        if (source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(StarFantasyDamageTypeTags.MAGIC_DAMAGE))
            amount *= (float)(1 - VoidWormConfig.magicDamageReduction());
        return amount;
    }
    boolean applyQueuedHit(DamageSource source, float amount) {
        if (combatHealthLocked() || healthProtection.invulnerabilityTicks() > 0 || !allowsFieldDamage(source)) return false;
        if(isHopeRewardStage()&&source.getEntity() instanceof ServerPlayer player)hopeFinisher=player.getUUID();
        invulnerableTime = 0;
        try { return super.hurt(source, amount); }
        finally { invulnerableTime = 0; }
    }
    boolean hurtFromFinalCore(VoidWormFinalCoreEntity core,DamageSource source,float amount) {
        if(receivingFinalCoreDamage||finalCinematicStage()!=0||!isHead()||!isAlive()||phase()!=Phase.FINAL_IDLE||!core.owns(this)||!core.ready()
                ||!Float.isFinite(amount)||amount<=0)return false;
        receivingFinalCoreDamage=true;
        try {
            float before=getHealth();
            boolean accepted=applyQueuedHit(source,(float)Math.min(Float.MAX_VALUE,amount*VoidWormConfig.finalCoreDamageMultiplier()));
            if(accepted&&getHealth()<before)combat.hurtSound(core);
            return accepted;
        }
        finally {receivingFinalCoreDamage=false;}
    }
    public boolean isDying() { return phase() == Phase.DYING || isHopeDying(); }
    public boolean isHopeDying(){return phase()==Phase.HOPE_DEATH;}
    public int deathAge() { return isDying() ? (int)Math.max(0, level().getGameTime() - entityData.get(DEATH_START)) : 0; }
    public int explosionTick() { return isHead() ? headChargeStartTick()+headChargeTicks()
            : VoidWormDeathTimeline.bodyExplosion(bodyIndex(),isHopeDying()); }
    public int headChargeStartTick(){return isHopeDying()?VoidWormDeathTimeline.HOPE_CHARGE_START:VoidWormTuning.HEAD_EXPLOSION_TICKS;}
    public int headChargeTicks(){return isHopeDying()?VoidWormDeathTimeline.HOPE_CHARGE_TICKS:0;}
    public int deathEndTick(){return isHopeDying()?VoidWormDeathTimeline.HOPE_END:VoidWormTuning.DEATH_SEQUENCE_TICKS;}
    public Vec3 deathEffectCenter() {
        return position().add(new Vec3(0, 2.354, 4.524).xRot(-getXRot() * Mth.DEG_TO_RAD).yRot(-getYRot() * Mth.DEG_TO_RAD));
    }

    private void updateConfiguredAttributes() {
        healthProtection.beginRestore();
        try {
            double maximum = VoidWormConfig.bossHealth();
            boolean full = getHealth() >= getMaxHealth();
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(maximum);
            getAttribute(Attributes.ARMOR).setBaseValue(VoidWormConfig.armor());
            getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(VoidWormConfig.armor());
            if (!isDying() && (full || getHealth() > maximum)) setHealth((float)maximum);
        } finally { healthProtection.endRestore(); }
    }

    private void syncHealthFromHead(VoidWormEntity head) {
        entityData.set(COMBAT_PHASE, head.combatPhase());
        float health = head.getHealth();
        float maximum = head.getMaxHealth();
        boolean maximumChanged = getMaxHealth() != maximum;
        if (!maximumChanged && getHealth() == health) return;
        healthProtection.beginRestore();
        try {
            if (maximumChanged) getAttribute(Attributes.MAX_HEALTH).replaceFrom(head.getAttribute(Attributes.MAX_HEALTH));
            if (getHealth() != health) setHealth(health);
        } finally { healthProtection.endRestore(); }
    }

    public boolean isHead() { return getType() == StarFantasyBossEntityRegistry.VOID_WORM.get(); }
    public boolean isTail() { return getType() == StarFantasyBossEntityRegistry.VOID_WORM_TAIL.get(); }
    public boolean emerged() { return entityData.get(VISIBLE); }
    public int bodyIndex() { return entityData.get(BODY_INDEX); }
    public boolean isCoreSegment() { return !isHead() && !isTail() && VoidWormCoreLayout.replaces(bodyIndex()); }
    public boolean isCoreCenter() { return isCoreSegment() && bodyIndex() == VoidWormCoreLayout.CENTER; }
    public VoidWormEntity coreAnchor() {
        if (isCoreCenter()) return this;
        Entity anchor = level().getEntity(entityData.get(CORE_ANCHOR));
        return anchor instanceof VoidWormEntity worm && worm.isCoreCenter() && !worm.isRemoved() ? worm : null;
    }
    public float coreScale(float partialTick) {
        return level().isClientSide ? Mth.lerp(partialTick, coreScaleOld, coreScaleRender) : entityData.get(CORE_SCALE);
    }
    public float attachedCoreScale(float partialTick) {
        long returning=entityData.get(FINAL_CORE_RETURN_START);
        if(returning>=0)return level().getGameTime()-returning+partialTick>=VoidWormCoreRewind.RETURN_TICKS?1:0;
        long start=entityData.get(FINAL_CORE_START);
        return start<0?1:1-Mth.clamp((level().getGameTime()-start+partialTick)/10F,0,1);
    }
    public float coreEnergyScale(float partialTick) {
        float rewind=rewindAge(partialTick);
        if(rewind>=0)return VoidWormFinalSkill.energyScale(rewind);
        long start=entityData.get(WHITE_HOLE_CORE_START);
        return start<0?1:1-VoidWormWhiteHoleEntity.growth(Math.max(0,level().getGameTime()-start+partialTick));
    }
    void whiteHoleCoreClock(long start) {
        entityData.set(WHITE_HOLE_CORE_START,start);
        for(VoidWormEntity part:parts)if(part.isCoreCenter())part.entityData.set(WHITE_HOLE_CORE_START,start);
    }
    public Phase phase() { return Phase.values()[entityData.get(PHASE)]; }
    public int combatPhase() { return entityData.get(COMBAT_PHASE); }
    public boolean setCombatPhaseForTesting(int requested) {
        if(level().isClientSide||!isHead()||!isAlive()||isDying()||requested<1||requested>4)return false;
        if(requested==4&&!VoidWormConfig.includeCinematicStages())return false;
        clearHopeReward();
        healthProtection.beginRestore();
        try{setHealth(getMaxHealth()*(requested==1?1F:requested==2?.65F:requested==3?.4F:.01F));}
        finally{healthProtection.endRestore();}
        entityData.set(COMBAT_PHASE,Math.min(3,requested));pendingPhaseTransition=requested==4?4:0;nextSkillIndex=0;resumeWithoutRoam=false;
        entityData.set(FINAL_CINEMATIC_STAGE,0);finalCoreDeathPosition=null;
        if(isFinalSequence()||requested==4&&!entryAnimation()&&!isDisengaged()) {
            cancelCoreSkill();setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);
        }
        if(requested==4)beginPendingPhaseTransition();
        for(VoidWormEntity part:parts)part.syncHealthFromHead(this);
        combat.updateBar((ServerLevel)level());
        return true;
    }
    public boolean setFinalCinematicForTesting(int stage) {
        if(level().isClientSide||!isHead()||!isAlive()||isDying()||stage<1||stage>4)return false;
        if(!VoidWormConfig.includeCinematicStages())return false;
        clearHopeReward();
        var target=findTarget((ServerLevel)level());
        healthProtection.beginRestore();
        try{setHealth(getMaxHealth()*(stage==1?.5F:1F));}finally{healthProtection.endRestore();}
        entityData.set(COMBAT_PHASE,4);pendingPhaseTransition=0;nextSkillIndex=0;resumeWithoutRoam=false;
        if(phase()==Phase.FINAL_IDLE&&finalSkill!=null&&target!=null)finalSkill.setCinematicForTesting(stage,target);
        else {
            resetFinalCinematic(stage);
            if(!entryAnimation()&&!isDisengaged()) {
                setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);
                if(target!=null)beginFinalSequence(target,false);
            }
        }
        for(var part:parts)part.syncHealthFromHead(this);
        combat.updateBar((ServerLevel)level());return true;
    }
    void resetFinalCinematic(int stage) {
        entityData.set(FINAL_CINEMATIC_STAGE,stage);entityData.set(FINAL_CINEMATIC_START,-1L);
        entityData.set(FINAL_CLOSE_START,-1L);entityData.set(FINAL_CORE_RETURN_START,-1L);
        entityData.set(FINAL_CORE_START,stage==1?level().getGameTime()-10:-1L);
        for(var part:parts) {
            part.entityData.set(FINAL_CORE_RETURN_START,-1L);
            part.entityData.set(FINAL_CORE_START,entityData.get(FINAL_CORE_START));
        }
        clearRewindClock();
    }
    private int combatPhaseForHealth() {
        float maximum = Math.max(1F, getMaxHealth());
        if (getHealth() <= maximum * VoidWormTuning.COMBAT_PHASE_3_HEALTH_RATIO) return 3;
        if (getHealth() <= maximum * VoidWormTuning.COMBAT_PHASE_2_HEALTH_RATIO) return 2;
        return 1;
    }
    private void updateCombatPhase() {
        if (level().isClientSide || !isHead() || isDying() || getHealth() <= 0 || finalCinematicStage()==4) return;
        discardHealedPendingTransition();
        if (pendingPhaseTransition == 0 && finalCinematicStage() == 0 && !isFinalSequence()
                && combatPhase() >= 2 && combatPhase() <= 3) {
            int healedPhase = combatPhaseForHealth();
            if (healedPhase < combatPhase()) {
                entityData.set(COMBAT_PHASE, healedPhase);
                nextSkillIndex = 0;
                for (var part : parts) part.syncHealthFromHead(this);
            }
        }
        if(pendingPhaseTransition==0&&canAdvanceCombatPhase()&&getHealth()<=transitionHealth())pendingPhaseTransition=combatPhase()+1;
        beginPendingPhaseTransition();
    }
    private void discardHealedPendingTransition() {
        if (combatPhase()<1||combatPhase()>2||pendingPhaseTransition!=combatPhase()+1
                ||finalCinematicStage()!=0||isFinalSequence()||isWormholeSkill()||isWormholeChargeSkill()) return;
        if (getHealth()>transitionHealth()) {pendingPhaseTransition=0;nextSkillIndex=0;}
    }
    public int phaseAge() { return (int)Math.max(0, level().getGameTime() - entityData.get(PHASE_START)); }
    public double travelled() { return path.travelled(); }
    public int partCount() { return parts.size(); }
    public boolean isCoreSkill() { return phase().ordinal() >= Phase.CORE_SURFACE.ordinal() && phase().ordinal() <= Phase.CORE_RECOVER.ordinal(); }
    public boolean isAssaultSkill() { return phase().ordinal() >= Phase.ASSAULT_APPROACH.ordinal() && phase().ordinal() <= Phase.ASSAULT_CLOSE.ordinal(); }
    public int assaultPhase() { return entityData.get(ASSAULT_PHASE); }
    boolean ownsAssaultShot(int instance) {
        return instance==assaultInstance && isAlive() && !isRemoved() && !isDying() && !isDisengaged();
    }
    private void clearAssaultShots() {
        for(var shot:assaultShots)if(!shot.isRemoved())shot.discard();
        assaultShots.clear();
    }
    boolean ownsCoreStrikeShot(int instance) {
        return instance==coreStrikeInstance&&isAlive()&&!isRemoved()&&!isDying()&&!isDisengaged();
    }
    void emitCoreStrikeRing(VoidWormCoreStrikeEntity strike) {
        coreStrikeShots.removeIf(Entity::isRemoved);
        LivingEntity target=strike.lockedTarget();
        Vec3 aim=target==null?flightDirection():target.position().subtract(strike.position());
        if(aim.horizontalDistanceSqr()<1e-8)aim=flightDirection();
        double offset=Math.atan2(aim.z,aim.x);
        for(int i=0;i<8;i++) {
            double angle=offset+i*Math.PI/4;
            var shot=new VoidWormBarrageEntity((ServerLevel)level(),strike,this,coreStrikeInstance,new Vec3(Math.cos(angle),0,Math.sin(angle)));
            if(level().addFreshEntity(shot))coreStrikeShots.add(shot);
        }
    }
    private void clearCoreStrikeShots() {
        for(var shot:coreStrikeShots)shot.discard();coreStrikeShots.clear();coreStrikeInstance++;
    }
    private void emitAssaultRing() {
        assaultShots.removeIf(Entity::isRemoved);
        double offset=random.nextDouble()*Math.PI*2;
        for(int i=0;i<VoidWormAssault.BARRAGE_COUNT;i++) {
            Vec3 radial=VoidWormAssault.ringDirection(assaultDirection,offset,i);
            var shot=new VoidWormBarrageEntity((ServerLevel)level(),this,assaultInstance,position(),radial);
            if(level().addFreshEntity(shot))assaultShots.add(shot);
        }
    }
    public boolean isAssaultEntryPass() { return phase()==Phase.ASSAULT_APPROACH && assaultEntryRoute!=null; }
    public boolean isWebSkill() { return phase().ordinal()>=Phase.WEB_ENTRY.ordinal()&&phase().ordinal()<=Phase.WEB_RECOVER.ordinal(); }
    public boolean holdsWebArena() { return isHead()&&!isRemoved()&&phase().ordinal()>=Phase.WEB_ENTRY.ordinal()&&phase().ordinal()<=Phase.WEB_CLOSE.ordinal(); }
    public boolean ownsWeb(VoidWormWebEntity cast) {return isWebSkill()&&webSkill!=null&&webSkill.cast()==cast;}
    Vec3 flightDirection(){return direction;}
    void webMove(Vec3 heading,double speed){direction=heading;moveAlong(speed);}
    void followWebRoute(VoidWormFlightRoute route,double previous,double next){followFlightRoute(route,previous,next);}
    void webPhase(Phase phase){setPhase(phase);}
    private void beginWebSkill(ServerPlayer target){
        webSkill=new VoidWormWebSkill(this,target);setPhase(Phase.WEB_ENTRY);
        VoidWormSounds.play(this,StarFantasyBossSoundRegistry.VOID_WORM_WEB_START.get());
    }
    private void cancelWebSkill(){if(webSkill!=null)webSkill.cancel();webSkill=null;}
    public boolean isWhiteHoleSkill(){return phase().ordinal()>=Phase.WHITE_HOLE_ENTRY.ordinal()&&phase().ordinal()<=Phase.WHITE_HOLE_EXIT.ordinal();}
    public boolean isDiveSkill(){return phase()==Phase.DIVE_ARC||phase()==Phase.DIVE_EXIT;}
    public boolean isWormholeSkill(){return phase()==Phase.WORMHOLE_ENTER||phase()==Phase.WORMHOLE_ATTACK||phase()==Phase.WORMHOLE_ROAR;}
    public boolean isWormholeChargeSkill(){return phase().ordinal()>=Phase.WORMHOLE_CHARGE_ENTER.ordinal()&&phase().ordinal()<=Phase.WORMHOLE_CHARGE_ROAR.ordinal();}
    public boolean isFinalSequence(){return phase().ordinal()>=Phase.REWIND_ENTRY.ordinal()&&phase().ordinal()<=Phase.FINAL_IDLE.ordinal();}
    public VoidWormFinalSkill finalSkill(){return finalSkill;}
    public int finalCinematicStage(){return entityData.get(FINAL_CINEMATIC_STAGE);}
    public float finalCinematicAge(float partial){long start=entityData.get(FINAL_CINEMATIC_START);return start<0?-1:Math.max(0,level().getGameTime()-start+partial);}
    public Vec3 finalCoreDeathPosition(){return finalCoreDeathPosition;}
    void beginFinalCinematic(Vec3 deathPosition) {
        finalCoreDeathPosition=deathPosition;entityData.set(FINAL_CINEMATIC_STAGE,1);
        entityData.set(FINAL_CINEMATIC_START,level().getGameTime());
    }
    void finishFinalCinematic(){entityData.set(FINAL_CINEMATIC_STAGE,2);entityData.set(FINAL_CINEMATIC_START,-1L);}
    void startFinalExecution(){entityData.set(FINAL_CINEMATIC_START,level().getGameTime());entityData.set(FINAL_CLOSE_START,-1L);}
    void finishExecutionToStageThree(){clearRewindClock();entityData.set(FINAL_CINEMATIC_STAGE,3);}
    public boolean isHopeRewardStage(){return finalCinematicStage()==4&&combatPhase()==3&&!isDying()&&!isDisengaged();}
    void beginHopeReward(UUID session,long start,Set<UUID> recipients) {
        hopeFinalePending=false;hopeFinisher=null;
        entityData.set(FINAL_CINEMATIC_STAGE,4);entityData.set(COMBAT_PHASE,3);
        pendingPhaseTransition=0;nextSkillIndex=0;resumeWithoutRoam=false;
        hopeReward=new VoidWormHopeReward(this,session,start,recipients);
        setPhase(Phase.ROAR);setDeltaMovement(Vec3.ZERO);
        entityData.set(FINAL_CINEMATIC_START,level().getGameTime());
        hopeReward.tick(true);
    }
    private void clearHopeReward(){clearSupport();hopeFinalePending=false;hopeFinisher=null;if(hopeReward!=null){hopeReward.close();hopeReward=null;}}
    private void clearSupport(){if(support!=null){support.close();support=null;}}
    VoidWormHopeReward takeHopeReward(){var reward=hopeReward;hopeReward=null;return reward;}
    public boolean isDeniaSupportEnabled(){
        if(deniaSupportOverride!=null)return deniaSupportOverride;
        if(level() instanceof ServerLevel server){
            for(var entity:server.getAllEntities())if(entity instanceof YayaEntity yaya&&yaya.isAlive())return true;
        }
        return false;
    }
    public void setDeniaSupportEnabled(boolean enabled){if(!level().isClientSide&&isHead())deniaSupportOverride=enabled;}
    public boolean deniaSupportActive(){return entityData.get(DENIA_SUPPORT_ACTIVE);}
    public boolean startHopeFinaleForTesting(ServerPlayer player,Boolean denia) {
        if(level().isClientSide||!isHead()||!isAlive()||!VoidWormConfig.includeCinematicStages()
                ||!isHopeRewardStage()||hopeFinalePending||support!=null||isFinalSequence())return false;
        var server=(ServerLevel)level();
        var target=canAcquireTarget(player,server)?player:findTarget(server);
        if(target==null)return false;
        if(denia!=null)setDeniaSupportEnabled(denia);
        healthProtection.beginRestore();
        try{setHealth(Math.min(getHealth(),getMaxHealth()*.1F));}finally{healthProtection.endRestore();}
        hopeFinalePending=true;hopeFinisher=target.getUUID();targetUuid=target.getUUID();
        beginFinalSequence(target,true);
        for(var part:parts)part.syncHealthFromHead(this);
        combat.updateBar(server);return true;
    }
    void beginHopeFinaleSupport(Vec3 center,Vec3 normal,VoidWormFlightRoute orbit,double travelled) {
        entityData.set(DENIA_SUPPORT_ACTIVE,isDeniaSupportEnabled());
        deniaSupportOverride=null;
        setPhase(Phase.HOPE_SUPPORT);
        support=new VoidWormSupport(this,center,normal,orbit,travelled);
    }
    void finishHopeFinale() {
        var server=(ServerLevel)level();
        ServerPlayer player=hopeFinisher==null?null:server.getServer().getPlayerList().getPlayer(hopeFinisher);
        if(player==null)player=findTarget(server);
        if(player!=null) {
            setLastHurtByPlayer(player);
            lastHurtByPlayerTime=VoidWormDeathTimeline.HOPE_END+20;
        }
        float before=getHealth();
        setDeltaMovement(Vec3.ZERO);
        healthProtection.beginRestore();
        try{setHealth(0);}finally{healthProtection.endRestore();}
        die(player==null?damageSources().generic():damageSources().playerAttack(player));
        if(!isDying()&&getHealth()<=0) {
            healthProtection.beginRestore();
            try{setHealth(before);}finally{healthProtection.endRestore();}
        }
    }
    void startFinalCoreReturn() {
        long now=level().getGameTime();entityData.set(FINAL_CORE_RETURN_START,now);
        for(var part:parts)part.entityData.set(FINAL_CORE_RETURN_START,now);
    }
    void finalAttack(VoidWormFinalAttackEntity cast){entityData.set(FINAL_ATTACK,cast==null?-1:cast.getId());entityData.set(FINAL_ATTACK_ANIMATION,cast==null?0:cast.animation());}
    void startFinalClose(){entityData.set(FINAL_CLOSE_START,level().getGameTime());}
    void continueFinalClose(int elapsed){entityData.set(FINAL_CLOSE_START,level().getGameTime()-Math.max(0,elapsed));}
    public int finalAttackAnimation(){
        long close=entityData.get(FINAL_CLOSE_START);
        if(close>=0&&level().getGameTime()-close<VoidWormFinalAttackEntity.CLOSE_TICKS)return 3;
        if(finalCinematicStage()>0) {
            float age=finalCinematicAge(0);
            if(finalCinematicStage()==2)return VoidWormFinalExecution.animation(age);
            return finalCinematicStage()==1&&age>=VoidWormCoreRewind.WAIT_TICKS
                    ?age<VoidWormCoreRewind.REWIND_START?1:age<VoidWormCoreRewind.REWIND_END?5:0:0;
        }
        if(level().isClientSide){var cast=finalAttack();if(cast!=null)return cast.animation();}
        return entityData.get(FINAL_ATTACK_ANIMATION);
    }
    public VoidWormFinalAttackEntity finalAttack(){return level().getEntity(entityData.get(FINAL_ATTACK)) instanceof VoidWormFinalAttackEntity cast?cast:null;}
    public float finalIdleAge(float partial){long start=entityData.get(FINAL_IDLE_START);return start<0?-1:Math.max(0,level().getGameTime()-start+partial);}
    VoidWormPath.Sample finalHistorySample(double distance){return path.behind(distance);}
    void installFinalHistory(VoidWormFlightRoute route) {
        path.reset(route.at(0),route.forward(0));
        for(double d=.25;d<route.length();d+=.25)path.append(route.at(d),route.forward(d));
        path.append(route.at(route.length()),direction);
    }
    private void beginFinalSequence(ServerPlayer target,boolean rewind) {
        if(!VoidWormConfig.includeCinematicStages()){applyCinematicSetting();return;}
        cancelCoreSkill();clearAssaultShots();StarFantasyVfx.clearWarningsForOwner(this);
        if(finalSkill!=null)finalSkill.cancel();
        finalSkill=new VoidWormFinalSkill(this,target,rewind);
    }
    public float rewindAge(float partial) {
        long start=entityData.get(REWIND_START);
        if(start<0)return -1;
        if(finalCinematicStage()==2&&coreRewindClock())
            return VoidWormFinalExecution.rewindClockAge(finalCinematicAge(partial));
        return Math.max(0,level().getGameTime()-start+partial);
    }
    public Vec3 rewindCenter(){return new Vec3(entityData.get(CLOCK_X),entityData.get(CLOCK_Y),entityData.get(CLOCK_Z));}
    public float rewindYaw(){return entityData.get(CLOCK_YAW);}
    public boolean coreRewindClock(){return entityData.get(CORE_REWIND_CLOCK);}
    void startCoreRewindClock(Vec3 center,Vec3 normal) {
        startRewindClock(center,normal);entityData.set(CORE_REWIND_CLOCK,true);
        entityData.set(REWIND_START,level().getGameTime()-VoidWormFinalSkill.REWIND_START);
    }
    void startExecutionRewindClock(Vec3 center,Vec3 normal) {
        startCoreRewindClock(center,normal);
        for(var part:parts)if(part.isCoreCenter())part.entityData.set(REWIND_START,-1L);
    }
    void startRewindClock(Vec3 center,Vec3 normal) {
        entityData.set(CORE_REWIND_CLOCK,false);
        entityData.set(CLOCK_X,(float)center.x);entityData.set(CLOCK_Y,(float)center.y);entityData.set(CLOCK_Z,(float)center.z);
        entityData.set(CLOCK_YAW,(float)Math.atan2(normal.x,normal.z));
        entityData.set(REWIND_START,level().getGameTime());
        for(var part:parts)if(part.isCoreCenter())part.entityData.set(REWIND_START,level().getGameTime());
    }
    void clearRewindClock() {
        entityData.set(CORE_REWIND_CLOCK,false);
        entityData.set(REWIND_START,-1L);
        for(var part:parts)if(part.isCoreCenter())part.entityData.set(REWIND_START,-1L);
    }
    void restoreRewindHealth(int remainingTicks) {
        healthProtection.beginRestore();
        try{setHealth(remainingTicks<=1?getMaxHealth():getHealth()+(getMaxHealth()-getHealth())/remainingTicks);}
        finally{healthProtection.endRestore();}
    }
    void completeRewind() {
        restoreRewindHealth(1);entityData.set(COMBAT_PHASE,4);pendingPhaseTransition=0;resumeWithoutRoam=false;
        clearRewindClock();
    }
    public VoidWormWormholeChargeSkill wormholeChargeSkill(){return wormholeChargeSkill;}
    public boolean ownsWormholeCharge(VoidWormWormholeChargeSkill skill){return skill!=null&&wormholeChargeSkill==skill&&isWormholeChargeSkill()&&isAlive()&&!isRemoved();}
    private void beginWormholeChargeSkill() {
        cancelCoreSkill();
        if(ritual==null||ritual.isRemoved())return;
        setPhase(Phase.WORMHOLE_CHARGE_ENTER);
        wormholeChargeSkill=new VoidWormWormholeChargeSkill(this,ritual);
        wormholeChargeSkill.tickEntry();
    }
    private void cancelWormholeChargeSkill(boolean exiting) {
        if(wormholeChargeSkill!=null)wormholeChargeSkill.cancel(exiting);
        wormholeChargeSkill=null;
    }
    void chargeCollapse(Vec3 center) {collapseAt(center);}
    void chargeStart(Vec3 center,Vec3 heading) {
        collapseAt(center);direction=heading;path.reset(center,heading);face(heading);
        entityData.set(VISIBLE,true);setDeltaMovement(Vec3.ZERO);
    }
    void chargeAdvance(Vec3 virtualPosition,Vec3 visiblePosition,Vec3 heading,boolean visible) {
        direction=heading;path.append(virtualPosition,heading);face(heading);
        entityData.set(VISIBLE,visible);setDeltaMovement(visiblePosition.subtract(position()));
    }
    public VoidWormWormholeSkill wormholeSkill(){return wormholeSkill;}
    public boolean ownsWormhole(VoidWormWormholeSkill skill){return skill!=null&&wormholeSkill==skill&&isWormholeSkill()&&isAlive()&&!isRemoved();}
    private void beginWormholeSkill() {
        cancelCoreSkill();
        if(ritual==null||ritual.isRemoved())return;
        setPhase(Phase.WORMHOLE_ENTER);
        wormholeSkill=new VoidWormWormholeSkill(this,ritual);
        wormholeSkill.tickEntry();
    }
    private void cancelWormholeSkill(boolean exiting) {
        if(wormholeSkill!=null)wormholeSkill.cancel(exiting);
        wormholeSkill=null;
    }
    void followWormholeRoute(VoidWormReturnRoute route,double previous,double next) {
        for(double d=previous+.4;d<next;d+=.4)
            path.append(route.at(d),route.at(Math.min(route.length(),d+.1)).subtract(route.at(Math.max(0,d-.1))).normalize());
        Vec3 end=route.at(next);
        direction=end.subtract(route.at(Math.max(0,next-.1))).normalize();
        path.append(end,direction);face(direction);setDeltaMovement(end.subtract(position()));
    }
    void advanceHiddenWormholeBody(Vec3 virtualPosition) {
        path.append(virtualPosition,new Vec3(0,1,0));
        entityData.set(VISIBLE,false);setDeltaMovement(Vec3.ZERO);
    }
    void hideInWormhole(Vec3 center) {collapseAt(center);setPhase(Phase.WORMHOLE_ATTACK);}
    void finishWormholeTransition(Vec3 center,LivingEntity target,int completedPhase) {
        if(pendingPhaseTransition>0) {
            if(pendingPhaseTransition!=completedPhase)return;
            entityData.set(COMBAT_PHASE,completedPhase);pendingPhaseTransition=0;
            nextSkillIndex=1;resumeWithoutRoam=false;
            for(var part:parts)part.syncHealthFromHead(this);
        }
        emergeWithAssault(center,target);
    }
    void emergeWithAssault(Vec3 center,LivingEntity target) {
        direction=target.getEyePosition().subtract(center).normalize();
        if(direction.lengthSqr()<1e-8)direction=new Vec3(0,-1,0);
        setPos(center);path.reset(center,direction);face(direction);entityData.set(VISIBLE,true);
        assaultDirection=direction;assaultAim=target.getEyePosition();assaultCharges=0;
        assaultEnteredRange=center.distanceToSqr(target.getEyePosition())<=VoidWormAssault.RANGE*VoidWormAssault.RANGE;
        setPhase(Phase.ASSAULT_DASH);
        entityData.set(WORMHOLE_EXIT,true);
        moveAlong(VoidWormAssault.dashSpeed(assaultPhase())*2);
    }
    void receiveWormholeReflection(VoidWormWormholeSkill skill,ServerPlayer player) {
        if(!ownsWormhole(skill))return;
        healthProtection.beginRestore();
        try{setHealth(Math.max(Math.min(getHealth(),getMaxHealth()*.75F),getHealth()-getMaxHealth()*.001F));}
        finally{healthProtection.endRestore();}
        if(player!=null){setLastHurtByPlayer(player);setLastHurtByMob(player);}
        if(getHealth()<=0)die(player==null?damageSources().generic():damageSources().playerAttack(player));
        else {updateCombatPhase();combat.updateBar((ServerLevel)level());}
    }
    public boolean ownsDive(VoidWormDiveSkill skill){return skill!=null&&diveSkill==skill&&isDiveSkill()&&isAlive()&&!isRemoved();}
    private void beginDiveSkill(ServerPlayer target){
        setPhase(Phase.DIVE_ARC);
        diveSkill=new VoidWormDiveSkill(this,target);
        VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_DASH_START.get(),10F);
    }
    private void cancelDiveSkill(){if(diveSkill!=null)diveSkill.cancel();diveSkill=null;}
    public VoidWormWhiteHoleEntity whiteHole(){return whiteHoleSkill==null?null:whiteHoleSkill.cast();}
    public Vec3 whiteHoleAnchor(){return whiteHoleSkill==null?null:whiteHoleSkill.anchor();}
    public boolean ownsWhiteHole(VoidWormWhiteHoleEntity cast){return isWhiteHoleSkill()&&whiteHole()==cast;}
    private void beginWhiteHoleSkill(ServerPlayer target){
        whiteHoleCoreClock(-1L);
        whiteHoleSkill=new VoidWormWhiteHoleSkill(this,target);setPhase(Phase.WHITE_HOLE_ENTRY);
        VoidWormSounds.playAt(this,StarFantasyBossSoundRegistry.VOID_WORM_LANSER_START.get(),VoidWormWhiteHoleSkill.SOUND_VOLUME);
        chunks.whiteHole((ServerLevel)level(),getUUID(),new ChunkPos(net.minecraft.core.BlockPos.containing(whiteHoleSkill.anchor())));
    }
    private void cancelWhiteHoleSkill(){
        if(whiteHoleSkill!=null)whiteHoleSkill.cancel();whiteHoleSkill=null;
        whiteHoleCoreClock(-1L);
        if(level() instanceof ServerLevel server)chunks.clearWhiteHole(server,getUUID());
    }
    public float coreAttackAge(float partial) {
        long start = entityData.get(CORE_ATTACK_START);
        return start < 0 ? -1 : level().getGameTime() - start + partial;
    }
    public Vec3 summonGround() { return summonGround; }
    public float coreArmorExtra(float partial) { return entityData.get(CORE_ARMOR_BONUS) + Mth.clamp(coreAttackAge(partial), 0, VoidWormCoreLaser.END_TICKS); }
    public VoidWormEntity coreNode() { return parts.size() < VoidWormCoreLayout.CENTER ? null : parts.get(VoidWormCoreLayout.CENTER - 1); }
    public boolean ownsCoreLaser(VoidWormCoreLaserEntity laser) { return coreLaser == laser && isCoreSkill() && !isRemoved() && !isDying(); }
    public boolean allowsFieldDamage(DamageSource source) { return coreLaser == null || coreLaser.isRemoved() || coreLaser.forceField().allows(source); }
    public boolean isDisengaged() { return phase() == Phase.RETREAT || phase() == Phase.DORMANT; }
    public boolean isCombatMusicActive() {
        return isHead() && entityData.get(COMBAT_MUSIC_ACTIVE) && !isDisengaged() && !isDying();
    }
    public int disengagedTicks() { return noPlayerTicks; }
    public UUID targetId() { return targetUuid; }
    @Override public void onAddedToWorld() { super.onAddedToWorld(); if (isHead()) VoidWormSummoning.reserve(this); }
    public boolean tailClearedPortal(Vec3 center, double radius) {
        if (parts.size() != VoidWormTuning.BODY_COUNT + 1) return false;
        VoidWormEntity tail = parts.get(parts.size() - 1);
        double clearance = radius + VoidWormTuning.TAIL_CLEARANCE;
        return tail.emerged() && travelled() > VoidWormTuning.TAIL_DISTANCE + clearance
                && tail.position().distanceToSqr(center) > clearance * clearance;
    }

    public void initialize(VoidWormRitualEntity ritual, UUID target, Vec3 forward) {
        this.ritual = ritual;
        if (!level().isClientSide && summonGround == null) summonGround = ritual.summonGround();
        targetUuid = target;
        entityData.set(VISIBLE, false);
        direction = forward.normalize();
        face(direction);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, Phase.ENTRY.ordinal());
        entityData.define(VISIBLE, true);
        entityData.define(COMBAT_MUSIC_ACTIVE, false);
        entityData.define(PHASE_START, 0L);
        entityData.define(BODY_INDEX, 0);
        entityData.define(CORE_SCALE, 0F);
        entityData.define(CORE_ANCHOR, -1);
        entityData.define(DEATH_START, -1L);
        entityData.define(CORE_ATTACK_START, -1L);
        entityData.define(WHITE_HOLE_CORE_START, -1L);
        entityData.define(CORE_ARMOR_BONUS, 0F);
        entityData.define(COMBAT_PHASE, 1);
        entityData.define(ASSAULT_PHASE, 1);
        entityData.define(WORMHOLE_EXIT, false);
        entityData.define(CHARGE_MOTION, false);
        entityData.define(REWIND_START,-1L);
        entityData.define(FINAL_IDLE_START,-1L);
        entityData.define(FINAL_CINEMATIC_STAGE,0);
        entityData.define(FINAL_CINEMATIC_START,-1L);
        entityData.define(FINAL_CORE_RETURN_START,-1L);
        entityData.define(CORE_REWIND_CLOCK,false);
        entityData.define(DENIA_SUPPORT_ACTIVE,false);
        entityData.define(FINAL_CORE_START,-1L);
        entityData.define(FINAL_CLOSE_START,-1L);
        entityData.define(FINAL_ATTACK,-1);
        entityData.define(FINAL_ATTACK_ANIMATION,0);
        entityData.define(CLOCK_X,0F);entityData.define(CLOCK_Y,0F);entityData.define(CLOCK_Z,0F);entityData.define(CLOCK_YAW,0F);
    }

    @Override public void tick() {
        if (!level().isClientSide && isHead()) {
            applyCinematicSetting();
            healthProtection.tick();
            combat.flush();
            if (getHealth() <= 0 && !isDying()) die(damageSources().generic());
        }
        super.tick();
        noPhysics = true;
        setNoGravity(true);
        if (level().isClientSide) {
            coreScaleOld = coreScaleRender;
            coreScaleRender = Mth.lerp(1.0F / 3, coreScaleRender, entityData.get(CORE_SCALE));
            if (!renderRotationInitialized) resetRenderRotation();
            renderYawOld = renderYaw; renderPitchOld = renderPitch;
            if (lerpSteps > 0) {
                setPos(position().lerp(lerpPosition, 1.0 / lerpSteps));
                renderYaw += Mth.wrapDegrees(lerpYaw - renderYaw) / lerpSteps;
                renderPitch = Mth.lerp(1.0F / lerpSteps, renderPitch, lerpPitch);
                --lerpSteps;
            }
            setBoundingBox(VoidWormHitboxes.box(this));
            return;
        }
        if (!isHead()) {
            if (owner == null || owner.isRemoved()) discard();
            return;
        }
        ServerLevel server = (ServerLevel)level();
        if (!OutWorlds.isOutWorld(server)) { discard(); return; }
        boolean restored = restorePending || ritual == null || ritual.isRemoved();
        if (restored && !restoreDormantEncounter(server)) { discard(); return; }
        if (!initialized) {
            path.reset(position(), direction);
            if (phase() != Phase.DORMANT && !isDying()) setPhase(Phase.ENTRY);
            for (int i = 0; i <= VoidWormTuning.BODY_COUNT; i++) {
                var type = i == VoidWormTuning.BODY_COUNT ? StarFantasyBossEntityRegistry.VOID_WORM_TAIL : StarFantasyBossEntityRegistry.VOID_WORM_BODY;
                VoidWormEntity part = type.get().create(server);
                if (part == null) { discard(); return; }
                part.owner = this;
                part.syncHealthFromHead(this);
                part.entityData.set(BODY_INDEX, i + 1);
                part.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
                part.entityData.set(VISIBLE, false);
                if (!server.addFreshEntity(part)) { discard(); return; }
                parts.add(part);
            }
            int coreId = parts.get(VoidWormCoreLayout.CENTER - 1).getId();
            for (VoidWormEntity part : parts) if (part.isCoreSegment()) part.entityData.set(CORE_ANCHOR, coreId);
            initialized = true;
            if (isDying()) restoreDeathParts();
        }
        if (tickCount % 20 == 0) updateConfiguredAttributes();
        updateCombatPhase();
        combat.updateBar(server);
        if (isHopeDying()) {setDeltaMovement(Vec3.ZERO);tickDeathRemains(server);return;}
        if (isDying()) { tickWormDeath(server); return; }
        if (restored) {
            holdDormantChunk();
            return;
        }
        ServerPlayer target = phase() == Phase.RETREAT ? null : findTarget(server);
        if(target==null&&phase()==Phase.FINAL_IDLE&&finalCinematicStage()>=2&&!server.players().isEmpty())
            target=server.players().get(0);
        if (!isDisengaged() && target == null) {
            if (phase() == Phase.ENTRY && path.travelled() == 0 && ritual.portal() != null && !ritual.portal().isRemoved())
                enterDormancy(ritual.portal().position());
            else if (!beginRetreat(server)) { discard(); return; }
        }
        if (phase() == Phase.DORMANT && target != null && !emergeAgain(target)) { discard(); return; }
        if (phase() == Phase.ENTRY && target != null) entityData.set(VISIBLE, true);
        entityData.set(COMBAT_MUSIC_ACTIVE, target != null && !isDisengaged());
        if (isDisengaged()) {
            ++noPlayerTicks;
            if (phase() == Phase.DORMANT && noPlayerTicks >= VoidWormTuning.DISENGAGE_TIMEOUT) {
                VoidWormDepartureNotice.notify(server.getServer(), lastTargetUuid);
                discard(); return;
            }
        } else {
            noPlayerTicks = 0;
            lastTargetUuid = target.getUUID();
        }
        Vec3 previous = position();
        AABB previousBox = getBoundingBox();
        if (phase() == Phase.RETREAT) tickRetreat();
        else if (phase() == Phase.DORMANT) setDeltaMovement(Vec3.ZERO);
        else tickMotion(target);
        setPos(position().add(getDeltaMovement()));
        if (support==null&&!isWormholeChargeSkill()&&position().distanceToSqr(previous) > 64 * 64) path.reset(position(), direction);
        if(!isWormholeChargeSkill()&&(wormholeSkill==null||!wormholeSkill.hiddenPath())&&(finalSkill==null||!finalSkill.holdsPose()))path.append(position(), direction);
        if (phase() == Phase.RETREAT && Double.isNaN(returnEntryTravel) && returnDistance >= returnRoute.length()) {
            returnEntryTravel = path.travelled();
            entityData.set(VISIBLE, false);
        }
        for (int i = 0; i < parts.size(); i++) {
            VoidWormEntity part = parts.get(i);
            if (part.isRemoved()) { discard(); return; }
            part.syncHealthFromHead(this);
            double distance = i == VoidWormTuning.BODY_COUNT ? VoidWormTuning.TAIL_DISTANCE
                    : VoidWormTuning.FIRST_BODY + i * VoidWormTuning.SPACING;
            var sample = support!=null?support.pose(distance):finalSkill!=null&&finalSkill.holdsPose()?finalSkill.poseSample(distance):path.behind(distance);
            part.setPos(sample.position());
            part.face(sample.forward());
            boolean visible = phase() == Phase.RETREAT
                    ? part.emerged() && (Double.isNaN(returnEntryTravel) || path.travelled() - distance < returnEntryTravel)
                    : phase() != Phase.DORMANT && path.travelled() >= distance;
            if(isWormholeSkill()&&wormholeSkill!=null)visible=wormholeSkill.partVisible(distance);
            if(isWormholeChargeSkill()&&wormholeChargeSkill!=null)visible=wormholeChargeSkill.partVisible(distance);
            if(support!=null&&support.bound())visible=true;
            part.entityData.set(VISIBLE, visible);
            if (part.isCoreCenter()) {
                float scale = switch (phase()) {
                    case DORMANT -> 0;
                    case RETREAT -> Double.isNaN(returnEntryTravel) ? retreatCoreScale
                            : VoidWormCoreLayout.retreatScale(path.travelled() - returnEntryTravel, retreatCoreScale);
                    default -> VoidWormCoreLayout.emergenceScale(path.travelled());
                };
                part.entityData.set(CORE_SCALE, scale);
                if(isWormholeSkill()&&wormholeSkill!=null)part.entityData.set(CORE_SCALE,wormholeSkill.coreScale(scale));
                if(isWormholeChargeSkill()&&wormholeChargeSkill!=null)part.entityData.set(CORE_SCALE,wormholeChargeSkill.coreScale());
            }
            part.setDeltaMovement(Vec3.ZERO);
            part.setBoundingBox(VoidWormHitboxes.box(part));
        }
        setBoundingBox(VoidWormHitboxes.box(this));
        if(wormholeChargeSkill!=null)wormholeChargeSkill.contacts(parts);
        combat.contact(server, previousBox, parts);
        if (phase() == Phase.RETREAT && !Double.isNaN(returnEntryTravel)
                && path.travelled() - returnEntryTravel >= VoidWormTuning.TAIL_DISTANCE + VoidWormTuning.TAIL_CLEARANCE) {
            setPhase(Phase.DORMANT);
            collapseAtPortal();
        }
        if (tickCount % (isWormholeChargeSkill()||entityData.get(WORMHOLE_EXIT)?1:phase()==Phase.ASSAULT_DASH?2:isWebSkill()||isWhiteHoleSkill()||isFinalSequence()?3:5) == 0) {
            if (phase() == Phase.DORMANT) { holdDormantChunk(); return; }
            Set<ChunkPos> positions = isWormholeChargeSkill()||!coreStrikeShots.isEmpty()?new LinkedHashSet<>():new HashSet<>();
            positions.add(chunkPosition());
            for (VoidWormEntity part : parts) positions.add(part.chunkPosition());
            if(wormholeSkill!=null)wormholeSkill.addChunks(positions);
            if(wormholeChargeSkill!=null)wormholeChargeSkill.addChunks(positions);
            if(finalSkill!=null) {
                positions.add(new ChunkPos(net.minecraft.core.BlockPos.containing(finalSkill.anchor())));
                if(finalSkill.coreEntity()!=null&&!finalSkill.coreEntity().isRemoved())positions.add(finalSkill.coreEntity().chunkPosition());
            }
            if(whiteHoleSkill!=null)chunks.whiteHole(server,getUUID(),new ChunkPos(net.minecraft.core.BlockPos.containing(whiteHoleSkill.anchor())));
            if(webSkill!=null){positions.add(new ChunkPos(net.minecraft.core.BlockPos.containing(webSkill.anchor())));
                if(webSkill.cast()!=null)positions.add(new ChunkPos(net.minecraft.core.BlockPos.containing(webSkill.cast().trackingPoint())));}
            if (coreLaser != null && !coreLaser.isRemoved()) for (int i = 0; i < 4; i++) {
                positions.add(new ChunkPos(net.minecraft.core.BlockPos.containing(coreLaser.satellite(i, coreLaser.age(0)))));
                positions.add(new ChunkPos(net.minecraft.core.BlockPos.containing(coreLaser.impact(i, coreLaser.age(0)))));
            }
            coreStrikeShots.removeIf(Entity::isRemoved);
            for(var shot:coreStrikeShots) {
                positions.add(shot.chunkPosition());
                positions.add(new ChunkPos(net.minecraft.core.BlockPos.containing(shot.position().add(shot.getDeltaMovement().scale(5)))));
            }
            chunks.update(server, getUUID(), positions,chunkPosition());
        }
    }

    public static boolean validTarget(ServerPlayer player, ServerLevel level) {
        return player != null && player.level() == level && player.isAlive() && !player.isSpectator() && !player.isCreative();
    }
    private ServerPlayer findTarget(ServerLevel server) {
        ServerPlayer selected = targetUuid == null ? null : server.getServer().getPlayerList().getPlayer(targetUuid);
        if (canAcquireTarget(selected, server)) return selected;
        selected = server.players().stream().filter(p -> canAcquireTarget(p, server))
                .min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        targetUuid = selected == null ? null : selected.getUUID();
        return selected;
    }
    private boolean canAcquireTarget(ServerPlayer player, ServerLevel server) {
        return validTarget(player,server) && (phase() == Phase.DORMANT
                || distanceToSqr(player) <= VoidWormTuning.COMBAT_TARGET_RANGE * VoidWormTuning.COMBAT_TARGET_RANGE);
    }

    private boolean beginRetreat(ServerLevel server) {
        cancelCoreSkill();
        if (ritual == null || ritual.isRemoved()) return false;
        Vec3 portalPosition = VoidWormPlacement.aboveGround(server, VoidWormReturnRoute.horizontalPortalPosition(position(), direction));
        returnRoute = new VoidWormReturnRoute(position(), direction, portalPosition);
        if (!ritual.openReturnPortal(returnRoute.portal())) return false;
        targetUuid = null; committed = null; commitTicks = 0;
        returnDistance = 0; returnEntryTravel = Double.NaN;
        retreatCoreScale = parts.size() >= VoidWormCoreLayout.CENTER
                ? parts.get(VoidWormCoreLayout.CENTER - 1).coreScale(1) : 0;
        setPhase(Phase.RETREAT);
        for (ServerPlayer player : server.players()) StarFantasyScreenEffects.clear(player, getUUID());
        return true;
    }
    private boolean restoreDormantEncounter(ServerLevel server) {
        for (VoidWormEntity part : parts) if (!part.isRemoved()) part.discard();
        parts.clear();
        initialized = false;
        Vec3 portalPosition = savedPortal != null ? savedPortal : VoidWormPlacement.aboveGround(server, position());
        savedPortal = null;
        restorePending = false;
        ritual = StarFantasyBossEntityRegistry.VOID_WORM_RITUAL.get().create(server);
        if (ritual == null || !ritual.restore(this, portalPosition) || !server.addFreshEntity(ritual)) return false;
        if (!isDying()) enterDormancy(portalPosition);
        return true;
    }
    private void enterDormancy(Vec3 portalPosition) {
        cancelCoreSkill();
        targetUuid = null;
        committed = null;
        commitTicks = 0;
        noPlayerTicks = 0;
        returnEntryTravel = Double.NaN;
        direction = new Vec3(0, 1, 0);
        setPhase(Phase.DORMANT);
        collapseAt(portalPosition);
        holdDormantChunk();
    }
    private void holdDormantChunk() {
        chunks.dormant((ServerLevel)level(),getUUID(),chunkPosition());
        if (ritual != null && !ritual.isRemoved()) ritual.holdDormantPortal();
    }
    private void tickRetreat() {
        if (Double.isNaN(returnEntryTravel)) {
            returnDistance = Math.min(returnRoute.length(), returnDistance + VoidWormTuning.SPEED);
            Vec3 delta = returnRoute.at(returnDistance).subtract(position());
            if (delta.lengthSqr() > 1e-10) direction = delta.normalize();
            moveAlong(delta.length());
        } else {
            direction = new Vec3(0, 1, 0);
            moveAlong(VoidWormTuning.SPEED);
        }
        ++phaseTicks;
    }
    private void collapseAtPortal() {
        collapseAt(returnRoute.portal());
        holdDormantChunk();
    }
    private void collapseAt(Vec3 position) {
        setPos(position);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(VISIBLE, false);
        path.reset(position(), direction);
        for (VoidWormEntity part : parts) {
            part.setPos(position()); part.entityData.set(VISIBLE, false); part.entityData.set(CORE_SCALE, 0F);
        }
    }
    private boolean emergeAgain(ServerPlayer target) {
        Vec3 ground = VoidWormPlacement.ground((ServerLevel)level(),target.position());
        if (target.position().subtract(position()).horizontalDistanceSqr()
                > VoidWormTuning.DORMANT_RELOCATE_RANGE * VoidWormTuning.DORMANT_RELOCATE_RANGE) {
            Vec3 destination = ground.add(0,VoidWormTuning.HEIGHT_ABOVE_GROUND,0);
            if (!ritual.relocateDormantPortal(destination)) return false;
            collapseAt(destination);
            summonGround = ground;
        }
        chunks.update((ServerLevel)level(),getUUID(),java.util.Set.of(chunkPosition()),chunkPosition());
        direction = ground.subtract(position()).normalize();
        if (direction.lengthSqr() < 1e-10) direction = new Vec3(0, -1, 0);
        face(direction);
        path.reset(position(), direction);
        entityData.set(VISIBLE, true);
        committed = null; commitTicks = 0; noPlayerTicks = 0;
        returnEntryTravel = Double.NaN;
        setPhase(Phase.ENTRY);
        return true;
    }

    private void tickMotion(ServerPlayer target) {
        targetMotion.sample(target,level().getGameTime());
        if(isHopeRewardStage()) {
            if(support==null) {
                if(hopeReward==null)hopeReward=new VoidWormHopeReward(this,UUID.randomUUID(),level().getGameTime()-700,Set.of());
                hopeReward.tick(false);
            }
            if((hopeFinalePending||getHealth()<=getMaxHealth()*.1F)&&!entryAnimation()&&!isFinalSequence()&&support==null) {
                hopeFinalePending=true;
                if(hopeFinisher==null)hopeFinisher=target.getUUID();
                beginFinalSequence(target,true);
            }
        }
        if(phase()==Phase.HOPE_SUPPORT) {
            if(support==null){setPhase(Phase.CHASE);return;}
            support.tick();
            if(isDying())return;
            support.move();
            if(support.finished()){clearSupport();hopeFinalePending=false;setPhase(Phase.CHASE);}
            return;
        }
        beginPendingPhaseTransition();
        if(combatPhase()==4&&!entryAnimation()&&!isFinalSequence())beginFinalSequence(target,false);
        if(isFinalSequence()) {
            if(finalSkill==null){beginFinalSequence(target,pendingPhaseTransition==4);}
            if(finalSkill==null)return;
            Phase previous=phase();finalSkill.tick(target);if(phase()==previous)++phaseTicks;return;
        }
        if(isWormholeChargeSkill()) {
            if(wormholeChargeSkill==null){setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);return;}
            Phase previous=phase();wormholeChargeSkill.tick(target);if(phase()==previous)++phaseTicks;return;
        }
        if(isWormholeSkill()) {
            if(wormholeSkill==null){setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);return;}
            Phase previous=phase();wormholeSkill.tick(target);if(phase()==previous)++phaseTicks;return;
        }
        if(isDiveSkill()) {
            if(diveSkill==null){setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);return;}
            Phase previous=phase();diveSkill.tick(target);if(phase()==previous)++phaseTicks;return;
        }
        if(isWhiteHoleSkill()) {
            if(whiteHoleSkill==null){setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);return;}
            Phase previous=phase();whiteHoleSkill.tick(target,phaseTicks);if(phase()==previous)++phaseTicks;return;
        }
        if(isWebSkill()) {
            if(webSkill==null){setPhase(Phase.CHASE);setDeltaMovement(Vec3.ZERO);return;}
            Phase previous=phase();webSkill.tick(target,phaseTicks);if(phase()==previous)++phaseTicks;return;
        }
        switch (phase()) {
            case ENTRY -> {
                Vec3 focus = VoidWormPlacement.ground((ServerLevel)level(),target.position());
                double angle = Math.atan2(getZ() - focus.z, getX() - focus.x);
                steer(focus.add(Math.cos(angle) * VoidWormTuning.ORBIT_RADIUS, 16,
                        Math.sin(angle) * VoidWormTuning.ORBIT_RADIUS), VoidWormTuning.ENTRY_SPEED, 6);
                if (getY() <= focus.y + 23 || phaseTicks >= 300) {
                    orbitCenter = focus;
                    orbitAngle = angle;
                    setPhase(Phase.ORBIT);
                    return;
                }
            }
            case ORBIT -> {
                orbitAngle += VoidWormTuning.ORBIT_ANGLE_STEP;
                Vec3 point = orbitCenter.add(Math.cos(orbitAngle) * VoidWormTuning.ORBIT_RADIUS,
                        16 - phaseTicks * VoidWormTuning.ORBIT_DESCENT,
                        Math.sin(orbitAngle) * VoidWormTuning.ORBIT_RADIUS);
                Vec3 delta = point.subtract(position());
                double speed = Math.min(delta.length(), VoidWormTuning.ORBIT_SPEED_CAP);
                if (delta.lengthSqr() > 1.0E-8) direction = delta.normalize();
                moveAlong(speed);
                if (phaseTicks + 1 >= VoidWormTuning.ORBIT_TICKS) {
                    brakeSpeed = speed;
                    setPhase(Phase.RISE);
                    return;
                }
            }
            case RISE -> {
                direction = VoidWormPath.turnTowards(direction, new Vec3(0, 1, 0), VoidWormTuning.TURN_DEGREES);
                moveAlong(brakeSpeed);
                if (phaseTicks + 1 >= VoidWormTuning.RISE_TICKS) { setPhase(Phase.BRAKE); return; }
            }
            case BRAKE -> {
                steer(target.getEyePosition(), brakeSpeed * (1 - (phaseTicks + 1.0) / VoidWormTuning.BRAKE_TICKS), VoidWormTuning.TURN_DEGREES * 5);
                if (phaseTicks + 1 >= VoidWormTuning.BRAKE_TICKS) { setPhase(Phase.ROAR); return; }
            }
            case ROAR -> {
                if(isHopeRewardStage()){tickHopeRoar(target);return;}
                setDeltaMovement(Vec3.ZERO);
                if (phaseTicks % 5 == 0) {
                    ServerLevel server = (ServerLevel)level();
                    for (ServerPlayer player : server.players())
                        server.sendParticles(player, com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.VOID_WORM_ROAR.get(),
                                true, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
                }
                if (phaseTicks == 0) {
                    VoidWormSounds.play(this, StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),3F);
                    StarFantasyVfx.areaShake(this, position(), 256, 0, 50, 10, 1.0F);
                    for (ServerPlayer player : ((ServerLevel)level()).players())
                        if (player.distanceToSqr(this) <= 256 * 256)
                            StarFantasyScreenEffects.chromatic(player, getUUID(), VoidWormTuning.ROAR_CHROMATIC_STRENGTH, VoidWormTuning.ROAR_TICKS);
                }
                if (phaseTicks + 1 >= VoidWormTuning.ROAR_TICKS) {
                    setPhase(Phase.RECOVER);
                    if(pendingPhaseTransition>0)beginPendingPhaseTransition();
                    else if(combatPhase()==4)beginFinalSequence(target,false);
                    else if(resumeWithoutRoam)startScheduledSkill(target);
                    return;
                }
            }
            case RECOVER -> {
                tickRoaming(target,VoidWormTuning.SPEED*(phaseTicks+1.0)/VoidWormTuning.RECOVER_TICKS,true);
                if(phase()!=Phase.RECOVER)return;
                if (phaseTicks + 1 >= VoidWormTuning.RECOVER_TICKS) { setPhase(Phase.CHASE); return; }
            }
            case CHASE -> {
                if(resumeWithoutRoam||scheduledStep().roamTicks()==0) {startScheduledSkill(target);return;}
                tickRoaming(target,VoidWormTuning.SPEED,true);
                if(phase()!=Phase.CHASE)return;
            }
            case ASSAULT_APPROACH -> {
                if(!assaultEntryChecked && assaultCharges==0) {
                    assaultEntryChecked=true;
                    if(position().distanceToSqr(target.getEyePosition())<=VoidWormAssault.ENTRY_PASS_RANGE*VoidWormAssault.ENTRY_PASS_RANGE) {
                        assaultEntryRoute=VoidWormAssault.entryFlyby(position(),direction,target.position());
                        assaultEntryTravel=0;
                    }
                }
                if(assaultEntryRoute!=null) {
                    if(assaultEntryTravel<assaultEntryRoute.length()-1e-6) {
                        double previous=assaultEntryTravel;
                        assaultEntryTravel=Math.min(assaultEntryRoute.length(),previous+VoidWormAssault.speed(assaultPhase()));
                        followFlightRoute(assaultEntryRoute,previous,assaultEntryTravel);
                        return;
                    }
                    assaultEntryRoute=null;
                    phaseTicks=0;
                }
                if (phaseTicks==0) {
                    if(summonGround==null)summonGround=VoidWormPlacement.ground((ServerLevel)level(),position());
                    assaultSky=getY()>=summonGround.y;
                    assaultClimbing=assaultSky;
                    assaultRiseY=Math.max(target.getY()+VoidWormAssault.riseAboveTarget(assaultPhase()),getY()+VoidWormAssault.MIN_RISE);
                }
                if(assaultClimbing && getY()>=assaultRiseY)assaultClimbing=false;
                if(phaseTicks>=VoidWormAssault.MAX_LIFT_TICKS)assaultClimbing=false;
                Vec3 aim=target.getEyePosition().subtract(position());
                if(assaultClimbing) {
                    direction=VoidWormPath.turnTowards(direction,new Vec3(0,1,0),VoidWormAssault.TURN_DEGREES);
                } else if(assaultSky) {
                    direction=VoidWormPath.turnTowards(direction,aim,VoidWormAssault.TURN_DEGREES);
                } else direction=VoidWormAssault.turnUnderground(direction,aim,random);
                moveAlong(VoidWormAssault.speed(assaultPhase()));
                boolean ready=!assaultClimbing && aim.length()<=VoidWormAssault.WARNING_RANGE
                        && direction.dot(aim.normalize())>=Math.cos(Math.toRadians(30));
                if(ready || phaseTicks+1>=VoidWormAssault.MAX_APPROACH_TICKS) {
                    assaultBrakeSpeed = VoidWormAssault.speed(assaultPhase());
                    setPhase(Phase.ASSAULT_WARNING); return;
                }
            }
            case ASSAULT_WARNING -> {
                if(phaseTicks<VoidWormAssault.AIM_TICKS)assaultAim = VoidWormAssault.predict(target,targetMotion.horizontalVelocity());
                if (phaseTicks == 0) VoidWormAssault.warning(this);
                steer(assaultAim,assaultBrakeSpeed * Math.max(0,1-(phaseTicks+1.0)/VoidWormAssault.BRAKE_TICKS),
                        VoidWormTuning.COMMIT_TURN_DEGREES);
                if (phaseTicks + 1 >= VoidWormAssault.WARNING_TICKS) {
                    Vec3 aim = assaultAim.subtract(position());
                    assaultDirection = aim.lengthSqr() < 1e-8 ? direction : aim.normalize();
                    assaultEnteredRange = position().distanceToSqr(target.getEyePosition())<=VoidWormAssault.RANGE*VoidWormAssault.RANGE;
                    setPhase(Phase.ASSAULT_DASH); return;
                }
            }
            case ASSAULT_DASH -> {
                direction = assaultDirection;
                moveAlong(VoidWormAssault.dashSpeed(assaultPhase())*(entityData.get(WORMHOLE_EXIT)?2:1));
                if (phaseTicks % VoidWormAssault.TRAIL_INTERVAL == 0) {
                    if(assaultPhase()>=2)emitAssaultRing();
                    if(assaultPhase()==1)VoidWormAssault.trail(this,direction);
                }
                Vec3 next = position().add(getDeltaMovement());
                assaultEnteredRange |= VoidWormAssault.entersRange(position(),next,target.getEyePosition());
                if (phaseTicks + 1 >= VoidWormAssault.DASH_TICKS
                        || assaultEnteredRange && next.distanceToSqr(target.getEyePosition())>VoidWormAssault.RANGE*VoidWormAssault.RANGE) {
                    ++assaultCharges; setPhase(Phase.ASSAULT_CLOSE); return;
                }
            }
            case ASSAULT_CLOSE -> {
                if(phaseTicks==0) {
                    if(summonGround==null)summonGround=VoidWormPlacement.ground((ServerLevel)level(),position());
                    if(getY()<summonGround.y)assaultClearance=new VoidWormAssaultClearance(direction,getYRot());
                }
                double speed=VoidWormAssault.speed(assaultPhase());
                if(assaultClearance!=null&&!assaultClearance.complete()) {
                    Vec3 movement=assaultClearance.step(direction,speed);
                    direction=movement.normalize();moveAlong(movement.length());
                } else if(assaultClearance!=null) {
                    Vec3 aim=target.getEyePosition().subtract(position());
                    direction=getY()<summonGround.y?VoidWormAssault.turnUnderground(direction,aim,random)
                            :VoidWormPath.turnTowards(direction,aim,VoidWormAssault.TURN_DEGREES);
                    moveAlong(speed);
                } else {direction=assaultDirection;moveAlong(speed);}
                if (phaseTicks + 1 >= VoidWormAssault.CLOSE_TICKS && (assaultClearance==null||assaultClearance.complete())) {
                    setPhase(assaultCharges >= VoidWormAssault.charges(assaultPhase()) ? Phase.CHASE : Phase.ASSAULT_APPROACH); return;
                }
            }
            case CORE_SURFACE -> {
                direction = VoidWormPath.turnTowards(direction, new Vec3(0, 1, 0), 18);
                if (direction.y < .35) direction = new Vec3(direction.x, .35, direction.z).normalize();
                moveAlong(Math.min(VoidWormCoreLaser.movementSpeedCap(), VoidWormTuning.SPEED + phaseTicks * .15));
                if (getY() >= surfaceY + 16) { startCoreRoute(target); return; }
            }
            case CORE_ORBIT, CORE_LIFT -> {
                double remaining = coreRoute.length() - coreRouteDistance;
                coreRouteSpeed = Math.min(VoidWormCoreLaser.movementSpeedCap(), coreRouteSpeed + .18);
                double step = Math.min(remaining, Math.min(coreRouteSpeed, Math.max(.3, Math.sqrt(remaining * .45))));
                double next = coreRouteDistance + step;
                for (double d = coreRouteDistance + .4; d < next; d += .4) path.append(coreRoute.at(d), coreRoute.forward(d));
                Vec3 end = coreRoute.at(next);
                direction = coreRoute.forward(next);
                path.append(end, direction);
                face(direction); setDeltaMovement(end.subtract(position()));
                coreRouteDistance = next;
                if (next >= coreRoute.length() - 1e-6) { setPhase(Phase.CORE_LASER); return; }
                if (phase() == Phase.CORE_ORBIT && next >= coreRoute.orbitEnd()) { setPhase(Phase.CORE_LIFT); return; }
            }
            case CORE_LASER -> {
                setDeltaMovement(Vec3.ZERO);
                if (phaseTicks == 0) {
                    VoidWormEntity core = coreNode();
                    if (core == null) { discard(); return; }
                    core.entityData.set(CORE_ATTACK_START, level().getGameTime());
                    coreLaser = new VoidWormCoreLaserEntity((ServerLevel)level(), this, core.position(), getYRot());
                    if (!level().addFreshEntity(coreLaser)) { cancelCoreSkill(); setPhase(Phase.CORE_RECOVER); return; }
                    VoidWormSounds.play(coreLaser,StarFantasyBossSoundRegistry.BURST_START.get(),4.0F);
                }
                if (phaseTicks >= VoidWormCoreLaser.END_TICKS) { setPhase(Phase.CORE_RECOVER); return; }
            }
            case CORE_RECOVER -> {
                direction = coreExitDirection;
                moveAlong(VoidWormTuning.SPEED * Math.min(1,(phaseTicks + 1.0) / VoidWormCoreLaser.RECOVER_ACCEL_TICKS));
                if (phaseTicks + 1 >= VoidWormCoreLaser.RECOVER_TICKS) {
                    cancelCoreSkill(true); setPhase(Phase.CHASE); return;
                }
            }
        }
        ++phaseTicks;
    }

    private void followFlightRoute(VoidWormFlightRoute route,double previous,double next) {
        for(double d=previous+.4;d<next;d+=.4) path.append(route.at(d),route.forward(d));
        Vec3 end=route.at(next);
        direction=route.forward(next);
        path.append(end,direction);
        face(direction); setDeltaMovement(end.subtract(position()));
    }

    private void tickRoaming(ServerPlayer target,double speed,boolean allowSkill) {
        ServerLevel server=(ServerLevel)level();
        double height=VoidWormRoaming.playerHeight(server,target);
        boolean airborne=roamingAirborne?height>VoidWormTuning.ROAM_AIR_EXIT_HEIGHT:height>=VoidWormTuning.ROAM_AIR_ENTER_HEIGHT;
        if(!target.getUUID().equals(roamingTarget)||airborne!=roamingAirborne) {
            roaming=new VoidWormRoaming();roamingTarget=target.getUUID();roamingAirborne=airborne;
        }
        if(roaming==null)roaming=new VoidWormRoaming();
        Vec3 focus=airborne?target.getEyePosition():VoidWormPlacement.ground(server,target.position()).add(0,VoidWormRoaming.centerAboveGround(),0);
        roaming.plan(position(),direction,focus,random);
        if(roaming.finished()) {
            roaming=new VoidWormRoaming();
            roaming.plan(position(),direction,focus,random);
        }
        roamingWindowReady=roaming.leg()==VoidWormRoaming.Leg.PASS;
        double previous=roaming.progress();
        followFlightRoute(roaming.route(),previous,roaming.advance(speed));
        if(allowSkill && ++roamingTicks>=scheduledStep().roamTicks())startScheduledSkill(target);
    }
    private void startScheduledSkill(ServerPlayer target) {
        if(pendingPhaseTransition>0){beginPendingPhaseTransition();return;}
        VoidWormSkills.Skill skill=VoidWormSkills.selected(nextScheduledSkill());
        nextSkillIndex=isHopeRewardStage()?VoidWormSkills.followingHope(nextSkillIndex):VoidWormSkills.following(combatPhase(),nextSkillIndex);resumeWithoutRoam=false;
        switch(skill) {
                case LASER_WEB -> beginWebSkill(target);
                case WHITE_HOLE -> beginWhiteHoleSkill(target);
                case CONTINUOUS_DIVE -> beginDiveSkill(target);
                case CORE_LASER -> beginCoreSkill(target);
                case WORMHOLE -> beginWormholeSkill();
                case WORMHOLE_CHARGE -> beginWormholeChargeSkill();
                case ASSAULT -> {assaultCharges=0;setPhase(Phase.ASSAULT_APPROACH);}
        }
    }

    private void steer(Vec3 target, double speed, double turn) {
        direction = VoidWormPath.turnTowards(direction, target.subtract(position()), turn);
        moveAlong(Math.max(0, speed));
    }
    private void beginCoreSkill(ServerPlayer target) {
        VoidWormSounds.play(this,StarFantasyBossSoundRegistry.VOID_WORM_LANSER_START.get());
        cancelCoreSkill(); committed = null; commitTicks = 0;
        ServerLevel server = (ServerLevel)level();
        if (summonGround == null) summonGround = VoidWormPlacement.ground(server, position());
        surfaceY = Math.max(summonGround.y, VoidWormPlacement.ground(server, position()).y);
        if (getY() < surfaceY) { setPhase(Phase.CORE_SURFACE); setDeltaMovement(Vec3.ZERO); }
        else startCoreRoute(target);
    }
    private void startCoreRoute(ServerPlayer target) {
        Vec3 point = VoidWormCoreRoute.arenaPoint(position(), target.position(), target.getLookAngle());
        Vec3 ground = VoidWormPlacement.ground((ServerLevel)level(), point);
        ground = new Vec3(ground.x, Math.max(ground.y, summonGround == null ? ground.y : summonGround.y), ground.z);
        coreRoute = new VoidWormCoreRoute(position(), direction, ground);
        coreRouteDistance = 0; coreRouteSpeed = Math.min(VoidWormCoreLaser.movementSpeedCap(), Math.max(VoidWormTuning.SPEED, getDeltaMovement().length()));
        setPhase(Phase.CORE_ORBIT); setDeltaMovement(Vec3.ZERO);
    }
    private void cancelCoreSkill() {
        cancelCoreSkill(false);
    }
    private void cancelCoreSkill(boolean keepShots) {
        if(!keepShots)clearCoreStrikeShots();
        if (coreLaser != null && !coreLaser.isRemoved()) coreLaser.discard();
        coreLaser = null; coreRoute = null;
        VoidWormEntity core = coreNode();
        if (core != null) {
            core.entityData.set(CORE_ARMOR_BONUS, core.coreArmorExtra(0) % 80);
            core.entityData.set(CORE_ATTACK_START, -1L);
        }
    }
    private void tickHopeRoar(ServerPlayer target) {
        setDeltaMovement(Vec3.ZERO);
        int duration=VoidWormSupportTimeline.ROAR;
        ServerLevel server=(ServerLevel)level();
        if(phaseTicks%VoidWormSupportTimeline.ROAR_WAVE_INTERVAL==0&&phaseTicks<=duration-VoidWormTuning.ROAR_WAVE_TICKS)
            for(var player:server.players())server.sendParticles(player,
                    com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry.VOID_WORM_ROAR.get(),
                    true,getX(),getY(),getZ(),1,0,0,0,0);
        if(phaseTicks==0) {
            VoidWormSounds.play(this,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get(),15F);
            int fade=VoidWormSupportTimeline.ROAR_SHAKE_FADE;
            StarFantasyVfx.areaShake(this,position(),256,0,duration-fade,fade,1F);
            for(var player:server.players())if(player.distanceToSqr(this)<=256*256)
                StarFantasyScreenEffects.chromatic(player,getUUID(),VoidWormTuning.ROAR_CHROMATIC_STRENGTH,duration);
        }
        if(++phaseTicks>=duration)startScheduledSkill(target);
    }
    private void moveAlong(double speed) { face(direction); setDeltaMovement(direction.scale(speed)); }
    private void face(Vec3 direction) {
        if (direction.horizontalDistanceSqr() > 1.0E-8) setYRot((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        setXRot((float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
    }
    private void setPhase(Phase phase) {
        boolean dying=phase==Phase.DYING||phase==Phase.HOPE_DEATH;
        boolean finishing=phase==Phase.HOPE_DEATH&&support!=null&&support.finishing();
        if(phase()!=phase&&phase()==Phase.HOPE_SUPPORT&&!finishing)clearSupport();
        if(dying&&!finishing||phase==Phase.RETREAT||phase==Phase.DORMANT)clearHopeReward();
        if(phase==Phase.RETREAT||phase==Phase.DORMANT){hopeFinalePending=false;hopeFinisher=null;}
        if((phase==Phase.RETREAT||phase==Phase.DORMANT)&&finalCinematicStage()==4&&isAlive()) {
            entityData.set(COMBAT_PHASE,4);pendingPhaseTransition=0;nextSkillIndex=0;
            resetFinalCinematic(2);
        }
        if(phase!=phase()&&(phase==Phase.FINAL_IDLE||phase()==Phase.FINAL_IDLE)) {
            entityData.set(FINAL_CLOSE_START,-1L);
            entityData.set(FINAL_CINEMATIC_START,-1L);
            entityData.set(FINAL_CORE_RETURN_START,-1L);
            for(var part:parts)part.entityData.set(FINAL_CORE_RETURN_START,-1L);
            long start=phase==Phase.FINAL_IDLE?level().getGameTime():-1L;entityData.set(FINAL_IDLE_START,start);
            for(var part:parts)part.entityData.set(FINAL_IDLE_START,start);
            if(phase!=Phase.DYING) {
                long coreStart=phase==Phase.FINAL_IDLE&&finalCinematicStage()>=2?-1L:start;
                entityData.set(FINAL_CORE_START,coreStart);
                for(var part:parts)part.entityData.set(FINAL_CORE_START,coreStart);
            }
        }
        if(isFinalSequence()&&(phase.ordinal()<Phase.REWIND_ENTRY.ordinal()||phase.ordinal()>Phase.FINAL_IDLE.ordinal())) {
            if(finalCinematicStage()==3&&phase!=Phase.DYING)resetFinalCinematic(2);
            if(finalSkill!=null)finalSkill.cancel();finalSkill=null;clearRewindClock();
        }
        if(isWormholeChargeSkill()&&(phase.ordinal()<Phase.WORMHOLE_CHARGE_ENTER.ordinal()||phase.ordinal()>Phase.WORMHOLE_CHARGE_ROAR.ordinal()))
            cancelWormholeChargeSkill(phase==Phase.ASSAULT_DASH);
        if(isWormholeSkill()&&phase!=Phase.WORMHOLE_ENTER&&phase!=Phase.WORMHOLE_ATTACK&&phase!=Phase.WORMHOLE_ROAR)
            cancelWormholeSkill(phase==Phase.ASSAULT_DASH);
        if(phase!=Phase.ASSAULT_DASH)entityData.set(WORMHOLE_EXIT,false);
        assaultClearance=null;
        if(phase==Phase.RETREAT||phase==Phase.DORMANT)targetMotion.clear();
        if(phase==Phase.RETREAT||phase==Phase.DORMANT)resumeWithoutRoam=true;
        if(phase==Phase.RETREAT||phase==Phase.DORMANT||dying)clearCoreStrikeShots();
        boolean nextAssault=phase.ordinal()>=Phase.ASSAULT_APPROACH.ordinal()&&phase.ordinal()<=Phase.ASSAULT_CLOSE.ordinal();
        if(!isAssaultSkill()&&nextAssault) {
            clearAssaultShots();assaultInstance++;
            entityData.set(ASSAULT_PHASE,combatPhase());
        } else if(!nextAssault&&phase!=Phase.CHASE)clearAssaultShots();
        if(isWebSkill()&&(phase.ordinal()<Phase.WEB_ENTRY.ordinal()||phase.ordinal()>Phase.WEB_RECOVER.ordinal()))cancelWebSkill();
        if(isWhiteHoleSkill()&&(phase.ordinal()<Phase.WHITE_HOLE_ENTRY.ordinal()||phase.ordinal()>Phase.WHITE_HOLE_EXIT.ordinal()))cancelWhiteHoleSkill();
        if(isDiveSkill()&&phase!=Phase.DIVE_ARC&&phase!=Phase.DIVE_EXIT)cancelDiveSkill();
        if (!level().isClientSide && isHead() && phase() == Phase.ASSAULT_WARNING && phase != Phase.ASSAULT_WARNING)
            StarFantasyVfx.clearWarningsForOwner(this);
        phaseTicks = 0;
        if(phase==Phase.ASSAULT_APPROACH && phase()!=Phase.ASSAULT_CLOSE) {
            assaultEntryChecked=false; assaultEntryRoute=null; assaultCharges=0;
            VoidWormSounds.play(this,StarFantasyBossSoundRegistry.VOID_WORM_DASH_START.get());
        }
        if(phase==Phase.ASSAULT_WARNING)VoidWormSounds.play(this,StarFantasyBossSoundRegistry.VOID_WORM_DASH_READY.get());
        if(phase==Phase.ASSAULT_DASH)VoidWormSounds.play(this,StarFantasyBossSoundRegistry.VOID_WORM_ROAR.get());
        if(phase!=Phase.ASSAULT_APPROACH)assaultEntryRoute=null;
        if(phase==Phase.RECOVER || phase==Phase.CHASE) {
            if(phase!=Phase.CHASE||phase()!=Phase.RECOVER)roamingTicks=0;
        }
        if (phase == Phase.RECOVER || phase == Phase.CHASE && phase()!=Phase.RECOVER) {
            roaming = null;
            roamingTarget = null; roamingAirborne = false; roamingWindowReady = false;
            committed = null; commitTicks = 0;
        }
        if (phase == Phase.CORE_RECOVER) coreExitDirection = VoidWormRoaming.horizontal(direction,getYRot());
        entityData.set(PHASE, phase.ordinal());
        entityData.set(PHASE_START, level().getGameTime());
        entityData.set(CHARGE_MOTION,isWormholeChargeSkill());
        if(!level().isClientSide&&isHead()&&webSkill!=null)webSkill.syncBoundary();
        if(!level().isClientSide&&isHead())for(VoidWormEntity part:parts){
            part.entityData.set(CHARGE_MOTION,isWormholeChargeSkill());
            part.setBoundingBox(VoidWormHitboxes.box(part));
        }
    }

    @Override public void die(DamageSource source) {
        if (!isHead() || getHealth()>0 || isDying() || level().isClientSide) return;
        boolean hopeDeath=finalCinematicStage()==4;
        super.die(source);
        if (!dead) return;
        cancelCoreSkill();
        deathSource = source;
        deathVelocity = getDeltaMovement();
        setPhase(hopeDeath?Phase.HOPE_DEATH:Phase.DYING);
        if(hopeDeath)setDeltaMovement(Vec3.ZERO);
        entityData.set(DEATH_START, level().getGameTime());
        VoidWormSounds.playInDimension(this, net.minecraft.sounds.SoundEvents.ENDER_DRAGON_DEATH);
        combat.bar.setVisible(false);
        for (VoidWormEntity part : parts) {
            part.setPhase(phase());
            part.entityData.set(DEATH_START, entityData.get(DEATH_START));
            part.syncHealthFromHead(this);
        }
    }

    @Override protected void dropAllDeathLoot(DamageSource source) { deathSource = source; }
    @Override public net.minecraft.resources.ResourceLocation getLootTable() {
        return StarFantasyBossEntityRegistry.ALEPH_ONE_LOOT_DISPLAY.get().getDefaultLootTable();
    }
    @Override public int getExperienceReward() { return isHead() ? VoidWormConfig.deathExperience() : 0; }
    @Override protected boolean isAlwaysExperienceDropper() { return isHead(); }

    private void tickWormDeath(ServerLevel server) {
        int age = deathAge();
        Vec3 heading = VoidWormPath.turnTowards(deathVelocity, new Vec3(0, 1, 0), age * VoidWormTuning.DEATH_TURN_DEGREES);
        Vec3 movement = heading.scale(deathVelocity.length() * Math.max(0, 1 - age / (double)VoidWormTuning.DEATH_BRAKE_TICKS));
        setDeltaMovement(movement);
        if (movement.lengthSqr() > 1.0E-10) {
            face(heading);
            setPos(position().add(movement));
            path.append(position(), heading);
            for (VoidWormEntity part : parts) {
                double distance = part.isTail() ? VoidWormTuning.TAIL_DISTANCE
                        : VoidWormTuning.FIRST_BODY + (part.bodyIndex() - 1) * VoidWormTuning.SPACING;
                var sample = path.behind(distance);
                part.setPos(sample.position()); part.face(sample.forward());
            }
        }
        tickDeathRemains(server);
    }

    private void tickDeathRemains(ServerLevel server) {
        int age=deathAge();
        if (isHopeDying() && age >= headChargeStartTick() && age < explosionTick() && emerged()) {
            if (!deathVisualSent) { syncDeathStarfall(); deathVisualSent = true; }
            if (!deathChargePlayed) {
                deathChargePlayed = true;
                VoidWormSounds.playInDimension(this, net.minecraft.sounds.SoundEvents.WARDEN_SONIC_CHARGE, 15F, 1.5F);
            }
        }
        for (VoidWormEntity part : parts) {
            part.syncHealthFromHead(this);
            part.setBoundingBox(VoidWormHitboxes.box(part));
        }
        if (age >= explosionTick() && emerged()) {
            VoidWormDeathDrops.explode(this, true);
            entityData.set(VISIBLE, false);
            if(isHopeDying())VoidWormAdvancements.rewardHope(server.getServer());
        }
        for (VoidWormEntity part : parts) if (age >= part.explosionTick() && part.emerged()) {
            VoidWormDeathDrops.explode(part, false);
            part.entityData.set(VISIBLE, false);
            part.entityData.set(CORE_SCALE, 0F);
        }
        setBoundingBox(VoidWormHitboxes.box(this));
        if (age >= deathEndTick()) {
            if (!rewardsDropped) {
                rewardsDropped = true;
                super.dropAllDeathLoot(deathSource == null ? damageSources().generic() : deathSource);
            }
            remove(RemovalReason.KILLED);
            return;
        }
        if (tickCount % 5 == 0) {
            var positions = new HashSet<ChunkPos>();
            positions.add(chunkPosition());
            for (VoidWormEntity part : parts) positions.add(part.chunkPosition());
            chunks.update(server, getUUID(), positions,chunkPosition());
        }
    }

    void syncDeathStarfall() {
        com.starfantasy.bosses.network.StarFantasyBossNetwork.INSTANCE.send(
                net.minecraftforge.network.PacketDistributor.DIMENSION.with(() -> level().dimension()),
                new com.starfantasy.bosses.network.VoidWormStarfallMessage(getUUID(), level().dimension().location(),
                        deathEffectCenter(), entityData.get(DEATH_START) + headChargeStartTick(),headChargeTicks()));
    }

    private void saveDeath(CompoundTag tag) {
        tag.putBoolean("WormDeathVisible", emerged());
        tag.putBoolean("WormDeathChargePlayed", deathChargePlayed);
        tag.putBoolean("WormHopeDeath",isHopeDying());
        tag.putInt("WormDeathAge", deathAge());
        tag.putDouble("DeathVX", deathVelocity.x); tag.putDouble("DeathVY", deathVelocity.y); tag.putDouble("DeathVZ", deathVelocity.z);
        tag.putBoolean("WormRewardsDropped", rewardsDropped);
        ListTag nodes = new ListTag();
        for (VoidWormEntity part : parts) {
            CompoundTag node = new CompoundTag();
            node.putDouble("X", part.getX()); node.putDouble("Y", part.getY()); node.putDouble("Z", part.getZ());
            node.putFloat("Yaw", part.getYRot()); node.putFloat("Pitch", part.getXRot());
            node.putBoolean("Visible", part.emerged()); node.putFloat("CoreScale", part.coreScale(0));
            nodes.add(node);
        }
        tag.put("WormDeathParts", savedDeathParts != null ? savedDeathParts : nodes);
        tag.put("WormDeathPath", savedDeathPath != null ? savedDeathPath : path.save());
    }

    private void restoreDeathParts() {
        for (int i = 0; i < parts.size(); i++) {
            VoidWormEntity part = parts.get(i);
            part.setPhase(phase());
            part.entityData.set(DEATH_START, entityData.get(DEATH_START));
            if (savedDeathParts != null && i < savedDeathParts.size()) {
                CompoundTag node = savedDeathParts.getCompound(i);
                part.moveTo(node.getDouble("X"), node.getDouble("Y"), node.getDouble("Z"), node.getFloat("Yaw"), node.getFloat("Pitch"));
                part.entityData.set(VISIBLE, node.getBoolean("Visible"));
                part.entityData.set(CORE_SCALE, node.getFloat("CoreScale"));
            }
        }
        savedDeathParts = null;
        if (savedDeathPath == null || !path.load(savedDeathPath)) {
            for (int i = parts.size() - 1; i >= 0; i--) {
                var part = parts.get(i);
                if (i == parts.size() - 1) path.reset(part.position(), part.getLookAngle());
                else path.append(part.position(), part.getLookAngle());
            }
            path.append(position(), getLookAngle());
        }
        savedDeathPath = null;
    }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (!renderRotationInitialized) resetRenderRotation();
        setYRot(yaw); setXRot(pitch);
        lerpPosition = new Vec3(x, y, z); lerpYaw = yaw; lerpPitch = pitch;
        lerpSteps = Math.max(1, Math.min(entityData.get(CHARGE_MOTION)?1:3, steps));
        double snapDistance = entityData.get(CHARGE_MOTION)?30:isHead()?32:64;
        if (position().distanceToSqr(lerpPosition) > snapDistance * snapDistance) {
            setPos(lerpPosition); xo = x; yo = y; zo = z; resetRenderRotation(); lerpSteps = 0;
        }
    }
    @Override public void remove(RemovalReason reason) {
        if (isRemoved()) return;
        if(!level().isClientSide&&reason==RemovalReason.KILLED&&(!isHead()||!isDying()))return;
        super.remove(reason);
        if (isHead()) VoidWormSummoning.release(this);
        if (!level().isClientSide && isHead()) {
            if(isHopeDying()&&support!=null&&support.finishing())support=null;
            else clearHopeReward();
            if (phase() == Phase.ASSAULT_WARNING) StarFantasyVfx.clearWarningsForOwner(this);
            cancelWebSkill();
            cancelWhiteHoleSkill();
            cancelDiveSkill();
            cancelWormholeSkill(false);
            cancelWormholeChargeSkill(false);
            if(finalSkill!=null)finalSkill.cancel();finalSkill=null;
            cancelCoreSkill();
            clearAssaultShots();
            combat.bar.removeAllPlayers();
            for (VoidWormEntity part : parts) if (!part.isRemoved()) part.discard();
            chunks.clear((ServerLevel)level(), getUUID());
            for (ServerPlayer player : ((ServerLevel)level()).players()) StarFantasyScreenEffects.clear(player, getUUID());
            if (ritual != null && !ritual.isRemoved()) ritual.remove(reason);
        }
    }
    @Override protected Component getTypeName() { return Component.translatable("entity.starfantasy_bosses.void_worm"); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return emerged() && !isDying(); }
    @Override public boolean canBeSeenByAnyone() {
        return isPickable() && getBoundingBox().getSize() > 0 && super.canBeSeenByAnyone();
    }
    @Override public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return false;
        VoidWormEntity head = isHead() ? this : owner;
        if (head == null || head.isRemoved()) return false;
        if (isCommandKill(source, amount)) return isHead()&&head.applyCommandKill(source, amount);
        if(head.phase()==Phase.FINAL_IDLE)return false;
        return head.combat.queue(this, source, amount);
    }
    private static boolean isCommandKill(DamageSource source, float amount) {
        return source.is(DamageTypes.GENERIC_KILL) && amount == Float.MAX_VALUE;
    }
    @Override public void kill(){if(isHead())super.kill();}
    private boolean applyCommandKill(DamageSource source, float amount) {
        if (!isAlive() || isDying()) return false;
        invulnerableTime = 0;
        healthProtection.beginRestore();
        try { return super.hurt(source, amount); }
        finally { healthProtection.endRestore(); invulnerableTime = 0; }
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 512 * 512; }
    @Override public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(isCoreCenter() ? VoidWormCoreLayout.VISUAL_RADIUS * 2 + 2 : 6 * VoidWormTuning.MODEL_SCALE);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        if (!isHead()) return;
        healthProtection.beginRestore();
        try { super.readAdditionalSaveData(tag); updateConfiguredAttributes(); }
        finally { healthProtection.endRestore(); }
        entityData.set(COMBAT_PHASE, tag.contains("WormCombatPhase", net.minecraft.nbt.Tag.TAG_INT)
                ? Mth.clamp(tag.getInt("WormCombatPhase"), 1, 4) : combatPhaseForHealth());
        deniaSupportOverride=tag.getBoolean("DeniaSupportEnabled")?Boolean.TRUE:null;
        entityData.set(DENIA_SUPPORT_ACTIVE,tag.getBoolean("WormHopeDeath")&&tag.getBoolean("DeniaSupportActive"));
        nextSkillIndex=Math.max(0,tag.getInt("WormNextSkillIndex"));
        pendingPhaseTransition=tag.getInt("WormPendingPhaseTransition")==combatPhase()+1&&combatPhase()<4?combatPhase()+1:0;
        int cinematic=tag.getInt("WormFinalCinematicStage");
        entityData.set(FINAL_CINEMATIC_STAGE,cinematic==4&&(combatPhase()==3||combatPhase()==4)?4:
                combatPhase()==4&&cinematic>=1&&cinematic<=3?(cinematic==3?2:cinematic):0);
        if(tag.contains("WormFinalCoreDeath",net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var saved=tag.getCompound("WormFinalCoreDeath");var point=new Vec3(saved.getDouble("X"),saved.getDouble("Y"),saved.getDouble("Z"));
            if(Double.isFinite(point.lengthSqr()))finalCoreDeathPosition=point;
        }
        healthProtection.setInvulnerabilityTicks(tag.getInt("CombatHitInvulnerabilityTicks"));
        lastTargetUuid = tag.hasUUID("LastTarget") ? tag.getUUID("LastTarget") : null;
        if (tag.contains("SummonGround", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag ground = tag.getCompound("SummonGround");
            Vec3 saved = new Vec3(ground.getDouble("X"), ground.getDouble("Y"), ground.getDouble("Z"));
            if (Double.isFinite(saved.lengthSqr())) summonGround = saved;
        }
        if (tag.contains("DormantPortal", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            CompoundTag portal = tag.getCompound("DormantPortal");
            Vec3 saved = new Vec3(portal.getDouble("X"), portal.getDouble("Y"), portal.getDouble("Z"));
            if (Double.isFinite(saved.x) && Double.isFinite(saved.y) && Double.isFinite(saved.z)) savedPortal = saved;
        }
        restorePending = true;
        entityData.set(VISIBLE, false);
        setDeltaMovement(Vec3.ZERO);
        if(!tag.contains("WormDeathAge"))applyCinematicSetting();
        setPhase(Phase.DORMANT);
        if (tag.contains("WormDeathAge")) {
            setPhase(tag.getBoolean("WormHopeDeath")?Phase.HOPE_DEATH:Phase.DYING);
            entityData.set(DEATH_START, level().getGameTime() - tag.getInt("WormDeathAge"));
            savedDeathParts = tag.getList("WormDeathParts", net.minecraft.nbt.Tag.TAG_COMPOUND);
            savedDeathPath = tag.getList("WormDeathPath", net.minecraft.nbt.Tag.TAG_COMPOUND);
            deathVelocity = new Vec3(tag.getDouble("DeathVX"), tag.getDouble("DeathVY"), tag.getDouble("DeathVZ"));
            rewardsDropped = tag.getBoolean("WormRewardsDropped");
            deathChargePlayed = tag.getBoolean("WormDeathChargePlayed");
            deathVisualSent = false;
            dead = true;
            entityData.set(VISIBLE, tag.contains("WormDeathVisible") ? tag.getBoolean("WormDeathVisible") : deathAge() < 80);
        }
        updateCombatPhase();
    }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        if (!isHead()) return;
        super.addAdditionalSaveData(tag);
        tag.putInt("WormCombatPhase", combatPhase());
        if(Boolean.TRUE.equals(deniaSupportOverride))tag.putBoolean("DeniaSupportEnabled",true);
        if(isHopeDying())tag.putBoolean("DeniaSupportActive",deniaSupportActive());
        tag.putInt("WormNextSkillIndex",nextSkillIndex);
        tag.putInt("WormPendingPhaseTransition",pendingPhaseTransition);
        tag.putInt("WormFinalCinematicStage",finalCinematicStage());
        if(finalCoreDeathPosition!=null) {
            var saved=new CompoundTag();saved.putDouble("X",finalCoreDeathPosition.x);saved.putDouble("Y",finalCoreDeathPosition.y);saved.putDouble("Z",finalCoreDeathPosition.z);
            tag.put("WormFinalCoreDeath",saved);
        }
        tag.putInt("CombatHitInvulnerabilityTicks", healthProtection.invulnerabilityTicks());
        if (summonGround != null) {
            CompoundTag ground = new CompoundTag();
            ground.putDouble("X", summonGround.x); ground.putDouble("Y", summonGround.y); ground.putDouble("Z", summonGround.z);
            tag.put("SummonGround", ground);
        }
        if (isDying()) saveDeath(tag);
        if (lastTargetUuid != null) tag.putUUID("LastTarget", lastTargetUuid);
        Vec3 portalPosition = savedPortal;
        if (portalPosition == null && ritual != null && ritual.portal() != null && !ritual.portal().isRemoved())
            portalPosition = ritual.portal().position();
        if (portalPosition != null) {
            CompoundTag portal = new CompoundTag();
            portal.putDouble("X", portalPosition.x); portal.putDouble("Y", portalPosition.y); portal.putDouble("Z", portalPosition.z);
            tag.put("DormantPortal", portal);
        }
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if (isHead()) controllers.add(new AnimationController<>(this, "head", 0, state -> {
            int finalAnimation=phase()==Phase.FINAL_IDLE?finalAttackAnimation():0;
            boolean frozen=phase()==Phase.HOPE_SUPPORT&&phaseAge()>=VoidWormSupportTimeline.timing(deniaSupportActive()).ANIMATION_FREEZE||isHopeDying();
            state.getController().setAnimationSpeed(frozen?0:finalAnimation==4?2:1);
            state.setAnimation(switch (phase()) {
                case ROAR -> RawAnimation.begin().thenPlay("animation.xudan.roar_sequence");
                case WORMHOLE_ROAR, WORMHOLE_CHARGE_ROAR -> RawAnimation.begin().thenPlay("animation.xudan.roar_sequence");
                case HOPE_SUPPORT, HOPE_DEATH -> RawAnimation.begin().thenLoop(deniaSupportActive()&&(isHopeDying()||phaseAge()>=VoidWormSupportTimeline.BIND)
                        ?"animation.xudan.hold_open":"animation.xudan.open_spin");
                case WORMHOLE_CHARGE_DASH -> RawAnimation.begin().thenLoop("animation.xudan.hold_open");
                case ASSAULT_WARNING, ASSAULT_DASH -> entityData.get(WORMHOLE_EXIT)
                        ?RawAnimation.begin().thenLoop("animation.xudan.hold_open")
                        :RawAnimation.begin().thenPlay("animation.xudan.open").thenLoop("animation.xudan.hold_open");
                case ASSAULT_CLOSE -> RawAnimation.begin().thenPlay("animation.xudan.close").thenLoop("animation.xudan.idle");
                case WEB_OPEN -> RawAnimation.begin().thenPlay("animation.xudan.open");
                case WEB_CAST -> RawAnimation.begin().thenLoop("animation.xudan.open_spin");
                case FINAL_IDLE -> switch(finalAnimation) {
                    case 1,4 -> RawAnimation.begin().thenPlay("animation.xudan.open");
                    case 2 -> RawAnimation.begin().thenLoop(VoidWormFinalAttackEntity.ROAR_ANIMATION);
                    case 3 -> RawAnimation.begin().thenPlay("animation.xudan.close").thenLoop("animation.xudan.idle");
                    case 5 -> RawAnimation.begin().thenLoop("animation.xudan.open_spin");
                    default -> RawAnimation.begin().thenLoop("animation.xudan.idle");
                };
                case WEB_CLOSE -> RawAnimation.begin().thenPlay("animation.xudan.close").thenLoop("animation.xudan.idle");
                default -> RawAnimation.begin().thenLoop("animation.xudan.idle");
            });
            return PlayState.CONTINUE;
        }));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
