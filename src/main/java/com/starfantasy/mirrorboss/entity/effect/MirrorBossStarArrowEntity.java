package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.library.vfx.StarFantasyStarArrowVisual;
import com.starfantasy.library.registry.StarFantasyLibraryParticleRegistry;
import com.starfantasy.mirrorboss.compat.slashblade.SlashBladeCompat;
import com.starfantasy.mirrorboss.config.MirrorBossSkillConfig;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MirrorBossStarArrowEntity extends Entity implements StarFantasyStarArrowVisual {
    private static final float BLOCK_IMPACT_EXPLOSION_SIZE = 3.0F;
    private static final double DEFAULT_BLOCK_IMPACT_DAMAGE_RADIUS = 1.0D;
    private static final int TRAIL_POINTS = 22;
    public static final int EXPLOSION_TRAIL_TICKS = 20;
    private static final double TRAIL_RESET_DISTANCE_SQR = 64.0D;
    private static final double CULLING_PADDING = 32.0D;
    private static final double MIN_RENDER_DISTANCE = 128.0D;
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(MirrorBossStarArrowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(MirrorBossStarArrowEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> VISUAL_SCALE =
            SynchedEntityData.defineId(MirrorBossStarArrowEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HITBOX_SIZE =
            SynchedEntityData.defineId(MirrorBossStarArrowEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> EXPLODED =
            SynchedEntityData.defineId(MirrorBossStarArrowEntity.class, EntityDataSerializers.BOOLEAN);

    private final Set<Integer> damagedTargetIds = new HashSet<>();
    private UUID ownerUuid;
    private double damage;
    private double speed;
    private int homingTicks;
    private Vec3 targetOffset = Vec3.ZERO;
    private String damageLabel = "combo_fly_star_arrow";
    private double blockImpactDamageRadius = DEFAULT_BLOCK_IMPACT_DAMAGE_RADIUS;
    private boolean starArrowCurveEnabled;
    private int starArrowCurveTrackingDelayTicks;
    private double starArrowCurveTurnFactor = 0.16D;
    private int starArrowCurveAccelerationTicks = 15;
    private double starArrowCurveTargetSpeed = 2.0D;
    private Vec3 starArrowCurveTargetPoint;
    private int starArrowCurveAccelerationStartTick = -1;
    private double starArrowCurveStartSpeed;
    private final double[] trailX = new double[TRAIL_POINTS];
    private final double[] trailY = new double[TRAIL_POINTS];
    private final double[] trailZ = new double[TRAIL_POINTS];
    private boolean trailInitialized;
    private int explosionTrailAge;

    public MirrorBossStarArrowEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossStarArrowEntity(Level level, MirrorBossEntity boss, Vec3 position, Vec3 direction,
                                     int color, float visualScale, float hitboxSize, double speed,
                                     int lifetime, int homingTicks, Vec3 targetOffset, double damage,
                                     String damageLabel) {
        this(MirrorBossEntityRegistry.STAR_ARROW.get(), level, boss, position, direction, color, visualScale,
                hitboxSize, speed, lifetime, homingTicks, targetOffset, damage, damageLabel);
    }

    protected MirrorBossStarArrowEntity(EntityType<?> type, Level level, LivingEntity boss, Vec3 position, Vec3 direction,
                                       int color, float visualScale, float hitboxSize, double speed,
                                       int lifetime, int homingTicks, Vec3 targetOffset, double damage, String damageLabel) {
        this(type, level);
        Vec3 normalized = direction.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : direction.normalize();
        this.ownerUuid = boss.getUUID();
        this.damage = Math.max(0.0D, damage);
        this.speed = Math.max(0.0D, speed);
        this.homingTicks = Math.max(0, homingTicks);
        this.targetOffset = targetOffset == null ? Vec3.ZERO : targetOffset;
        this.damageLabel = damageLabel == null || damageLabel.isBlank() ? "combo_fly_star_arrow" : damageLabel;
        this.entityData.set(COLOR, color & 0xFFFFFF);
        this.entityData.set(LIFETIME, Math.max(1, lifetime));
        this.entityData.set(VISUAL_SCALE, Math.max(0.1F, visualScale));
        this.entityData.set(HITBOX_SIZE, Math.max(0.1F, hitboxSize));
        this.setPos(position);
        this.resetTrail(position);
        Vec3 motion = normalized.scale(this.speed);
        this.setDeltaMovement(motion);
        this.updateRotationFromMotion(motion, true);
    }

    public MirrorBossStarArrowEntity configureStarArrowCurve(boolean enabled, int trackingDelayTicks,
                                                             double turnFactor, int accelerationTicks,
                                                             double targetSpeed) {
        this.starArrowCurveEnabled = enabled;
        this.starArrowCurveTrackingDelayTicks = Math.max(0, trackingDelayTicks);
        this.starArrowCurveTurnFactor = Mth.clamp(turnFactor, 0.0D, 1.0D);
        this.starArrowCurveAccelerationTicks = Math.max(0, accelerationTicks);
        this.starArrowCurveTargetSpeed = Math.max(0.0D, targetSpeed);
        this.starArrowCurveTargetPoint = null;
        this.starArrowCurveAccelerationStartTick = -1;
        this.starArrowCurveStartSpeed = 0.0D;
        return this;
    }

    public MirrorBossStarArrowEntity configureBlockImpactDamageRadius(double radius) {
        this.blockImpactDamageRadius = Math.max(0.0D, radius);
        return this;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(COLOR, 0xF3AE18);
        this.entityData.define(LIFETIME, 70);
        this.entityData.define(VISUAL_SCALE, 0.75F);
        this.entityData.define(HITBOX_SIZE, 0.65F);
        this.entityData.define(EXPLODED, false);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        if (this.isExploded()) {
            this.tickExplosionTrail();
            return;
        }
        if (this.tickCount >= this.getLifetime()) {
            if (!this.level().isClientSide()) this.discard();
            return;
        }

        Vec3 start = this.position();
        Vec3 motion = this.getDeltaMovement();
        if (!this.level().isClientSide() && this.starArrowCurveEnabled) {
            motion = this.updateStarArrowCurveMotion();
        } else if (!this.level().isClientSide() && this.tickCount <= this.homingTicks) {
            motion = this.updateHomingMotion();
        }
        if (motion.lengthSqr() < 1.0E-6D) {
            if (!this.level().isClientSide()) this.discard();
            return;
        }
        this.updateRotationFromMotion(motion, false);

        Vec3 end = start.add(motion);
        boolean hitBlock = false;
        if (!this.level().isClientSide()) {
            HitResult blockHit = this.level().clip(new ClipContext(
                    start,
                    end,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    this
            ));
            if (blockHit.getType() != HitResult.Type.MISS) {
                end = blockHit.getLocation();
                hitBlock = true;
            }
        }
        this.setPos(end);
        if (this.level().isClientSide()) {
            this.recordTrail();
        }
        if (hitBlock) {
            this.beginExplosionTrail(end);
            return;
        }
        this.hasImpulse = true;
    }

    private void beginExplosionTrail(Vec3 impact) {
        if (this.isExploded()) return;
        this.entityData.set(EXPLODED, true);
        this.explosionTrailAge = 0;
        this.setDeltaMovement(Vec3.ZERO);
        this.hasImpulse = true;
        this.playBlockImpactEffects(impact);
    }

    private void tickExplosionTrail() {
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level().isClientSide()) this.recordTrail();
        if (++this.explosionTrailAge >= EXPLOSION_TRAIL_TICKS && !this.level().isClientSide()) {
            this.discard();
        }
    }

    public boolean isExploded() {
        return this.entityData.get(EXPLODED);
    }

    public int getExplosionTrailAge() {
        return this.explosionTrailAge;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (EXPLODED.equals(key) && this.isExploded() && this.level().isClientSide()) {
            this.explosionTrailAge = 0;
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    protected float blockImpactExplosionSize() { return BLOCK_IMPACT_EXPLOSION_SIZE; }
    protected float blockImpactSoundVolume() { return 1.4F; }

    private void playBlockImpactEffects(Vec3 position) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(StarFantasyLibraryParticleRegistry.SWORD_EXPLOSION.get(),
                position.x, position.y, position.z,
                0,
                this.blockImpactExplosionSize(), 0.0D, 0.0D,
                1.0D);
        serverLevel.playSound(null, position.x, position.y, position.z,
                SoundEvents.GENERIC_EXPLODE,
                SoundSource.PLAYERS,
                this.blockImpactSoundVolume(),
                0.95F + this.random.nextFloat() * 0.1F);
        this.damageBlockImpactTargets(position);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double renderDistance = Math.max(MIN_RENDER_DISTANCE, this.getVisualScale() * 128.0D);
        return distance < renderDistance * renderDistance;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(Math.max(CULLING_PADDING, this.getVisualScale() * CULLING_PADDING));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(EXPLODED, tag.getBoolean("Exploded"));
        this.explosionTrailAge = Mth.clamp(tag.getInt("ExplosionTrailAge"), 0, EXPLOSION_TRAIL_TICKS);
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.damage = Math.max(0.0D, tag.getDouble("Damage"));
        this.speed = Math.max(0.0D, tag.getDouble("Speed"));
        if (this.speed <= 0.0D) {
            this.speed = this.getDeltaMovement().length();
        }
        this.homingTicks = Math.max(0, tag.getInt("HomingTicks"));
        this.targetOffset = new Vec3(
                tag.getDouble("TargetOffsetX"),
                tag.getDouble("TargetOffsetY"),
                tag.getDouble("TargetOffsetZ")
        );
        this.starArrowCurveEnabled = tag.getBoolean("StarArrowCurveEnabled");
        this.starArrowCurveTrackingDelayTicks = Math.max(0, tag.getInt("StarArrowCurveTrackingDelayTicks"));
        this.starArrowCurveTurnFactor = Mth.clamp(tag.getDouble("StarArrowCurveTurnFactor"), 0.0D, 1.0D);
        this.starArrowCurveAccelerationTicks = Math.max(0, tag.getInt("StarArrowCurveAccelerationTicks"));
        this.starArrowCurveTargetSpeed = Math.max(0.0D, tag.getDouble("StarArrowCurveTargetSpeed"));
        if (tag.getBoolean("StarArrowCurveTargetLocked")) {
            this.starArrowCurveTargetPoint = new Vec3(
                    tag.getDouble("StarArrowCurveTargetX"),
                    tag.getDouble("StarArrowCurveTargetY"),
                    tag.getDouble("StarArrowCurveTargetZ")
            );
        } else {
            this.starArrowCurveTargetPoint = null;
        }
        this.starArrowCurveAccelerationStartTick = tag.getInt("StarArrowCurveAccelerationStartTick");
        this.starArrowCurveStartSpeed = Math.max(0.0D, tag.getDouble("StarArrowCurveStartSpeed"));
        this.blockImpactDamageRadius = tag.contains("BlockImpactDamageRadius")
                ? Math.max(0.0D, tag.getDouble("BlockImpactDamageRadius"))
                : DEFAULT_BLOCK_IMPACT_DAMAGE_RADIUS;
        this.damageLabel = tag.getString("DamageLabel");
        if (this.damageLabel == null || this.damageLabel.isBlank()) {
            this.damageLabel = "combo_fly_star_arrow";
        }
        this.entityData.set(COLOR, tag.getInt("Color") & 0xFFFFFF);
        this.entityData.set(LIFETIME, Math.max(1, tag.getInt("Lifetime")));
        this.entityData.set(VISUAL_SCALE, Math.max(0.1F, tag.getFloat("VisualScale")));
        this.entityData.set(HITBOX_SIZE, Math.max(0.1F, tag.getFloat("HitboxSize")));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Exploded", this.isExploded());
        tag.putInt("ExplosionTrailAge", this.explosionTrailAge);
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putDouble("Damage", this.damage);
        tag.putDouble("Speed", this.speed);
        tag.putInt("HomingTicks", this.homingTicks);
        tag.putDouble("TargetOffsetX", this.targetOffset.x);
        tag.putDouble("TargetOffsetY", this.targetOffset.y);
        tag.putDouble("TargetOffsetZ", this.targetOffset.z);
        tag.putBoolean("StarArrowCurveEnabled", this.starArrowCurveEnabled);
        tag.putInt("StarArrowCurveTrackingDelayTicks", this.starArrowCurveTrackingDelayTicks);
        tag.putDouble("StarArrowCurveTurnFactor", this.starArrowCurveTurnFactor);
        tag.putInt("StarArrowCurveAccelerationTicks", this.starArrowCurveAccelerationTicks);
        tag.putDouble("StarArrowCurveTargetSpeed", this.starArrowCurveTargetSpeed);
        tag.putBoolean("StarArrowCurveTargetLocked", this.starArrowCurveTargetPoint != null);
        if (this.starArrowCurveTargetPoint != null) {
            tag.putDouble("StarArrowCurveTargetX", this.starArrowCurveTargetPoint.x);
            tag.putDouble("StarArrowCurveTargetY", this.starArrowCurveTargetPoint.y);
            tag.putDouble("StarArrowCurveTargetZ", this.starArrowCurveTargetPoint.z);
        }
        tag.putInt("StarArrowCurveAccelerationStartTick", this.starArrowCurveAccelerationStartTick);
        tag.putDouble("StarArrowCurveStartSpeed", this.starArrowCurveStartSpeed);
        tag.putDouble("BlockImpactDamageRadius", this.blockImpactDamageRadius);
        tag.putString("DamageLabel", this.damageLabel);
        tag.putInt("Color", this.getColor());
        tag.putInt("Lifetime", this.getLifetime());
        tag.putFloat("VisualScale", this.getVisualScale());
        tag.putFloat("HitboxSize", this.getHitboxSize());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public int getColor() {
        return this.entityData.get(COLOR);
    }

    public int getLifetime() {
        return this.entityData.get(LIFETIME);
    }

    public float getVisualScale() {
        return this.entityData.get(VISUAL_SCALE);
    }

    @Override
    public int starFantasyStarArrowColor() {
        return this.getColor();
    }

    @Override
    public int starFantasyStarArrowLifetime() {
        return this.getLifetime();
    }

    @Override
    public float starFantasyStarArrowVisualScale() {
        return this.getVisualScale();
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
                    (this.trailZ[clamped] + this.trailZ[clamped - 1]) * 0.5D
            );
        }
        return new Vec3(this.trailX[0], this.trailY[0], this.trailZ[0]);
    }

    private float getHitboxSize() {
        return this.entityData.get(HITBOX_SIZE);
    }

    private void damageBlockImpactTargets(Vec3 position) {
        if (this.damage <= 0.0D || this.blockImpactDamageRadius <= 0.0D
                || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double radius = this.blockImpactDamageRadius;
        AABB searchBox = new AABB(position, position).inflate(radius);
        for (Entity entity : serverLevel.getEntities(this, searchBox, this::canHitCandidate)) {
            if (entity.getBoundingBox().inflate(radius).contains(position)) {
                this.damageCandidate(entity);
            }
        }
    }

    protected boolean canHitCandidate(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.isSpectator() || !entity.isAlive()) {
            return false;
        }
        if (this.damagedTargetIds.contains(entity.getId())) {
            return false;
        }
        MirrorBossEntity owner = this.getOwnerBoss();
        return owner != null && owner.isMirrorTarget(entity);
    }

    protected void damageCandidate(Entity rawTarget) {
        if (!(rawTarget instanceof LivingEntity target) || !this.damagedTargetIds.add(target.getId())) {
            return;
        }
        MirrorBossEntity owner = this.getOwnerBoss();
        if (owner == null || !owner.isAlive()) {
            return;
        }
        MirrorBossSkillConfig.Settings settings = MirrorBossSkillConfig.settings();
        SlashBladeCompat.applyMirrorDirectDamage(
                owner,
                target,
                this.damage,
                settings.knockbackHorizontal,
                settings.knockbackVertical,
                settings,
                settings.debugLog,
                this.damageLabel
        );
    }

    private MirrorBossEntity getOwnerBoss() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        Entity owner = serverLevel.getEntity(this.ownerUuid);
        return owner instanceof MirrorBossEntity boss ? boss : null;
    }

    private Vec3 updateHomingMotion() {
        MirrorBossEntity owner = this.getOwnerBoss();
        if (owner == null || !owner.isAlive() || this.speed <= 0.0D) {
            return this.getDeltaMovement();
        }
        ServerPlayer target = owner.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            return this.getDeltaMovement();
        }

        Vec3 targetPoint = target.position()
                .add(0.0D, target.getBbHeight() * 0.5D, 0.0D)
                .add(this.targetOffset);
        Vec3 desired = targetPoint.subtract(this.position());
        if (desired.lengthSqr() < 1.0E-6D) {
            return this.getDeltaMovement();
        }
        Vec3 motion = desired.normalize().scale(this.speed);
        this.setDeltaMovement(motion);
        return motion;
    }

    private Vec3 updateStarArrowCurveMotion() {
        Vec3 currentMove = this.getDeltaMovement();
        if (currentMove.lengthSqr() < 1.0E-6D) {
            return currentMove;
        }
        if (this.tickCount < this.starArrowCurveTrackingDelayTicks) {
            return currentMove;
        }
        if (this.starArrowCurveTargetPoint == null) {
            this.starArrowCurveTargetPoint = this.resolveCurrentTargetPoint();
            if (this.starArrowCurveTargetPoint == null || this.tickCount == this.starArrowCurveTrackingDelayTicks) {
                return currentMove;
            }
        }

        Vec3 toTarget = this.starArrowCurveTargetPoint.subtract(this.position());
        if (toTarget.lengthSqr() < 1.0E-6D) {
            return currentMove;
        }

        Vec3 dirToTarget = toTarget.normalize();
        Vec3 currentDir = currentMove.normalize();
        double turnFactor = Mth.clamp(this.starArrowCurveTurnFactor, 0.0D, 1.0D);
        Vec3 newDir = currentDir.scale(1.0D - turnFactor).add(dirToTarget.scale(turnFactor));
        if (newDir.lengthSqr() < 1.0E-6D) {
            newDir = dirToTarget;
        } else {
            newDir = newDir.normalize();
        }

        if (this.starArrowCurveAccelerationStartTick < 0) {
            this.starArrowCurveAccelerationStartTick = this.tickCount;
            this.starArrowCurveStartSpeed = currentMove.length();
        }
        int ticksSinceAcceleration = this.tickCount - this.starArrowCurveAccelerationStartTick;
        double progress = this.starArrowCurveAccelerationTicks <= 0
                ? 1.0D
                : Mth.clamp((double) ticksSinceAcceleration / (double) this.starArrowCurveAccelerationTicks, 0.0D, 1.0D);
        double targetSpeed = this.starArrowCurveTargetSpeed > 0.0D ? this.starArrowCurveTargetSpeed : this.speed;
        double newSpeed = this.starArrowCurveStartSpeed + (targetSpeed - this.starArrowCurveStartSpeed) * progress;
        Vec3 motion = newDir.scale(newSpeed);
        this.setDeltaMovement(motion);
        return motion;
    }

    protected Vec3 resolveCurrentTargetPoint() {
        MirrorBossEntity owner = this.getOwnerBoss();
        if (owner == null || !owner.isAlive()) {
            return null;
        }
        ServerPlayer target = owner.getMirrorTargetPlayer();
        if (target == null || !target.isAlive()) {
            return null;
        }
        return target.position()
                .add(0.0D, target.getBbHeight() * 0.5D, 0.0D)
                .add(this.targetOffset);
    }

    private void updateRotationFromMotion(Vec3 motion, boolean initializePrevious) {
        if (motion.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 direction = motion.normalize();
        float yaw = (float) (Mth.atan2(direction.x, direction.z) * (180.0D / Math.PI));
        double horizontalDistance = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float pitch = (float) (Mth.atan2(direction.y, horizontalDistance) * (180.0D / Math.PI));
        this.setYRot(yaw);
        this.setXRot(pitch);
        if (initializePrevious) {
            this.yRotO = yaw;
            this.xRotO = pitch;
        }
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
                Mth.lerp(0.5D, this.zOld, this.getZ())
        );
        if (!this.trailInitialized || point.distanceToSqr(this.trailX[0], this.trailY[0], this.trailZ[0])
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
}
