package com.starfantasy.mirrorboss.combat;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class MirrorBossDamageSources {
    private MirrorBossDamageSources() {}

    public static DamageSource rear(LivingEntity victim, DamageSource base) {
        if (!(victim instanceof Player)) {
            return base;
        }
        double yaw = Math.toRadians(victim.getYRot());
        Vec3 origin = victim.position().add(Math.sin(yaw) * 2.0D,
                victim.getBbHeight() * 0.5D, -Math.cos(yaw) * 2.0D);
        return new DamageSource(base.typeHolder(), base.getDirectEntity(), base.getEntity(), origin);
    }
}
