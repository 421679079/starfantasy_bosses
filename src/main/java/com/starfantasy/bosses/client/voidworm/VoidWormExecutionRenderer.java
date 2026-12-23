package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormExecutionEntity;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import static com.starfantasy.bosses.entity.voidworm.VoidWormFinalExecution.*;

public final class VoidWormExecutionRenderer extends EntityRenderer<VoidWormExecutionEntity> {
    private static final ResourceLocation BEAM=StarFantasyBossesMod.id("textures/effect/orbital_beam.png");
    public VoidWormExecutionRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(VoidWormExecutionEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        float age=entity.age(partial);if(age<OPEN||age>=STAGE_THREE)return;
        Vec3 center=entity.center(partial),offset=center.subtract(entity.getPosition(partial));
        pose.pushPose();pose.translate(offset.x,offset.y,offset.z);
        if(StarFantasyTranslucentWorldRenderer.shouldDefer())
            StarFantasyTranslucentWorldRenderer.defer(pose,(restored,sorted)->draw(entity,partial,restored,sorted));
        else draw(entity,partial,pose,buffers);
        pose.popPose();
    }
    private void draw(VoidWormExecutionEntity entity,float partial,PoseStack pose,MultiBufferSource buffers) {
        float age=entity.age(partial),radius=entity.radius(partial);
        if(radius>.001) {
            pose.pushPose();pose.scale(radius,radius,radius);
            VoidWormCoreRenderer.executionSphere(pose,buffers,sphereAge(age));pose.popPose();
        }
        if(age<CHARGED+34)gather(entity,partial,pose,buffers);
        float cleave=cleaveAge(age);
        if(cleave>=0) {
            Vec3 offset=entity.ground().subtract(entity.center(partial));pose.pushPose();pose.translate(offset.x,offset.y,offset.z);
            VoidWormExecutionCleave.render(pose,buffers,cleave);pose.popPose();
        }
    }
    private void gather(VoidWormExecutionEntity entity,float partial,PoseStack pose,MultiBufferSource buffers) {
        float age=entity.age(partial),chargeAge=age-OPEN;
        int last=Math.min(CHARGE-1,Mth.floor(chargeAge));
        Vec3 center=entity.center(partial),camera=entityRenderDispatcher.camera.getPosition().subtract(center);
        var out=buffers.getBuffer(RenderType.entityTranslucentEmissive(BEAM));
        for(int born=Math.max(0,Mth.floor(chargeAge)-34);born<=last;born++)for(int i=0;i<4;i++) {
            var random=net.minecraft.util.RandomSource.create(entity.getId()*31L+born*73856093L+i*19349663L);
            double z=random.nextDouble()*2-1,angle=random.nextDouble()*Math.PI*2,flat=Math.sqrt(1-z*z);
            Vec3 unit=new Vec3(Math.cos(angle)*flat,z,Math.sin(angle)*flat);
            float bornRadius=RADIUS*born/CHARGE;
            Vec3 start=entity.center(partial-(chargeAge-born)).subtract(center).add(unit.scale(bornRadius+40));
            Vec3 target=unit.scale(entity.radius(partial)*.95);
            double progress=Mth.clamp((chargeAge-born)/34,0,1);
            double eased=1-Math.pow(1-progress,2.25),previous=1-Math.pow(1-Math.max(0,progress-.22),2.25);
            Vec3 head=start.lerp(target,eased),tail=start.lerp(target,previous);
            tail=head.add(start.subtract(head).normalize().scale(Math.min(head.distanceTo(start),head.distanceTo(tail)*2)));
            Vec3 side=head.subtract(tail).cross(camera.subtract(head.add(tail).scale(.5))).normalize().scale(.4);
            float alpha=(float)((1-progress)*.72);if(alpha<.01||side.lengthSqr()<1e-8)continue;
            vertex(out,pose,tail.subtract(side),0,1,alpha);vertex(out,pose,head.subtract(side),1,1,alpha);
            vertex(out,pose,head.add(side),1,0,alpha);vertex(out,pose,tail.add(side),0,0,alpha);
        }
    }
    private static void vertex(VertexConsumer out,PoseStack pose,Vec3 at,float u,float v,float alpha) {
        out.vertex(pose.last().pose(),(float)at.x,(float)at.y,(float)at.z).color(77/255F,22/255F,126/255F,alpha)
                .uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(pose.last().normal(),0,1,0).endVertex();
    }
    @Override public ResourceLocation getTextureLocation(VoidWormExecutionEntity entity){return StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");}
}
