package com.starfantasy.bosses.item;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MoonFragmentItem extends Item {
    private final Supplier<MobEffect> effect;
    private final int startColor;
    private final int endColor;

    public MoonFragmentItem(Properties properties, Supplier<MobEffect> effect, int startColor, int endColor) {
        super(properties.food(new FoodProperties.Builder().nutrition(20).saturationMod(.5F).alwaysEat().build()));
        this.effect = effect;
        this.startColor = startColor;
        this.endColor = endColor;
    }

    @Override
    public Component getName(ItemStack stack) {
        return BossItemNames.gradient(super.getName(stack), startColor, endColor);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        ItemStack remaining = super.finishUsingItem(stack, level, user);
        if (!level.isClientSide) {
            user.addEffect(new MobEffectInstance(effect.get(), -1, 0, false, false, true));
        }
        return remaining;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".description").withStyle(ChatFormatting.GRAY));
    }
}
