package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.network.VoidWormSupportMessage;
import com.starfantasy.library.StarFantasyLibraryMod;
import com.starfantasy.library.vfx.client.*;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.*;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class VoidWormSupportRenderer {
    private static final ResourceLocation RIBBON=StarFantasyBossesMod.id("textures/gui/denia/ribbon.png");
    private static final ResourceLocation COSMIC=StarFantasyLibraryMod.id("textures/effect/cosmic_abyss.png");
    private static final ResourceLocation GLOW=StarFantasyBossesMod.id("textures/effect/orbital_soft_glow.png");
    private static final ResourceLocation WHITE=StarFantasyLibraryMod.id("textures/cil_particle/white.png");
    private static final MultiBufferSource.BufferSource BUFFERS=MultiBufferSource.immediate(new BufferBuilder(65536));
    private static final Vec3[] BURST=new Vec3[160];
    private static final Vec3[] TAKEOFF_SHELL=new Vec3[12*48*4];
    static {for(int i=0;i<BURST.length;i++){double y=1-(i+.5)*2/BURST.length,a=i*2.39996323,r=Math.sqrt(1-y*y);BURST[i]=new Vec3(r*Math.cos(a),y,r*Math.sin(a));}}
    static {
        int i=0;
        for(int y=0;y<12;y++)for(int x=0;x<48;x++)for(int k=0;k<4;k++) {
            double latitude=(y+(k==1||k==2?1:0))*Math.PI/24,angle=(x+(k>=2?1:0))*Math.PI/24;
            TAKEOFF_SHELL[i++]=new Vec3(Math.cos(latitude)*Math.cos(angle),Math.sin(latitude),Math.cos(latitude)*Math.sin(angle));
        }
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var s=VoidWormSupportClient.scene();if(s==null)return;
        float age=VoidWormSupportClient.age(e.getPartialTick());var camera=e.getCamera().getPosition();
        var pose=e.getPoseStack();pose.pushPose();pose.translate(-camera.x,-camera.y,-camera.z);
        flightEffects(pose,s,age);
        BUFFERS.endBatch();
        queue(pose,s,age);
        pose.popPose();
    }
    private static void queue(PoseStack pose,VoidWormSupportMessage s,float age) {
        if(age>=OPEN&&age<s.timing().CLOCK_END) {
            pose.pushPose();var c=s.clock();pose.translate(c.x,c.y,c.z);
            pose.mulPose(Axis.YP.rotation((float)Math.atan2(s.outward().x,s.outward().z)));
            float scale=(float)(CLOCK_RADIUS/40);pose.scale(scale,scale,scale);
            float alpha=1-Mth.clamp((age-s.timing().CLOCK_BURST)/10,0,1);
            float split=(float)smooth((age-s.timing().CUT)/20)*7;
            StarFantasyTranslucentWorldRenderer.deferPlane(pose,(restored,unused)->
                    VoidWormRewindClockRenderer.drawSupport(restored,s.timing().clockProgress(age),alpha,split));
            pose.popPose();
        }
        if(s.deniaSupport()&&age>=BIND&&age<s.timing().CHAINS_END) {
            StarFantasyTranslucentWorldRenderer.defer(pose,(float)s.neck().x,(float)s.neck().y,(float)s.neck().z,
                    (restored,unused)->drawBinding(restored,s,age));
            float growth=(float)smooth((age-BIND)/10)*(1-(float)smooth((age-s.timing().CLOCK_BURST)/20));
            for(int sign:new int[]{-1,1}) {
                Vec3 portal=portal(s,sign);
                StarFantasyTranslucentWorldRenderer.defer(pose,(float)portal.x,(float)portal.y,(float)portal.z,
                        (restored,unused)->{cube(restored,portal,age,sign,growth);BUFFERS.endBatch();});
            }
        }
        if(age>=s.timing().CLOCK_BURST)
            StarFantasyTranslucentWorldRenderer.defer(pose,(float)s.clock().x,(float)s.clock().y,(float)s.clock().z,
                    (restored,unused)->drawAftermath(restored,s,age));
        if(age>=s.timing().POSITION&&age<s.timing().POSITION+10)for(var actor:s.actors()) {
            Vec3 center=actor.home().add(0,.03,0);
            StarFantasyTranslucentWorldRenderer.defer(pose,(float)center.x,(float)center.y,(float)center.z,
                    (restored,unused)->drawTakeoff(restored,center,age-s.timing().POSITION));
        }
    }
    private static void drawTakeoff(PoseStack pose,Vec3 center,float age) {
        float progress=Mth.clamp(age/10,0,1),radius=.6F+14.4F*(float)(1-Math.pow(1-progress,3)),alpha=.5F*(1-progress);
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        boolean inside=camera.y>=center.y&&camera.distanceToSqr(center)<radius*radius;
        pose.pushPose();pose.translate(center.x,center.y,center.z);
        var type=StarFantasyBossEffectRenderTypes.translucentBeam();var out=BUFFERS.getBuffer(type);
        for(int quad=0;quad<TAKEOFF_SHELL.length;quad+=4)for(int k=0;k<4;k++) {
            Vec3 p=TAKEOFF_SHELL[quad+(inside?3-k:k)];
            out.vertex(pose.last().pose(),(float)p.x*radius,(float)p.y*radius,(float)p.z*radius).color(1,.08F,.1F,alpha).endVertex();
        }
        BUFFERS.endBatch(type);pose.popPose();
    }
    private static Vec3 portal(VoidWormSupportMessage s,int sign) {
        Vec3 axis=right(s.outward()).scale(Math.cos(Math.PI/6)).add(s.outward().scale(Math.sin(Math.PI/6)));
        return s.neck().add(axis.scale(sign*CHAIN_LENGTH)).add(0,-15,0);
    }
    private static void drawBinding(PoseStack pose,VoidWormSupportMessage s,float age) {
        if(s.deniaSupport()&&age>=BIND&&age<s.timing().CHAINS_END) {
            double reach=1-smooth((age-s.timing().CLOCK_BURST)/20);
            for(int sign:new int[]{-1,1}) {
                Vec3 portal=portal(s,sign);
                if(reach>0)for(int layer=0;layer<4;layer++) {
                    double attach=(sign<0?Math.PI:0)+(layer%2==0?-.5:.65)+Math.sin(age*.045+layer)*.16;
                    Vec3 edge=ringPoint(s,age,layer,attach);
                    chain(pose,portal,edge,s.outward(),age,layer,sign,reach);
                }
            }
            float ringAlpha=(float)reach;
            if(ringAlpha>0)for(int layer=0;layer<4;layer++) {
                float uv=age*(layer%2==0?.045F:-.045F)+layer*.23F;
                for(int i=0;i<48;i++) {
                    Vec3 a=ringPoint(s,age,layer,i*Math.PI/24),b=ringPoint(s,age,layer,(i+1)*Math.PI/24);
                    ribbon(pose,a,b,uv+i/48F*4,uv+(i+1)/48F*4,ringAlpha);
                }
            }
        }
        BUFFERS.endBatch();
    }
    private static void drawAftermath(PoseStack pose,VoidWormSupportMessage s,float age) {
        if(age>=s.timing().CLOCK_BURST&&age<s.timing().CLOCK_BURST+40) {
            float burstAge=age-s.timing().CLOCK_BURST;
            if(burstAge<20)clockRing(pose,s.clock(),s.outward(),burstAge);
            burst(pose,s.clock(),s.outward(),burstAge);
        }
        BUFFERS.endBatch();
    }
    private static void flightEffects(PoseStack pose,VoidWormSupportMessage s,float age) {
        if(age>=s.timing().POSITION&&age<s.timing().FLIGHT_END+10)for(var actor:s.actors()) {
            var p=Minecraft.getInstance().level.getPlayerByUUID(actor.player());if(p==null||!p.isAlive())continue;
            Vec3 at=s.timing().flight(actor.home(),s.landing(),s.clock(),s.outward(),age).add(0,.9,0);
            var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
            float visibility=p==Minecraft.getInstance().player&&age>=s.timing().RETURN?(float)smooth((camera.getPosition().distanceTo(at)-3)/8):1;
            if(age<s.timing().FLIGHT_END&&visibility>0)StarFantasyStarArrowVisualRenderer.renderCenterStar(p.getId(),(int)age,at,age-(int)age,
                    camera,pose,BUFFERS,1,.08F,.12F,8.1F*visibility,12);
            var trail=new ArrayList<Vec3>(32);
            for(int i=0;i<32;i++)trail.add(s.timing().flight(actor.home(),s.landing(),s.clock(),s.outward(),Math.max(s.timing().POSITION,Math.min(age,s.timing().FLIGHT_END)-i*.32)).add(0,.9,0));
            StarFantasyStarArrowVisualRenderer.renderWorldTrailDepthTested(trail,pose,BUFFERS,1,.08F,.12F,
                    visibility*.65F*(1-Mth.clamp((age-s.timing().FLIGHT_END)/10,0,1)),1.65F);
        }
    }
    private static Vec3 ringPoint(VoidWormSupportMessage s,float age,int layer,double angle) {
        double spin=age*(layer%2==0?.06:-.06)+layer*.83;
        Vec3 center=boundPoint(s.neck(),s.outward(),age,-layer*10);
        return center.add(right(s.outward()).scale(Math.cos(angle)*8)).add(s.outward().scale(Math.sin(angle)*8))
                .add(0,Math.sin(angle+spin)*1.8,0);
    }
    private static void chain(PoseStack pose,Vec3 from,Vec3 to,Vec3 outward,float age,int layer,int sign,double reach) {
        Vec3 delta=to.subtract(from),axis=delta.normalize();
        Vec3 bend=outward.scale(layer%2==0?1:-1).add(0,(layer-1.5)*.2,0);
        bend=bend.subtract(axis.scale(bend.dot(axis))).normalize();
        double wanted=Math.max(CHAIN_LENGTH,delta.length()+.1),lo=0,hi=CHAIN_LENGTH;
        for(int j=0;j<9;j++) {
            double bow=(lo+hi)*.5,length=0;Vec3 previous=from;
            for(int i=1;i<=16;i++){double t=i/16.0;Vec3 p=from.lerp(to,t).add(bend.scale(4*t*(1-t)*bow));length+=p.distanceTo(previous);previous=p;}
            if(length<wanted)lo=bow;else hi=bow;
        }
        double bow=(lo+hi)*.5,length=0;Vec3 previous=from;
        float flow=age*.035F*sign+layer*.31F;
        for(int i=1;i<=24;i++) {
            double t=i/24.0*reach;
            Vec3 point=from.lerp(to,t).add(bend.scale(4*t*(1-t)*bow))
                    .add(0,Math.sin(Math.PI*t)*Math.sin(age*.17-t*8+layer)*.5,0);
            double next=length+point.distanceTo(previous);
            ribbon(pose,previous,point,flow+(float)(length/13.47),flow+(float)(next/13.47),1);
            previous=point;length=next;
        }
    }
    private static void ribbon(PoseStack pose,Vec3 a,Vec3 b,float u0,float u1,float alpha) {
        if(a.distanceToSqr(b)<1e-6)return;
        var out=BUFFERS.getBuffer(VoidWormRenderTypes.HOPE_BODY.apply(RIBBON));
        Vec3 up=new Vec3(0,.9,0);float start=u0-(float)Math.floor(u0),end=start+(u1-u0);
        if(end>1) {
            float t=(1-start)/(end-start);Vec3 join=a.lerp(b,t);
            ribbonQuad(out,pose,a,join,up,start,1,alpha);
            ribbonQuad(out,pose,join,b,up,0,end-1,alpha);return;
        }
        ribbonQuad(out,pose,a,b,up,start,end,alpha);
    }
    private static void ribbonQuad(VertexConsumer out,PoseStack pose,Vec3 a,Vec3 b,Vec3 up,float start,float end,float alpha) {
        tex(out,pose,a.subtract(up),start,1,1,1,1,alpha);tex(out,pose,b.subtract(up),end,1,1,1,1,alpha);
        tex(out,pose,b.add(up),end,0,1,1,1,alpha);tex(out,pose,a.add(up),start,0,1,1,1,alpha);
    }
    private static void cube(PoseStack pose,Vec3 at,float age,int sign,float growth) {
        if(growth<=0)return;
        pose.pushPose();pose.translate(at.x,at.y,at.z);
        pose.mulPose(Axis.YP.rotationDegrees(age*1.65F+sign*23));pose.mulPose(Axis.XP.rotationDegrees(24+Mth.sin(age*.025F)*18));pose.mulPose(Axis.ZP.rotationDegrees(age*.72F));
        pose.scale(growth*3.5F,growth*3.5F,growth*3.5F);
        var type=VoidWormRenderTypes.HOPE_BODY.apply(COSMIC);var out=BUFFERS.getBuffer(type);
        cubeFaces(out,pose,.76F,.56F,.86F,1,.92F);cubeFaces(out,pose,1.1F,.16F,.72F,1,.12F);cubeFaces(out,pose,1.42F,1,.18F,.78F,.08F);
        BUFFERS.endBatch(type);
        var line=BUFFERS.getBuffer(VoidWormRenderTypes.HOPE_LIGHT.apply(WHITE));
        for(float size:new float[]{1.13F,1.45F})for(int axis=0;axis<3;axis++)for(int a:new int[]{-1,1})for(int b:new int[]{-1,1}) {
            Vec3 from=axis==0?new Vec3(-size,a*size,b*size):axis==1?new Vec3(a*size,-size,b*size):new Vec3(a*size,b*size,-size);
            Vec3 to=axis==0?from.add(2*size,0,0):axis==1?from.add(0,2*size,0):from.add(0,0,2*size);
            Vec3 side=axis==1?new Vec3(.018,0,0):new Vec3(0,.018,0);
            float red=size<1.2?.12F:1,green=size<1.2?.9F:.22F;
            tex(line,pose,from.subtract(side),0,0,red,green,1,.9F);tex(line,pose,to.subtract(side),1,0,red,green,1,.9F);
            tex(line,pose,to.add(side),1,1,red,green,1,.9F);tex(line,pose,from.add(side),0,1,red,green,1,.9F);
        }
        pose.popPose();
    }
    private static void cubeFaces(VertexConsumer out,PoseStack pose,float h,float r,float g,float b,float alpha) {
        Vec3[] p={new Vec3(-h,-h,-h),new Vec3(h,-h,-h),new Vec3(h,-h,h),new Vec3(-h,-h,h),new Vec3(-h,h,-h),new Vec3(h,h,-h),new Vec3(h,h,h),new Vec3(-h,h,h)};
        for(var face:new int[][]{{0,1,2,3},{4,7,6,5},{0,4,5,1},{3,2,6,7},{0,3,7,4},{1,5,6,2}})
            for(int i=0;i<4;i++)tex(out,pose,p[face[i]],i==1||i==2?1:0,i>=2?1:0,r,g,b,alpha);
    }
    private static void clockRing(PoseStack pose,Vec3 center,Vec3 outward,float age) {
        double radius=Mth.lerp(age/20,CLOCK_RADIUS,60);float alpha=1-age/20;
        var out=BUFFERS.getBuffer(VoidWormRenderTypes.HOPE_BODY.apply(WHITE));
        for(int i=0;i<128;i++) {
            double a=i*Math.PI/64,b=(i+1)*Math.PI/64;
            Vec3 x=right(outward).scale(Math.cos(a)).add(0,Math.sin(a),0),y=right(outward).scale(Math.cos(b)).add(0,Math.sin(b),0);
            tex(out,pose,center.add(x.scale(radius-1.8)),0,0,1,.87F,.45F,alpha);
            tex(out,pose,center.add(x.scale(radius+1.8)),1,0,1,.87F,.45F,alpha);
            tex(out,pose,center.add(y.scale(radius+1.8)),1,1,1,.87F,.45F,alpha);
            tex(out,pose,center.add(y.scale(radius-1.8)),0,1,1,.87F,.45F,alpha);
        }
    }
    private static void burst(PoseStack pose,Vec3 center,Vec3 outward,float age) {
        var rotation=Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        var rv=new org.joml.Vector3f(3,0,0).rotate(rotation);var uv=new org.joml.Vector3f(0,3,0).rotate(rotation);
        Vec3 r=new Vec3(rv.x,rv.y,rv.z),u=new Vec3(uv.x,uv.y,uv.z);
        var out=BUFFERS.getBuffer(VoidWormRenderTypes.HOPE_LIGHT.apply(GLOW));
        float fade=(float)Math.pow(1-age/40,1.4);double distance=8+38*(1-Math.exp(-age*.1));
        for(int i=0;i<240;i++) {
            double angle=(i-160)*Math.PI/40;
            Vec3 ray=i<160?BURST[i]:right(outward).scale(Math.cos(angle)).add(0,Math.sin(angle),0);
            Vec3 p=center.add(ray.scale(distance*(.65+(i%7)*.06)));
            tex(out,pose,p.subtract(r).subtract(u),0,1,1,.9F,.5F,fade*.65F);tex(out,pose,p.add(r).subtract(u),1,1,1,.9F,.5F,fade*.65F);
            tex(out,pose,p.add(r).add(u),1,0,1,.9F,.5F,fade*.65F);tex(out,pose,p.subtract(r).add(u),0,0,1,.9F,.5F,fade*.65F);
        }
    }
    private static void tex(VertexConsumer out,PoseStack pose,Vec3 p,float u,float v,float r,float g,float b,float alpha) {
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z).uv(u,v).color(r,g,b,alpha).endVertex();
    }
    private VoidWormSupportRenderer(){}
}
