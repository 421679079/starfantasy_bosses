package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormElectromagneticBlastEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class VoidWormElectromagneticBlastRenderer extends EntityRenderer<VoidWormElectromagneticBlastEntity>{
    public VoidWormElectromagneticBlastRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(VoidWormElectromagneticBlastEntity entity){
        return StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");
    }
    @Override public void render(VoidWormElectromagneticBlastEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        float radius=entity.radius(partial),fade=entity.fade(partial),age=entity.age(partial);
        if(radius<.001F||fade<=0)return;
        boolean inside=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(entity.position())<radius*radius;
        pose.pushPose();pose.scale(radius,radius,radius);
        VoidWormCoreRenderer.electromagneticBlast(pose,buffers,age,fade,inside);
        pose.scale(.45F,.45F,.45F);
        VoidWormBarrageRenderer.renderEnergyCore(age,entity.getId(),fade,pose,buffers);
        pose.popPose();
        super.render(entity,yaw,partial,pose,buffers,light);
    }
}
