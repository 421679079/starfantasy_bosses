package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class DeniaBubbleLayer<T extends Entity & GeoAnimatable> extends GeoRenderLayer<T> {
    private BubblePose pending;
    private record BubblePose(GeoBone bone, Matrix4f pose, Matrix3f normal, int light, int overlay) {}

    DeniaBubbleLayer(GeoRenderer<T> renderer) { super(renderer); }

    @Override
    public void preRender(PoseStack poseStack, T entity, BakedGeoModel bakedModel,
                          RenderType renderType, MultiBufferSource buffer, VertexConsumer vertexConsumer,
                          float partialTick, int packedLight, int packedOverlay) {
        pending = null;
    }

    @Override
    public void renderForBone(PoseStack poseStack, T entity, GeoBone bone,
                              RenderType renderType, MultiBufferSource buffer, VertexConsumer vertexConsumer,
                              float partialTick, int packedLight, int packedOverlay) {
        if ("Bubble".equals(bone.getName()) && !bone.isHidden() && !bone.getCubes().isEmpty()) {
            pending = new BubblePose(bone, new Matrix4f(poseStack.last().pose()),
                    new Matrix3f(poseStack.last().normal()), packedLight, packedOverlay);
        }
    }

    @Override
    public void render(PoseStack poseStack, T entity, BakedGeoModel bakedModel,
                       RenderType renderType, MultiBufferSource buffer, VertexConsumer vertexConsumer,
                       float partialTick, int packedLight, int packedOverlay) {
        BubblePose entry = pending;
        pending = null;
        if (entry == null) return;
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutout(getTextureResource(entity)));
        poseStack.pushPose();
        poseStack.last().pose().set(entry.pose());
        poseStack.last().normal().set(entry.normal());
        for (var cube : entry.bone().getCubes()) {
            poseStack.pushPose();
            getRenderer().renderCube(poseStack, cube, consumer, entry.light(), entry.overlay(), 1, 1, 1, 1);
            poseStack.popPose();
        }
        poseStack.popPose();
    }
}
