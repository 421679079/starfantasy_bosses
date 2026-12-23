package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import com.starfantasy.bosses.entity.denia.DeniaDevourEntity;
import com.starfantasy.bosses.entity.denia.DeniaDevourPath;
import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class DeniaDevourRenderer extends EntityRenderer<DeniaDevourEntity> {
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/entity/void_worm/xudan_atlas.png");
    private static final ResourceLocation GLOW = StarFantasyBossesMod.id("textures/entity/void_worm/xudan_emissive.png");
    private final PartRenderer head, body, tail;
    private final MultiBufferSource.BufferSource portalBuffers = MultiBufferSource.immediate(new BufferBuilder(32768));

    public DeniaDevourRenderer(EntityRendererProvider.Context context) {
        super(context);
        head=new PartRenderer(context,"xudan_head",0);
        body=new PartRenderer(context,"xudan_body_side_plates",1);
        tail=new PartRenderer(context,"xudan_tail",2);
        shadowRadius=0;
    }

    @Override public void render(DeniaDevourEntity scene,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        float age=scene.age(partial);
        if(age>=DeniaDevourPath.WAIT&&age<DeniaDevourPath.WORM_END) {
            Matrix4f rootPose=new Matrix4f(pose.last().pose());
            double travel=DeniaDevourPath.travel(age);
            for(int i=0;i<=VoidWormTuning.BODY_COUNT+1;i++) {
                double distance=travel-DeniaDevourPath.partDistance(i);
                double back=i==VoidWormTuning.BODY_COUNT+1?DeniaDevourPath.TAIL_BACK:5;
                double front=i==0?DeniaDevourPath.HEAD_FRONT:5;
                if(distance+front<0||distance-back>DeniaDevourPath.LENGTH)continue;
                Vec3 point=scene.offset(distance),direction=scene.direction(distance);
                MultiBufferSource clipped=buffers;
                if(distance<16)clipped=new PortalClipBuffer(clipped,rootPose,scene.offset(0),scene.direction(0));
                if(distance>DeniaDevourPath.LENGTH-24)clipped=new PortalClipBuffer(clipped,rootPose,scene.offset(DeniaDevourPath.LENGTH),scene.direction(DeniaDevourPath.LENGTH).scale(-1));
                pose.pushPose();pose.translate(point.x,point.y,point.z);
                PartRenderer renderer=i==0?head:i==VoidWormTuning.BODY_COUNT+1?tail:body;
                renderer.draw(scene,direction,partial,pose,clipped,light);
                pose.popPose();
            }
        }
        portal(scene,false,age,pose,buffers);
        portal(scene,true,age,pose,buffers);
    }

    private void portal(DeniaDevourEntity scene,boolean exit,float age,PoseStack pose,MultiBufferSource buffers) {
        if(StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        float scale=DeniaDevourPath.portalScale(age,exit);
        if(scale<=0)return;
        double distance=exit?DeniaDevourPath.LENGTH:0;
        Vec3 point=scene.offset(distance),normal=scene.direction(distance);
        pose.pushPose();pose.translate(point.x,point.y,point.z);
        pose.mulPose(new Quaternionf().rotationTo(0,0,1,(float)normal.x,(float)normal.y,(float)normal.z));
        pose.scale(scale*9,scale*9,scale);
        if(StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(pose,(restored,unused)->{
                drawPortal(age,restored,portalBuffers);
                portalBuffers.endBatch();
            });
        } else drawPortal(age,pose,buffers);
        pose.popPose();
    }

    private static void drawPortal(float age,PoseStack pose,MultiBufferSource buffers) {
        VertexConsumer disk=buffers.getBuffer(RenderType.endPortal());
        Matrix4f matrix=pose.last().pose();
        for(int i=0;i<64;i++) {
            double a=i*Math.PI/32,b=(i+1)*Math.PI/32;
            float x0=(float)Math.cos(a),y0=(float)Math.sin(a);
            float x1=(float)Math.cos(b),y1=(float)Math.sin(b);
            disk.vertex(matrix,0,0,0).endVertex();
            disk.vertex(matrix,x0,y0,0).endVertex();
            disk.vertex(matrix,x1,y1,0).endVertex();
            disk.vertex(matrix,0,0,0).endVertex();
            disk.vertex(matrix,0,0,0).endVertex();
            disk.vertex(matrix,x1,y1,0).endVertex();
            disk.vertex(matrix,x0,y0,0).endVertex();
            disk.vertex(matrix,0,0,0).endVertex();
        }
        VertexConsumer glow=buffers.getBuffer(StarFantasyBossEffectRenderTypes.additivePositionColor());
        VoidWormEffectRenderer.ring(pose,glow,.98,1.04,1,1,1,.9F);
        for(int band=0;band<5;band++) {
            double phase=age*.065+band*1.2566;
            for(int i=0;i<18;i++) {
                double a=phase+i*.06,b=a+.06;
                double radius=1.015+Math.sin(age*.3+i*1.7+band)*.025;
                vertex(glow,pose,Math.cos(a)*(radius-.012),Math.sin(a)*(radius-.012),.025,.65F,.2F,1,.8F);
                vertex(glow,pose,Math.cos(b)*(radius-.012),Math.sin(b)*(radius-.012),.025,.65F,.2F,1,.8F);
                vertex(glow,pose,Math.cos(b)*(radius+.012),Math.sin(b)*(radius+.012),.025,.65F,.2F,1,.8F);
                vertex(glow,pose,Math.cos(a)*(radius+.012),Math.sin(a)*(radius+.012),.025,.65F,.2F,1,.8F);
            }
        }
    }

    private static void vertex(VertexConsumer out,PoseStack pose,double x,double y,double z,float r,float g,float b,float a) {
        out.vertex(pose.last().pose(),(float)x,(float)y,(float)z).color(r,g,b,a).endVertex();
    }
    @Override public ResourceLocation getTextureLocation(DeniaDevourEntity entity) { return TEXTURE; }

    private static final class PartRenderer extends GeoEntityRenderer<DeniaDevourEntity> {
        private final int kind;
        private Vec3 forward=Vec3.ZERO;
        PartRenderer(EntityRendererProvider.Context context,String part,int kind) {
            super(context,new GeoModel<>() {
                @Override public ResourceLocation getModelResource(DeniaDevourEntity e) { return StarFantasyBossesMod.id("geo/entity/void_worm/"+part+".geo.json"); }
                @Override public ResourceLocation getTextureResource(DeniaDevourEntity e) { return TEXTURE; }
                @Override public ResourceLocation getAnimationResource(DeniaDevourEntity e) { return StarFantasyBossesMod.id("animations/entity/void_worm/xudan_head.animation.json"); }
            });
            this.kind=kind;shadowRadius=0;
            addRenderLayer(new GeoRenderLayer<>(this) {
                @Override public void render(PoseStack pose,DeniaDevourEntity entity,BakedGeoModel model,RenderType type,
                                             MultiBufferSource buffers,VertexConsumer consumer,float partial,int light,int overlay) {
                    var glow=RenderType.eyes(GLOW);
                    getRenderer().reRender(model,pose,buffers,entity,glow,buffers.getBuffer(glow),partial,0xF000F0,OverlayTexture.NO_OVERLAY,1,1,1,1);
                }
            });
        }
        void draw(DeniaDevourEntity entity,Vec3 forward,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
            this.forward=forward;
            pose.pushPose();pose.scale(VoidWormTuning.MODEL_SCALE,VoidWormTuning.MODEL_SCALE,VoidWormTuning.MODEL_SCALE);
            super.render(entity,entity.facing(),partial,pose,buffers,light);pose.popPose();
        }
        @Override public long getInstanceId(DeniaDevourEntity entity) { return entity.getId()*4L+kind; }
        @Override protected void applyRotations(DeniaDevourEntity entity,PoseStack pose,float age,float yaw,float partial) {
            float facing=(float)Math.toDegrees(Math.atan2(-forward.x,forward.z));
            float pitch=(float)-Math.toDegrees(Math.atan2(forward.y,forward.horizontalDistance()));
            pose.mulPose(Axis.YP.rotationDegrees(180-facing));pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        }
        @Override public boolean shouldShowName(DeniaDevourEntity entity) { return false; }
        @Override public int getPackedOverlay(DeniaDevourEntity entity,float white) { return OverlayTexture.NO_OVERLAY; }
    }
}
