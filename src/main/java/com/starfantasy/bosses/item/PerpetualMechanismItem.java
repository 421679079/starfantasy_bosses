package com.starfantasy.bosses.item;

import com.starfantasy.bosses.block.RuinGraderAltarBlock;
import com.starfantasy.bosses.entity.ruingrader.RuinGraderEntity;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PerpetualMechanismItem extends BossSummonItem {
    private static final int CONFIRM_TICKS = 100;
    private static final int SEARCH_RADIUS = 64;
    private record Confirmation(ResourceKey<Level> dimension, BlockPos origin, long tick) {}
    private final Map<ServerPlayer, Confirmation> confirmations = new WeakHashMap<>();

    public PerpetualMechanismItem(Properties properties) { super(properties); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.perpetual_mechanism.use",
                StarFantasyBossBlockRegistry.RUIN_GRADER_ALTAR.get().getName(),
                StarFantasyBossEntityRegistry.RUIN_GRADER.get().getDescription()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public int getUseDuration(ItemStack stack) { return 72000; }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RuinGraderAltarBlock altar) || context.getPlayer() == null) return InteractionResult.PASS;
        if (context.getPlayer().isUsingItem()) return InteractionResult.CONSUME;
        context.getPlayer().startUsingItem(context.getHand());
        if (!(level instanceof ServerLevel server) || !(context.getPlayer() instanceof ServerPlayer player))
            return InteractionResult.SUCCESS;
        BlockPos origin = RuinGraderAltarBlock.origin(state, pos);
        if (!altar.complete(server, origin, state)) {
            confirmations.remove(player);
            return InteractionResult.CONSUME;
        }
        Vec3 center = new Vec3(origin.getX() + 1.0, origin.getY() + 1.0, origin.getZ() + 1.0);
        var type = StarFantasyBossEntityRegistry.RUIN_GRADER.get();
        if (!server.getEntitiesOfClass(RuinGraderEntity.class, new AABB(center, center).inflate(SEARCH_RADIUS),
                boss -> !boss.isRemoved() && boss.distanceToSqr(center) <= SEARCH_RADIUS * SEARCH_RADIUS).isEmpty()) {
            confirmations.remove(player);
            player.displayClientMessage(Component.translatable("message.starfantasy_bosses.ruin_grader_altar.present", type.getDescription()), true);
            return InteractionResult.CONSUME;
        }
        long now = server.getGameTime();
        var first = confirmations.get(player);
        if (first == null || !first.dimension().equals(server.dimension()) || !first.origin().equals(origin)
                || now < first.tick() || now - first.tick() > CONFIRM_TICKS) {
            confirmations.put(player, new Confirmation(server.dimension(), origin, now));
            player.displayClientMessage(Component.translatable("message.starfantasy_bosses.ruin_grader_altar.confirm", type.getDescription()), true);
            return InteractionResult.CONSUME;
        }
        if (now == first.tick()) return InteractionResult.CONSUME;
        confirmations.remove(player);
        RuinGraderEntity boss = type.create(server);
        if (boss != null) {
            float yaw = state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
            boss.moveTo(center.x, center.y, center.z, yaw, 0);
            boss.finalizeSpawn(server, server.getCurrentDifficultyAt(origin), MobSpawnType.MOB_SUMMONED, null, null);
            boss.beginMaterialization();
            if (server.addFreshEntity(boss)) {
                server.playSound(null, center.x, center.y, center.z, StarFantasyBossSoundRegistry.GRADER_SPIN_START.get(),
                        SoundSource.PLAYERS, RuinGraderEntity.SOUND_VOLUME, 1.0F);
                player.displayClientMessage(Component.empty(), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}
