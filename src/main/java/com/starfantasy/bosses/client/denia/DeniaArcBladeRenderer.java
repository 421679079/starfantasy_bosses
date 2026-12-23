package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaArcBladeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class DeniaArcBladeRenderer extends EntityRenderer<DeniaArcBladeEntity> {
    public static final ResourceLocation TEXTURE=StarFantasyBossesMod.id("textures/entity/denia_black_hole_starfield.png");
    public DeniaArcBladeRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(DeniaArcBladeEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light) {
        float alpha=entity.visualAlpha(partial);if(alpha<=.002F)return;
        pose.pushPose();
        Vec3 offset=entity.visualCenter(partial).subtract(entity.getPosition(partial));
        pose.translate(offset.x,offset.y,offset.z);
        DeniaArcBladeVisual.render(pose,buffer,entity.visualDirection(),entity.visualSlashAngleDegrees(),
                entity.visualAge(partial),entity.visualSeed(),entity.isReturning(),alpha);
        pose.popPose();super.render(entity,yaw,partial,pose,buffer,light);
    }
    @Override public ResourceLocation getTextureLocation(DeniaArcBladeEntity entity){return TEXTURE;}
}
