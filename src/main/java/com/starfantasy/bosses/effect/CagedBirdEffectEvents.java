package com.starfantasy.bosses.effect;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CagedBirdEffectEvents {
    private CagedBirdEffectEvents() {
    }

    @SubscribeEvent
    public static void onEffectRemove(MobEffectEvent.Remove event) {
        if (event.getEffect() != StarFantasyBossMobEffectRegistry.CAGED_BIRD.get()) {
            return;
        }
        if (event.getEntity().isAlive() && !CagedBirdMobEffect.isAuthorizedRemovalInProgress()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.hasEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get())) {
            DeniaArenaMembership.clearFrom(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ServerPlayer player)
                || player.tickCount % DeniaEntity.ARENA_MEMBERSHIP_CHECK_TICKS != 0) {
            return;
        }
        if (!player.hasEffect(StarFantasyBossMobEffectRegistry.CAGED_BIRD.get())) {
            DeniaArenaMembership.clearMetadata(player);
            return;
        }
        if (!player.isAlive()) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            DeniaArenaMembership.clearFrom(player);
            return;
        }

        UUID ownerUuid = DeniaArenaMembership.ownerUuid(player);
        String ownerDimension = DeniaArenaMembership.ownerDimension(player);
        String currentDimension = player.level().dimension().location().toString();
        if (ownerUuid == null || !currentDimension.equals(ownerDimension)
                || !(player.level() instanceof ServerLevel level)) {
            DeniaArenaMembership.clearFrom(player);
            return;
        }

        Entity entity = level.getEntity(ownerUuid);
        if (!(entity instanceof DeniaEntity owner) || !owner.isAlive() || owner.isRemoved()
                || !owner.isArenaActive()) {
            DeniaArenaMembership.clearFrom(player);
        }
    }
}
