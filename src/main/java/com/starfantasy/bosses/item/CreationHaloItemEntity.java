package com.starfantasy.bosses.item;

import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class CreationHaloItemEntity extends ItemEntity {
    private ItemEntity originalDrop;
    private boolean fakeAnimation;

    public CreationHaloItemEntity(EntityType<? extends ItemEntity> type, Level level) {
        super(type, level);
        setUnlimitedLifetime();
    }

    public CreationHaloItemEntity(Level level, Entity original, ItemStack stack) {
        this(StarFantasyBossEntityRegistry.CREATION_HALO_ITEM.get(), level);
        originalDrop = original instanceof ItemEntity item ? item : null;
        load(original.saveWithoutId(new CompoundTag()));
        setDeltaMovement(original.getDeltaMovement());
        setItem(stack.copy());
        setUnlimitedLifetime();
    }

    private boolean fake() {
        return fakeAnimation || originalDrop != null && originalDrop.getAge() >= originalDrop.lifespan - 1
                && originalDrop.saveWithoutId(new CompoundTag()).getShort("PickupDelay") == Short.MAX_VALUE;
    }
    @Override public void makeFakeItem() { fakeAnimation = true; super.makeFakeItem(); }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CreationHaloFake", fake());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fakeAnimation = tag.getBoolean("CreationHaloFake")
                || tag.getShort("PickupDelay") == Short.MAX_VALUE && tag.getShort("Age") >= lifespan - 1;
        if (!fakeAnimation) setUnlimitedLifetime();
    }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }
    @Override public boolean fireImmune() { return true; }

    @Override public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level() instanceof net.minecraft.server.level.ServerLevel server
                && getItem().getTag() != null && getItem().getTag().getBoolean(com.starfantasy.bosses.halo.CreationHaloWorldData.REWARD_TAG)) {
            com.starfantasy.bosses.halo.CreationHaloWorldData.get(server.getServer()).markObtained();
            getItem().removeTagKey(com.starfantasy.bosses.halo.CreationHaloWorldData.REWARD_TAG);
        }
    }

    @Override public void tick() {
        if (fake()) { discard(); return; }
        originalDrop = null;
        setUnlimitedLifetime();
        if (!level().isClientSide && getY() < level().getMinBuildHeight()) {
            int surface = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ());
            setPos(getX(), Math.min(level().getMaxBuildHeight() - 2,
                    Math.max(level().getMinBuildHeight() + 16, surface + 1)), getZ());
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
            hasImpulse = true;
        }
        super.tick();
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
