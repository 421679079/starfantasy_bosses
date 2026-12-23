package com.starfantasy.bosses.client.figure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.block.ExostriderFigureBlockEntity;
import com.starfantasy.bosses.block.ExostriderFigureBlock;
import com.starfantasy.bosses.block.ExostriderGiantFigureBlock;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public final class ExostriderFigureRenderer extends GeoBlockRenderer<ExostriderFigureBlockEntity> {
    public ExostriderFigureRenderer(BlockEntityRendererProvider.Context context) {
        super(new ExostriderFigureModel<>());
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
        super.rotateBlock(facing, poseStack);
        var state = animatable.getBlockState();
        float scale = state.getBlock() instanceof ExostriderGiantFigureBlock statue ? ExostriderFigureModel.SCALE * statue.modelScale()
                : state.getValue(ExostriderFigureBlock.SMALL) ? ExostriderFigureModel.SMALL_SCALE : ExostriderFigureModel.SCALE;
        poseStack.scale(scale, scale, scale);
        poseStack.translate(ExostriderFigureModel.OFFSET_X, ExostriderFigureModel.OFFSET_Y, ExostriderFigureModel.OFFSET_Z);
    }
}
