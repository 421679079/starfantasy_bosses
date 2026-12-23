package com.starfantasy.bosses.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;

public final class GravityAnomalyEffect extends MobEffect {
    public static final java.util.UUID MODIFIER = java.util.UUID.fromString("0711dafb-01a1-4d69-80d8-9671f95c281a");
    public GravityAnomalyEffect() {
        super(MobEffectCategory.HARMFUL, 0x88729E);
        addAttributeModifier(ForgeMod.ENTITY_GRAVITY.get(), MODIFIER.toString(),
                9, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientMobEffectExtensions> consumer) {
        consumer.accept(com.starfantasy.bosses.client.gravity.GravityEffectIcons.ANOMALY);
    }
}
