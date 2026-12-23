package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.vfx.client.StarFantasyStarArrowVisualRenderer;
import com.starfantasy.mirrorboss.entity.effect.MirrorBossStarArrowEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;

public class MirrorBossStarArrowRenderer extends EntityRenderer<MirrorBossStarArrowEntity> {
    public MirrorBossStarArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MirrorBossStarArrowEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.isExploded()) {
            renderLingeringTrail(entity, partialTick, poseStack, buffer);
        } else {
            StarFantasyStarArrowVisualRenderer.renderAtEntityOrigin(entity, entity, partialTick, poseStack, buffer,
                    Minecraft.getInstance().gameRenderer.getMainCamera());
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(MirrorBossStarArrowEntity entity) {
        return StarFantasyStarArrowVisualRenderer.starTexture();
    }

    private static void renderLingeringTrail(MirrorBossStarArrowEntity entity, float partialTick,
                                             PoseStack poseStack, MultiBufferSource buffer) {
        float remaining = Mth.clamp((MirrorBossStarArrowEntity.EXPLOSION_TRAIL_TICKS
                - entity.getExplosionTrailAge() - partialTick) / MirrorBossStarArrowEntity.EXPLOSION_TRAIL_TICKS, 0, 1);
        if (remaining <= 0) return;
        Vec3 origin = new Vec3(Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()), Mth.lerp(partialTick, entity.zOld, entity.getZ()));
        List<Vec3> localTrail = new ArrayList<>(entity.starFantasyStarArrowTrailCount());
        for (int i = 0; i < entity.starFantasyStarArrowTrailCount(); i++) {
            localTrail.add(entity.starFantasyStarArrowTrailPoint(i).subtract(origin));
        }
        int color = entity.getColor();
        StarFantasyStarArrowVisualRenderer.renderWorldTrail(localTrail, poseStack, buffer,
                ((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F,
                .52F * remaining, Math.max(.24F, entity.getVisualScale() * .55F));
    }

    public static void clearClientState() {
    }
}
