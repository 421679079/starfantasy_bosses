package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DistantIdealCityShieldEntity extends Entity {
    public static final int UNFOLD_TICKS = 50, FADE_TICKS = 15, DEFAULT_DURATION_TICKS = 200;
    public static final double RADIUS = 18, CENTER_REAR_OFFSET = 1.6;
    public static final int REVEAL_TICKS = UNFOLD_TICKS, HOLD_TICKS = DEFAULT_DURATION_TICKS;
    public static final int FADE_START = UNFOLD_TICKS + HOLD_TICKS, LIFETIME = FADE_START + FADE_TICKS;
    public static final float OPACITY = .30F, SIZE = 11, DISTANCE = 0;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(DistantIdealCityShieldEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(DistantIdealCityShieldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CAST_YAW = SynchedEntityData.defineId(DistantIdealCityShieldEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(DistantIdealCityShieldEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public DistantIdealCityShieldEntity(EntityType<?> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    public DistantIdealCityShieldEntity(ServerPlayer player) { this(player, DEFAULT_DURATION_TICKS); }
    public DistantIdealCityShieldEntity(ServerPlayer player, int durationTicks) {
        this(StarFantasyBossEntityRegistry.DISTANT_IDEAL_CITY_SHIELD.get(), player.level());
        entityData.set(OWNER, Optional.of(player.getUUID()));
        entityData.set(START, level().getGameTime());
        entityData.set(DURATION, Math.max(1, Math.min(Integer.MAX_VALUE - UNFOLD_TICKS - FADE_TICKS, durationTicks)));
        entityData.set(CAST_YAW, player.getYRot());
        setYRot(player.getYRot());
        setPos(player.position());
    }
    @Override protected void defineSynchedData() {
        entityData.define(START, 0L);
        entityData.define(DURATION, DEFAULT_DURATION_TICKS);
        entityData.define(CAST_YAW, 0F);
        entityData.define(OWNER, Optional.empty());
    }
    public float age(float partial) { return Math.max(0, level().getGameTime() - entityData.get(START) + partial); }
    public int durationTicks() { return entityData.get(DURATION); }
    public float castYaw() { return entityData.get(CAST_YAW); }
    public UUID getOwnerUUID() { return entityData.get(OWNER).orElse(null); }
    public int totalLifetimeTicks() { return UNFOLD_TICKS + durationTicks() + FADE_TICKS; }
    public Vec3 circleCenter() { return position().subtract(Vec3.directionFromRotation(0, castYaw()).scale(CENTER_REAR_OFFSET)); }
    public boolean isProtecting() {
        float age = age(0);
        return !isRemoved() && age >= UNFOLD_TICKS && age < UNFOLD_TICKS + durationTicks();
    }
    public boolean contains(Player player) {
        if (player.level() != level() || player.isSpectator()) return false;
        Vec3 center = circleCenter();
        double x = player.getX() - center.x, z = player.getZ() - center.z;
        return x * x + z * z <= RADIUS * RADIUS;
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (age(0) >= totalLifetimeTicks()) discard();
            else DistantIdealCityProtection.track(this);
        }
    }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256 * 256; }
    @Override public AABB getBoundingBoxForCulling() { return new AABB(getX()-20, getY()-.5, getZ()-20, getX()+20, getY()+SIZE+2, getZ()+20); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(START, tag.getLong("CastStart"));
        if (tag.contains("DurationTicks")) entityData.set(DURATION, Math.max(1, Math.min(Integer.MAX_VALUE - UNFOLD_TICKS - FADE_TICKS, tag.getInt("DurationTicks"))));
        entityData.set(CAST_YAW, tag.getFloat("CastYaw"));
        entityData.set(OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : Optional.empty());
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putLong("CastStart", entityData.get(START)); tag.putInt("DurationTicks", durationTicks()); tag.putFloat("CastYaw", castYaw());
        if (getOwnerUUID() != null) tag.putUUID("Owner", getOwnerUUID());
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
