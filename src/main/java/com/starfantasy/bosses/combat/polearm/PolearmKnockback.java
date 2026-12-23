package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class PolearmKnockback {
    private static final ThreadLocal<LivingEntity> ACTIVE = new ThreadLocal<>();
    private static final double UPPERCUT_LIFT = .71;
    private static final double DASH_LIFT = .29;
    private static final double SWEEP_LIFT = .67;
    private static final double SPIN_PULL_SPEED = .6;
    private static final AttributeModifier DASH_GRAVITY = new AttributeModifier(
            UUID.fromString("9158637a-faf0-49d3-9a3d-72f27c925d84"), "Spear dash lift", -1,
            AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final Map<LivingEntity, Integer> RESTORE_GRAVITY = new WeakHashMap<>();

    private PolearmKnockback() {}

    private static void pullToSpin(LivingEntity target, Vec3 center) {
        if (target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return;
        Vec3 toward = center.subtract(target.getBoundingBox().getCenter());
        double distance = toward.length();
        target.setDeltaMovement(distance == 0 ? Vec3.ZERO : toward.scale(SPIN_PULL_SPEED / distance));
        target.hasImpulse = target.hurtMarked = true;
    }

    static void staffSweep(LivingEntity target, Vec3 forward) {
        if (target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return;
        final double base = .4;
        Vec3 v = target.getDeltaMovement();
        double y = target.onGround() ? Math.min(base, v.y * .5 + base) : v.y;
        target.setDeltaMovement(v.x * .5 + forward.x * (2 * base), y, v.z * .5 + forward.z * (2 * base));
        target.hasImpulse = target.hurtMarked = true;
    }

    static boolean hurt(ServerPlayer player, Entity part, LivingEntity target, float damage, PolearmMove move, int index,
                        Vec3 spinCenter) {
        if (move == PolearmMove.C || move == PolearmMove.D)
            return hurtWithKnockback(player, part, target, damage, move);

        if (!hurtWithoutKnockback(part, target, player.damageSources().playerAttack(player), damage)) return false;
        if (spinCenter != null) {
            pullToSpin(target, spinCenter);
            return true;
        }
        if (index != 0) return true;
        double lift = switch (move) {
            case HALBERD_FALL_END -> PolearmPlunge.HALBERD.landingLift;
            case SPEAR_FALL_END -> PolearmPlunge.SPEAR.landingLift;
            case SPEAR_UPPERCUT -> UPPERCUT_LIFT;
            case SPEAR_DASH_GROUND, SPEAR_DASH_AIR -> DASH_LIFT;
            case SPEAR_SWEEP -> SWEEP_LIFT;
            default -> 0;
        };
        if (lift > 0 && target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) {
            if (move.dash() || move.sweep()) prepareDashLift(target);
            var v = target.getDeltaMovement();
            target.setDeltaMovement(v.x, lift, v.z);
            target.hasImpulse = target.hurtMarked = true;
        }
        return true;
    }

    static boolean hurtWithoutKnockback(Entity part, LivingEntity target, DamageSource source, float damage) {
        LivingEntity previous = ACTIVE.get();
        ACTIVE.set(target);
        try {
            return PolearmDamage.hurt(part, source, damage);
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    private static boolean hurtWithKnockback(ServerPlayer player, Entity part, LivingEntity target, float damage,
                                             PolearmMove move) {
        float facing = player.getYRot();
        var before = target.getDeltaMovement();
        double extraKnockback = player.getAttributeValue(Attributes.ATTACK_KNOCKBACK) + EnchantmentHelper.getKnockbackBonus(player);
        if (!PolearmDamage.hurt(part, player.damageSources().playerAttack(player), damage)) return false;

        var baseVelocity = target.getDeltaMovement();
        double damping = baseVelocity.equals(before) ? 1 : .5;
        if (extraKnockback > 0) {
            double yaw = Math.toRadians(facing);
            target.knockback(extraKnockback * .5, Math.sin(yaw), -Math.cos(yaw));
            if (!target.getDeltaMovement().equals(baseVelocity)) damping *= .5;
        }
        var after = target.getDeltaMovement();
        if (after.equals(before) || target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return true;
        double impulseX = after.x - before.x * damping;
        double impulseZ = after.z - before.z * damping;
        double horizontal = move == PolearmMove.D ? 5 : .5;
        double vertical = after.y;
        if (move != PolearmMove.D) {
            double retainedY = target.onGround() ? before.y * damping : before.y;
            double lift = Math.max(0, after.y - retainedY);
            vertical += lift;
        }
        target.setDeltaMovement(before.x * damping + horizontal * impulseX, vertical, before.z * damping + horizontal * impulseZ);
        target.hurtMarked = true;
        return true;
    }

    private static void prepareDashLift(LivingEntity target) {
        target.resetFallDistance();
        target.setOnGround(false);
        var gravity = target.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (target.isNoGravity() || gravity == null) return;
        if (!gravity.hasModifier(DASH_GRAVITY)) {
            if (gravity.getValue() <= 0) return;
            gravity.addTransientModifier(DASH_GRAVITY);
        }
        RESTORE_GRAVITY.put(target, target.tickCount + 2);
    }

    @SubscribeEvent
    public static void restoreDashGravity(LivingEvent.LivingTickEvent event) {
        var target = event.getEntity();
        if (target.level().isClientSide || RESTORE_GRAVITY.isEmpty()) return;
        Integer due = RESTORE_GRAVITY.get(target);
        if (due == null || target.tickCount < due) return;
        RESTORE_GRAVITY.remove(target);
        var gravity = target.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravity != null) gravity.removeModifier(DASH_GRAVITY);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() == ACTIVE.get()) event.setCanceled(true);
    }
}
