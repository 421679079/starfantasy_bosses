package com.starfantasy.bosses.client.gravity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.StaffCastVisual;
import com.starfantasy.bosses.item.GravityStaffItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class GravityStaffRenderer extends GeoItemRenderer<GravityStaffItem> {
    private static final int SPIN_TICKS = 80;

    public GravityStaffRenderer() {
        super(new DefaultedItemGeoModel<GravityStaffItem>(StarFantasyBossesMod.id("gravity_staff"))
                .withAltTexture(StarFantasyBossesMod.id("weapon/gravity_staff")));
    }

    @Override public void renderRecursively(PoseStack pose, GravityStaffItem item, GeoBone bone, RenderType type,
            MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light,
            int overlay, float red, float green, float blue, float alpha) {
        boolean oriented = "staff".equals(bone.getName()) && StaffCastVisual.orientStaff(pose);
        boolean lens = "floating_lens".equals(bone.getName());
        float rest = bone.getRotY();
        try {
            if (lens) {
                var level = Minecraft.getInstance().level;
                if (level != null) bone.setRotY(rest + (level.getGameTime() % SPIN_TICKS + partial) * Mth.TWO_PI / SPIN_TICKS);
            }
            super.renderRecursively(pose, item, bone, type, buffers, vertices, reRender, partial,
                    lens ? LightTexture.FULL_BRIGHT : light, overlay, red, green, blue, alpha);
        } finally {
            if (lens) bone.setRotY(rest);
            if (oriented) pose.popPose();
        }
    }
}
