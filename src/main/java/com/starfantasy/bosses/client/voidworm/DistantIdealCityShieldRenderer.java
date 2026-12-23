package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.voidworm.DistantIdealCityShieldEntity;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class DistantIdealCityShieldRenderer extends EntityRenderer<DistantIdealCityShieldEntity> {
    private static final ResourceLocation TEXTURE=StarFantasyBossesMod.id("textures/effect/ideal_city_shield.png");
    private static final ResourceLocation GLOW=StarFantasyBossesMod.id("textures/effect/orbital_soft_glow.png");
    private static final ResourceLocation BOUNDARY=StarFantasyBossesMod.id("textures/effect/void_worm_force_field_ring.png");
    private static final float BOUNDARY_HALF_SIZE=(float)(DistantIdealCityShieldEntity.RADIUS/.87890625D);
    private static final int BOUNDARY_RINGS=10;
    private static final float BOUNDARY_HEIGHT=4,BOUNDARY_CYCLE_TICKS=120;
    private static final float WALL_OPACITY=.30F,SHIELD_OPACITY=.70F,GLOW_STRENGTH=.50F;
    private static final float WALL_START=8,WALL_COMPLETE=34,SHIELD_COMPLETE=50;
    private static final float PLAYER_Z=-2.4F,SHIELD_Z=-1.2F,CIRCLE_Z=-4;
    private static final int SEGMENTS=144,MOTES=300;
    private static final float[] COS=new float[SEGMENTS+1],SIN=new float[SEGMENTS+1],SEEDS=new float[MOTES*4];
    private static final float FULL_REVEAL;
    static {
        for(int i=0;i<=SEGMENTS;i++) {float a=i*Mth.TWO_PI/SEGMENTS;COS[i]=Mth.cos(a);SIN[i]=Mth.sin(a);}
        var random=new java.util.Random(52973);
        for(int i=0;i<MOTES;i++) {
            SEEDS[i*4]=(random.nextFloat()-.5F)*29;SEEDS[i*4+1]=random.nextFloat()*11;
            SEEDS[i*4+2]=random.nextFloat()*21-15;SEEDS[i*4+3]=random.nextFloat();
        }
        float full=0;
        for(var block:IdealCityModel.BLOCKS)full=Math.max(full,block.delay()+(1-block.delay())*(block.y()+block.h()+.22F)/13.5F);
        FULL_REVEAL=full;
    }

    public DistantIdealCityShieldRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(DistantIdealCityShieldEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light) {
        if(StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        float age=entity.age(partial);int duration=entity.durationTicks();
        if(age<=0||age>=entity.totalLifetimeTicks())return;
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        var offset=camera.getPosition().subtract(entity.position());float radians=entity.castYaw()*Mth.DEG_TO_RAD;
        var localCamera=new Vector3f((float)offset.x,(float)offset.y,(float)offset.z).rotateY(radians).add(0,0,PLAYER_Z);
        var billboard=new Quaternionf().rotationY(radians).mul(camera.rotation());
        var right=new Vector3f(1,0,0).rotate(billboard);var up=new Vector3f(0,1,0).rotate(billboard);
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(-entity.castYaw()));pose.translate(0,0,-PLAYER_Z);
        StarFantasyTranslucentWorldRenderer.defer(pose,0,5,CIRCLE_Z,(restored,buffers)->draw(restored,buffers,age,duration,localCamera,right,up));
        pose.popPose();
    }
    private static void draw(PoseStack pose,MultiBufferSource.BufferSource buffers,float age,int duration,Vector3f camera,Vector3f right,Vector3f up) {
        var type=StarFantasyBossEffectRenderTypes.playerAuraShell();
        glass(buffers.getBuffer(type),pose,age,duration,camera);buffers.endBatch(type);
        type=StarFantasyBossEffectRenderTypes.radiance(BOUNDARY);
        boundary(buffers.getBuffer(type),pose,age,duration);buffers.endBatch(type);
        type=StarFantasyBossEffectRenderTypes.additivePositionColor();
        lines(buffers.getBuffer(type),pose,age,duration,camera);buffers.endBatch(type);
        type=StarFantasyBossEffectRenderTypes.radiance(TEXTURE);
        shield(buffers.getBuffer(type),pose,age,duration);buffers.endBatch(type);
        type=StarFantasyBossEffectRenderTypes.softGlow(GLOW);
        glows(buffers.getBuffer(type),pose,age,duration,right,up);buffers.endBatch(type);
    }
    static float fade(float age,int duration) {
        return 1-smooth(DistantIdealCityShieldEntity.UNFOLD_TICKS+duration,
                DistantIdealCityShieldEntity.UNFOLD_TICKS+duration+DistantIdealCityShieldEntity.FADE_TICKS,age);
    }
    static float visibleTop(IdealCityModel.Block block,float age) {
        if(age>=WALL_COMPLETE)return block.y()+block.h();
        float reveal=smooth(WALL_START,WALL_COMPLETE,age)*FULL_REVEAL;
        return Math.min(block.y()+block.h(),13.5F*Mth.clamp((reveal-block.delay())/(1-block.delay()),0,1)-.22F);
    }
    static float shieldRadius(float age) {
        float appear=smooth(3.2F,13.5F,age),ease=1-(1-appear)*(1-appear)*(1-appear);
        return Mth.lerp(smooth(WALL_COMPLETE,SHIELD_COMPLETE,age),2.1F,4.8F)*(.76F+.24F*ease);
    }
    static float shieldHeight(float age){return Mth.lerp(smooth(WALL_COMPLETE,SHIELD_COMPLETE,age),2.65F,5.1F);}

    static void glass(VertexConsumer out,PoseStack pose,float age,int duration,Vector3f camera) {
        float opacity=WALL_OPACITY*fade(age,duration),breath=.90F+.04F*Mth.sin(age*.18F);
        if(opacity<=0)return;
        for(var b:IdealCityModel.BLOCKS) {
            float x=b.x(),y=b.y(),z=b.z(),xx=x+b.w(),yy=visibleTop(b,age),zz=z+b.d();
            if(yy<=y)continue;
            float cx=(x+xx)*.5F,cy=(y+yy)*.5F,cz=(z+zz)*.5F,a=opacity*b.density()*2.5F;
            face(out,pose,x,y,z,xx,y,z,xx,yy,z,x,yy,z,b.color(),a,breath,camera,cx,cy,z,0,0,-1);
            face(out,pose,xx,y,zz,x,y,zz,x,yy,zz,xx,yy,zz,b.color(),a,breath,camera,cx,cy,zz,0,0,1);
            face(out,pose,x,y,zz,x,y,z,x,yy,z,x,yy,zz,b.color(),a,breath,camera,x,cy,cz,-1,0,0);
            face(out,pose,xx,y,z,xx,y,zz,xx,yy,zz,xx,yy,z,b.color(),a,breath,camera,xx,cy,cz,1,0,0);
            face(out,pose,x,y,zz,xx,y,zz,xx,y,z,x,y,z,b.color(),a,breath,camera,cx,y,cz,0,-1,0);
            face(out,pose,x,yy,z,xx,yy,z,xx,yy,zz,x,yy,zz,b.color(),a,breath,camera,cx,yy,cz,0,1,0);
        }
    }
    private static void face(VertexConsumer out,PoseStack pose,
                             float x0,float y0,float z0,float x1,float y1,float z1,float x2,float y2,float z2,float x3,float y3,float z3,
                             int color,float opacity,float breath,Vector3f camera,float cx,float cy,float cz,int nx,int ny,int nz) {
        float dx=camera.x-cx,dy=camera.y-cy,dz=camera.z-cz,length=Mth.sqrt(dx*dx+dy*dy+dz*dz);
        float rim=(float)Math.pow(1-Math.min(1,Math.abs(dx*nx+dy*ny+dz*nz)/Math.max(.001F,length)),2.5);
        float strength=(.76F+rim*.4F)*breath;
        int r=byteColor((color>>16&255)*strength+(ny==1?20:0));
        int g=byteColor((color>>8&255)*strength+(ny==1?75:0));
        int b=byteColor((color&255)*strength+(ny==1?100:0)),a=alpha(opacity*(1+rim*.16F));
        vertex(out,pose,x0,y0,z0,r,g,b,a);vertex(out,pose,x1,y1,z1,r,g,b,a);
        vertex(out,pose,x2,y2,z2,r,g,b,a);vertex(out,pose,x3,y3,z3,r,g,b,a);
    }

    static void lines(VertexConsumer out,PoseStack pose,float age,int duration,Vector3f camera) {
        float fade=fade(age,duration),grow=smooth(WALL_COMPLETE,SHIELD_COMPLETE,age),appear=smooth(3.2F,13.5F,age);
        if(fade<=0)return;
        for(var b:IdealCityModel.BLOCKS) {
            float top=visibleTop(b,age);if(top<=b.y()||b.d()<.02F)continue;
            float depth=1-.72F*smooth(.10F,.38F,b.delay()),a=.09F*depth*fade,w=.012F;
            float x=b.x(),xx=x+b.w(),z=b.z(),zz=z+b.d(),y=b.y();
            line(out,pose,camera,x,y,z,xx,y,z,w,0x4ddaff,a);line(out,pose,camera,xx,y,z,xx,y,zz,w,0x4ddaff,a);
            line(out,pose,camera,xx,y,zz,x,y,zz,w,0x4ddaff,a);line(out,pose,camera,x,y,zz,x,y,z,w,0x4ddaff,a);
            line(out,pose,camera,x,y,z,x,top,z,w,0x4ddaff,a);line(out,pose,camera,xx,y,z,xx,top,z,w,0x4ddaff,a);
            line(out,pose,camera,xx,y,zz,xx,top,zz,w,0x4ddaff,a);line(out,pose,camera,x,y,zz,x,top,zz,w,0x4ddaff,a);
            float scan=top<b.y()+b.h()-.001F?.35F*fade:a;
            line(out,pose,camera,x,top,z,xx,top,z,w*1.2F,0x91efff,scan);line(out,pose,camera,xx,top,z,xx,top,zz,w*1.2F,0x91efff,scan);
            line(out,pose,camera,xx,top,zz,x,top,zz,w*1.2F,0x91efff,scan);line(out,pose,camera,x,top,zz,x,top,z,w*1.2F,0x91efff,scan);
        }
        for(int i=0;i<3;i++) {
            float p=Mth.clamp((age-i*1.8F)/14.5F,0,1);
            ring(out,pose,0,.04F+i*.004F,SHIELD_Z,1+p*17,.035F+i*.012F,true,0,0x46ceff,Mth.sin(p*Mth.PI)*.7F*fade);
        }
        float radius=shieldRadius(age),height=shieldHeight(age),angle=age*.0012F;
        float pulse=(1+.035F*Mth.sin(age*.175F))*appear*fade;
        ring(out,pose,0,height,SHIELD_Z+.065F,radius*1.01F,radius*.006F,false,angle,0x69dcff,.7F*pulse);
        ring(out,pose,0,height,SHIELD_Z+.066F,radius*.94F,radius*.004F,false,angle,0x69dcff,.35F*pulse);
        ring(out,pose,0,height,SHIELD_Z+.067F,radius*.78F,radius*.003F,false,angle,0x69dcff,.38F*pulse);
        for(int i=0;i<72;i++) {
            float a=i*Mth.TWO_PI/72+angle,c=Mth.cos(a),s=Mth.sin(a),half=(i%6==0?.019F:.008F)*radius,r=radius*.972F;
            line(out,pose,camera,c*(r-half),height+s*(r-half),SHIELD_Z+.068F,c*(r+half),height+s*(r+half),SHIELD_Z+.068F,
                    (i%6==0?.004F:.002F)*radius,0x77e0ff,.5F*pulse);
        }
        for(int i=0;i<16;i++) {
            float p=smooth(8+(i%8)*.9F,29+(i%8)*.6F,age),x=(i%2==0?1:-1)*(3.5F+(i/2)*1.3F),z=-(i/6)*4;
            float h=(6+(i%4)*1.4F)*p;
            if(h>0)line(out,pose,camera,x,0,z,x,h,z,.018F+(i%3)*.008F,0x48cbff,(.075F*Mth.sin(p*Mth.PI)+.009F*grow)*fade);
        }
    }

    static void boundary(VertexConsumer out,PoseStack pose,float age,int duration) {
        float opacity=smooth(15,SHIELD_COMPLETE,age)*fade(age,duration);
        if(opacity<=.0001F)return;
        float pulse=.94F+.06F*Mth.sin(age*.085F);
        texturePlane(out,pose,0,.045F,CIRCLE_Z,BOUNDARY_HALF_SIZE,BOUNDARY_HALF_SIZE,true,0x69dcff,.82F*opacity*pulse);
        for(int ring=0;ring<BOUNDARY_RINGS;ring++) {
            float progress=((age-15+ring*BOUNDARY_CYCLE_TICKS/BOUNDARY_RINGS)%BOUNDARY_CYCLE_TICKS)/BOUNDARY_CYCLE_TICKS;
            float ringAlpha=.68F*smooth(0,.08F,progress)*(1-smooth(.58F,1,progress))*opacity;
            texturePlane(out,pose,0,.045F+progress*BOUNDARY_HEIGHT,CIRCLE_Z,
                    BOUNDARY_HALF_SIZE,BOUNDARY_HALF_SIZE,true,0x69dcff,ringAlpha);
        }
    }

    static void shield(VertexConsumer out,PoseStack pose,float age,int duration) {
        float a=SHIELD_OPACITY*smooth(3.2F,13.5F,age)*fade(age,duration),radius=shieldRadius(age)*1.13F;
        if(a>0)texturePlane(out,pose,0,shieldHeight(age),SHIELD_Z+.045F,radius,radius,false,0xb2edff,a);
    }
    static void glows(VertexConsumer out,PoseStack pose,float age,int duration,Vector3f right,Vector3f up) {
        float fade=fade(age,duration),appear=smooth(3.2F,13.5F,age),grow=smooth(WALL_COMPLETE,SHIELD_COMPLETE,age);
        if(fade<=0)return;
        float burst=smooth(0,1.2F,age)*(1-smooth(1.2F,10.5F,age));
        float second=.42F*smooth(42,45,age)*(1-smooth(45,54,age));
        float height=shieldHeight(age),r=shieldRadius(age),strength=fade*GLOW_STRENGTH;
        texturePlane(out,pose,0,height,SHIELD_Z-.15F,r*2.6F,r*2.6F,false,0x2d9eff,(.11F+.19F*grow)*appear*strength);
        float flash=(7+20*smooth(0,7,age)+9*second)*.5F;
        texturePlane(out,pose,0,2.2F+grow*2.9F,SHIELD_Z+.35F,flash,flash,false,0xb6f5ff,(burst*2.8F+second*.62F)*strength);
        texturePlane(out,pose,0,2.2F+grow*2.9F,SHIELD_Z+.36F,(9+34*smooth(0,9,age))*.5F,(.3F+1.1F*burst)*.5F,false,0x92e9ff,(burst*1.4F+second*.3F)*strength);
        texturePlane(out,pose,0,.025F,CIRCLE_Z,17,17,true,0x1b9bd4,(.13F*appear+.1F*smooth(WALL_START,WALL_COMPLETE,age)+.24F*burst)*strength);
        float moteAlpha=smooth(6.5F,25,age)*.65F*strength;if(moteAlpha<=0)return;
        float t=age*.1F;
        for(int i=0;i<MOTES;i++) {
            int k=i*4;float seed=SEEDS[k+3],x=SEEDS[k]+Mth.sin(t*.2F+seed*20)*.15F;
            float y=(SEEDS[k+1]+t*(.28F+seed*.45F))%11,z=SEEDS[k+2],size=.035F+seed*.025F;
            sprite(out,pose,x,y,z,right,up,size,0x4dc7ff,moteAlpha);
        }
    }

    private static void ring(VertexConsumer out,PoseStack pose,float x,float y,float z,float radius,float width,boolean horizontal,float rotation,int color,float opacity) {
        if(opacity<=.0001F)return;
        float inner=radius-width,cr=Mth.cos(rotation),sr=Mth.sin(rotation);int a=alpha(opacity);
        for(int i=0;i<SEGMENTS;i++) {
            float ca=COS[i]*cr-SIN[i]*sr,sa=SIN[i]*cr+COS[i]*sr,cb=COS[i+1]*cr-SIN[i+1]*sr,sb=SIN[i+1]*cr+COS[i+1]*sr;
            ringPoint(out,pose,x,y,z,ca,sa,inner,horizontal,color,a);ringPoint(out,pose,x,y,z,ca,sa,radius,horizontal,color,a);
            ringPoint(out,pose,x,y,z,cb,sb,radius,horizontal,color,a);ringPoint(out,pose,x,y,z,cb,sb,inner,horizontal,color,a);
        }
    }
    private static void ringPoint(VertexConsumer out,PoseStack pose,float x,float y,float z,float c,float s,float radius,boolean horizontal,int color,int a) {
        vertex(out,pose,x+c*radius,y+(horizontal?0:s*radius),z+(horizontal?s*radius:0),color>>16&255,color>>8&255,color&255,a);
    }
    private static void line(VertexConsumer out,PoseStack pose,Vector3f camera,float x,float y,float z,float xx,float yy,float zz,float width,int color,float opacity) {
        if(opacity<=.0001F)return;
        float dx=xx-x,dy=yy-y,dz=zz-z,cx=camera.x-(x+xx)*.5F,cy=camera.y-(y+yy)*.5F,cz=camera.z-(z+zz)*.5F;
        float sx=dy*cz-dz*cy,sy=dz*cx-dx*cz,sz=dx*cy-dy*cx,length=Mth.sqrt(sx*sx+sy*sy+sz*sz);
        if(length<.0001F)return;
        float scale=width*.5F/length;sx*=scale;sy*=scale;sz*=scale;
        int r=color>>16&255,g=color>>8&255,b=color&255,a=alpha(opacity);
        vertex(out,pose,x-sx,y-sy,z-sz,r,g,b,a);vertex(out,pose,x+sx,y+sy,z+sz,r,g,b,a);
        vertex(out,pose,xx+sx,yy+sy,zz+sz,r,g,b,a);vertex(out,pose,xx-sx,yy-sy,zz-sz,r,g,b,a);
    }
    private static void texturePlane(VertexConsumer out,PoseStack pose,float x,float y,float z,float rx,float ry,boolean horizontal,int color,float opacity) {
        if(opacity<=.0001F)return;int a=alpha(opacity);
        textured(out,pose,x-rx,y-(horizontal?0:ry),z+(horizontal?ry:0),0,1,color,a);
        textured(out,pose,x+rx,y-(horizontal?0:ry),z+(horizontal?ry:0),1,1,color,a);
        textured(out,pose,x+rx,y+(horizontal?0:ry),z-(horizontal?ry:0),1,0,color,a);
        textured(out,pose,x-rx,y+(horizontal?0:ry),z-(horizontal?ry:0),0,0,color,a);
    }
    private static void sprite(VertexConsumer out,PoseStack pose,float x,float y,float z,Vector3f right,Vector3f up,float size,int color,float opacity) {
        float rx=right.x*size,ry=right.y*size,rz=right.z*size,ux=up.x*size,uy=up.y*size,uz=up.z*size;int a=alpha(opacity);
        textured(out,pose,x-rx-ux,y-ry-uy,z-rz-uz,0,1,color,a);textured(out,pose,x+rx-ux,y+ry-uy,z+rz-uz,1,1,color,a);
        textured(out,pose,x+rx+ux,y+ry+uy,z+rz+uz,1,0,color,a);textured(out,pose,x-rx+ux,y-ry+uy,z-rz+uz,0,0,color,a);
    }
    private static void textured(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,int color,int a) {
        out.vertex(pose.last().pose(),x,y,z).uv(u,v).color(color>>16&255,color>>8&255,color&255,a).endVertex();
    }
    private static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float z,int r,int g,int b,int a) {
        out.vertex(pose.last().pose(),x,y,z).color(r,g,b,a).endVertex();
    }
    private static int alpha(float alpha){return byteColor(alpha*255);}
    private static int byteColor(float value){return Mth.clamp(Math.round(value),0,255);}
    private static float smooth(float start,float end,float value){float t=Mth.clamp((value-start)/(end-start),0,1);return t*t*(3-2*t);}
    @Override public ResourceLocation getTextureLocation(DistantIdealCityShieldEntity entity){return TEXTURE;}
}
