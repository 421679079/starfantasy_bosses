package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.config.VoidWormConfig;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class VoidWormCombat {
    final ServerBossEvent bar;
    private final VoidWormEntity head;
    private final List<Hit> pending = new ArrayList<>();
    private final Map<UUID, Long> contactUntil = new HashMap<>();
    final ThreeRealmsMelee reward;
    private long nextHurtSound = Long.MIN_VALUE;

    VoidWormCombat(VoidWormEntity head) {
        this.head = head;
        reward = new ThreeRealmsMelee(head);
        bar = new VoidWormBossEvent(head.getDisplayName());
    }

    boolean queue(VoidWormEntity part, DamageSource source, float amount) {
        if (head.combatHealthLocked() || head.combatHealthProtection().invulnerabilityTicks() > 0
                || !head.isAlive() || !part.emerged() || !Float.isFinite(amount) || amount <= 0 || !head.allowsFieldDamage(source)) return false;
        long tick = head.level().getGameTime();
        float transferred = amount * (float)(part.isHead() ? 1 : VoidWormConfig.bodyDamageMultiplier());
        if (transferred <= 0) return false;
        var key = new Key(source.getMsgId(), source.getDirectEntity() == null ? null : source.getDirectEntity().getUUID(),
                source.getEntity() == null ? null : source.getEntity().getUUID(), source.getSourcePosition(),
                source instanceof ThreeRealmsMelee.BonusSource);
        for (Hit hit : pending) {
            if (hit.tick == tick && hit.key.equals(key) && !hit.parts.contains(part.getId())) {
                hit.parts.add(part.getId());
                hit.amount = Math.max(hit.amount, transferred);
                return true;
            }
        }
        Hit hit = new Hit(tick, key, source, transferred, part.getId());
        hit.node = part;
        hit.position = part.position();
        pending.add(hit);
        return true;
    }

    void flush() {
        List<Hit> ready = pending.stream().filter(h -> h.tick < head.level().getGameTime()).toList();
        pending.removeAll(ready);
        for (Hit hit : ready) {
            float before = head.getHealth();
            if (head.applyQueuedHit(hit.source, hit.amount) && head.getHealth() < before) {
                hurtSound(hit.node);
                reward.hit(hit.node, hit.source, hit.tick, hit.position);
            }
        }
        reward.tick();
    }

    void hurtSound(net.minecraft.world.entity.Entity node) {
        long now = head.level().getGameTime();
        if (node == null || now < nextHurtSound) return;
        nextHurtSound = now + 2;
        VoidWormSounds.playAt(node,com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry.VOID_WORM_HURT.get(),1.5F);
    }

    void updateBar(ServerLevel level) {
        bar.setName(head.getDisplayName());
        bar.setProgress(Math.max(0, Math.min(1, head.getHealth() / head.getMaxHealth())));
        bar.setVisible(!head.isDisengaged() && !head.isDying());
        for (ServerPlayer player : List.copyOf(bar.getPlayers()))
            if (player.level() != level || !player.isAlive()) bar.removePlayer(player);
        for (ServerPlayer player : level.players()) if (player.isAlive()) bar.addPlayer(player);
    }

    void contact(ServerLevel level, AABB oldHeadBox, List<VoidWormEntity> parts) {
        if(head.isWormholeChargeSkill()||head.isFinalSequence())return;
        if (head.combatHealthLocked()) return;
        long now = level.getGameTime();
        contactUntil.values().removeIf(end -> end <= now);
        AABB box = head.getBoundingBox();
        AABB sweep = oldHeadBox.minmax(box);
        if (!head.isCoreSkill() && !head.isDiveSkill()) for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, sweep,
                e -> !(e instanceof VoidWormEntity) && e.isAlive()
                        && (!(e instanceof Player p) || !p.isCreative() && !p.isSpectator()))) {
            if ((head.phase() == VoidWormEntity.Phase.CHASE || head.phase() == VoidWormEntity.Phase.RECOVER || head.isAssaultEntryPass()) && victim instanceof Player player
                    && VoidWormRoaming.safeGroundPlayer(level,player)) continue;
            AABB expanded = victim.getBoundingBox().inflate(box.getXsize() / 2, box.getYsize() / 2, box.getZsize() / 2);
            if (!box.intersects(victim.getBoundingBox()) && expanded.clip(oldHeadBox.getCenter(), box.getCenter()).isEmpty()) continue;
            if (contactUntil.containsKey(victim.getUUID())) continue;
            contactUntil.put(victim.getUUID(), now + 20);
            Vec3 beforeMotion = victim.getDeltaMovement();
            boolean assault=head.isAssaultSkill();
            int tier=head.assaultPhase();
            DamageSource source=head.damageSources().mobAttack(head);
            if(assault&&tier>=3) {
                double yaw=Math.toRadians(victim.getYRot());
                Vec3 rear=victim.position().add(Math.sin(yaw)*2,victim.getBbHeight()*.5,-Math.cos(yaw)*2);
                source=new DamageSource(source.typeHolder(),head,head,rear);
            }
            float beforeHealth=victim.getHealth(),beforeAbsorption=victim.getAbsorptionAmount();
            int shieldCooldown=assault?(tier<3?200:0):100;
            if (VoidWormDamage.contact(victim,source,assault?VoidWormAssault.contactDamage(tier):30F,
                    assault?VoidWormAssault.contactHealthFraction(tier):.2F,shieldCooldown)) {
                if(assault&&(victim.getHealth()<beforeHealth||victim.getAbsorptionAmount()<beforeAbsorption))
                    VoidWormAssault.devour(head,victim,tier);
                shove(victim, box.getCenter(), 1.5, Math.max(victim.getDeltaMovement().y, 0.45));
            } else if (!victim.getDeltaMovement().equals(beforeMotion)) {
                victim.setDeltaMovement(beforeMotion);
                victim.hasImpulse = true;
                victim.hurtMarked = true;
            }
        }
        for (ServerPlayer player : level.players()) {
            if (!VoidWormEntity.validTarget(player, level)) continue;
            VoidWormEntity closest = null;
            double nearest = Double.MAX_VALUE;
            for (VoidWormEntity part : parts) {
                if (part.isRemoved() || !part.emerged() || !part.getBoundingBox().intersects(player.getBoundingBox())) continue;
                double distance = part.getBoundingBox().getCenter().distanceToSqr(player.position());
                if (distance < nearest) { nearest = distance; closest = part; }
            }
            if (closest != null) {
                Vec3 old = player.getDeltaMovement();
                Vec3 side = bodySideways(closest, player.getBoundingBox().getCenter());
                Vec3 push = side.scale(.35);
                player.setDeltaMovement(old.x + push.x, old.y, old.z + push.z);
                player.hasImpulse = true;
                player.hurtMarked = true;
            }
        }
    }

    static Vec3 bodySideways(VoidWormEntity part, Vec3 playerCenter) {
        double yaw = Math.toRadians(part.getYRot());
        Vec3 right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        double side = playerCenter.subtract(part.getBoundingBox().getCenter()).dot(right);
        return side < -1e-8 ? right.scale(-1) : right;
    }

    private static void shove(LivingEntity victim, Vec3 center, double force, double verticalVelocity) {
        Vec3 away = victim.getBoundingBox().getCenter().subtract(center).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-8) away = new Vec3(1, 0, 0);
        away = away.normalize().scale(force);
        Vec3 old = victim.getDeltaMovement();
        victim.setDeltaMovement(old.x + away.x, verticalVelocity, old.z + away.z);
        victim.hasImpulse = true;
        victim.hurtMarked = true;
    }

    private record Key(String type, UUID direct, UUID attacker, Vec3 position, boolean rewardDamage) {}
    private static final class Hit {
        final long tick;
        final Key key;
        final DamageSource source;
        final Set<Integer> parts = new HashSet<>();
        float amount;
        VoidWormEntity node;
        Vec3 position;
        Hit(long tick, Key key, DamageSource source, float amount, int part) {
            this.tick = tick; this.key = key; this.source = source; this.amount = amount; parts.add(part);
        }
    }
}
