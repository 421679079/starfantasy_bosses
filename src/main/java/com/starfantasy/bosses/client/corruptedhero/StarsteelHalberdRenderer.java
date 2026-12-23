package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.StarsteelHalberdItem;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class StarsteelHalberdRenderer extends GeoItemRenderer<StarsteelHalberdItem> {
    private final MultiBufferSource.BufferSource fire = MultiBufferSource.immediate(new BufferBuilder(65536));

    public StarsteelHalberdRenderer() {
        super(new DefaultedItemGeoModel<>(StarFantasyBossesMod.id("starsteel_halberd")) {
            @Override public ResourceLocation getTextureResource(StarsteelHalberdItem item) {
                return StarFantasyBossesMod.id("textures/entity/corrupted_hero.png");
            }
        });
    }

    @Override public void renderRecursively(PoseStack pose, StarsteelHalberdItem item, GeoBone bone, RenderType type,
                                           MultiBufferSource buffers, VertexConsumer vertices, boolean reRender,
                                           float partial, int light, int overlay, float red, float green, float blue, float alpha) {
        super.renderRecursively(pose, item, bone, type, buffers, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
        var level = Minecraft.getInstance().level;
        if (level == null || reRender || !bone.getName().equals("halberd_rotation")) return;
        switch (renderPerspective) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
                if (StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
                pose.pushPose();
                pose.scale(1F / 16, 1F / 16, 1F / 16);
                float seconds = ((level.getGameTime() % 120000) + partial) / 20F;
                boolean worldProjection = Math.abs(RenderSystem.getProjectionMatrix().m33()) < 0.5F;
                if (worldProjection && (!renderPerspective.firstPerson() || StarFantasyShaderCompat.usingShaderPack())) {
                    StarFantasyTranslucentWorldRenderer.defer(pose, 0, 0, -30,
                            (restored, sorted) -> CrownlessSpearFlame.draw(restored, sorted, bone, 0, seconds, 1));
                } else {
                    if (buffers instanceof MultiBufferSource.BufferSource batch) batch.endBatch(type);
                    CrownlessSpearFlame.draw(pose, fire, bone, 0, seconds, 1);
                }
                pose.popPose();
            }
            default -> {}
        }
    }
}
