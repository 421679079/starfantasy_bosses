package com.starfantasy.bosses.item;

import com.starfantasy.bosses.client.gravity.GravityStaffRenderer;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.gravity.GravityFieldEntity;
import com.starfantasy.bosses.gravity.GravityState;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class GravityStaffItem extends ConfiguredPolearmItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GravityStaffItem(Properties properties) { super(properties, StarsteelSettings::gravityStaff); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private GravityStaffRenderer renderer;

            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new GravityStaffRenderer();
                return renderer;
            }
        });
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player.isShiftKeyDown()) {
            if (player.getY() > GravityState.MAX_Y && !GravityState.hasReversal(player)) {
                if (!level.isClientSide) player.displayClientMessage(Component.translatable("item.starfantasy_bosses.gravity_staff.height_limit"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!level.isClientSide) {
                if (GravityState.hasReversal(player)) player.removeEffect(StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get());
                else player.addEffect(new MobEffectInstance(StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get(), GravityState.REVERSAL_TICKS, 0, false, false, true));
                player.getCooldowns().addCooldown(this, GravityState.TOGGLE_COOLDOWN);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        player.startUsingItem(hand);
        if (level instanceof ServerLevel server && player.isUsingItem()) GravityFieldEntity.start(server, player, hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
        if (!entity.level().isClientSide && entity instanceof Player player) GravityFieldEntity.finish(player);
    }
    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int count) {
        if (!level.isClientSide && entity instanceof Player player) GravityFieldEntity.finish(player);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player) GravityFieldEntity.finish(player);
        return stack;
    }
    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.starfantasy_bosses.gravity_staff.field").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.starfantasy_bosses.gravity_staff.reverse").withStyle(ChatFormatting.GRAY));
    }
}
