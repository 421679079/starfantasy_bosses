package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import com.starfantasy.library.vfx.api.FinalCurtainVisual;
import java.util.HashSet;
import java.util.Iterator;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaFinalArtEntity extends Entity implements FinalCurtainVisual {
    public static final float BASE_WIDTH = FinalCurtainVisual.BASE_WIDTH;
    public static final float SPAWN_DROP_HEIGHT = FinalCurtainVisual.SPAWN_DROP_HEIGHT;
    public static final int SPAWN_DROP_TICKS = FinalCurtainVisual.SPAWN_DROP_TICKS;
    public static final int SPAWN_EXPAND_TICKS = FinalCurtainVisual.SPAWN_EXPAND_TICKS;
    public static final int SPAWN_TOTAL_TICKS = FinalCurtainVisual.SPAWN_TOTAL_TICKS;
    public static final float DEFAULT_SCALE = FinalCurtainVisual.DEFAULT_SCALE;
    public static final float DEFAULT_DEPTH_SCALE = FinalCurtainVisual.DEFAULT_DEPTH_SCALE;
    public static final float RESTING_CUBE_HEIGHT = FinalCurtainVisual.RESTING_CUBE_HEIGHT;

    private static final int DOLL_PULL_INTERVAL_TICKS = 60;
    private static final int DOLL_PULL_DURATION_TICKS = 5;
    private static final double DOLL_PULL_RADIUS = 28.0D;
    private static final double DOLL_CLIENT_SOUND_RADIUS = 30.0D;
    private static final double DOLL_EXPLOSION_RADIUS = 24.0D;
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(DeniaFinalArtEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DEPTH_SCALE =
            SynchedEntityData.defineId(DeniaFinalArtEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SEED =
            SynchedEntityData.defineId(DeniaFinalArtEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> PULL_PULSE_START_TIME =
            SynchedEntityData.defineId(DeniaFinalArtEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FADE_START_TIME =
            SynchedEntityData.defineId(DeniaFinalArtEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> FADE_DURATION_TICKS =
            SynchedEntityData.defineId(DeniaFinalArtEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private int attackInstanceId;
    private boolean dollMode;
    private int dollDurationTicks;
    private double dollPullDamage;
    private double dollExplosionDamage;
    private final Set<UUID> dollPullGuardTargets = new HashSet<>();

    public DeniaFinalArtEntity(EntityType<? extends DeniaFinalArtEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaFinalArtEntity spawn(ServerLevel level, DeniaEntity owner, Vec3 position) {
        DeniaFinalArtEntity finalArt = new DeniaFinalArtEntity(
                StarFantasyBossEntityRegistry.DENIA_FINAL_ART.get(), level);
        finalArt.ownerUuid = owner.getUUID();
        finalArt.attackInstanceId = owner.currentAttackInstanceId();
        finalArt.setPos(position);
        finalArt.setYRot(owner.getYRot());
        finalArt.yRotO = owner.getYRot();
        finalArt.entityData.set(SEED, level.random.nextFloat() * 1000.0F);
        level.addFreshEntity(finalArt);
        return finalArt;
    }

    public static DeniaFinalArtEntity spawnDoll(ServerLevel level, ServerPlayer owner, Vec3 position,
                                                 float scale, int durationTicks,
                                                 double pullDamage, double explosionDamage) {
        DeniaFinalArtEntity finalArt = new DeniaFinalArtEntity(
                StarFantasyBossEntityRegistry.DENIA_FINAL_ART.get(), level);
        finalArt.ownerUuid = owner.getUUID();
        finalArt.dollMode = true;
        finalArt.dollDurationTicks = Math.max(1, durationTicks);
        finalArt.dollPullDamage = Math.max(0.0D, pullDamage);
        finalArt.dollExplosionDamage = Math.max(0.0D, explosionDamage);
        finalArt.setPos(position);
        finalArt.setYRot(owner.getYRot());
        finalArt.yRotO = owner.getYRot();
        finalArt.entityData.set(SCALE, Math.max(0.01F, scale));
        finalArt.entityData.set(SEED, level.random.nextFloat() * 1000.0F);
        finalArt.refreshDimensions();
        level.addFreshEntity(finalArt);
        finalArt.playDollClientSound(level, owner);
        return finalArt;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SCALE, DEFAULT_SCALE);
        this.entityData.define(DEPTH_SCALE, DEFAULT_DEPTH_SCALE);
        this.entityData.define(SEED, this.random.nextFloat() * 1000.0F);
        this.entityData.define(PULL_PULSE_START_TIME, Long.MIN_VALUE);
        this.entityData.define(FADE_START_TIME, Long.MIN_VALUE);
        this.entityData.define(FADE_DURATION_TICKS, 1);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            if (this.dollMode) {
                this.tickDoll(serverLevel);
                return;
            }
            Entity ownerEntity = this.ownerUuid == null ? null : serverLevel.getEntity(this.ownerUuid);
            if (!(ownerEntity instanceof DeniaEntity owner) || !owner.isAlive()
                    || owner.isAttackInstanceInterrupted(this.attackInstanceId)
                    || !owner.isComboFinalArtActive()) {
                this.discard();
            }
        }
    }

    private void tickDoll(ServerLevel level) {
        int activeAge = this.tickCount - SPAWN_TOTAL_TICKS;
        if (activeAge < 0) {
            return;
        }
        if (activeAge >= this.dollDurationTicks) {
            this.resolveDollExplosion(level);
            return;
        }

        int pullAge = activeAge % DOLL_PULL_INTERVAL_TICKS;
        if (pullAge == 0) {
            this.triggerPullShockwave();
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    StarFantasyLibrarySoundRegistry.FINAL_ART_LOOP.get(),
                    SoundSource.PLAYERS, 3.0F, 1.0F);
            this.damageDollTargets(level, DOLL_PULL_RADIUS, this.dollPullDamage);
        }
        if (pullAge < DOLL_PULL_DURATION_TICKS) {
            this.applyDollPullMovement(level, DOLL_PULL_DURATION_TICKS - pullAge);
        }
        this.guardDollPullTargets(level);
    }

    private void resolveDollExplosion(ServerLevel level) {
        Vec3 center = this.position();
        DeniaBlackHoleEntity.spawnDollExplosionVisual(level, center);
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyLibrarySoundRegistry.FINAL_ART_END.get(),
                SoundSource.PLAYERS, 3.0F, 1.0F);
        this.damageDollTargets(level, DOLL_EXPLOSION_RADIUS, this.dollExplosionDamage);
        this.discard();
    }

    private void damageDollTargets(ServerLevel level, double radius, double damage) {
        if (damage <= 0.0D) {
            return;
        }
        ServerPlayer owner = this.dollOwner(level);
        if (owner == null) {
            return;
        }
        AABB bounds = new AABB(this.position(), this.position()).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds,
                candidate -> PlayerAreaTargeting.canTarget(owner, candidate)
                        && intersectsSphere(candidate.getBoundingBox(), this.position(), radius))) {
            target.invulnerableTime = 0;
            target.hurt(owner.damageSources().indirectMagic(this, owner), (float) damage);
        }
    }

    private void applyDollPullMovement(ServerLevel level, int remainingTicks) {
        ServerPlayer owner = this.dollOwner(level);
        if (owner == null) {
            return;
        }
        AABB bounds = new AABB(this.position(), this.position()).inflate(DOLL_PULL_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, bounds,
                candidate -> PlayerAreaTargeting.canTarget(owner, candidate) && PlayerAreaTargeting.canBePulled(candidate)
                        && intersectsSphere(candidate.getBoundingBox(), this.position(), DOLL_PULL_RADIUS))) {
            Vec3 toCenter = this.position().subtract(target.position());
            double distance = toCenter.length();
            if (distance <= 1.0E-6D) {
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
                target.hasImpulse = true;
                continue;
            }
            target.setDeltaMovement(toCenter.scale(1.0D / Math.max(1, remainingTicks)));
            target.hurtMarked = true;
            target.hasImpulse = true;
            this.dollPullGuardTargets.add(target.getUUID());
        }
    }

    private void guardDollPullTargets(ServerLevel level) {
        ServerPlayer owner = this.dollOwner(level);
        if (owner == null) {
            this.dollPullGuardTargets.clear();
            return;
        }
        Iterator<UUID> iterator = this.dollPullGuardTargets.iterator();
        while (iterator.hasNext()) {
            Entity entity = level.getEntity(iterator.next());
            if (!(entity instanceof LivingEntity target) || !PlayerAreaTargeting.canTarget(owner, target)
                    || !PlayerAreaTargeting.canBePulled(target)) {
                iterator.remove();
                continue;
            }

            Vec3 toCenter = this.position().subtract(target.position());
            double distance = toCenter.length();
            if (distance <= 1.0E-6D) {
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
                target.hasImpulse = true;
                iterator.remove();
                continue;
            }

            Vec3 direction = toCenter.scale(1.0D / distance);
            Vec3 velocity = target.getDeltaMovement();
            double inwardSpeed = velocity.dot(direction);
            if (inwardSpeed <= 0.0D) {
                iterator.remove();
                continue;
            }

            Vec3 clampedVelocity = clampInwardVelocity(velocity, direction, distance);
            if (!clampedVelocity.equals(velocity)) {
                target.setDeltaMovement(clampedVelocity);
                target.hurtMarked = true;
                target.hasImpulse = true;
            }
        }
    }

    private static Vec3 clampInwardVelocity(Vec3 velocity, Vec3 direction, double maxInwardSpeed) {
        double inwardSpeed = velocity.dot(direction);
        if (inwardSpeed <= maxInwardSpeed) {
            return velocity;
        }
        return velocity.subtract(direction.scale(inwardSpeed - maxInwardSpeed));
    }

    private static boolean intersectsSphere(AABB box, Vec3 center, double radius) {
        double closestX = Math.max(box.minX, Math.min(center.x, box.maxX));
        double closestY = Math.max(box.minY, Math.min(center.y, box.maxY));
        double closestZ = Math.max(box.minZ, Math.min(center.z, box.maxZ));
        double dx = closestX - center.x;
        double dy = closestY - center.y;
        double dz = closestZ - center.z;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    private ServerPlayer dollOwner(ServerLevel level) {
        if (this.ownerUuid == null) {
            return null;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(this.ownerUuid);
        return player != null && player.isAlive() && player.level() == level ? player : null;
    }

    private void playDollClientSound(ServerLevel level, ServerPlayer owner) {
        double radiusSqr = DOLL_CLIENT_SOUND_RADIUS * DOLL_CLIENT_SOUND_RADIUS;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            if (player == owner || player.position().distanceToSqr(this.position()) <= radiusSqr) {
                player.playNotifySound(
                        StarFantasyLibrarySoundRegistry.FINAL_ART_START.get(),
                        SoundSource.PLAYERS, 3.0F, 1.0F);
            }
        }
    }

    public void triggerPullShockwave() {
        this.entityData.set(PULL_PULSE_START_TIME, this.level().getGameTime());
    }

    public void beginFadeOut(int durationTicks) {
        if (this.level().isClientSide) {
            return;
        }
        this.entityData.set(FADE_DURATION_TICKS, Math.max(1, durationTicks));
        this.entityData.set(FADE_START_TIME, this.level().getGameTime());
    }

    @Override
    public float pullShockwaveAge(float partialTick) {
        long start = this.entityData.get(PULL_PULSE_START_TIME);
        return start == Long.MIN_VALUE
                ? Float.POSITIVE_INFINITY
                : Math.max(0.0F, this.level().getGameTime() + partialTick - start);
    }

    @Override
    public float getRiftScale() {
        return this.entityData.get(SCALE);
    }

    public float getRiftWidth() {
        return BASE_WIDTH * this.getRiftScale();
    }

    @Override
    public float getDepthScale() {
        return this.entityData.get(DEPTH_SCALE);
    }

    @Override
    public float getSeed() {
        return this.entityData.get(SEED);
    }

    @Override
    public float getLifeProgress(float partialTick) {
        long fadeStartTime = this.entityData.get(FADE_START_TIME);
        if (fadeStartTime == Long.MIN_VALUE) {
            return 0.0F;
        }
        float elapsed = this.level().getGameTime() - fadeStartTime + partialTick;
        return Mth.clamp(elapsed / this.entityData.get(FADE_DURATION_TICKS), 0.0F, 1.0F);
    }

    public Vec3 restingCubeCenter() {
        return this.position().add(0.0D, RESTING_CUBE_HEIGHT * this.getRiftScale(), 0.0D);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float scale = this.getRiftScale();
        return EntityDimensions.scalable(BASE_WIDTH * scale, BASE_WIDTH * 0.5F * scale);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double scale = this.getRiftScale();
        double halfDiagonal = this.getRiftWidth() * Math.sqrt(2.0D) * 0.5D;
        double worldDepth = Math.max(1.5D, BASE_WIDTH * this.getDepthScale()) * scale;
        double topHeight = Math.max(BASE_WIDTH * 0.5D, SPAWN_DROP_HEIGHT + 3.0D) * scale;
        return new AABB(
                this.getX() - halfDiagonal, this.getY() - worldDepth, this.getZ() - halfDiagonal,
                this.getX() + halfDiagonal, this.getY() + topHeight, this.getZ() + halfDiagonal);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double visibleDistance = 160.0D + (double) this.getRiftWidth() * 24.0D;
        return distance < visibleDistance * visibleDistance;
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
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
