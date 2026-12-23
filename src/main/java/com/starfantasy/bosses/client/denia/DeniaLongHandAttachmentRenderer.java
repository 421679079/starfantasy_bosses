package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

final class DeniaLongHandAttachmentRenderer extends GeoObjectRenderer<DeniaLongHandAnimatable> {
    private final Map<DeniaEntity, DeniaLongHandAnimatable> animatables = new WeakHashMap<>();

    DeniaLongHandAttachmentRenderer() {
        super(new DeniaLongHandModel());
    }

    void renderFor(DeniaEntity entity, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        DeniaLongHandAnimatable animatable = this.animatables.computeIfAbsent(
                entity,
                ignored -> new DeniaLongHandAnimatable()
        );
        animatable.syncFrom(entity);
        super.render(poseStack, animatable, buffer, null, null, packedLight);
    }

    @Override
    public void preRender(PoseStack poseStack, DeniaLongHandAnimatable animatable, BakedGeoModel bakedModel,
                          MultiBufferSource buffer, VertexConsumer vertexConsumer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
    }
}
