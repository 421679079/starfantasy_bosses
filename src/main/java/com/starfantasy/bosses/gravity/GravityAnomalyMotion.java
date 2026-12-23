package com.starfantasy.bosses.gravity;

import com.starfantasy.bosses.effect.GravityAnomalyEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

public final class GravityAnomalyMotion {
    public static final double MAX_HORIZONTAL_SPEED = .05, MIN_DOWN_SPEED = .4;
    public static boolean active(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.getAttributes() == null
                || !ForgeMod.ENTITY_GRAVITY.isPresent()) return false;
        var gravity = living.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        return gravity != null && gravity.getModifier(GravityAnomalyEffect.MODIFIER) != null && !GravityState.inverted(living);
    }
    public static Vec3 velocity(Vec3 wanted) {
        double length = wanted.horizontalDistance();
        double scale = length > MAX_HORIZONTAL_SPEED ? MAX_HORIZONTAL_SPEED / length : 1;
        return new Vec3(wanted.x * scale, Math.min(0, wanted.y), wanted.z * scale);
    }
    public static Vec3 movement(Vec3 wanted) {
        Vec3 limited = velocity(wanted);
        return new Vec3(limited.x, Math.min(-MIN_DOWN_SPEED, limited.y), limited.z);
    }
    private GravityAnomalyMotion() {}
}
