package com.starfantasy.bosses.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.client.ThrenodianLanceRenderer;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.entity.ThrownThrenodianLance;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.network.ThrenodianChargeMessage;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class ThrenodianLanceItem extends StarFantasyMeleeWeaponItem implements GeoItem {
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.starfantasy_bosses.threnodian_lance.use").withStyle(ChatFormatting.GRAY));
    }

    public static final int CHARGE_TICKS = 60;
    private static final UUID REACH = UUID.fromString("3348aedd-28eb-4927-9cd4-59c33901bfd0");
    private static final RawAnimation ORBIT = RawAnimation.begin().thenLoop("animation.threnodian_lance.orbit");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ThrenodianLanceItem() {
        super(new Properties().durability(1600));
    }

    @Override public int getMaxDamage(ItemStack stack) { return StarsteelSettings.lance().durability(); }
    @Override public int getEnchantmentValue() { return Tiers.NETHERITE.getEnchantmentValue(); }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return Tiers.NETHERITE.getRepairIngredient().test(ingredient) || super.isValidRepairItem(stack, ingredient);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return super.canApplyAtEnchantingTable(stack, enchantment)
                || (enchantment.category == EnchantmentCategory.WEAPON && enchantment != Enchantments.SWEEPING_EDGE);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        var stats = StarsteelSettings.lance();
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                        stats.damage() - 1, AttributeModifier.Operation.ADDITION))
                .put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                        stats.speed() - 4, AttributeModifier.Operation.ADDITION))
                .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Threnodian lance reach",
                        stats.reach() - 3, AttributeModifier.Operation.ADDITION))
                .build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player)) return;
        int elapsed = getUseDuration(stack) - remaining + 1;
        boolean full = elapsed == CHARGE_TICKS;
        if (!full && elapsed != CHARGE_TICKS / 2) return;

        HumanoidArm arm = player.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? player.getMainArm() : player.getMainArm().getOpposite();
        if (player.connection != null && !(player instanceof net.minecraftforge.common.util.FakePlayer)) {
            StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new ThrenodianChargeMessage(player.getId(), arm == HumanoidArm.RIGHT, full));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_PLACE,
                SoundSource.PLAYERS, full ? 1F : .7F, full ? 1.55F : 1F);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof ServerPlayer caster) || !caster.isAlive() || caster.isSpectator()
                || getUseDuration(stack) - remaining < CHARGE_TICKS || caster.getCooldowns().isOnCooldown(this)
                || caster.getItemInHand(caster.getUsedItemHand()) != stack) return;

        var skill = StarsteelSettings.lance();
        if (ThrownThrenodianLance.launch(caster, skill.blackHoleRadius(), skill.skillDamageMultiplier()) && skill.skillCooldownTicks() > 0) {
            caster.getCooldowns().addCooldown(this, skill.skillCooldownTicks());
        }
    }

    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "orbit", 0, state -> state.setAndContinue(ORBIT)));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private ThrenodianLanceRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new ThrenodianLanceRenderer();
                return renderer;
            }
        });
    }
}
