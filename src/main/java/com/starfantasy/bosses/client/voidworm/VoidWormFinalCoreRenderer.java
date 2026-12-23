package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormFinalCoreEntity;
import com.starfantasy.library.vfx.client.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;

public final class VoidWormFinalCoreRenderer extends EntityRenderer<VoidWormFinalCoreEntity> {
    public VoidWormFinalCoreRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(VoidWormFinalCoreEntity entity){return StarFantasyBossesMod.id("textures/entity/void_worm/xudan_atlas.png");}
    @Override public void render(VoidWormFinalCoreEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        if(StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        if(StarFantasyDeferredWorldRenderer.shouldDefer()) {
            StarFantasyDeferredWorldRenderer.defer(pose,(restored,deferred)->draw(entity,partial,restored,deferred,light));return;
        }
        draw(entity,partial,pose,buffers,light);
    }
    private void draw(VoidWormFinalCoreEntity entity,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        float explosion=entity.explosionAge(partial);
        float age=explosion>=0?explosion:entity.level().getGameTime()%72000+partial;
        VoidWormCoreRenderer.detached(pose,buffers,entityRenderDispatcher.cameraOrientation(),age,entity.visualScale(partial),entity.visualAlpha(partial),light);
        if(explosion>=0)VoidWormCoreRewindVfx.render(pose,buffers,entityRenderDispatcher.cameraOrientation(),explosion);
    }
}
