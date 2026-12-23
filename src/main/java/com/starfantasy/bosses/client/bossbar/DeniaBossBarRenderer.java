package com.starfantasy.bosses.client.bossbar;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.DeniaHudTuning;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class DeniaBossBarRenderer {
    private static final ResourceLocation FRAME=texture("frame"), CRACK=texture("crack"), MASK=texture("mask"), STARS=texture("stars"), CORE=texture("core"),
            HAND=texture("hand"), RIBBON=texture("ribbon"), FULL=texture("posture_full"), EMPTY=texture("posture_empty");
    private static ShaderInstance fillShader;
    private static ResourceLocation texture(String name) { return StarFantasyBossesMod.id("textures/gui/denia/"+name+".png"); }
    @SubscribeEvent public static void shaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("denia_bossbar"),
                DefaultVertexFormat.POSITION_TEX_COLOR),shader->fillShader=shader);
    }
    @SubscribeEvent public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id(),"denia_bossbar",(gui,g,partial,w,h)->render(g,partial,w));
    }
    public static void render(GuiGraphics g,float partial,int width) {
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.options.hideGui)return;
        double now=mc.level.getGameTime()+partial,seconds=now/20;
        float responsive=com.starfantasy.bosses.config.BossHudScale.forWidth(mc.getWindow().getWidth());
        double pixels=DeniaHudTuning.PIXELS_PER_ART_PIXEL*responsive;
        float scale=(float)Math.min(pixels/mc.getWindow().getGuiScale(),width/1000.0);
        float top=(float)(DeniaHudTuning.TOP*responsive/mc.getWindow().getGuiScale());
        int row=0;
        g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1,1,1,1);
        for(var bar:DeniaBossBarClientState.BARS.values()) {
            if(!(mc.level.getEntity(bar.entityId) instanceof DeniaEntity boss))continue;
            bar.sample(boss,now);if(!bar.visible(now))continue;
            var pose=g.pose();pose.pushPose();pose.translate(width/2F,top+(150+row*410)*scale,0);pose.scale(scale,scale,1);pose.translate(-500,-250,0);
            double tick=bar.animationTick(now),opening=smooth((tick-40)/10),p=Mth.clamp((tick-40)/10,0,1);
            if(bar.active&&tick<40)crack(pose,tick/40,1);
            else {
                double breath=seconds*Math.PI*2/DeniaHudTuning.HAND_SECONDS;
                hand(pose,730,160,0,breath,p,true);hand(pose,270,340,Math.PI,breath+Math.PI,p,true);
                hand(pose,730,160,0,breath,p,false);hand(pose,270,340,Math.PI,breath+Math.PI,p,false);
                pose.pushPose();pose.translate(0,250,0);pose.scale(1,(float)Math.max(.012,opening),1);pose.translate(0,-250,0);
                fill(pose,bar.health,seconds,false);image(pose,FRAME,0,0,1000,500,1);
                fill(pose,bar.health,seconds,true);pose.popPose();
                if(tick<50)crack(pose,bar.active?1:bar.exitCrack,(1-opening)*(bar.exitOpening==0&&!bar.active?1-Mth.clamp((now-bar.exit)/10,0,1):1));
                posture(pose,bar,opening,seconds);
                names(g,bar.name,opening,seconds);g.flush();
            }
            pose.popPose();row++;
        }
        RenderSystem.setShaderColor(1,1,1,1);RenderSystem.enableDepthTest();RenderSystem.disableBlend();
    }
    private static double smooth(double t) { t=Mth.clamp(t,0,1);return t*t*(3-2*t); }
    private static void crack(PoseStack pose,double grow,double alpha) {
        if(grow<=0||alpha<=0)return;
        pose.pushPose();pose.translate(500,250,0);pose.scale((float)smooth(grow),1,1);pose.translate(-500,-250,0);
        image(pose,CRACK,0,0,1000,500,alpha);pose.popPose();
    }
    private static void fill(PoseStack pose,float health,double seconds,boolean edgeOnly) {
        if(fillShader==null||health<=0||edgeOnly&&health>=1)return;
        int texture=RenderSystem.getShaderTexture(0),overlay=RenderSystem.getShaderTexture(1),lightmap=RenderSystem.getShaderTexture(2);
        try {
            RenderSystem.setShader(()->fillShader);
            RenderSystem.setShaderTexture(0,MASK);RenderSystem.setShaderTexture(1,STARS);RenderSystem.setShaderTexture(2,CORE);
            fillShader.safeGetUniform("Health").set(health);
            fillShader.safeGetUniform("EdgeOnly").set(edgeOnly?1F:0F);
            fillShader.safeGetUniform("Scroll").set((float)((seconds*DeniaHudTuning.STAR_SPEED)%1024));
            fillShader.safeGetUniform("RingAngle").set((float)((seconds%DeniaHudTuning.RING_SECONDS)*Math.PI*2/DeniaHudTuning.RING_SECONDS));
            fillShader.safeGetUniform("EdgePhase").set((float)((seconds%DeniaHudTuning.HEALTH_EDGE_FLOW_SECONDS)*Math.PI*2/DeniaHudTuning.HEALTH_EDGE_FLOW_SECONDS));
            fillShader.safeGetUniform("EdgeHalfWidth").set(DeniaHudTuning.HEALTH_EDGE_HALF_WIDTH);
            quad(pose,0,0,1000,500,0,0,1,1,1);
        } finally {
            RenderSystem.setShaderTexture(0,texture);RenderSystem.setShaderTexture(1,overlay);RenderSystem.setShaderTexture(2,lightmap);
        }
    }
    private static void image(PoseStack pose,ResourceLocation texture,double x,double y,double w,double h,double alpha) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,texture);
        quad(pose,x,y,w,h,0,0,1,1,alpha);
    }
    private static void quad(PoseStack pose,double x,double y,double w,double h,float u0,float v0,float u1,float v1,double alpha) {
        var b=Tesselator.getInstance().getBuilder();b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f matrix=pose.last().pose();
        vertex(b,matrix,x,y+h,u0,v1,alpha);vertex(b,matrix,x+w,y+h,u1,v1,alpha);vertex(b,matrix,x+w,y,u1,v0,alpha);vertex(b,matrix,x,y,u0,v0,alpha);
        BufferUploader.drawWithShader(b.end());
    }
    private static void vertex(BufferBuilder b,Matrix4f m,double x,double y,float u,float v,double a) {
        b.vertex(m,(float)x,(float)y,0).uv(u,v).color(1F,1F,1F,(float)a).endVertex();
    }
    private static void hand(PoseStack pose,double tx,double ty,double rotation,double phase,double progress,boolean ribbon) {
        double p=smooth(progress),scale=.656*p;if(scale<.002)return;
        double breath=Math.sin(phase)*p,fromX=tx>500?650:350;
        pose.pushPose();pose.translate(Mth.lerp(p,fromX,tx)-breath*4.5,Mth.lerp(p,250,ty)+breath*8.5,0);
        pose.mulPose(Axis.ZP.rotation((float)(rotation+Math.toRadians(-12*(1-p))+breath*.026)));
        float s=(float)(scale*(1+.022*breath));pose.scale(s,s,1);
        if(ribbon)ribbon(pose,phase);else image(pose,HAND,-110,-110,220,220,1);
        pose.popPose();
    }
    private record Point(double x,double y) {}
    private record Section(Point a,Point b,double depth,double t) {}
    private record Segment(Section a,Section b) { double depth(){return(a.depth+b.depth)/2;} }
    private static Point bez(double[] p,double t) {
        double s=1-t;return new Point(s*s*s*p[0]+3*s*s*t*p[2]+3*s*t*t*p[4]+t*t*t*p[6],s*s*s*p[1]+3*s*s*t*p[3]+3*s*t*t*p[5]+t*t*t*p[7]);
    }
    private static Point axis(double t) {return t<.59?bez(new double[]{76,75,204,128,205,281,27,278},t/.59):bez(new double[]{27,278,-38,276,-105,177,-190,222},(t-.59)/.41);}
    private static Section section(double t,double phase) {
        Point p=axis(t),a=axis(Math.max(0,t-.001)),b=axis(Math.min(1,t+.001));double dx=b.x-a.x,dy=b.y-a.y,len=Math.max(1e-6,Math.hypot(dx,dy)),nx=-dy/len,ny=dx/len;
        double twist=t*Math.PI*2*1.6+.18*Math.sin(phase),wave=6*Math.sin(t*8-phase*.55)*Math.sin(t*Math.PI/2);
        double width=43*(1-.18*t)*Math.cos(twist),offset=19*Math.sin(twist)*Math.min(1,t*12),cx=p.x+nx*(offset+wave),cy=p.y+ny*(offset+wave);
        return new Section(new Point(cx+nx*width/2,cy+ny*width/2),new Point(cx-nx*width/2,cy-ny*width/2),Math.sin(twist),t);
    }
    private static void ribbon(PoseStack pose,double phase) {
        List<Segment> parts=new ArrayList<>(160);Section a=section(0,phase);
        for(int i=1;i<=160;i++){Section b=section(i/160.0,phase);parts.add(new Segment(a,b));a=b;}
        parts.sort(Comparator.comparingDouble(Segment::depth));
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,RIBBON);
        var out=Tesselator.getInstance().getBuilder();out.begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_TEX_COLOR);var m=pose.last().pose();
        for(var part:parts){var x=part.a;var y=part.b;double alpha=(.78+.17*part.depth())*Math.min(1,(1-x.t)*8+.03);
            vertex(out,m,x.a.x,x.a.y,(float)x.t,0,alpha);vertex(out,m,y.a.x,y.a.y,(float)y.t,0,alpha);vertex(out,m,y.b.x,y.b.y,(float)y.t,1,alpha);
            vertex(out,m,x.a.x,x.a.y,(float)x.t,0,alpha);vertex(out,m,y.b.x,y.b.y,(float)y.t,1,alpha);vertex(out,m,x.b.x,x.b.y,(float)x.t,1,alpha);}
        BufferUploader.drawWithShader(out.end());
        RenderSystem.enableCull();
    }
    private static void posture(PoseStack pose,DeniaBossBarClientState.Bar bar,double progress,double seconds) {
        if(progress<=0||!bar.postureVisible)return;
        int count=Math.max(1,bar.max);double s=44.0/150;
        float remaining=Mth.clamp(bar.postureRatio,0,1)*count;
        for(int i=0;i<count;i++) {
            double wave=Math.sin(seconds*Math.PI*2/DeniaHudTuning.POSTURE_WAVE_SECONDS
                    -i*DeniaHudTuning.POSTURE_WAVE_PHASE_STEP)*DeniaHudTuning.POSTURE_WAVE_AMPLITUDE*progress;
            double x=500-count*22+i*44-32*s,y=DeniaHudTuning.POSTURE_Y+(1-progress)*12-32*s+wave;
            float filled=Mth.clamp(remaining-(count-1-i),0,1);
            image(pose,filled>=.99999F?FULL:EMPTY,x,y,214*s,280*s,progress);
            if(filled>.00001F&&filled<.99999F) {
                float cut=1-filled;
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,FULL);
                quad(pose,x+214*s*cut,y,214*s*filled,280*s,cut,0,1,1,progress);
            }
        }
    }
    private static void names(GuiGraphics g,String name,double progress,double seconds) {
        if(progress<=0)return;
        String[] parts=name.split("[·•・,，|｜:：]",2);var font=Minecraft.getInstance().font;
        for(int side=0;side<parts.length;side++){
            String text=parts[side].strip();if(text.isEmpty())continue;
            float fontWidth=font.width(text),factor=(float)(Math.min(4,260/Math.max(1,fontWidth))
                    * DeniaHudTuning.NAME_SIZE / DeniaHudTuning.SIZE),anchor=side==0?455:545;
            float x=side==0?anchor-fontWidth*factor:anchor,y=(float)(153+(1-progress)*7)-font.lineHeight*factor/2;
            var pose=g.pose();pose.pushPose();pose.translate(x,y,0);pose.scale(factor,factor,1);
            float pen=0;int[] codePoints=text.codePoints().toArray();
            for(int code:codePoints){String glyph=new String(Character.toChars(code));float gw=font.width(glyph);
                double distance=side==0?fontWidth-pen-gw*.5:pen+gw*.5;
                if(distance<=fontWidth*progress){int color=nameColor((x+(pen+gw*.5)*factor-315)/4,seconds);int alpha=Math.max(4,(int)(progress*255));
                    g.drawString(font,glyph,Math.round(pen),0,(alpha<<24)|color,true);}
                pen+=gw;}
            pose.popPose();
        }
    }
    private static int nameColor(double x,double seconds) {
        double p=smooth((1+Math.cos(x*.13-seconds*2.7))*.5);int[] colors={0x927fe0,0xbeadff,0xf3eeff};int part=p<.5?0:1;double t=p<.5?p*2:p*2-1;
        int color=0;for(int shift:new int[]{16,8,0})color|=(int)Math.round(Mth.lerp(t,(colors[part]>>shift)&255,(colors[part+1]>>shift)&255))<<shift;return color;
    }
    private DeniaBossBarRenderer() {}
}
