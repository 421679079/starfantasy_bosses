package com.starfantasy.bosses.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.client.corruptedhero.StarsteelHalberdRenderer;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.entity.corruptedhero.StarsteelCastEntity;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.UseAnim;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class StarsteelHalberdItem extends StarFantasyMeleeWeaponItem implements GeoItem {
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.starfantasy_bosses.starsteel_halberd.use").withStyle(ChatFormatting.GRAY));
    }

    private static final UUID REACH = UUID.fromString("b76ca524-03df-4226-97ac-83b649836ec8");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public StarsteelHalberdItem() { super(new Properties().durability(1000).fireResistant()); }
    @Override public int getMaxDamage(ItemStack stack) { return StarsteelSettings.weapon().durability(); }
    @Override public int getEnchantmentValue() { return Tiers.NETHERITE.getEnchantmentValue(); }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.WEAPON || super.canApplyAtEnchantingTable(stack, enchantment);
    }
    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack repair) { return repair.is(StarFantasyBossItemRegistry.STARSTEEL_INGOT.get()); }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        var stats = StarsteelSettings.weapon();
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", stats.damage() - 1, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", stats.speed() - 4, AttributeModifier.Operation.ADDITION))
                .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Starsteel reach", stats.reach() - 3, AttributeModifier.Operation.ADDITION))
                .build();
    }

    private final Map<ServerPlayer, Charge> charges = new WeakHashMap<>();
    private static final class Charge {
        final int effectId;
        final ItemStack stack;
        int ticks;
        Charge(int effectId, ItemStack stack) { this.effectId = effectId; this.stack = stack; }
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.getCooldowns().isOnCooldown(this))
            return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer server && player.getUseItem() == stack) {
            var effect = StarsteelCastEntity.spawn(server, player.position(), player.getYRot(), false, 0);
            if (effect != null) charges.put(server, new Charge(effect.getId(), stack));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override public int getUseDuration(ItemStack stack) { return StarsteelSlam.CHARGE_TICKS; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    @Override public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (user instanceof ServerPlayer player) {
            Charge charge = charges.get(player);
            if (charge != null && charge.stack == stack) charge.ticks++;
        }
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            Charge charge = charges.remove(player);
            if (charge != null && charge.stack == stack && charge.ticks >= StarsteelSlam.CHARGE_TICKS
                    && player.getMainHandItem() == stack && player.isAlive() && !player.isSpectator()
                    && !player.getCooldowns().isOnCooldown(this)
                    && level.getEntity(charge.effectId) instanceof StarsteelCastEntity effect && effect.belongsTo(player)) {
                effect.markImpact();
                StarsteelSlam.cast(player);
            }
        }
        return stack;
    }

    @Override public void onStopUsing(ItemStack stack, LivingEntity user, int remaining) {
        if (user instanceof ServerPlayer player) {
            Charge charge = charges.remove(player);
            if (charge != null && player.level().getEntity(charge.effectId) instanceof StarsteelCastEntity effect
                    && effect.belongsTo(player)) effect.discard();
        }
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private StarsteelHalberdRenderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new StarsteelHalberdRenderer();
                return renderer;
            }
        });
    }
}
