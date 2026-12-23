package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.combat.DreamMakerClaw;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.network.StaffSlamMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

final record StaffSlam(ServerLevel level, Vec3 center, long impact, double attack,
                       float damage, boolean dreamMaker, Entity manualTarget) {
    static final int HIT_TICK = 18, RADIUS = 8;
    private static final double DISTANCE = 6, LIFT = 4;
    private static final Map<ServerPlayer, ArrayDeque<StaffSlam>> pending = new WeakHashMap<>();

    static Vec3 center(ServerPlayer player, StaffView view) {
        Vec3 flat = view.direction().multiply(1, 0, 1);
        Vec3 ray = flat.lengthSqr() < 1e-8 ? view.horizontalForward(player) : flat.normalize();
        Vec3 offset = view.cameraOffset().multiply(1, 0, 1);
        double along = -offset.dot(ray);
        double chord = DISTANCE * DISTANCE - offset.lengthSqr() + along * along;
        double exit = along + Math.sqrt(Math.max(0, chord));
        Vec3 delta = chord >= 0 && exit > 0 ? offset.add(ray.scale(exit)) : ray.scale(DISTANCE);
        return player.position().add(delta.x, LIFT, delta.z);
    }

    static void cast(ServerPlayer player, StaffView view, long now) {
        var queue = pending.computeIfAbsent(player, ignored -> new ArrayDeque<>());
        Vec3 center = center(player, view);
        double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        var weapon = player.getMainHandItem();
        StaffForm form = StaffForm.toggle(weapon);
        player.containerMenu.broadcastChanges();
        var pick = StaffBeam.sight(player, view).pick();
        Entity manual = pick != null && pick.direct() ? pick.part() : null;
        queue.add(new StaffSlam(player.serverLevel(), center, now + HIT_TICK, attack,
                (float)(attack * StaffBeam.speedScale(player)), weapon.is(StarFantasyBossItemRegistry.DREAM_MAKER.get()), manual));
        float yaw = (float)Math.atan2(-view.direction().x, -view.direction().z);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new StaffSlamMessage(player.level().dimension().location(), center, yaw, now, PolearmItems.effectColor(weapon), form));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                StarFantasyBossSoundRegistry.STAFF_SLAM.get(), SoundSource.PLAYERS, 2f, 1f);
    }

    static void tick(ServerPlayer player, long now) {
        var queue = pending.get(player);
        if (queue == null) return;
        while (!queue.isEmpty() && now >= queue.getFirst().impact) {
            var cast = queue.removeFirst();
            if (cast.level != player.serverLevel() || !player.isAlive() || player.isRemoved()) {
                pending.remove(player);
                return;
            }
            cast.burst(player);
            if (pending.get(player) != queue) return;
        }
        if (queue.isEmpty()) pending.remove(player);
    }

    private void burst(ServerPlayer player) {
        var source = level.damageSources().indirectMagic(player, player);
        var struck = new HashSet<Integer>();
        for (Entity part : level.getEntities(player, new AABB(center, center).inflate(RADIUS + 1e-6))) {
            if (part.getBoundingBox().distanceToSqr(center) > RADIUS * RADIUS) continue;
            var target = StaffBeam.attackTarget(player, part);
            if (target == null || struck.contains(target.getId()) || part != manualTarget && !PlayerAreaTargeting.canTarget(player, target)) continue;
            if (PolearmKnockback.hurtWithoutKnockback(part, target, source, damage)) {
                struck.add(target.getId());
                player.setLastHurtMob(target);
                if (dreamMaker) DreamMakerClaw.onStaffHit(player, target, attack);
            }
        }
    }

    static void remove(ServerPlayer p) { pending.remove(p); }
    static void clear() { pending.clear(); }
}
