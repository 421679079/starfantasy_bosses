package com.starfantasy.bosses.entity.yaya;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class YayaNavigation extends GroundPathNavigation {
    private boolean allowedToOpen;

    YayaNavigation(Mob pet, Level level) {
        super(pet, level);
    }

    @Override
    protected PathFinder createPathFinder(int searchLimit) {
        nodeEvaluator = new WalkNodeEvaluator() {
            @Override
            public BlockPathTypes getBlockPathType(BlockGetter world, int x, int y, int z) {
                BlockPathTypes type = super.getBlockPathType(world, x, y, z);
                if (allowedToOpen && type == BlockPathTypes.FENCE
                        && world.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof FenceGateBlock)
                    return BlockPathTypes.DOOR_WOOD_CLOSED;
                return type;
            }

            @Override
            public int getNeighbors(Node[] neighbors, Node from) {
                int count = super.getNeighbors(neighbors, from);
                BlockPos start = new BlockPos(from.x, from.y, from.z);
                double startHeight = getFloorLevel(start);
                int kept = 0;
                for (int i = 0; i < count; i++) {
                    Node next = neighbors[i];
                    BlockPos end = new BlockPos(next.x, next.y, next.z);
                    if (getFloorLevel(end) > startHeight + 0.01
                            && (level.getBlockState(end).is(BlockTags.STAIRS)
                                || level.getBlockState(end.below()).is(BlockTags.STAIRS)
                                || level.getBlockState(start).is(BlockTags.STAIRS)
                                || level.getBlockState(start.below()).is(BlockTags.STAIRS))) {
                        continue;
                    }
                    neighbors[kept++] = next;
                }
                return kept;
            }
        };
        nodeEvaluator.setCanPassDoors(true);
        nodeEvaluator.setCanOpenDoors(false);
        return new PathFinder(nodeEvaluator, searchLimit);
    }

    @Override public void setCanOpenDoors(boolean enabled) {
        allowedToOpen = enabled;
        super.setCanOpenDoors(enabled);
    }

    private boolean canOpen(BlockState state) {
        return allowedToOpen && (DoorBlock.isWoodenDoor(state) || state.getBlock() instanceof FenceGateBlock);
    }

    Path findInteractionPath(BlockPos target, BlockPos otherHalf, double distance) {
        var view = new PathNavigationRegion(level, target.offset(-1, -2, -1), target.offset(1, 1, 1));
        Set<BlockPos> approaches = new HashSet<>();
        for (BlockPos stand : BlockPos.betweenClosed(target.offset(-1, -1, -1), target.offset(1, 1, 1))) {
            if (stand.equals(target) || stand.equals(otherHalf) || !level.hasChunkAt(stand)) continue;
            Vec3 feet = new Vec3(stand.getX() + .5, WalkNodeEvaluator.getFloorLevel(view, stand), stand.getZ() + .5);
            if (!target.closerToCenterThan(feet, distance)) continue;
            boolean opensDoor = canOpen(view.getBlockState(stand));
            var trace = new ClipContext(feet.add(0, mob.getEyeHeight(), 0), Vec3.atCenterOf(target),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob) {
                @Override public VoxelShape getBlockShape(BlockState state, BlockGetter blocks, BlockPos testPos) {
                    return opensDoor && testPos.equals(stand) ? Shapes.empty() : super.getBlockShape(state, blocks, testPos);
                }
            };
            var hit = view.clip(trace);
            if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target) || hit.getBlockPos().equals(otherHalf))
                approaches.add(stand.immutable());
        }
        if (approaches.isEmpty()) return null;
        Path route = createPath(approaches, 0);
        return route != null && route.canReach() ? route : null;
    }

    boolean finishInteractionApproach(Path route) {
        if (route == null || !route.isDone() || route.getEndNode() == null
                || !level.hasChunkAt(route.getEndNode().asBlockPos())) return false;
        Vec3 endpoint = route.getEntityPosAtNode(mob, route.getNodeCount() - 1);
        double remaining = endpoint.distanceToSqr(mob.position());
        if (remaining < .0025 || remaining > 1.25 * 1.25) return false;
        mob.getMoveControl().setWantedPosition(endpoint.x, endpoint.y, endpoint.z, 1);
        return true;
    }

    @Override public void tick() {
        var route = getPath();
        if (allowedToOpen && !level.isClientSide && route != null && !route.isDone()) {
            int next = route.getNextNodeIndex();
            for (int i = Math.max(0, next - 1); i < Math.min(route.getNodeCount(), next + 2); i++) {
                BlockPos pos = route.getNode(i).asBlockPos();
                if (!pos.closerToCenterThan(mob.position(), 2.5) || !level.hasChunkAt(pos)) continue;
                if (!openAt(pos)) openAt(pos.above());
            }
        }
        super.tick();
    }

    private boolean openAt(BlockPos pos) {
        var state = level.getBlockState(pos);
        if (DoorBlock.isWoodenDoor(level, pos) && state.getBlock() instanceof DoorBlock door) {
            if (!state.getValue(DoorBlock.OPEN)) door.setOpen(mob, level, state, pos, true);
            return true;
        }
        if (state.getBlock() instanceof FenceGateBlock) {
            if (!state.getValue(FenceGateBlock.OPEN)) {
                var open = state.setValue(FenceGateBlock.OPEN, true);
                level.setBlock(pos, open, Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 1F, .9F + mob.getRandom().nextFloat() * .1F);
                level.gameEvent(GameEvent.BLOCK_OPEN, pos, GameEvent.Context.of(mob, open));
            }
            return true;
        }
        return false;
    }
}
