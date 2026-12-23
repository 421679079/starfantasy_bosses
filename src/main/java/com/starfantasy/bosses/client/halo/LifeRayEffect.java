package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.voidworm.VoidWormStarfallRenderer;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.halo.LifeRay;
import com.starfantasy.bosses.network.CreationCastMessage;
import com.starfantasy.bosses.network.LifeRayMessage;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class LifeRayEffect {
    public static final int HOLD_TICKS=9,FADE_TICKS=11;
    private static float fadeProgress(double after){return Mth.clamp((float)((after-HOLD_TICKS)/FADE_TICKS),0,1);}
    public static float beamAlpha(double after){return (float)Math.sqrt(Math.max(0,1-Math.pow(fadeProgress(after),2.2)));}
    public static float beamWidth(double after){return (float)Math.pow(1-fadeProgress(after),1.4);}
    private static final Map<UUID,Charge> CHARGES=new LinkedHashMap<>();
    private static final Map<UUID,Ray> RAYS=new LinkedHashMap<>();
    private static final net.minecraft.client.renderer.MultiBufferSource.BufferSource BUFFER=
            net.minecraft.client.renderer.MultiBufferSource.immediate(new BufferBuilder(131072));
    private static ClientLevel level;
    private static long clock;
    private static int drawnCharges,drawnRays,drawnBursts,drawnExplosions;
    private record Charge(long token,long start,Vec3 position){}
    private static final class Ray {
        final Vec3 origin,direction;final long start;long impact=-1;Vec3 end,surface;
        Ray(LifeRayMessage m){origin=m.origin();direction=m.direction().normalize();start=clock-m.age();end=m.position();}
    }
    private static boolean finite(Vec3 v){return v!=null&&Double.isFinite(v.lengthSqr());}
    private static void ensureLevel(){var current=Minecraft.getInstance().level;if(current!=level){CHARGES.clear();RAYS.clear();level=current;}}
    public static int activeCharges(){return CHARGES.size();}
    public static int activeRays(){return RAYS.size();}
    public static int renderedCharges(){return drawnCharges;}
    public static int renderedRays(){return drawnRays;}
    public static int renderedBursts(){return drawnBursts;}
    public static int renderedExplosions(){return drawnExplosions;}
    public static void cast(CreationCastMessage m){
        ensureLevel();if(level==null||!level.dimension().location().equals(m.dimension())||!finite(m.position()))return;
        var old=CHARGES.get(m.player());
        if(m.action()==CreationCastMessage.START){
            if(m.elapsed()<0||m.elapsed()>=40||old!=null&&m.token()<=old.token)return;
            if(CHARGES.size()>=128)CHARGES.remove(CHARGES.keySet().iterator().next());
            CHARGES.put(m.player(),new Charge(m.token(),clock-m.elapsed(),m.position()));
        }else if(old!=null&&old.token()==m.token())CHARGES.remove(m.player());
    }
    public static void receive(LifeRayMessage m){
        ensureLevel();if(m==null||level==null||!level.dimension().location().equals(m.dimension())||m.id()==null
                ||!finite(m.origin())||!finite(m.direction())||!finite(m.position())||m.direction().lengthSqr()<.5
                ||m.age()<0||m.age()>LifeRay.FLIGHT_TICKS||(m.action()!=LifeRayMessage.FIRE&&m.action()!=LifeRayMessage.IMPACT))return;
        var ray=RAYS.get(m.id());
        if(ray==null){if(RAYS.size()>=64)RAYS.remove(RAYS.keySet().iterator().next());ray=new Ray(m);RAYS.put(m.id(),ray);}
        if(m.action()==LifeRayMessage.IMPACT&&ray.impact<0){
            ray.impact=clock;ray.end=m.position();
            if(level.hasChunkAt(net.minecraft.core.BlockPos.containing(ray.end))){
                var hit=level.clip(new net.minecraft.world.level.ClipContext(ray.end.subtract(ray.direction.scale(.3)),ray.end.add(ray.direction.scale(.3)),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,null));
                if(hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK)
                    ray.surface=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            }
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;ensureLevel();if(Minecraft.getInstance().isPaused())return;clock++;
        CHARGES.values().removeIf(c->clock-c.start()>=40);
        RAYS.values().removeIf(r->r.impact<0?clock-r.start>LifeRay.FLIGHT_TICKS+HOLD_TICKS+FADE_TICKS+2:clock-r.impact>220);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){CHARGES.clear();RAYS.clear();level=null;}
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        ensureLevel();drawnCharges=drawnRays=drawnBursts=drawnExplosions=0;if(level==null||(CHARGES.isEmpty()&&RAYS.isEmpty()))return;
        var cam=e.getCamera();var camera=cam.getPosition();float partial=e.getPartialTick();
        var right=new Vector3f(1,0,0).rotate(cam.rotation());var up=new Vector3f(0,1,0).rotate(cam.rotation());
        int stride=switch(Minecraft.getInstance().options.particles().get()){case ALL->1;case DECREASED->2;case MINIMAL->3;};
        var charges=new ArrayList<Map.Entry<Vec3,Double>>();var rays=new ArrayList<Ray>();
        for(var entry:CHARGES.entrySet()){
            var player=level.getPlayerByUUID(entry.getKey());if(player==null||!player.isAlive())continue;
            var center=player.getEyePosition(partial).add(player.getViewVector(partial).scale(1.2));
            if(center.distanceToSqr(camera)<96*96&&e.getFrustum().isVisible(new AABB(center,center).inflate(4)))
                charges.add(Map.entry(center,(clock-entry.getValue().start()+partial)/20D));
        }
        for(var ray:RAYS.values()){
            Vec3 end=ray.impact>=0?ray.end:ray.origin.add(ray.direction.scale(LifeRay.MAX_DISTANCE));
            double range=LifeRay.MAX_DISTANCE*.5+LifeRay.VISUAL_MARGIN;
            if(e.getFrustum().isVisible(new AABB(ray.origin,end).inflate(ray.impact>=0?LifeRay.VISUAL_MARGIN:3))&&camera.distanceToSqr(ray.origin.lerp(end,.5))<range*range)rays.add(ray);
        }
        var renderLevel=level;var pose=e.getPoseStack();
        java.util.function.Consumer<PoseStack> draw=p->{
            if(Minecraft.getInstance().level!=renderLevel)return;
            for(var charge:charges){p.pushPose();Vec3 o=charge.getKey().subtract(camera);p.translate(o.x,o.y,o.z);
                VoidWormStarfallRenderer.renderSkill(p,Math.min(1.999,charge.getValue()),40,right,up,.08F,stride);p.popPose();drawnCharges++;}
            for(var ray:rays){
                double age=clock-ray.start+partial,after=ray.impact<0?-1:clock-ray.impact+partial;
                Vec3 end=ray.impact<0?ray.origin.add(ray.direction.scale(LifeRay.SPEED*Math.min(LifeRay.FLIGHT_TICKS,age))):ray.end;
                float alpha=beamAlpha(after),width=beamWidth(after);
                if(alpha>0){p.pushPose();Vec3 o=ray.origin.subtract(camera);p.translate(o.x,o.y,o.z);
                    beam(p,end.subtract(ray.origin),camera.subtract(ray.origin),right,age/20,alpha,width);p.popPose();drawnRays++;}
                if(after>=0){p.pushPose();Vec3 o=ray.end.subtract(camera);p.translate(o.x,o.y,o.z);
                    int detail=Math.max(stride,camera.distanceToSqr(ray.end)>128*128?2:1);
                    if(LifeRayExplosionRenderer.render(p,after/20,ray.surface,camera.subtract(ray.end),right,up,detail))drawnExplosions++;
                    VoidWormStarfallRenderer.renderSkill(p,after/20,0,right,up,.5F,stride);p.popPose();drawnBursts++;}
            }
        };
        if(StarFantasyDeferredWorldRenderer.shouldDefer())StarFantasyDeferredWorldRenderer.defer(pose,(p,b)->draw.accept(p));else draw.accept(pose);
    }
    private static void beam(PoseStack pose,Vec3 end,Vec3 camera,Vector3f cameraRight,double time,float alpha,float width){
        width*=8;
        double length=end.length();if(length<.001)return;
        Vec3 dir=end.scale(1/length),side=dir.cross(camera);
        if(side.lengthSqr()<.00001){Vec3 cr=new Vec3(cameraRight.x,cameraRight.y,cameraRight.z);side=cr.subtract(dir.scale(cr.dot(dir)));}
        if(side.lengthSqr()<.00001)side=dir.cross(Math.abs(dir.y)<.9?new Vec3(0,1,0):new Vec3(1,0,0));
        side=side.normalize();Vec3 up=dir.cross(side).normalize();
        double from=camera.lengthSqr()<1?1.2:0;if(length<=from)return;
        Vec3 start=dir.scale(from);
        var type=StarFantasyBossEffectRenderTypes.additivePositionColor();var out=BUFFER.getBuffer(type);
        for(int j=8;j>=1;j--)ribbon(pose,out,start,end,side,(.09+j*.055)*width,0x378CFF,.026F*alpha);
        ribbon(pose,out,start,end,side,.145*width,0x36BFFF,.52F*alpha);
        ribbon(pose,out,start,end,side,.075*width,0xB0F8FF,.9F*alpha);
        ribbon(pose,out,start,end,side,.026*width,0xF3FFFF,alpha);
        int segments=Math.max(12,Math.min(400,(int)(length*8)));
        for(int layer=0;layer<3;layer++)for(int i=0;i<segments;i++){
            double t0=from+(length-from)*i/segments,t1=from+(length-from)*(i+1)/segments;
            Vec3 a=helix(dir,side,up,t0,time,layer,width),b=helix(dir,side,up,t1,time,layer,width);
            float pulse=(float)(.35+.65*Math.pow(.5+.5*Math.sin(t0*3.8-time*12+layer),2));
            ribbon(pose,out,a,b,side,(.025+.045*pulse)*width,layer==0?0x4A91E5:0x78EFFF,alpha*pulse*.8F);
        }
        for(int i=0;i<28;i++){
            double t=(i*.618033+time*.5)%1,d=from+.3+t*Math.max(0,length-from-.3),a=i*2.39996+time;
            Vec3 center=dir.scale(d).add(side.scale(Math.cos(a)*.65*width)).add(up.scale(Math.sin(a)*.65*width));
            ribbon(pose,out,center,center.subtract(dir.scale(.12+i%4*.07)),side,.012*width,0xBBF9FF,alpha*.7F);
        }
        BUFFER.endBatch(type);
    }
    private static Vec3 helix(Vec3 dir,Vec3 side,Vec3 up,double d,double time,int layer,float width){
        double a=d*2.4-time*7+layer*Math.PI*2/3,r=(.22+.06*Math.sin(d*4-time*5))*width;
        return dir.scale(d).add(side.scale(Math.cos(a)*r)).add(up.scale(Math.sin(a)*r));
    }
    private static void ribbon(PoseStack p,VertexConsumer v,Vec3 a,Vec3 b,Vec3 side,double half,int color,float alpha){
        Vec3 offset=side.scale(half);
        point(p,v,a.add(offset),color,0);point(p,v,b.add(offset),color,0);point(p,v,b,color,alpha);point(p,v,a,color,alpha);
        point(p,v,a,color,alpha);point(p,v,b,color,alpha);point(p,v,b.subtract(offset),color,0);point(p,v,a.subtract(offset),color,0);
    }
    private static void point(PoseStack p,VertexConsumer v,Vec3 q,int color,float alpha){
        v.vertex(p.last().pose(),(float)q.x,(float)q.y,(float)q.z).color((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,alpha).endVertex();
    }
    private LifeRayEffect(){}
}
