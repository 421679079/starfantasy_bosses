package com.starfantasy.bosses.gravity;

import com.starfantasy.bosses.effect.GravityReversalEffect;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeMod;

public final class GravityState {
    public static final int REVERSAL_TICKS = 20, TOGGLE_COOLDOWN = 20, CAMERA_TICKS = 5;
    public static final double MAX_Y = 1000;

    public static boolean inverted(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) return false;
        var gravity = living.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        return gravity != null && gravity.getModifier(GravityReversalEffect.MODIFIER) != null;
    }
    public static boolean hasReversal(LivingEntity living) {
        return living.hasEffect(StarFantasyBossMobEffectRegistry.GRAVITY_REVERSAL.get());
    }
    private GravityState() {}
}
