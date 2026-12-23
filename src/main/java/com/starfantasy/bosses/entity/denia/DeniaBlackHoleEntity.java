package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.particle.WarningColor;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaBlackHoleEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_STATE_START_GAME_TIME =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_SEED =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> DATA_LAUNCH_PATH =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> DATA_COLLAPSE_START_TICK =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTIVE_TICKS =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_DISSIPATE_START_SCALE =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(DeniaBlackHoleEntity.class, EntityDataSerializers.INT);

    public static final int STATE_CHARGING = 0;
    public static final int STATE_FLYING = 1;
    public static final int STATE_ACTIVE = 2;
    public static final int STATE_EXPLODING = 3;
    public static final int STATE_DISSIPATING = 4;
    public static final int CHARGE_TICKS = 42;
    public static final int FLIGHT_TICKS = 5;
    public static final int ACTIVE_TICKS = 60;
    public static final int EXPLOSION_VISUAL_TICKS = 10;
    public static final int INTERRUPT_DISSIPATE_TICKS = 20;
    public static final int COLLAPSE_START_TICK = 40;
    public static final int PULL_FADE_TICKS = 10;
    public static final int EXPLOSION_WARNING_TICKS = ACTIVE_TICKS - COLLAPSE_START_TICK;
    public static final float BASE_VISUAL_RADIUS = 1.0F;
    public static final float EXPLOSION_VISUAL_RADIUS = 10.0F;
    public static final int FALLING_STRIKE_FLIGHT_TICKS = 20;
    public static final int FALLING_STRIKE_GROW_TICKS = 10;
    public static final float FALLING_STRIKE_VISUAL_RADIUS = 1.5F;
    public static final int FINAL_ART_COLLAPSE_TICKS = 60;
    public static final float FINAL_ART_START_SCALE = 15.0F;
    public static final float FINAL_ART_EXPLOSION_SCALE = 30.0F;
    public static final float FINAL_ART_MAX_ALPHA = 0.5F;
    public static final float DOLL_EXPLOSION_SCALE = 15.0F;
    public static final int ANGRY_IMPACT_TICKS = CHARGE_TICKS + FLIGHT_TICKS;
    public static final int ANGRY_SHRINK_TICKS = 40;
    public static final float ANGRY_CHARGE_SCALE = 5.0F;
    public static final float ANGRY_EXPLOSION_SCALE = 20.0F;

    private static final int VARIANT_STANDARD = 0;
    private static final int VARIANT_FALLING_STRIKE = 1;
    private static final int VARIANT_FINAL_ART_EXECUTION = 2;
    private static final int VARIANT_DOLL_EXPLOSION = 3;
    private static final int VARIANT_ANGRY_FINISHER = 4;

    private static final double GROUND_CENTER_OFFSET = 0.0D;
    private static final double PULL_RADIUS = 20.0D;
    private static final double PULL_SPEED_PER_TICK = 1.0D;
    private static final double EXPLOSION_RADIUS = 4.0D;
    private static final float EXPLOSION_DAMAGE = 15.0F;
    private static final double ANGRY_IMPACT_RADIUS = 15.0D;
    private static final float ANGRY_IMPACT_DAMAGE = 40.0F;
    private static final double ANGRY_EXPLOSION_RADIUS = 22.5D;
    private static final float ANGRY_TRUE_KILL_DAMAGE = 1_000_000.0F;
    private static final String ANGRY_TRUE_KILL_REASON = "combo_angry_finisher";
    private static final float LONG_RANGE_SOUND_VOLUME = 2.0F;
    private static final float ANGRY_IMPACT_SOUND_VOLUME = 3.0F;
    private static final float ANGRY_EXPLOSION_SOUND_VOLUME = 5.0F;
    private static final double RENDER_DISTANCE = 128.0D;

    private UUID ownerUuid;
    private UUID targetUuid;
    private int attackInstanceId;
    private Vec3 launchStart = Vec3.ZERO;
    private Vec3 launchEnd = Vec3.ZERO;
    private boolean collapseWarningSpawned;

    public DeniaBlackHoleEntity(EntityType<? extends DeniaBlackHoleEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaBlackHoleEntity spawnCharging(ServerLevel level, DeniaEntity owner,
                                                      LivingEntity target, Vec3 position) {
        return spawnCharging(level, owner, target, position, COLLAPSE_START_TICK, ACTIVE_TICKS);
    }

    public static DeniaBlackHoleEntity spawnCharging(ServerLevel level, DeniaEntity owner,
                                                      LivingEntity target, Vec3 position,
                                                      int collapseStartTick, int activeTicks) {
        if (owner == null || target == null || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }
        DeniaBlackHoleEntity blackHole = new DeniaBlackHoleEntity(
                StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(), level);
        blackHole.ownerUuid = owner.getUUID();
        blackHole.attackInstanceId = owner.currentAttackInstanceId();
        blackHole.targetUuid = target.getUUID();
        blackHole.setPos(position);
        blackHole.entityData.set(DATA_STATE, STATE_CHARGING);
        blackHole.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        blackHole.entityData.set(DATA_SEED, level.random.nextInt());
        int safeCollapseStartTick = Math.max(1, collapseStartTick);
        blackHole.entityData.set(DATA_COLLAPSE_START_TICK, safeCollapseStartTick);
        blackHole.entityData.set(DATA_ACTIVE_TICKS, Math.max(safeCollapseStartTick + 1, activeTicks));
        level.addFreshEntity(blackHole);
        level.playSound(null, position.x, position.y, position.z,
                StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_SUMMON.get(), SoundSource.HOSTILE,
                LONG_RANGE_SOUND_VOLUME, 1.0F);
        return blackHole;
    }

    public static DeniaBlackHoleEntity spawnFallingStrike(ServerLevel level, DeniaEntity owner,
                                                           Vec3 groundCenter, double spawnHeight) {
        if (owner == null || groundCenter == null || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }

        DeniaBlackHoleEntity blackHole = new DeniaBlackHoleEntity(
                StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(), level);
        blackHole.ownerUuid = owner.getUUID();
        blackHole.attackInstanceId = owner.currentAttackInstanceId();
        blackHole.launchEnd = groundCenter.add(0.0D, GROUND_CENTER_OFFSET, 0.0D);
        blackHole.launchStart = blackHole.launchEnd.add(0.0D, Math.max(0.0D, spawnHeight), 0.0D);
        blackHole.setPos(blackHole.launchStart);
        blackHole.entityData.set(DATA_VARIANT, VARIANT_FALLING_STRIKE);
        blackHole.entityData.set(DATA_STATE, STATE_FLYING);
        blackHole.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        blackHole.entityData.set(DATA_SEED, level.random.nextInt());
        blackHole.syncLaunchPath();
        level.addFreshEntity(blackHole);
        return blackHole;
    }

    public static DeniaBlackHoleEntity spawnFinalArtExecution(
            ServerLevel level, DeniaEntity owner, Vec3 position) {
        if (owner == null || position == null || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }
        DeniaBlackHoleEntity blackHole = new DeniaBlackHoleEntity(
                StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(), level);
        blackHole.ownerUuid = owner.getUUID();
        blackHole.attackInstanceId = owner.currentAttackInstanceId();
        blackHole.launchStart = position;
        blackHole.launchEnd = position;
        blackHole.setPos(position);
        blackHole.entityData.set(DATA_VARIANT, VARIANT_FINAL_ART_EXECUTION);
        blackHole.entityData.set(DATA_STATE, STATE_ACTIVE);
        blackHole.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        blackHole.entityData.set(DATA_SEED, level.random.nextInt());
        blackHole.syncLaunchPath();
        level.addFreshEntity(blackHole);
        return blackHole;
    }

    public static DeniaBlackHoleEntity spawnFinalArtExplosionVisual(
            ServerLevel level, DeniaEntity owner, Vec3 position) {
        if (owner == null || position == null || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }
        DeniaBlackHoleEntity blackHole = new DeniaBlackHoleEntity(
                StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(), level);
        blackHole.ownerUuid = owner.getUUID();
        blackHole.attackInstanceId = owner.currentAttackInstanceId();
        blackHole.launchStart = position;
        blackHole.launchEnd = position;
        blackHole.setPos(position);
        blackHole.entityData.set(DATA_VARIANT, VARIANT_FINAL_ART_EXECUTION);
        blackHole.entityData.set(DATA_STATE, STATE_EXPLODING);
        blackHole.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        blackHole.entityData.set(DATA_SEED, level.random.nextInt());
        blackHole.syncLaunchPath();
        level.addFreshEntity(blackHole);
        return blackHole;
    }

    public static DeniaBlackHoleEntity spawnDollExplosionVisual(ServerLevel level, Vec3 position) {
        if (position == null) {
            return null;
        }
        DeniaBlackHoleEntity blackHole = new DeniaBlackHoleEntity(
                StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(), level);
        blackHole.launchStart = position;
        blackHole.launchEnd = position;
        blackHole.setPos(position);
        blackHole.entityData.set(DATA_VARIANT, VARIANT_DOLL_EXPLOSION);
        blackHole.entityData.set(DATA_STATE, STATE_EXPLODING);
        blackHole.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        blackHole.entityData.set(DATA_SEED, level.random.nextInt());
        blackHole.syncLaunchPath();
        level.addFreshEntity(blackHole);
        return blackHole;
    }

    public static DeniaBlackHoleEntity spawnAngryFinisher(
            ServerLevel level, DeniaEntity owner, LivingEntity target, Vec3 position) {
        if (owner == null || target == null || position == null
                || !owner.isAlive() || owner.isRemoved() || !target.isAlive() || target.isRemoved()) {
            return null;
        }

        DeniaBlackHoleEntity blackHole = new DeniaBlackHoleEntity(
                StarFantasyBossEntityRegistry.DENIA_BLACK_HOLE.get(), level);
        blackHole.ownerUuid = owner.getUUID();
        blackHole.attackInstanceId = owner.currentAttackInstanceId();
        blackHole.targetUuid = target.getUUID();
        blackHole.launchStart = position;
        Vec3 home = owner.arenaHomePosition();
        blackHole.launchEnd = blackHole.groundedPosition(home, home.y + 8.0D)
                .add(0.0D, GROUND_CENTER_OFFSET, 0.0D);
        blackHole.setPos(position);
        blackHole.entityData.set(DATA_VARIANT, VARIANT_ANGRY_FINISHER);
        blackHole.entityData.set(DATA_STATE, STATE_CHARGING);
        blackHole.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        blackHole.entityData.set(DATA_SEED, level.random.nextInt());
        blackHole.syncLaunchPath();
        level.addFreshEntity(blackHole);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                blackHole,
                blackHole.launchEnd,
                ANGRY_IMPACT_TICKS,
                ANGRY_IMPACT_RADIUS,
                WarningColor.RED);
        level.playSound(null, position.x, position.y, position.z,
                StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_SUMMON.get(), SoundSource.HOSTILE,
                LONG_RANGE_SOUND_VOLUME, 1.0F);
        level.playSound(null, blackHole.launchEnd.x, blackHole.launchEnd.y, blackHole.launchEnd.z,
                StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_LOOP.get(), SoundSource.HOSTILE,
                LONG_RANGE_SOUND_VOLUME, 1.0F);
        return blackHole;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STATE, STATE_CHARGING);
        this.entityData.define(DATA_STATE_START_GAME_TIME, 0L);
        this.entityData.define(DATA_SEED, 0);
        this.entityData.define(DATA_LAUNCH_PATH, new CompoundTag());
        this.entityData.define(DATA_COLLAPSE_START_TICK, COLLAPSE_START_TICK);
        this.entityData.define(DATA_ACTIVE_TICKS, ACTIVE_TICKS);
        this.entityData.define(DATA_DISSIPATE_START_SCALE, 1.0F);
        this.entityData.define(DATA_VARIANT, VARIANT_STANDARD);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);

        if (this.level().isClientSide) {
            return;
        }

        if (this.isDollExplosion()) {
            if (this.state() == STATE_EXPLODING) {
                this.tickExploding();
            } else {
                this.discard();
            }
            return;
        }

        DeniaEntity owner = this.liveOwner();
        if (owner == null) {
            this.discard();
            return;
        }
        if (owner.isAttackInstanceInterrupted(this.attackInstanceId)
                && this.state() != STATE_DISSIPATING
                && !(this.isFinalArtExecution() && this.state() == STATE_EXPLODING)) {
            this.beginInterruptedDissipation(owner);
        }

        switch (this.state()) {
            case STATE_CHARGING -> this.tickCharging();
            case STATE_FLYING -> this.tickFlying(owner);
            case STATE_ACTIVE -> this.tickActive(owner);
            case STATE_EXPLODING -> this.tickExploding();
            case STATE_DISSIPATING -> this.tickDissipating();
            default -> this.discard();
        }
    }

    private void tickCharging() {
        if (this.stateAgeTicks(0.0F) < CHARGE_TICKS) {
            return;
        }

        if (this.isAngryFinisher()) {
            this.launchStart = this.position();
            this.syncLaunchPath();
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    StarFantasyBossSoundRegistry.DENIA_ATTACK_CLAW.get(), SoundSource.HOSTILE,
                    LONG_RANGE_SOUND_VOLUME, 0.92F + this.random.nextFloat() * 0.16F);
            this.changeState(STATE_FLYING);
            return;
        }

        LivingEntity target = this.targetEntity();
        Vec3 desired = target != null
                ? new Vec3(target.getX(), target.getY(), target.getZ())
                : this.position();
        double scanStartY = target != null ? target.getY() + 8.0D : this.getY() + 8.0D;
        Vec3 ground = this.groundedPosition(desired, scanStartY);
        this.launchStart = this.position();
        this.launchEnd = ground.add(0.0D, GROUND_CENTER_OFFSET, 0.0D);
        this.syncLaunchPath();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                StarFantasyBossSoundRegistry.DENIA_ATTACK_CLAW.get(), SoundSource.HOSTILE,
                LONG_RANGE_SOUND_VOLUME, 0.92F + this.random.nextFloat() * 0.16F);
        this.changeState(STATE_FLYING);
    }

    private void tickFlying(DeniaEntity owner) {
        int flightTicks = this.isFallingStrike() ? FALLING_STRIKE_FLIGHT_TICKS : FLIGHT_TICKS;
        float progress = Mth.clamp(this.stateAgeTicks(0.0F) / flightTicks, 0.0F, 1.0F);
        Vec3 position = this.launchStart.lerp(this.launchEnd, progress);
        this.setPos(position);
        this.hasImpulse = true;
        if (progress >= 1.0F) {
            this.setPos(this.launchEnd);
            if (this.isFallingStrike()) {
                this.beginVisualExplosion();
                return;
            }
            if (this.isAngryFinisher()) {
                this.beginAngryImpact(owner);
                return;
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_LOOP.get(), SoundSource.HOSTILE,
                    LONG_RANGE_SOUND_VOLUME, 1.0F);
            this.changeState(STATE_ACTIVE);
        }
    }

    private void tickActive(DeniaEntity owner) {
        if (this.isFinalArtExecution()) {
            return;
        }
        int age = Mth.floor(this.stateAgeTicks(0.0F));
        if (this.isAngryFinisher()) {
            if (age >= ANGRY_SHRINK_TICKS) {
                this.beginAngryExplosion(owner);
            }
            return;
        }
        this.pullEntities(owner, this.pullStrength(age));
        int collapseStartTick = this.collapseStartTick();
        if (!this.collapseWarningSpawned && age >= collapseStartTick) {
            this.collapseWarningSpawned = true;
            StarFantasyVfx.purpleGroundWarningCircleOwned(
                    this, this.groundCenter(), this.explosionWarningTicks(), EXPLOSION_RADIUS);
        }
        if (age >= this.activeTicks()) {
            this.beginExplosion(owner);
        }
    }

    private void tickExploding() {
        if (this.stateAgeTicks(0.0F) >= EXPLOSION_VISUAL_TICKS) {
            this.discard();
        }
    }

    private void tickDissipating() {
        if (this.stateAgeTicks(0.0F) >= INTERRUPT_DISSIPATE_TICKS) {
            this.discard();
        }
    }

    private void beginInterruptedDissipation(DeniaEntity owner) {
        if (this.level().isClientSide || owner == null || this.ownerUuid == null
                || !this.ownerUuid.equals(owner.getUUID()) || this.state() == STATE_DISSIPATING) {
            return;
        }
        float startScale = Math.max(0.0F, this.visualScale(0.0F));
        this.launchStart = this.position();
        this.launchEnd = this.position();
        this.syncLaunchPath();
        this.entityData.set(DATA_DISSIPATE_START_SCALE, startScale);
        StarFantasyVfx.clearWarningsForOwner(this);
        this.changeState(STATE_DISSIPATING);
    }

    private float pullStrength(int activeAge) {
        int collapseStartTick = this.collapseStartTick();
        if (activeAge < collapseStartTick) {
            return 1.0F;
        }
        return Mth.clamp(1.0F - (activeAge - collapseStartTick) / (float) PULL_FADE_TICKS,
                0.0F, 1.0F);
    }

    private void pullEntities(DeniaEntity owner, float strength) {
        if (strength <= 0.0F) {
            return;
        }
        AABB area = this.getBoundingBox().inflate(PULL_RADIUS, 4.0D, PULL_RADIUS);
        double radiusSqr = PULL_RADIUS * PULL_RADIUS;
        for (LivingEntity target : this.level().getEntitiesOfClass(
                LivingEntity.class, area, owner::canAffectArenaEntity)) {
            Vec3 toCenter = new Vec3(this.getX() - target.getX(), 0.0D, this.getZ() - target.getZ());
            double distanceSqr = toCenter.lengthSqr();
            if (distanceSqr > radiusSqr) {
                continue;
            }
            if (distanceSqr <= 0.0225D) {
                target.setDeltaMovement(0.0D, target.getDeltaMovement().y, 0.0D);
            } else {
                double distance = Math.sqrt(distanceSqr);
                double pullDistance = Math.min(distance, PULL_SPEED_PER_TICK * strength);
                Vec3 pull = toCenter.scale(pullDistance / distance);
                target.setDeltaMovement(pull.x, target.getDeltaMovement().y, pull.z);
            }
            target.hurtMarked = true;
            target.hasImpulse = true;
        }
    }

    private void beginExplosion(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            this.discard();
            return;
        }

        Vec3 ground = this.groundCenter();
        AABB damageArea = new AABB(
                ground.x - EXPLOSION_RADIUS, ground.y - EXPLOSION_RADIUS, ground.z - EXPLOSION_RADIUS,
                ground.x + EXPLOSION_RADIUS, ground.y + EXPLOSION_RADIUS, ground.z + EXPLOSION_RADIUS);
        double radiusSqr = EXPLOSION_RADIUS * EXPLOSION_RADIUS;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, damageArea,
                owner::canDamageWithAttack)) {
            if (target.position().distanceToSqr(ground) > radiusSqr) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(
                    target, owner.damageSources().fellOutOfWorld(), owner.scaledDamage(EXPLOSION_DAMAGE));
        }
        this.beginVisualExplosion();
    }

    private void beginAngryImpact(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            this.discard();
            return;
        }

        Vec3 ground = this.groundCenter();
        this.damageMagicCircle(level, owner, ground, ANGRY_IMPACT_RADIUS, ANGRY_IMPACT_DAMAGE);
        StarFantasyVfx.slamShockwave(owner, ground, ANGRY_IMPACT_RADIUS * 1.5D);
        DeniaSlamEchoEntity.spawn(owner, ground, ANGRY_IMPACT_RADIUS);
        StarFantasyVfx.stomp(owner, ground, ANGRY_IMPACT_SOUND_VOLUME,
                0.94F + this.random.nextFloat() * 0.12F);
        level.playSound(null, ground.x, ground.y, ground.z,
                StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_HIT.get(), SoundSource.HOSTILE,
                ANGRY_IMPACT_SOUND_VOLUME, 1.0F);
        this.changeState(STATE_ACTIVE);
        StarFantasyVfx.groundWarningCircleOwnedStatic(
                this,
                ground,
                ANGRY_SHRINK_TICKS,
                ANGRY_EXPLOSION_RADIUS,
                WarningColor.PURPLE);
    }

    private void beginAngryExplosion(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            this.discard();
            return;
        }
        this.executeTargetsInCircle(
                level, owner, this.groundCenter(), ANGRY_EXPLOSION_RADIUS);
        this.beginVisualExplosion();
    }

    private void executeTargetsInCircle(ServerLevel level, DeniaEntity owner, Vec3 center,
                                         double radius) {
        AABB area = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        double radiusSqr = radius * radius;
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, area, owner::canDamageWithAttack)) {
            double dx = target.getX() - center.x;
            double dz = target.getZ() - center.z;
            if (dx * dx + dz * dz <= radiusSqr) {
                owner.executeAttackTarget(
                        target, ANGRY_TRUE_KILL_DAMAGE, ANGRY_TRUE_KILL_REASON);
            }
        }
    }

    private void damageMagicCircle(ServerLevel level, DeniaEntity owner, Vec3 center,
                                   double radius, float damage) {
        AABB area = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        double radiusSqr = radius * radius;
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, area, owner::canDamageWithAttack)) {
            double dx = target.getX() - center.x;
            double dz = target.getZ() - center.z;
            if (dx * dx + dz * dz > radiusSqr) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(
                    target, owner.damageSources().indirectMagic(this, owner), owner.scaledDamage(damage));
        }
    }

    private void beginVisualExplosion() {
        if (!(this.level() instanceof ServerLevel level)) {
            this.discard();
            return;
        }
        Vec3 ground = this.groundCenter();
        level.playSound(null, ground.x, ground.y, ground.z,
                StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_HIT.get(), SoundSource.HOSTILE,
                this.isAngryFinisher() ? ANGRY_EXPLOSION_SOUND_VOLUME : LONG_RANGE_SOUND_VOLUME, 1.0F);
        StarFantasyVfx.clearWarningsForOwner(this);
        this.changeState(STATE_EXPLODING);
    }

    public void beginFinalArtExplosion() {
        if (!this.level().isClientSide && this.isFinalArtExecution() && this.state() == STATE_ACTIVE) {
            this.changeState(STATE_EXPLODING);
        }
    }

    private void changeState(int state) {
        this.entityData.set(DATA_STATE, state);
        this.entityData.set(DATA_STATE_START_GAME_TIME, this.level().getGameTime());
        this.collapseWarningSpawned = false;
    }

    private Vec3 groundedPosition(Vec3 desired, double startY) {
        int x = Mth.floor(desired.x);
        int z = Mth.floor(desired.z);
        int maxY = Math.min(this.level().getMaxBuildHeight() - 2, Mth.floor(startY));
        int minY = this.level().getMinBuildHeight() + 1;
        for (int y = maxY; y >= minY; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos below = feet.below();
            if (this.level().getBlockState(below).isFaceSturdy(this.level(), below, Direction.UP)
                    && !this.level().getBlockState(feet).blocksMotion()) {
                return new Vec3(desired.x, y, desired.z);
            }
        }
        return new Vec3(desired.x, Mth.clamp(startY, minY, this.level().getMaxBuildHeight() - 2.0D), desired.z);
    }

    private DeniaEntity liveOwner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(this.ownerUuid);
        return entity instanceof DeniaEntity denia && denia.isAlive() && !denia.isRemoved() ? denia : null;
    }

    private LivingEntity targetEntity() {
        if (this.targetUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(this.targetUuid);
        return entity instanceof LivingEntity living && living.isAlive() && !living.isRemoved() ? living : null;
    }

    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    public boolean isFinalArtExplosion() {
        return state() == STATE_EXPLODING && (isFinalArtExecution() || isDollExplosion());
    }

    public int visualSeed() {
        return this.entityData.get(DATA_SEED);
    }

    public boolean hasGravityLens() {
        return this.entityData.get(DATA_VARIANT) == VARIANT_STANDARD || this.isAngryFinisher();
    }

    public float stateAgeTicks(float partialTick) {
        long elapsed = this.level().getGameTime() - this.entityData.get(DATA_STATE_START_GAME_TIME);
        return Math.max(0.0F, elapsed + partialTick);
    }

    public float visualScale(float partialTick) {
        float age = this.stateAgeTicks(partialTick);
        return switch (this.state()) {
            case STATE_CHARGING -> {
                float charge = smoothstep(Mth.clamp(age / CHARGE_TICKS, 0.0F, 1.0F));
                yield this.isAngryFinisher() ? ANGRY_CHARGE_SCALE * charge : charge;
            }
            case STATE_FLYING -> this.isFallingStrike()
                    ? FALLING_STRIKE_VISUAL_RADIUS
                    * smoothstep(Mth.clamp(age / FALLING_STRIKE_GROW_TICKS, 0.0F, 1.0F))
                    : this.isAngryFinisher() ? ANGRY_CHARGE_SCALE : 1.0F;
            case STATE_ACTIVE -> {
                if (this.isFinalArtExecution()) {
                    float progress = Mth.clamp(age / FINAL_ART_COLLAPSE_TICKS, 0.0F, 1.0F);
                    yield FINAL_ART_START_SCALE * (1.0F - smoothstep(progress));
                }
                if (this.isAngryFinisher()) {
                    float progress = Mth.clamp(age / ANGRY_SHRINK_TICKS, 0.0F, 1.0F);
                    yield ANGRY_CHARGE_SCALE * (1.0F - smoothstep(progress));
                }
                float pulse = 0.9F + Mth.cos(age * Mth.TWO_PI / 10.0F) * 0.3F;
                int collapseStartTick = this.collapseStartTick();
                int activeTicks = this.activeTicks();
                float collapse = age < collapseStartTick
                        ? 1.0F
                        : Mth.clamp(1.0F - (age - collapseStartTick)
                        / Math.max(1.0F, activeTicks - collapseStartTick), 0.0F, 1.0F);
                yield pulse * collapse;
            }
            case STATE_EXPLODING -> {
                float progress = Mth.clamp(age / EXPLOSION_VISUAL_TICKS, 0.0F, 1.0F);
                float fastExpansion = 1.0F - (float) Math.pow(1.0F - progress, 3.0D);
                if (this.isFinalArtExecution()) {
                    yield FINAL_ART_EXPLOSION_SCALE * fastExpansion;
                }
                if (this.isDollExplosion()) {
                    yield DOLL_EXPLOSION_SCALE * fastExpansion;
                }
                if (this.isAngryFinisher()) {
                    yield ANGRY_EXPLOSION_SCALE * fastExpansion;
                }
                float startRadius = this.isFallingStrike() ? FALLING_STRIKE_VISUAL_RADIUS : 0.0F;
                yield (startRadius + fastExpansion * (EXPLOSION_VISUAL_RADIUS - startRadius))
                        / BASE_VISUAL_RADIUS;
            }
            case STATE_DISSIPATING -> {
                float progress = smoothstep(Mth.clamp(age / INTERRUPT_DISSIPATE_TICKS, 0.0F, 1.0F));
                yield this.entityData.get(DATA_DISSIPATE_START_SCALE) * (1.0F - progress);
            }
            default -> 1.0F;
        };
    }

    public float visualAlpha(float partialTick) {
        if (this.isFinalArtExecution()) {
            float age = this.stateAgeTicks(partialTick);
            if (this.state() == STATE_ACTIVE) {
                return FINAL_ART_MAX_ALPHA * Mth.clamp(age / 10.0F, 0.0F, 1.0F);
            }
            if (this.state() == STATE_EXPLODING) {
                return FINAL_ART_MAX_ALPHA
                        * Mth.clamp(1.0F - age / EXPLOSION_VISUAL_TICKS, 0.0F, 1.0F);
            }
        }
        if (this.state() != STATE_EXPLODING) {
            return 1.0F;
        }
        return Mth.clamp(1.0F - this.stateAgeTicks(partialTick) / EXPLOSION_VISUAL_TICKS,
                0.0F, 1.0F);
    }

    public Vec3 visualCenter(float partialTick) {
        if (this.state() == STATE_FLYING) {
            int flightTicks = this.isFallingStrike() ? FALLING_STRIKE_FLIGHT_TICKS : FLIGHT_TICKS;
            float progress = Mth.clamp(this.stateAgeTicks(partialTick) / flightTicks, 0.0F, 1.0F);
            return this.syncedLaunchStart().lerp(this.syncedLaunchEnd(), progress);
        }
        if (this.state() == STATE_ACTIVE || this.state() == STATE_EXPLODING
                || this.state() == STATE_DISSIPATING) {
            return this.syncedLaunchEnd();
        }
        return this.getPosition(partialTick);
    }

    private void syncLaunchPath() {
        CompoundTag path = new CompoundTag();
        path.putDouble("StartX", this.launchStart.x);
        path.putDouble("StartY", this.launchStart.y);
        path.putDouble("StartZ", this.launchStart.z);
        path.putDouble("EndX", this.launchEnd.x);
        path.putDouble("EndY", this.launchEnd.y);
        path.putDouble("EndZ", this.launchEnd.z);
        this.entityData.set(DATA_LAUNCH_PATH, path);
    }

    private Vec3 syncedLaunchStart() {
        CompoundTag path = this.entityData.get(DATA_LAUNCH_PATH);
        return new Vec3(path.getDouble("StartX"), path.getDouble("StartY"), path.getDouble("StartZ"));
    }

    private Vec3 syncedLaunchEnd() {
        CompoundTag path = this.entityData.get(DATA_LAUNCH_PATH);
        return new Vec3(path.getDouble("EndX"), path.getDouble("EndY"), path.getDouble("EndZ"));
    }

    private Vec3 groundCenter() {
        return this.position().subtract(0.0D, GROUND_CENTER_OFFSET, 0.0D);
    }

    private int collapseStartTick() {
        return Math.max(1, this.entityData.get(DATA_COLLAPSE_START_TICK));
    }

    private int activeTicks() {
        return Math.max(this.collapseStartTick() + 1, this.entityData.get(DATA_ACTIVE_TICKS));
    }

    private int explosionWarningTicks() {
        return Math.max(1, this.activeTicks() - this.collapseStartTick());
    }

    private boolean isFallingStrike() {
        return this.entityData.get(DATA_VARIANT) == VARIANT_FALLING_STRIKE;
    }

    private boolean isFinalArtExecution() {
        return this.entityData.get(DATA_VARIANT) == VARIANT_FINAL_ART_EXECUTION;
    }

    private boolean isDollExplosion() {
        return this.entityData.get(DATA_VARIANT) == VARIANT_DOLL_EXPLOSION;
    }

    private boolean isAngryFinisher() {
        return this.entityData.get(DATA_VARIANT) == VARIANT_ANGRY_FINISHER;
    }

    private static float smoothstep(float value) {
        float clamped = Mth.clamp(value, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(
                Math.max(EXPLOSION_VISUAL_RADIUS, FINAL_ART_EXPLOSION_SCALE) + 2.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        if (tag.hasUUID("Target")) {
            this.targetUuid = tag.getUUID("Target");
        }
        this.launchStart = new Vec3(tag.getDouble("LaunchStartX"), tag.getDouble("LaunchStartY"),
                tag.getDouble("LaunchStartZ"));
        this.launchEnd = new Vec3(tag.getDouble("LaunchEndX"), tag.getDouble("LaunchEndY"),
                tag.getDouble("LaunchEndZ"));
        this.attackInstanceId = tag.getInt("AttackInstanceId");
        this.entityData.set(DATA_VARIANT, tag.getInt("Variant"));
        this.syncLaunchPath();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        if (this.targetUuid != null) {
            tag.putUUID("Target", this.targetUuid);
        }
        tag.putDouble("LaunchStartX", this.launchStart.x);
        tag.putDouble("LaunchStartY", this.launchStart.y);
        tag.putDouble("LaunchStartZ", this.launchStart.z);
        tag.putDouble("LaunchEndX", this.launchEnd.x);
        tag.putDouble("LaunchEndY", this.launchEnd.y);
        tag.putDouble("LaunchEndZ", this.launchEnd.z);
        tag.putInt("AttackInstanceId", this.attackInstanceId);
        tag.putInt("Variant", this.entityData.get(DATA_VARIANT));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
