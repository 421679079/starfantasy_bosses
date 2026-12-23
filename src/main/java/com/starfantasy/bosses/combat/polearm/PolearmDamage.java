package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.library.combat.CombatHealthEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.entity.PartEntity;

public final class PolearmDamage {
    private PolearmDamage() {}

    public static boolean hurt(Entity target, DamageSource source, float amount) {
        Entity owner = target instanceof PartEntity<?> part ? part.getParent() : target;
        int previous = owner.invulnerableTime;
        var protection = owner instanceof CombatHealthEntity boss && !owner.level().isClientSide
                ? boss.combatHealthProtection() : null;
        int previousCombat = protection == null ? 0 : protection.invulnerabilityTicks();
        try {
            owner.invulnerableTime = 0;
            if (previousCombat > 0) protection.setInvulnerabilityTicks(0);
            return target.hurt(source, amount);
        } finally {
            owner.invulnerableTime = Math.max(previous, owner.invulnerableTime);
            if (protection != null && previousCombat > protection.invulnerabilityTicks()) {
                protection.setInvulnerabilityTicks(previousCombat);
            }
        }
    }
}
