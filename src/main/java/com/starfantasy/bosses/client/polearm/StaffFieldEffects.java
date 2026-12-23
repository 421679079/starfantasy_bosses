package com.starfantasy.bosses.client.polearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.combat.polearm.StaffFieldStage;
import com.starfantasy.bosses.network.StaffFieldMessage;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, value = Dist.CLIENT)
public final class StaffFieldEffects {
    private static final RenderType TEXTURE = StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyBossesMod.id("textures/effect/staff_field.png"));
    private static final List<StaffFieldMessage> active = new ArrayList<>();
    private static ClientLevel level;
    private static final double TAU = 2 * Math.PI;
    private static final double GROUND_TILE_RADIUS = StaffFieldStage.RADIUS * 48.0 / 38;

    private static final Vec3 CROSSING = new Vec3(0, 1.14, .10);
    private static final double FALL_SIGIL_HEIGHT = 4.35;
    private static final double FALL_SCALE = 1.5;
    private static final Vec3 FALL_SOURCE = new Vec3(0, FALL_SIGIL_HEIGHT - .04, 0);
    private static final double FALL_TIP_Y = .07;
    private static final double FALL_START = StaffFieldStage.FALL.hitTick(0) - 2.5;
    private static final int FALL_PULSES = 8;
    static final int FEATHER_TICKS = 7;
    private static final double FALL_FEATHER_HEIGHT = 1.42;

    static void feathers(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, int color,
                         double age, double phase, int count) {
        if (age < 0 || age >= FEATHER_TICKS) return;
        new Frame(pose, buffers.getBuffer(TEXTURE), camera, Vec3.ZERO, color, age)
                .feathers(age, phase, count, FALL_FEATHER_HEIGHT);
    }

    private static Vec3 crossSource(int side) { return new Vec3(side * 2.55, 3.52, -.10); }

    public static void receive(StaffFieldMessage msg) {
        var world = Minecraft.getInstance().level;
        if (world == null || !world.dimension().location().equals(msg.dimension())) return;
        if (level != world) { active.clear(); level = world; }
        active.add(msg);
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (level == event.getLevel()) { active.clear(); level = null; }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || active.isEmpty()
                || level == null || !StarFantasyTranslucentWorldRenderer.shouldDefer()) return;
        var camera = event.getCamera();
        var iter = active.iterator();
        while (iter.hasNext()) {
            var cast = iter.next();
            float age = level.getGameTime() - cast.start() + event.getPartialTick();
            if (age >= cast.stage().visualTicks) { iter.remove(); continue; }
            if (age < 0 || !event.getFrustum().isVisible(new AABB(cast.center(), cast.center()).inflate(4, 6, 4))) continue;
            Vec3 delta = cast.center().subtract(camera.getPosition());
            var facing = Axis.YP.rotation(cast.yaw());
            var inverse = new Quaternionf(facing).conjugate();
            var cameraLocal = new Vec3(inverse.transform(delta.reverse().toVector3f()));
            var billboard = inverse.mul(camera.rotation());
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(delta.x, delta.y, delta.z);
            pose.mulPose(facing);
            StarFantasyTranslucentWorldRenderer.defer(pose, (p, b) -> {
                if (cast.stage() == StaffFieldStage.CROSS) crossEmitters(p, b, cast.color(), age);
                var frame = new Frame(p, b.getBuffer(TEXTURE), billboard, cameraLocal, cast.color(), age);
                switch (cast.stage()) {
                    case RISE -> frame.rise();
                    case CROSS -> frame.cross();
                    case FALL -> frame.fall();
                }
            });
            pose.popPose();
        }
    }

    private static void crossEmitters(PoseStack p, MultiBufferSource buffers, int color, float t) {
        for (int i = 0; i < 2; i++) {
            double age = t - StaffFieldStage.CROSS.hitTick(i);
            double alpha = window(age, -3.3, -1.4, 3.7, 5.8);
            if (alpha < .012) continue;
            Vec3 source = crossSource(i == 0 ? -1 : 1);
            p.pushPose();
            p.translate(source.x, source.y, source.z);
            StaffBeamEffects.alignToBeam(p, CROSSING.subtract(source));
            StaffBeamEffects.emitter(p, buffers.getBuffer(StaffBeamEffects.MATERIAL), color, false, (float)(age+3.3), (float)alpha);
            p.popPose();
        }
    }

    private enum Tile {
        ROOT(0,0,96,96), SKY(96,0,96,96), CORE(0,96,48,80), HAZE(48,96,48,80),
        POOL(96,96,48,80), HALO(144,96,64,64), FEATHER(0,176,32,32), SHAFT(32,176,32,32),
        RIM(64,176,32,32), GLINT(96,176,32,32), CROSS(128,176,32,32), WHITE(208,0,4,4),
        SURGE(192,176,48,64), STREAK(240,176,12,64);
        final float u, v, uu, vv;
        Tile(int x, int y, int width, int height) {
            u = (x+.01f)/256; v = (y+.01f)/256;
            uu = (x+width-.01f)/256; vv = (y+height-.01f)/256;
        }
    }

    private static double ease(double a, double b, double t) {
        double u = Mth.clamp((t-a)/(b-a), 0, 1);
        return u*u*(3-2*u);
    }

    private static double window(double t, double a, double b, double c, double d) {
        return ease(a,b,t) * (1-ease(c,d,t));
    }

    private static int pale(int color, float white) {
        return (int)Mth.lerp(white,(color>>16)&255,255)<<16 | (int)Mth.lerp(white,(color>>8)&255,255)<<8
                | (int)Mth.lerp(white,color&255,255);
    }

    private static final class Frame {
        final PoseStack p;
        final VertexConsumer out;
        final Quaternionf camera;
        final Vec3 eye;
        final int base, light, hot;
        final double t;

        Frame(PoseStack pose, VertexConsumer out, Quaternionf camera, Vec3 eye, int color, double age) {
            this.p=pose; this.out=out; this.camera=camera; this.eye=eye; base=color;
            light=pale(color,.48f); hot=pale(color,.88f); t=age;
        }

        void quad(Tile tile, double width, double height, int color, double opacity) {
            quad(tile,width,height,color,opacity,tile.v,tile.vv);
        }

        void quad(Tile tile, double width, double height, int color, double opacity, float top, float bottom) {
            float x=(float)(width*.5), y=(float)(height*.5);
            int argb = ((int)(255*Mth.clamp(opacity,0,1))<<24) | (color & 0xffffff);
            vertex(-x,-y,tile.u,bottom,argb); vertex(x,-y,tile.uu,bottom,argb);
            vertex(x,y,tile.uu,top,argb); vertex(-x,y,tile.u,top,argb);
        }

        void vertex(float x, float y, float u, float v, int color) {
            out.vertex(p.last().pose(),x,y,0).color(color).uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
        }

        void sheet(Tile tile, Vec3 pos, Quaternionf rotation, double width, double height, int color, double alpha) {
            if (alpha<.012 || width<=0 || height<=0) return;
            p.pushPose(); p.translate(pos.x,pos.y,pos.z); p.mulPose(rotation);
            quad(tile,width,height,color,alpha); p.popPose();
        }

        void seal(Tile tile, double y, double radius, double turn, int color, double alpha) {
            sheet(tile,new Vec3(0,y,0),new Quaternionf().rotationX((float)(-Math.PI/2)).rotateZ((float)turn),
                    radius*2,radius*2,color,alpha);
        }

        void sprite(Tile tile, Vec3 pos, double w, double h, double turn, int color, double alpha) {
            sheet(tile,pos,new Quaternionf(camera).rotateZ((float)turn),w,h,color,alpha);
        }

        void pin(Vec3 pos, double w, double h, double alpha) { sprite(Tile.CROSS,pos,w,h,0,hot,alpha); }

        void flash(double y, double size, double alpha) {
            var at=new Vec3(0,y,0);
            sprite(Tile.HALO,at,size,size,0,base,alpha*.55);
            sprite(Tile.GLINT,at,size*1.07,size*.57,0,hot,alpha);
        }

        void box(Vec3 at, Quaternionf rotation, double w, double h, double d, int color, double alpha) {
            if (alpha<.012) return;
            p.pushPose(); p.translate(at.x,at.y,at.z); p.mulPose(rotation);
            p.scale((float)w,(float)h,(float)d);
            for (int i=0;i<6;i++) {
                p.pushPose();
                p.mulPose(i<4 ? Axis.YP.rotationDegrees(i*90) : Axis.XP.rotationDegrees(i==4?-90:90));
                p.translate(0,0,.5); quad(Tile.WHITE,1,1,color,alpha); p.popPose();
            }
            p.popPose();
        }

        void laser(Vec3 source, Vec3 head, double width, double alpha, boolean falling) {
            Vec3 delta=source.subtract(head);
            double length=delta.length();
            if (alpha<.012 || length<.012 || width<=0) return;
            Vec3 axis=delta.scale(1/length), mid=head.lerp(source,.5);
            Vec3 side=axis.cross(eye.subtract(mid));
            if (side.lengthSqr()<.00001) side=axis.cross(Math.abs(axis.y)>.8 ? new Vec3(1,0,0) : new Vec3(0,1,0));
            side=side.normalize();
            Vec3 normal=side.cross(axis).normalize();
            var rot=new Quaternionf().setFromNormalized(new Matrix3f().setColumn(0,side.toVector3f())
                    .setColumn(1,axis.toVector3f()).setColumn(2,normal.toVector3f()));
            sheet(Tile.HAZE,mid,rot,width*5.4,length,base,alpha);
            if (!falling) rails(head,axis,side,normal,rot,length,width,alpha);
            int center=falling ? light : hot;
            for (int i=0;i<3;i++)
                sheet(Tile.CORE,mid,new Quaternionf(rot).rotateY((float)(i*Math.PI/3)),width*2.75,length,
                        i==0?center:base,alpha*(i==0?1:.74));
            if (falling) fallFlow(side,normal,rot,length,width,alpha);
        }

        void rails(Vec3 head, Vec3 axis, Vec3 side, Vec3 normal, Quaternionf rot, double length, double width, double alpha) {
            for (int i=0;i<8;i++) {
                double angle=i*TAU/8+.13, radius=width*(.64+.76*(i%2));
                double drift=(1+Math.sin(i*14.3+t*.49))*.065;
                double low=.14+.105*(i%4)+drift, high=.96-drift;
                Vec3 at=head.add(axis.scale(length*(low+high)/2)).add(side.scale(Math.cos(angle)*radius))
                        .add(normal.scale(Math.sin(angle)*radius));
                double w=width*(i%3==0?.12:.055);
                box(at,rot,w,length*(high-low),w,i%2==1?light:base,alpha*(i%2==1?.91:.76));
            }
        }

        void fallFlow(Vec3 side, Vec3 normal, Quaternionf rot, double length, double width, double alpha) {
            double distance=FALL_SOURCE.y-FALL_TIP_Y;
            for (int i=0;i<8;i++) {
                double angle=i*TAU/8+.13, radius=width*(.64+.76*(i%2));
                Vec3 offset=side.scale(Math.cos(angle)*radius).add(normal.scale(Math.sin(angle)*radius));
                double span=1.1+.42*(i%3);
                double front=((t-FALL_START)*(.77+.13*(i%3))+i*2.37)%(distance+span);
                flowStrip(Tile.STREAK,offset,rot,length,front,span,width*(i%2==1?.19:.24),i%2==1?light:hot,alpha);
            }
            for (int i=0;i<FALL_PULSES;i++) {
                int hit=StaffFieldStage.FALL.hitTick(i);
                double front=i==0 && t<hit ? length : distance*(1+(t-hit)/4);
                flowStrip(Tile.SURGE,Vec3.ZERO,rot,length,front,2.04,width*2.18,0xffffff,alpha);
            }
        }

        void flowStrip(Tile tile, Vec3 offset, Quaternionf rot, double length, double front, double span,
                       double width, int color, double alpha) {
            double back=front-span, from=Math.max(0,back), to=Math.min(length,front);
            if (to-from<.001) return;
            float top=Mth.lerp((float)((from-back)/span),tile.v,tile.vv);
            float bottom=Mth.lerp((float)((to-back)/span),tile.v,tile.vv);
            p.pushPose();
            p.translate(offset.x,FALL_SOURCE.y-(from+to)*.5,offset.z);
            p.mulPose(rot);
            quad(tile,width,to-from,color,alpha,top,bottom);
            p.popPose();
        }

        void groundPulse(double age, double phase, int count, double height, boolean sustained) {
            if (age < 0 || age >= FEATHER_TICKS) return;
            double grow = 1 - Math.pow(1 - Mth.clamp(age / 3, 0, 1), 2);
            double radius = StaffFieldStage.RADIUS * (.16 + .84 * grow);
            seal(Tile.SKY, .088, radius * 48 / 40, phase, hot,
                    window(age, -.15, .35, 3.1, 4.7) * (sustained ? .70 : .95));

            feathers(age, phase, count, height);
            if (sustained && age < 2.1) {
                double r = StaffFieldStage.RADIUS * (.58 + .31 * grow);
                double alpha = (1 - ease(.3, 2.1, age)) * .94;
                for (int i = 0; i < 3; i++) {
                    double a = phase + TAU * i / 3;
                    pin(new Vec3(r * Math.cos(a), .34, r * Math.sin(a)), .56, .90, alpha);
                }
            }
        }

        void feathers(double age, double phase, int count, double height) {
            for (int i = 0; i < count; i++) {
                double k = Mth.clamp((age - .14 * (i % 3)) / 6.5, 0, 1);
                if (k <= 0 || k >= 1) continue;
                double angle = phase + TAU * i / count + .13 * Math.sin(i * 2.1 + phase);
                double reach = StaffFieldStage.RADIUS * (.89 + .10 * Math.cos(i * 1.7 + phase));
                double r = .15 + (reach - .15) * (1 - Math.pow(1 - k, 2.5));
                double y = .18 + height * (.76 + .23 * Math.sin(i + phase)) * Math.sin(Math.PI * k);
                var at = new Vec3(Math.cos(angle) * r, y, Math.sin(angle) * r);
                double size = (.59 + .085 * (i % 3)) * (1 - .16 * k);
                double turn = angle + k * (i % 2 == 0 ? -.94 : 1.12);
                double opacity = window(k, 0, .09, .75, 1);
                sprite(Tile.RIM, at, size, size, turn, base, opacity);
                sprite(Tile.FEATHER, at, size, size, turn, light, opacity);
                sprite(Tile.SHAFT, at, size, size, turn, 0xffffff, opacity);
            }
        }

        void chips(double start, int count, double reach, double high, boolean falling) {
            for (int i=0;i<count;i++) {
                double age=t-start-(i%3)*.53;
                if (i%3==0 || age<=0 || age>9) continue;
                double a=i*2.39996+.42, k=Mth.clamp(age/8,0,1);
                double radius=(.08+reach*(.65+.32*Math.pow(Math.sin(i*9.13),2)))*(1-(1-k)*(1-k));
                double y=falling ? .14+high*Math.sin(Math.PI*k)*(.45+.45*Math.pow(Math.sin(i*5.3),2))
                        : .12+high*(.35+.65*Math.pow(Math.cos(i*4),2))*k;
                var at=new Vec3(Math.cos(a)*radius,y,Math.sin(a)*radius);
                double opacity=window(age,0,1.1,3.9,8.7);
                box(at,Axis.ZP.rotation((float)(a+k)),.043,falling?.08:.13,.045,i%2==1?light:base,opacity);
            }
        }

        void rise() {
            double alpha=window(t,0,.8,4.7,8.8), grow=ease(.7,3.9,t), clear=ease(5.7,10,t);
            double top=.09+3.53*grow, tail=.06+2.75*clear;
            seal(Tile.ROOT,.04,GROUND_TILE_RADIUS*(.4+.6*ease(0,2,t)),.18+.13*ease(0,5,t),light,alpha);
            groundPulse(t - StaffFieldStage.RISE.hitTick(0), -.18, 2, 1.85, false);
            seal(Tile.POOL,.048,1.36,0,base,alpha*.88);
            laser(new Vec3(0,tail,0),new Vec3(0,top,0),(.30+.15*window(t,1,2.5,4.4,7))*(1-.8*clear),
                    window(t,1,1.9,5.7,10),false);
            double crown=window(t,1.9,3.6,5.6,9);
            seal(Tile.ROOT,top-.04,.28+.26*grow+.18*clear,.18-.17*grow,hot,crown);
            for (int i=0;i<4;i++) {
                double a=i*TAU/4+.24, r=.40+.25*grow;
                double y=.22+(2.15+.40*(i%2))*ease(2+i*.38,6+i*.38,t);
                pin(new Vec3(r*Math.cos(a),y,r*Math.sin(a)),.24,.54,crown*.9);
                a=i*TAU/4+.58; r=.56+.48*grow;
                pin(new Vec3(r*Math.cos(a),.14+.45*grow,r*Math.sin(a)),.32,.32,alpha);
            }
            flash(.19,1.62,window(t,.9,1.9,3.4,6)); chips(2,14,StaffFieldStage.RADIUS,2.13,false);
        }

        void cross() {
            seal(Tile.ROOT,.036,GROUND_TILE_RADIUS*(.55+.45*ease(.2,4,t)),.22-.2*ease(0,9,t),base,window(t,.2,2.2,7,11)*.68);
            for (int i=0; i<2; i++) {
                int hit = StaffFieldStage.CROSS.hitTick(i);
                groundPulse(t-hit, .42+i*1.15, 2, 1.08, false);
                diagonal(i==0?-1:1, hit);
            }
        }

        void diagonal(int side, int impact) {
            double u=t-impact;
            if (u < -3.3 || u >= 5.8) return;
            var source=crossSource(side);
            var crossing=CROSSING;
            var through=crossing.subtract(source);
            double ground=(source.y-.065)/(source.y-crossing.y);
            double reach=u<=0?ease(-1.55,0,u):1+(ground-1)*ease(0,.65,u);
            laser(source,source.add(through.scale(reach)),.255*(1-.4*ease(3.7,5.8,u)),window(u,-1.55,-.70,3.25,5.8),false);
            if (u>=0 && u<2.2) {
                double contact=1-ease(.2,2.2,u);
                sprite(Tile.GLINT,crossing.add(0,0,.14),1.32,.64,-side*.53,hot,contact);
                for (int i=0;i<3;i++) {
                    double dir=i*TAU/3+.55*side, r=.16+.44*Mth.clamp(u/2.5,0,1);
                    pin(new Vec3(Math.cos(dir)*r,crossing.y+Math.sin(dir)*r,.2),.11,.16,contact);
                }
            }
            var foot=source.add(through.scale(ground));
            pin(new Vec3(foot.x,.11,foot.z),.45,.29,window(u,.35,.76,2.55,4.5));
        }

        void fallSigil(double end) {
            double wind=window(t,4,9.4,end,end+4);
            if (wind<.012) return;
            double radius=.22+.78*ease(4.3,10,t)+.13*ease(15,20,t);
            p.pushPose();
            p.translate(0, FALL_SIGIL_HEIGHT, 0);
            p.scale((float)FALL_SCALE, (float)FALL_SCALE, (float)FALL_SCALE);
            seal(Tile.SKY,0,radius,.38+.46*ease(4,14,t),light,wind);
            seal(Tile.ROOT,.11,radius*.73,-.25-.55*ease(4,14,t),base,wind*.91);
            for (int i=0;i<8;i++) {
                double a=i*TAU/8+.38, r=.85*radius, low=-.13-(i%2==1?.09:.27)*wind, high=-.045;
                box(new Vec3(Math.cos(a)*r,(low+high)/2,Math.sin(a)*r),Axis.YP.rotation(.5f),.037,high-low,.037,
                        i%2==1?base:light,wind);
            }
            seal(Tile.POOL,-.025,radius,0,light,wind*.68);
            for (int i=0;i<4;i++) {
                double a=i*TAU/4+.2+.4*ease(4,14,t), r=radius*.86;
                pin(new Vec3(r*Math.cos(a),0,r*Math.sin(a)),.29,.45,wind);
            }
            p.popPose();
        }

        void fall() {
            double first=StaffFieldStage.FALL.hitTick(0), end=StaffFieldStage.FALL.hitTick(FALL_PULSES-1)+2;
            fallSigil(end);
            seal(Tile.ROOT,.04,GROUND_TILE_RADIUS*(.56+.44*ease(6.5,13,t)),.13,base,window(t,6.5,11,end,end+1.5)*.86);
            double tip=Mth.lerp(ease(FALL_START,first,t),FALL_SIGIL_HEIGHT-.08,FALL_TIP_Y), age=t-first;
            double beat=age>=0 && t<end ? 1-ease(0,1.5,age%2) : 0;
            laser(FALL_SOURCE,new Vec3(0,tip,0),FALL_SCALE*.47*(.63+.42*ease(12,14,t))*(1-.84*ease(end,end+3.6,t)),
                    window(t,FALL_START,12.4,end,end+3.6),true);
            if (age>=0 && t<end+1.5) {
                double hold=1-ease(end,end+1.5,t);
                seal(Tile.POOL,.056,1.02+.22*beat,0,base,(.53+.32*beat)*hold);
                flash(.32,1.65+.95*beat,(.46+.54*beat)*hold);
            }
            for (int i=0; i<FALL_PULSES; i++)
                groundPulse(t-StaffFieldStage.FALL.hitTick(i), .30+i*2.39996, i==0?2:1, FALL_FEATHER_HEIGHT, true);
            flash(tip,1.26,window(t,11.8,12.9,14.3,16.4));
            double impact=window(t,13.4,14.3,16.2,20.5), spread=1-Math.pow(1-Mth.clamp((t-13.4)/6.4,0,1),2.6);
            seal(Tile.POOL,.054,1.62,0,light,impact);
            flash(.19,2.04,impact); chips(13.9,19,StaffFieldStage.RADIUS,1.72,true);
            for (int i=0;i<8;i++) {
                double a=(i+.5)*TAU/8, r=.46+1.29*spread;
                box(new Vec3(Math.cos(a)*r,.13,Math.sin(a)*r),Axis.YP.rotation((float)(Math.PI/2-a)),
                        .065,.07,.21+.26*spread,light,impact*(1-.6*spread));
                pin(new Vec3(Math.cos(a)*r,.22+.31*spread,Math.sin(a)*r),.40,.83,
                        window(t,13.8+i%3*.20,14.9,16.2,19.7));
            }
        }
    }
    private StaffFieldEffects() {}
}
