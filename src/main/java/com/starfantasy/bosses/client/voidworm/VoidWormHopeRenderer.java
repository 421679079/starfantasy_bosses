package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import static com.starfantasy.bosses.client.voidworm.VoidWormHopeResources.*;

final class VoidWormHopeRenderer {
    static final double W=1920,H=1080,NETHER_START=18,CROSSFADE=1.2;
    private com.starfantasy.bosses.entity.voidworm.VoidWormHopeTiming timing=com.starfantasy.bosses.entity.voidworm.VoidWormHopeTiming.DEFAULT;
    private static final double netherSeconds=5,endSeconds=4;
    private Matrix4f matrix;
    private double opacity;
    private boolean screenBatch;
    private final double[] trailX=new double[49],trailY=new double[49];
    private final double[][] tips=new double[108][4];
    void loadSettings() {
        timing=settings().timing();
    }
    private double endStart(){return NETHER_START+netherSeconds;}
    private double bloomStart(){return endStart()+endSeconds;}
    double durationTicks(){return timing.durationTicks();}
    double startTicks(){return timing.startTicks();}
    static double viewportScale(double width,double height){return Math.min(width/W,height/H);}
    void render(GuiGraphics gui,float movieTicks) {
        var mc=Minecraft.getInstance();int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();
        double t=timing.sourceTime(movieTicks/20.0);
        opacity=1-clamp((movieTicks-durationTicks())/com.starfantasy.bosses.entity.voidworm.VoidWormHopeTimeline.WORLD_FADE);
        gui.flush();gui.pose().pushPose();gui.pose().translate(0,0,1100);
        if(movieTicks>=durationTicks()) {
            gui.fill(0,0,width,height,((int)Math.round(opacity*255)<<24)|0xFFFFFF);
            gui.flush();gui.pose().popPose();return;
        }
        gui.fill(0,0,width,height,((int)Math.round(opacity*255))<<24);gui.flush();
        if(movieTicks<0||!ready()){gui.pose().popPose();return;}
        double scale=viewportScale(width,height),left=(width-W*scale)/2,top=(height-H*scale)/2;
        gui.enableScissor((int)Math.ceil(left),(int)Math.ceil(top),(int)Math.floor(left+W*scale),(int)Math.floor(top+H*scale));
        gui.pose().translate(left,top,0);gui.pose().scale((float)scale,(float)scale,1);
        matrix=gui.pose().last().pose();
        RenderSystem.enableBlend();RenderSystem.disableDepthTest();RenderSystem.setShaderColor(1,1,1,1);
        try {
            double n=smooth(NETHER_START,NETHER_START+CROSSFADE,t),e=smooth(endStart(),endStart()+CROSSFADE,t);
            if(n<1)overworld(Math.min(t,NETHER_START));
            if(n>0&&e<1)pan(1,clamp((t-NETHER_START)/netherSeconds),true,n);
            if(e>0)pan(2,clamp((t-endStart())/endSeconds),false,e);
            sharedLight(t);
            RenderSystem.defaultBlendFunc();
        }finally {
            RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(1,1,1,1);RenderSystem.enableDepthTest();
            gui.pose().popPose();gui.disableScissor();
        }
        double white=smooth(bloomStart(),bloomStart()+3,t)*opacity;
        if(white>0){gui.pose().pushPose();gui.pose().translate(0,0,1100);
            gui.fill(0,0,width,height,((int)Math.round(white*255)<<24)|0xFFFFFF);gui.flush();gui.pose().popPose();}
    }
    private void overworld(double t) {
        double z=zoom(t),cy=cameraY(t);photo(0,960,cy,z,1);
        additive();var b=textureBatch(GLOW);
        double warm=smooth(1,8,t)*(1-smooth(11,15,t));
        for(int i=0;i<36;i++) {
            int p=i*6;double x=960-(95+805*random(p+9)),y=842+213*random(p+90)-45;
            glow(b,960+(x-960)*z,540+(y-cy)*z,(18+random(i+41)*13)*z,warm*.11*(.8+.2*Math.sin(t*1.6+i)));
        }
        finish(b);
        b=colorBatch();double gate=smooth(.3,3,t)*(1-smooth(16,19,t));
        for(int i=0;i<110;i++) {
            double x=random(i+230)*W,y=(random(i+480)*H-t*mix(5,21,random(i+951))+H*4)%H,r=mix(.6,2.4,random(i+890));
            rect(b,x,y,r,r,0xFFD886,gate*(.15+.16*Math.sin(t+x)));
        }
        finish(b);
    }
    private static double zoom(double t){return 1.012+2.42*smooth(0,18.6,t);}
    private static double cameraY(double t){double z=zoom(t);return Math.max(H/(2*z),Math.min(H-H/(2*z),540+51*smooth(0,7.6,t)-420*smooth(7.3,18.2,t)));}
    private void pan(int index,double p,boolean reverse,double alpha) {
        double z=1.18,margin=W/(2*z)+4;
        photo(index,reverse?mix(W-margin,margin,p):mix(margin,W-margin,p),H/2,z,alpha);
    }
    private void photo(int index,double cx,double cy,double z,double alpha) {
        RenderSystem.defaultBlendFunc();var b=textureBatch(PLATES[index]);
        double aspect=aspect(index),u=1,v=1;if(aspect>W/H)u=(W/H)/aspect;else v=aspect/(W/H);
        textured(b,W/2-cx*z,H/2-cy*z,W*z,H*z,(1-u)/2,(1-v)/2,(1+u)/2,(1+v)/2,alpha);
        finish(b);
    }
    private void sharedLight(double t) {
        double first=Math.min(t,NETHER_START),z=zoom(first),cy=cameraY(first);
        double anchor=smooth(13,17.8,t),power=smooth(.8,8,t),lift=smooth(8,16,t),ba=t-bloomStart(),bloom=smooth(0,2.1,ba);
        double cx=mix(960+Math.sin(first*.4)*2*smooth(8,12,first)*z,960,anchor);
        double y=601-506*smooth(8,18.1,first),centerY=mix(mix(540+(y-cy)*z,145,anchor),330,bloom);
        double radius=mix(mix(z*(19+power*27+lift*13),140+smooth(NETHER_START,bloomStart(),t)*20,anchor),560,bloom);
        double flow=smooth(.7,3,t)*(1-.4*smooth(15,18,t))*(1-smooth(1.3,2.2,ba));
        additive();var b=colorBatch();
        for(int i=0;i<108;i++) {
            tips[i][3]=0;double age=t-random(i+1700)*4;if(age<0)continue;
            double u=fract(age/mix(3.2,6.2,random(i+1900))),angle=random(i+1500)*Math.PI*2,dx=Math.cos(angle),dy=Math.sin(angle);
            double ex=(dx>=0?W+160-cx:cx+160)/Math.max(.01,Math.abs(dx));
            double ey=(dy>=0?H+160-centerY:centerY+160)/Math.max(.01,Math.abs(dy));
            double distance=Math.min(ex,ey),bend=distance*mix(.4,.95,random(i+2100))*(i%3==0?-1:1);
            double ax=cx+dx*distance,ay=centerY+dy*distance;
            double bx=cx+dx*distance*.74-dy*bend,by=centerY+dy*distance*.74+dx*bend;
            double ccx=cx+dx*distance*.16-dy*bend*.4,ccy=centerY+dy*distance*.16+dx*bend*.4;
            boolean ribbon=i<10;int segments=ribbon?48:12;double tail=ribbon?.58:.06,progress=1-Math.pow(1-u,1.15);
            double alpha=flow*smooth(0,.065,u)*(1-smooth(.88,1,u)),size=mix(.8,2.1,random(i+2300));
            for(int k=0;k<=segments;k++) {
                double p=clamp(progress-tail*(1-k/(double)segments));
                trailX[k]=bezier(ax,bx,ccx,cx,p);trailY[k]=bezier(ay,by,ccy,centerY,p);
            }
            for(int layer=0;layer<(ribbon?3:2);layer++) {
                double width=ribbon?(layer==0?35:layer==1?14:3):(layer==0?5:size);
                double strength=ribbon?(layer==0?.025:layer==1?.09:.62):(layer==0?.055:.55);
                for(int k=1;k<=segments;k++)segment(b,trailX[k-1],trailY[k-1],trailX[k],trailY[k],width,
                        alpha*strength*Math.pow((k-1)/(double)segments,1.6),alpha*strength*Math.pow(k/(double)segments,1.6));
            }
            tips[i][0]=trailX[segments];tips[i][1]=trailY[segments];tips[i][2]=ribbon?17:size*4;tips[i][3]=alpha*(ribbon?.34:.45);
        }
        finish(b);b=textureBatch(GLOW);
        for(var tip:tips)if(tip[3]>0)glow(b,tip[0],tip[1],tip[2],tip[3]);
        glow(b,cx,centerY,radius*3.5,power*(.42+bloom*.2));finish(b);
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
        rotatedHaze(cx,centerY,radius*6,t*.105,1.16,.92,power*.8);
        rotatedHaze(cx,centerY,radius*5,-t*.105*.38+.8,1.1,.9,power*.32);
        additive();b=textureBatch(GLOW);glow(b,cx,centerY,radius*.77,power*.86);finish(b);
    }
    private void rotatedHaze(double x,double y,double size,double angle,double sx,double sy,double alpha) {
        var saved=matrix;matrix=new Matrix4f(matrix).translate((float)x,(float)y,0).rotateZ((float)angle).scale((float)sx,(float)sy,1);
        var b=textureBatch(HAZE);textured(b,-size/2,-size/2,size,size,0,0,1,1,alpha);finish(b);matrix=saved;
    }
    private BufferBuilder textureBatch(ResourceLocation texture) {
        screenBatch=texture.equals(HAZE);
        var shader=screenBatch?VoidWormHopeShaders.haze:texture.equals(GLOW)?VoidWormHopeShaders.glow:VoidWormHopeShaders.plate;
        RenderSystem.setShader(()->shader);RenderSystem.setShaderTexture(0,texture);
        var b=Tesselator.getInstance().getBuilder();b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);return b;
    }
    private static BufferBuilder colorBatch() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);var b=Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);return b;
    }
    private static void finish(BufferBuilder b){BufferUploader.drawWithShader(b.end());}
    private static void additive(){RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);}
    private void textured(BufferBuilder b,double x,double y,double w,double h,double u0,double v0,double u1,double v1,double alpha) {
        int a=(int)Math.round(clamp(alpha*opacity)*255);
        int color=screenBatch?a:255;
        b.vertex(matrix,(float)x,(float)(y+h),0).uv((float)u0,(float)v1).color(color,color,color,a).endVertex();
        b.vertex(matrix,(float)(x+w),(float)(y+h),0).uv((float)u1,(float)v1).color(color,color,color,a).endVertex();
        b.vertex(matrix,(float)(x+w),(float)y,0).uv((float)u1,(float)v0).color(color,color,color,a).endVertex();
        b.vertex(matrix,(float)x,(float)y,0).uv((float)u0,(float)v0).color(color,color,color,a).endVertex();
    }
    private void glow(BufferBuilder b,double x,double y,double r,double strength){textured(b,x-r,y-r,r*2,r*2,0,0,1,1,strength);}
    private void vertex(BufferBuilder b,double x,double y,int rgb,double alpha){b.vertex(matrix,(float)x,(float)y,0).color((rgb>>16)&255,(rgb>>8)&255,rgb&255,(int)Math.round(clamp(alpha*opacity)*255)).endVertex();}
    private void rect(BufferBuilder b,double x,double y,double w,double h,int color,double a){vertex(b,x,y+h,color,a);vertex(b,x+w,y+h,color,a);vertex(b,x+w,y,color,a);vertex(b,x,y,color,a);}
    private void segment(BufferBuilder b,double x1,double y1,double x2,double y2,double width,double a1,double a2) {
        double dx=x2-x1,dy=y2-y1,len=Math.hypot(dx,dy);if(len<.001)return;double nx=-dy/len*width/2,ny=dx/len*width/2;
        vertex(b,x1+nx,y1+ny,0xFFEEC0,a1);vertex(b,x2+nx,y2+ny,0xFFEEC0,a2);
        vertex(b,x2-nx,y2-ny,0xFFEEC0,a2);vertex(b,x1-nx,y1-ny,0xFFEEC0,a1);
    }
    private static double bezier(double a,double b,double c,double d,double p){double q=1-p;return q*q*q*a+3*q*q*p*b+3*q*p*p*c+p*p*p*d;}
    private static double clamp(double v){return Math.max(0,Math.min(1,v));}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}
    private static double smooth(double a,double b,double t){double p=clamp((t-a)/(b-a));return p*p*(3-2*p);}
    private static double fract(double v){return v-Math.floor(v);}
    private static double random(double n){return fract(Math.sin(n*127.1+311.7)*43758.5453);}
}
