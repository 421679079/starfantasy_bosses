package com.starfantasy.bosses.client.fleurdelys;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import com.starfantasy.bosses.entity.fleurdelys.FleurdelysBladeEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FleurdelysBladeRenderer extends EntityRenderer<FleurdelysBladeEntity> {
    static final double ARM=1.32, HIDDEN=2.8/Math.cos(-.1), PIVOT=0;
    private static final float CHARGE_SCALE=.5f;
    private static final float SWAY_STRENGTH=1f;
    static final double STRIKE=0, SLASH_START=3.34, HIT=3.64, BURST=FleurdelysBladeEntity.BURST_SECONDS, TRAVEL=.42;
    private static final String GLOW="orbital_soft_glow", WAVE="dive_shockwave";
    private final double[] strip = new double[606];
    private final List<Bolt> bolts = new ArrayList<>();
    private int lightningFrame=-1;
    private record Bolt(Vec3 a,Vec3 b,double width,float alpha) {}


    public FleurdelysBladeRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius=0; }
    @Override public ResourceLocation getTextureLocation(FleurdelysBladeEntity effect) { return FleurdelysBladeMaterials.texture(GLOW); }
    @Override public void render(FleurdelysBladeEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource ignored,int light) {
        if (StarFantasyShaderCompat.isRenderingShaderShadowPass() || FleurdelysBladeMaterials.effect==null) return;
        double time=entity.seconds(partial);
        if(time<0||time>=FleurdelysBladeEntity.LIFETIME/20.0)return;
        float facing=entity.facing();
        StarFantasyTranslucentWorldRenderer.defer(pose,(p,b)->draw(p,b,time,facing,entity));
    }
    private void draw(PoseStack p,MultiBufferSource.BufferSource b,double t,float yaw,FleurdelysBladeEntity entity) {
        if(entity.usesSurfaceLine(t)) surfaceLine(p,b,t,entity);
        p.pushPose();p.mulPose(Axis.YP.rotationDegrees(-yaw));
        halo(p,b,t);
        blade(p,b,t);
        sweep(p,b,t);
        double a=angle(t),rootAlpha=smooth(0,.4,t)*(1-smooth(3.6,4.2,t));
        billboard(p,b,0,Math.cos(a)*root(t),Math.sin(a)*root(t),
            4+smooth(.6,1,t)*3+smooth(2.8,3.32,t)*2,4+smooth(.6,1,t)*3+smooth(2.8,3.32,t)*2,
            yaw,GLOW,.38f,.79f,1f,(float)(rootAlpha*.3),0);
        billboard(p,b,0,Math.cos(a)*root(t),Math.sin(a)*root(t),27,15,yaw,"star",.5f,.85f,1f,(float)(rootAlpha*.22),1);
        lightning(p,b,t);
        impact(p,b,t,yaw,entity.surfaceMode());
        p.popPose();b.endBatch();
    }
    static double clamp(double n) { return Math.max(0,Math.min(1,n)); }
    static double smooth(double a,double z,double t) { double v=clamp((t-a)/(z-a));return v*v*(3-2*v); }
    static double mix(double a,double z,double t) { return a+(z-a)*t; }
    static double root(double t) { return HIDDEN*(1-smooth(2.83,3.34,t)); }
    static double angle(double t) { return mix(-.1,Math.PI/2,Math.pow(clamp((t-SLASH_START)/(HIT-SLASH_START)),1.65)); }
    private VertexConsumer begin(MultiBufferSource.BufferSource b,String shader,String texture,double t,int mode,double front) {
        b.endBatch();var s=FleurdelysBladeMaterials.shader(shader);
        s.safeGetUniform("uTime").set((float)t);s.safeGetUniform("uMode").set((float)mode);s.safeGetUniform("uFront").set((float)front);
        return b.getBuffer(FleurdelysBladeMaterials.type(shader,texture));
    }
    private static void v(VertexConsumer out,Matrix4f m,double x,double y,double z,float u,float w,float r,float g,float bl,float a) {
        out.vertex(m,(float)x,(float)y,(float)z).uv(u,w).color(r,g,bl,Math.max(0,Math.min(1,a))).endVertex();
    }
    private void put(int i,double x,double y,double z,double xx,double yy,double zz) {
        int j=i*6;strip[j]=x;strip[j+1]=y;strip[j+2]=z;strip[j+3]=xx;strip[j+4]=yy;strip[j+5]=zz;
    }
    private void strip(VertexConsumer out,Matrix4f m,int n,float r,float g,float blue,float alpha) {
        for(int i=0;i<n;i++) {
            int j=i*6,k=j+6;float u=(float)i/n,w=(float)(i+1)/n;
            v(out,m,strip[j],strip[j+1],strip[j+2],0,u,r,g,blue,alpha);
            v(out,m,strip[j+3],strip[j+4],strip[j+5],1,u,r,g,blue,alpha);
            v(out,m,strip[k+3],strip[k+4],strip[k+5],1,w,r,g,blue,alpha);
            v(out,m,strip[k],strip[k+1],strip[k+2],0,w,r,g,blue,alpha);
        }
    }
    private static void flat(VertexConsumer o,Matrix4f m,double half,double y,double start,double end,float r,float g,float bl,float a) {
        v(o,m,-half,y,start,0,0,r,g,bl,a);v(o,m,half,y,start,1,0,r,g,bl,a);
        v(o,m,half,y,end,1,1,r,g,bl,a);v(o,m,-half,y,end,0,1,r,g,bl,a);
    }
    private static void quad(VertexConsumer o,Matrix4f m,double width,double height,float r,float g,float bl,float a) {
        v(o,m,-width/2,-height/2,0,0,1,r,g,bl,a);v(o,m,width/2,-height/2,0,1,1,r,g,bl,a);
        v(o,m,width/2,height/2,0,1,0,r,g,bl,a);v(o,m,-width/2,height/2,0,0,0,r,g,bl,a);
    }
    private void billboard(PoseStack p,MultiBufferSource.BufferSource b,double x,double y,double z,double w,double h,float yaw,String texture,float r,float g,float bl,float alpha,int mode) {
        if(alpha<.001)return;
        VertexConsumer out=begin(b,"effect",texture,0,mode,0);
        p.pushPose();p.translate(x,y,z);p.mulPose(Axis.YP.rotationDegrees(yaw));p.mulPose(entityRenderDispatcher.cameraOrientation());
        quad(out,p.last().pose(),w,h,r,g,bl,alpha);p.popPose();b.endBatch();
    }
    private void halo(PoseStack p,MultiBufferSource.BufferSource b,double t) {
        double time=t*2,alpha=smooth(.02,.5,time)*(1-smooth(1.2,1.8,time))*.86;
        if(alpha<.001)return;
        var o=begin(b,"effect",WAVE,t,0,0);double r=1+smooth(0,1.6,time)*19;
        flat(o,p.last().pose(),r/.82,2.8,-r/.82,r/.82,.5f,.85f,1,(float)alpha);b.endBatch();
    }
    private void blade(PoseStack p,MultiBufferSource.BufferSource b,double t) {
        double grow=smooth(.58,1.38,t),compress=smooth(2.83,3.34,t),gone=1-smooth(HIT,HIT+.07,t);
        if(grow*gone<.001)return;
        p.pushPose();p.translate(0,0,PIVOT);p.mulPose(Axis.XP.rotation((float)angle(t)));p.translate(0,HIDDEN,0);
        var m=p.last().pose();
        p.pushPose();p.scale(CHARGE_SCALE,CHARGE_SCALE,CHARGE_SCALE);
        FleurdelysBladePetals.draw(p.last().pose(),b,t,SWAY_STRENGTH);p.popPose();
        VertexConsumer out;
        double extension=HIDDEN*compress;
        p.translate(0,-extension,0);
        double length=mix(70*CHARGE_SCALE,100,compress)*(.15+.85*grow)+extension,red=1-smooth(3.06,3.34,t);
        out=begin(b,"solid",GLOW,t,0,red);
        for(int i=0;i<=64;i++) {double s=i/64.,w=mix(2.1*CHARGE_SCALE,.16,compress)*Math.pow(Math.max(0,Math.sin(Math.PI*s)),.45)*grow;put(i,-w,s*length,0,w,s*length,0);}
        strip(out,m,64,1,1,1,(float)(grow*gone*.82));
        p.pushPose();p.mulPose(Axis.YP.rotationDegrees(90));
        strip(out,p.last().pose(),64,1,1,1,(float)(grow*gone*.82));
        p.popPose();b.endBatch();
        p.popPose();
    }
    private void sweep(PoseStack p,MultiBufferSource.BufferSource b,double t) {
        double start=Math.max(3.34,t-.18),end=Math.min(t,HIT);
        if(end<=start+.00001)return;
        float alpha=(float)(smooth(3.34,3.36,t)*(1-clamp((t-HIT)/.18)));
        var o=begin(b,"sweep","light_blade_connected_flow_v1",t,0,0);
        for(int j=0;j<=36;j++) {double a=angle(mix(start,end,j/36.)),c=Math.cos(a),s=Math.sin(a);put(j,0,0,0,0,c*(HIDDEN+105),s*(HIDDEN+105));}
        strip(o,p.last().pose(),36,1,1,1,alpha);b.endBatch();
    }
    private void lightning(PoseStack p,MultiBufferSource.BufferSource b,double t) {
        if(t>=3.34)return;
        int frame=(int)Math.floor(t*20);
        if(frame!=lightningFrame){rebuildLightning(frame);lightningFrame=frame;}
        float alpha=(float)(.5*(1-smooth(2.83,3.34,t)));
        double scale=mix(.12,1,smooth(0,.12,t));
        p.pushPose();p.translate(0,0,PIVOT);p.mulPose(Axis.XP.rotation((float)angle(t)));p.translate(0,HIDDEN,0);p.scale((float)scale,(float)scale,(float)scale);
        var o=begin(b,"effect",GLOW,t,5,0);
        for(Bolt bolt:bolts) {
            bolt(o,p.last().pose(),bolt.a,bolt.b,bolt.width*2.4,.2f,.55f,.9f,bolt.alpha*alpha*.18f);
            bolt(o,p.last().pose(),bolt.a,bolt.b,bolt.width*.82,.65f,.86f,1,bolt.alpha*alpha);
        }
        b.endBatch();p.popPose();
    }
    private void rebuildLightning(int frame) {
        bolts.clear();
        for(int i=0;i<8;i++) {
            Random r=new Random((long)(frame+1)*0x94d049bbL^(long)(i+1)*0xd6e8feb8L^0x72411);
            float alpha=(float)mix(.62,1,r.nextDouble());double a=r.nextDouble()*Math.PI*2,d=14*mix(.015,.075,r.nextDouble());
            Vec3 start=new Vec3(Math.cos(a)*d,mix(.38,1.02,r.nextDouble())-.72,Math.sin(a)*d);
            a=r.nextDouble()*Math.PI*2+i*.47;d=14*mix(.22,.68,r.nextDouble());
            double y=i%4==0?mix(1.35,2.1,r.nextDouble()):mix(.18,1.18,r.nextDouble());
            Vec3 end=new Vec3(Math.cos(a)*d,y-.72,Math.sin(a)*d),diff=end.subtract(start),offset=Vec3.ZERO,previous=start;
            int n=Math.max(5,Math.min(14,(int)Math.ceil(diff.length()*2.35)));double width=.07*mix(.85,1.35,r.nextDouble());
            for(int j=1;j<=n;j++) {
                double u=(double)j/n;
                Vec3 cross=diff.cross(new Vec3(r.nextDouble()-.5,r.nextDouble()-.5,r.nextDouble()-.5)).normalize();
                offset=offset.scale(.48).add(cross.scale(Math.sin(Math.PI*u)*diff.length()*.12*mix(.35,1,r.nextDouble())));
                Vec3 point=j==n?end:start.add(diff.scale(u)).add(offset);
                bolts.add(new Bolt(previous,point,width*(.42+(1-u)*.58),alpha));previous=point;
            }
        }
    }
    private static void bolt(VertexConsumer o,Matrix4f m,Vec3 a,Vec3 b,double width,float r,float g,float bl,float alpha) {
        Vec3 diff=b.subtract(a);if(diff.lengthSqr()<1e-8)return;
        Vec3 right=diff.cross(new Vec3(.45,.82,.31));if(right.lengthSqr()<1e-8)right=diff.cross(new Vec3(0,1,0));
        right=right.normalize().scale(width);Vec3 back=diff.cross(right).normalize().scale(width);
        for(int i=0;i<2;i++) {Vec3 offset=i==0?right:back;float al=alpha*(i==0?1:.72f);
            Vec3 v0=a.add(offset),v1=a.subtract(offset),v2=b.subtract(offset),v3=b.add(offset);
            v(o,m,v0.x,v0.y,v0.z,0,0,r,g,bl,al);v(o,m,v1.x,v1.y,v1.z,1,0,r,g,bl,al);
            v(o,m,v2.x,v2.y,v2.z,1,1,r,g,bl,al);v(o,m,v3.x,v3.y,v3.z,0,1,r,g,bl,al);
        }
    }
    private void ringTrain(PoseStack p,MultiBufferSource.BufferSource b,double elapsed,String texture,double size) {
        if(elapsed<0||elapsed>TRAVEL+.425)return;
        var out=begin(b,"effect",texture,elapsed,0,0);
        for(int distance=5;distance<=100;distance+=5) {
            double u=distance/100.,delay=(.5-Math.sin(Math.asin(1-2*u)/3))*TRAVEL;
            double age=(elapsed-delay)*2;if(age<0||age>=.85)continue;
            double radius=mix(.6,11,smooth(0,.6,age))*size;
            float alpha=(float)(smooth(0,.035,age)*(1-smooth(.12,.85,age))*.35);
            p.pushPose();p.translate(0,ARM,distance);
            quad(out,p.last().pose(),radius/.41,radius/.41*.8,.54f,.89f,1,alpha);p.popPose();
        }
        b.endBatch();
    }
    public static double warningAlpha(double time) {
        double end=FleurdelysBladeEntity.LIFETIME/20.0;
        return smooth(SLASH_START,HIT,time)*(1-smooth(end-.3,end,time));
    }
    private void surfaceLine(PoseStack p,MultiBufferSource.BufferSource b,double time,FleurdelysBladeEntity entity) {
        float alpha=(float)warningAlpha(time);
        if(time<SLASH_START||alpha<.001||entity.surfacePath().isEmpty())return;
        var out=begin(b,"effect",GLOW,time,2,0);var m=p.last().pose();
        for(var segment:entity.surfacePath()) {
            Vec3 from=segment.from(),to=segment.to(),normal=segment.normal();
            Vec3 right=to.subtract(from).normalize().cross(normal).normalize().scale(.8);
            Vec3 offset=normal.scale(.035);
            Vec3 a=from.add(offset).subtract(right),c=to.add(offset).add(right);
            Vec3 d=to.add(offset).subtract(right),bb=from.add(offset).add(right);
            float u=(float)(Math.sqrt(from.x*from.x+from.z*from.z)/100);
            float w=(float)(Math.sqrt(to.x*to.x+to.z*to.z)/100);
            v(out,m,a.x,a.y,a.z,0,u,1,1,1,alpha);v(out,m,bb.x,bb.y,bb.z,1,u,1,1,1,alpha);
            v(out,m,c.x,c.y,c.z,1,w,1,1,1,alpha);v(out,m,d.x,d.y,d.z,0,w,1,1,1,alpha);
        }
        b.endBatch();
    }
    private void impact(PoseStack p,MultiBufferSource.BufferSource b,double time,float yaw,boolean surfaceMode) {
        double warning=warningAlpha(time);
        p.pushPose();p.translate(0,0,STRIKE);
        if(!surfaceMode&&time>=BURST&&warning>.001) {
            var o=begin(b,"effect",GLOW,time,2,0);
            flat(o,p.last().pose(),.8,.035,0,100,1,1,1,(float)warning);b.endBatch();
        }
        if(time>=FleurdelysBladeEntity.BURST_END_TICKS/20.0){p.popPose();return;}
        ringTrain(p,b,time-SLASH_START,WAVE,1);
        if(time<BURST){p.popPose();return;}
        ringTrain(p,b,time-BURST,"thunder_shockwave_ring",1.5);
        double t=time-1,front=smooth(HIT,HIT+TRAVEL,t)*100,fade=1-smooth(5,7.2,t),impact=smooth(HIT,HIT+.06,t)*(1-smooth(3.85,4.45,t));
        FleurdelysBladeDistortion.submit(p.last().pose(),t,front);
        billboard(p,b,0,ARM,front,7+impact*24,7+impact*24,yaw,GLOW,.46f,.92f,1,(float)((impact*.85+.2*fade)*(1-smooth(4.5,5.7,t))),0);
        var out=begin(b,"effect",WAVE,t,0,0);double age=(t-HIT)*2;
        if(age>0&&age<1.71) {double u=smooth(0,1.71,age),r=1+u*26;flat(out,p.last().pose(),r/.82,.1,-r/.82,r/.82,.48f,.87f,1,(float)((1-u)*.7));}
        b.endBatch();
        if(!surfaceMode&&fade>.001) {
            out=begin(b,"effect","void_worm_sweep_cracks",t,4,front);
            flat(out,p.last().pose(),5,.055,0,100,.62f,.84f,1,(float)(fade*.85*(t<4.5?1:.55+.45*Math.exp(-(t-4.5)*2))));b.endBatch();
        }
        p.popPose();
    }
}
