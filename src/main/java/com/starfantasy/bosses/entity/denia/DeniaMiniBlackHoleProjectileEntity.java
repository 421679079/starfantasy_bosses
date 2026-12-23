package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyStarArrowVisual;
import com.starfantasy.library.vfx.StarFantasyVfx;
import java.util.UUID;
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

public final class DeniaMiniBlackHoleProjectileEntity extends Entity
        implements StarFantasyStarArrowVisual {
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(DeniaMiniBlackHoleProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> DATA_STATE_START_GAME_TIME =
            SynchedEntityData.defineId(DeniaMiniBlackHoleProjectileEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_SEED =
            SynchedEntityData.defineId(DeniaMiniBlackHoleProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> DATA_ENDPOINT =
            SynchedEntityData.defineId(DeniaMiniBlackHoleProjectileEntity.class,
                    EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> DATA_MOTION =
            SynchedEntityData.defineId(DeniaMiniBlackHoleProjectileEntity.class,
                    EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Integer> DATA_BEHAVIOR =
            SynchedEntityData.defineId(DeniaMiniBlackHoleProjectileEntity.class,
                    EntityDataSerializers.INT);

    private static final int STATE_FLYING = 0;
    private static final int STATE_EXPLODING = 1;
    private static final int BEHAVIOR_STANDARD = 0;
    private static final int BEHAVIOR_STAGED = 1;
    private static final int STEERING_TICKS = 10;
    private static final int MAX_FLIGHT_TICKS = 100;
    private static final int STAGED_DRIFT_TICKS = 20;
    private static final double STAGED_DRIFT_DISTANCE = 5.0D;
    private static final int STAGED_FLIGHT_TICKS = 10;
    public static final int EXPLOSION_TICKS = 10;
    public static final float FLIGHT_SCALE = 0.5F;
    private static final float STAGED_FLIGHT_SCALE = 0.35F;
    public static final float EXPLOSION_END_SCALE = 2.0F;
    public static final int TRAIL_COLOR = 0x5B3ED1;
    private static final double SPEED = 1.5D;
    private static final double EXPLOSION_RADIUS = 2.0D;
    private static final float EXPLOSION_DAMAGE = 10.0F;
    private static final int ENDPOINT_WARNING_LIFETIME_TICKS = 12000;
    private static final int TRAIL_POINTS = 22;
    private static final double TRAIL_RESET_DISTANCE_SQR = 64.0D;
    private static final double RENDER_DISTANCE = 128.0D;

    private UUID ownerUuid;
    private int attackInstanceId;
    private Vec3 stagedDirection = Vec3.ZERO;
    private int stagedLaunchTick;
    private int stagedFlightAge;
    private boolean stagedLaunched;
    private final double[] trailX = new double[TRAIL_POINTS];
    private final double[] trailY = new double[TRAIL_POINTS];
    private final double[] trailZ = new double[TRAIL_POINTS];
    private boolean trailInitialized;

    public DeniaMiniBlackHoleProjectileEntity(
            EntityType<? extends DeniaMiniBlackHoleProjectileEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaMiniBlackHoleProjectileEntity spawn(
            ServerLevel level, DeniaEntity owner, Vec3 position, Vec3 initialDirection,
            Vec3 endpoint, Vec3 warningCenter) {
        if (owner == null || position == null || endpoint == null || warningCenter == null
                || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }

        Vec3 direction = initialDirection == null ? Vec3.ZERO : initialDirection;
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = endpoint.subtract(position);
        }
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }

        DeniaMiniBlackHoleProjectileEntity projectile =
                new DeniaMiniBlackHoleProjectileEntity(
                        StarFantasyBossEntityRegistry.DENIA_MINI_BLACK_HOLE_PROJECTILE.get(), level);
        projectile.ownerUuid = owner.getUUID();
        projectile.attackInstanceId = owner.currentAttackInstanceId();
        projectile.setPos(position);
        projectile.setEndpoint(endpoint);
        projectile.setSyncedMotion(direction.normalize().scale(SPEED));
        projectile.entityData.set(DATA_STATE, STATE_FLYING);
        projectile.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        projectile.entityData.set(DATA_SEED, level.random.nextInt());
        projectile.resetTrail(position);
        level.addFreshEntity(projectile);
        StarFantasyVfx.purpleGroundWarningCircleOwnedStatic(
                projectile,
                warningCenter,
                ENDPOINT_WARNING_LIFETIME_TICKS,
                EXPLOSION_RADIUS);
        return projectile;
    }

    public static DeniaMiniBlackHoleProjectileEntity spawnStaged(
            ServerLevel level, DeniaEntity owner, Vec3 position, Vec3 initialDirection,
            int launchTick) {
        if (owner == null || position == null || !owner.isAlive() || owner.isRemoved()) {
            return null;
        }
        Vec3 direction = initialDirection == null ? Vec3.ZERO : initialDirection;
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = owner.getLookAngle();
        }
        direction = new Vec3(direction.x, 0.0D, direction.z);
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = new Vec3(0.0D, 0.0D, 1.0D);
        }

        DeniaMiniBlackHoleProjectileEntity projectile =
                new DeniaMiniBlackHoleProjectileEntity(
                        StarFantasyBossEntityRegistry.DENIA_MINI_BLACK_HOLE_PROJECTILE.get(), level);
        projectile.ownerUuid = owner.getUUID();
        projectile.attackInstanceId = owner.currentAttackInstanceId();
        projectile.stagedDirection = direction.normalize();
        projectile.stagedLaunchTick = Math.max(STAGED_DRIFT_TICKS, launchTick);
        projectile.setPos(position);
        projectile.setEndpoint(position);
        projectile.setSyncedMotion(Vec3.ZERO);
        projectile.entityData.set(DATA_BEHAVIOR, BEHAVIOR_STAGED);
        projectile.entityData.set(DATA_STATE, STATE_FLYING);
        projectile.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        projectile.entityData.set(DATA_SEED, level.random.nextInt());
        projectile.resetTrail(position);
        level.addFreshEntity(projectile);
        return projectile;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STATE, STATE_FLYING);
        this.entityData.define(DATA_STATE_START_GAME_TIME, 0L);
        this.entityData.define(DATA_SEED, 0);
        this.entityData.define(DATA_ENDPOINT, new CompoundTag());
        this.entityData.define(DATA_MOTION, new CompoundTag());
        this.entityData.define(DATA_BEHAVIOR, BEHAVIOR_STANDARD);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);

        if (this.isExploding()) {
            this.setDeltaMovement(Vec3.ZERO);
            if (this.level().isClientSide) {
                this.recordTrail();
            } else if (this.stateAgeTicks(0.0F) >= EXPLOSION_TICKS) {
                this.discard();
            }
            return;
        }

        if (this.level().isClientSide) {
            Vec3 motion = this.syncedMotion();
            this.setDeltaMovement(motion);
            this.setPos(this.position().add(motion));
            this.recordTrail();
            return;
        }

        DeniaEntity owner = this.liveOwner();
        if (owner == null || owner.isAttackInstanceInterrupted(this.attackInstanceId)
                || this.tickCount > MAX_FLIGHT_TICKS) {
            StarFantasyVfx.clearWarningsForOwner(this);
            this.discard();
            return;
        }

        if (this.entityData.get(DATA_BEHAVIOR) == BEHAVIOR_STAGED) {
            this.tickStaged(owner);
            return;
        }

        Vec3 endpoint = this.endpoint();
        Vec3 toEndpoint = endpoint.subtract(this.position());
        Vec3 currentDirection = this.syncedMotion();
        if (currentDirection.lengthSqr() <= 1.0E-6D) {
            currentDirection = toEndpoint.normalize();
        } else {
            currentDirection = currentDirection.normalize();
        }
        if (this.tickCount <= STEERING_TICKS) {
            Vec3 desiredDirection = toEndpoint.normalize();
            double turnFactor = 1.0D / Math.max(1, STEERING_TICKS - this.tickCount + 1);
            currentDirection = currentDirection.scale(1.0D - turnFactor)
                    .add(desiredDirection.scale(turnFactor));
            if (currentDirection.lengthSqr() <= 1.0E-6D) {
                currentDirection = desiredDirection;
            } else {
                currentDirection = currentDirection.normalize();
            }
        }

        Vec3 motion = currentDirection.scale(SPEED);
        if (toEndpoint.lengthSqr() <= SPEED * SPEED && motion.dot(toEndpoint) > 0.0D) {
            this.setPos(endpoint);
            this.beginExplosion(owner);
            return;
        }
        this.setSyncedMotion(motion);
        this.setPos(this.position().add(motion));
        this.setDeltaMovement(motion);
        this.hasImpulse = true;
    }

    private void tickStaged(DeniaEntity owner) {
        if (!this.stagedLaunched) {
            if (this.tickCount <= STAGED_DRIFT_TICKS) {
                double previousProgress = (this.tickCount - 1.0D) / STAGED_DRIFT_TICKS;
                double progress = this.tickCount / (double) STAGED_DRIFT_TICKS;
                double previousEase = 1.0D - (1.0D - previousProgress) * (1.0D - previousProgress);
                double ease = 1.0D - (1.0D - progress) * (1.0D - progress);
                Vec3 motion = this.stagedDirection.scale(
                        STAGED_DRIFT_DISTANCE * (ease - previousEase));
                this.setSyncedMotion(motion);
                this.setPos(this.position().add(motion));
                this.setDeltaMovement(motion);
                this.hasImpulse = true;
                return;
            }
            this.setSyncedMotion(Vec3.ZERO);
            this.setDeltaMovement(Vec3.ZERO);
            if (this.tickCount < this.stagedLaunchTick) {
                return;
            }

            LivingEntity target = owner.getTarget();
            if (target == null || !target.isAlive() || target.isRemoved()) {
                StarFantasyVfx.clearWarningsForOwner(this);
                this.discard();
                return;
            }
            Vec3 targetCenter = target.position();
            Vec3 endpoint = targetCenter.add(0.0D, 0.8D, 0.0D);
            this.setEndpoint(endpoint);
            this.stagedLaunched = true;
            this.stagedFlightAge = 0;
            StarFantasyVfx.purpleGroundWarningCircleOwnedStatic(
                    this,
                    targetCenter,
                    STAGED_FLIGHT_TICKS,
                    EXPLOSION_RADIUS);
            return;
        }

        this.stagedFlightAge++;
        Vec3 endpoint = this.endpoint();
        int remainingTicks = Math.max(1, STAGED_FLIGHT_TICKS - this.stagedFlightAge + 1);
        Vec3 motion = endpoint.subtract(this.position()).scale(1.0D / remainingTicks);
        this.setSyncedMotion(motion);
        this.setPos(this.position().add(motion));
        this.setDeltaMovement(motion);
        this.hasImpulse = true;
        if (this.stagedFlightAge >= STAGED_FLIGHT_TICKS) {
            this.setPos(endpoint);
            this.beginExplosion(owner);
        }
    }

    private void beginExplosion(DeniaEntity owner) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        this.setSyncedMotion(Vec3.ZERO);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_STATE, STATE_EXPLODING);
        this.entityData.set(DATA_STATE_START_GAME_TIME, level.getGameTime());
        StarFantasyVfx.clearWarningsForOwner(this);
        Vec3 center = this.position();
        AABB area = new AABB(center, center).inflate(EXPLOSION_RADIUS);
        double radiusSqr = EXPLOSION_RADIUS * EXPLOSION_RADIUS;
        for (LivingEntity target : level.getEntitiesOfClass(
                LivingEntity.class, area, owner::canDamageWithAttack)) {
            if (target.position().distanceToSqr(center) > radiusSqr) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(
                    target, owner.damageSources().fellOutOfWorld(), owner.scaledDamage(EXPLOSION_DAMAGE));
        }
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_HIT.get(), SoundSource.HOSTILE,
                1.5F, 1.08F);
    }

    private DeniaEntity liveOwner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(this.ownerUuid);
        return entity instanceof DeniaEntity denia && denia.isAlive() && !denia.isRemoved()
                ? denia : null;
    }

    public boolean isExploding() {
        return this.entityData.get(DATA_STATE) == STATE_EXPLODING;
    }

    public int visualSeed() {
        return this.entityData.get(DATA_SEED);
    }

    public float stateAgeTicks(float partialTick) {
        long elapsed = this.level().getGameTime() - this.entityData.get(DATA_STATE_START_GAME_TIME);
        return Math.max(0.0F, elapsed + partialTick);
    }

    public float visualScale(float partialTick) {
        float flightScale = this.flightScale();
        if (!this.isExploding()) {
            return flightScale;
        }
        float progress = Mth.clamp(this.stateAgeTicks(partialTick) / EXPLOSION_TICKS, 0.0F, 1.0F);
        float eased = 1.0F - (float) Math.pow(1.0F - progress, 3.0D);
        return Mth.lerp(eased, flightScale, EXPLOSION_END_SCALE);
    }

    private float flightScale() {
        return this.entityData.get(DATA_BEHAVIOR) == BEHAVIOR_STAGED
                ? STAGED_FLIGHT_SCALE
                : FLIGHT_SCALE;
    }

    public float visualAlpha(float partialTick) {
        return this.isExploding()
                ? Mth.clamp(1.0F - this.stateAgeTicks(partialTick) / EXPLOSION_TICKS, 0.0F, 1.0F)
                : 1.0F;
    }

    private Vec3 endpoint() {
        CompoundTag tag = this.entityData.get(DATA_ENDPOINT);
        return new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
    }

    private void setEndpoint(Vec3 endpoint) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("X", endpoint.x);
        tag.putDouble("Y", endpoint.y);
        tag.putDouble("Z", endpoint.z);
        this.entityData.set(DATA_ENDPOINT, tag);
    }

    private Vec3 syncedMotion() {
        CompoundTag tag = this.entityData.get(DATA_MOTION);
        return new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
    }

    private void setSyncedMotion(Vec3 motion) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("X", motion.x);
        tag.putDouble("Y", motion.y);
        tag.putDouble("Z", motion.z);
        this.entityData.set(DATA_MOTION, tag);
    }

    private void resetTrail(Vec3 position) {
        for (int i = 0; i < TRAIL_POINTS; i++) {
            this.trailX[i] = position.x;
            this.trailY[i] = position.y;
            this.trailZ[i] = position.z;
        }
        this.trailInitialized = true;
    }

    private void recordTrail() {
        Vec3 point = new Vec3(
                Mth.lerp(0.5D, this.xOld, this.getX()),
                Mth.lerp(0.5D, this.yOld, this.getY()),
                Mth.lerp(0.5D, this.zOld, this.getZ()));
        if (!this.trailInitialized
                || point.distanceToSqr(this.trailX[0], this.trailY[0], this.trailZ[0])
                > TRAIL_RESET_DISTANCE_SQR) {
            this.resetTrail(point);
            return;
        }
        for (int i = TRAIL_POINTS - 1; i > 0; i--) {
            this.trailX[i] = this.trailX[i - 1];
            this.trailY[i] = this.trailY[i - 1];
            this.trailZ[i] = this.trailZ[i - 1];
        }
        this.trailX[0] = point.x;
        this.trailY[0] = point.y;
        this.trailZ[0] = point.z;
    }

    @Override
    public int starFantasyStarArrowColor() {
        return TRAIL_COLOR;
    }

    @Override
    public int starFantasyStarArrowLifetime() {
        return MAX_FLIGHT_TICKS + EXPLOSION_TICKS;
    }

    @Override
    public float starFantasyStarArrowVisualScale() {
        return this.flightScale();
    }

    @Override
    public int starFantasyStarArrowTrailCount() {
        return TRAIL_POINTS;
    }

    @Override
    public Vec3 starFantasyStarArrowTrailPoint(int index) {
        if (!this.trailInitialized) {
            this.resetTrail(this.position());
        }
        int clamped = Mth.clamp(index, 0, TRAIL_POINTS - 1);
        if (clamped > 0) {
            return new Vec3(
                    (this.trailX[clamped] + this.trailX[clamped - 1]) * 0.5D,
                    (this.trailY[clamped] + this.trailY[clamped - 1]) * 0.5D,
                    (this.trailZ[clamped] + this.trailZ[clamped - 1]) * 0.5D);
        }
        return new Vec3(this.trailX[0], this.trailY[0], this.trailZ[0]);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.attackInstanceId = tag.getInt("AttackInstanceId");
        this.stagedDirection = new Vec3(
                tag.getDouble("StagedDirectionX"),
                tag.getDouble("StagedDirectionY"),
                tag.getDouble("StagedDirectionZ"));
        this.stagedLaunchTick = tag.getInt("StagedLaunchTick");
        this.stagedFlightAge = tag.getInt("StagedFlightAge");
        this.stagedLaunched = tag.getBoolean("StagedLaunched");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putInt("AttackInstanceId", this.attackInstanceId);
        tag.putDouble("StagedDirectionX", this.stagedDirection.x);
        tag.putDouble("StagedDirectionY", this.stagedDirection.y);
        tag.putDouble("StagedDirectionZ", this.stagedDirection.z);
        tag.putInt("StagedLaunchTick", this.stagedLaunchTick);
        tag.putInt("StagedFlightAge", this.stagedFlightAge);
        tag.putBoolean("StagedLaunched", this.stagedLaunched);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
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
        return this.getBoundingBox().inflate(32.0D);
    }
}
