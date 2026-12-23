package com.starfantasy.bosses.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import com.starfantasy.bosses.entity.voidworm.ThreeRealmsFlight;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;

public final class ThreeRealmsUnityEffect extends MobEffect {
    public ThreeRealmsUnityEffect(){
        super(MobEffectCategory.BENEFICIAL,0xFFF3BD);
        addAttributeModifier(Attributes.ATTACK_DAMAGE,"68ed0d56-3491-4db8-a993-c490316175c3",1,AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED,"a0b54eb4-2516-4984-9bd2-29932e24453d",1,AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(ForgeMod.ENTITY_REACH.get(),"5bf81702-518d-43b1-86a3-394eab4e6db5",20,AttributeModifier.Operation.ADDITION);
    }
    @Override public void addAttributeModifiers(LivingEntity entity,AttributeMap attributes,int amplifier) {
        super.addAttributeModifiers(entity,attributes,amplifier);
        if(entity instanceof ServerPlayer player)ThreeRealmsFlight.grant(player);
    }
    @Override public void removeAttributeModifiers(LivingEntity entity,AttributeMap attributes,int amplifier) {
        super.removeAttributeModifiers(entity,attributes,amplifier);
        if(entity instanceof ServerPlayer player)ThreeRealmsFlight.revoke(player);
    }
}
