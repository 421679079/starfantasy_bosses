package com.starfantasy.bosses.client.halo;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

final class CreationRealmMaterials extends RenderType {
    static final RenderType SOLID=make("creation_terminal",false), LIGHT=make("creation_realm_light",true);
    private static RenderType make(String name,boolean translucent){
        return create(name,DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,131072,false,translucent,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER)
                .setTransparencyState(translucent?TRANSLUCENT_TRANSPARENCY:NO_TRANSPARENCY)
                .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                .setWriteMaskState(translucent?COLOR_WRITE:COLOR_DEPTH_WRITE).createCompositeState(false));
    }
    private CreationRealmMaterials(String n,VertexFormat f,VertexFormat.Mode m,int size,
            boolean crumbling,boolean sort,Runnable setup,Runnable clear){super(n,f,m,size,crumbling,sort,setup,clear);}
}
