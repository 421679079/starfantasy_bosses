package com.starfantasy.mirrorboss.item;

import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.item.BossItemNames;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ShiningFinalityBowItem extends Item {
    private static final int USE_DURATION_TICKS = 60;
    private static final double TARGET_DISTANCE = 15.0D;

    public ShiningFinalityBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return BossItemNames.gradient(super.getName(stack), BossItemNames.YELLOW, BossItemNames.WHITE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player
                && !player.getCooldowns().isOnCooldown(this)) {
            Vec3 impact = this.findImpactPosition(serverLevel, player);
            ShiningFinalityBowStrikeManager.launch(player, impact, ItemConfig.finalityBowDamage());
            player.getCooldowns().addCooldown(this, ItemConfig.finalityBowCooldownTicks());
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
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.shining_finality_bow",
                    Component.translatable("entity.starfantasy_bosses.orbital_cannon"))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private Vec3 findImpactPosition(ServerLevel level, ServerPlayer player) {
        Vec3 forward = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
        if (forward.lengthSqr() < 1.0E-4D) {
            double yawRadians = Math.toRadians(player.getYRot());
            forward = new Vec3(-Math.sin(yawRadians), 0.0D, Math.cos(yawRadians));
        }
        forward = forward.normalize();
        Vec3 target = player.position().add(forward.scale(TARGET_DISTANCE));
        BlockPos heightPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.containing(target.x, player.getY(), target.z));
        return Vec3.atBottomCenterOf(heightPos);
    }
}
