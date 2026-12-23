package com.starfantasy.mirrorboss.entity.effect;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.StarFantasyVfx;
import com.starfantasy.library.vfx.entity.FinalExplosionEntity;
import com.starfantasy.mirrorboss.compat.MirrorBossOrbitalCannonScreenEffects;
import com.starfantasy.mirrorboss.entity.skill.MirrorBossOrbitalCannonTuning;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class MirrorBossOrbitalCannonEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final double SOUND_RADIUS_XZ = 60.0D;
    private static final int LOOP_INTERVAL_TICKS = 40;
    private static final float LOOP_FULL_VOLUME = 1.0F;

    private static final EntityDataAccessor<Float> DIR_X =
            SynchedEntityData.defineId(MirrorBossOrbitalCannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y =
            SynchedEntityData.defineId(MirrorBossOrbitalCannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z =
            SynchedEntityData.defineId(MirrorBossOrbitalCannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SEED =
            SynchedEntityData.defineId(MirrorBossOrbitalCannonEntity.class, EntityDataSerializers.INT);

    public MirrorBossOrbitalCannonEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public MirrorBossOrbitalCannonEntity(Level level, Vec3 position, Vec3 direction, int seed) {
        this(MirrorBossEntityRegistry.ORBITAL_CANNON.get(), level);
        this.configure(direction, seed);
        this.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
    }

    public void configure(Vec3 direction, int seed) {
        Vec3 normalized = direction.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, -1.0D, 0.0D) : direction.normalize();
        this.entityData.set(DIR_X, (float) normalized.x);
        this.entityData.set(DIR_Y, (float) normalized.y);
        this.entityData.set(DIR_Z, (float) normalized.z);
        this.entityData.set(SEED, seed);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DIR_X, 0.0F);
        this.entityData.define(DIR_Y, -1.0F);
        this.entityData.define(DIR_Z, 0.0F);
        this.entityData.define(SEED, 0);
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            if (this.tickCount == 1) {
                this.playLocalSoundForNearbyPlayers(serverLevel, StarFantasyBossSoundRegistry.BURST_START.get(),
                        1.0F);
            }
            if (this.tickCount < tuning.fireStartTick()
                    && (this.tickCount - 1) % LOOP_INTERVAL_TICKS == 0) {
                this.playLocalSoundForNearbyPlayers(serverLevel, StarFantasyBossSoundRegistry.BURST_LOOP.get(),
                        LOOP_FULL_VOLUME);
            }
            if (this.tickCount == tuning.fireStartTick()) {
                this.playLocalSoundForNearbyPlayers(serverLevel, StarFantasyBossSoundRegistry.BURST_END.get(),
                        1.0F);
                MirrorBossOrbitalCannonScreenEffects.playRelease(serverLevel, this.getGroundImpactPoint(),
                        tuning.effectRange(), tuning.chromaticStrength(), tuning.chromaticTicks());
            } else if (this.tickCount == tuning.explosionStartTick()) {
                Vec3 impactPoint = this.getGroundImpactPoint();
                MirrorBossOrbitalCannonScreenEffects.playImpact(serverLevel, impactPoint,
                        tuning.effectRange());
                int shakeHoldTicks = Math.min(40, tuning.shakeTicks());
                int shakeFadeTicks = Math.max(0, tuning.shakeTicks() - shakeHoldTicks);
                StarFantasyVfx.areaImpactShake(this, impactPoint, tuning.effectRange(), 0, shakeHoldTicks,
                        shakeFadeTicks, (float) tuning.shakeAmplitude());
                double explosionScale = tuning.explosionSize() / FinalExplosionEntity.DEFAULT_SPHERE_SIZE;
                StarFantasyVfx.finalExplosion(serverLevel, impactPoint, tuning.colorBlue(),
                        (float) tuning.explosionAlpha(), explosionScale, true, 50);
            }
        }
        if (this.tickCount > tuning.totalLifetimeTicks()) {
            this.discard();
        }
    }

    private void playLocalSoundForNearbyPlayers(ServerLevel level, SoundEvent soundEvent, float volume) {
        for (ServerPlayer player : level.players()) {
            if (!isWithinSoundColumn(player)) {
                continue;
            }
            player.connection.send(new ClientboundSoundPacket(
                    Holder.direct(soundEvent),
                    SoundSource.PLAYERS,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    volume,
                    1.0F,
                    level.random.nextLong()
            ));
        }
    }

    private boolean isWithinSoundColumn(ServerPlayer player) {
        return Math.abs(player.getX() - this.getX()) <= SOUND_RADIUS_XZ
                && Math.abs(player.getZ() - this.getZ()) <= SOUND_RADIUS_XZ;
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
        double renderDistance = Math.max(128.0D, MirrorBossOrbitalCannonTuning.current().renderDistance());
        return distance < renderDistance * renderDistance;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        double radius = Math.max(64.0D, Math.max(tuning.renderBoundsRadius(),
                this.getGroundImpactDistance() + tuning.explosionSize()));
        return new AABB(
                this.getX() - radius,
                this.getY() - radius,
                this.getZ() - radius,
                this.getX() + radius,
                this.getY() + radius,
                this.getZ() + radius
        );
    }

    public Vec3 getBeamDirection() {
        Vec3 direction = new Vec3(this.entityData.get(DIR_X), this.entityData.get(DIR_Y), this.entityData.get(DIR_Z));
        return direction.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, -1.0D, 0.0D) : direction.normalize();
    }

    public int getVisualSeed() {
        return this.entityData.get(SEED);
    }

    public double getDistanceAlongBeamToY(double targetY) {
        Vec3 direction = this.getBeamDirection();
        if (Math.abs(direction.y) < 1.0E-6D) {
            return MirrorBossOrbitalCannonTuning.current().beamLength();
        }
        return Math.max(0.0D, (targetY - this.getY()) / direction.y);
    }

    public double getGroundImpactDistance() {
        Vec3 direction = this.getBeamDirection();
        MirrorBossOrbitalCannonTuning.Snapshot tuning = MirrorBossOrbitalCannonTuning.current();
        if (direction.y < -1.0E-6D) {
            double targetY = this.getY() - tuning.sourceYOffset();
            return Math.max(tuning.beamLength(), this.getDistanceAlongBeamToY(targetY));
        }
        return tuning.beamLength();
    }

    public Vec3 getGroundImpactPoint() {
        return this.position().add(this.getBeamDirection().scale(this.getGroundImpactDistance()));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.configure(new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ")),
                tag.getInt("Seed"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        Vec3 direction = this.getBeamDirection();
        tag.putDouble("DirX", direction.x);
        tag.putDouble("DirY", direction.y);
        tag.putDouble("DirZ", direction.z);
        tag.putInt("Seed", this.getVisualSeed());
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        Vec3 direction = this.getBeamDirection();
        buffer.writeDouble(direction.x);
        buffer.writeDouble(direction.y);
        buffer.writeDouble(direction.z);
        buffer.writeInt(this.getVisualSeed());
    }

    @Override
    public void readSpawnData(FriendlyByteBuf additionalData) {
        this.configure(new Vec3(additionalData.readDouble(), additionalData.readDouble(), additionalData.readDouble()),
                additionalData.readInt());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
