package com.starfantasy.bosses.combat.polearm;

import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

final class GroundDashMovement {
    private static final double EPS = 1e-5;

    private GroundDashMovement() {}

    static boolean startsOnGround(Player player) {
        return player.onGround() || player.getDeltaMovement().y <= 0
                && !PolearmItems.inSustainedFlightOrWater(player) && !PolearmItems.hasClearance(player, EPS);
    }

    static boolean move(Player player, Vec3 forward, double distance) {
        int slices = (int)Math.ceil(distance * 8);
        Vec3 step = forward.scale(distance / slices);
        for (int i = 0; i < slices; i++) {
            AABB body = player.getBoundingBox();
            AABB next = body.move(step);
            AABB probe = next.move(0, 1, 0);
            double depth = -2 - EPS;
            double dy = 1 + Shapes.collide(Direction.Axis.Y, probe,
                    player.level().getBlockCollisions(player, probe.expandTowards(0, depth, 0)), depth);
            if (dy < -1 - EPS / 2 || dy > 1 + EPS
                    || dy > EPS && !player.level().noCollision(player, body.expandTowards(0, dy, 0))
                    || !player.level().noCollision(player, next.move(0, Math.max(0, dy), 0))) {
                return false;
            }
            Vec3 from = player.position();
            if (dy > EPS) player.move(MoverType.SELF, new Vec3(0, dy, 0));
            player.move(MoverType.SELF, step);
            if (dy < -EPS) player.move(MoverType.SELF, new Vec3(0, dy, 0));
            if (player.position().distanceToSqr(from.add(step).add(0, dy, 0)) > EPS * EPS) {
                return false;
            }
        }
        return true;
    }
}
