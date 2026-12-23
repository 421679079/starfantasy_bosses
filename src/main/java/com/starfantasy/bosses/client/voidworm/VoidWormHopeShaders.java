package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VoidWormHopeShaders {
    static ShaderInstance plate,glow,haze;
    public static ShaderInstance softGlow(){return glow;}
    public static ShaderInstance translucentLight(){return plate;}
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("hope_plate"),DefaultVertexFormat.POSITION_TEX_COLOR),s->plate=s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("hope_glow"),DefaultVertexFormat.POSITION_TEX_COLOR),s->glow=s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("hope_haze"),DefaultVertexFormat.POSITION_TEX_COLOR),s->haze=s);
    }
    private VoidWormHopeShaders(){}
}
