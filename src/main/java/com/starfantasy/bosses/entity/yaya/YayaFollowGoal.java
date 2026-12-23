package com.starfantasy.bosses.entity.yaya;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class YayaFollowGoal extends Goal {
    private static final int STOP_DISTANCE = 2;
    private static final int START_DISTANCE = 6;
    private static final int TELEPORT_DISTANCE = 10;
    private static final double SPEED = 1.1;
    private static final List<BlockPos> LANDING_OFFSETS = landingOffsets();
    private final YayaEntity pet;
    private int recalculate;
    private int missedPaths;

    YayaFollowGoal(YayaEntity pet) {
        this.pet = pet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        return ownerToFollow(START_DISTANCE) != null;
    }

    @Override public boolean canContinueToUse() {
        return ownerToFollow(STOP_DISTANCE) != null;
    }

    private LivingEntity ownerToFollow(int distance) {
        if (!pet.isTame() || pet.mode() != YayaEntity.Mode.FOLLOW || pet.isConsuming() || pet.isBeingManaged()
                || pet.isOrderedToSit() || pet.isPassenger() || pet.isLeashed()) return null;
        LivingEntity owner = pet.getOwner();
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == pet.level()
                && !pet.closerThan(owner, distance) ? owner : null;
    }

    @Override public void start() {
        recalculate = 0;
        missedPaths = 0;
    }

    @Override public void stop() {
        pet.getNavigation().stop();
    }

    @Override public void tick() {
        LivingEntity owner = ownerToFollow(STOP_DISTANCE);
        if (owner == null) return;
        pet.getLookControl().setLookAt(owner, 20, pet.getMaxHeadXRot());
        if (--recalculate > 0) return;
        recalculate = adjustedTickDelay(10);

        if ((!pet.closerThan(owner, TELEPORT_DISTANCE) || missedPaths >= 3) && teleportNear(pet, owner)) return;
        var navigation = pet.getNavigation();
        var direct = navigation.createPath(owner, 1);
        if (direct != null && direct.canReach() && navigation.moveTo(direct, SPEED)) {
            missedPaths = 0;
            return;
        }
        missedPaths++;
        if (direct != null && direct.getEndNode() != null
                && Vec3.atBottomCenterOf(direct.getEndNode().asBlockPos()).distanceToSqr(owner.position())
                    < pet.distanceToSqr(owner) && navigation.moveTo(direct, SPEED)) return;
        Vec3 waypoint = DefaultRandomPos.getPosTowards(pet, 8, 4, owner.position(), Math.PI / 2);
        if (waypoint != null && waypoint.distanceToSqr(owner.position()) < pet.distanceToSqr(owner))
            navigation.moveTo(waypoint.x, waypoint.y, waypoint.z, SPEED);
    }

    static boolean teleportNear(YayaEntity pet, LivingEntity owner) {
        if (!(pet.level() instanceof ServerLevel level)) return false;
        Vec3 landing = findLanding(pet, owner, level);
        if (landing == null) return false;
        pet.moveForFollow(landing);
        return true;
    }

    static Vec3 findLanding(YayaEntity pet, LivingEntity owner, ServerLevel level) {
        BlockPos center = owner.blockPosition();
        var dimensions = pet.getDimensions(pet.getPose());
        for (BlockPos offset : LANDING_OFFSETS) {
            BlockPos pos = center.offset(offset);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getWorldBorder().isWithinBounds(pos)) continue;
            if (WalkNodeEvaluator.getBlockPathTypeStatic(level, pos.mutable()) != BlockPathTypes.WALKABLE
                    || level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock) continue;
            Vec3 landing = Vec3.atBottomCenterOf(pos);
            AABB box = dimensions.makeBoundingBox(landing);
            if (!box.intersects(owner.getBoundingBox()) && level.noCollision(pet, box)) return landing;
        }
        return null;
    }

    private static List<BlockPos> landingOffsets() {
        List<BlockPos> offsets = new ArrayList<>();
        for (int y = -2; y <= 2; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (x != 0 || z != 0) offsets.add(new BlockPos(x, y, z));
                }
            }
        }
        offsets.sort(Comparator.comparingInt(pos -> Math.abs(pos.getY()) * 8
                + Math.abs(pos.getX() * pos.getX() + pos.getZ() * pos.getZ() - 4)));
        return List.copyOf(offsets);
    }
}
