package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.library.vfx.client.blade.DriveRibbonMeshRenderer;
import net.minecraft.client.renderer.RenderType;

final class ThreeRealmsMaterials extends RenderType {
    static final RenderType CRESCENT=create("starfantasy_bosses:three_realms_crescent",
            DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,VertexFormat.Mode.QUADS,256,true,true,
            CompositeState.builder().setTextureState(new TextureStateShard(DriveRibbonMeshRenderer.TEXTURE,false,false))
                    .setShaderState(RENDERTYPE_BEACON_BEAM_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
    private ThreeRealmsMaterials(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,
                                boolean sort,Runnable setup,Runnable clear){super(name,format,mode,size,crumbling,sort,setup,clear);}
}
