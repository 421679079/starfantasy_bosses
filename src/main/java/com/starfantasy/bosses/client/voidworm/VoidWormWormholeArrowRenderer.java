package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.mirrorboss.client.MirrorBossStarArrowRenderer;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossStarArrowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

public final class VoidWormWormholeArrowRenderer extends MirrorBossStarArrowRenderer {
    public VoidWormWormholeArrowRenderer(EntityRendererProvider.Context context){super(context);}

    @Override public void render(MirrorBossStarArrowEntity arrow,float yaw,float partial,PoseStack pose,
                                 MultiBufferSource buffers,int light) {
        super.render(arrow,yaw,partial,pose,buffers,light);
        if(arrow.isExploded()||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        if(StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(pose,(restored,deferred)->head(arrow,partial,restored,deferred));
        } else head(arrow,partial,pose,buffers);
    }
    private void head(MirrorBossStarArrowEntity arrow,float partial,PoseStack pose,MultiBufferSource buffers) {
        float age=arrow.tickCount+partial,lifetime=Math.max(1,arrow.getLifetime());
        float alpha=Mth.clamp((lifetime-age)/lifetime*1.5F,0,1),scale=arrow.getVisualScale();
        if(alpha<=0)return;
        int color=arrow.getColor();float red=((color>>16)&255)/255F,green=((color>>8)&255)/255F,blue=(color&255)/255F;
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(age*22+arrow.getId()*13));
        var out=buffers.getBuffer(VoidWormRenderTypes.STAR_HEAD.apply(StarFantasyStarArrowVisualRenderer.starTexture()));
        quad(out,pose,2.4F*scale,red,green,blue,alpha);
        quad(out,pose,1.2F*scale,Mth.lerp(.8F,red,1),Mth.lerp(.8F,green,1),1,alpha);
        pose.popPose();
    }
    private static void quad(VertexConsumer out,PoseStack pose,float size,float r,float g,float b,float alpha) {
        vertex(out,pose,-size,-size,0,1,r,g,b,alpha);vertex(out,pose,size,-size,1,1,r,g,b,alpha);
        vertex(out,pose,size,size,1,0,r,g,b,alpha);vertex(out,pose,-size,size,0,0,r,g,b,alpha);
    }
    private static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float u,float v,float r,float g,float b,float alpha) {
        out.vertex(pose.last().pose(),x,y,0).color(r,g,b,alpha).uv(u,v).endVertex();
    }
}
