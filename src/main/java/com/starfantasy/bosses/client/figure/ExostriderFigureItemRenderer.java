package com.starfantasy.bosses.client.figure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.item.ExostriderFigureItem;
import net.minecraft.client.renderer.MultiBufferSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class ExostriderFigureItemRenderer extends GeoItemRenderer<ExostriderFigureItem> {
    public ExostriderFigureItemRenderer() { super(new ExostriderFigureModel<>()); }

    @Override
    public void preRender(PoseStack poseStack, ExostriderFigureItem figure, BakedGeoModel model,
                          MultiBufferSource buffers, VertexConsumer buffer, boolean reRender, float partialTick,
                          int light, int overlay, float red, float green, float blue, float alpha) {
        super.preRender(poseStack, figure, model, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha);
        if (!reRender) {
            poseStack.translate(0, -0.5, 0);
            float scale = ExostriderFigureModel.SCALE;
            poseStack.scale(scale, scale, scale);
            poseStack.translate(ExostriderFigureModel.OFFSET_X, ExostriderFigureModel.OFFSET_Y, ExostriderFigureModel.OFFSET_Z);
        }
    }
}
