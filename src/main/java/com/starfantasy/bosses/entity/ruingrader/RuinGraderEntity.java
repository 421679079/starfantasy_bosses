package com.starfantasy.bosses.entity.ruingrader;

import com.starfantasy.bosses.combat.BossControl;
import com.starfantasy.bosses.config.RuinGraderConfig;
import com.starfantasy.bosses.util.BossDeathExplosion;
import com.starfantasy.bosses.worldgen.FoundryArena;
import com.starfantasy.library.combat.CombatHealthEntity;
import com.starfantasy.library.combat.CombatHealthProtection;
import com.starfantasy.library.combat.EncounterDeathInventory;
import com.starfantasy.library.network.PostureHudMessage;
import com.starfantasy.library.network.StarFantasyLibraryNetwork;
import com.starfantasy.library.posture.PostureHudSync;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import org.joml.Vector3f;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class RuinGraderEntity extends PathfinderMob implements GeoEntity, CombatHealthEntity, Enemy, EncounterDeathInventory.Encounter {
    public static final float SCALE = 1.5F;
    public static final float SOUND_VOLUME = 3.0F;
    public enum State {
        ACTIVE(RawAnimation.begin().thenLoop("idle")),
        RETURNING(RawAnimation.begin().thenLoop("walk")),
        LOWERING(RawAnimation.begin().thenPlayAndHold("broken_start")),
        SLEEP(RawAnimation.begin().thenLoop("sleep")),
        WAKING(RawAnimation.begin().thenPlayAndHold("broken_end")),
        MATERIALIZING(RawAnimation.begin().thenLoop("sleep"));

        private final RawAnimation animation;

        State(RawAnimation animation) { this.animation = animation; }

        boolean inCombat() { return this == WAKING || this == ACTIVE; }
    }

    private static final State[] STATES = State.values();
    private static final EntityDataAccessor<Byte> STATE =
            SynchedEntityData.defineId(RuinGraderEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> STATE_START =
            SynchedEntityData.defineId(RuinGraderEntity.class, EntityDataSerializers.LONG);
    private static final int LOWERING_TICKS = 42;
    private static final int WAKING_TICKS = 91;
    public static final int MATERIALIZATION_TICKS = 40;
    private static final double SLEEP_RANGE = 5.0D;
    private static final TargetingConditions AWAKE_TARGETS = TargetingConditions.forCombat().range(24.0D);
    private static final double AGGRO_RANGE = 64;
    private static final GraderMove[] MOVES = GraderMove.values();
    private static final EntityDataAccessor<Byte> MOVE =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> MOVE_START =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DASH_STOP =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HEADING =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> END =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> CENTER =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Byte> CONTACT =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<CompoundTag> ORBS =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> BURSTS =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> WAVE_START =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WAVE_START_RADIUS =
            SynchedEntityData.defineId(RuinGraderEntity.class,EntityDataSerializers.INT);
    final GraderCombat combat = new GraderCombat(this);
    private float previousTilt, clientTilt, previousHeading;
    private static final TargetingConditions SLEEP_TARGETS = TargetingConditions.forCombat().range(SLEEP_RANGE);
    private static final int SLEEP_HEAL_DELAY_TICKS = 100;
    private static final float SLEEP_HEAL_FRACTION = 0.005F;
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final int DEATH_ANIMATION_TICKS = 74;
    private static final double BASE_ATTACK_DAMAGE = 14.0D;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final CombatHealthProtection healthProtection = new CombatHealthProtection();
    private final Set<ServerPlayer> encounterPlayers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final ServerBossEvent bossEvent = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private Vec3 home;
    private FoundryArena arena;
    private Boolean gateOpen;
    private float homeYaw;
    private int stateTicks;
    private int unseenTicks;

    public RuinGraderEntity(EntityType<? extends RuinGraderEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        bossEvent.setVisible(false);
        setMaxUpStep(1.0F);
        if (!level.isClientSide) applyConfiguredAttributes();
        healthProtection.enable();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, RuinGraderConfig.bossHealth())
                .add(Attributes.ARMOR, RuinGraderConfig.armor())
                .add(Attributes.ARMOR_TOUGHNESS, RuinGraderConfig.armor())
                .add(Attributes.ATTACK_DAMAGE, BASE_ATTACK_DAMAGE * RuinGraderConfig.damageMultiplier())
                .add(Attributes.MOVEMENT_SPEED, 0.23D)
                .add(Attributes.FOLLOW_RANGE, AGGRO_RANGE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    private void applyConfiguredAttributes() {
        boolean full = getHealth() >= getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(RuinGraderConfig.bossHealth());
        getAttribute(Attributes.ARMOR).setBaseValue(RuinGraderConfig.armor());
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(RuinGraderConfig.armor());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BASE_ATTACK_DAMAGE * RuinGraderConfig.damageMultiplier());
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(AGGRO_RANGE);
        xpReward = RuinGraderConfig.deathExperience();
        if (full || getHealth() > getMaxHealth()) {
            healthProtection.beginRestore();
            try {
                setHealth(getMaxHealth());
            } finally {
                healthProtection.endRestore();
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, (byte) State.SLEEP.ordinal());
        entityData.define(STATE_START, 0L);
        entityData.define(MOVE,(byte)0);
        entityData.define(MOVE_START,0L);
        entityData.define(DASH_STOP,99);
        entityData.define(HEADING,0F);
        entityData.define(TILT,0F);
        entityData.define(END,new Vector3f());
        entityData.define(CENTER,new Vector3f());
        entityData.define(CONTACT,(byte)-1);
        entityData.define(ORBS,new CompoundTag());
        entityData.define(BURSTS,new CompoundTag());
        entityData.define(WAVE_START,-1);
        entityData.define(WAVE_START_RADIUS,0);
    }

    public CompoundTag energyVisuals() { return entityData.get(ORBS); }
    public CompoundTag burstVisuals() { return entityData.get(BURSTS); }
    void energyVisuals(CompoundTag data) { entityData.set(ORBS,data); }
    void burstVisuals(CompoundTag data) { entityData.set(BURSTS,data); }

    public GraderMove move() { return MOVES[entityData.get(MOVE)]; }
    public int dashStop() { return entityData.get(DASH_STOP); }
    public int moveAge() {
        return level().isClientSide ? (int)Math.max(0,level().getGameTime()-entityData.get(MOVE_START)) : combat.age;
    }
    public float renderTilt(float partial) { return Mth.lerp(partial,previousTilt,clientTilt); }
    public float heading(float partial) { return Mth.rotLerp(partial,previousHeading,entityData.get(HEADING)); }
    public Vec3 beamOffset() { return new Vec3(entityData.get(END)); }
    public boolean beamContact() { return entityData.get(CONTACT)>=0; }
    public Vec3 contactNormal() {
        return beamContact() ? Vec3.atLowerCornerOf(net.minecraft.core.Direction.from3DDataValue(
                entityData.get(CONTACT)).getNormal()) : Vec3.ZERO;
    }
    public Vec3 fxOffset() { return new Vec3(entityData.get(CENTER)); }
    @javax.annotation.Nullable
    public GraderWave wave() {
        int start=entityData.get(WAVE_START);
        return start<0 ? null : new GraderWave(start,entityData.get(WAVE_START_RADIUS));
    }
    void syncWave(int start,int radius) {
        entityData.set(WAVE_START,start);
        entityData.set(WAVE_START_RADIUS,radius);
    }
    void tilt(float degrees) { entityData.set(TILT,degrees); }
    void finishDash(int tick) { entityData.set(DASH_STOP,tick); }
    void fxCenter(Vec3 point) { entityData.set(CENTER,point.subtract(position()).toVector3f()); }
    void beam(Vec3 point,net.minecraft.core.Direction face) {
        entityData.set(END,point.subtract(position()).toVector3f());
        entityData.set(CONTACT,(byte)(face==null ? -1 : face.get3DDataValue()));
    }
    void syncMove(GraderMove next,int elapsed) {
        entityData.set(MOVE,(byte)next.ordinal());
        entityData.set(MOVE_START, level().getGameTime()-elapsed);
        entityData.set(DASH_STOP,next.dashStart()+60);
        entityData.set(HEADING,getYRot());
        tilt(0);
        beam(position(),null);
        fxCenter(position());
        syncWave(-1,0);
    }
    void face(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setXRot(0);
        if (!level().isClientSide) entityData.set(HEADING,yaw);
    }
    void syncPosture() {
        if (isAddedToWorld()) PostureHudSync.sync(this,bossEvent,combat.posture,combat.maxPosture(),isAlive() && bossEvent.isVisible());
    }

    public State state() { return STATES[entityData.get(STATE)]; }
    public long stateAge() { return Math.max(0,level().getGameTime()-entityData.get(STATE_START)); }

    public void beginMaterialization() {
        face(getYRot());
        enter(State.MATERIALIZING);
    }

    private void enter(State next) {
        if (state() == next) return;
        if (!next.inCombat()) encounterPlayers.clear();
        entityData.set(STATE, (byte) next.ordinal());
        entityData.set(STATE_START, level().getGameTime());
        boolean visible = next != State.MATERIALIZING && next != State.SLEEP;
        if (!level().isClientSide && bossEvent.isVisible() != visible) {
            bossEvent.setVisible(visible);
            syncPosture();
        }
        if (next==State.SLEEP) combat.sleep();
        stateTicks = 0;
        getNavigation().stop();
        setZza(0);
        setXxa(0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide) {
            ensureHome();
            combat.energy.retrack();
            entityData.set(STATE_START, level().getGameTime() - stateTicks);
            if (combat.move!=GraderMove.IDLE) syncMove(combat.move,combat.age);
        }
    }

    private void ensureHome() {
        if (home == null) {
            home = position();
            homeYaw = getYRot();
        }
    }

    private void updateGate(boolean open) {
        if (arena != null && (gateOpen == null || gateOpen != open) && arena.setGateOpen(open)) gateOpen=open;
    }

    boolean insideArena(LivingEntity entity) { return arena == null || arena.contains(entity); }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) { return false; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    private boolean inEncounterRange(ServerPlayer player) {
        return player.level() == level() && distanceToSqr(player) <= AGGRO_RANGE * AGGRO_RANGE;
    }

    void recordEncounterPlayer(LivingEntity entity) {
        if (entity instanceof ServerPlayer player && state().inCombat() && inEncounterRange(player)) {
            encounterPlayers.add(player);
        }
    }

    @Override
    public boolean isInventoryProtectedParticipant(ServerPlayer player) {
        if (arena != null) return state().inCombat() && arena.contains(player);
        if (GraderDamage.isHitting(this, player)) return true;
        return state().inCombat() && inEncounterRange(player)
                && (getTarget() == player || encounterPlayers.contains(player));
    }

    private boolean validTarget(LivingEntity target) {
        double range = state() == State.SLEEP ? SLEEP_RANGE : AGGRO_RANGE;
        return target != null && target != this && target.level() == level() && target.isAlive()
                && !target.isSpectator() && !(target instanceof Player player && player.isCreative())
                && (arena == null || target instanceof Player && insideArena(target))
                && !isAlliedTo(target) && canAttack(target) && distanceToSqr(target) <= range * range;
    }

    private void updateTarget() {
        LivingEntity target = getTarget();
        if (validTarget(target)) {
            unseenTicks = getSensing().hasLineOfSight(target) ? 0 : unseenTicks + 1;
            if (unseenTicks <= 60) return;
        }
        unseenTicks = 0;
        if (target != null) setTarget(null);
        if (tickCount <= 1 || tickCount % 10 == 0) {
            var candidates = state() == State.SLEEP ? SLEEP_TARGETS : AWAKE_TARGETS;
            if (arena != null) candidates = candidates.copy().selector(arena::contains);
            Player nearby = level().getNearestPlayer(candidates, this);
            if (validTarget(nearby)) setTarget(nearby);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!isAlive() || state() == State.MATERIALIZING) return;
        ensureHome();
        if (arena == null && (tickCount <= 1 || tickCount % 20 == 0) && level() instanceof ServerLevel server)
            arena = FoundryArena.find(server, home);
        updateTarget();
        if (arena != null && state().inCombat() && getTarget()==null) {
            var survivors = arena.level().players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                    && !p.isCreative() && arena.contains(p)).toList();
            if (survivors.isEmpty()) {
                combat.disengage();
                returnHome();
            } else {
                setTarget(survivors.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElseThrow());
            }
        }
        encounterPlayers.removeIf(player -> !player.isAlive() || !inEncounterRange(player));
        recordEncounterPlayer(getTarget());
        combat.checkRecovery();
        ++stateTicks;
        switch (state()) {
            case LOWERING -> {
                if (stateTicks >= LOWERING_TICKS) enter(getTarget() == null ? State.SLEEP : State.WAKING);
            }
            case SLEEP -> {
                if (getTarget() != null) enter(State.WAKING);
                else if (stateTicks > SLEEP_HEAL_DELAY_TICKS && getHealth() < getMaxHealth()) {
                    heal(getMaxHealth() * SLEEP_HEAL_FRACTION);
                }
            }
            case WAKING -> {
                if (stateTicks >= WAKING_TICKS) enter(State.ACTIVE);
            }
            case RETURNING, ACTIVE -> {
                if (getTarget()!=null || combat.move!=GraderMove.IDLE) {
                    enter(State.ACTIVE);
                    combat.tick();
                } else returnHome();
            }
        }
        if (arena != null && state().inCombat()) arena.suppressCreativeFlight();
    }

    private void returnHome() {
        Vec3 offset = home.subtract(position());
        double horizontal = offset.horizontalDistance();
        boolean sameFloor = Math.abs(offset.y) <= 1.0D;
        if (sameFloor && horizontal <= 0.3D) {
            enter(State.LOWERING);
            return;
        }
        enter(State.RETURNING);
        if (sameFloor && (horizontal <= 2 * getBbWidth() || flatReturnFloor(offset)) && level().noCollision(this,
                getBoundingBox().expandTowards(offset.x, 0, offset.z))) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(home.x, home.y, home.z, Math.min(1.0D, horizontal));
        } else if (stateTicks % 20 == 0) {
            int nodeOffset = Mth.floor(getBbWidth() + 1) / 2;
            getNavigation().moveTo(home.x - nodeOffset, home.y, home.z - nodeOffset, 1.0D);
        }
    }

    private boolean flatReturnFloor(Vec3 offset) {
        if (!onGround() || Math.abs(offset.y)>0.1 || offset.horizontalDistance()>AGGRO_RANGE) return false;
        int steps=(int)Math.ceil(offset.horizontalDistance());
        for (int n=1;n<=steps;n++) {
            var floor=net.minecraft.core.BlockPos.containing(position().add(offset.scale((double)n/steps))).below();
            if (!level().hasChunkAt(floor) || !level().getBlockState(floor).isFaceSturdy(level(),floor,net.minecraft.core.Direction.UP)) return false;
        }
        return true;
    }

    private void alignBody() {
        if (combat.move!=GraderMove.IDLE) {
            face(combat.yaw);
            return;
        }
        float yaw;
        if (state() == State.MATERIALIZING || state() == State.LOWERING || state() == State.SLEEP || state() == State.WAKING) {
            yaw = Mth.approachDegrees(getYRot(), homeYaw, 12.0F);
        } else if (state() == State.ACTIVE && getTarget() != null) {
            Vec3 offset = getTarget().position().subtract(position());
            yaw = Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-offset.x, offset.z)), 8.0F);
        } else {
            return;
        }
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setXRot(0);
    }

    @Override
    public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport) {
        boolean moving = switch (move()) {
            case DASH, LEG, ARM, SPIN, DESTROY_DASH, DESTROY_MOVE, DESTROY_MOVEATK -> true;
            default -> false;
        };
        super.lerpTo(x,y,z,yaw,pitch,moving ? 1 : steps,teleport);
    }

    @Override
    public void tick() {
        float oldBody=yBodyRot;
        if (!level().isClientSide) {
            if (isDeadOrDying() && (combat.move!=GraderMove.IDLE || deathTime==0)) {
                combat.stop();
                combat.energy.clear();
                syncPosture();
            }
            healthProtection.tick();
            if (isAlive()) combat.energy.tick();
            if (isAlive() && tickCount % 20 == 0) applyConfiguredAttributes();
        }
        super.tick();
        if (!level().isClientSide) updateGate(!isAlive() || !state().inCombat());
        if (level().isClientSide) {
            previousTilt=clientTilt;
            clientTilt=entityData.get(TILT);
        }
        if (level().isClientSide && move()!=GraderMove.IDLE && isAlive()) {
            previousHeading=oldBody;
            face(entityData.get(HEADING));
            yBodyRotO=oldBody;
        }
        if (!level().isClientSide && !isRemoved()) {
            if (isAlive()) {
                if (state() == State.MATERIALIZING && ++stateTicks >= MATERIALIZATION_TICKS) enter(State.SLEEP);
                combat.checkRecovery();
                ensureHome();
                alignBody();
                if (tickCount%20==0 && !bossEvent.getPlayers().isEmpty()) syncPosture();
            }
            bossEvent.setName(getDisplayName());
            bossEvent.setProgress(getHealth() / getMaxHealth());
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
        StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new PostureHudMessage(getId(),bossEvent.getId(),combat.posture,combat.maxPosture(),isAlive() && bossEvent.isVisible()));
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
        StarFantasyLibraryNetwork.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),
                new PostureHudMessage(getId(),bossEvent.getId(),0,combat.maxPosture(),false));
    }

    @Override
    public void onRemovedFromWorld() {
        if (!level().isClientSide) {
            combat.untrack();
            PostureHudSync.hide(this,bossEvent,combat.maxPosture());
        }
        super.onRemovedFromWorld();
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
        return effect.getEffect().getCategory() != MobEffectCategory.HARMFUL && super.canBeAffected(effect);
    }

    @Override
    public CombatHealthProtection combatHealthProtection() { return healthProtection; }

    @Override
    public double combatDamageCap() { return RuinGraderConfig.damageCap(); }

    @Override
    public int combatHitInvulnerabilityTicks() { return RuinGraderConfig.hitInvulnerabilityTicks(); }

    @Override
    public boolean combatHealthLocked() {
        return isInvulnerable() || combat.transitioning || state() == State.MATERIALIZING || state() == State.LOWERING || state() == State.SLEEP || state() == State.WAKING;
    }

    @Override
    public boolean handleCombatHealthLoss(float loss) {
        float threshold=getMaxHealth()*.5F;
        if (combat.second || getHealth()-loss>threshold) return false;
        healthProtection.beginRestore();
        try {
            setHealth(Math.min(getHealth(),threshold));
        } finally {
            healthProtection.endRestore();
        }
        enter(State.ACTIVE);
        combat.transition();
        healthProtection.setInvulnerabilityTicks(combatHitInvulnerabilityTicks());
        return true;
    }

    @Override
    public boolean isPushable() { return false; }

    public boolean isPostureStunnedForDamage() {
        return move()==GraderMove.BROKEN;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL)) {
            healthProtection.beginRestore();
            try {
                return super.hurt(source, amount);
            } finally {
                healthProtection.endRestore();
            }
        }
        if (arena != null && !arena.allows(source)) return false;
        if (state() == State.MATERIALIZING || source.is(DamageTypes.FALL) || source.is(DamageTypes.IN_WALL) || isInvulnerable()) return false;
        if (!level().isClientSide && isAlive() && amount > 0 && source.getEntity() instanceof LivingEntity attacker
                && validTarget(attacker) && !validTarget(getTarget())) {
            setTarget(attacker);
            if (state() == State.SLEEP && getTarget() != null) enter(State.WAKING);
        }
        if (combatHealthLocked()) return false;
        if (!level().isClientSide && amount>0) combat.interrupt(source);
        if (healthProtection.invulnerabilityTicks() > 0) return false;

        invulnerableTime = 0;
        try {
            boolean damaged = super.hurt(source, amount);
            if (damaged && source.getEntity() instanceof ServerPlayer player) recordEncounterPlayer(player);
            return damaged;
        } finally {
            invulnerableTime = 0;
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        healthProtection.beginRestore();
        try {
            super.readAdditionalSaveData(tag);
            setPersistenceRequired();
            home = null;
            CompoundTag saved = tag.getCompound("GraderHome");
            if (saved.contains("X", Tag.TAG_ANY_NUMERIC) && saved.contains("Y", Tag.TAG_ANY_NUMERIC)
                    && saved.contains("Z", Tag.TAG_ANY_NUMERIC) && saved.contains("Yaw", Tag.TAG_ANY_NUMERIC)
                    && Double.isFinite(saved.getDouble("X")) && Double.isFinite(saved.getDouble("Y"))
                    && Double.isFinite(saved.getDouble("Z")) && Float.isFinite(saved.getFloat("Yaw"))) {
                home = new Vec3(saved.getDouble("X"), saved.getDouble("Y"), saved.getDouble("Z"));
                homeYaw = saved.getFloat("Yaw");
            }
            if (saved.contains("State", Tag.TAG_ANY_NUMERIC)) {
                int ordinal = saved.getByte("State");
                if (ordinal >= 0 && ordinal < STATES.length) enter(STATES[ordinal]);
                stateTicks = Math.max(0, saved.getInt("StateTicks"));
            }
            if (isAddedToWorld()) ensureHome();
            if (!level().isClientSide) applyConfiguredAttributes();
            healthProtection.setInvulnerabilityTicks(tag.getInt("CombatHitInvulnerabilityTicks"));
            if (!level().isClientSide) combat.load(tag);
        } finally {
            healthProtection.endRestore();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CombatHitInvulnerabilityTicks", healthProtection.invulnerabilityTicks());
        combat.save(tag);
        if (isAddedToWorld()) ensureHome();
        if (home != null) {
            CompoundTag saved = new CompoundTag();
            saved.putDouble("X", home.x);
            saved.putDouble("Y", home.y);
            saved.putDouble("Z", home.z);
            saved.putFloat("Yaw", homeYaw);
            saved.putByte("State", entityData.get(STATE));
            saved.putInt("StateTicks", stateTicks);
            tag.put("GraderHome", saved);
        }
    }

    private Vec3 deathCenter() {
        return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(4.1D * SCALE)).add(0, SCALE, 0);
    }

    public float nextStepPitch() {
        return Mth.nextFloat(level().getRandom(),0.9F,1.1F);
    }

    void playAt(Vec3 point, SoundEvent sound, float volume) {
        playAt(point, sound, volume, 1.0F);
    }

    void playAt(Vec3 point, SoundEvent sound, float volume, float pitch) {
        if (!level().isClientSide && !isSilent())
            level().playSound(null, point.x, point.y, point.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state) {
    }

    @Override
    protected void tickDeath() {
        updateGate(true);
        setDeltaMovement(Vec3.ZERO);
        if (deathTime==0) playAt(deathCenter(), StarFantasyBossSoundRegistry.GRADER_DEATH.get(), SOUND_VOLUME);
        if (++deathTime >= DEATH_ANIMATION_TICKS && !level().isClientSide && !isRemoved()) {
            bossEvent.removeAllPlayers();
            playAt(deathCenter(), StarFantasyLibrarySoundRegistry.DEATH_EXPLOSION.get(), SOUND_VOLUME);
            level().broadcastEntityEvent(this, EntityEvent.POOF);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && arena != null && !Boolean.TRUE.equals(gateOpen)) arena.reopenAfterRemoval();
        super.remove(reason);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == EntityEvent.POOF && level().isClientSide) {
            BossDeathExplosion.spawnSphere(level(), deathCenter(), ParticleTypes.FLAME);
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        if (move()==GraderMove.DESTROY_MOVE) return super.getBoundingBoxForCulling().inflate(128);
        if (!energyVisuals().isEmpty()) return super.getBoundingBoxForCulling().inflate(96);
        if (move()==GraderMove.DESTROY_ENHANCE
                || move()==GraderMove.DESTROY_MOVEATK || move()==GraderMove.DESTROY_DASH)
            return super.getBoundingBoxForCulling().inflate(36);
        if (move().tracking()) return super.getBoundingBoxForCulling().inflate(68);
        if (move()==GraderMove.ARM || move()==GraderMove.SWIPE) return super.getBoundingBoxForCulling().inflate(48);
        if (move()!=GraderMove.IDLE) return super.getBoundingBoxForCulling().inflate(10);
        return super.getBoundingBoxForCulling().inflate(isDeadOrDying() ? 9.0D : 1.5D * SCALE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RuinGraderEntity>(this, "body", 0, animation -> {
            State current = state();
            if (!isDeadOrDying() && move()!=GraderMove.IDLE)
                return animation.setAndContinue(move().animation(moveAge(),dashStop()));
            if (current==State.ACTIVE && animation.isMoving() && !isDeadOrDying())
                return animation.setAndContinue(State.RETURNING.animation);
            if (current == State.RETURNING && !animation.isMoving()) current = State.ACTIVE;
            return animation.setAndContinue(isDeadOrDying() ? DEATH : current.animation);
        }) {
            private long lastStart=Long.MIN_VALUE;
            private int lastPhase=-1;

            @Override
            protected double adjustTick(double tick) {
                boolean starting = shouldResetTick && getAnimationState() == AnimationController.State.RUNNING;
                double elapsed = super.adjustTick(tick);
                if (getAnimationState()!=AnimationController.State.RUNNING) return elapsed;
                if (!isDeadOrDying() && move()!=GraderMove.IDLE) {
                    int age=moveAge(), phase=move().phaseStart(age,dashStop());
                    long start=entityData.get(MOVE_START);
                    if (starting && (start!=lastStart || phase!=lastPhase)) {
                        lastStart=start;
                        lastPhase=phase;
                        elapsed=age-phase;
                        if (currentAnimation!=null && currentAnimation.animation().length()>0
                                && move().isLoop(phase))
                            elapsed%=currentAnimation.animation().length();
                        tickOffset-=elapsed;
                    }
                    if (move()==GraderMove.DESTROY_MOVE && phase==41 && currentAnimation!=null
                            && currentAnimation.animation().name().equals("destroy_move_loop"))
                        return ((age-41)%45+(tick-Math.floor(tick))) * (currentAnimation.animation().length()/45);
                    return move().clipTick(elapsed);
                }
                if (starting && !isDeadOrDying() && (state() == RuinGraderEntity.State.LOWERING
                        || state() == RuinGraderEntity.State.WAKING)) {
                    long offset = Math.max(0L, level().getGameTime() - entityData.get(STATE_START));
                    tickOffset -= offset;
                    return offset;
                }
                return elapsed;
            }
        });
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }
}
