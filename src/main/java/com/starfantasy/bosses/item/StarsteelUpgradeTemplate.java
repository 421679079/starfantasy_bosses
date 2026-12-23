package com.starfantasy.bosses.item;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SmithingTemplateItem;

public final class StarsteelUpgradeTemplate extends SmithingTemplateItem {
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.starfantasy_bosses.starsteel_upgrade_smithing_template.use").withStyle(ChatFormatting.GRAY));
    }

    public StarsteelUpgradeTemplate() {
        super(text("applies_to"), text("ingredients"), text("upgrade"), text("base_slot"), text("addition_slot"),
                List.of(icon("armor_slot_helmet"), icon("armor_slot_chestplate"), icon("armor_slot_leggings"), icon("armor_slot_boots")),
                List.of(icon("slot_ingot")));
    }

    private static Component text(String key) { return Component.translatable("smithing.starfantasy_bosses.starsteel." + key); }
    private static ResourceLocation icon(String id) { return new ResourceLocation("minecraft", "item/empty_" + id); }
    @Override public String getDescriptionId() { return "item.starfantasy_bosses.starsteel_upgrade_smithing_template"; }
}
