package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowTrailRenderer;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.bosses.entity.voidworm.ThreeRealmsArrowEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class ThreeRealmsArrowRenderer extends EntityRenderer<ThreeRealmsArrowEntity> {
    public ThreeRealmsArrowRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius = 0; }
    @Override public void render(ThreeRealmsArrowEntity arrow, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (arrow.age(partial) < arrow.hitTick())
            StarFantasyStarArrowVisualRenderer.renderAtEntityOrigin(arrow, arrow, partial, pose, buffers, Minecraft.getInstance().gameRenderer.getMainCamera());
        else StarFantasyStarArrowTrailRenderer.render(arrow, arrow, arrow.age(0) - arrow.hitTick(), ThreeRealmsArrowEntity.TRAIL_TICKS, partial, pose, buffers);
    }
    @Override public ResourceLocation getTextureLocation(ThreeRealmsArrowEntity arrow) { return StarFantasyStarArrowVisualRenderer.starTexture(); }
}
