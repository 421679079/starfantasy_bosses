package com.starfantasy.bosses.client.denia;

import com.starfantasy.library.vfx.api.LongHandAttack;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

final class DeniaLongHandModel extends GeoModel<DeniaLongHandAnimatable> {
    @Override
    public ResourceLocation getModelResource(DeniaLongHandAnimatable animatable) {
        return LongHandAttack.MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(DeniaLongHandAnimatable animatable) {
        return LongHandAttack.TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DeniaLongHandAnimatable animatable) {
        return LongHandAttack.ANIMATIONS;
    }
}
