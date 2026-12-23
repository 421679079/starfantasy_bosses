package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalSkill;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalExecution;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormRewindClockRenderer {
    private static final ResourceLocation TEXTURE=StarFantasyBossesMod.id("textures/entity/void_worm/rewind_clock.png");
    private static final ResourceLocation WHITE=com.starfantasy.library.StarFantasyLibraryMod.id("textures/cil_particle/white.png");
    private static final MultiBufferSource.BufferSource BUFFERS=MultiBufferSource.immediate(new BufferBuilder(4096));
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        var camera=event.getCamera().getPosition();PoseStack pose=event.getPoseStack();
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof VoidWormEntity worm&&worm.isHead()&&!worm.isRemoved()) {
            float age=worm.rewindAge(event.getPartialTick());
            if(age<0||age>=VoidWormFinalSkill.END||worm.rewindCenter().distanceToSqr(camera)>512*512)continue;
            float alpha=VoidWormFinalSkill.clockAlpha(age),scale=VoidWormFinalSkill.clockScale(age);
            if(worm.coreRewindClock()) {
                float opening=worm.finalCinematicStage()==2?worm.finalCinematicAge(event.getPartialTick())-VoidWormFinalExecution.REVERSE_START
                        :age-VoidWormFinalSkill.REWIND_START;
                alpha*=net.minecraft.util.Mth.clamp(opening/10,0,1);
            }
            var offset=worm.rewindCenter().subtract(camera);pose.pushPose();pose.translate(offset.x,offset.y,offset.z);
            pose.mulPose(Axis.YP.rotation(worm.rewindYaw()));pose.scale(scale,scale,scale);
            double facing=Math.sin(worm.rewindYaw())*(camera.x-worm.rewindCenter().x)
                    +Math.cos(worm.rewindYaw())*(camera.z-worm.rewindCenter().z);
            float opacity=alpha;
            StarFantasyTranslucentWorldRenderer.deferPlane(pose,(restored,unused)->draw(restored,age,opacity,facing));
            pose.popPose();
        }
    }
    private static void draw(PoseStack pose,float age,float alpha,double facing) {
        var textureType=VoidWormRenderTypes.CLOCK.apply(TEXTURE);
        var face=BUFFERS.getBuffer(textureType);float r=(float)VoidWormFinalSkill.CLOCK_RADIUS;
        textured(face,pose,-r,-r,0,0,1,255,255,255,alpha);
        textured(face,pose,r,-r,0,1,1,255,255,255,alpha);
        textured(face,pose,r,r,0,1,0,255,255,255,alpha);
        textured(face,pose,-r,r,0,0,0,255,255,255,alpha);BUFFERS.endBatch(textureType);
        pose.pushPose();pose.translate(0,0,facing>=0?.4:-.4);
        var handType=VoidWormRenderTypes.CLOCK.apply(WHITE);var hands=BUFFERS.getBuffer(handType);
        hand(pose,hands,VoidWormFinalSkill.hourDegrees(age),22,2,alpha);
        hand(pose,hands,VoidWormFinalSkill.minuteDegrees(age),32,1.45F,alpha);
        for(int i=0;i<24;i++) {
            double a=i*Math.PI/12,b=(i+1)*Math.PI/12;
            vertex(hands,pose,0,0,255,249,205,alpha);
            vertex(hands,pose,Math.cos(a)*1.6,Math.sin(a)*1.6,255,249,205,alpha);
            vertex(hands,pose,Math.cos(b)*1.6,Math.sin(b)*1.6,255,249,205,alpha);
            vertex(hands,pose,0,0,255,249,205,alpha);
        }
        BUFFERS.endBatch(handType);pose.popPose();
    }
    static void drawSupport(PoseStack pose,float progress,float alpha,float split) {
        for(int half=-1;half<=1;half+=2) {
            pose.pushPose();pose.translate(-half*split*.64,half*split*.77,0);
            pose.mulPose(Axis.ZP.rotationDegrees(half*split*.5F));
            var faceType=VoidWormRenderTypes.CLOCK.apply(TEXTURE);
            var face=BUFFERS.getBuffer(faceType);
            supportPolygon(face,pose,new float[][]{{-40,-40},{40,-40},{40,40},{-40,40}},half,alpha,0xFFFFFF,0,true);
            BUFFERS.endBatch(faceType);
            var type=VoidWormRenderTypes.CLOCK.apply(WHITE);var hand=BUFFERS.getBuffer(type);
            supportHand(hand,pose,30*(1-progress),22,2,half,alpha);
            supportHand(hand,pose,-360*progress,32,1.45F,half,alpha);
            BUFFERS.endBatch(type);pose.popPose();
        }
    }
    private static void supportHand(VertexConsumer out,PoseStack pose,float angle,float length,float width,int half,float alpha) {
        int[] colors={0x080F1C,0xFAC341,0xE1FFFF};float[] sizes={1.65F,1,.52F};
        double a=Math.toRadians(-angle),c=Math.cos(a),s=Math.sin(a);
        for(int layer=0;layer<3;layer++) {
            float[][] points={{0,-2},{width*sizes[layer],2},{0,length*(1-layer*.04F)},{-width*sizes[layer],2}};
            for(var p:points){float x=p[0],y=p[1];p[0]=(float)(x*c-y*s);p[1]=(float)(x*s+y*c);}
            supportPolygon(out,pose,points,half,alpha,colors[layer],.4F+layer*.02F,false);
        }
    }
    private static void supportPolygon(VertexConsumer out,PoseStack pose,float[][] input,int half,float alpha,int color,float z,boolean textured) {
        var points=new java.util.ArrayList<float[]>(6);
        for(int i=0;i<input.length;i++) {
            var a=input[i];var b=input[(i+1)%input.length];float da=half*(a[1]-a[0]*5/6),db=half*(b[1]-b[0]*5/6);
            if(da>=0)points.add(a);
            if((da>=0)!=(db>=0)){float t=da/(da-db);points.add(new float[]{a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t});}
        }
        for(int i=1;i+1<points.size();i++)for(var p:new float[][]{points.get(0),points.get(i),points.get(i+1),points.get(i+1)})
            textured(out,pose,p[0],p[1],z,textured?(p[0]+40)/80:.5F,textured?(40-p[1])/80:.5F,
                    color>>16&255,color>>8&255,color&255,alpha);
    }
    private static void hand(PoseStack pose,VertexConsumer out,float angle,float length,float width,float alpha) {
        pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(-angle));
        diamond(out,pose,length,width*1.65F,8,15,28,alpha);
        diamond(out,pose,length*.97F,width,250,195,65,alpha);
        diamond(out,pose,length*.92F,width*.52F,225,255,255,alpha);
        pose.popPose();
    }
    private static void diamond(VertexConsumer out,PoseStack pose,float length,float width,int r,int g,int b,float alpha) {
        vertex(out,pose,0,-2,r,g,b,alpha);vertex(out,pose,width,2,r,g,b,alpha);
        vertex(out,pose,0,length,r,g,b,alpha);vertex(out,pose,-width,2,r,g,b,alpha);
    }
    private static void vertex(VertexConsumer out,PoseStack pose,double x,double y,int r,int g,int b,float alpha) {
        textured(out,pose,(float)x,(float)y,.01F,.5F,.5F,r,g,b,alpha);
    }
    private static void textured(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,int r,int g,int b,float alpha) {
        out.vertex(pose.last().pose(),x,y,z).color(r,g,b,(int)(255*alpha)).uv(u,v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(),0,0,1).endVertex();
    }
    private VoidWormRewindClockRenderer(){}
}
