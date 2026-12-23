package com.starfantasy.bosses.effect;

import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

public final class DeniaArenaMembership {
    private static final String OWNER_KEY = "StarFantasyDeniaArenaOwner";
    private static final String DIMENSION_KEY = "StarFantasyDeniaArenaDimension";

    private DeniaArenaMembership() {
    }

    public static void apply(DeniaEntity owner, ServerPlayer player) {
        if (owner == null || player == null || !owner.isAlive() || !player.isAlive()
                || player.isCreative() || player.isSpectator()) {
            return;
        }
        if (player.hasEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get())
                && !isOwnedBy(player, owner)) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        data.putUUID(OWNER_KEY, owner.getUUID());
        data.putString(DIMENSION_KEY, owner.level().dimension().location().toString());
        if (!player.hasEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get())) {
            player.addEffect(new MobEffectInstance(
                    StarFantasyBossMobEffectRegistry.CAGED_BIRD.get(), -1, 0, false, false, true));
        }
    }

    public static boolean isOwnedBy(ServerPlayer player, DeniaEntity owner) {
        return owner != null && owner.getUUID().equals(ownerUuid(player));
    }

    public static boolean isCagedBy(ServerPlayer player, DeniaEntity owner) {
        return player.hasEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get())
                && isOwnedBy(player, owner);
    }

    public static UUID ownerUuid(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        return data.hasUUID(OWNER_KEY) ? data.getUUID(OWNER_KEY) : null;
    }

    public static String ownerDimension(ServerPlayer player) {
        return player.getPersistentData().getString(DIMENSION_KEY);
    }

    public static void clearFrom(ServerPlayer player) {
        if (player == null) {
            return;
        }
        CagedBirdMobEffect.runAuthorizedRemoval(
                () -> player.removeEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get()));
        clearMetadata(player);
    }

    public static void clearOwnedPlayers(DeniaEntity owner) {
        if (owner == null || owner.getServer() == null) {
            return;
        }
        UUID ownerUuid = owner.getUUID();
        for (ServerPlayer player : owner.getServer().getPlayerList().getPlayers()) {
            if (ownerUuid.equals(ownerUuid(player))) {
                clearFrom(player);
            }
        }
    }

    public static void clearMetadata(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.remove(OWNER_KEY);
        data.remove(DIMENSION_KEY);
    }
}
