package com.starfantasy.bosses.entity.fleurdelys;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.NetworkHooks;
import java.util.Optional;
import java.util.UUID;

public final class FleurdelysBladeEntity extends Entity implements IEntityAdditionalSpawnData {
    private boolean surfaceMode;
    private List<FleurdelysSurfacePath.Segment> surfacePath = List.of();
    public boolean surfaceMode() { return surfaceMode; }
    public boolean usesSurfaceLine(double seconds) { return surfaceMode || seconds < BURST_SECONDS; }
    public List<FleurdelysSurfacePath.Segment> surfacePath() { return surfacePath; }
    public static final int BURST_START_TICKS = 93;
    public static final double BURST_SECONDS = 4.64;
    private boolean burstApplied;
    public static final int BURST_END_TICKS = 164;
    public static final int WARNING_LINGER_TICKS = 200;
    public static final int LIFETIME = BURST_END_TICKS + WARNING_LINGER_TICKS;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(FleurdelysBladeEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING = SynchedEntityData.defineId(FleurdelysBladeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> CASTER = SynchedEntityData.defineId(FleurdelysBladeEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    public FleurdelysBladeEntity(EntityType<? extends FleurdelysBladeEntity> type, Level level) {
        super(type, level); noPhysics = true; setNoGravity(true);
    }
    @Override protected void defineSynchedData() { entityData.define(START, -1L); entityData.define(FACING, 0f); entityData.define(CASTER, Optional.empty()); }
    public void start(Vec3 position, float yaw, UUID caster) {
        start(position, yaw, caster, true);
    }
    public void start(Vec3 position, float yaw, UUID caster, boolean surfaceMode) {
        this.surfaceMode = surfaceMode;
        entityData.set(CASTER, Optional.of(caster));
        setPos(position); setYRot(yaw); entityData.set(FACING, yaw); entityData.set(START, level().getGameTime());
        surfacePath = level() instanceof ServerLevel server
            ? FleurdelysSurfacePath.trace(server, position, yaw) : List.of();
    }
    public float facing() { return entityData.get(FACING); }
    public boolean belongsTo(UUID player) { return entityData.get(CASTER).filter(player::equals).isPresent(); }
    public Optional<UUID> casterId() { return entityData.get(CASTER); }
    public long startTick() { return entityData.get(START); }
    public float seconds(float partial) {
        long start = entityData.get(START);
        return start < 0 ? 0 : Math.max(0, (level().getGameTime() - start + partial) / 20f);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            long age = level().getGameTime() - startTick();
            if (startTick() < 0 || age >= LIFETIME) { discard(); return; }
            if (!burstApplied && age >= BURST_START_TICKS) {
                burstApplied = true;
                level().playSound(null, getX(), getY(), getZ(),
                    com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.FLEURDELYS_BURST_EXPLOSION.get(), SoundSource.PLAYERS, 3f, 1f);
                FleurdelysBladeCombat.burst(this);
            }
        }
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 256 * 256; }
    @Override public AABB getBoundingBoxForCulling() { return new AABB(getX()-110,level().getMinBuildHeight(),getZ()-110,getX()+110,getY()+110,getZ()+110); }
    @Override public void writeSpawnData(FriendlyByteBuf buffer) {
        buffer.writeBoolean(surfaceMode); FleurdelysSurfacePath.write(buffer, surfacePath);
    }
    @Override public void readSpawnData(FriendlyByteBuf buffer) {
        surfaceMode = buffer.readBoolean(); surfacePath = FleurdelysSurfacePath.read(buffer);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { entityData.set(START, tag.getLong("Start")); entityData.set(FACING, tag.getFloat("Facing")); entityData.set(CASTER,tag.hasUUID("Caster")?Optional.of(tag.getUUID("Caster")):Optional.empty()); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putLong("Start", entityData.get(START)); tag.putFloat("Facing", facing()); entityData.get(CASTER).ifPresent(id->tag.putUUID("Caster",id)); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
