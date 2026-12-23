package com.starfantasy.bosses.item;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class IdealCityNecklaceItemEntity extends ItemEntity {
    private ItemEntity originalDrop;
    private boolean fakeAnimation;

    public IdealCityNecklaceItemEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
        setUnlimitedLifetime();
    }

    public IdealCityNecklaceItemEntity(Level level, Entity original, ItemStack stack) {
        this(StarFantasyBossEntityRegistry.IDEAL_CITY_NECKLACE_ITEM.get(), level);
        originalDrop = original instanceof ItemEntity item ? item : null;
        load(original.saveWithoutId(new CompoundTag()));
        setDeltaMovement(original.getDeltaMovement());
        setItem(stack.copy());
        setUnlimitedLifetime();
    }

    private boolean isFakeAnimation() {
        return fakeAnimation || originalDrop != null && originalDrop.getAge() >= originalDrop.lifespan - 1
                && originalDrop.saveWithoutId(new CompoundTag()).getShort("PickupDelay") == Short.MAX_VALUE;
    }

    @Override public void makeFakeItem() { fakeAnimation = true; super.makeFakeItem(); }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isFakeAnimation()) tag.putBoolean("IdealCityFakeAnimation", true);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fakeAnimation = tag.getBoolean("IdealCityFakeAnimation")
                || tag.getShort("PickupDelay") == Short.MAX_VALUE && tag.getShort("Age") >= lifespan - 1;
        if (!fakeAnimation) setUnlimitedLifetime();
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(DamageTypes.GENERIC_KILL) && amount >= Float.MAX_VALUE) {
            returnToOwner();
        }
        return false;
    }
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public boolean fireImmune() { return true; }

    @Override public void kill() {
        if (!level().isClientSide) returnToOwner();
    }

    private void returnToOwner() {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        if (isFakeAnimation()) { discard(); return; }
        UUID owner = DistantIdealCityNecklaceItem.ownerId(getItem());
        if (owner == null) { rescueUnboundDrop(); return; }
        ItemStack returned = getItem().copy();
        setItem(ItemStack.EMPTY);
        discard();
        IdealCityNecklaceReturns.get(level.getServer()).accept(level.getServer(), getUUID(), owner, returned);
    }

    private void rescueUnboundDrop() {
        if (getY() >= level().getMinBuildHeight()) return;
        int surface = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ());
        setPos(getX(), Math.min(level().getMaxBuildHeight() - 2,
                Math.max(level().getMinBuildHeight() + 16, surface + 1)), getZ());
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        hasImpulse = true;
    }

    @Override public void tick() {
        if (isFakeAnimation()) { discard(); return; }
        originalDrop = null;
        setUnlimitedLifetime();
        if (!level().isClientSide && getY() < level().getMinBuildHeight()) {
            returnToOwner();
            if (isRemoved()) return;
        }
        super.tick();
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
