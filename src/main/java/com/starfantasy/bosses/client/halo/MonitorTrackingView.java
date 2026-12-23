package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

final class MonitorTrackingView {
    private boolean tracking;
    private long transition,failedAt=-1;
    private float from;
    void clear(){failedAt=-1;tracking(false);}
    void confirmed(){failedAt=-1;tracking(true);}
    void fail(){tracking(false);failedAt=Util.getMillis();}
    boolean error(){return failedAt>=0&&Util.getMillis()-failedAt<3000;}
    boolean errorVisible(){return error()&&(Util.getMillis()-failedAt)%1000<500;}
    private void tracking(boolean value){if(tracking==value)return;from=blend();transition=Util.getMillis();tracking=value;}
    private float blend(){float t=Mth.clamp((Util.getMillis()-transition)/650F,0,1);return Mth.lerp(t*t*(3-2*t),from,tracking?1:0);}
    void render(GuiGraphics g,MonitorStaticTexture noise,int x,int y,int w,int h,boolean live,boolean submitting,String player,double[] coords){
        if(!live){
            float blend=blend();g.fill(x,y,x+w,y+h,0xFF071B28);
            if(blend>0)radar(g,x,y,w,h,blend);
            if(blend<1)noise.render(g,x,y,w,h,1-blend);
        }
        var font=Minecraft.getInstance().font;
        if(error()){
            if(errorVisible()){
                var lines=font.split(DimensionMonitorScreen.tr("failed"),Math.max(1,w-16));int ty=y+h/2-lines.size()*font.lineHeight/2;
                for(var line:lines){g.drawString(font,line,x+(w-font.width(line))/2,ty,0xFFFF6476,true);ty+=font.lineHeight;}
            }
        }else if(!live){
            Component text=DimensionMonitorScreen.tr(submitting?"connecting":tracking?"tracking":"no_signal");
            g.drawCenteredString(font,text,x+w/2,y+h/2-4,0xFFE1F6FF);
            if(tracking)g.drawCenteredString(font,font.substrByWidth(Component.literal(player),w-16).getString(),x+w/2,y+h/2+11,0xFF8AE1FF);
        }
        if(!live&&tracking&&coords!=null){
            int tx=x+w-8-coordinateWidth(coords);
            for(int i=0;i<3;i++)g.drawString(font,coordinate(i,coords[i]),tx,y+9+i*13,0xFFDCF5FF,true);
        }
    }
    static int coordinateWidth(double[] coords){if(coords==null)return 0;int width=0;for(int i=0;i<3;i++)width=Math.max(width,Minecraft.getInstance().font.width(coordinate(i,coords[i])));return width;}
    private static Component coordinate(int axis,double value){return Component.literal("XYZ".substring(axis,axis+1)+" "+(long)Math.floor(value)).withStyle(net.minecraft.ChatFormatting.BOLD);}
    private static void radar(GuiGraphics g,int x,int y,int w,int h,float opacity){
        g.flush();var v=g.bufferSource().getBuffer(RenderType.gui());var pose=g.pose().last().pose();
        float cx=x+w/2F,cy=y+h/2F+5,r=Math.min(w*.32F,h*.34F);int grid=alpha(0x45296079,opacity);
        for(float xx=x+w/2F%12;xx<x+w;xx+=12)line(v,pose,xx,y,xx,y+h,.5F,grid);
        for(float yy=y+h/2F%12;yy<y+h;yy+=12)line(v,pose,x,yy,x+w,yy,.5F,grid);
        for(float size:new float[]{.45F,.74F,1F})for(int i=0;i<96;i++){double a=i*Math.PI/48,b=(i+1)*Math.PI/48;line(v,pose,cx+Math.cos(a)*r*size,cy+Math.sin(a)*r*size,cx+Math.cos(b)*r*size,cy+Math.sin(b)*r*size,.6F,alpha(0xAA59B8D8,opacity));}
        line(v,pose,cx-r-6,cy,cx+r+6,cy,.5F,alpha(0x8857ADC9,opacity));line(v,pose,cx,cy-r-6,cx,cy+r+6,.5F,alpha(0x8857ADC9,opacity));
        double angle=Util.getMillis()/1600D;
        for(int i=0;i<36;i++){
            double a=angle-i*.018,b=a-.02;int color=alpha(0x225DD7FB,opacity*(1-i/36F));
            vertex(v,pose,cx,cy,color);vertex(v,pose,cx+Math.cos(b)*r,cy+Math.sin(b)*r,color);vertex(v,pose,cx+Math.cos(a)*r,cy+Math.sin(a)*r,color);vertex(v,pose,cx,cy,color);
        }
        line(v,pose,cx,cy,cx+Math.cos(angle)*r,cy+Math.sin(angle)*r,.8F,alpha(0xFF8CE8FF,opacity));
        for(int i=0;i<48;i++){double a=i*Math.PI/24;float outer=r+(i%4==0?3:1.5F);line(v,pose,cx+Math.cos(a)*r,cy+Math.sin(a)*r,cx+Math.cos(a)*outer,cy+Math.sin(a)*outer,.6F,alpha(0xCC79C9E3,opacity));}
        g.flush();
    }
    private static int alpha(int c,float a){return ((int)((c>>>24)*a)<<24)|(c&0xFFFFFF);}
    private static void line(VertexConsumer v,Matrix4f p,double x1,double y1,double x2,double y2,float width,int color){double length=Math.hypot(x2-x1,y2-y1);if(length==0)return;double dx=(y2-y1)*width/length/2,dy=(x1-x2)*width/length/2;vertex(v,p,x1-dx,y1-dy,color);vertex(v,p,x2-dx,y2-dy,color);vertex(v,p,x2+dx,y2+dy,color);vertex(v,p,x1+dx,y1+dy,color);}
    private static void vertex(VertexConsumer v,Matrix4f p,double x,double y,int c){v.vertex(p,(float)x,(float)y,0).color(c>>16&255,c>>8&255,c&255,c>>>24).endVertex();}
}
