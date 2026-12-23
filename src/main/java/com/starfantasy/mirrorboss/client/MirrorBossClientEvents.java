package com.starfantasy.mirrorboss.client;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossFurnitureEntityRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossItemRegistry;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = StarFantasyMirrorBossMod.CONTAINER_MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MirrorBossClientEvents {
    private MirrorBossClientEvents() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(MirrorBossClientEvents::registerItemProperties);
    }

    private static void registerItemProperties() {
        ItemProperties.register(MirrorBossItemRegistry.SHINING_FINALITY_BOW.get(),
                new ResourceLocation("minecraft", "pull"), (stack, level, entity, seed) -> {
                    if (entity instanceof MirrorBossEntity boss && boss.isMirrorBowVisualActive()) {
                        return 1.0F;
                    }
                    if (entity == null || entity.getUseItem() != stack) {
                        return 0.0F;
                    }
                    return (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks())
                            / (float) stack.getUseDuration();
                });
        ItemProperties.register(MirrorBossItemRegistry.SHINING_FINALITY_BOW.get(),
                new ResourceLocation("minecraft", "pulling"), (stack, level, entity, seed) ->
                        (entity instanceof MirrorBossEntity boss && boss.isMirrorBowVisualActive())
                                || (entity != null && entity.isUsingItem() && entity.getUseItem() == stack)
                                ? 1.0F : 0.0F);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MirrorBossFurnitureEntityRegistry.POWER_CHAIR_SEAT.get(), MirrorBossInvisibleRenderer::new);
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.registerRenderers(event);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.registerParticleProviders(event);
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager ->
                com.starfantasy.mirrorboss.client.blade.MirrorBladeAssets.clear());
    }
}
