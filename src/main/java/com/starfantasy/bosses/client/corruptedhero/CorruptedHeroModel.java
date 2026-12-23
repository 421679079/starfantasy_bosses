package com.starfantasy.bosses.client.corruptedhero;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CorruptedHeroModel extends GeoModel<CorruptedHeroEntity> {
    @Override
    public ResourceLocation getModelResource(CorruptedHeroEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/corrupted_hero.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CorruptedHeroEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/corrupted_hero.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CorruptedHeroEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/corrupted_hero.animation.json");
    }
}
