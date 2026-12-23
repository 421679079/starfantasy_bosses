package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.bosses.block.CorruptedKingAltarBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public final class CorruptedKingAltarRenderer implements BlockEntityRenderer<CorruptedKingAltarBlockEntity> {
    private static final float[] BEAM_COLOR = {0.30F, 0.91F, 1.0F};

    public CorruptedKingAltarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CorruptedKingAltarBlockEntity altar, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        int length = altar.getBeamLength();
        if (length == 0 || altar.getLevel() == null) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(0.5D, 0.0D, 0.5D);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.translate(-0.5D, 0.0D, -0.5D);
            BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick,
                    1.0F, altar.getLevel().getGameTime(), 0, length, BEAM_COLOR, 0.16F, 0.24F);
        } finally {
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(CorruptedKingAltarBlockEntity altar) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 512;
    }

    @Override
    public boolean shouldRender(CorruptedKingAltarBlockEntity altar, Vec3 camera) {
        double dx = camera.x - (altar.getBlockPos().getX() + 0.5D);
        double dz = camera.z - (altar.getBlockPos().getZ() + 0.5D);
        return dx * dx + dz * dz < (double) getViewDistance() * getViewDistance();
    }
}
