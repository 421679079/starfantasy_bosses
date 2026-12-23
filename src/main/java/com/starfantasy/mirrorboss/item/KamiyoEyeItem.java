package com.starfantasy.mirrorboss.item;

import com.starfantasy.bosses.item.BossSummonItem;
import com.starfantasy.bosses.item.BossItemNames;
import com.starfantasy.mirrorboss.compat.MirrorBossSkyBridge;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import com.starfantasy.mirrorboss.entity.MirrorBossSummonSequence;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class KamiyoEyeItem extends BossSummonItem {
    private static final int USE_DURATION_TICKS = 40;
    private static final int SUMMON_DISTANCE = 4;
    private static final int SAFE_Y_SCAN_UP = 2;
    private static final int SAFE_Y_SCAN_DOWN = 4;

    public KamiyoEyeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return BossItemNames.flowingRainbow(super.getName(stack));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel server && com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.hasVoidWorm(server)) {
            player.displayClientMessage(com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.blockedMessage().copy().withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (cannotUseOutsideOutWorld(level)) {
            if (!level.isClientSide) {
                player.displayClientMessage(outWorldOnlyMessage().withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player
                && !player.getCooldowns().isOnCooldown(this)) {
            if (cannotUseOutsideOutWorld(serverLevel)) {
                player.displayClientMessage(outWorldOnlyMessage().withStyle(ChatFormatting.RED), true);
                return stack;
            }
            BlockPos chairPos = this.findSummonChairPos(serverLevel, player);
            if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
                player.displayClientMessage(noResponseMessage(stack), true);
                return stack;
            }
            if (com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.hasVoidWorm(serverLevel)) {
                player.displayClientMessage(com.starfantasy.bosses.entity.voidworm.VoidWormSummoning.blockedMessage().copy().withStyle(ChatFormatting.RED), true);
                return stack;
            }
            if (MirrorBossSummonSequence.hasActiveOrPendingMirrorBoss(serverLevel)) {
                player.displayClientMessage(mirrorBossPresenceMessage().withStyle(ChatFormatting.RED), true);
                return stack;
            }

            Direction facing = player.getDirection();
            MirrorBossSummonSequence.start(serverLevel, player, chairPos, facing);
            player.getCooldowns().addCooldown(this, SUMMON_COOLDOWN_TICKS);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(BossItemNames.breathing(outWorldEntryMessage().withStyle(ChatFormatting.GRAY)));
        tooltip.add(BossItemNames.breathing(Component.translatable("tooltip.starfantasy_bosses.kamiyo_eye.line1",
                Component.translatable("entity.starfantasy_bosses.mirror_boss"),
                Component.translatable("biome.starfantasy_bosses.out_world")).withStyle(ChatFormatting.GRAY)));
    }

    private static Component noResponseMessage(ItemStack stack) {
        return Component.translatable("message.starfantasy_bosses.kamiyo_eye.no_response", stack.getHoverName())
                .withStyle(ChatFormatting.RED);
    }

    private static MutableComponent mirrorBossPresenceMessage() {
        return Component.translatable("message.starfantasy_bosses.kamiyo_eye.boss_present",
                    Component.translatable("item.starfantasy_bosses.kamiyo_eye"),
                    Component.translatable("entity.starfantasy_bosses.mirror_boss"));
    }

    private static boolean cannotUseOutsideOutWorld(Level level) {
        return !MirrorBossSkyBridge.isOutWorld(level);
    }

    private static MutableComponent outWorldOnlyMessage() {
        return Component.translatable("message.starfantasy_bosses.kamiyo_eye.out_world_only",
                Component.translatable("biome.starfantasy_bosses.out_world"));
    }

    private static MutableComponent outWorldEntryMessage() {
        return Component.translatable("message.starfantasy_bosses.kamiyo_eye.out_world_entry",
                Component.translatable("biome.starfantasy_bosses.out_world"));
    }

    private BlockPos findSummonChairPos(ServerLevel level, ServerPlayer player) {
        Direction forward = player.getDirection();
        BlockPos base = player.blockPosition().relative(forward, SUMMON_DISTANCE);
        for (int dy = SAFE_Y_SCAN_UP; dy >= -SAFE_Y_SCAN_DOWN; dy--) {
            BlockPos candidate = new BlockPos(base.getX(), player.getBlockY() + dy, base.getZ());
            if (this.isSafeChairPos(level, candidate)) {
                return candidate;
            }
        }
        return base;
    }

    private boolean isSafeChairPos(ServerLevel level, BlockPos pos) {
        return level.getWorldBorder().isWithinBounds(pos)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos.above()).isAir()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
}
