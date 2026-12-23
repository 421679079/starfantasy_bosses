package com.starfantasy.bosses.client.fleurdelys;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.io.IOException;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class FleurdelysBladeClientEvents {
    @SubscribeEvent public static void shaders(RegisterShadersEvent e) throws IOException { FleurdelysBladeMaterials.register(e); }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(StarFantasyBossEntityRegistry.FLEURDELYS_BLADE.get(),FleurdelysBladeRenderer::new); }
}
