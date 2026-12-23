package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.api.PolearmCombatEvent;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.registry.StarFantasyBossParticleRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import com.starfantasy.library.registry.StarFantasyLibrarySoundRegistry;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.ForgeEventFactory;

final class PolearmStrike {
    private PolearmStrike() {}

    static void sound(ServerPlayer player, PolearmMove move, int hitIndex) {
        if (move == PolearmMove.D || move.isElbow(hitIndex - 1)) {
            play(player, SoundEvents.PLAYER_ATTACK_SWEEP, .5F, .4F / (.8F + .4F * player.getRandom().nextFloat()));
            return;
        }
        var sound = switch (move) {
            case STAFF_DASH -> StarFantasyBossSoundRegistry.STAFF_DASH;
            case STAFF_B_LOOP -> StarFantasyBossSoundRegistry.STAFF_COMBO_B_LOOP;
            case STAFF_B_END -> StarFantasyBossSoundRegistry.STAFF_COMBO_B_END;
            case STAFF_A1 -> StarFantasyBossSoundRegistry.STAFF_ATK_01;
            case STAFF_A2 -> StarFantasyBossSoundRegistry.STAFF_ATK_02;
            case STAFF_A3, STAFF_C -> StarFantasyBossSoundRegistry.STAFF_ATK_03;
            case A1, B_LOOP, HALBERD_FALL_START -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_02;
            case SPEAR_FALL_START -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_02;
            case A2, A3, A4, B_END, D_LOOP -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_01;
            case A5, C -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_03;
            case SPEAR_A1 -> hitIndex == 2 ? StarFantasyLibrarySoundRegistry.SPEAR_ATK_02 : StarFantasyLibrarySoundRegistry.SPEAR_ATK_01;
            case SPEAR_A2, SPEAR_A3, SPEAR_A4, SPEAR_SWEEP, SPEAR_D, SPEAR_B_END -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_01;
            case SPEAR_A5, SPEAR_D_END, SPEAR_B_LOOP -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_02;
            case SPEAR_A6, SPEAR_C, SPEAR_UPPERCUT -> StarFantasyLibrarySoundRegistry.SPEAR_ATK_03;
            case SPEAR_DASH_GROUND, SPEAR_DASH_AIR -> StarFantasyLibrarySoundRegistry.SPEAR_AIR_DASH;
            default -> null;
        };
        if (sound == null) return;
        if (move == PolearmMove.STAFF_B_LOOP) play(player, sound.get(), 2f, .9f + .2f * player.getRandom().nextFloat());
        else if (move == PolearmMove.STAFF_B_END) play(player, sound.get(), 2f, 1f);
        else if (move == PolearmMove.STAFF_C) play(player, sound.get(), 2f, .8f);
        else if (move.staff()) play(player, sound.get(), 1f, .9f + .2f * player.getRandom().nextFloat());
        else spearSound(player, sound.get());
    }

    static void spearSound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound) {
        var random = player.getRandom();
        play(player, sound, .9f + .1f * random.nextFloat(), .9f + .2f * random.nextFloat());
    }

    static void dashRing(ServerPlayer player, Vec3 forward) {
        com.starfantasy.library.vfx.StarFantasyVfx.spearDashRing(player, forward,
                StarFantasyBossParticleRegistry.SPEAR_DASH_RING.get(), 1.02);
    }

    private static void play(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    static double distanceSquared(AABB a, AABB b) {
        double x = Math.max(0, Math.max(a.minX - b.maxX, b.minX - a.maxX));
        double y = Math.max(0, Math.max(a.minY - b.maxY, b.minY - a.maxY));
        double z = Math.max(0, Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ));
        return x*x + y*y + z*z;
    }

    private static boolean withinSweptRange(AABB body, AABB target, Vec3 back, double rangeSquared) {
        if (distanceSquared(body.expandTowards(back), target) >= rangeSquared) return false;
        if (back.x == 0 && back.z == 0) return true;
        var bounds = target.inflate(body.getXsize() * .5, body.getYsize() * .5, body.getZsize() * .5);
        Vec3 center = body.getCenter();
        double lo = 0, hi = 1;
        for (int i = 0; i < 20; i++) {
            double t = (lo + hi) * .5;
            Vec3 p = center.add(back.scale(t));
            if (bounds.distanceToSqr(p) < rangeSquared) return true;
            double slope = (p.x - Mth.clamp(p.x, bounds.minX, bounds.maxX)) * back.x
                    + (p.y - Mth.clamp(p.y, bounds.minY, bounds.maxY)) * back.y
                    + (p.z - Mth.clamp(p.z, bounds.minZ, bounds.maxZ)) * back.z;
            if (slope < 0) lo = t;
            else hi = t;
        }
        return bounds.distanceToSqr(center.add(back)) < rangeSquared;
    }

    private static boolean intersectsSweptLoopBox(AABB box, Vec3 back, AABB target) {
        if (box.intersects(target) || box.move(back).intersects(target)) return true;
        Vec3 center = box.getCenter();
        return target.inflate(1).clip(center, center.add(back)).isPresent();
    }

    private static double damageRange(ServerPlayer player) {
        return player.getAttributeValue(ForgeMod.ENTITY_REACH.get()) - 1;
    }

    private static boolean vortexTarget(ServerPlayer player, LivingEntity target) {
        return PlayerAreaTargeting.canTarget(player, target) && directTarget(player, target)
                && (!(target instanceof Player other) || player.server.isPvpAllowed() && player.canHarmPlayer(other));
    }

    static void pullVortexTargets(ServerPlayer player) {
        double radius = damageRange(player) * 2;
        if (radius <= 0) return;
        AABB body = player.getBoundingBox();
        Vec3 center = new Vec3(player.getX(), body.maxY + .5, player.getZ());
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, body.inflate(radius),
                entity -> vortexTarget(player, entity) && PlayerAreaTargeting.canBePulled(entity)
                        && distanceSquared(body, entity.getBoundingBox()) < radius * radius)) {
            Vec3 offset = center.subtract(target.position());
            target.setDeltaMovement(offset.scale(1 / Math.max(3, offset.length())));
            target.hurtMarked = true;
            target.hasImpulse = true;
        }
    }

    static boolean scan(ServerPlayer player, ItemStack weapon, List<PolearmCombat.ActiveHit> hits, Vec3 previous,
                     boolean landing, Set<Integer> struck, boolean vortex) {
        return scan(player, weapon, hits, previous, landing, struck, vortex, null, null);
    }

    static void scanPath(ServerPlayer player, ItemStack weapon, List<PolearmCombat.ActiveHit> hits,
                         Vec3 previous, Set<Integer> struck, Vec3 direction) {
        scan(player, weapon, hits, previous, false, struck, false, null, direction);
    }

    static void aftershock(ServerPlayer player, SpearLanding.Wave wave, int index) {
        var hit = new PolearmCombat.ActiveHit(PolearmMove.SPEAR_FALL_END, index, PolearmMove.SPEAR_FALL_END.hits[0],
                player.level().getGameTime() + 1, new HashSet<>(), SpearLanding.HIGH);
        MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.Active(player, wave.weapon(), hit.move().id, index + 1));
        if (wave.valid(player)) scan(player, wave.weapon(), List.of(hit), null, false, new HashSet<>(), false, wave, null);
    }

    private static boolean scan(ServerPlayer player, ItemStack weapon, List<PolearmCombat.ActiveHit> hits, Vec3 previous,
                                boolean landing, Set<Integer> struck, boolean vortex, SpearLanding.Wave wave, Vec3 path) {
        var first = hits.get(0);
        boolean impact = first.move().landing();
        Vec3 center = wave == null ? player.position() : wave.center();
        double damageScale = first.move().staff() ? StaffBeam.speedScale(player) : first.move().spear() ? PolearmMove.spearDamageScale(player.getAttributeValue(Attributes.ATTACK_SPEED)) : 1;
        boolean spearFallLoop = first.move() == PolearmMove.SPEAR_FALL_LOOP;
        boolean heavySweep = first.move() == PolearmMove.SPEAR_C;
        double range;
        if (impact) range = first.landing().radius();
        else if (heavySweep) range = damageRange(player) * 1.5;
        else range = spearFallLoop ? 1 : damageRange(player);
        if (range <= 0) return false;
        AABB body = player.getBoundingBox();
        Vec3 spinCenter = null;
        if (first.move() == PolearmMove.SPEAR_D) {
            body = body.move(Vec3.directionFromRotation(0, player.getYRot()).scale(2));
            spinCenter = body.getCenter();
        }
        Vec3 back = previous != null && (spearFallLoop || path != null || previous.y > player.getY())
                ? previous.subtract(player.position()) : Vec3.ZERO;
        AABB loopBox = spearFallLoop ? AABB.ofSize(player.position().add(0, 1, 0), 2, 2, 2) : null;
        AABB search;
        if (spearFallLoop) search = loopBox.expandTowards(back);
        else if (impact) search = new AABB(center, center).inflate(range + 1e-6);
        else if (path != null) search = body.move(path.scale(range * .5)).inflate(range + 1).expandTowards(back);
        else if (heavySweep || spinCenter != null || vortex || back != Vec3.ZERO) search = body.expandTowards(back).inflate(range);
        else search = body.move(player.getLookAngle().scale(range * .5)).inflate(range + 1);
        var nearby = player.level().getEntities(player, search, e -> e instanceof LivingEntity || e instanceof PartEntity<?>);
        Vec3 eye = player.getEyePosition();
        Vec3 aimEnd = path == null ? player.pick(range + 1, 1, false).getLocation() :
                player.level().clip(new ClipContext(eye, eye.add(path.scale(range+1)), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player)).getLocation();
        Entity aimed = vortex ? null : aimedEntity(player, nearby, aimEnd);
        boolean connected = false;
        for (Entity part : nearby) {
            if (wave == null ? !PolearmCombat.canStrike(player, hits, weapon) : !wave.valid(player)) return connected;
            LivingEntity target;
            if (part instanceof PartEntity<?> piece && piece.getParent() instanceof LivingEntity parent) target = parent;
            else if (part instanceof LivingEntity living && !living.isMultipartEntity()) target = living;
            else continue;
            if (vortex) {
                if (!vortexTarget(player, target)) continue;
            } else if ((!PlayerAreaTargeting.canTarget(player, target) && (part != aimed || !directTarget(player, target)))
                    || target instanceof Player p && (!player.server.isPvpAllowed() || !player.canHarmPlayer(p))) continue;
            boolean atEndpoint = distanceSquared(body, part.getBoundingBox()) < range * range;
            if (spearFallLoop) {
                if (!intersectsSweptLoopBox(loopBox, back, part.getBoundingBox())) continue;
            } else if (impact) {
                if (part.getBoundingBox().distanceToSqr(center) > range * range) continue;
            } else if (path != null) {
                if (!atEndpoint && !withinSweptRange(body, part.getBoundingBox(), back, range * range)) continue;
                Vec3 contact = new Vec3(Mth.clamp(eye.x, part.getBoundingBox().minX, part.getBoundingBox().maxX),
                        Mth.clamp(eye.y, part.getBoundingBox().minY, part.getBoundingBox().maxY),
                        Mth.clamp(eye.z, part.getBoundingBox().minZ, part.getBoundingBox().maxZ));
                if (player.level().clip(new ClipContext(eye, contact, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                        .getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            } else if (atEndpoint) {
                if (landing) continue;
            } else if (back == Vec3.ZERO || !withinSweptRange(body, part.getBoundingBox(), back, range * range)) continue;
            if (struck.contains(target.getId())) continue;
            for (var hit : hits) {
                if (!hit.targets().add(target.getId())) continue;
                struck.add(target.getId());
                if (ForgeHooks.onPlayerAttackTarget(player, part) && part.isAttackable() && !part.skipAttackInteraction(player)) {
                    MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.Hit(player, weapon, hit.move().id, hit.index() + 1, target));
                    if (wave == null ? !PolearmCombat.canStrike(player, hits, weapon) : !wave.valid(player)) return connected;
                    if (deal(player, weapon, part, target, hit, spinCenter, damageScale)) connected = true;
                }
                break;
            }
        }
        return connected;
    }

    private static Entity aimedEntity(ServerPlayer player, List<Entity> nearby, Vec3 aimEnd) {
        Vec3 eye = player.getEyePosition();
        Entity aimed = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Entity candidate : nearby) {
            if (candidate.isSpectator() || !candidate.isPickable()) continue;
            AABB box = candidate.getBoundingBox().inflate(candidate.getPickRadius());
            double distance = box.contains(eye) ? 0 : box.clip(eye, aimEnd)
                    .map(eye::distanceToSqr).orElse(Double.POSITIVE_INFINITY);
            if (distance < nearest) {
                nearest = distance;
                aimed = candidate;
            }
        }
        return aimed;
    }

    static boolean directTarget(ServerPlayer player, LivingEntity target) {
        return target != player && target.isAlive() && target.isAttackable() && !target.isSpectator()
                && !target.isAlliedTo(player) && !player.isAlliedTo(target)
                && !(target instanceof Player other && other.isCreative())
                && !(target instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()));
    }

    private static boolean deal(ServerPlayer player, ItemStack weapon, Entity part, LivingEntity target,
                                PolearmCombat.ActiveHit impact, Vec3 spinCenter, double damageScale) {
        PolearmMove move = impact.move();
        int index = impact.index();
        float amount = (float) ((player.getAttributeValue(Attributes.ATTACK_DAMAGE)
                + EnchantmentHelper.getDamageBonus(weapon, target.getMobType())) * impact.multiplier() * damageScale);
        float healthBefore = target.getHealth();
        float before = healthBefore + target.getAbsorptionAmount();
        int fireAspect = EnchantmentHelper.getFireAspect(player);
        boolean primedFire = fireAspect > 0 && !target.isOnFire();
        if (primedFire) target.setSecondsOnFire(1);
        boolean hit = PolearmKnockback.hurt(player, part, target, amount, move, index, spinCenter);
        float dealt = before - target.getHealth() - target.getAbsorptionAmount();
        if (!hit || dealt <= 0) {
            if (primedFire) target.clearFire();
            return hit;
        }
        player.setLastHurtMob(target);
        ItemStack snapshot = weapon.copy();
        if (player.getMainHandItem() == weapon && !weapon.isEmpty()) {
            EnchantmentHelper.doPostHurtEffects(target, player);
            EnchantmentHelper.doPostDamageEffects(player, target);
            weapon.hurtEnemy(target, player);
            if (weapon.isEmpty()) {
                ForgeEventFactory.onPlayerDestroyItem(player, snapshot, InteractionHand.MAIN_HAND);
                if (player.getMainHandItem() == weapon) player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        }
        if (fireAspect > 0) target.setSecondsOnFire(fireAspect * 4);
        float healthDamage = healthBefore - target.getHealth();
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(healthDamage * 10));
        if (healthDamage > 2) player.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                target.getX(), target.getY(.5), target.getZ(), (int)(healthDamage * .5), .1, .1, .1, .2);
        player.causeFoodExhaustion(.1F);
        MinecraftForge.EVENT_BUS.post(new PolearmCombatEvent.Damaged(player, snapshot, move.id, index + 1, target, dealt));
        return true;
    }
}
