package com.starfantasy.bosses.client.ruingrader;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class RuinGraderModel extends GeoModel<RuinGraderEntity> {
    private static final ResourceLocation MODEL = StarFantasyBossesMod.id("geo/entity/ruin_grader.geo.json");
    private static final ResourceLocation TEXTURE = StarFantasyBossesMod.id("textures/entity/ruin_grader.png");
    private static final ResourceLocation ANIMATIONS = StarFantasyBossesMod.id("animations/entity/ruin_grader.animation.json");

    @Override
    public ResourceLocation getModelResource(RuinGraderEntity entity) { return MODEL; }

    @Override
    public ResourceLocation getTextureResource(RuinGraderEntity entity) { return TEXTURE; }

    @Override
    public ResourceLocation getAnimationResource(RuinGraderEntity entity) { return ANIMATIONS; }
}
