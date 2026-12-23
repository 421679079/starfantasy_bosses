package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.vfx.BossDeathLight;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import net.minecraft.client.renderer.MultiBufferSource;

final class CorruptedHeroDeathLight {
    private static final int[] CORE_RED = {255, 18, 10};
    private static final int[] INNER_RED = {190, 4, 2};
    private static final int[] MID_RED = {110, 0, 0};
    private static final int[] OUTER_RED = {36, 0, 0};
    private static final double LIGHT_Y_OFFSET = 2.45D;
    private static final float LIGHT_SCALE = 1.0F;
    private static final long LIGHT_SEED = 432L;

    private CorruptedHeroDeathLight() {
    }

    static void render(CorruptedHeroEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        BossDeathLight.render(entity.getDeathAnimationTicks(), entity.getDeathAnimationDurationTicks(), partialTick,
                poseStack, buffer, LIGHT_Y_OFFSET, LIGHT_SCALE, LIGHT_SEED,
                CORE_RED, INNER_RED, MID_RED, OUTER_RED);
    }
}
