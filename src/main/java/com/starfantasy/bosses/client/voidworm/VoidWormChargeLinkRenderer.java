package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.voidworm.VoidWormChargeLinkEntity;
import com.starfantasy.library.vfx.client.StarFantasyDeferredWorldRenderer;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class VoidWormChargeLinkRenderer extends EntityRenderer<VoidWormChargeLinkEntity> {
    public static final ResourceLocation TEXTURE=new ResourceLocation("starfantasy_bosses","textures/entity/void_worm/charge_tether_arrow.png");
    private static final double HALF_WIDTH=1.4,TILE_LENGTH=5;
    public VoidWormChargeLinkRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(VoidWormChargeLinkEntity entity){return TEXTURE;}
    @Override public void render(VoidWormChargeLinkEntity link,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        if(StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        if(StarFantasyDeferredWorldRenderer.shouldDefer())
            StarFantasyDeferredWorldRenderer.defer(pose,(restored,deferred)->ribbon(link,partial,restored,deferred));
        else ribbon(link,partial,pose,buffers);
    }
    private void ribbon(VoidWormChargeLinkEntity link,float partial,PoseStack pose,MultiBufferSource buffers) {
        float alpha=link.opacity(partial);if(alpha<=0)return;
        Vec3 delta=link.targetPosition(partial).subtract(link.position());double distance=delta.length();
        if(distance<=link.portalRadius()+.15)return;
        Vec3 direction=delta.scale(1/distance),start=direction.scale(link.portalRadius()+.15);
        Vec3 sight=entityRenderDispatcher.camera.getPosition().subtract(link.position());
        Vec3 side=direction.cross(sight);
        if(side.lengthSqr()<1e-8)side=direction.cross(Math.abs(direction.y)<.99?new Vec3(0,1,0):new Vec3(1,0,0));
        side=side.normalize().scale(HALF_WIDTH);
        float r=link.green()?.12F:1F,g=link.green()?1F:.12F,b=link.green()?.3F:.18F;
        float u0=-link.age(partial)*.06F,u1=u0+(float)(delta.subtract(start).length()/TILE_LENGTH);
        var out=buffers.getBuffer(VoidWormRenderTypes.STAR_HEAD.apply(TEXTURE));
        vertex(out,pose,start.add(side),u0,0,r,g,b,alpha);
        vertex(out,pose,start.subtract(side),u0,1,r,g,b,alpha);
        vertex(out,pose,delta.subtract(side),u1,1,r,g,b,alpha);
        vertex(out,pose,delta.add(side),u1,0,r,g,b,alpha);
    }
    private static void vertex(VertexConsumer out,PoseStack pose,Vec3 at,float u,float v,float r,float g,float b,float alpha) {
        out.vertex(pose.last().pose(),(float)at.x,(float)at.y,(float)at.z).color(r,g,b,alpha).uv(u,v).endVertex();
    }
}
