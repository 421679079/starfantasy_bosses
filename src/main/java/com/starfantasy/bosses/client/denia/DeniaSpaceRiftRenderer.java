package com.starfantasy.bosses.client.denia;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.denia.DeniaSpaceRiftEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class DeniaSpaceRiftRenderer extends EntityRenderer<DeniaSpaceRiftEntity> {
    public DeniaSpaceRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(DeniaSpaceRiftEntity entity) {
        return StarFantasyBossesMod.id("textures/effect/energy_wall_body.png");
    }
}
