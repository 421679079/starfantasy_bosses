package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreRewind;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

final class VoidWormCoreRewindVfx {
    private static final RenderType FIRE=RenderType.entityTranslucentEmissive(new ResourceLocation("minecraft","textures/particle/soul_fire_flame.png"));
    static void render(PoseStack pose,MultiBufferSource buffers,Quaternionf camera,float age) {
        if(age<=0||age>=VoidWormCoreRewind.REWIND_TICKS)return;
        var out=buffers.getBuffer(FIRE);
        for(int i=0;i<VoidWormCoreRewind.PARTICLES;i++) {
            float alpha=VoidWormCoreRewind.particleAlpha(i,age);if(alpha<.001F)continue;
            var at=VoidWormCoreRewind.particleOffset(i,age);float size=VoidWormCoreRewind.particleSize(i,age);
            pose.pushPose();pose.translate(at.x,at.y,at.z);pose.mulPose(camera);
            vertex(out,pose,-size,-size,0,1,alpha);vertex(out,pose,size,-size,1,1,alpha);
            vertex(out,pose,size,size,1,0,alpha);vertex(out,pose,-size,size,0,0,alpha);pose.popPose();
        }
    }
    private static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float u,float v,float alpha) {
        out.vertex(pose.last().pose(),x,y,0).color(1F,1F,1F,alpha).uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(),0,0,1).endVertex();
    }
    private VoidWormCoreRewindVfx(){}
}
