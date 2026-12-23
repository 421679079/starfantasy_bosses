package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.StarsteelCastEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class StarsteelCastRenderer extends GeoEntityRenderer<StarsteelCastEntity> {
    private static final ResourceLocation HERO = StarFantasyBossesMod.id("geo/entity/corrupted_hero.geo.json");
    private static final ResourceLocation ECHO = StarFantasyBossesMod.id("geo/entity/corrupted_hero_sk4_echo.geo.json");
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/entity/corrupted_hero.png");
    private static final ResourceLocation ANIMATION = StarFantasyBossesMod.id("animations/entity/corrupted_hero.animation.json");

    public StarsteelCastRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override public ResourceLocation getModelResource(StarsteelCastEntity cast) { return cast.echo() ? ECHO : HERO; }
            @Override public ResourceLocation getTextureResource(StarsteelCastEntity cast) { return TEXTURE; }
            @Override public ResourceLocation getAnimationResource(StarsteelCastEntity cast) { return ANIMATION; }
        });
        shadowRadius = 0;
    }

    @Override public RenderType getRenderType(StarsteelCastEntity cast, ResourceLocation texture,
            MultiBufferSource buffers, float partial) { return RenderType.entityTranslucent(texture); }

    @Override public void render(StarsteelCastEntity cast, float yaw, float partial, PoseStack poses,
                                 MultiBufferSource buffers, int light) {
        poses.pushPose();
        if (!cast.echo()) poses.scale(.56F, .56F, .56F);
        super.render(cast, yaw, partial, poses, buffers, light);
        poses.popPose();
    }

    @Override protected void applyRotations(StarsteelCastEntity cast, PoseStack poses, float age,
                                            float rotationYaw, float partial) {
        float yaw = cast.echo() ? cast.echoYaw() : net.minecraft.util.Mth.rotLerp(partial, cast.yRotO, cast.getYRot());
        super.applyRotations(cast, poses, age, yaw, partial);
    }

    @Override public void renderRecursively(PoseStack poses, StarsteelCastEntity cast, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean rerender, float partial, int light, int overlay,
            float red, float green, float blue, float alpha) {
        if (!cast.echo()) {
            String name = bone.getName();
            if (!(name.equals("fallen_champion") || name.equals("body_root") || name.equals("vfx") || name.startsWith("rage"))) return;
            light = LightTexture.FULL_BRIGHT;
        } else if (bone.getParent() == null) {
            alpha *= cast.echoAlpha(partial);
        }
        super.renderRecursively(poses, cast, bone, type, buffers, vertices, rerender, partial, light, overlay, red, green, blue, alpha);
    }
}
