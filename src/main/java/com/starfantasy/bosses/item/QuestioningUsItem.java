package com.starfantasy.bosses.item;

import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class QuestioningUsItem extends BossSummonItem {
    private static final int USE_DURATION_TICKS = 40;
    private static final int ALTAR_HORIZONTAL_RADIUS = 8;
    private static final int ALTAR_VERTICAL_RADIUS = 4;
    private static final double EXISTING_BOSS_CHECK_RADIUS = 48.0D;
    private static final Component NO_ALTAR_MESSAGE =
            Component.translatable("message.starfantasy_bosses.questioning_us.no_altar",
                    Component.translatable("block.starfantasy_bosses.illusory_birth_altar")).withStyle(ChatFormatting.RED);
    private static final Component EXISTING_BOSS_MESSAGE =
            Component.translatable("message.starfantasy_bosses.questioning_us.boss_present",
                    Component.translatable("entity.starfantasy_bosses.denia")).withStyle(ChatFormatting.RED);

    public QuestioningUsItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return BossItemNames.gradient(super.getName(stack), BossItemNames.WHITE, BossItemNames.BLUE, BossItemNames.RED);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player
                && !player.getCooldowns().isOnCooldown(this)) {
            BlockPos altar = this.findNearbyAltar(serverLevel, player.blockPosition());
            if (altar == null) {
                player.displayClientMessage(NO_ALTAR_MESSAGE, true);
                return stack;
            }
            if (this.hasNearbyDenia(serverLevel, player)) {
                player.displayClientMessage(EXISTING_BOSS_MESSAGE, true);
                return stack;
            }
            if (this.spawnSummon(serverLevel, player, altar)) {
                player.getCooldowns().addCooldown(this, SUMMON_COOLDOWN_TICKS);
            }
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
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.questioning_us.use",
                    Component.translatable("block.starfantasy_bosses.illusory_birth_altar"),
                    Component.translatable("entity.starfantasy_bosses.denia"))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.questioning_us.smithing").withStyle(ChatFormatting.GRAY));
    }

    private BlockPos findNearbyAltar(ServerLevel level, BlockPos origin) {
        BlockPos min = origin.offset(-ALTAR_HORIZONTAL_RADIUS, -ALTAR_VERTICAL_RADIUS, -ALTAR_HORIZONTAL_RADIUS);
        BlockPos max = origin.offset(ALTAR_HORIZONTAL_RADIUS, ALTAR_VERTICAL_RADIUS, ALTAR_HORIZONTAL_RADIUS);
        return BlockPos.betweenClosedStream(min, max)
                .map(BlockPos::immutable)
                .filter(pos -> level.getBlockState(pos).is(StarFantasyBossBlockRegistry.ILLUSORY_BIRTH_ALTAR.get()))
                .min(Comparator.comparingDouble(pos -> pos.distSqr(origin)))
                .orElse(null);
    }

    private boolean hasNearbyDenia(ServerLevel level, ServerPlayer player) {
        AABB searchBox = player.getBoundingBox().inflate(EXISTING_BOSS_CHECK_RADIUS);
        return !level.getEntitiesOfClass(DeniaEntity.class, searchBox,
                denia -> denia.isAlive() && !denia.isRemoved()).isEmpty();
    }

    private boolean spawnSummon(ServerLevel level, ServerPlayer player, BlockPos altar) {
        DeniaEntity boss = StarFantasyBossEntityRegistry.DENIA.get().create(level);
        if (boss == null) {
            return false;
        }

        Vec3 spawn = Vec3.atBottomCenterOf(altar.above());
        boss.moveTo(spawn.x, spawn.y, spawn.z, player.getYRot(), 0.0F);
        boss.finalizeSpawn(
                level,
                level.getCurrentDifficultyAt(altar),
                MobSpawnType.MOB_SUMMONED,
                null,
                null
        );
        boss.beginAltarSummonIntro(player, altar);
        return level.addFreshEntity(boss);
    }
}
