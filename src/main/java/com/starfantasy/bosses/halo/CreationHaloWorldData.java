package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

public final class CreationHaloWorldData extends SavedData {
    public static final String REWARD_TAG = "StarFantasyCreationReward";
    private boolean obtained;
    public static CreationHaloWorldData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CreationHaloWorldData::load,
                CreationHaloWorldData::new, "starfantasy_bosses_creation_halo");
    }
    public static CreationHaloWorldData load(CompoundTag tag) {
        var data = new CreationHaloWorldData();
        data.obtained = tag.getBoolean("Obtained");
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) { tag.putBoolean("Obtained", obtained); return tag; }
    public boolean obtained() { return obtained; }
    public void markObtained() { obtained = true; setDirty(); }

    public static boolean dropReward(LivingEntity boss) {
        if (!(boss.level() instanceof ServerLevel level)) return false;
        var data = get(level.getServer());
        if (ItemConfig.creationHaloUnique() && data.obtained) return false;
        var stack = new ItemStack(MirrorBossItemRegistry.HALO_OF_CREATION.get());
        stack.getOrCreateTag().putBoolean(REWARD_TAG, true);
        var drop = new com.starfantasy.bosses.item.CreationHaloItemEntity(
                com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry.CREATION_HALO_ITEM.get(), level);
        drop.setPos(boss.position());
        drop.setItem(stack);
        drop.setDefaultPickUpDelay();
        if (boss.captureDrops() != null) { boss.captureDrops().add(drop); return true; }
        return level.addFreshEntity(drop);
    }
}
