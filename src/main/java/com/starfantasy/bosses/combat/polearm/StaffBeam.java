package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.combat.DreamMakerClaw;
import com.starfantasy.bosses.combat.PlayerAreaTargeting;
import com.starfantasy.bosses.item.PolearmItems;
import com.starfantasy.bosses.network.StaffBeamMessage;
import com.starfantasy.bosses.network.StaffBeamMessage.Kind;
import com.starfantasy.bosses.network.StarFantasyBossNetwork;
import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.network.PacketDistributor;

record StaffBeam(ServerLevel level, Vec3 origin, Vec3 end, long start, double attack, double multiplier,
                 Kind kind, StaffForm form, boolean dreamMaker, int color, Entity aimed, Set<Integer> hit) {
    private static final int REACH = StaffForm.STAR.reach;
    private static final Map<ServerPlayer, ArrayList<StaffBeam>> ACTIVE = new WeakHashMap<>();

    static double speedScale(ServerPlayer player) {
        return Math.sqrt(player.getAttributeValue(Attributes.ATTACK_SPEED) / PolearmTimingConfig.STAFF_BASE_ATTACK_SPEED.get());
    }

    static StaffBeam aim(ServerPlayer player, ItemStack weapon, PolearmMove move, int index, long now, StaffView view) {
        ServerLevel level = player.serverLevel();
        double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        boolean dreamMaker = weapon.is(StarFantasyBossItemRegistry.DREAM_MAKER.get());
        int color = PolearmItems.effectColor(weapon);
        StaffForm form = StaffForm.current(weapon);
        Sight sight = sight(player, view, move == PolearmMove.STAFF_C ? form.sweepReach : REACH);
        Aim pick = sight.pick();
        Entity direct = pick != null && pick.direct ? pick.part : null;
        if (move == PolearmMove.STAFF_C) {
            StaffSweep sweep = StaffSweep.cast(player, view, pick, form);
            return new StaffBeam(level, sweep.emitter(), sweep.landing(), now, attack, move.hits[index] * form.rangedScale,
                    Kind.SWEEP, form, dreamMaker, color, direct, new HashSet<>());
        }
        Vec3 eye = player.getEyePosition();
        Vec3 pickEnd = sight.end(), ray = view.direction().normalize();
        boolean useBody = pick == null && view.hasBodyYaw();
        Vec3 forward = useBody ? view.horizontalForward(player) : player.getLookAngle();
        Vec3 right = useBody ? new Vec3(-forward.z, 0, forward.x) : Vec3.directionFromRotation(0, player.getYRot() + 90);
        Vec3 up = right.cross(forward).normalize();
        boolean twin = move == PolearmMove.STAFF_A2, sustained = move == PolearmMove.STAFF_A3;
        double height = sustained ? 1.15 : twin ? 1.5 : 1.22;
        Vec3 muzzle = eye.add(up.scale(height - player.getEyeHeight()))
                .add(forward.scale(sustained ? 1.125 : twin ? .38 : .83));
        if (twin) muzzle = muzzle.add(right.scale(index == 0 ? -1.12 : 1.12));
        if (sustained) muzzle = muzzle.add(right.scale(.30));
        Vec3 origin = clip(player, eye, muzzle);
        Vec3 direction = forward;
        if (pick != null) {
            Vec3 toTarget = pick.point.subtract(origin);
            direction = pick.part.getBoundingBox().contains(origin) || toTarget.lengthSqr() < 1e-8
                    ? ray : toTarget.normalize();
        } else if (!useBody) {
            Vec3 toCrosshair = pickEnd.subtract(origin);
            if (toCrosshair.dot(forward) > 0) direction = toCrosshair.normalize();
        }
        Vec3 end = origin.distanceToSqr(muzzle) > 1e-8 ? origin : clip(player, origin, origin.add(direction.scale(REACH)));
        return new StaffBeam(level, origin, end, now, attack, move.hits[index],
                sustained ? Kind.SUSTAINED : Kind.SINGLE, form, dreamMaker, color,
                direct, new HashSet<>());
    }

    record Aim(Vec3 point, Entity part, boolean direct) {}
    record Sight(Vec3 end, Aim pick) {}

    static Sight sight(ServerPlayer player, StaffView view) {
        return sight(player, view, REACH);
    }

    static Sight sight(ServerPlayer player, StaffView view, int reach) {
        Vec3 eye = player.getEyePosition();
        Vec3 camera = eye.add(view.cameraOffset());
        Vec3 ray = view.direction().normalize();
        double along = -view.cameraOffset().dot(ray);
        double radiusSq = reach * reach - view.cameraOffset().lengthSqr() + along * along;
        double exit = along + Math.sqrt(Math.max(0, radiusSq));
        Vec3 pickEnd = eye.add(ray.scale(reach));
        Aim pick = null;
        if (radiusSq >= 0 && exit > 0) {
            pickEnd = clip(player, camera, camera.add(ray.scale(exit)));
            double entry = Math.max(0, along - Math.sqrt(radiusSq));
            if (camera.distanceToSqr(pickEnd) > entry * entry)
                pick = pick(player, eye, camera.add(ray.scale(entry)), ray, pickEnd, reach);
        }
        return new Sight(pickEnd, pick);
    }

    private static Aim pick(ServerPlayer player, Vec3 playerEye, Vec3 eye, Vec3 look, Vec3 end, int reach) {
        double padding = PolearmTimingConfig.STAFF_AIM_PADDING.get();
        double range = eye.distanceTo(end);
        Aim exact = null, assisted = null;
        double directDist = Double.POSITIVE_INFINITY, bestCos = -1, bestDist = Double.POSITIVE_INFINITY;
        for (Entity part : player.level().getEntities(player, new AABB(eye, end).inflate(padding + 1e-6))) {
            if (!part.isPickable()) continue;
            LivingEntity target = attackTarget(player, part);
            if (target == null) continue;
            AABB box = part.getBoundingBox();
            Vec3 hit = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (hit != null) {
                double distanceSq = eye.distanceToSqr(hit);
                if (distanceSq < directDist && (playerEye.distanceToSqr(eye) <= 1e-8 || !blocked(player, playerEye, hit))) {
                    exact = new Aim(hit, part, true);
                    directDist = distanceSq;
                }
                continue;
            }
            if (exact != null || padding == 0 || !PlayerAreaTargeting.canTarget(player, target)) continue;
            AABB padded = box.inflate(padding);
            if (!padded.contains(eye) && padded.clip(eye, end).isEmpty()) continue;

            double depth = Mth.clamp(box.getCenter().subtract(eye).dot(look), 0, range);
            Vec3 sight = eye.add(look.scale(depth));
            Vec3 point = new Vec3(Mth.clamp(sight.x, box.minX, box.maxX),
                    Mth.clamp(sight.y, box.minY, box.maxY), Mth.clamp(sight.z, box.minZ, box.maxZ));
            Vec3 delta = point.subtract(eye);
            double along = delta.dot(look), distance = delta.length();
            if (along <= 0 || along > range + 1e-6 || playerEye.distanceToSqr(point) > reach * reach) continue;
            double cos = along / distance;
            if (cos < bestCos || cos == bestCos && distance >= bestDist) continue;
            if (blocked(player, eye, point) || playerEye.distanceToSqr(eye) > 1e-8 && blocked(player, playerEye, point)) continue;
            assisted = new Aim(point, part, false);
            bestCos = cos;
            bestDist = distance;
        }
        return exact != null ? exact : assisted;
    }

    static LivingEntity attackTarget(ServerPlayer player, Entity part) {
        LivingEntity target;
        if (part instanceof PartEntity<?> piece && piece.getParent() instanceof LivingEntity living) target = living;
        else if (part instanceof LivingEntity living && !living.isMultipartEntity()) target = living;
        else return null;
        if (!PolearmStrike.directTarget(player, target)) return null;
        if (target instanceof Player other && (!player.server.isPvpAllowed() || !player.canHarmPlayer(other))) return null;
        return target;
    }

    private static boolean blocked(ServerPlayer player, Vec3 from, Vec3 to) {
        return clip(player, from, to).distanceToSqr(to) > 1e-8;
    }

    static Vec3 clip(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    static Vec3 floorBelow(ServerPlayer player, Vec3 point, int depth) {
        var floor = player.level().clip(new ClipContext(point.add(0, 1e-5, 0), point.add(0, -depth - 1e-5, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return floor.getType() == HitResult.Type.BLOCK && floor.getDirection() == Direction.UP && !floor.isInside()
                ? floor.getLocation() : point;
    }

    void fire(ServerPlayer player) {
        if (origin.distanceToSqr(end) < 1e-8) return;
        if (kind != Kind.SINGLE) ACTIVE.computeIfAbsent(player, ignored -> new ArrayList<>()).add(this);
        StarFantasyBossNetwork.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new StaffBeamMessage(level.dimension().location(), player.getId(), origin, end, start, kind, color, form));
        pulse(player, 0);
    }

    static void tick(ServerPlayer player, long now) {
        var list = ACTIVE.get(player);
        if (list == null) return;
        for (StaffBeam beam : java.util.List.copyOf(list)) {
            long age = now - beam.start;
            boolean sweep = beam.kind == Kind.SWEEP;
            int last = sweep ? beam.form.sweepTicks : 14;
            if (player.serverLevel() != beam.level || !player.isAlive() || age > last) list.remove(beam);
            else if (age > 0 && (sweep || age % 2 == 0)) {
                if (age == last) list.remove(beam);
                beam.pulse(player, age);
            }
        }
        if (list.isEmpty()) ACTIVE.remove(player, list);
    }

    static void remove(ServerPlayer player) { ACTIVE.remove(player); }
    static void clear() { ACTIVE.clear(); }

    private void pulse(ServerPlayer player, long age) {
        if (kind == Kind.SWEEP) {
            var sweep = new StaffSweep(origin, end, form);
            Vec3 center = sweep.center(age), half = sweep.right().scale(StaffSweep.HALF_WIDTH);
            scan(player, center.subtract(half), center.add(half), sweep.forward(), new Vec3(0, StaffSweep.HALF_HEIGHT, 0));
            return;
        }
        hit.clear();
        Vec3 axis = end.subtract(origin).normalize();
        Vec3 damageStart = origin.subtract(axis.scale(2));
        Vec3 right = new Vec3(axis.z, 0, -axis.x);
        right = right.lengthSqr() < 1e-12 ? new Vec3(1,0,0) : right.normalize();
        scan(player, damageStart, end, right, axis.cross(right));
    }

    private void scan(ServerPlayer player, Vec3 from, Vec3 to, Vec3 across, Vec3 up) {
        var source = level.damageSources().indirectMagic(player, player);
        AABB bounds = new AABB(from, to).inflate(Math.max(1.42, up.length() + 1e-6));
        for (Entity part : level.getEntities(player, bounds)) {
            LivingEntity target = attackTarget(player, part);
            if (target == null || hit.contains(target.getId())
                    || !PlayerAreaTargeting.canTarget(player, target) && part != aimed
                    || !intersects(part.getBoundingBox(), from, to, across, up)) continue;
            if (kind != Kind.SWEEP) hit.add(target.getId());
            if (PolearmKnockback.hurtWithoutKnockback(part, target, source, (float)(attack * multiplier * speedScale(player)))) {
                if (kind == Kind.SWEEP) {
                    hit.add(target.getId());
                    PolearmKnockback.staffSweep(target, across);
                }
                player.setLastHurtMob(target);
                if (dreamMaker) DreamMakerClaw.onStaffHit(player, target, attack);
            }
        }
    }

    static boolean intersects(AABB box, Vec3 start, Vec3 end, Vec3 right, Vec3 up) {
        Vec3 length = end.subtract(start).scale(.5);
        Vec3 delta = box.getCenter().subtract(start.add(length));
        Vec3 half = new Vec3(box.getXsize(), box.getYsize(), box.getZsize()).scale(.5);
        Vec3[] world = {new Vec3(1,0,0), new Vec3(0,1,0), new Vec3(0,0,1)};
        for (Vec3 axis : world)
            if (separates(axis, delta, half, right, up, length)) return false;
        for (Vec3 axis : new Vec3[]{right, up, length}) {
            if (separates(axis, delta, half, right, up, length)) return false;
            for (Vec3 w : world)
                if (separates(axis.cross(w), delta, half, right, up, length)) return false;
        }
        return true;
    }

    private static boolean separates(Vec3 axis, Vec3 delta, Vec3 half, Vec3 right, Vec3 up, Vec3 length) {
        double r = half.x * Math.abs(axis.x) + half.y * Math.abs(axis.y) + half.z * Math.abs(axis.z)
                + Math.abs(axis.dot(right)) + Math.abs(axis.dot(up)) + Math.abs(axis.dot(length));
        return Math.abs(delta.dot(axis)) > r + 1e-8;
    }
}
