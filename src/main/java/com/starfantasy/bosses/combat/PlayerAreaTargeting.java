package com.starfantasy.bosses.combat;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class PlayerAreaTargeting {
    private static final int COMBAT_TICKS = 100;
    private static final TagKey<EntityType<?>> PULL_IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE, StarFantasyBossesMod.id("pull_immune"));
    private PlayerAreaTargeting() {
    }

    public static boolean canTarget(Player owner, LivingEntity target) {
        if (owner == null || target == null || target == owner || !target.isAlive() || target.isSpectator()
                || target instanceof ArmorStand || target instanceof Player player && player.isCreative()
                || target.isAlliedTo(owner) || owner.isAlliedTo(target)) {
            return false;
        }
        return target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == owner
                || recentlyFought(owner, target) || recentlyFought(target, owner);
    }

    public static boolean canBePulled(LivingEntity target) {
        if (target.getType().is(PULL_IMMUNE) || !target.isPushable()
                || target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return false;
        var speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed == null || speed.getBaseValue() > 1.0e-6;
    }

    private static boolean recentlyFought(LivingEntity entity, LivingEntity other) {
        return entity.getLastHurtByMob() == other && recent(entity, entity.getLastHurtByMobTimestamp())
                || entity.getLastHurtMob() == other && recent(entity, entity.getLastHurtMobTimestamp());
    }

    private static boolean recent(LivingEntity entity, int timestamp) {
        int age = entity.tickCount - timestamp;
        return age >= 0 && age < COMBAT_TICKS;
    }
}
