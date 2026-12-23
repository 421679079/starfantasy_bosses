package com.starfantasy.bosses.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.client.DreamMakerRenderer;
import com.starfantasy.bosses.combat.DreamMakerClaw;
import com.starfantasy.bosses.combat.DreamMakerBubbles;
import com.starfantasy.bosses.config.StarsteelSettings;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class DreamMakerItem extends StarFantasyMeleeWeaponItem implements GeoItem {
    private static final UUID REACH = UUID.fromString("15e8373f-10eb-4d86-aee5-688c5cc46120");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DreamMakerItem() {
        super(new Properties().durability(1200));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return FinalCurtainCast.start(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack) { return FinalCurtainCast.USE_TICKS; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.starfantasy_bosses.dream_maker_cast").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        double attack = entity.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return FinalCurtainCast.finish(stack, level, entity, attack * StarsteelSettings.curtainPullMultiplier(),
                attack * StarsteelSettings.curtainExplosionMultiplier(), StarsteelSettings.staffCastCooldown());
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTicks) {
        if (remainingTicks <= 0 || !(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)
                || !player.isAlive() || player.getCooldowns().isOnCooldown(this)) return;
        DreamMakerBubbles.cast(server, player, FinalCurtainCast.bubbleActivationPoint(server, player));
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return StarsteelSettings.dreamMaker().durability();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && stack == player.getMainHandItem()) {
            DreamMakerClaw.onStaffHit(player, target);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        var stats = StarsteelSettings.dreamMaker();
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                        stats.damage() - 1.0, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                        stats.speed() - 4.0, AttributeModifier.Operation.ADDITION))
                .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Dream Maker reach",
                        stats.reach() - 3.0, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private DreamMakerRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new DreamMakerRenderer();
                return renderer;
            }
        });
    }
}
