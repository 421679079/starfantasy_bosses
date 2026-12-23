package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import java.io.IOException;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class SeraphShieldMaterials extends RenderType {
    private static ShaderInstance shader,light,fabric;
    private static final TransparencyStateShard ADD=new TransparencyStateShard("seraph_add",()->{
        RenderSystem.enableBlend();RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE);
    },()->{RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();});
    public static final RenderType BODY=make("seraph_body",TRANSLUCENT_TRANSPARENCY,true);
    public static final RenderType LIGHT=make("seraph_light",ADD,false);
    public static final RenderType FABRIC=create("seraph_fabric",DefaultVertexFormat.POSITION_COLOR_TEX,
            VertexFormat.Mode.QUADS,65536,false,true,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(()->fabric)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    static void fabricTime(float seconds,float reveal,float opacity,boolean clearCenter){
        if(fabric==null)return;
        var time=fabric.getUniform("EffectTime");if(time!=null)time.set(seconds);
        var open=fabric.getUniform("Reveal");if(open!=null)open.set(reveal);
        var visibility=fabric.getUniform("ViewOpacity");if(visibility!=null)visibility.set(opacity);
        var center=fabric.getUniform("ClearCenter");if(center!=null)center.set(clearCenter?1F:0F);
    }
    private static RenderType make(String name,TransparencyStateShard blend,boolean sorted){return create(name,
            DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,65536,false,sorted,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(()->sorted?shader:light)).setTransparencyState(blend).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));}
    @SubscribeEvent public static void shaders(RegisterShadersEvent e)throws IOException{
        e.registerShader(new ShaderInstance(e.getResourceProvider(),StarFantasyBossesMod.id("seraph_shield"),DefaultVertexFormat.POSITION_COLOR),s->shader=s);
        e.registerShader(new ShaderInstance(e.getResourceProvider(),StarFantasyBossesMod.id("seraph_shield_light"),DefaultVertexFormat.POSITION_COLOR),s->light=s);
        e.registerShader(new ShaderInstance(e.getResourceProvider(),StarFantasyBossesMod.id("seraph_shield_fabric"),DefaultVertexFormat.POSITION_COLOR_TEX),s->fabric=s);
    }
    private SeraphShieldMaterials(String name,VertexFormat f,VertexFormat.Mode mode,int size,boolean crumbling,boolean sorted,Runnable start,Runnable end){super(name,f,mode,size,crumbling,sorted,start,end);}
}
