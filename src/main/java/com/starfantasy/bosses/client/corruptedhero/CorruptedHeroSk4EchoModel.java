package com.starfantasy.bosses.client.corruptedhero;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroSk4EchoEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CorruptedHeroSk4EchoModel extends GeoModel<CorruptedHeroSk4EchoEntity> {
    @Override
    public ResourceLocation getModelResource(CorruptedHeroSk4EchoEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/corrupted_hero_sk4_echo.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CorruptedHeroSk4EchoEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/corrupted_hero.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CorruptedHeroSk4EchoEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/corrupted_hero.animation.json");
    }
}
