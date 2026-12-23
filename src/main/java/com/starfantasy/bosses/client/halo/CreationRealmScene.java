package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.CreationRealm;
import com.starfantasy.bosses.halo.DimensionManagerBlockEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class CreationRealmScene {
    public static final int SCREEN_COUNT=12;
    public record Orbit(double x,double y,double z,float yaw){}
    public static Orbit orbit(int index,double seconds){
        int tier=index/6;
        double a=index%6*Math.PI/3+tier*.47+seconds*Math.PI*2/(tier==0?140:-190);
        double r=tier==0?7.3:8.1;
        return new Orbit(Math.cos(a)*r,4.3+tier*2.9+Math.sin(seconds*.38+index*1.7)*.18,
                Math.sin(a)*r,(float)(-Math.toDegrees(a)-90));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var mc=Minecraft.getInstance();if(mc.player==null||!CreationRealm.isRealm(mc.level))return;
        int x=(int)Math.round(mc.player.getX()/1000D)*1000;
        var anchor=new BlockPos(x,CreationRealm.FLOOR+1,0);
        if(!(mc.level.getBlockEntity(anchor) instanceof DimensionManagerBlockEntity be)||!be.dimension().equals(CreationRealm.KEY.location()))return;
        if(!e.getFrustum().isVisible(new AABB(x-10,65,-10,x+11,85,11)))return;
        double time=CreationAnimationClock.seconds();
        var cam=e.getCamera().getPosition();var p=e.getPoseStack();p.pushPose();
        p.translate(x+.5-cam.x,65-cam.y,.5-cam.z);
        int beamColor=CreationConsoleClient.beam;
        float beamYaw=(float)Math.toDegrees(Math.atan2(cam.x-x-.5,cam.z-.5));
        StarFantasyTranslucentWorldRenderer.defer(p,(pose,b)->{
            for(int i=0;i<SCREEN_COUNT;i++){
                var o=orbit(i,time);pose.pushPose();pose.translate(o.x,o.y,o.z);pose.mulPose(Axis.YP.rotationDegrees(o.yaw));
                pose.mulPose(Axis.XP.rotationDegrees(8));float size=i%3==0?2.3F:1.9F;pose.scale(size,size,size);
                CreationTerminalGeometry.panel(pose,b,time,i*17,false,true,Component.translatable("screen.starfantasy_bosses.realm."+i));
                pose.popPose();
            }
            b.endBatch();
            var v=b.getBuffer(CreationRealmMaterials.LIGHT);
            for(int i=0;i<3;i++){
                float y=9+i*4,r=2.4F+i*1.2F;
                float phase=(float)(time*(i%2==0?.075:-.055));
                ring(pose,v,r,.16F,y,.17F,phase,.88F,true,beamColor);
                ring(pose,v,r-.24F,.022F,y-.035F,.022F,-phase,.80F,false,beamColor);
                ring(pose,v,r,.25F,y-.03F,.23F,phase,.08F,false,beamColor);
                for(int j=0;j<8;j++){
                    double a=phase+j*Math.PI/4;
                    pose.pushPose();pose.translate(Math.cos(a)*r,y+.36,Math.sin(a)*r);pose.mulPose(Axis.YP.rotation((float)(-a)));
                    lightBox(pose,v,-.065F,-.14F,-.025F,.065F,.14F,.025F,whiten(beamColor,.35F),.8F);pose.popPose();
                }
            }
            pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(beamYaw));
            beam(pose,v,-.62F,.62F,1.55F,19.6F,beamColor,0,.08F);
            beam(pose,v,-.27F,.27F,1.55F,19.6F,beamColor,0,.22F);
            beam(pose,v,-.065F,.065F,1.55F,19.6F,whiten(beamColor,.25F),.55F,.9F);
            beam(pose,v,-.014F,.014F,1.55F,19.6F,whiten(beamColor,.6F),.85F,1);
            for(int side:new int[]{-1,1})beam(pose,v,side*.31F-.009F,side*.31F+.009F,1.8F,19.2F,beamColor,.32F,.75F);
            for(int i=0;i<16;i++){
                float y=1.8F+(float)((time*.8+i*1.11)%17.5),xx=(float)Math.sin(i*4.3+time*.1)*.39F;
                lightQuad(pose,v,xx-.025F,y-.11F,xx+.025F,y+.11F,.01F,whiten(beamColor,.4F),.68F);
            }
            pose.popPose();b.endBatch(CreationRealmMaterials.LIGHT);
        });p.popPose();
    }
    private static int whiten(int rgb,float amount){
        int r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
        return ((int)(r+(255-r)*amount)<<16)|((int)(g+(255-g)*amount)<<8)|(int)(b+(255-b)*amount);
    }
    private static void ring(PoseStack p,VertexConsumer v,float r,float width,float y,float height,float phase,float alpha,boolean segmented,int color){
        int n=128;
        for(int i=0;i<n;i++){
            if(segmented&&i%16>=13)continue;
            double a=phase+i*Math.PI*2/n,b=phase+(i+1)*Math.PI*2/n;
            float x0=(float)Math.cos(a),z0=(float)Math.sin(a),x1=(float)Math.cos(b),z1=(float)Math.sin(b);
            for(float yy:new float[]{y,y+height}){
                vertex(p,v,x0*r,yy,z0*r,color,alpha);vertex(p,v,x1*r,yy,z1*r,color,alpha);
                vertex(p,v,x1*(r-width),yy,z1*(r-width),color,alpha);vertex(p,v,x0*(r-width),yy,z0*(r-width),color,alpha);
            }
            for(float rr:new float[]{r,r-width}){
                vertex(p,v,x0*rr,y,z0*rr,color,alpha);vertex(p,v,x1*rr,y,z1*rr,color,alpha);
                vertex(p,v,x1*rr,y+height,z1*rr,color,alpha);vertex(p,v,x0*rr,y+height,z0*rr,color,alpha);
            }
        }
    }
    private static void beam(PoseStack p,VertexConsumer v,float x0,float x1,float y0,float y1,int c,float edge,float middle){
        float mid=(x0+x1)/2;
        vertex(p,v,x0,y0,0,c,edge);vertex(p,v,mid,y0,0,c,middle);vertex(p,v,mid,y1,0,c,middle*.5F);vertex(p,v,x0,y1,0,c,edge*.5F);
        vertex(p,v,mid,y0,0,c,middle);vertex(p,v,x1,y0,0,c,edge);vertex(p,v,x1,y1,0,c,edge*.5F);vertex(p,v,mid,y1,0,c,middle*.5F);
    }
    private static void lightQuad(PoseStack p,VertexConsumer v,float x0,float y0,float x1,float y1,float z,int c,float a){
        vertex(p,v,x0,y0,z,c,a);vertex(p,v,x1,y0,z,c,a);vertex(p,v,x1,y1,z,c,a);vertex(p,v,x0,y1,z,c,a);
    }
    private static void lightBox(PoseStack p,VertexConsumer v,float x0,float y0,float z0,float x1,float y1,float z1,int c,float a){
        lightQuad(p,v,x0,y0,x1,y1,z0,c,a);lightQuad(p,v,x0,y0,x1,y1,z1,c,a);
        for(float x:new float[]{x0,x1}){vertex(p,v,x,y0,z0,c,a);vertex(p,v,x,y1,z0,c,a);vertex(p,v,x,y1,z1,c,a);vertex(p,v,x,y0,z1,c,a);}
    }
    private static void vertex(PoseStack p,VertexConsumer v,float x,float y,float z,int c,float a){CreationTerminalGeometry.vertex(p,v,x,y,z,c,a);}
    private CreationRealmScene(){}
}
