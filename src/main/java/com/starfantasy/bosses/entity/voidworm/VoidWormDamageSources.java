package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class VoidWormDamageSources {
    static DamageSource chargeFacing(LivingEntity victim,DamageSource source,boolean green) {
        double yaw=Math.toRadians(victim.getYRot()),sign=green?-1:1;
        Vec3 origin=victim.position().add(Math.sin(yaw)*2*sign,victim.getBbHeight()*.5,-Math.cos(yaw)*2*sign);
        return new DamageSource(source.typeHolder(),source.getDirectEntity(),source.getEntity(),origin);
    }
    static DamageSource bypassShield(DamageSource source) {
        return new DamageSource(source.typeHolder(),source.getDirectEntity(),source.getEntity(),source.getSourcePosition()) {
            @Override public boolean is(TagKey<DamageType> tag) {
                return DamageTypeTags.BYPASSES_SHIELD.equals(tag)||source.is(tag);
            }
        };
    }

    private VoidWormDamageSources() {}
}
