package com.starfantasy.bosses.client.corruptedhero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.item.StarsteelArmorItem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public final class StarsteelArmorRenderer extends GeoArmorRenderer<StarsteelArmorItem> {
    public StarsteelArmorRenderer() {
        super(new DefaultedItemGeoModel<StarsteelArmorItem>(StarFantasyBossesMod.id("armor/starsteel_armor")));
    }

    @Override
    public void renderRecursively(PoseStack pose, StarsteelArmorItem item, GeoBone bone,
                                  RenderType type, MultiBufferSource buffers, VertexConsumer vertices,
                                  boolean reRender, float partialTick, int light, int overlay,
                                  float red, float green, float blue, float alpha) {
        if (bone.getName().equals("visor_eyes")) light = LightTexture.FULL_BRIGHT;
        super.renderRecursively(pose, item, bone, type, buffers, vertices, reRender, partialTick,
                light, overlay, red, green, blue, alpha);
    }

}
