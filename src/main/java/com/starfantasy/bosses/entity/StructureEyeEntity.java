package com.starfantasy.bosses.entity;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class StructureEyeEntity extends Entity implements ItemSupplier, IEntityAdditionalSpawnData {
    private static final int FLIGHT_TICKS = 60;
    private static final int HOVER_TICKS = 40;
    private static final double RANGE = 24;
    private static final byte BURST = 3;
    private final long launchTime;
    private ItemStack image = ItemStack.EMPTY;
    private Vec3 origin = Vec3.ZERO;
    private Vec3 end = Vec3.ZERO;

    public StructureEyeEntity(EntityType<? extends StructureEyeEntity> type, Level level) {
        super(type, level);
        launchTime = level.getGameTime();
        noPhysics = true;
        setNoGravity(true);
    }

    public StructureEyeEntity(ServerLevel level, Item item, Vec3 origin, BlockPos target) {
        this(StarFantasyBossEntityRegistry.STRUCTURE_EYE.get(), level);
        this.image = item.getDefaultInstance();
        this.origin = origin;
        double dx = target.getX() + 0.5 - origin.x;
        double dz = target.getZ() + 0.5 - origin.z;
        double scale = RANGE / Math.max(RANGE, Math.hypot(dx, dz));
        this.end = origin.add(dx * scale, 8, dz * scale);
        setPos(origin);
    }

    @Override
    public void tick() {
        super.tick();
        long age = level().isClientSide ? tickCount : level().getGameTime() - launchTime;
        Vec3 before = position();
        if (age < FLIGHT_TICKS) {
            double t = age / (double) FLIGHT_TICKS;
            setPos(origin.lerp(end, t * (2 - t)));
        } else if (!before.equals(end)) {
            setPos(end);
        }
        if (level().isClientSide) {
            Vec3 delta = position().subtract(before);
            if (isInWater()) {
                for (int i = 0; i < 4; i++) {
                    level().addParticle(ParticleTypes.BUBBLE, getX() - delta.x * 0.25, getY() - delta.y * 0.25,
                            getZ() - delta.z * 0.25, delta.x, delta.y, delta.z);
                }
            } else {
                level().addParticle(ParticleTypes.PORTAL, getRandomX(0.6) - delta.x * 0.25,
                        getY() - delta.y * 0.25 - 0.5, getRandomZ(0.6) - delta.z * 0.25,
                        delta.x, delta.y, delta.z);
            }
        } else if (age >= FLIGHT_TICKS + HOVER_TICKS) {
            playSound(SoundEvents.ENDER_EYE_DEATH, 1, 1);
            level().broadcastEntityEvent(this, BURST);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event != BURST) {
            super.handleEntityEvent(event);
            return;
        }
        var shards = new ItemParticleOption(ParticleTypes.ITEM, image);
        for (int i = 0; i < 8; i++) {
            level().addParticle(shards, end.x, end.y, end.z, random.nextGaussian() * 0.15,
                    random.nextDouble() * 0.2, random.nextGaussian() * 0.15);
        }
        for (int i = 0; i < 40; i++) {
            double angle = i * Math.PI / 20;
            double x = Math.cos(angle), z = Math.sin(angle);
            for (int speed = 5; speed <= 7; speed += 2) {
                level().addParticle(ParticleTypes.PORTAL, end.x + 5 * x, end.y - 0.4, end.z + 5 * z,
                        -speed * x, 0, -speed * z);
            }
        }
    }

    @Override public ItemStack getItem() { return image; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeItem(image);
        buf.writeDouble(origin.x).writeDouble(origin.y).writeDouble(origin.z);
        buf.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buf.writeVarInt((int) (level().getGameTime() - launchTime));
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        image = buf.readItem();
        origin = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        end = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        tickCount = buf.readVarInt();
    }
}
