package com.starfantasy.bosses.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;

public final class MilkTeaItem extends Item {
    public MilkTeaItem() {
        super(new Properties().food(new FoodProperties.Builder().nutrition(1).saturationMod(2.5F)
                .alwaysEat().effect(() -> new MobEffectInstance(MobEffects.LUCK, 1200, 0), 1).build()));
    }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }
}
