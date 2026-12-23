package com.starfantasy.mirrorboss.entity.furniture;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.registry.MirrorBossBlockRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossFurnitureEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

public class PowerChairSeatEntity extends Entity {
    private static final float MAX_PASSENGER_YAW_DELTA = 120.0F;
    private static final double MIRROR_BOSS_RIDING_Y_OFFSET = -0.35D;

    private BlockPos chairPos = BlockPos.ZERO;

    public PowerChairSeatEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
    }

    public PowerChairSeatEntity(Level level, BlockPos chairPos, Direction facing, Vec3 position) {
        this(MirrorBossFurnitureEntityRegistry.POWER_CHAIR_SEAT.get(), level);
        this.chairPos = chairPos.immutable();
        this.setPos(position);
        this.setYRot(facing.toYRot());
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;

        if (!this.level().isClientSide()
                && (this.getPassengers().isEmpty()
                || !this.level().getBlockState(this.chairPos).is(MirrorBossBlockRegistry.POWER_CHAIR.get()))) {
            this.discard();
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return (passenger instanceof Player || isMirrorBossPassenger(passenger))
                && this.getPassengers().isEmpty();
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0D;
    }

    @Override
    public void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        if (isMirrorBossPassenger(passenger)) {
            moveFunction.accept(passenger, this.getX(), this.getY() + MIRROR_BOSS_RIDING_Y_OFFSET, this.getZ());
            passenger.setYBodyRot(this.getYRot());
            this.clampPassengerYaw(passenger);
            return;
        }
        super.positionRider(passenger, moveFunction);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        passenger.setYBodyRot(this.getYRot());
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        this.clampPassengerYaw(passenger);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Direction direction = this.getDirection();
        Direction[] candidates = new Direction[]{
                direction,
                direction.getClockWise(),
                direction.getCounterClockWise(),
                direction.getOpposite()
        };
        for (Direction candidate : candidates) {
            Vec3 dismount = DismountHelper.findSafeDismountLocation(
                    passenger.getType(), this.level(), this.chairPos.relative(candidate), false);
            if (dismount != null) {
                return dismount.add(0.0D, 0.25D, 0.0D);
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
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
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.chairPos = new BlockPos(tag.getInt("ChairX"), tag.getInt("ChairY"), tag.getInt("ChairZ"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ChairX", this.chairPos.getX());
        tag.putInt("ChairY", this.chairPos.getY());
        tag.putInt("ChairZ", this.chairPos.getZ());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public boolean isForChair(BlockPos pos) {
        return this.chairPos.equals(pos);
    }

    public BlockPos getChairPos() {
        return this.chairPos;
    }

    public void releaseAndDiscard() {
        for (Entity passenger : this.getPassengers()) {
            passenger.stopRiding();
        }
        this.discard();
    }

    private void clampPassengerYaw(Entity passenger) {
        float yawDelta = Mth.wrapDegrees(passenger.getYRot() - this.getYRot());
        float clampedDelta = Mth.clamp(yawDelta, -MAX_PASSENGER_YAW_DELTA, MAX_PASSENGER_YAW_DELTA);
        passenger.yRotO += clampedDelta - yawDelta;
        passenger.setYRot(passenger.getYRot() + clampedDelta - yawDelta);
        passenger.setYHeadRot(passenger.getYRot());
        passenger.setYBodyRot(this.getYRot());
    }

    private static boolean isMirrorBossPassenger(Entity passenger) {
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(passenger.getType());
        return StarFantasyMirrorBossMod.id("mirror_boss").equals(entityId);
    }
}
