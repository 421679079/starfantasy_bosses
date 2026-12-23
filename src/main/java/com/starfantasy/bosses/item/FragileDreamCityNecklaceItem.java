package com.starfantasy.bosses.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class FragileDreamCityNecklaceItem extends Item {
    public FragileDreamCityNecklaceItem(Properties properties) { super(properties.stacksTo(1)); }
    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withStyle(ChatFormatting.GRAY); }
    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.starfantasy_bosses.fragile_dream_city_necklace.legend").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.starfantasy_bosses.fragile_dream_city_necklace.faded").withStyle(ChatFormatting.GRAY));
    }
}
