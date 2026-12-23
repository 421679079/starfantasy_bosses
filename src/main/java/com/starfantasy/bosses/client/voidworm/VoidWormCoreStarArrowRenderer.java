package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarArrowEntity;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreStarWaveEntity;
import com.starfantasy.library.vfx.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;

public final class VoidWormCoreStarArrowRenderer extends EntityRenderer<VoidWormCoreStarArrowEntity> {
    public VoidWormCoreStarArrowRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public void render(VoidWormCoreStarArrowEntity arrow,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        if(arrow.age(partial)<VoidWormCoreStarWaveEntity.HIT_TICK)
            StarFantasyStarArrowVisualRenderer.renderAtEntityOrigin(arrow,arrow,partial,pose,buffers,Minecraft.getInstance().gameRenderer.getMainCamera());
        else StarFantasyStarArrowTrailRenderer.render(arrow,arrow,arrow.age(0)-VoidWormCoreStarWaveEntity.HIT_TICK,10,partial,pose,buffers);
    }
    @Override public ResourceLocation getTextureLocation(VoidWormCoreStarArrowEntity arrow){return StarFantasyStarArrowVisualRenderer.starTexture();}
}
