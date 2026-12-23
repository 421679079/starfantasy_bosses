package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.combat.DreamMakerClaw;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.network.StaffFieldMessage;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

final class StaffFieldAttack {
    private static final int FLOOR_DEPTH = 5;
    private static final Map<ServerPlayer, List<StaffFieldAttack>> pending = new WeakHashMap<>();
    private final ServerLevel level;
    private final StaffFieldTarget location;
    private final StaffFieldStage stage;
    private final long start;
    private final double attack;
    private final float damage;
    private final boolean dreamMaker;
    private int nextHit;

    private StaffFieldAttack(ServerPlayer player, StaffFieldStage stage, StaffFieldTarget location, long start) {
        this.level = player.serverLevel();
        this.stage = stage;
        this.location = location;
        this.start = start;
        attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        damage = (float) (attack * stage.multiplier * StaffBeam.speedScale(player));
        dreamMaker = player.getMainHandItem().is(StarFantasyBossItemRegistry.DREAM_MAKER.get());
    }

    static StaffFieldTarget locate(ServerPlayer player, StaffView view) {
        return StaffFieldTarget.locate(player, view, StaffForm.BEAM.reach, FLOOR_DEPTH);
    }

    static void cast(ServerPlayer player, StaffFieldStage stage, StaffView view, long start) {
        var location = locate(player, view);
        var cast = new StaffFieldAttack(player, stage, location, start);
        pending.computeIfAbsent(player, ignored -> new ArrayList<>()).add(cast);
        Vec3 forward = location.center().subtract(player.position()).multiply(1, 0, 1);
        if (forward.lengthSqr() < 1e-8) forward = view.horizontalForward(player);
        float yaw = (float) Math.atan2(-forward.x, -forward.z);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new StaffFieldMessage(player.level().dimension().location(), location.center(), yaw, start,
                        PolearmItems.effectColor(player.getMainHandItem()), stage));
    }

    static void tick(ServerPlayer player, long now) {
        var casts = pending.get(player);
        if (casts == null) return;
        for (var cast : List.copyOf(casts)) {
            if (pending.get(player) != casts) return;
            if (cast.level != player.serverLevel() || !player.isAlive() || player.isRemoved()) {
                casts.remove(cast);
                continue;
            }
            if (now < cast.start + cast.stage.hitTick(cast.nextHit)) continue;
            boolean first = cast.nextHit++ == 0;
            if (cast.nextHit == cast.stage.hits) casts.remove(cast);
            if (first) PolearmStrike.sound(player, cast.stage.move, 1);
            cast.pulse(player);
        }
        if (casts.isEmpty()) pending.remove(player, casts);
    }

    static boolean intersects(Vec3 center, AABB box) {
        if (box.minY > center.y + 5 || box.maxY < center.y - 1) return false;
        double dx = Math.max(0, Math.max(box.minX - center.x, center.x - box.maxX));
        double dz = Math.max(0, Math.max(box.minZ - center.z, center.z - box.maxZ));
        return dx * dx + dz * dz <= StaffFieldStage.RADIUS * StaffFieldStage.RADIUS;
    }

    private void pulse(ServerPlayer player) {
        Vec3 center = location.center();
        double r = StaffFieldStage.RADIUS;
        var bounds = new AABB(center.x - r, center.y - 1, center.z - r, center.x + r, center.y + 5, center.z + r);
        var struck = new HashSet<Integer>();
        var source = level.damageSources().indirectMagic(player, player);
        for (Entity part : level.getEntities(player, bounds.inflate(1e-6))) {
            if (!intersects(center, part.getBoundingBox())) continue;
            var target = StaffBeam.attackTarget(player, part);
            if (target == null || struck.contains(target.getId())
                    || part != location.manualTarget() && !PlayerAreaTargeting.canTarget(player, target)) continue;
            if (PolearmKnockback.hurtWithoutKnockback(part, target, source, damage)) {
                struck.add(target.getId());
                player.setLastHurtMob(target);
                if (dreamMaker) DreamMakerClaw.onStaffHit(player, target, attack);
            }
            if (player.serverLevel() != level || !player.isAlive() || player.isRemoved()) return;
        }
    }

    static void remove(ServerPlayer player) { pending.remove(player); }
    static void clear() { pending.clear(); }
}
