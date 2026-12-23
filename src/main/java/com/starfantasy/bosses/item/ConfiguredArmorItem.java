package com.starfantasy.bosses.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.starfantasy.bosses.config.StarsteelSettings;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

abstract class ConfiguredArmorItem extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ConfiguredArmorMaterial armorMaterial;
    private final UUID modifierId;
    private final String modifierName;

    ConfiguredArmorItem(ConfiguredArmorMaterial material, Properties properties, String modifierName) {
        super(material, material.piece(), properties);
        this.armorMaterial = material;
        this.modifierName = modifierName;
        modifierId = UUID.nameUUIDFromBytes((material.getName() + "_" + type.getName()).getBytes(StandardCharsets.UTF_8));
    }

    @OnlyIn(Dist.CLIENT)
    protected abstract GeoArmorRenderer<?> createArmorRenderer();

    @Override public int getDefense() { return armorMaterial.stats().apply(type).defense(); }
    @Override public float getToughness() { return (float)armorMaterial.stats().apply(type).toughness(); }
    @Override public int getMaxDamage(ItemStack stack) { return armorMaterial.stats().apply(type).durability(); }

    Double damageLimit() {
        return type == Type.HELMET ? armorMaterial.stats().apply(type).damageLimit() : null;
    }

    StarsteelSettings.Revival revival() {
        return type == Type.CHESTPLATE ? armorMaterial.stats().apply(type).revival() : null;
    }

    StarsteelSettings.BootSkill bootSkill() {
        return type == Type.BOOTS ? armorMaterial.stats().apply(type).boots() : null;
    }

    StarsteelSettings.Leggings leggings() {
        return type == Type.LEGGINGS ? armorMaterial.stats().apply(type).leggings() : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        if (type == Type.HELMET) {
            var limit = damageLimit();
            if (limit != null) lines.add(Component.translatable("tooltip.starfantasy_bosses.helmet_damage_limit",
                    BigDecimal.valueOf(limit).stripTrailingZeros().toPlainString()).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (type == Type.LEGGINGS) {
            LeggingsImmunity.appendTooltip(leggings(), lines);
            return;
        }
        var settings = revival();
        if (settings == null) return;
        lines.add(Component.translatable("tooltip.starfantasy_bosses.chestplate_revival",
                BigDecimal.valueOf(settings.healthFraction()).movePointRight(2).stripTrailingZeros().toPlainString(),
                seconds(settings.invincibilityTicks()), seconds(settings.cooldownTicks())).withStyle(ChatFormatting.GRAY));
    }

    private static String seconds(int ticks) {
        return BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(20)).stripTrailingZeros().toPlainString();
    }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != getEquipmentSlot()) return ImmutableMultimap.of();
        var piece = armorMaterial.stats().apply(type);
        return ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .put(Attributes.ARMOR, modifier(piece.defense()))
                .put(Attributes.ARMOR_TOUGHNESS, modifier(piece.toughness()))
                .put(Attributes.KNOCKBACK_RESISTANCE, modifier(piece.resistance()))
                .build();
    }

    private AttributeModifier modifier(double amount) {
        return new AttributeModifier(modifierId, modifierName, amount, AttributeModifier.Operation.ADDITION);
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
            private GeoArmorRenderer<?> renderer;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack,
                                                         EquipmentSlot slot, HumanoidModel<?> original) {
                if (renderer == null) renderer = createArmorRenderer();
                renderer.prepForRender(wearer, stack, slot, original);
                return renderer;
            }
        });
    }
}
