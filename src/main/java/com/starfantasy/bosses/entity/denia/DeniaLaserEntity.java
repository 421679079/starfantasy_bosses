package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaLaserEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_YAW =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DIR_X =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DIR_Y =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DIR_Z =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WIDTH =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ALPHA =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_DURATION =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SEED =
            SynchedEntityData.defineId(DeniaLaserEntity.class, EntityDataSerializers.INT);

    public static final int BEAM_VISIBLE_TICKS = 20;
    public static final int EXTEND_TICKS = 10;
    public static final int RING_LIFETIME_TICKS = 20;
    public static final int DEFAULT_DURATION_TICKS = EXTEND_TICKS + RING_LIFETIME_TICKS;
    public static final float DEFAULT_ALPHA = 0.36F;
    public static final float OPAQUE_ALPHA = 1.0F;
    private static final double RENDER_DISTANCE = 128.0D;

    private UUID ownerUuid;

    public DeniaLaserEntity(EntityType<? extends DeniaLaserEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static void spawn(ServerLevel level, DeniaEntity owner, Vec3 origin, Vec3 forward,
                             double width, double length,
                             int durationTicks) {
        spawn(level, owner, origin, forward, width, length, durationTicks, DEFAULT_ALPHA);
    }

    public static void spawn(ServerLevel level, DeniaEntity owner, Vec3 origin, Vec3 forward,
                             double width, double length,
                             int durationTicks, float alpha) {
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            return;
        }
        DeniaLaserEntity laser = new DeniaLaserEntity(StarFantasyBossEntityRegistry.DENIA_LASER.get(), level);
        laser.ownerUuid = owner.getUUID();
        laser.setPos(origin);
        laser.entityData.set(DATA_WIDTH, (float) Mth.clamp(width, 0.1D, 64.0D));
        laser.entityData.set(DATA_LENGTH, (float) Mth.clamp(length, 0.1D, 256.0D));
        laser.entityData.set(DATA_ALPHA, Mth.clamp(alpha, 0.0F, 1.0F));
        laser.entityData.set(DATA_DURATION, Math.max(1, durationTicks));
        laser.entityData.set(DATA_SEED, level.random.nextInt());
        laser.setLaserForward(forward);
        level.addFreshEntity(laser);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_YAW, 0.0F);
        this.entityData.define(DATA_DIR_X, 0.0F);
        this.entityData.define(DATA_DIR_Y, 0.0F);
        this.entityData.define(DATA_DIR_Z, 1.0F);
        this.entityData.define(DATA_WIDTH, 6.0F);
        this.entityData.define(DATA_LENGTH, 40.0F);
        this.entityData.define(DATA_ALPHA, DEFAULT_ALPHA);
        this.entityData.define(DATA_DURATION, DEFAULT_DURATION_TICKS);
        this.entityData.define(DATA_SEED, 0);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.applySyncedYaw();
        if (!this.level().isClientSide && !this.hasLiveOwner()) {
            this.discard();
            return;
        }
        if (this.tickCount >= this.durationTicks()) {
            this.discard();
        }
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
        double radius = RENDER_DISTANCE;
        return new AABB(
                this.getX() - radius,
                this.getY() - radius,
                this.getZ() - radius,
                this.getX() + radius,
                this.getY() + radius,
                this.getZ() + radius
        );
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.entityData.set(DATA_YAW, tag.getFloat("Yaw"));
        this.entityData.set(DATA_DIR_X, tag.contains("DirX") ? tag.getFloat("DirX") : 0.0F);
        this.entityData.set(DATA_DIR_Y, tag.contains("DirY") ? tag.getFloat("DirY") : 0.0F);
        this.entityData.set(DATA_DIR_Z, tag.contains("DirZ") ? tag.getFloat("DirZ") : 1.0F);
        this.entityData.set(DATA_WIDTH, tag.contains("Width") ? tag.getFloat("Width") : 6.0F);
        this.entityData.set(DATA_LENGTH, tag.contains("Length") ? tag.getFloat("Length") : 40.0F);
        this.entityData.set(DATA_ALPHA, tag.contains("Alpha") ? Mth.clamp(tag.getFloat("Alpha"), 0.0F, 1.0F)
                : DEFAULT_ALPHA);
        this.entityData.set(DATA_DURATION, tag.contains("Duration") ? Math.max(1, tag.getInt("Duration")) :
                DEFAULT_DURATION_TICKS);
        this.entityData.set(DATA_SEED, tag.getInt("Seed"));
        this.applySyncedYaw();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putFloat("Yaw", this.syncedYaw());
        Vec3 direction = this.beamDirection();
        tag.putFloat("DirX", (float) direction.x);
        tag.putFloat("DirY", (float) direction.y);
        tag.putFloat("DirZ", (float) direction.z);
        tag.putFloat("Width", this.visualWidth());
        tag.putFloat("Length", this.visualLength());
        tag.putFloat("Alpha", this.visualAlpha());
        tag.putInt("Duration", this.durationTicks());
        tag.putInt("Seed", this.visualSeed());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public float syncedYaw() {
        return this.entityData.get(DATA_YAW);
    }

    public Vec3 beamDirection() {
        Vec3 direction = new Vec3(
                this.entityData.get(DATA_DIR_X),
                this.entityData.get(DATA_DIR_Y),
                this.entityData.get(DATA_DIR_Z)
        );
        return direction.lengthSqr() > 1.0E-6D ? direction.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    public float visualWidth() {
        return Math.max(0.1F, this.entityData.get(DATA_WIDTH));
    }

    public float visualLength() {
        return Math.max(0.1F, this.entityData.get(DATA_LENGTH));
    }

    public float visualAlpha() {
        return Mth.clamp(this.entityData.get(DATA_ALPHA), 0.0F, 1.0F);
    }

    public int durationTicks() {
        return Math.max(1, this.entityData.get(DATA_DURATION));
    }

    public int visualSeed() {
        return this.entityData.get(DATA_SEED);
    }

    private boolean hasLiveOwner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return false;
        }
        Entity entity = level.getEntity(this.ownerUuid);
        return entity instanceof DeniaEntity denia && denia.isAlive() && !denia.isRemoved();
    }

    private void setLaserForward(Vec3 forward) {
        Vec3 normalized = forward.lengthSqr() > 1.0E-6D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        this.entityData.set(DATA_DIR_X, (float) normalized.x);
        this.entityData.set(DATA_DIR_Y, (float) normalized.y);
        this.entityData.set(DATA_DIR_Z, (float) normalized.z);
        float yaw = this.yawFromForward(normalized);
        this.entityData.set(DATA_YAW, yaw);
        this.applyYaw(yaw);
    }

    private void applySyncedYaw() {
        this.applyYaw(this.syncedYaw());
    }

    private void applyYaw(float yaw) {
        this.moveTo(this.getX(), this.getY(), this.getZ(), yaw, 0.0F);
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
    }

    private float yawFromForward(Vec3 forward) {
        return (float) (Mth.atan2(forward.z, forward.x) * Mth.RAD_TO_DEG) - 90.0F;
    }
}
