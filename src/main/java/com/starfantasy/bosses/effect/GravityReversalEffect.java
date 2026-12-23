package com.starfantasy.bosses.effect;

import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;

public final class GravityReversalEffect extends MobEffect {
    public static final UUID MODIFIER = UUID.fromString("d78f40a6-44b9-4c1b-b4c3-98f07a7f15f3");
    public GravityReversalEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC3A8F4);
        addAttributeModifier(ForgeMod.ENTITY_GRAVITY.get(), MODIFIER.toString(), -2,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
    @Override public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        return modifier.getAmount();
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientMobEffectExtensions> consumer) {
        consumer.accept(com.starfantasy.bosses.client.gravity.GravityEffectIcons.REVERSAL);
    }
}
