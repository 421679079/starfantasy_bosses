package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.voidworm.*;
import com.starfantasy.library.vfx.client.StarFantasyVfxRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class VoidWormCoreLaserRenderer extends EntityRenderer<VoidWormCoreLaserEntity> {
    private static final ResourceLocation FIELD = new ResourceLocation("starfantasy_bosses", "textures/entity/void_worm/force_field.png");

    public VoidWormCoreLaserRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius=0; }
    @Override public ResourceLocation getTextureLocation(VoidWormCoreLaserEntity entity) { return FIELD; }
    @Override public void render(VoidWormCoreLaserEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age=entity.age(partial), fade=VoidWormCoreLaser.fade(age);

        if(fade<=0) return;
        field(entity,pose,buffers,age);
        Camera camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        for(int i=0;i<4;i++) {
            Vec3 offset=VoidWormCoreLaser.offset(i,age,entity.initialAngle());
            pose.pushPose(); pose.translate(offset.x,0,offset.z);
            VoidWormCoreRenderer.satellite(pose,buffers,entityRenderDispatcher.cameraOrientation(),age,fade,
                    age>=VoidWormCoreLaser.LAUNCH_TICKS,entity.getId()*4+i);
            pose.popPose();
            if(age>=VoidWormCoreLaser.LAUNCH_TICKS) {
                Vec3 satellite=entity.satellite(i,age), impact=entity.renderImpact(i,age,partial);
                Vec3 delta=impact.subtract(satellite);
                double length=VoidWormCoreLaser.beamLength(satellite,impact);
                float width=Mth.clamp((age-VoidWormCoreLaser.LAUNCH_TICKS)/4,0,1)*fade;
                beam(entity.position(),pose,buffers,camera,offset,delta.normalize(),length,width,fade);
                VoidWormCoreImpactVfx.render(entity,i,age,partial,pose,buffers,camera);
            }
        }
    }
    private static float rippleAlpha(float elapsed) { return Mth.clamp((20-elapsed)/5,0,1); }
    private static void ring(PoseStack pose,MultiBufferSource buffers,double r,float width,float alpha,float red,float green,float blue) {
        if(r<=0 || alpha<=0) return;
        VertexConsumer out=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        Matrix4f m=pose.last().pose();
        double inner=Math.max(0,r-width),outer=r;
        for(int i=0;i<96;i++) {
            double a=i*Math.PI/48,b=(i+1)*Math.PI/48;
            color(out,m,Math.cos(a)*inner,0,Math.sin(a)*inner,red,green,blue,alpha);
            color(out,m,Math.cos(b)*inner,0,Math.sin(b)*inner,red,green,blue,alpha);
            color(out,m,Math.cos(b)*outer,0,Math.sin(b)*outer,red,green,blue,alpha);
            color(out,m,Math.cos(a)*outer,0,Math.sin(a)*outer,red,green,blue,alpha);
        }
    }
    private static void color(VertexConsumer out,Matrix4f m,double x,double y,double z,float r,float g,float b,float a) {
        out.vertex(m,(float)x,(float)y,(float)z).color(r,g,b,a).endVertex();
    }
    private static void field(VoidWormCoreLaserEntity entity,PoseStack pose,MultiBufferSource buffers,float age) {
        float alpha=VoidWormCoreLaser.fieldAlpha(age);
        pose.pushPose(); pose.translate(0,entity.fieldCenter().y-entity.getY()+.05,0);
        int latest=(int)Math.min(age,VoidWormCoreLaser.END_TICKS-1)/5*5;
        for(int layer=0;layer<3;layer++) for(int n=0;n<4;n++) {
            int birth=latest-n*5; float elapsed=age-birth;
            if(birth<0 || elapsed<0 || elapsed>=20) continue;
            double fieldRadius=VoidWormCoreLaser.FIELD_RADIUS, h=layer*fieldRadius*.3;
            double radius=Math.sqrt(fieldRadius*fieldRadius-h*h)*elapsed/20;
            pose.pushPose(); pose.translate(0,h,0);
            ring(pose,buffers,radius,.10F,alpha*rippleAlpha(elapsed)*.65F,.84F,.94F,1);
            ring(pose,buffers,radius,.40F,alpha*rippleAlpha(elapsed)*.12F,.65F,.83F,1);
            pose.popPose();
        }
        ring(pose,buffers,VoidWormCoreLaser.FIELD_RADIUS,.10F,alpha*.5F,.8F,.93F,1);
        pose.mulPose(Axis.YP.rotationDegrees(age*1.2F));
        VertexConsumer out=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additiveTexture(FIELD));
        Matrix4f m=pose.last().pose();
        for(int row=0;row<24;row++) for(int col=0;col<96;col++) {
            shellVertex(out,m,col/96F,row/24F,alpha);
            shellVertex(out,m,(col+1)/96F,row/24F,alpha);
            shellVertex(out,m,(col+1)/96F,(row+1)/24F,alpha);
            shellVertex(out,m,col/96F,(row+1)/24F,alpha);
        }
        for(int row=0;row<12;row++) for(int col=0;col<96;col++) {
            lowerShellVertex(out,m,col/96F,row/24F,alpha);
            lowerShellVertex(out,m,(col+1)/96F,row/24F,alpha);
            lowerShellVertex(out,m,(col+1)/96F,(row+1)/24F,alpha);
            lowerShellVertex(out,m,col/96F,(row+1)/24F,alpha);
        }
        pose.popPose();
    }
    private static void lowerShellVertex(VertexConsumer out,Matrix4f m,float u,float v,float alpha) {
        double a=u*Math.PI*2, elevation=v*Math.PI*.5, r=VoidWormCoreLaser.FIELD_RADIUS*Math.cos(elevation);
        float t=Mth.clamp(v*2,0,1), strength=.85F*(1-t*t*(3-2*t));
        out.vertex(m,(float)(Math.cos(a)*r),(float)(VoidWormCoreLaser.FIELD_RADIUS*Math.sin(elevation)),(float)(Math.sin(a)*r))
                .color(.80F,.92F,1F,alpha*strength).uv(u+.31F,.40F+.30F*v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
    private static void shellVertex(VertexConsumer out,Matrix4f m,float u,float v,float alpha) {
        double a=u*Math.PI*2, elevation=v*Math.PI*.5, r=VoidWormCoreLaser.FIELD_RADIUS*Math.cos(elevation);
        float pole=Mth.clamp((1-v)*8,0,1);
        out.vertex(m,(float)(Math.cos(a)*r),(float)(VoidWormCoreLaser.FIELD_RADIUS*Math.sin(elevation)),(float)(Math.sin(a)*r))
                .color(.80F,.92F,1F,alpha*.8F*pole).uv(u,v).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
    private static void beam(Vec3 origin,PoseStack pose,MultiBufferSource buffers,Camera camera,Vec3 start,
                             Vec3 direction,double length,float scale,float fade) {
        if(scale<=0 || length<=0) return;
        Vec3 center=start.add(direction.scale(length*.5));
        Vec3 right=VoidWormWebRenderer.cameraFacingRight(origin.add(center),direction,camera.getPosition());
        Matrix4f matrix=pose.last().pose();
        float width=.95F*scale,halfLength=(float)length*.5F;
        VertexConsumer core=buffers.getBuffer(StarFantasyVfxRenderTypes.translucentPositionColor());
        VoidWormWebRenderer.renderBeamLayer(core,matrix,center,direction,right,halfLength,
                width*.55F,width*.28F,0xFFFFFF,fade);
        VertexConsumer glow=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        VoidWormWebRenderer.renderBeamLayer(glow,matrix,center,direction,right,halfLength,
                width*3.8F,width*1.3F,0x80CFFF,.18F*fade);
        VoidWormWebRenderer.renderBeamLayer(glow,matrix,center,direction,right,halfLength,
                width*1.8F,width*.75F,0xACDFFF,.58F*fade);
    }
}
