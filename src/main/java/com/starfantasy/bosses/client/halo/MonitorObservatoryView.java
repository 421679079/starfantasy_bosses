package com.starfantasy.bosses.client.halo;

import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class MonitorObservatoryView {
    static void render(GuiGraphics g,int x,int y,int w,int h,ResourceLocation dimension,boolean live,boolean editing,int hold,int trackedWidth){
        var mc=Minecraft.getInstance();double seconds=Util.getMillis()/1000D;
        g.drawManaged(()->{
            for(int row=y;row<y+h;row+=3)g.fill(x,row,x+w,row+1,0x24000D18);
            int scan=y+(int)((seconds/5%1)*h);g.fill(x,scan,x+w,Math.min(y+h,scan+1),0x449FDFF2);
            g.renderOutline(x-1,y-1,w+2,h+2,0xFF4E879B);
            square(g,x+8,y+14,seconds*180,false);
            name(g,DimensionMonitorClient.dimensionName(dimension),x+17,y+8,live?w-88:trackedWidth>0?w-trackedWidth-32:w-24,seconds);
            if(!live||mc.level==null||mc.player==null)return;
            var biome=mc.level.getBiome(mc.player.blockPosition()).unwrapKey();
            Component biomeName=biome.map(key->Component.translatable("biome."+key.location().getNamespace()+"."+key.location().getPath().replace('/','.'))).orElse(Component.literal("—"));
            square(g,x+8,y+32,-seconds*180,true);name(g,biomeName,x+17,y+26,w-88,seconds+.3);
            var pos=mc.player.blockPosition();int[] values={pos.getX(),pos.getY(),pos.getZ()};int tx=x+w-62;
            for(int i=0;i<3;i++)flow(g,Component.literal("XYZ".substring(i,i+1)+" "+values[i]),tx,y+8+i*13,60,seconds+i*.2);
            radar(g,tx+20,y+72,17,mc.gameRenderer.getMainCamera().getYRot(),seconds);
            {
                var hint=DimensionMonitorScreen.tr(editing?"lock_mouse":"release_mouse").copy().withStyle(ChatFormatting.BOLD);int textWidth=mc.font.width(hint);
                int alpha=(int)(185+70*(.5+.5*Math.sin(seconds*Math.PI*2/2.4)));
                g.drawString(mc.font,hint,x+(w-textWidth)/2,y+h-16,(alpha<<24)|0xD8F3FF,true);
                if(!editing&&hold>0){g.fill(x+w/2-26,y+h-4,x+w/2+26,y+h-2,0x335A8593);g.fill(x+w/2-26,y+h-4,x+w/2-26+52*Math.min(20,hold)/20,y+h-2,0xFFD1F5FF);}
            }
        });
    }
    private static void name(GuiGraphics g,Component value,int x,int y,int maxWidth,double time){
        float scale=1.25F;g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(scale,scale,1);
        flow(g,value,0,0,(int)(maxWidth/scale),time);g.pose().popPose();
    }
    private static void flow(GuiGraphics g,Component value,int x,int y,int maxWidth,double time){
        var font=Minecraft.getInstance().font;var bold=value.copy().withStyle(ChatFormatting.BOLD);String text=font.substrByWidth(bold,Math.max(0,maxWidth)).getString();
        int dx=0;for(int index=0;index<text.length();){int code=text.codePointAt(index);String letter=new String(Character.toChars(code));var part=Component.literal(letter).withStyle(ChatFormatting.BOLD);double glow=Math.pow(.5+.5*Math.sin(time*Math.PI*2/3-dx*.09),6);int r=(int)(190+65*glow),green=(int)(226+29*glow);g.drawString(font,part,x+dx,y,0xFF0000FA|(r<<16)|(green<<8),true);dx+=font.width(part);index+=Character.charCount(code);}
    }
    private static void square(GuiGraphics g,int x,int y,double angle,boolean solid){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().mulPose(Axis.ZP.rotationDegrees((float)(angle%360)));if(solid)g.fill(-2,-2,3,3,0xFFB4ECFA);else g.renderOutline(-2,-2,5,5,0xFFC5F4FF);g.pose().popPose();}
    private static void radar(GuiGraphics g,int cx,int cy,int r,float yaw,double time){
        for(int row=-r;row<=r;row++){int span=(int)Math.sqrt(r*r-row*row);g.fill(cx-span,cy+row,cx+span+1,cy+row+1,0x9907151E);}
        for(int ring=1;ring<=3;ring++)MonitorGraphics.circle(g,cx,cy,r*ring/3,0xAA75AEC4);
        MonitorGraphics.line(g,cx-r,cy,cx+r,cy,0x77649AAC);MonitorGraphics.line(g,cx,cy-r,cx,cy+r,0x77649AAC);
        for(int i=0;i<12;i++){double a=i*Math.PI/6;MonitorGraphics.line(g,cx+Math.cos(a)*(r-2),cy+Math.sin(a)*(r-2),cx+Math.cos(a)*r,cy+Math.sin(a)*r,0xBBA3DCE3);}
        double sweep=time*Math.PI/2;for(int i=0;i<36;i++){double a=sweep-i*Math.PI/180;MonitorGraphics.line(g,cx,cy,cx+Math.cos(a)*(r-2),cy+Math.sin(a)*(r-2),((38-i)<<24)|0x74CEEE);}
        double a=Math.toRadians(yaw+90),dx=Math.cos(a),dy=Math.sin(a);MonitorGraphics.line(g,cx,cy,cx+dx*(r-3),cy+dy*(r-3),0xFFD6F7FF);
        MonitorGraphics.line(g,cx+dx*(r-3),cy+dy*(r-3),cx+dx*(r-9)-dy*3,cy+dy*(r-9)+dx*3,0xFFD6F7FF);MonitorGraphics.line(g,cx+dx*(r-3),cy+dy*(r-3),cx+dx*(r-9)+dy*3,cy+dy*(r-9)-dx*3,0xFFD6F7FF);g.fill(cx,cy,cx+1,cy+1,0xFFFFFFFF);
    }
    private MonitorObservatoryView(){}
}
