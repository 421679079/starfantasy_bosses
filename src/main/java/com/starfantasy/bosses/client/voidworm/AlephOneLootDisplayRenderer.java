package com.starfantasy.bosses.client.voidworm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.StarFantasyLibraryMod;
import com.starfantasy.bosses.entity.voidworm.AlephOneLootDisplayEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class AlephOneLootDisplayRenderer extends EntityRenderer<AlephOneLootDisplayEntity> {
    private static final ResourceLocation[] FRAMES = new ResourceLocation[20];
    static {
        for (int i = 0; i < FRAMES.length; i++) FRAMES[i] = StarFantasyLibraryMod.id(
                String.format(java.util.Locale.ROOT, "textures/effect/aleph1/aleph1_%02d.png", i + 1));
    }
    public AlephOneLootDisplayRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }
    @Override public void render(AlephOneLootDisplayEntity entity, float yaw, float partial,
                                 PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, AlephOneLootDisplayEntity.DISPLAY_SCALE / 2, 0);
        pose.scale(AlephOneLootDisplayEntity.DISPLAY_SCALE, AlephOneLootDisplayEntity.DISPLAY_SCALE, 1);
        VoidWormEffectRenderer.texturedQuad(pose, buffers, getTextureLocation(entity), .5F, 1);
        pose.popPose();
    }
    @Override public ResourceLocation getTextureLocation(AlephOneLootDisplayEntity entity) {
        return FRAMES[entity.previewFrame()];
    }
}
