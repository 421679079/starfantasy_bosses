package com.starfantasy.bosses.client.corruptedhero;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroRageImpactEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CorruptedHeroRageImpactModel extends GeoModel<CorruptedHeroRageImpactEntity> {
    @Override
    public ResourceLocation getModelResource(CorruptedHeroRageImpactEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/corrupted_hero_rage_impact.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CorruptedHeroRageImpactEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/corrupted_hero_rage_impact.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CorruptedHeroRageImpactEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/corrupted_hero_rage_impact.animation.json");
    }
}
