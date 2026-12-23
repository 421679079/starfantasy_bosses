package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.client.renderer.RenderType;

final class VoidWormExecutionRenderType extends RenderType {
    private static final TransparencyStateShard ADDITIVE=new TransparencyStateShard("execution_cleave_additive",()->{
        RenderSystem.enableBlend();RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,GlStateManager.DestFactor.ONE);
    },()->{RenderSystem.disableBlend();RenderSystem.defaultBlendFunc();});
    static final RenderType CLEAVE=create("starfantasy_bosses:execution_cleave",DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS,8192,false,true,CompositeState.builder()
                    .setTextureState(new TextureStateShard(StarFantasyBossesMod.id("textures/effect/void_worm_execution_cleave.png"),false,false))
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER).setTransparencyState(ADDITIVE).setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    private VoidWormExecutionRenderType(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,boolean sorted,Runnable setup,Runnable clear){super(name,format,mode,size,crumbling,sorted,setup,clear);}
}
