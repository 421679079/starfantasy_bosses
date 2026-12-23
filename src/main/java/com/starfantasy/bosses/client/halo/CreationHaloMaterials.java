package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.io.IOException;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CreationHaloMaterials extends RenderType {
    private static final ResourceLocation FLOW=StarFantasyBossesMod.id("textures/effect/creation_halo/flow.png");
    private static ShaderInstance shader;
    private static final Function<ResourceLocation,RenderType> BODY=Util.memoize(texture->create(
            "starfantasy_bosses:creation_halo",DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS,1024,false,false,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(CreationHaloMaterials::shader))
                    .setTextureState(MultiTextureStateShard.builder().add(texture,false,false).add(FLOW,true,false).build())
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

    public static RenderType body(ResourceLocation texture){return BODY.apply(texture);}
    private static ShaderInstance shader(){
        var mc=Minecraft.getInstance();
        double ticks=mc.level==null?0:Math.floorMod(mc.level.getGameTime(),4000)+mc.getFrameTime();
        if(shader!=null)shader.safeGetUniform("FlowOffset").set((float)(ticks*.00175),(float)(-ticks*.006));
        return shader;
    }
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("creation_halo"),
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP),loaded->shader=loaded);
    }
    private CreationHaloMaterials(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,
                                  boolean sort,Runnable setup,Runnable clear){super(name,format,mode,size,crumbling,sort,setup,clear);}
}
