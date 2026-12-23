package com.starfantasy.bosses.outworld.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.outworld.OutWorlds;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.library.sky.client.StarFantasySkyRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OutWorldClientEvents {
    private OutWorldClientEvents() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(
                    StarFantasyBossBlockRegistry.OUT_WORLD_SHIELD_GRID.get(),
                    RenderType.translucent()
            );
            ItemBlockRenderTypes.setRenderLayer(StarFantasyBossBlockRegistry.CREATION_REALM_SHIELD.get(), RenderType.translucent());
            StarFantasySkyRenderer.registerManagedDimension(com.starfantasy.bosses.halo.CreationRealm.KEY.location());
            StarFantasySkyRenderer.registerVanillaPipelineDimension(com.starfantasy.bosses.halo.CreationRealm.KEY.location());
            StarFantasySkyRenderer.registerManagedDimension(OutWorlds.OUT_WORLD.location());
            StarFantasySkyRenderer.registerVanillaPipelineDimension(OutWorlds.OUT_WORLD.location());
        });
    }

    @SubscribeEvent
    public static void registerDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(StarFantasyBossesMod.id("out_world"), new OutWorldDimensionEffects());
        event.register(StarFantasyBossesMod.id("creation_vortex"), new OutWorldDimensionEffects());
    }
}
