package com.starfantasy.bosses.client.figure;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

public final class ExostriderFigureModel<T extends GeoAnimatable> extends GeoModel<T> {
    public static final float SCALE = 0.927953F;
    public static final float SMALL_SCALE = SCALE / 2.635824F;
    public static final double OFFSET_X = -0.100252;
    public static final double OFFSET_Y = 0.044905;
    public static final double OFFSET_Z = 0.202182;

    @Override
    public ResourceLocation getModelResource(T figure) { return StarFantasyBossesMod.id("geo/block/exostrider_upperbody.geo.json"); }

    @Override
    public ResourceLocation getTextureResource(T figure) { return StarFantasyBossesMod.id("textures/block/exostrider_upperbody.png"); }

    @Override
    public ResourceLocation getAnimationResource(T figure) { return StarFantasyBossesMod.id("animations/block/exostrider_upperbody.animation.json"); }
}
