package com.starfantasy.bosses.client.denia;

import com.starfantasy.library.vfx.api.LongHandAttack;
import com.starfantasy.bosses.entity.denia.DeniaFinalArtLongHandEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class DeniaFinalArtLongHandModel extends GeoModel<DeniaFinalArtLongHandEntity> {
    @Override
    public ResourceLocation getModelResource(DeniaFinalArtLongHandEntity entity) {
        return LongHandAttack.MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(DeniaFinalArtLongHandEntity entity) {
        return LongHandAttack.TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DeniaFinalArtLongHandEntity entity) {
        return LongHandAttack.ANIMATIONS;
    }
}
