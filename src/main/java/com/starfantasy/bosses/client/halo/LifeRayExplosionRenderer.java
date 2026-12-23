package com.starfantasy.bosses.client.halo;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.halo.LifeRay;
import java.util.Random;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class LifeRayExplosionRenderer {
    private static final ResourceLocation NOISE=StarFantasyBossesMod.id("textures/effect/life_ray/energy_noise.png");
    private static final MultiBufferSource.BufferSource BUFFER=MultiBufferSource.immediate(new BufferBuilder(262144));
    private static final Puff[] PUFFS=new Puff[28];
    private static final double TAU=Math.PI*2;
    private static ShaderInstance shader;
    private static int vertices;
    private record Puff(double angle,double weight,double size,double height,double delay){}
    static {
        Random random=new Random(0x11FE_B17AL);
        for(int i=0;i<PUFFS.length;i++)PUFFS[i]=new Puff(i*2.39996,random.nextDouble(),random.nextDouble(),random.nextDouble(),random.nextDouble());
    }

    public static boolean ready(){return shader!=null;}
    public static int lastVertices(){return vertices;}
    public static double radius(double age){return LifeRay.EFFECT_RADIUS*out(age/.55);}
    public static boolean render(PoseStack pose,double age,Vec3 normal,Vec3 camera,Vector3f right,Vector3f up,int stride){
        vertices=0;if(shader==null||age<0||age>=4.1)return false;
        int detail=Mth.clamp(stride,1,3),segments=detail==1?64:detail==2?48:32;
        Vec3 axis=normal==null?new Vec3(0,1,0):normal;
        var rotation=new Quaternionf().rotateTo(0,1,0,(float)axis.x,(float)axis.y,(float)axis.z);
        var matrix=pose.last().pose();var oriented=new Matrix4f(matrix).rotate(rotation);
        var clipNormal=matrix.transformDirection(new Vector3f((float)axis.x,(float)axis.y,(float)axis.z)).normalize();
        var center=matrix.transformPosition(new Vector3f());
        shader.safeGetUniform("EffectAge").set((float)age);
        shader.safeGetUniform("EffectRadius").set((float)LifeRay.EFFECT_RADIUS);
        shader.safeGetUniform("ClipPlane").set(clipNormal.x,clipNormal.y,clipNormal.z,-clipNormal.dot(center));
        shader.safeGetUniform("Grounded").set(normal==null?0F:1F);
        var out=BUFFER.getBuffer(Types.NOVA);
        if(age<.72){
            var view=new Vector3f((float)camera.x,(float)camera.y,(float)camera.z).rotate(new Quaternionf(rotation).conjugate());
            sphere(out,oriented,view,age,segments,normal!=null);
        }
        if(normal!=null&&age<1.9){
            crown(out,oriented,age,segments);
            double extent=LifeRay.EFFECT_RADIUS+3;
            quad(out,oriented,-extent,.025,-extent,extent,.025,-extent,extent,.025,extent,-extent,.025,extent,3,0,0x59CFFF,1);
        }
        for(int i=0;i<3;i++){
            double u=age-i*.13,p=u/(.85+i*.15);if(u<0||p>=1)continue;
            var ring=new Matrix4f(oriented);
            if(normal==null){if(i==1)ring.rotateX((float)Math.PI/2);if(i==2)ring.rotateZ((float)Math.PI/3);}
            ring(out,ring,(LifeRay.EFFECT_RADIUS-i*3)*out(p),.12+i*.06,.12+.14*(1-p),segments,
                    i==0?0xC4FCFF:0x53BFFF,(float)((1-p)*(.8-i*.17)));
        }
        for(int i=0;i<PUFFS.length;i+=detail){
            var puff=PUFFS[i];double x,y,z,size,alpha;
            if(i<10){
                double spread=out(Math.max(0,age-i*.012)/.6),r=(7+puff.weight*10)*spread;
                x=Math.cos(puff.angle)*r;z=Math.sin(puff.angle)*r;
                y=normal==null?(puff.height*1.5-.75)*r:(2+puff.height*6)*spread;
                size=(7+puff.size*5)*out(Math.max(0,age-i*.012)/.3)*(1+age*.07);
                alpha=(1-smooth(.4,1.6+puff.delay*.7,age))*.55;
            }else{
                double u=age-.12-puff.delay*.8,k=u/2.9;if(u<=0||k>=1)continue;
                double r=4+(8+puff.weight*19)*out(k*2.5),angle=puff.angle+u*.06;
                x=Math.cos(angle)*r;z=Math.sin(angle)*r;
                y=normal==null?Math.sin(i*4.4)*r*.7:1+puff.height*3+k*3;
                size=(8+puff.size*11)*(1+k*.8);
                alpha=smooth(0,.35,u)*(1-smooth(.25,1,k))*.095;
            }
            if(alpha<.001||size<=0)continue;
            var p=new Vector3f((float)x,(float)y,(float)z).rotate(rotation);
            sprite(out,matrix,right,up,p.x,p.y,p.z,size,puff.angle,1,i,0xB2F3FF,(float)alpha);
        }
        if(age<2.15){
            double size=1+16*out(age/.42);
            sprite(out,matrix,right,up,axis.x*3,axis.y*3,axis.z*3,size,0,1,29,0xC4FAFF,(float)((1-smooth(.3,2.15,age))*.8));
        }
        BUFFER.endBatch(Types.NOVA);
        return vertices>0;
    }

    private static void sphere(VertexConsumer out,Matrix4f matrix,Vector3f camera,double age,int segments,boolean half){
        int rows=segments/4;double r=radius(age),fade=1-smooth(.16,.72,age),limit=half?Math.PI/2:Math.PI;
        for(int j=0;j<rows;j++){
            double a=j*limit/rows,b=(j+1)*limit/rows;
            for(int i=0;i<segments;i++){
                double u=i/(double)segments,v=(i+1)/(double)segments;
                shellPoint(out,matrix,camera,a,u,r,fade);shellPoint(out,matrix,camera,a,v,r,fade);
                shellPoint(out,matrix,camera,b,v,r,fade);shellPoint(out,matrix,camera,b,u,r,fade);
            }
        }
    }
    private static void shellPoint(VertexConsumer out,Matrix4f matrix,Vector3f view,double angle,double u,double radius,double fade){
        double x=Math.sin(angle)*Math.cos(u*TAU),y=Math.cos(angle),z=Math.sin(angle)*Math.sin(u*TAU);
        double vx=view.x-x*radius,vy=view.y-y*radius,vz=view.z-z*radius;
        double dot=Math.abs((x*vx+y*vy+z*vz)/Math.max(.001,Math.sqrt(vx*vx+vy*vy+vz*vz)));
        float alpha=(float)((.075+.42*Math.pow(1-dot,2.7))*fade);
        point(out,matrix,x*radius,y*radius,z*radius,(float)u,(float)(angle/Math.PI),0xA6EDFF,alpha);
    }
    private static void crown(VertexConsumer out,Matrix4f matrix,double age,int segments){
        double radius=LifeRay.EFFECT_RADIUS*out(age/.95),height=(2+6*out(age/.16))*Math.exp(-Math.max(0,age-.25)*1.8);
        float alpha=(float)((1-smooth(.6,1.9,age))*.8);
        for(int i=0;i<segments;i++){
            double a=i/(double)segments,b=(i+1)/(double)segments;
            crownPoint(out,matrix,a,0,radius,height,age,alpha);crownPoint(out,matrix,b,0,radius,height,age,alpha);
            crownPoint(out,matrix,b,1,radius,height,age,alpha);crownPoint(out,matrix,a,1,radius,height,age,alpha);
        }
    }
    private static void crownPoint(VertexConsumer out,Matrix4f matrix,double u,double v,double radius,double height,double age,float alpha){
        double a=u*TAU,k=.76+.18*Math.sin(a*11-age*4)+.12*Math.sin(a*19+age*5),r=Math.max(0,radius-v*1.5);
        point(out,matrix,Math.cos(a)*r,.06+v*height*k,Math.sin(a)*r,8+(float)u,(float)v,0x96EFFF,alpha);
    }
    private static void ring(VertexConsumer out,Matrix4f matrix,double radius,double y,double width,int segments,int color,float alpha){
        for(int i=0;i<segments;i++){
            double a=i*TAU/segments,b=(i+1)*TAU/segments;
            point(out,matrix,Math.cos(a)*(radius-width),y,Math.sin(a)*(radius-width),16,0,color,alpha);
            point(out,matrix,Math.cos(b)*(radius-width),y,Math.sin(b)*(radius-width),17,0,color,alpha);
            point(out,matrix,Math.cos(b)*(radius+width),y,Math.sin(b)*(radius+width),17,1,color,alpha);
            point(out,matrix,Math.cos(a)*(radius+width),y,Math.sin(a)*(radius+width),16,1,color,alpha);
        }
    }
    private static void sprite(VertexConsumer out,Matrix4f m,Vector3f right,Vector3f up,double x,double y,double z,double size,double angle,int mode,int seed,int color,float alpha){
        double c=Math.cos(angle)*size,s=Math.sin(angle)*size;
        double rx=right.x*c+up.x*s,ry=right.y*c+up.y*s,rz=right.z*c+up.z*s;
        double ux=up.x*c-right.x*s,uy=up.y*c-right.y*s,uz=up.z*c-right.z*s;
        float u=mode*4,v=seed*4;
        point(out,m,x-rx-ux,y-ry-uy,z-rz-uz,u,v+1,color,alpha);
        point(out,m,x+rx-ux,y+ry-uy,z+rz-uz,u+1,v+1,color,alpha);
        point(out,m,x+rx+ux,y+ry+uy,z+rz+uz,u+1,v,color,alpha);
        point(out,m,x-rx+ux,y-ry+uy,z-rz+uz,u,v,color,alpha);
    }
    private static void quad(VertexConsumer out,Matrix4f m,double ax,double ay,double az,double bx,double by,double bz,
                             double cx,double cy,double cz,double dx,double dy,double dz,int mode,int seed,int color,float alpha){
        float u=mode*4,v=seed*4;
        point(out,m,ax,ay,az,u,v,color,alpha);point(out,m,bx,by,bz,u+1,v,color,alpha);
        point(out,m,cx,cy,cz,u+1,v+1,color,alpha);point(out,m,dx,dy,dz,u,v+1,color,alpha);
    }
    private static void point(VertexConsumer out,Matrix4f matrix,double x,double y,double z,float u,float v,int color,float alpha){
        out.vertex(matrix,(float)x,(float)y,(float)z).uv(u,v).color((color>>16&255)/255F,(color>>8&255)/255F,(color&255)/255F,alpha).endVertex();vertices++;
    }
    private static double out(double x){return 1-Math.pow(1-Mth.clamp(x,0,1),3);}
    private static double smooth(double a,double b,double x){x=Mth.clamp((x-a)/(b-a),0,1);return x*x*(3-2*x);}

    @Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Shaders {
        @SubscribeEvent public static void register(RegisterShadersEvent event)throws java.io.IOException{
            event.registerShader(new ShaderInstance(event.getResourceProvider(),StarFantasyBossesMod.id("life_ray_nova"),
                    DefaultVertexFormat.POSITION_TEX_COLOR),loaded->shader=loaded);
        }
    }
    private static final class Types extends RenderType {
        static final RenderType NOVA=create("life_ray_nova",DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,262144,false,false,
                CompositeState.builder().setShaderState(new ShaderStateShard(()->shader)).setTextureState(new TextureStateShard(NOISE,true,false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
        private Types(String n,VertexFormat f,VertexFormat.Mode mode,int size,boolean c,boolean s,Runnable a,Runnable b){super(n,f,mode,size,c,s,a,b);}
    }
    private LifeRayExplosionRenderer(){}
}
