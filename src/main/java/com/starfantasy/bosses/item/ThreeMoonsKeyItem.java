package com.starfantasy.bosses.item;

import com.starfantasy.bosses.outworld.MoonRiftEntity;
import com.starfantasy.bosses.outworld.MoonRiftShape;
import com.starfantasy.bosses.outworld.OutWorlds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ThreeMoonsKeyItem extends Item {
    public ThreeMoonsKeyItem(Properties properties) { super(properties); }

    @Override public Component getName(ItemStack stack) {
        return BossItemNames.flowingRainbow(super.getName(stack));
    }

    public static boolean canOpen(Player player) {
        return player.isAlive() && !player.isSpectator()
                && (OutWorlds.isOutWorld(player.level())
                || (player.level().dimension().equals(Level.END) && player.blockPosition().getY() == 250));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if(player.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
        if (!canOpen(player)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable(
                    "message.starfantasy_bosses.three_moons_key.location").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer
                && !MoonRiftEntity.begin(server, serverPlayer, hand)) {
            player.displayClientMessage(Component.translatable(
                    "message.starfantasy_bosses.three_moons_key.failed").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (level instanceof ServerLevel server && user instanceof ServerPlayer player && canOpen(player)) {
            MoonRiftEntity.forOwner(server, player).forEach(rift -> rift.finishCharging(player));
        }
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTicks) {
        if (level instanceof ServerLevel server && user instanceof ServerPlayer player) {
            MoonRiftEntity.forOwner(server, player).forEach(MoonRiftEntity::cancelCharging);
        }
    }

    @Override public int getUseDuration(ItemStack stack) { return MoonRiftShape.CHARGE_TICKS; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(BossItemNames.breathing(Component.translatable("tooltip.starfantasy_bosses.three_moons_key.use").withStyle(ChatFormatting.GRAY)));
        tooltip.add(BossItemNames.breathing(Component.translatable("tooltip.starfantasy_bosses.three_moons_key.return").withStyle(ChatFormatting.GRAY)));
        tooltip.add(BossItemNames.breathing(Component.translatable("tooltip.starfantasy_bosses.three_moons_key.enter").withStyle(ChatFormatting.GRAY)));
    }
}
