package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.voidworm.VoidWormWhiteHoleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class VoidWormWhiteHoleRenderer extends EntityRenderer<VoidWormWhiteHoleEntity> {
    public VoidWormWhiteHoleRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(VoidWormWhiteHoleEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        float radius=entity.radius(partial);if(radius<.001)return;
        pose.pushPose();pose.scale(radius,radius,radius);
        float age=entity.age(partial);
        VoidWormCoreRenderer.whiteHole(pose,buffers,entityRenderDispatcher.cameraOrientation(),
                VoidWormWhiteHoleEntity.heartRatio(age),age);
        pose.popPose();
    }
    @Override public ResourceLocation getTextureLocation(VoidWormWhiteHoleEntity entity){return com.starfantasy.bosses.StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");}
}
