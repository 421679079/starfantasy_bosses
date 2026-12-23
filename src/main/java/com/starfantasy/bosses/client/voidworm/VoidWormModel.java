package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.entity.voidworm.VoidWormEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class VoidWormModel extends GeoModel<VoidWormEntity> {
    @Override public ResourceLocation getModelResource(VoidWormEntity entity) {
        return StarFantasyBossesMod.id("geo/entity/void_worm/" + (entity.isHead() ? "xudan_head" : entity.isTail() ? "xudan_tail" : "xudan_body_side_plates") + ".geo.json");
    }
    @Override public ResourceLocation getTextureResource(VoidWormEntity entity) {
        return StarFantasyBossesMod.id("textures/entity/void_worm/xudan_atlas.png");
    }
    @Override public ResourceLocation getAnimationResource(VoidWormEntity entity) {
        return StarFantasyBossesMod.id("animations/entity/void_worm/xudan_head.animation.json");
    }
}
