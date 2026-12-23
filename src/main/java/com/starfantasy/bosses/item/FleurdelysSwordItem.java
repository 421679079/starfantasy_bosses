package com.starfantasy.bosses.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.config.ItemConfig;
import com.starfantasy.bosses.config.FleurdelysSwordSettings;
import com.starfantasy.bosses.registry.StarFantasyBossEntityRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public final class FleurdelysSwordItem extends SwordItem {
    public static final int CHARGE_TICKS = 60;
    private static final String DESTROY_TERRAIN = "FleurdelysDestroyTerrain";
    private static final UUID REACH_MODIFIER = UUID.fromString("271adaac-bf7f-4c04-a29d-274eef016a7c");
    private final Map<ServerPlayer, Charge> charges = new WeakHashMap<>();

    public FleurdelysSwordItem() { super(Tiers.DIAMOND, 0, 0, new Properties().rarity(Rarity.UNCOMMON)); }

    @Override public float getDamage() { return (float)(FleurdelysSwordSettings.current().attackDamage() - 1); }

    public static boolean destroysTerrain(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(DESTROY_TERRAIN);
    }

    @Override public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        var values = FleurdelysSwordSettings.current();
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", values.attackDamage() - 1, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", values.attackSpeed() - 4, AttributeModifier.Operation.ADDITION))
                .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_MODIFIER, "Fleurdelys entity reach", values.entityReach() - 3, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withStyle(ChatFormatting.YELLOW); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                stack.getOrCreateTag().putBoolean(DESTROY_TERRAIN, !destroysTerrain(stack));
                Component state = Component.translatable("message.starfantasy_bosses.fleurdelys_sword." + (destroysTerrain(stack) ? "on" : "off"));
                player.displayClientMessage(Component.translatable("message.starfantasy_bosses.fleurdelys_sword.terrain", state).withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer serverPlayer) charges.put(serverPlayer, new Charge(level, stack));
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer serverPlayer && !player.isUsingItem()) charges.remove(serverPlayer);
        return InteractionResultHolder.consume(stack);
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
            if (charge == null || charge.level != level || charge.stack != stack || charge.elapsedTicks < CHARGE_TICKS
                    || !player.isAlive() || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return stack;
            var effect = StarFantasyBossEntityRegistry.FLEURDELYS_BLADE.get().create(level);
            if (effect != null) {
                effect.start(player.position(), player.getYRot(), player.getUUID(), !destroysTerrain(stack));
                if (level.addFreshEntity(effect)) {
                    level.playSound(null, effect.getX(), effect.getY(), effect.getZ(), StarFantasyBossSoundRegistry.FLEURDELYS_BURST_START.get(), SoundSource.PLAYERS, 3f, 1f);
                    player.getCooldowns().addCooldown(this, ItemConfig.fleurdelysCooldownTicks());
                }
            }
        }
        return stack;
    }

    @Override public int getUseDuration(ItemStack stack) { return CHARGE_TICKS; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public void onStopUsing(ItemStack stack, LivingEntity user, int remainingTicks) {
        if (user instanceof ServerPlayer player) charges.remove(player);
    }
    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTicks) {
        if (user instanceof ServerPlayer player) charges.remove(player);
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.starfantasy_bosses.fleurdelys_sword.use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.starfantasy_bosses.fleurdelys_sword.mode").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.starfantasy_bosses.fleurdelys_sword.terrain_"
                + (destroysTerrain(stack) ? "on" : "off")).withStyle(ChatFormatting.AQUA));
    }
    private static final class Charge {
        final Level level;
        final ItemStack stack;
        int elapsedTicks;
        Charge(Level level, ItemStack stack) { this.level = level; this.stack = stack; }
    }
}
