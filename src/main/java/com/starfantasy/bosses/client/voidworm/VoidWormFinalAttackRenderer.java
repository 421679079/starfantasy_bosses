package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.client.denia.DeniaLaserRenderer;
import com.starfantasy.bosses.entity.voidworm.*;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import static com.starfantasy.bosses.entity.voidworm.VoidWormFinalAttackEntity.*;

public final class VoidWormFinalAttackRenderer extends EntityRenderer<VoidWormFinalAttackEntity> {
    private static final ResourceLocation CRACKS=StarFantasyBossesMod.id("textures/effect/void_worm_sweep_cracks.png");
    private static final ResourceLocation RING=StarFantasyBossesMod.id("textures/effect/void_worm_force_field_ring.png");
    private static final float RED=.62F,GREEN=.84F,BLUE=1F;
    public VoidWormFinalAttackRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(VoidWormFinalAttackEntity entity){return CRACKS;}
    @Override public void render(VoidWormFinalAttackEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        if(StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        if(StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(pose,(restored,deferred)->draw(e,partial,restored,deferred));return;
        }
        draw(e,partial,pose,buffers);
    }
    private static void draw(VoidWormFinalAttackEntity e,float partial,PoseStack pose,MultiBufferSource buffers) {
        float age=e.age(partial);Vec3 origin=e.position();
        if(e.kind()==ROAR) {
            for(var wave:e.waves()) {
                float elapsed=age-wave.hit();if(elapsed<0||elapsed>=30)continue;
                for(var p:wave.points()) {
                    pose.pushPose();Vec3 d=p.subtract(origin);pose.translate(d.x,d.y,d.z);
                    DeniaLaserRenderer.renderBurst(elapsed,wave.radius()*2,40,.8F,e.getId()+wave.hit(),new Vec3(0,1,0),pose,buffers);
                    pose.popPose();
                }
            }
            return;
        }
        if(e.lanes().isEmpty())return;
        float alpha=e.warningAlpha(age);
        if(alpha>0)warning(e,pose,buffers,alpha);
        var head=e.head();var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        if(head!=null&&age>=e.openingTicks()&&age<e.hitTick())for(int i=0;i<e.lanes().size();i++) {
            Vec3 from=mouth(head,partial),to=e.impact(i,age),delta=to.subtract(from);
            beam(pose,buffers,from.subtract(origin),delta);
            VoidWormCoreImpactVfx.sweep(e,i,age,pose,buffers,camera);
        }
        for(int step=0;step<BLAST_COUNT;step++) {
            float t=age-e.hitTick()-step;if(t<0||t>=15)continue;
            for(var lane:e.lanes()) {
                Vec3 at=lane.get(blastPoint(step)).subtract(origin);pose.pushPose();pose.translate(at.x,at.y,at.z);
                hemisphere(pose,buffers,BLAST_RADIUS*Mth.clamp(t/5,0,1),.5F*Mth.clamp((15-t)/10,0,1));
                if(t<10)ring(pose,buffers,BLAST_RING_RADIUS*t/10,Mth.clamp((10-t)/3,0,1));
                pose.popPose();
            }
        }
    }
    static void beam(PoseStack pose,MultiBufferSource buffers,Vec3 start,Vec3 delta) {
        if(delta.lengthSqr()<1e-8)return;
        Vec3 axis=delta.normalize(),side=axis.cross(Math.abs(axis.y)>.95?new Vec3(1,0,0):new Vec3(0,1,0)).normalize(),up=axis.cross(side);
        var m=pose.last().pose();Vec3 end=start.add(delta);
        cylinder(buffers.getBuffer(StarFantasyBossEffectRenderTypes.translucentBeam()),m,start,end,side,up,.38,1,1,1,1);
        var glow=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additiveBeam());
        cylinder(glow,m,start,end,side,up,.65,.68F,.88F,1,.6F);
        cylinder(glow,m,start,end,side,up,1.05,.5F,.8F,1,.17F);
    }
    private static void cylinder(VertexConsumer out,Matrix4f m,Vec3 start,Vec3 end,Vec3 side,Vec3 up,double radius,float red,float green,float blue,float alpha) {
        for(int i=0;i<20;i++) {
            double a=i*Math.PI/10,b=(i+1)*Math.PI/10;
            Vec3 p=side.scale(Math.cos(a)*radius).add(up.scale(Math.sin(a)*radius)),q=side.scale(Math.cos(b)*radius).add(up.scale(Math.sin(b)*radius));
            beamVertex(out,m,start.add(p),red,green,blue,alpha);beamVertex(out,m,start.add(q),red,green,blue,alpha);
            beamVertex(out,m,end.add(q),red,green,blue,alpha);beamVertex(out,m,end.add(p),red,green,blue,alpha);
            beamVertex(out,m,start,red,green,blue,alpha);beamVertex(out,m,start.add(q),red,green,blue,alpha);
            beamVertex(out,m,start.add(p),red,green,blue,alpha);beamVertex(out,m,start.add(p),red,green,blue,alpha);
            beamVertex(out,m,end,red,green,blue,alpha);beamVertex(out,m,end.add(p),red,green,blue,alpha);
            beamVertex(out,m,end.add(q),red,green,blue,alpha);beamVertex(out,m,end.add(q),red,green,blue,alpha);
        }
    }
    private static void beamVertex(VertexConsumer out,Matrix4f m,Vec3 p,float red,float green,float blue,float alpha) {
        out.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(red,green,blue,alpha).endVertex();
    }
    private static void warning(VoidWormFinalAttackEntity e,PoseStack pose,MultiBufferSource buffers,float alpha) {
        var m=pose.last().pose();
        var color=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        for(var lane:e.lanes()) {
            Vec3 forward=lane.get(LENGTH).subtract(lane.get(0)).multiply(1,0,1).normalize(),side=new Vec3(forward.z,0,-forward.x);
            for(int d=0;d<LENGTH;d++) {
                Vec3 a=lane.get(d).subtract(e.position()),b=lane.get(d+1).subtract(e.position());
                colorQuad(color,m,a.add(side.scale(-5)),a.add(side.scale(5)),b.add(side.scale(5)),b.add(side.scale(-5)),alpha*.07F);
                for(int sign:new int[]{-1,1})colorQuad(color,m,a.add(side.scale(sign*4.9)),a.add(side.scale(sign*5)),b.add(side.scale(sign*5)),b.add(side.scale(sign*4.9)),alpha*.6F);
            }
        }
        var texture=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additiveTexture(CRACKS));
        for(var lane:e.lanes()) {
            Vec3 forward=lane.get(LENGTH).subtract(lane.get(0)).multiply(1,0,1).normalize(),side=new Vec3(forward.z,0,-forward.x);
            for(int d=0;d<LENGTH;d++) {
                Vec3 a=lane.get(d).subtract(e.position()).add(0,.015,0),b=lane.get(d+1).subtract(e.position()).add(0,.015,0);
                int tile=d/10;float v0=(d%10)/10F,v1=(d%10+1)/10F;if(tile%2==1){v0=1-v0;v1=1-v1;}
                tex(texture,m,a.add(side.scale(-5)),.28F,v0,alpha*.8F);tex(texture,m,a.add(side.scale(5)),.72F,v0,alpha*.8F);
                tex(texture,m,b.add(side.scale(5)),.72F,v1,alpha*.8F);tex(texture,m,b.add(side.scale(-5)),.28F,v1,alpha*.8F);
            }
        }
    }
    private static void hemisphere(PoseStack pose,MultiBufferSource buffers,float radius,float alpha) {
        var out=buffers.getBuffer(StarFantasyBossEffectRenderTypes.translucentBeam());var m=pose.last().pose();
        for(int row=0;row<12;row++)for(int col=0;col<48;col++) {
            shell(out,m,col,row,radius,alpha);shell(out,m,col,row+1,radius,alpha);
            shell(out,m,col+1,row+1,radius,alpha);shell(out,m,col+1,row,radius,alpha);
        }
    }
    private static void shell(VertexConsumer out,Matrix4f m,int col,int row,float r,float alpha) {
        double angle=col*Math.PI/24,elevation=row*Math.PI/24;
        color(out,m,new Vec3(Math.cos(angle)*Math.cos(elevation)*r,Math.sin(elevation)*r,Math.sin(angle)*Math.cos(elevation)*r),alpha);
    }
    private static void ring(PoseStack pose,MultiBufferSource buffers,float radius,float alpha) {
        var out=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additiveTexture(RING));var m=pose.last().pose();
        double r=radius/.87890625;
        tex(out,m,new Vec3(-r,.025,-r),0,0,alpha);tex(out,m,new Vec3(-r,.025,r),0,1,alpha);
        tex(out,m,new Vec3(r,.025,r),1,1,alpha);tex(out,m,new Vec3(r,.025,-r),1,0,alpha);
    }
    private static void colorQuad(VertexConsumer out,Matrix4f m,Vec3 a,Vec3 b,Vec3 c,Vec3 d,float alpha){color(out,m,a,alpha);color(out,m,b,alpha);color(out,m,c,alpha);color(out,m,d,alpha);}
    private static void color(VertexConsumer out,Matrix4f m,Vec3 p,float alpha){out.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(RED,GREEN,BLUE,alpha).endVertex();}
    private static void tex(VertexConsumer out,Matrix4f m,Vec3 p,float u,float v,float alpha){out.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(RED,GREEN,BLUE,alpha).uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();}
}
