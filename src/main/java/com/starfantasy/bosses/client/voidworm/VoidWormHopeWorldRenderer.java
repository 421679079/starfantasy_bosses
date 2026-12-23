package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.VoidWormHopeSceneMessage;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormHopeTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormHopeWorldRenderer {
    private static final ResourceLocation FIELD=StarFantasyBossesMod.id("textures/entity/void_worm/force_field.png");
    private static final ResourceLocation BEAM=StarFantasyBossesMod.id("textures/effect/orbital_beam.png");
    private static final ResourceLocation RING=StarFantasyBossesMod.id("textures/effect/void_worm_force_field_ring.png");
    private static final ResourceLocation BURST=StarFantasyBossesMod.id("textures/effect/orbital_soft_glow.png");
    private static final Vec3[] BURST_DIRECTIONS=new Vec3[BURST_PARTICLES];
    static {
        for(int i=0;i<BURST_DIRECTIONS.length;i++) {
            double y=i<192?(i+.5)/192:0,angle=i<192?i*2.399963229728653:(i-192)*Math.PI*2/96;
            double horizontal=Math.sqrt(1-y*y);
            BURST_DIRECTIONS[i]=new Vec3(Math.cos(angle)*horizontal,y,Math.sin(angle)*horizontal);
        }
    }
    private static final ResourceLocation WHITE=com.starfantasy.library.StarFantasyLibraryMod.id("textures/cil_particle/white.png");
    private static final MultiBufferSource.BufferSource BUFFERS=MultiBufferSource.immediate(new BufferBuilder(262144));
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var scene=VoidWormHopeSceneClient.scene();if(scene==null)return;
        float partial=Minecraft.getInstance().isPaused()?0:event.getPartialTick();
        float age=VoidWormHopeCinematic.age(partial),burst=VoidWormHopeSceneClient.burstAge(partial);
        var camera=event.getCamera().getPosition();var pose=event.getPoseStack();pose.pushPose();
        pose.translate(-camera.x,-camera.y,-camera.z);
        StarFantasyTranslucentWorldRenderer.defer(pose,(float)scene.shield().x,(float)scene.shield().y,(float)scene.shield().z,
                (restored,unused)->draw(restored,scene,camera,age,burst));
        pose.popPose();
    }
    private static void draw(PoseStack pose,VoidWormHopeSceneMessage scene,Vec3 camera,float age,float burst) {
        float dome=1-Mth.clamp(burst/DOME_FADE,0,1),fade=1-Mth.clamp(burst/RING_EXPAND,0,1);
        double domeRadius=Mth.lerp(1-dome,SHIELD_RADIUS,DOME_EXPANSION_RADIUS);
        double ringRadius=Mth.lerp(1-fade,SHIELD_RADIUS,EXPANSION_RADIUS);
        if(dome>0) {
            var type=VoidWormRenderTypes.HOPE_BODY.apply(WHITE);
            hemisphere(BUFFERS.getBuffer(type),pose,scene.shield(),camera,age,dome,domeRadius,false);BUFFERS.endBatch(type);
            type=VoidWormRenderTypes.HOPE_LIGHT.apply(FIELD);
            hemisphere(BUFFERS.getBuffer(type),pose,scene.shield(),camera,age,dome,domeRadius,true);BUFFERS.endBatch(type);
        }
        if(fade>0) {
            var type=VoidWormRenderTypes.HOPE_LIGHT.apply(RING);var out=BUFFERS.getBuffer(type);
            ringPlate(out,pose,scene.shield(),ringRadius,fade*(burst<0?.58F:1));BUFFERS.endBatch(type);
        }
        var type=VoidWormRenderTypes.HOPE_LIGHT.apply(BEAM);var out=BUFFERS.getBuffer(type);
        if(fade>0) {
            annulus(out,pose,scene.shield(),ringRadius,burst<0?.65:1.8,fade*(burst<0?.65F:1));
        }
        float columnFade=Mth.clamp(age/20,0,1)*(1-Mth.clamp(burst/COLUMN_FADE,0,1));
        if(columnFade>0)for(int i=0;i<scene.columns().size();i++)column(out,pose,scene.columns().get(i),camera,age,i,columnFade);
        BUFFERS.endBatch(type);
        if(burst>=0&&burst<BURST_PARTICLE_TICKS) {
            type=VoidWormRenderTypes.HOPE_LIGHT.apply(BURST);
            burst(BUFFERS.getBuffer(type),pose,scene.shield(),burst);BUFFERS.endBatch(type);
        }
    }
    private static void burst(VertexConsumer out,PoseStack pose,Vec3 center,float age) {
        var rotation=Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        var right=new org.joml.Vector3f(BURST_PARTICLE_RADIUS,0,0).rotate(rotation);
        var up=new org.joml.Vector3f(0,BURST_PARTICLE_RADIUS,0).rotate(rotation);
        Vec3 r=new Vec3(right.x,right.y,right.z),u=new Vec3(up.x,up.y,up.z);
        double travel=1-Math.exp(-age*.08);
        float fade=(float)Math.pow(1-age/BURST_PARTICLE_TICKS,1.4);
        for(int i=0;i<BURST_DIRECTIONS.length;i++) {
            boolean ring=i>=192;
            double distance=SHIELD_RADIUS+travel*(ring?58:32+(i%7)*2);
            Vec3 p=center.add(BURST_DIRECTIONS[i].scale(distance)).add(0,ring?.5+Math.sin((i-192)*1.7+age*.12)*.3:0,0);
            float alpha=fade*(ring?.7F:.48F)*(float)(.85+.15*Math.sin(i*2.4+age*.45));
            vertex(out,pose,p.subtract(r).subtract(u),0,1,255,230,151,alpha);
            vertex(out,pose,p.add(r).subtract(u),1,1,255,230,151,alpha);
            vertex(out,pose,p.add(r).add(u),1,0,255,230,151,alpha);
            vertex(out,pose,p.subtract(r).add(u),0,0,255,230,151,alpha);
        }
    }
    private static Vec3 sphere(Vec3 center,double latitude,double angle,double radius) {
        double r=Math.cos(latitude)*radius;
        return center.add(Math.cos(angle)*r,Math.sin(latitude)*radius,Math.sin(angle)*r);
    }
    private static void hemisphere(VertexConsumer out,PoseStack pose,Vec3 center,Vec3 camera,float age,float fade,double radius,boolean patterned) {
        for(int y=0;y<16;y++)for(int x=0;x<64;x++) {
            double a=y*Math.PI/32,b=(y+1)*Math.PI/32,c=x*Math.PI/32,d=(x+1)*Math.PI/32;
            Vec3[] points={sphere(center,a,c,radius),sphere(center,a,d,radius),sphere(center,b,d,radius),sphere(center,b,c,radius)};
            for(int k=0;k<4;k++) {
                float u=patterned?(float)((x+(k==1||k==2?1:0))/16.0+age*.0015):.5F;
                float v=patterned?(float)((y+(k>=2?1:0))/12.0-age*.002):.5F;
                double facing=Math.abs(points[k].subtract(center).normalize().dot(camera.subtract(points[k]).normalize()));
                float alpha=fade*(patterned?.3F:(float)(.035+.19*Math.pow(1-facing,2)));
                vertex(out,pose,points[k],u,v,255,patterned?208:226,patterned?95:133,alpha);
            }
        }
    }
    private static void ringPlate(VertexConsumer out,PoseStack pose,Vec3 c,double radius,float alpha) {
        double r=radius/.92;
        vertex(out,pose,c.add(-r,.07,-r),0,0,255,231,133,alpha);
        vertex(out,pose,c.add(r,.07,-r),1,0,255,231,133,alpha);
        vertex(out,pose,c.add(r,.07,r),1,1,255,231,133,alpha);
        vertex(out,pose,c.add(-r,.07,r),0,1,255,231,133,alpha);
    }
    private static void annulus(VertexConsumer out,PoseStack pose,Vec3 c,double radius,double width,float alpha) {
        for(int i=0;i<128;i++) {
            double a=i*Math.PI/64,b=(i+1)*Math.PI/64;
            vertex(out,pose,c.add(Math.cos(a)*(radius-width),.12,Math.sin(a)*(radius-width)),0,0,255,221,115,alpha);
            vertex(out,pose,c.add(Math.cos(a)*(radius+width),.12,Math.sin(a)*(radius+width)),1,0,255,221,115,alpha);
            vertex(out,pose,c.add(Math.cos(b)*(radius+width),.12,Math.sin(b)*(radius+width)),1,1,255,221,115,alpha);
            vertex(out,pose,c.add(Math.cos(b)*(radius-width),.12,Math.sin(b)*(radius-width)),0,1,255,221,115,alpha);
        }
    }
    private static void column(VertexConsumer out,PoseStack pose,Vec3 base,Vec3 camera,float age,int index,float fade) {
        Vec3 side=camera.subtract(base).cross(new Vec3(0,1,0)).normalize();
        beam(out,pose,base,side,5,fade*.18F);beam(out,pose,base,side,1.2,fade*.8F);beam(out,pose,base,side,.32,fade);
        for(int strand=0;strand<2;strand++)for(int i=0;i<40;i++) {
            double y0=i*2.5,y1=(i+1)*2.5;
            double a=y0*.13-age*.022+strand*Math.PI+index*.47,b=y1*.13-age*.022+strand*Math.PI+index*.47;
            Vec3 p=base.add(Math.cos(a)*helixRadius(y0),y0,Math.sin(a)*helixRadius(y0));
            Vec3 q=base.add(Math.cos(b)*helixRadius(y1),y1,Math.sin(b)*helixRadius(y1));
            Vec3 across=q.subtract(p).cross(camera.subtract(p)).normalize().scale(.42);
            float alpha=fade*(float)(Math.min(1,y0/3)*Math.min(1,(100-y1)/12));
            vertex(out,pose,p.subtract(across),0,0,255,221,151,alpha);
            vertex(out,pose,p.add(across),1,0,255,221,151,alpha);
            vertex(out,pose,q.add(across),1,1,255,221,151,alpha);
            vertex(out,pose,q.subtract(across),0,1,255,221,151,alpha);
        }
    }
    private static double helixRadius(double height){return 1.8+4*Math.exp(-height*.17);}
    private static void beam(VertexConsumer out,PoseStack pose,Vec3 base,Vec3 side,double width,float alpha) {
        Vec3 s=side.scale(width);
        vertex(out,pose,base.subtract(s),0,0,255,216,129,alpha);
        vertex(out,pose,base.add(s),1,0,255,216,129,alpha);
        vertex(out,pose,base.add(s).add(0,100,0),1,1,255,234,185,alpha*.4F);
        vertex(out,pose,base.subtract(s).add(0,100,0),0,1,255,234,185,alpha*.4F);
    }
    private static void vertex(VertexConsumer out,PoseStack pose,Vec3 at,float u,float v,int r,int g,int b,float alpha) {
        out.vertex(pose.last().pose(),(float)at.x,(float)at.y,(float)at.z).uv(u,v).color(r,g,b,(int)(255*Mth.clamp(alpha,0,1))).endVertex();
    }
    private VoidWormHopeWorldRenderer(){}
}
