package com.starfantasy.bosses.item;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.combat.polearm.PolearmDamage;
import com.starfantasy.bosses.config.StarsteelSettings;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroRageImpactEntity;
import com.starfantasy.bosses.entity.corruptedhero.StarsteelCastEntity;
import com.starfantasy.bosses.entity.fleurdelys.FleurdelysBladeCombat.Footprint;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class StarsteelSlam {
    public static final int CHARGE_TICKS = 40;
    private static final double LENGTH = 24, WIDTH = 8, HEIGHT = 4;
    private static final double ECHO_RADIUS = 12;
    private static final double ANCHOR_RANGE = 12;
    private static final float ECHO_DAMAGE_FRACTION = 0.5F;
    private static final ThreadLocal<Hit> CURRENT_HIT = new ThreadLocal<>();

    private StarsteelSlam() {}

    public static void cast(ServerPlayer caster) {
        var settings = StarsteelSettings.weapon();
        float damage = (float)(caster.getAttributeValue(Attributes.ATTACK_DAMAGE) * settings.skillDamageMultiplier());
        Vec3 origin = caster.position();
        Vec3 forward = Vec3.directionFromRotation(0, caster.getYRot()).normalize();
        if (settings.skillCooldownTicks() > 0)
            caster.getCooldowns().addCooldown(StarFantasyBossItemRegistry.STARSTEEL_HALBERD.get(), settings.skillCooldownTicks());
        Vec3 center = findEchoAnchor(caster, origin, forward);
        impact(caster, origin, forward, damage);
        for (int angle : new int[]{-45, 45}) {
            Vec3 inward = forward.yRot(angle * Mth.DEG_TO_RAD);
            Vec3 pos = center.subtract(inward.scale(ECHO_RADIUS));
            float yaw = (float)Math.toDegrees(Math.atan2(-inward.x, inward.z));
            StarsteelCastEntity.spawn(caster, pos, yaw, true, damage * ECHO_DAMAGE_FRACTION);
        }
    }

    private static Vec3 findEchoAnchor(ServerPlayer caster, Vec3 origin, Vec3 forward) {
        var level = caster.serverLevel();
        Vec3 end = origin.add(forward.scale(ANCHOR_RANGE));
        var block = level.clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (block.getType() == HitResult.Type.BLOCK) {
            if (block.isInside()) return origin;
            end = block.getLocation();
        }
        Vec3 nearest = end;
        AABB search = new AABB(origin, end).inflate(1.0E-6);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, search, e -> PlayerAreaTargeting.canTarget(caster, e))) {
            AABB bounds = target.getBoundingBox();
            if (bounds.contains(origin)) return origin;
            var contact = bounds.clip(origin, end);
            if (contact.isPresent() && origin.distanceToSqr(contact.get()) < origin.distanceToSqr(nearest))
                nearest = contact.get();
        }
        return nearest;
    }

    public static void impact(ServerPlayer player, Vec3 origin, Vec3 forward, float damage) {
        ServerLevel level = player.serverLevel();
        CorruptedHeroRageImpactEntity.spawn(level, player, origin, forward, LENGTH, 1, 8, 0.9F, 0.65F, 1);
        float yaw = (float)Math.toDegrees(Math.atan2(-forward.x, forward.z));
        var line = new Footprint(origin, yaw, WIDTH, LENGTH);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, line.bounds(origin.y, origin.y + HEIGHT),
                target -> PlayerAreaTargeting.canTarget(player, target) && line.intersects(target.getBoundingBox()))) {
            if (damage <= 0 || !hit(player, target, damage)) continue;
            double strength = 1 - Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
            if (strength > 0) {
                target.push(forward.x * 2.4 * strength, 1.15 * strength, forward.z * 2.4 * strength);
                target.hurtMarked = true;
            }
        }
    }

    private static boolean hit(ServerPlayer player, LivingEntity target, float damage) {
        Hit outer = CURRENT_HIT.get();
        Hit hit = new Hit(target, player.damageSources().playerAttack(player));
        CURRENT_HIT.set(hit);
        try {
            return PolearmDamage.hurt(target, hit.source, damage) && hit.event != null
                    && !hit.event.isCanceled() && hit.event.getAmount() > 0;
        } finally {
            if (outer == null) CURRENT_HIT.remove();
            else CURRENT_HIT.set(outer);
        }
    }

    private static final class Hit {
        final LivingEntity target;
        final DamageSource source;
        LivingHurtEvent event;
        Hit(LivingEntity target, DamageSource source) { this.target = target; this.source = source; }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void observeHurt(LivingHurtEvent event) {
        Hit hit = CURRENT_HIT.get();
        if (hit != null && event.getEntity() == hit.target && event.getSource() == hit.source) hit.event = event;
    }
}
