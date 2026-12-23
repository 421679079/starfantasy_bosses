package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.entity.ThrownThrenodianLance;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ThrownThrenodianLanceRenderer extends EntityRenderer<ThrownThrenodianLance> {
    private static final float MODEL_SCALE = .76F;
    private static final float TIP_INSET = .16F;
    private static final int BEAM_COUNT = 12;
    private static final float GOLDEN_ANGLE = 137.50776F;
    private final ItemRenderer items;
    private final ItemStack lance = StarFantasyBossItemRegistry.THRENODIAN_LANCE.get().getDefaultInstance();

    public ThrownThrenodianLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override public Vec3 getRenderOffset(ThrownThrenodianLance entity, float partial) {
        return entity.attachedRenderOffset(partial);
    }

    @Override public void render(ThrownThrenodianLance entity, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        float lanceYaw = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(90 - lanceYaw));
        pose.mulPose(Axis.ZP.rotationDegrees(pitch));
        pose.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
        pose.translate(49.075 / 16 - TIP_INSET, 0, 0);
        items.renderStatic(lance, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                entity.level(), entity.getId());
        pose.popPose();
        long embeddedAt = entity.embeddedAt();
        if (embeddedAt >= 0 && !StarFantasyShaderCompat.isRenderingShaderShadowPass()) {
            double age = entity.level().getGameTime() - embeddedAt + partial;
            float progress = Mth.clamp((float)age / ThrownThrenodianLance.EMBEDDED_TICKS, 0F, 1F);
            Vec3 tip = Vec3.directionFromRotation(pitch, lanceYaw).scale(TIP_INSET * MODEL_SCALE);
            pose.pushPose();
            pose.translate(tip.x, tip.y, tip.z);
            StarFantasyTranslucentWorldRenderer.defer(pose, (restored, sorted) ->
                    drawBeams(restored, sorted, progress));
            pose.popPose();
        }
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    private static void drawBeams(PoseStack pose, MultiBufferSource buffers, float progress) {
        float length = ThrownThrenodianLance.BEAM_LENGTH * (1F - progress);
        if (length <= 0) return;
        var out = buffers.getBuffer(StarFantasyBossEffectRenderTypes.translucentBeam());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(150F * progress));
        pose.mulPose(Axis.XP.rotationDegrees(24F));
        pose.scale(length, length, length);
        for (int beam = 0; beam < BEAM_COUNT; beam++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(beam * GOLDEN_ANGLE));
            pose.mulPose(Axis.ZP.rotation((float)Math.acos(1 - 2 * (beam + .5) / BEAM_COUNT)));
            var matrix = pose.last().pose();
            for (int side = 0; side < 3; side++) {
                float a = side * Mth.TWO_PI / 3, b = (side + 1) * Mth.TWO_PI / 3;
                out.vertex(matrix, 0, 0, 0).color(255, 35, 22, 255).endVertex();
                out.vertex(matrix, Mth.cos(a) * .1F, 1, Mth.sin(a) * .1F).color(210, 0, 0, 0).endVertex();
                out.vertex(matrix, Mth.cos(b) * .1F, 1, Mth.sin(b) * .1F).color(210, 0, 0, 0).endVertex();
                out.vertex(matrix, 0, 0, 0).color(255, 35, 22, 255).endVertex();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    @Override public ResourceLocation getTextureLocation(ThrownThrenodianLance entity) { return InventoryMenu.BLOCK_ATLAS; }
}
