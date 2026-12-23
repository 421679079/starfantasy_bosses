package com.starfantasy.bosses.item;

import com.starfantasy.bosses.entity.voidworm.VoidWormSummoning;
import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import com.starfantasy.bosses.outworld.OutWorlds;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class VoidMatterFragmentItem extends BossSummonItem {
    private record Start(Level level, Vec3 origin, Vec3 forward) {}
    private final Map<Player, Start> starts = new WeakHashMap<>();
    public VoidMatterFragmentItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (!OutWorlds.isOutWorld(level)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable(
                    "message.starfantasy_bosses.void_worm.out_world_only",
                    Component.translatable("biome.starfantasy_bosses.out_world")).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server) {
            starts.put(player, new Start(level, player.position(), Vec3.directionFromRotation(0, player.getYRot())));
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (level instanceof ServerLevel server && user instanceof ServerPlayer player) {
            Start start = starts.remove(player);
            if (start != null && start.level() == level && OutWorlds.isOutWorld(level)) {
                if (VoidWormSummoning.blocked(server)) {
                    player.displayClientMessage(VoidWormSummoning.wormBlockedMessage(server).copy().withStyle(ChatFormatting.RED), true);
                } else if (VoidWormSummoning.start(server, player, start.origin(), start.forward())) {
                    player.getCooldowns().addCooldown(this, VoidWormTuning.SUMMON_COOLDOWN);
                }
            }
        }
        return stack;
    }
    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!level.isClientSide && user instanceof Player player) starts.remove(player);
    }
    @Override public int getUseDuration(ItemStack stack) { return 40; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.void_matter_fragment",
                Component.translatable("biome.starfantasy_bosses.out_world"),
                Component.translatable("entity.starfantasy_bosses.void_worm")).withStyle(ChatFormatting.GRAY));
    }
}
