package com.starfantasy.bosses.client.denia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.vfx.BossDeathLight;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import net.minecraft.client.renderer.MultiBufferSource;

final class DeniaDeathLight {
    private static final int[] CORE_BLUE = new int[]{210, 248, 255};
    private static final int[] INNER_BLUE = new int[]{76, 184, 255};
    private static final int[] MID_BLUE = new int[]{24, 92, 224};
    private static final int[] OUTER_BLUE = new int[]{2, 24, 88};
    private static final double LIGHT_Y_OFFSET = 1.2D;
    private static final float LIGHT_SCALE = 0.85F;
    private static final long LIGHT_SEED = 731L;

    private DeniaDeathLight() {
    }

    static void render(DeniaEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        if (!entity.isPlayingDeathAnimation() || entity.isDevourDeath()) {
            return;
        }

        BossDeathLight.render(entity.getDeathAnimationTicks(), entity.getDeathAnimationDurationTicks(), partialTick,
                poseStack, buffer, LIGHT_Y_OFFSET, LIGHT_SCALE, LIGHT_SEED,
                CORE_BLUE, INNER_BLUE, MID_BLUE, OUTER_BLUE);
    }
}
