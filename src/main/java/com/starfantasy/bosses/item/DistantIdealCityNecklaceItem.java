package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.entity.voidworm.DistantIdealCityProtection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class DistantIdealCityNecklaceItem extends Item {
    private static final String OWNER = "IdealCityOwner", OWNER_NAME = "IdealCityOwnerName";
    private static final int CLIENT_USE_DURATION = 72000;
    private final Map<ServerPlayer, Charge> charges = new WeakHashMap<>();

    public DistantIdealCityNecklaceItem(Properties properties) { super(properties.stacksTo(1).fireResistant()); }

    public static @Nullable UUID ownerId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
    }

    public static boolean isOwner(ItemStack stack, ServerPlayer player) { return player.getUUID().equals(ownerId(stack)); }

    public static boolean bindOwnerIfAbsent(ItemStack stack, ServerPlayer player) {
        UUID owner = ownerId(stack);
        if (owner != null && !owner.equals(player.getUUID())) return false;
        CompoundTag tag = stack.getOrCreateTag();
        if (owner == null) tag.putUUID(OWNER, player.getUUID());
        tag.putString(OWNER_NAME, player.getGameProfile().getName());
        return true;
    }

    @Override public Component getName(ItemStack stack) { return BossItemNames.idealCity(super.getName(stack)); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer serverPlayer) {
            bindOwnerIfAbsent(stack, serverPlayer);
            charges.put(serverPlayer, new Charge(level, stack, ItemConfig.idealCityNecklaceChargeTicks()));
        }
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer serverPlayer && !player.isUsingItem()) charges.remove(serverPlayer);
        return InteractionResultHolder.consume(stack);
    }

    @SubscribeEvent public static void chargeDuration(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getItem().getItem() instanceof DistantIdealCityNecklaceItem item) {
            Charge charge = item.charges.get(player);
            if (charge != null && charge.level == player.level() && charge.stack == event.getItem())
                event.setDuration(charge.requiredTicks);
        }
    }

    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingTicks) {
        if (user instanceof ServerPlayer player) {
            Charge charge = charges.get(player);
            if (charge != null && charge.level == level && charge.stack == stack) charge.elapsedTicks++;
        }
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            Charge charge = charges.remove(player);
            if (charge != null && charge.level == level && charge.stack == stack
                    && charge.elapsedTicks >= charge.requiredTicks && player.isAlive() && !player.isSpectator()
                    && isOwner(stack, player) && !player.getCooldowns().isOnCooldown(this)
                    && DistantIdealCityProtection.activate(player, ItemConfig.idealCityNecklaceDurationTicks())) {
                player.getCooldowns().addCooldown(this, ItemConfig.idealCityNecklaceCooldownTicks());
            }
        }
        return stack;
    }

    @Override public void onStopUsing(ItemStack stack, LivingEntity user, int remainingTicks) {
        if (user instanceof ServerPlayer player) charges.remove(player);
    }
    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTicks) {
        if (user instanceof ServerPlayer player) charges.remove(player);
    }
    @Override public int getUseDuration(ItemStack stack) { return CLIENT_USE_DURATION; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() == this && newStack.getItem() == this
                && (ownerId(oldStack) == null || Objects.equals(ownerId(oldStack), ownerId(newStack)));
    }
    @Override public boolean hasCustomEntity(ItemStack stack) { return true; }
    @Override public Entity createEntity(Level level, Entity original, ItemStack stack) {
        return new IdealCityNecklaceItemEntity(level, original, stack);
    }
    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer player && isOwner(stack, player)) bindOwnerIfAbsent(stack, player);
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.starfantasy_bosses.distant_ideal_city_necklace.use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.starfantasy_bosses.distant_ideal_city_necklace.quote")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (ownerId(stack) != null) lines.add(Component.translatable("tooltip.starfantasy_bosses.distant_ideal_city_necklace.owner",
                stack.getOrCreateTag().getString(OWNER_NAME)).withStyle(ChatFormatting.GOLD));
    }

    private static final class Charge {
        final Level level;
        final ItemStack stack;
        final int requiredTicks;
        int elapsedTicks;
        Charge(Level level, ItemStack stack, int requiredTicks) {
            this.level = level; this.stack = stack; this.requiredTicks = requiredTicks;
        }
    }
}
