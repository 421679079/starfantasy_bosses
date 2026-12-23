package com.starfantasy.bosses.gravity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GravityPhysics {
    public static Vec3 collide(Entity entity, Vec3 wanted) {
        AABB bounds = entity.getBoundingBox();
        double step = entity.getStepHeight();
        var entities = entity.level().getEntityCollisions(entity, bounds.expandTowards(wanted).expandTowards(0, -step, 0));
        Vec3 clipped = Entity.collideBoundingBox(entity, wanted, bounds, entity.level(), entities);
        boolean ceiling = entity.onGround() || wanted.y > 0 && clipped.y != wanted.y;
        if (step <= 0 || !ceiling || clipped.x == wanted.x && clipped.z == wanted.z) return clipped;
        Vec3 down = Entity.collideBoundingBox(entity, new Vec3(0, -step, 0), bounds, entity.level(), entities);
        Vec3 along = Entity.collideBoundingBox(entity, new Vec3(wanted.x, 0, wanted.z), bounds.move(down), entity.level(), entities);
        if (along.horizontalDistanceSqr() <= clipped.horizontalDistanceSqr()) return clipped;
        Vec3 advance = down.add(along);
        Vec3 settle = Entity.collideBoundingBox(entity, new Vec3(0, wanted.y - advance.y, 0), bounds.move(advance), entity.level(), entities);
        return advance.add(settle);
    }

    public static Vec3 keepCeilingEdge(Player player, Vec3 wanted, MoverType type) {
        if (player.getAbilities().flying || !player.isShiftKeyDown() || wanted.y < 0
                || type != MoverType.SELF && type != MoverType.PLAYER) return wanted;
        double step = Math.max(.05, player.maxUpStep());
        if (!player.onGround() && player.level().noCollision(player, player.getBoundingBox().move(0, step, 0))) return wanted;
        double x = wanted.x, z = wanted.z;
        while (x != 0 && player.level().noCollision(player, player.getBoundingBox().move(x, step, 0))) x = shrink(x);
        while (z != 0 && player.level().noCollision(player, player.getBoundingBox().move(0, step, z))) z = shrink(z);
        while (x != 0 && z != 0 && player.level().noCollision(player, player.getBoundingBox().move(x, step, z))) { x = shrink(x); z = shrink(z); }
        return new Vec3(x, wanted.y, z);
    }
    private static double shrink(double value) { return Math.abs(value) <= .05 ? 0 : value - Math.copySign(.05, value); }
    private GravityPhysics() {}
}
