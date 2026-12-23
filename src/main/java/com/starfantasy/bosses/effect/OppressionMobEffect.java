package com.starfantasy.bosses.effect;

import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import java.util.List;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class OppressionMobEffect extends MobEffect {
    public static final int DURATION=700,OUTLINE_COLOR=0xA647E8;
    private static final ThreadLocal<LivingEntity> AUTHORIZED_REMOVAL=new ThreadLocal<>();
    public OppressionMobEffect() {
        super(MobEffectCategory.NEUTRAL,OUTLINE_COLOR);
        addAttributeModifier(Attributes.MOVEMENT_SPEED,"9bfc0990-74cf-4ac6-88e9-d4b99ad84c5f",-1,AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
    public static boolean immobilized(Entity entity) {
        return entity instanceof Player player&&player.isAlive()&&player.hasEffect(StarFantasyBossMobEffectRegistry.OPPRESSION.get());
    }
    public static boolean protectsRemoval(LivingEntity entity,MobEffect effect) {
        return !entity.level().isClientSide&&entity.isAlive()&&effect==StarFantasyBossMobEffectRegistry.OPPRESSION.get()
                &&AUTHORIZED_REMOVAL.get()!=entity;
    }
    public static void clearAfterCinematic(LivingEntity entity) {
        var previous=AUTHORIZED_REMOVAL.get();AUTHORIZED_REMOVAL.set(entity);
        try {entity.removeEffect(StarFantasyBossMobEffectRegistry.OPPRESSION.get());}
        finally {if(previous==null)AUTHORIZED_REMOVAL.remove();else AUTHORIZED_REMOVAL.set(previous);}
    }
    @Override public List<ItemStack> getCurativeItems(){return List.of();}
}
