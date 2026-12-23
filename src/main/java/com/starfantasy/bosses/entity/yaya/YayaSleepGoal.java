package com.starfantasy.bosses.entity.yaya;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.pathfinder.Path;

final class YayaSleepGoal extends Goal {
    private static final double INTERACT_DISTANCE = 1.85;
    private final YayaEntity pet;
    private final Map<BlockPos, Long> unreachable = new HashMap<>();
    private BlockPos bed;
    private Path path;
    private long nextSearch, giveUpAt;

    YayaSleepGoal(YayaEntity pet) {
        this.pet = pet;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        if (!pet.onGround() || !pet.canSeekBed() || !(pet.level() instanceof ServerLevel world)) return false;
        long now = world.getGameTime();
        if (now < nextSearch) return false;
        var area = pet.workArea();
        if (area == null) return false;
        unreachable.values().removeIf(until -> now >= until);
        BlockPos petPos = pet.blockPosition();
        var poi = world.getPoiManager();
        var candidates = area.loadedChunks(world)
                .flatMap(chunk -> poi.getInChunk(type -> type.is(PoiTypes.HOME), chunk.getPos(), PoiManager.Occupancy.ANY))
                .map(PoiRecord::getPos)
                .filter(pos -> area.contains(pos) && !unreachable.containsKey(pos) && isAvailableBed(world, pos))
                .sorted(Comparator.comparingDouble(petPos::distSqr))
                .toList();
        var navigation = (YayaNavigation)pet.getNavigation();
        for (BlockPos candidate : candidates) {
            BlockPos foot = footOf(world, candidate);
            boolean beside = besideBed(candidate, foot);
            Path route = beside ? null : navigation.findInteractionPath(candidate, foot, INTERACT_DISTANCE);
            if (beside || route != null) {
                bed = candidate;
                path = route;
                nextSearch = now + 20;
                return true;
            }
            rejectBed(candidate);
        }
        nextSearch = now + 100;
        return false;
    }

    @Override public void start() {
        giveUpAt = pet.level().getGameTime() + 160;
        if (path != null) pet.getNavigation().moveTo(path, 1);
    }

    @Override public boolean canContinueToUse() {
        if (bed == null || !pet.canSeekBed()) return false;
        var area = pet.workArea();
        return area != null && area.contains(bed) && isAvailableBed(pet.level(), bed);
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        if (bed == null) return;
        if (!canContinueToUse()) {
            stop();
            return;
        }
        var navigation = (YayaNavigation)pet.getNavigation();
        if (besideBed(bed, footOf(pet.level(), bed))) {
            pet.startSleeping(bed);
            bed = null;
        } else if (pet.level().getGameTime() >= giveUpAt || (navigation.isDone() && !navigation.finishInteractionApproach(path))) {
            rejectBed(bed);
            stop();
        }
    }

    @Override public void stop() {
        pet.getNavigation().stop();
        bed = null;
        path = null;
    }

    boolean isSeeking() { return bed != null; }

    private void rejectBed(BlockPos pos) { unreachable.put(pos, pet.level().getGameTime() + 600); }

    private boolean besideBed(BlockPos head, BlockPos foot) {
        return Math.abs(pet.getY() - head.getY()) < 1.25 && head.closerToCenterThan(pet.position(), INTERACT_DISTANCE)
                && pet.canReachFromHere(head, foot);
    }

    private static BlockPos footOf(Level world, BlockPos head) {
        return head.relative(BedBlock.getConnectedDirection(world.getBlockState(head)));
    }

    private static boolean isAvailableBed(Level world, BlockPos pos) {
        return isBed(world, pos) && !world.getBlockState(pos).getValue(BedBlock.OCCUPIED);
    }

    static boolean isBed(Level world, BlockPos head) {
        if (!world.hasChunkAt(head)) return false;
        var state = world.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD) return false;
        BlockPos foot = head.relative(BedBlock.getConnectedDirection(state));
        if (!world.hasChunkAt(foot)) return false;
        var other = world.getBlockState(foot);
        return other.is(state.getBlock()) && other.getValue(BedBlock.PART) == BedPart.FOOT
                && other.getValue(BedBlock.FACING) == state.getValue(BedBlock.FACING);
    }
}
