package com.starfantasy.bosses.item;

import com.starfantasy.bosses.config.ItemConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

public final class DeniaDollItem extends Item {
    public DeniaDollItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return FinalCurtainCast.start(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack) { return FinalCurtainCast.USE_TICKS; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.final_curtain").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        return FinalCurtainCast.finish(stack, level, entity, ItemConfig.deniaDollPullDamage(),
                ItemConfig.deniaDollExplosionDamage(), ItemConfig.deniaDollCooldownTicks());
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
}
