package com.starfantasy.bosses.client.ruingrader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.ruingrader.GraderMove;
import com.starfantasy.bosses.entity.ruingrader.GraderPose;
import com.starfantasy.bosses.entity.ruingrader.GraderWave;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import com.starfantasy.library.vfx.client.blade.SlashRibbonGeometry;
import com.starfantasy.library.vfx.client.blade.SlashRibbonMeshRenderer;
import com.starfantasy.library.vfx.client.blade.SwordEffectRenderTypes;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import static com.starfantasy.bosses.entity.ruingrader.GraderMove.*;

final class GraderEffects {
    private static final Vec3 UP=new Vec3(0,1,0), X=new Vec3(1,0,0), Z=new Vec3(0,0,1);
    private static final RenderType STAR=atlas("star"), BEAM=atlas("beam"), IMPACT=atlas("impact");
    private static final RenderType WAVE=StarFantasyBossEffectRenderTypes.additiveTexture(
            StarFantasyBossesMod.id("textures/entity/void_worm/dive_shockwave.png"));
    private static final int WHITE=0xfffadd, GOLD=0xffbf48, ICE=0x46cbff;
    private static RenderType atlas(String file) {
        return StarFantasyBossEffectRenderTypes.pixelFx(StarFantasyBossesMod.id("textures/entity/ruin_grader/"+file+".png"));
    }
    private final WeakHashMap<RuinGraderEntity,History> histories=new WeakHashMap<>();
    private final SlashRibbonMeshRenderer slash=new SlashRibbonMeshRenderer();

    private static final class History {
        final Sample[] samples=new Sample[14];
        GraderMove move;
        int last=-1;
        void record(GraderMove current,Sample sample) {
            if (move!=current || last>sample.tick) java.util.Arrays.fill(samples,null);
            move=current;
            last=sample.tick;
            samples[last%samples.length]=sample;
        }
        Sample get(int tick) {
            if (tick<0) return null;
            Sample s=samples[tick%samples.length];
            return s!=null && s.tick==tick ? s : null;
        }
    }
    private record Sample(int tick, Vec3 feet, float yaw, Vec3 contact, Vec3 normal) {}

    void render(RuinGraderEntity boss,PoseStack pose,MultiBufferSource buffers,float partial) {
        var move=boss.move();
        if (boss.energyVisuals().isEmpty() && (move==IDLE || move==STOMP || move==HIT || move==BROKEN)) {
            histories.remove(boss);
            return;
        }
        if (!StarFantasyTranslucentWorldRenderer.shouldDefer()) return;
        var history=histories.computeIfAbsent(boss,b->new History());
        StarFantasyTranslucentWorldRenderer.defer(pose,(restored,out) ->
                new Frame(boss,restored.last().pose(),out,partial,history).draw());
    }

    private static double clamp(double n) { return Mth.clamp(n,0,1); }
    private static double ease(double n) { n=clamp(n); return n*n*(3-2*n); }
    private static double random(int id) {
        int k=id*0x9e3779b9;
        k=(k^(k>>>16))*0x7feb352d;
        return ((k^(k>>>15))&65535)/65536.0;
    }
    private static Vec3 radial(double angle) { return new Vec3(Math.cos(angle),0,Math.sin(angle)); }

    final class Frame {
        final RuinGraderEntity boss;
        final GraderMove move;
        final Matrix4f matrix;
        final MultiBufferSource buffers;
        final History history;
        final Vec3 right, up, feet;
        final float partial,yaw;
        final int tick;
        final double t;

        Frame(RuinGraderEntity boss,Matrix4f matrix,MultiBufferSource buffers,float partial,History history) {
            this.boss=boss;
            this.matrix=matrix;
            this.buffers=buffers;
            this.history=history;
            this.partial=partial;
            move=boss.move();
            tick=boss.moveAge();
            t=tick+partial;
            yaw=boss.heading(partial);
            feet=boss.getPosition(partial);
            var camera=Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
            right=new Vec3(new Vector3f(1,0,0).rotate(camera));
            up=new Vec3(new Vector3f(0,1,0).rotate(camera));
        }
        void draw() {
            if (move==ENERGY || !boss.energyVisuals().isEmpty() || !boss.burstVisuals().isEmpty())
                EnergyEffects.render(this);
            switch (move) {
                case LASER,PUNISH,DESTROY_LASER -> laser(39,59,159);
                case DESTROY_MOVEATK -> {
                    sweep(59,1);
                    sweep(113,-1);
                }
                case ARM -> {
                    laser(120,140,142);
                    burst(boss.fxOffset(),140,true);
                }
                case SWIPE -> {
                    if (tick>=27 && tick<39) {
                        Vec3 p=GraderPose.palm(move,27,true).lerp(GraderPose.palm(move,27,false),.5);
                        burst(GraderPose.world(p,yaw),27,false);
                    }
                    laser(42,54,85);
                }
                case SPIN -> {
                    wind();
                    if (t>=45 && t<150) spinningSlashes();
                }
                case DASH, DESTROY_DASH, LEG -> {
                    history.record(move,new Sample(tick,boss.getPosition(0),boss.heading(0),null,null));
                    if (move.dash()) rush(move.dashStart(),boss.dashStop());
                    else rush(t<100?65:152,t<100?71:158);
                }
                default -> { }
            }
            wave();
        }

        void laser(int charge,int start,int stop) {
            if (tick<charge || tick>=stop+10) return;
            boolean cold=!move.tracking() || move==DESTROY_LASER;
            if (tick<start) {
                var eye=GraderPose.eye(move,t).tilt(boss.renderTilt(partial)).place(Vec3.ZERO,yaw);
                double strength=ease((t-charge)/(start-charge));
                if (move==ARM) strength=.24+.76*strength;
                for (int j=0;j<38;j++) {
                    double u=(t*.085+random(j*3))%1;
                    Vec3 dir=radial(31*j).add(0,2*random(83*j)-1,0).normalize();
                    pixel(eye.origin().add(dir.scale(.07+3.1*(1-u)*(1-u))),.15-.084*u,
                            j%2==0 ? WHITE : cold ? ICE : GOLD, clamp(strength*2)*clamp(u*3));
                }
                billboard(STAR,eye.origin(),.08+(move==ARM?1.45:.83)*strength,(int)(4.99*strength),6,cold,strength);
                return;
            }
            if (tick<stop) {
                var eye=GraderPose.eye(move,t).tilt(boss.renderTilt(partial)).place(Vec3.ZERO,yaw);
                Vec3 origin=eye.origin();
                Vec3 end=move==ARM ? boss.fxOffset() : move==SWIPE ? eye.floor(0) : boss.beamOffset();
                if (end.lengthSqr()<1e-8) return;
                Vec3 normal=move.tracking() ? boss.contactNormal() : UP;
                history.record(move,new Sample(tick,feet,yaw,feet.add(end),normal));
                int step=(int)((t-start)*2);
                int frame=move==ARM ? Math.min(5,(int)Math.ceil((stop-t)*6))
                        : Math.min(Math.min(step,4+step%2),(int)Math.ceil((stop-t)*2)-1);
                Vec3 axis=end.subtract(origin);
                Vec3 side=axis.cross(UP).normalize();
                if (side.lengthSqr()<.001) side=X;
                Vec3 rise=side.cross(axis).normalize();
                Vec3 mid=origin.lerp(end,.5);
                double half=move==ARM?.47:cold?.55:.67;
                float v=cold?.75F:.25F;
                for (int i=0;i<4;i++) {
                    double angle=i*Math.PI/4;
                    Vec3 width=side.scale(half*Math.cos(angle)).add(rise.scale(half*Math.sin(angle)));
                    quad(BEAM,mid,width,axis.scale(.5),(frame+.025F)/6,v,(frame+.975F)/6,v,0xffffff,.92);
                }
                billboard(STAR,origin,.97,frame,6,cold,1);
                if (normal.lengthSqr()>.5) {
                    Vec3 tangent=normal.y!=0 ? X : UP.cross(normal);
                    double size=1.26+.12*(frame%4);
                    sprite(STAR,end.add(normal.scale(.018)),tangent.scale(size),normal.cross(tangent).scale(size),
                            frame,6,cold,.85);
                    billboard(STAR,end.add(normal.scale(.05)),1.04,frame,6,cold,1);
                }
            }
            sparks(start,stop,cold);
        }

        void sparks(int start,int stop,boolean cold) {
            for (int k=Math.max(start,tick-9);k<Math.min(stop,tick+1);k++) {
                Sample s=history.get(k);
                if (s==null || s.normal.lengthSqr()<.5) continue;
                Vec3 normal=s.normal, u=normal.y!=0 ? X : UP.cross(normal), v=normal.cross(u);
                Vec3 origin=s.contact.subtract(feet);
                double age=t-k;
                for (int j=0;j<5;j++) {
                    int seed=k*71+j*517;
                    double a=random(seed)*2*Math.PI;
                    Vec3 d=u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
                    Vec3 velocity=d.scale(.08+.21*random(seed+1)).add(normal.scale(.18+.34*random(seed+2)));
                    Vec3 point=origin.add(velocity.scale(age)).add(0,.09-.035*age*age,0);
                    int color=cold?ICE:GOLD;
                    pixel(point,.06+.09*random(seed+3),age<3.5?WHITE:color,clamp((10-age)/4));
                    if (age>=5 || j>1) continue;
                    Vec3 line=d.scale(.97+.93*random(seed+4)).add(normal.scale(.32+random(seed+5)));
                    Vec3 bend=d.cross(normal);
                    for (int i=0;i<12;i++) {
                        double f=age/5+.08-i*.043;
                        if (f<=0 || f>1) continue;
                        double jitter=(random(seed+(int)(f*8)*17)-.5)*.34*Math.sin(f*Math.PI);
                        Vec3 p=origin.add(line.scale(f)).add(bend.scale(jitter));
                        pixel(p,.065,i<4 ? WHITE : color,(1-i/12.0)*clamp((5-age)/1.6));
                    }
                }
            }
        }

        void burst(Vec3 center,int start,boolean cold) {
            if (tick>=start && tick<start+12 && center.lengthSqr()>0)
                billboard(IMPACT,center,4.4,tick-start,12,cold,1);
        }
        void wave() {
            GraderWave wave=boss.wave();
            if (wave==null) return;
            double elapsed=t-wave.startTick();
            if (elapsed<0 || elapsed>=GraderWave.DURATION) return;
            double half=wave.radiusAt(elapsed)/.82;
            quad(WAVE,boss.fxOffset().add(0,.09,0),X.scale(half),Z.scale(half),0,0,1,1,0x3edaff,
                    clamp((GraderWave.DURATION-elapsed)/2));
        }

        void rush(int start,int stop) {
            if (t<start || t>stop+11) return;
            if (t<stop) {
                Vec3 direction=Vec3.directionFromRotation(0,yaw);
                for (int i=0;i<28;i++) {
                    double u=(t*.17+random(41*i))%1;
                    Vec3 offset=direction.cross(UP).scale((i%2==0?1:-1)*(1.65+random(i)*1.4))
                            .add(0,.4+random(i+12)*5.6,0).add(direction.scale(2-u*7));
                    Vec3 width=direction.cross(right.cross(up)).normalize().scale(.04+.04*random(i*21));
                    Vec3 length=direction.scale((move.dash()?1.5:2.8)*(.5+random(i*15)));
                    strip(offset.subtract(length),offset.add(length),width,width,WHITE,.73*Math.sin(u*Math.PI));
                }
            }
            for (int k=Math.max(start,tick-10);k<=Math.min(stop,tick);k++) {
                var s=history.get(k);
                if (s==null) continue;
                double age=t-k;
                for (int i=0;i<4;i++) {
                    int seed=k*97+i*41;
                    Vec3 p=new Vec3((i%2==0?1:-1)*(1.15+random(seed)*1.1+age*.096),
                            .12+.048*age*(11-age),.3+random(seed+7)*1.3);
                    pixel(s.feet.subtract(feet).add(GraderPose.world(p,s.yaw)),.15*(1-age/12)*(.45+random(seed+23)),
                            i%2==0?0x996440:0xb38459,.86);
                }
            }
        }

        void sweep(int start,int side) {
            if (t<start-3 || t>=start+8) return;
            float phase=(float)clamp((t-start+3)/11);
            Matrix4f arc=new Matrix4f(matrix).translate(0,2.75F,0);
            if (side<0) arc.rotateY(-2*yaw*Mth.DEG_TO_RAD).scale(-1,1,1);
            SlashRibbonGeometry.applyTransform(arc,yaw,0,phase,1.75F);
            slash.render(buffers.getBuffer(SwordEffectRenderTypes.slashRibbon(SlashRibbonMeshRenderer.TEXTURE)),
                    arc,GOLD,true,phase);
        }

        void wind() {
            if (t<8 || t>=157) return;
            double power=ease((t-8)/24)*(1-ease((t-145)/12));
            for (int j=0;j<4;j++) {
                double age=(t/13+j*.25)%1, r=(1.7+5*age)*(.65+.35*power);
                for (int i=0;i<29;i++) {
                    Vec3 p=radial(t*.23+j*1.57+i*.055).scale(r+.06*(i%6/3)).add(0,.11+.27*age+.12*Math.sin(i*.11),0);
                    pixel(p,.06+.11*Math.sin(i*Math.PI/29),i%7==0?GOLD:WHITE,clamp(power*(1-age)*1.36));
                }
            }
            for (int i=0;i<38;i++) {
                double life=(t*.083+random(i*71))%1;
                double r=(1.35+life*(2.4+random(i+12)*4.4))*power;
                Vec3 p=radial(Math.PI*2*random(71*i+9)+t*.12).scale(r).add(0,.07+Math.sin(life*Math.PI)*(.3+random(19*i)*.71),0);
                pixel(p,(.08+.1*random(i*81))*power*Math.sin(Math.PI*life),i%4==0?0xb38459:WHITE,.82);
            }
        }

        void spinningSlashes() {
            boolean near=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(feet)<32*32;
            for (int born=Math.max(45,tick-4); born<=Math.min(tick,145); born++) {
                int slot=(born-45)%5;
                float age=(float)(t-born)/5;
                Matrix4f arc=new Matrix4f(matrix).translate(0,3.15F,0);
                SlashRibbonGeometry.applyTransform(arc,yaw+slot*72F,0,.5F,1.5F);
                slash.render(buffers.getBuffer(SwordEffectRenderTypes.slashRibbon(SlashRibbonMeshRenderer.TEXTURE)),
                        arc,GOLD,near,age);
            }
        }

        void pixel(Vec3 p,double radius,int color,double alpha) {
            if (alpha<=0 || radius<.01) return;
            var w=right.scale(radius);
            var h=up.scale(radius);
            strip(p.subtract(h),p.add(h),w,w,color,alpha);
        }
        void strip(Vec3 a,Vec3 b,Vec3 wa,Vec3 wb,int color,double alpha) {
            var v=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
            int rgba=color | ((int)(255*alpha)<<24);
            v.vertex(matrix,(float)(a.x-wa.x),(float)(a.y-wa.y),(float)(a.z-wa.z)).color(rgba).endVertex();
            v.vertex(matrix,(float)(a.x+wa.x),(float)(a.y+wa.y),(float)(a.z+wa.z)).color(rgba).endVertex();
            v.vertex(matrix,(float)(b.x+wb.x),(float)(b.y+wb.y),(float)(b.z+wb.z)).color(rgba).endVertex();
            v.vertex(matrix,(float)(b.x-wb.x),(float)(b.y-wb.y),(float)(b.z-wb.z)).color(rgba).endVertex();
        }
        void billboard(RenderType type, Vec3 p,double r,int frame,int count,boolean cold,double alpha) {
            sprite(type,p,right.scale(r),up.scale(r),frame,count,cold,alpha);
        }
        void sprite(RenderType type,Vec3 p,Vec3 x,Vec3 y,int frame,int count,boolean cold,double alpha) {
            quad(type,p,x,y,frame/(float)count,cold?.5F:0,(frame+1F)/count,cold?1:.5F,0xffffff,alpha);
        }
        void quad(RenderType type,Vec3 p,Vec3 x,Vec3 y,float u0,float v0,float u1,float v1,int color,double alpha) {
            var v=buffers.getBuffer(type);
            int rgba=color | ((int)(255*alpha)<<24);
            vertex(v,p.subtract(x).add(y),u0,v0,rgba);
            vertex(v,p.add(x).add(y),u1,v0,rgba);
            vertex(v,p.add(x).subtract(y),u1,v1,rgba);
            vertex(v,p.subtract(x).subtract(y),u0,v1,rgba);
        }
        void vertex(VertexConsumer buffer,Vec3 p,float u,float v,int rgba) {
            buffer.vertex(matrix,(float)p.x,(float)p.y,(float)p.z).color(rgba)
                    .uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
        }
    }
}
