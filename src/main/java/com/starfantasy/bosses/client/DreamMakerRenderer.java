package com.starfantasy.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.DreamMakerItem;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtils;

public final class DreamMakerRenderer extends GeoItemRenderer<DreamMakerItem> {
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/item/weapon/dream_maker.png");
    private static final RenderType OPAL_LIGHT = RenderType.eyes(TEXTURE);
    private static final String OPAL = "floating_lens";
    private final DreamMakerRibbon ribbons = new DreamMakerRibbon();
    private boolean drawingOpalLight;

    public DreamMakerRenderer() {
        super(new DefaultedItemGeoModel<>(StarFantasyBossesMod.id("dream_maker")) {
            @Override public ResourceLocation getTextureResource(DreamMakerItem item) { return TEXTURE; }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override protected RenderType getRenderType(DreamMakerItem item) { return OPAL_LIGHT; }
        });
    }

    @Override public void renderRecursively(PoseStack pose, DreamMakerItem item, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light,
            int overlay, float red, float green, float blue, float alpha) {
        boolean glow = type == OPAL_LIGHT;
        if (glow) {
            GeoBone ancestor = getGeoModel().getBone(OPAL).orElse(null);
            while (ancestor != null && ancestor != bone) ancestor = ancestor.getParent();
            if (ancestor == null || StarFantasyShaderCompat.isRenderingShaderShadowPass()) return;
        }
        var level = Minecraft.getInstance().level;
        String name = bone.getName();
        boolean opal = OPAL.equals(name);
        boolean thirdPerson = renderPerspective == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || renderPerspective == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        boolean joint = !reRender && level != null && !bone.getChildBones().isEmpty()
                && (name.startsWith("trailing_silk") || name.startsWith("folded_silk"))
                && (renderPerspective.firstPerson() || thirdPerson);
        float angle = bone.getRotY();
        boolean previousPass = drawingOpalLight;
        drawingOpalLight = glow;
        boolean oriented = thirdPerson && name.equals("staff") && StaffCastVisual.orientStaff(pose);
        if (opal && !reRender) StaffCastVisual.captureLens(pose, bone);
        if (joint) pose.pushPose();
        try {
            if (opal && level != null) bone.setRotY(angle + ((level.getGameTime() % 80) + partial) * Mth.TWO_PI / 80F);
            if (joint) {
                var rotation = ribbons.bend(currentItemStack, renderPerspective, bone, pose, level, partial);
                RenderUtils.translateToPivotPoint(pose, bone);
                pose.mulPose(rotation);
                RenderUtils.translateAwayFromPivotPoint(pose, bone);
            }
            super.renderRecursively(pose, item, bone, type, buffers, vertices, reRender, partial,
                    opal ? LightTexture.FULL_BRIGHT : light, overlay, red, green, blue, alpha);
        } finally {
            if (joint) pose.popPose();
            if (oriented) pose.popPose();
            if (opal) bone.setRotY(angle);
            drawingOpalLight = previousPass;
        }
    }

    @Override public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer vertices, int light,
            int overlay, float red, float green, float blue, float alpha) {
        if (drawingOpalLight && !OPAL.equals(bone.getName())) return;
        float strength = drawingOpalLight ? .32F : 1F;
        super.renderCubesOfBone(pose, bone, vertices, light, overlay,
                red * strength, green * strength, blue * strength, alpha);
    }
}
