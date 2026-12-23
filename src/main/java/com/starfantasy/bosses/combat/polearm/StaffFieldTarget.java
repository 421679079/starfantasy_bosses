package com.starfantasy.bosses.combat.polearm;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

record StaffFieldTarget(Vec3 center, Entity manualTarget) {
    static StaffFieldTarget locate(ServerPlayer player, StaffView view, int reach, int depth) {
        var pick = StaffBeam.sight(player, view, reach).pick();
        Vec3 point = pick == null ? forwardPlacement(player, view) : pick.part().position();
        return new StaffFieldTarget(StaffBeam.floorBelow(player, point, depth),
                pick != null && pick.direct() ? pick.part() : null);
    }

    private static Vec3 forwardPlacement(ServerPlayer player, StaffView view) {
        Vec3 forward = view.horizontalForward(player);
        Vec3 eye = player.getEyePosition();
        Vec3 feet = player.position().add(forward.scale(6));
        Vec3 end = feet.add(0, .02, 0);
        Vec3 hit = StaffBeam.clip(player, eye, end);
        if (hit.distanceToSqr(end) > 1e-8) hit = hit.add(eye.subtract(hit).normalize().scale(.015));
        return StaffBeam.clip(player, hit, new Vec3(hit.x, feet.y, hit.z));
    }
}
