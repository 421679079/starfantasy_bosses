package com.starfantasy.bosses.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public final class MoonBlessingEffect extends MobEffect {
    public MoonBlessingEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }

    @Override
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        return modifier.getAmount();
    }
}
