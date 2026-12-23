package com.starfantasy.bosses.client.ruingrader;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.ruingrader.GraderEnergy;
import com.starfantasy.bosses.entity.ruingrader.GraderMove;
import com.starfantasy.bosses.entity.ruingrader.GraderPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.starfantasy.bosses.entity.ruingrader.GraderEnergy.*;

final class EnergyEffects {
    private static final String DIR="textures/entity/ruin_grader/";
    private static final RenderType ARC=StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyBossesMod.id(DIR+"orb-arc.png"));
    private static final RenderType GROUND_ARC=StarFantasyBossEffectRenderTypes.additiveTexture(StarFantasyBossesMod.id(DIR+"orb-arc.png"));
    private static final RenderType PULL=StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyBossesMod.id(DIR+"pull-arc.png"));
    private static final RenderType STAR=StarFantasyBossEffectRenderTypes.pixelFx(
            ResourceLocation.fromNamespaceAndPath("star_fantasy_library","textures/cil_particle/star.png"));
    private static final int SIDES=32, BANDS=8;
    private static final Vec3[][] SPHERE=new Vec3[BANDS*2+1][SIDES+1];
    private static final Vec3 UP=new Vec3(0,1,0);
    static {
        for (int j=-BANDS;j<=BANDS;j++) {
            double pitch=j*Math.PI/(2*BANDS);
            for (int i=0;i<=SIDES;i++) SPHERE[j+BANDS][i]=radial(i*Math.PI*2/SIDES)
                    .scale(Math.cos(pitch)).add(0,Math.sin(pitch),0);
        }
    }
    private static Vec3 radial(double a) { return new Vec3(Math.cos(a),0,Math.sin(a)); }
    private static double unit(double d) { return Mth.clamp(d,0,1); }
    private static int tint(int rgb,double alpha) { return rgb|((int)(unit(alpha)*255)<<24); }

    static void render(GraderEffects.Frame frame) {
        var b=frame.boss;
        double now=b.level().getGameTime()+frame.partial;
        boolean launching=frame.t>=40 && frame.t<45 && b.energyVisuals().isEmpty();
        if (frame.move==GraderMove.ENERGY && frame.t>=7 && (frame.t<40 || launching)) {
            var eye=GraderPose.eye(frame.move,Math.min(frame.t,40)).place(Vec3.ZERO,frame.yaw).origin().add(0,.22,0);
            double f=unit((frame.t-7)/28);
            sphere(frame,position(eye,frame.t-40),1.09*f*f*(3-2*f),1,(int)frame.t-40,false);
        }
        for (var raw:b.energyVisuals().getList("Balls",Tag.TAG_COMPOUND)) {
            var tag=(CompoundTag)raw;
            double age=now-tag.getLong("Start");
            if (age<0 || age>=END) continue;
            Vec3 from=point(tag,"Origin").subtract(frame.feet),p=position(from,age);
            double radius=1.09*unit((END-age)/10);
            if (age<RISE) {
                Vec3 end=position(from,Math.max(0,age-7));
                Vec3 width=p.subtract(end).cross(frame.right.cross(frame.up)).normalize();
                frame.strip(end,p,Vec3.ZERO,width.scale(.29),0xffbb36,.82*(1-age/RISE));
                for (int j=0;j<20;j++) {
                    double u=(age*.12+j*.31)%1;
                    Vec3 q=p.add(radial(2.4*j).scale(.74)).add(0,-u*2.6*(1-age/RISE),0);
                    frame.strip(q,q.add(0,-.64,0),frame.right.scale(.032),Vec3.ZERO,0xffdd63,(1-u)*(1-age/RISE));
                }
            } else if (age<SHRINK) {
                double phase=(age-RISE)%ROUND;
                if (phase<10) ring(frame,p,20*(1-phase*phase*.01),.36,0xffda78,1-phase*.1);
                var victim=phase<PULL_TICKS && tag.contains("PullId") ? b.level().getEntity(tag.getInt("PullId")) : null;
                if (victim!=null) {
                    Vec3 to=victim.getPosition(frame.partial).subtract(frame.feet).add(0,victim.getBbHeight()*.52,0);
                    Vec3 dir=to.subtract(p).normalize();
                    Vec3 start=p.add(dir.scale(radius)),axis=to.subtract(start);
                    Vec3 width=axis.cross(frame.right.cross(frame.up)).normalize().scale(Mth.clamp(axis.length()*.054,.18,.68));
                    float v=(((int)age+victim.getId())&15)/16F;
                    frame.quad(PULL,start.lerp(to,.5),axis.scale(.5),width,0,v,1,v+1/16F,0xffffff,1);
                }
                for (int j=0;j<ARROWS;j++) {
                    double time=phase-FIRST_SHOT-j*INTERVAL;
                    if (time<0 || time>=FLIGHT) continue;
                    String key="L"+j;
                    Vec3 end=tag.contains(key+"X")?point(tag,key).subtract(frame.feet):null;
                    arrow(frame,p,end,j*2*Math.PI/ARROWS+(age>=RISE+ROUND?.31:0),time);
                }
            }
            sphere(frame,p,radius,1,(int)age,false);
        }
        var bursts=b.burstVisuals();
        if (bursts.isEmpty()) return;
        double age=now-bursts.getLong("Start");
        if (age<=0 || age>=10) return;
        double radius=BURST_RADIUS*unit(age/5),opacity=unit((10-age)/5);
        for (int i=0;i<11;i++) {
            Vec3 p=point(bursts,"P"+i).subtract(frame.feet);
            sphere(frame,p,radius,opacity,(int)age,true);
            ring(frame,p.add(0,.045,0),radius,radius*.066,0xffffff,opacity);
        }
    }

    private static Vec3 curve(Vec3 a,Vec3 b,Vec3 c,Vec3 d,double t) {
        double u=1-t;
        return a.scale(u*u*u).add(b.scale(3*u*u*t)).add(c.scale(3*u*t*t)).add(d.scale(t*t*t));
    }
    private static Vec3 path(Vec3 ball,Vec3 end,Vec3 dir,Vec3 turn,double age) {
        if (age<SPREAD || end==null)
            return curve(ball,ball.add(dir.scale(3.2)).add(0,.4,0),turn.subtract(dir.scale(2.7)),turn,unit(age/SPREAD));
        return curve(turn,turn.add(dir.scale(4.5)),end.add(dir.scale(3.6)).add(dir.cross(UP).scale(1.4)).add(0,5.7,0),
                end.add(0,.06,0),unit((age-SPREAD)/WARNING));
    }
    private static void arrow(GraderEffects.Frame frame,Vec3 ball,Vec3 end,double angle,double age) {
        Vec3 dir=radial(angle);
        Vec3 turn=ball.add(dir.scale(8.8)).add(0,2+1.35*Math.cos(angle*2+.7),0);
        Vec3 head=path(ball,end,dir,turn,age),last=head;
        Vec3 normal=frame.right.cross(frame.up);
        var out=frame.buffers.getBuffer(StarFantasyBossEffectRenderTypes.playerAuraShell());
        for (int j=1;j<=14 && age>(j-1)*.38;j++) {
            Vec3 p=path(ball,end,dir,turn,age-j*.38);
            double f=1-j/14.0;
            Vec3 width=p.subtract(last).cross(normal).normalize().scale(.145);
            vertex(frame,out,last,width,-f-.07,tint(0xffac00,f*.90));
            vertex(frame,out,last,width,f+.07,tint(0xffac00,f*.90));
            vertex(frame,out,p,width,f,tint(0xffac00,f*.90));
            vertex(frame,out,p,width,-f,tint(0xffac00,f*.90));
            int yellow=tint(0xfffa49,f);
            vertex(frame,out,last,width,-.35*(f+.07),yellow);
            vertex(frame,out,last,width,.35*(f+.07),yellow);
            vertex(frame,out,p,width,.35*f,yellow);
            vertex(frame,out,p,width,-.35*f,yellow);
            last=p;
        }
        frame.quad(STAR,head,frame.right.scale(.76),frame.up.scale(.76),0,0,1,1,0xffdf18,1);
    }

    private static void ring(GraderEffects.Frame f,Vec3 p,double r,double width,int color,double alpha) {
        for (int j=0;j<64;j++) {
            Vec3 a=radial(j*Math.PI/32),b=radial((j+1)*Math.PI/32);
            f.strip(p.add(a.scale(r)),p.add(b.scale(r)),a.scale(width*.5),b.scale(width*.5),color,alpha);
        }
    }
    private static void vertex(GraderEffects.Frame f,VertexConsumer out,Vec3 p,Vec3 dir,double r,int color) {
        out.vertex(f.matrix,(float)(p.x+dir.x*r),(float)(p.y+dir.y*r),(float)(p.z+dir.z*r)).color(color).endVertex();
    }
    private static void glass(GraderEffects.Frame f,VertexConsumer out,Vec3 p,Vec3 n,Vec3 camera,double r,double alpha) {
        double edge=1-Math.abs(camera.dot(n));
        double rim=edge*edge*edge;
        vertex(f,out,p,n,r,tint(rim>.32?0xffefae:0xffb736,alpha*(.064+.58*rim)));
    }
    private static void sphere(GraderEffects.Frame f,Vec3 p,double r,double alpha,int age,boolean ground) {
        if (r<.01) return;
        Vec3 camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(f.feet).subtract(p);
        int step=camera.lengthSqr()>26*26?2:1;
        camera=camera.normalize();
        var out=f.buffers.getBuffer(StarFantasyBossEffectRenderTypes.playerAuraShell());
        for (int j=ground?BANDS:0;j<2*BANDS;j+=step) {
            Vec3[] a=SPHERE[j],b=SPHERE[j+step];
            for (int i=0;i<SIDES;i+=step) {
                glass(f,out,p,a[i],camera,r,alpha);
                glass(f,out,p,a[i+step],camera,r,alpha);
                glass(f,out,p,b[i+step],camera,r,alpha);
                glass(f,out,p,b[i],camera,r,alpha);
            }
        }
        if (ground) out=f.buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        double core=r*(.247+.009*Math.sin(age*.79));
        for (int i=0;i<SIDES;i+=step) {
            Vec3 a=SPHERE[BANDS][i],b=SPHERE[BANDS][i+step];
            Vec3 start=f.right.scale(a.x).add(f.up.scale(a.z)),end=f.right.scale(b.x).add(f.up.scale(b.z));
            int white=tint(0xfffff1,alpha),gold=tint(0xffbd3e,alpha*.94);
            vertex(f,out,p,start,0,white);
            vertex(f,out,p,start,core,white);
            vertex(f,out,p,end,core,white);
            vertex(f,out,p,end,0,white);
            vertex(f,out,p,start,core,gold);
            vertex(f,out,p,start,r*.78,0x00ff8e0a);
            vertex(f,out,p,end,r*.78,0x00ff8e0a);
            vertex(f,out,p,end,core,gold);
        }
        float u=(age&3)*.25F,v=((age>>2)&3)*.25F;
        f.quad(ground?GROUND_ARC:ARC,p,f.right.scale(r),f.up.scale(r),u,v,u+.25F,v+.25F,0xffffff,alpha);
    }
}
