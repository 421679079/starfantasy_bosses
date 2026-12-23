package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.combat.polearm.StaffForm;
import com.starfantasy.bosses.network.StaffSlamMessage;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffSlamEffects {
    private static final RenderType TEXTURE = StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyBossesMod.id("textures/effect/staff_slam.png"));
    private static final List<StaffSlamMessage> active = new ArrayList<>();
    private static ClientLevel level;
    private static final float SIZE = 3;
    private static final double TAU = 2 * Math.PI;

    private enum Tile {
        DIAL(0,0,192), COMPASS(192,0,192), WAKE(0,192,192), RING(384,0,128), ARC(384,128,128),
        CREST(192,192,128), CROWN(320,192,48), FEATHER(384,256,32), NEEDLE(416,256,64),
        FEATHER_GLOW(480,256,32), FEATHER_SHAFT(384,288,32),
        FLARE_TRAIL(384,384,64), FLARE_HEAD(448,384,32),
        HALO(192,320,64), GLINT(256,320,32), FACE(288,320,32), ENGRAVING(320,320,32), DOT(360,320,4);
        final float u,v,uu,vv;
        Tile(int x,int y,int size) {
            u=(x+.01f)/512; v=(y+.01f)/512; uu=(x+size-.01f)/512; vv=(y+size-.01f)/512;
        }
    }

    private record Ray(Vec3 axis, Quaternionf rotation, float length, float width, float delay, float brightness) {}
    private record Flake(Vec3 direction, float reach, float lag, float spin, float phase, float size, float fall) {}
    private record Dust(float angle,float depth,float reach,float lag,float size) {}
    private static final Ray[] rays = new Ray[21];
    private static final int[] STAR_RAYS = {0, 3, 5, 8, 11, 13, 16, 18};
    private static final Flake[] flakes = new Flake[24];
    private static final Dust[] dust = new Dust[49];

    private static final class Spread {
        private int seed = 1638;
        float between(double low,double high) {
            seed=seed*1664525+1013904223;
            return (float)(low+(high-low)*Integer.toUnsignedLong(seed)/4294967296.0);
        }
    }
    static {
        var random=new Spread();
        for(int i=0;i<rays.length;i++){
            double a=i*TAU/rays.length+random.between(-.081,.081), dx=Math.cos(a),dy=Math.sin(a);
            float len=(float)(random.between(1.85,4.1)*(.72+.55*Math.abs(dx)));
            float width=random.between(.17,.50)*(i%4==0?1.55f:1);
            Vec3 direction=new Vec3(dx,dy*.84,random.between(-.63,.58)*1.8).normalize();
            float delay=random.between(-.4,2);
            random.between(-.14,.12);
            var rotation=new Quaternionf().rotationYXZ(0,0,(float)Math.atan2(direction.y,direction.x))
                    .rotateY((float)-Math.asin(direction.z));
            rays[i]=new Ray(direction,rotation,len,width,delay,(float)(.76+.24*Math.abs(dx)));
        }
        for(int i=0;i<flakes.length;i++){
            double a=i*TAU/flakes.length+random.between(-.13,.13);
            var v=new Vec3(Math.cos(a),Math.sin(a)*.76,random.between(-.62,.62)).normalize();
            flakes[i]=new Flake(v,random.between(2.15,4.25),random.between(-1.7,2.2),random.between(-1.6,1.6),
                    random.between(0,TAU),random.between(.46,.85),random.between(.24,.85));
        }
        for(int i=0;i<dust.length;i++)dust[i]=new Dust(random.between(0,TAU),random.between(-1.1,1.1),
                random.between(.65,4.1),random.between(0,4),random.between(.014,.053)*(i%5==0?3:1));
    }
    public static void receive(StaffSlamMessage msg) {
        var world=Minecraft.getInstance().level;
        if(world==null || !world.dimension().location().equals(msg.dimension()))return;
        if(world!=level){active.clear();level=world;}
        active.add(msg);
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event){
        if(event.getLevel()==level){active.clear();level=null;}
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES || active.isEmpty() || level==null
                || !StarFantasyTranslucentWorldRenderer.shouldDefer())return;
        var camera=event.getCamera();
        var iter=active.iterator();
        while(iter.hasNext()){
            var cast=iter.next();
            float age=level.getGameTime()-cast.start()+event.getPartialTick();
            if(age>46){iter.remove();continue;}
            if(age<6 || !event.getFrustum().isVisible(new AABB(cast.center(),cast.center()).inflate(16)))continue;
            var pose=event.getPoseStack();
            var delta=cast.center().subtract(camera.getPosition());
            pose.pushPose();pose.translate(delta.x,delta.y,delta.z);
            var cameraRotation=new Quaternionf(camera.rotation());
            StarFantasyTranslucentWorldRenderer.defer(pose,(p,b)->draw(p,b,cast,age,cameraRotation));
            pose.popPose();
        }
    }

    private static float ease(float start,float end,float t){
        float u=Mth.clamp((t-start)/(end-start),0,1);
        return u*u*(3-2*u);
    }
    private static float fade(float start,float end,float t){return 1-ease(start,end,t);}
    private static int pale(int color,float white){
        return ((int)Mth.lerp(white,(color>>16)&255,255)<<16) | ((int)Mth.lerp(white,(color>>8)&255,255)<<8)
                | (int)Mth.lerp(white,color&255,255);
    }

    private static void draw(PoseStack p,MultiBufferSource buffers,StaffSlamMessage cast,float t,Quaternionf camera){
        VertexConsumer out = buffers.getBuffer(TEXTURE);
        boolean star=cast.form()==StaffForm.STAR;
        int main=cast.color(), light=pale(main,.65f),hot=pale(main,.94f);
        float grow=ease(6,11,t), pre=grow*fade(12.3f,15.8f,t), pop=ease(16.7f,19,t);
        float boost=(SIZE-1)*ease(15,18,t), scatter=1+boost, emblem=1+.7f*boost;
        float flash=ease(15,16.5f,t)*fade(16.5f,19.2f,t), peak=ease(17,18.8f,t)*fade(20,26,t);
        var facing=Axis.YP.rotation(cast.yaw());
        var relativeCamera=new Quaternionf(facing).conjugate().mul(camera);
        p.pushPose();p.mulPose(facing);p.scale(scatter,scatter,scatter);
        sprite(p,out,Tile.HALO,0,0,-.05,1.4f+3.25f*peak,1.4f+3.25f*peak,0,main,.86f*peak+.34f*pre+.44f*flash);
        rays(p,out,star,t,main,light);
        for(int i=0;i<dust.length;i++){
            var q=dust[i];float u=t-17-q.lag,k=1-(float)Math.exp(-Math.max(0,u)*.2);
            float d=.48f+k*q.reach,size=q.size*(1-.45f*k);
            sprite(p,out,i%5==0?Tile.GLINT:Tile.DOT,Math.cos(q.angle)*d,Math.sin(q.angle)*d*.75-.18*k,
                    q.depth*k,size,size,.78f+u*.02f,i%3==0?main:light,ease(0,2,u)*fade(5,16,u));
        }
        p.popPose();

        p.pushPose();p.mulPose(camera);p.scale(emblem,emblem,emblem);
        float travel=ease(17,27,t),width=.6f+5.9f*travel;
        sprite(p,out,star?Tile.WAKE:Tile.ARC,0,0,-.10,width,width,.08f+.12f*travel,main,ease(17,19,t)*fade(20,28,t)*.74f);
        width=1.85f*pre+3.16f*pop+.1f;
        sprite(p,out,star?Tile.DIAL:Tile.RING,0,0,-.08,width,width,star?-.08f-.17f*ease(6,30,t):.1f+.26f*ease(6,30,t),
                light,(.58f*pre+pop)*fade(23,31,t));
        float gs=.08f+.64f*pre+.99f*pop,hold=(pre+pop)*fade(23,32,t);
        p.scale(gs,gs,gs);
        width=star?2.5f:2.05f;
        sprite(p,out,star?Tile.COMPASS:Tile.CREST,0,0,0,width,width,star?.13f+ease(14,23,t)*.25f:0,main,hold);
        if(!star){
            sprite(p,out,Tile.CROWN,0,1.02,0,.84f,.84f,0,light,hold);
            sprite(p,out,Tile.CROWN,0,-.99,0,.5f,.5f,Mth.PI,main,hold);
        }
        p.popPose();

        p.pushPose();p.mulPose(facing);
        float spin=.82f+ease(7,17,t)*1.26f+ease(16.5f,34,t)*.81f;
        float side=(1+.38f*boost)*(.06f+.36f*pre+.48f*pop)*(.8f+.2f*fade(24,36,t));
        float opacity=grow*fade(27,37,t);
        if(opacity>.005f){
            p.pushPose();p.mulPose(new Quaternionf().rotationXYZ(.36f+spin*.23f,.43f+spin*.53f,.47f+spin*.21f));
            p.scale(side,side,side);cube(p,out,main,light,hot,opacity);p.popPose();
        }
        p.scale(scatter,scatter,scatter);
        if (star) drawFlareHeads(p, out, t, relativeCamera, light);
        if (t >= 16) {
            var particles = star ? buffers.getBuffer(StaffStarSprite.TEXTURE) : out;
            int flakeColor = pale(main, .36f);
            for (int i = 0; i < flakes.length; i++) {
                flake(p, particles, flakes[i], star, t, relativeCamera, main, i % 5 == 0 ? light : flakeColor);
            }
            if (star) out = buffers.getBuffer(TEXTURE);
        }
        sprite(p,out,Tile.GLINT,0,0,.49,4.8f*flash+1.55f*peak+.15f*pre,2.3f*flash+1.04f*peak+.15f*pre,0,hot,flash+peak+pre*.6f);
        p.popPose();
    }

    private static float cubicOut(float age, float duration) {
        float remaining = 1 - Mth.clamp(age / duration, 0, 1);
        return 1 - remaining * remaining * remaining;
    }

    private static float flareTipDistance(Ray ray, float age) {
        return .40f + ray.length * .84f * cubicOut(age, 5) + .54f * ease(4, 12, age);
    }

    private static void rays(PoseStack p, VertexConsumer out, boolean star, float t, int main, int light) {
        Tile tile = star ? Tile.FLARE_TRAIL : Tile.NEEDLE;
        int count = star ? STAR_RAYS.length : rays.length;
        for (int slot = 0; slot < count; slot++) {
            int i = star ? STAR_RAYS[slot] : slot;
            Ray ray = rays[i];
            float age = t - 17 - ray.delay;
            float alpha = ease(0, 1.5f, age) * fade(4, 10.6f, age) * ray.brightness;
            if (alpha <= .006f) continue;

            float shoot = cubicOut(age, 5.1f), vanish = ease(4.4f, 12, age);
            float inner = .30f + .53f * shoot + 1.55f * vanish;
            float length = Math.max(.01f, .31f + ray.length * shoot + .50f * vanish - inner);
            float width = ray.width * (.6f + shoot) * (1 - .8f * vanish);
            float center;
            if (star) {
                length = Math.max(.02f, .67f * length);
                center = flareTipDistance(ray, age) - length / 2;
                alpha *= .78f;
            } else {
                center = inner + length / 2;
                boolean primary = i % 3 == 0;
                width *= primary ? 1.18f : .88f;
                alpha *= primary ? 1 : .72f;
            }
            int color = i % 4 == 0 ? main : light;
            p.pushPose();
            p.translate(ray.axis.x * center, ray.axis.y * center, ray.axis.z * center);
            p.mulPose(ray.rotation);
            quad(p, out, tile, length, width, color, alpha);
            p.mulPose(Axis.XP.rotationDegrees(90));
            quad(p, out, tile, length, width * .63f, color, alpha);
            p.popPose();
        }
    }

    private static void drawFlareHeads(PoseStack p, VertexConsumer out, float t, Quaternionf relativeCamera, int light) {
        for (int i : STAR_RAYS) {
            Ray ray = rays[i];
            float age = t - 17 - ray.delay;
            float alpha = ease(0, 1.5f, age) * fade(5, 10, age);
            if (alpha <= .006f) continue;

            float end = flareTipDistance(ray, age);
            float size = (.22f + ray.width * .72f) * (1 - .44f * ease(3, 10, age));
            p.pushPose();
            p.translate(ray.axis.x * end, ray.axis.y * end, ray.axis.z * end);
            p.mulPose(relativeCamera);
            p.mulPose(Axis.ZP.rotation((i % 3 - 1) * .18f));
            quad(p, out, Tile.FLARE_HEAD, size, size, light, alpha);
            p.popPose();
        }
    }

    private static void flake(PoseStack p,VertexConsumer out,Flake q,boolean star,float t,Quaternionf camera,int main,int light){
        float age=t-18-q.lag,alpha=ease(0,2,age)*fade(12,24,age);
        if(alpha<=.006f)return;
        float late=Mth.clamp(age/21,0,1);
        double distance=(star?.27:.25)+q.reach*(1-Math.exp(-Math.max(0,age)*(star?.21:.15)));
        Vec3 pos=q.direction.scale(distance);
        float width,height,turn;
        if(star){
            pos=pos.add(0,-.30*q.fall*late*late,0);
            width=height=q.size*(.78f+.14f*Mth.cos(q.phase))*(.88f+.12f*Mth.cos(q.phase+age*.64f));
            turn=q.phase*.30f+q.spin*(.24f+late*.81f);
        }else{
            float flap=Mth.sin(q.phase+age*.22f);
            pos=pos.add(Math.sin(q.phase+age*.17)*.17*late,.27*Math.sin(late*Math.PI)-q.fall*late*late,0);
            width=q.size*(.77f+.23f*Math.abs(flap));height=q.size;
            turn=(float)Math.atan2(q.direction.y,q.direction.x)-.78f+q.spin*late+.20f*flap;
        }
        p.pushPose();p.translate(pos.x,pos.y,pos.z);p.mulPose(camera);p.mulPose(Axis.ZP.rotation(turn));
        if (star) {
            StaffStarSprite.star(p, out, width * .5f, main, light, alpha);
        } else {
            quad(p, out, Tile.FEATHER_GLOW, width, height, main, alpha);
            quad(p, out, Tile.FEATHER, width, height, light, alpha);
            quad(p, out, Tile.FEATHER_SHAFT, width, height, 0xffffff, alpha);
        }
        p.popPose();
    }

    private static void cube(PoseStack p,VertexConsumer out,int main,int light,int hot,float alpha){
        for(int i=0;i<6;i++){
            p.pushPose();
            if(i<4)p.mulPose(Axis.YP.rotationDegrees(i*90));else p.mulPose(Axis.XP.rotationDegrees(i==4?-90:90));
            p.translate(0,0,.36);quad(p,out,Tile.DOT,.72f,.72f,i%2==0?light:main,alpha*.92f);
            p.translate(0,0,.14);quad(p,out,Tile.FACE,1,1,i%3==0?light:main,alpha*.93f);
            p.translate(0,0,.009);quad(p,out,Tile.ENGRAVING,1.018f,1.018f,hot,alpha);p.popPose();
        }
    }
    private static void sprite(PoseStack p,VertexConsumer out,Tile tile,double x,double y,double z,float w,float h,
                               float rotation,int color,float alpha){
        if(alpha<=.006f)return;
        p.pushPose();p.translate(x,y,z);p.mulPose(Axis.ZP.rotation(rotation));
        quad(p,out,tile,w,h,color,alpha);p.popPose();
    }
    private static void quad(PoseStack p,VertexConsumer out,Tile tile,float width,float height,int color,float alpha){
        float x=width*.5f,y=height*.5f;
        int a=(Mth.clamp((int)(alpha*255),0,255)<<24)|(color&0xffffff);
        vertex(p,out,-x,-y,tile.u,tile.vv,a);vertex(p,out,x,-y,tile.uu,tile.vv,a);
        vertex(p,out,x,y,tile.uu,tile.v,a);vertex(p,out,-x,y,tile.u,tile.v,a);
    }
    private static void vertex(PoseStack p,VertexConsumer out,float x,float y,float u,float v,int color){
        out.vertex(p.last().pose(),x,y,0).color(color).uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
    private StaffSlamEffects(){}
}
