package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.config.VoidWormConfig;
import com.starfantasy.bosses.event.VoidWormCombatEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class VoidWormDamage {
    public static float amount(Entity victim,float base,float maxHealthFraction) {
        return base*(float)VoidWormConfig.damageMultiplier()
                +(victim instanceof LivingEntity living?living.getMaxHealth()*maxHealthFraction:0);
    }
    public static boolean hurt(Entity victim,DamageSource source,float base,float maxHealthFraction) {
        return victim.hurt(new ResolvedSource(source),amount(victim,base,maxHealthFraction));
    }
    static boolean contact(LivingEntity victim,DamageSource source,float base,float maxHealthFraction,int shieldCooldown) {
        return VoidWormCombatEvents.hurtForContact(victim,new ResolvedSource(source),amount(victim,base,maxHealthFraction),shieldCooldown);
    }
    public static boolean isResolved(DamageSource source){return source instanceof ResolvedSource;}
    private static final class ResolvedSource extends DamageSource {
        private final DamageSource original;
        ResolvedSource(DamageSource original) {
            super(original.typeHolder(),original.getDirectEntity(),original.getEntity(),original.getSourcePosition());
            this.original=original;
        }
        @Override public boolean is(TagKey<DamageType> tag){return original.is(tag);}
        @Override public Component getLocalizedDeathMessage(LivingEntity victim){return original.getLocalizedDeathMessage(victim);}
    }
    private VoidWormDamage(){}
}
