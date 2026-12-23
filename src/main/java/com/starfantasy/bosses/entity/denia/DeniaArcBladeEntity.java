package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaArcBladeEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> DATA_ORIGIN =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> DATA_VELOCITY =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Long> DATA_START_GAME_TIME =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DATA_SLASH_ANGLE =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_SEED =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_POSTURE_GUARDABLE =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RETURNING =
            SynchedEntityData.defineId(DeniaArcBladeEntity.class, EntityDataSerializers.BOOLEAN);

    public static final double SPEED_PER_TICK = 3.0D;
    public static final double RETURN_SPEED_PER_TICK = SPEED_PER_TICK * 0.5D;
    public static final int LIFETIME_TICKS = 30;
    private static final int RETURN_LIFETIME_TICKS = 30;
    public static final float DAMAGE = 20.0F;
    private static final double HITBOX_INFLATION = 0.8D;
    private static final double RENDER_DISTANCE = 128.0D;

    private UUID ownerUuid;
    private UUID reflectorUuid;
    private int attackInstanceId;
    private int returningTicks;
    private final Set<UUID> piercedTargetUuids = new HashSet<>();

    public DeniaArcBladeEntity(EntityType<? extends DeniaArcBladeEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaArcBladeEntity spawn(ServerLevel level, DeniaEntity owner, Vec3 position,
                                            LivingEntity target, float slashAngleDegrees,
                                            boolean postureGuardable) {
        if (owner == null || target == null || !owner.isAlive() || owner.isRemoved()
                || !target.isAlive() || target.isRemoved()) {
            return null;
        }

        Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        Vec3 direction = targetCenter.subtract(position);
        if (direction.lengthSqr() <= 1.0E-6D) {
            direction = Vec3.directionFromRotation(0.0F, owner.getYRot());
        }
        Vec3 velocity = direction.normalize().scale(SPEED_PER_TICK);
        DeniaArcBladeEntity blade = new DeniaArcBladeEntity(
                StarFantasyBossEntityRegistry.DENIA_ARC_BLADE.get(), level);
        blade.ownerUuid = owner.getUUID();
        blade.attackInstanceId = owner.currentAttackInstanceId();
        blade.setPos(position);
        blade.setSyncedVector(DATA_ORIGIN, position);
        blade.setSyncedVector(DATA_VELOCITY, velocity);
        blade.entityData.set(DATA_START_GAME_TIME, level.getGameTime());
        blade.entityData.set(DATA_SLASH_ANGLE, slashAngleDegrees);
        blade.entityData.set(DATA_SEED, level.random.nextInt());
        blade.entityData.set(DATA_POSTURE_GUARDABLE, postureGuardable);
        blade.entityData.set(DATA_RETURNING, false);
        blade.setDeltaMovement(velocity);
        level.addFreshEntity(blade);
        return blade;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ORIGIN, new CompoundTag());
        this.entityData.define(DATA_VELOCITY, new CompoundTag());
        this.entityData.define(DATA_START_GAME_TIME, 0L);
        this.entityData.define(DATA_SLASH_ANGLE, 0.0F);
        this.entityData.define(DATA_SEED, 0);
        this.entityData.define(DATA_POSTURE_GUARDABLE, false);
        this.entityData.define(DATA_RETURNING, false);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);

        boolean returning = this.entityData.get(DATA_RETURNING);
        Vec3 velocity = this.syncedVelocity();
        if (!returning
                && (velocity.lengthSqr() <= 1.0E-6D || this.visualAge(0.0F) >= LIFETIME_TICKS)) {
            this.discard();
            return;
        }

        if (this.level().isClientSide) {
            this.setPos(this.visualCenter(0.0F));
            return;
        }

        DeniaEntity owner = this.liveOwner();
        if (owner == null) {
            this.discard();
            return;
        }
        if (owner.isAttackInstanceInterrupted(this.attackInstanceId)) {
            this.discard();
            return;
        }
        if (returning) {
            this.tickReturning(owner);
            return;
        }

        Vec3 start = this.position();
        Vec3 end = start.add(velocity);
        BlockHitResult blockHit = this.level().clip(new ClipContext(
                start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double blockDistanceSqr = blockHit.getType() == HitResult.Type.MISS
                ? start.distanceToSqr(end) + 1.0D
                : start.distanceToSqr(blockHit.getLocation());

        for (LivingHit livingHit : this.findLivingHits(owner, start, end, blockDistanceSqr)) {
            LivingEntity target = livingHit.target();
            if (target instanceof ServerPlayer player && player.isBlocking()
                    && this.tryReflectFromRaisedShield(player)) {
                player.level().broadcastEntityEvent(player, (byte) 29);
                return;
            }
            if (!this.piercedTargetUuids.add(target.getUUID())) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtArcBladeTarget(target, this, this.entityData.get(DATA_POSTURE_GUARDABLE));
            if (this.entityData.get(DATA_RETURNING)) {
                return;
            }
        }
        if (blockHit.getType() != HitResult.Type.MISS) {
            this.discard();
            return;
        }

        this.setPos(end);
        this.setDeltaMovement(velocity);
        this.hasImpulse = true;
    }

    public boolean tryReflectFromPerfectGuard(ServerPlayer player) {
        if (this.level().isClientSide || player == null
                || this.entityData.get(DATA_RETURNING)
                || !this.entityData.get(DATA_POSTURE_GUARDABLE)) {
            return false;
        }
        return this.beginReflection(player);
    }

    private boolean tryReflectFromRaisedShield(ServerPlayer player) {
        if (this.level().isClientSide || player == null || !player.isBlocking()
                || this.entityData.get(DATA_RETURNING)
                || !this.entityData.get(DATA_POSTURE_GUARDABLE)) {
            return false;
        }
        return this.beginReflection(player);
    }

    private boolean beginReflection(ServerPlayer player) {
        DeniaEntity owner = this.liveOwner();
        if (owner == null) {
            return false;
        }

        Vec3 reflectedOrigin = player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D);
        this.reflectorUuid = player.getUUID();
        this.returningTicks = 0;
        this.entityData.set(DATA_POSTURE_GUARDABLE, false);
        this.entityData.set(DATA_RETURNING, true);
        this.setPos(reflectedOrigin);
        this.updateReturningPath(owner);
        this.hasImpulse = true;
        return true;
    }

    private void tickReturning(DeniaEntity owner) {
        if (++this.returningTicks > RETURN_LIFETIME_TICKS) {
            this.discard();
            return;
        }

        Vec3 start = this.position();
        Vec3 ownerCenter = owner.position().add(0.0D, owner.getBbHeight() * 0.55D, 0.0D);
        Vec3 toOwner = ownerCenter.subtract(start);
        double distance = toOwner.length();
        if (distance <= 1.0E-4D) {
            owner.receiveReflectedArcBlade(this.reflectorPlayer());
            this.discard();
            return;
        }

        Vec3 velocity = toOwner.scale(Math.min(distance, RETURN_SPEED_PER_TICK) / distance);
        Vec3 end = start.add(velocity);
        AABB ownerHitbox = owner.getBoundingBox().inflate(HITBOX_INFLATION);
        if (ownerHitbox.contains(start) || ownerHitbox.clip(start, end).isPresent()) {
            this.setPos(end);
            owner.receiveReflectedArcBlade(this.reflectorPlayer());
            this.discard();
            return;
        }

        this.setSyncedVector(DATA_ORIGIN, start);
        this.setSyncedVector(DATA_VELOCITY, velocity);
        this.entityData.set(DATA_START_GAME_TIME, this.level().getGameTime());
        this.setPos(end);
        this.setDeltaMovement(velocity);
        this.hasImpulse = true;
    }

    private void updateReturningPath(DeniaEntity owner) {
        Vec3 start = this.position();
        Vec3 ownerCenter = owner.position().add(0.0D, owner.getBbHeight() * 0.55D, 0.0D);
        Vec3 toOwner = ownerCenter.subtract(start);
        double distance = toOwner.length();
        Vec3 velocity = distance <= 1.0E-4D
                ? Vec3.ZERO
                : toOwner.scale(Math.min(distance, RETURN_SPEED_PER_TICK) / distance);
        this.setSyncedVector(DATA_ORIGIN, start);
        this.setSyncedVector(DATA_VELOCITY, velocity);
        this.entityData.set(DATA_START_GAME_TIME, this.level().getGameTime());
        this.setDeltaMovement(velocity);
    }

    private ServerPlayer reflectorPlayer() {
        if (this.reflectorUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(this.reflectorUuid);
        return entity instanceof ServerPlayer player ? player : null;
    }

    private List<LivingHit> findLivingHits(DeniaEntity owner, Vec3 start, Vec3 end,
                                           double maxDistanceSqr) {
        AABB searchArea = new AABB(start, end).inflate(HITBOX_INFLATION);
        return this.level().getEntitiesOfClass(LivingEntity.class, searchArea, owner::canDamageWithAttack)
                .stream()
                .filter(target -> !this.piercedTargetUuids.contains(target.getUUID()))
                .map(target -> this.clipTarget(target, start, end))
                .filter(hit -> hit != null && hit.distanceSqr() <= maxDistanceSqr)
                .sorted(Comparator.comparingDouble(LivingHit::distanceSqr))
                .toList();
    }

    private LivingHit clipTarget(LivingEntity target, Vec3 start, Vec3 end) {
        AABB hitbox = target.getBoundingBox().inflate(HITBOX_INFLATION);
        Optional<Vec3> clipped = hitbox.clip(start, end);
        Vec3 location = clipped.orElseGet(() -> hitbox.contains(start) ? start : null);
        return location == null ? null : new LivingHit(target, start.distanceToSqr(location));
    }

    public Vec3 visualCenter(float partialTick) {
        return this.syncedOrigin().add(this.syncedVelocity().scale(this.visualAge(partialTick)));
    }

    public Vec3 visualDirection() {
        Vec3 velocity = this.syncedVelocity();
        return velocity.lengthSqr() > 1.0E-6D ? velocity.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    public float visualSlashAngleDegrees() {
        return this.entityData.get(DATA_SLASH_ANGLE);
    }

    public boolean isReturning() {
        return this.entityData.get(DATA_RETURNING);
    }

    public int visualSeed() {
        return this.entityData.get(DATA_SEED);
    }

    public float visualAge(float partialTick) {
        long elapsed = this.level().getGameTime() - this.entityData.get(DATA_START_GAME_TIME);
        return Math.max(0.0F, elapsed + partialTick);
    }

    public float visualAlpha(float partialTick) {
        float fadeStart = LIFETIME_TICKS - 5.0F;
        return 1.0F - Mth.clamp((this.visualAge(partialTick) - fadeStart) / 5.0F, 0.0F, 1.0F);
    }

    private DeniaEntity liveOwner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity owner = level.getEntity(this.ownerUuid);
        return owner instanceof DeniaEntity denia && denia.isAlive() && !denia.isRemoved() ? denia : null;
    }

    private void setSyncedVector(EntityDataAccessor<CompoundTag> accessor, Vec3 vector) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("X", vector.x);
        tag.putDouble("Y", vector.y);
        tag.putDouble("Z", vector.z);
        this.entityData.set(accessor, tag);
    }

    private Vec3 syncedOrigin() {
        return this.syncedVector(DATA_ORIGIN);
    }

    private Vec3 syncedVelocity() {
        return this.syncedVector(DATA_VELOCITY);
    }

    private Vec3 syncedVector(EntityDataAccessor<CompoundTag> accessor) {
        CompoundTag tag = this.entityData.get(accessor);
        return new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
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
        return this.getBoundingBox().inflate(8.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        if (tag.hasUUID("Reflector")) {
            this.reflectorUuid = tag.getUUID("Reflector");
        }
        this.returningTicks = Math.max(0, tag.getInt("ReturningTicks"));
        this.attackInstanceId = tag.getInt("AttackInstanceId");
        this.entityData.set(DATA_POSTURE_GUARDABLE, tag.getBoolean("PostureGuardable"));
        this.entityData.set(DATA_RETURNING, tag.getBoolean("Returning"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        if (this.reflectorUuid != null) {
            tag.putUUID("Reflector", this.reflectorUuid);
        }
        tag.putInt("ReturningTicks", this.returningTicks);
        tag.putInt("AttackInstanceId", this.attackInstanceId);
        tag.putBoolean("PostureGuardable", this.entityData.get(DATA_POSTURE_GUARDABLE));
        tag.putBoolean("Returning", this.entityData.get(DATA_RETURNING));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    private record LivingHit(LivingEntity target, double distanceSqr) {
    }
}
