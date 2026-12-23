package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.client.StarFantasyBossEffectRenderTypes;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class DeniaHaloGlowLayer<T extends Entity & GeoAnimatable> extends GeoRenderLayer<T> {
    private final List<HaloPose> pending = new ArrayList<>();
    private record HaloPose(GeoBone bone, Matrix4f pose, Matrix3f normal) {}

    DeniaHaloGlowLayer(GeoRenderer<T> renderer) { super(renderer); }

    @Override
    public void preRender(PoseStack poseStack, T entity, BakedGeoModel bakedModel,
                          RenderType renderType, MultiBufferSource buffer, VertexConsumer vertexConsumer,
                          float partialTick, int packedLight, int packedOverlay) {
        pending.clear();
    }

    @Override
    public void renderForBone(PoseStack poseStack, T entity, GeoBone bone,
                              RenderType renderType, MultiBufferSource buffer,
                              VertexConsumer vertexConsumer, float partialTick,
                              int packedLight, int packedOverlay) {
        if (bone.getName().startsWith("ysmGlow_Halo") && !bone.isHidden() && !bone.getCubes().isEmpty()) {
            pending.add(new HaloPose(bone, new Matrix4f(poseStack.last().pose()),
                    new Matrix3f(poseStack.last().normal())));
        }
    }

    @Override
    public void render(PoseStack poseStack, T entity, BakedGeoModel bakedModel,
                       RenderType renderType, MultiBufferSource buffer, VertexConsumer vertexConsumer,
                       float partialTick, int packedLight, int packedOverlay) {
        if (pending.isEmpty()) return;
        VertexConsumer glow = buffer.getBuffer(StarFantasyBossEffectRenderTypes.deniaHalo());
        for (HaloPose entry : pending) {
            poseStack.pushPose();
            poseStack.last().pose().set(entry.pose());
            poseStack.last().normal().set(entry.normal());
            for (var cube : entry.bone().getCubes()) {
                poseStack.pushPose();
                getRenderer().renderCube(poseStack, cube, glow, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
                poseStack.popPose();
            }
            poseStack.popPose();
        }
        pending.clear();
    }
}
