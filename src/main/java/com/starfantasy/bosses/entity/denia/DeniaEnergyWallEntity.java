package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeniaEnergyWallEntity extends Entity {
    public static final float WIDTH = 24.0F;
    public static final float HEIGHT = 9.0F;
    public static final int CURVE_SEGMENTS = 24;
    public static final float CURVE_DEPTH = 5.5F;
    public static final int ERUPTION_TICK = 20;
    public static final int LIFETIME_TICKS = ERUPTION_TICK + 30;
    private static final int REPEAT_DAMAGE_INTERVAL_TICKS = 10;
    private static final int REPEAT_DAMAGE_COUNT = 3;
    private static final float ERUPTION_DAMAGE = 15.0F;
    private static final float REPEAT_DAMAGE = 10.0F;
    private static final double DAMAGE_BAND_HALF_WIDTH = 1.0D;
    private static final double DAMAGE_VERTICAL_MARGIN = 0.5D;
    private static final float SOUND_VOLUME = 2.0F;
    private static final double RENDER_DISTANCE = 256.0D;

    private UUID ownerUuid;
    private int attackInstanceId;

    public DeniaEnergyWallEntity(EntityType<? extends DeniaEnergyWallEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static DeniaEnergyWallEntity spawn(ServerLevel level, DeniaEntity owner,
                                              Vec3 center, float yawDegrees) {
        if (owner == null || !owner.isAlive() || owner.isRemoved() || center == null) {
            return null;
        }

        DeniaEnergyWallEntity wall = new DeniaEnergyWallEntity(
                StarFantasyBossEntityRegistry.DENIA_ENERGY_WALL.get(), level);
        wall.ownerUuid = owner.getUUID();
        wall.attackInstanceId = owner.currentAttackInstanceId();
        wall.moveTo(center.x, center.y, center.z, yawDegrees, 0.0F);
        wall.yRotO = yawDegrees;
        level.addFreshEntity(wall);
        level.playSound(null, center.x, center.y, center.z,
                StarFantasyBossSoundRegistry.DENIA_LASER_SUMMON.get(),
                SoundSource.HOSTILE, SOUND_VOLUME, 1.0F);
        return wall;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);

        if (!this.level().isClientSide) {
            DeniaEntity owner = this.owner();
            if (owner == null || !owner.isAlive() || owner.isRemoved()
                    || owner.isAttackInstanceInterrupted(this.attackInstanceId)) {
                this.discard();
                return;
            }
            if (this.tickCount == ERUPTION_TICK) {
                this.playEruptionSound();
                this.damageCurveBand(owner, ERUPTION_DAMAGE);
            } else if (this.tickCount > ERUPTION_TICK
                    && this.tickCount <= ERUPTION_TICK
                    + REPEAT_DAMAGE_INTERVAL_TICKS * REPEAT_DAMAGE_COUNT
                    && (this.tickCount - ERUPTION_TICK) % REPEAT_DAMAGE_INTERVAL_TICKS == 0) {
                this.damageCurveBand(owner, REPEAT_DAMAGE);
            }
        }

        if (this.tickCount >= LIFETIME_TICKS) {
            this.discard();
        }
    }

    private void damageCurveBand(DeniaEntity owner, float damage) {
        double reach = WIDTH * 0.5D + CURVE_DEPTH + DAMAGE_BAND_HALF_WIDTH;
        AABB area = new AABB(
                this.getX() - reach,
                this.getY() - DAMAGE_VERTICAL_MARGIN,
                this.getZ() - reach,
                this.getX() + reach,
                this.getY() + HEIGHT + DAMAGE_VERTICAL_MARGIN,
                this.getZ() + reach
        );

        DamageSource source = new DamageSource(
                owner.damageSources().fellOutOfWorld().typeHolder(), this, owner, this.position());
        for (LivingEntity target : this.level().getEntitiesOfClass(
                LivingEntity.class, area, owner::canDamageWithAttack)) {
            if (!this.intersectsCurveBand(target.getBoundingBox())) {
                continue;
            }
            target.invulnerableTime = 0;
            owner.hurtTargetAndStackBrokenHeart(target, source, owner.scaledDamage(damage));
        }
    }

    private boolean intersectsCurveBand(AABB targetBox) {
        if (targetBox.maxY < this.getY() - DAMAGE_VERTICAL_MARGIN
                || targetBox.minY > this.getY() + HEIGHT + DAMAGE_VERTICAL_MARGIN) {
            return false;
        }

        Vec3 forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() <= 1.0E-6D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x);
        double sampleY = Math.max(targetBox.minY, Math.min(
                (targetBox.minY + targetBox.maxY) * 0.5D, this.getY() + HEIGHT));
        AABB expandedHorizontalBox = new AABB(
                targetBox.minX - DAMAGE_BAND_HALF_WIDTH,
                sampleY - 0.01D,
                targetBox.minZ - DAMAGE_BAND_HALF_WIDTH,
                targetBox.maxX + DAMAGE_BAND_HALF_WIDTH,
                sampleY + 0.01D,
                targetBox.maxZ + DAMAGE_BAND_HALF_WIDTH
        );

        double halfWidth = WIDTH * 0.5D;
        Vec3 center = this.position();
        for (int segment = 0; segment < CURVE_SEGMENTS; segment++) {
            double fraction0 = segment / (double) CURVE_SEGMENTS;
            double fraction1 = (segment + 1) / (double) CURVE_SEGMENTS;
            double localX0 = fraction0 * WIDTH - halfWidth;
            double localX1 = fraction1 * WIDTH - halfWidth;
            double localZ0 = curveZ(localX0, halfWidth);
            double localZ1 = curveZ(localX1, halfWidth);
            Vec3 start = new Vec3(
                    center.x + right.x * localX0 + forward.x * localZ0,
                    sampleY,
                    center.z + right.z * localX0 + forward.z * localZ0);
            Vec3 end = new Vec3(
                    center.x + right.x * localX1 + forward.x * localZ1,
                    sampleY,
                    center.z + right.z * localX1 + forward.z * localZ1);
            if (expandedHorizontalBox.contains(start)
                    || expandedHorizontalBox.contains(end)
                    || expandedHorizontalBox.clip(start, end).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static double curveZ(double localX, double halfWidth) {
        double normalized = localX / halfWidth;
        return normalized * normalized * CURVE_DEPTH;
    }

    private void playEruptionSound() {
        if (this.level() instanceof ServerLevel level) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    StarFantasyBossSoundRegistry.DENIA_BLACK_HOLE_HIT.get(),
                    SoundSource.HOSTILE, SOUND_VOLUME, 1.0F);
        }
    }

    private DeniaEntity owner() {
        if (this.ownerUuid == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        Entity entity = level.getEntity(this.ownerUuid);
        return entity instanceof DeniaEntity denia ? denia : null;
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
        double halfWidth = WIDTH * 0.5D + 2.0D;
        return new AABB(
                this.getX() - halfWidth,
                this.getY() - 1.0D,
                this.getZ() - halfWidth,
                this.getX() + halfWidth,
                this.getY() + HEIGHT + 2.0D,
                this.getZ() + halfWidth
        );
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
