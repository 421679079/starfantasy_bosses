package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

final class MonitorStaticTexture implements AutoCloseable {
    private static final int W=64,H=48;
    private DynamicTexture texture;private ResourceLocation id;private long frame=Long.MIN_VALUE;
    void render(GuiGraphics g,int x,int y,int width,int height){
        render(g,x,y,width,height,1);
    }
    void render(GuiGraphics g,int x,int y,int width,int height,float opacity){
        long next=Util.getMillis()/100;
        if(texture==null){
            texture=new DynamicTexture(new NativeImage(W,H,false));
            id=Minecraft.getInstance().getTextureManager().register("dimension_monitor_static",texture);
        }
        if(frame!=next){
            frame=next;int seed=(int)(frame^(frame>>>32))|1;var pixels=texture.getPixels();
            for(int row=0;row<H;row++)for(int col=0;col<W;col++){
                seed^=seed<<13;seed^=seed>>>17;seed^=seed<<5;
                int shade=24+((seed>>>24)&63),band=(row+frame)%H<2?14:0;
                int r=shade+band,gc=shade+12+band,b=shade+21+band;
                pixels.setPixelRGBA(col,row,0xFF000000|(b<<16)|(gc<<8)|r);
            }
            texture.upload();
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.setColor(1,1,1,opacity);
        g.blit(id,x,y,width,height,0,0,W,H,W,H);
        g.setColor(1,1,1,1);
        for(int row=y;row<y+height;row+=3)g.fill(x,row,x+width,row+1,((int)(24*opacity)<<24)|0x03111C);
    }
    @Override public void close(){
        if(id!=null)Minecraft.getInstance().getTextureManager().release(id);
        id=null;texture=null;frame=Long.MIN_VALUE;
    }
}
