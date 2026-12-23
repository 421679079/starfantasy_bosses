package com.starfantasy.mirrorboss.block;

import com.starfantasy.mirrorboss.entity.furniture.PowerChairSeatEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class PowerChairBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final double SEAT_HEIGHT = 0.375D;
    private static final double BOSS_SEAT_FORWARD_OFFSET = 0.4D;
    private static final double BOSS_COMBAT_EXIT_FORWARD_OFFSET = 1.15D;

    private static final VoxelShape NORTH_SHAPE = Shapes.or(
            Block.box(1.0D, 0.0D, 1.0D, 3.8D, 7.0D, 4.2D),
            Block.box(12.2D, 0.0D, 1.0D, 15.0D, 7.0D, 4.2D),
            Block.box(1.8D, 0.0D, 11.8D, 4.0D, 9.0D, 14.5D),
            Block.box(12.0D, 0.0D, 11.8D, 14.2D, 9.0D, 14.5D),
            Block.box(1.5D, 6.0D, 2.0D, 14.5D, 9.0D, 13.2D),
            Block.box(0.5D, 9.0D, 2.5D, 2.5D, 12.2D, 13.8D),
            Block.box(13.5D, 9.0D, 2.5D, 15.5D, 12.2D, 13.8D),
            Block.box(1.0D, 8.0D, 12.0D, 15.0D, 24.0D, 14.5D)
    );
    private static final VoxelShape EAST_SHAPE = rotateClockwise(NORTH_SHAPE);
    private static final VoxelShape SOUTH_SHAPE = rotateClockwise(EAST_SHAPE);
    private static final VoxelShape WEST_SHAPE = rotateClockwise(SOUTH_SHAPE);

    public PowerChairBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(FACING));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer)) {
            return InteractionResult.CONSUME;
        }
        if (player.isPassenger()) {
            return InteractionResult.CONSUME;
        }

        PowerChairSeatEntity existingSeat = findSeat(level, pos);
        if (existingSeat != null) {
            if (!existingSeat.getPassengers().isEmpty()) {
                return InteractionResult.CONSUME;
            }
            existingSeat.discard();
        }

        Direction facing = state.getValue(FACING);
        PowerChairSeatEntity seat = new PowerChairSeatEntity(level, pos, facing, seatPosition(pos, facing));
        level.addFreshEntity(seat);
        if (!player.startRiding(seat, true)) {
            seat.discard();
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()) {
            for (PowerChairSeatEntity seat : findSeats(level, pos)) {
                seat.releaseAndDiscard();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public static PowerChairSeatEntity findSeat(Level level, BlockPos pos) {
        List<PowerChairSeatEntity> seats = findSeats(level, pos);
        return seats.isEmpty() ? null : seats.get(0);
    }

    public static List<PowerChairSeatEntity> findSeats(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(PowerChairSeatEntity.class, new AABB(pos).inflate(0.25D),
                seat -> seat.isForChair(pos));
    }

    public static Vec3 seatPosition(BlockPos pos, Direction facing) {
        return new Vec3(pos.getX() + 0.5D, pos.getY() + SEAT_HEIGHT, pos.getZ() + 0.5D);
    }

    public static Vec3 bossSeatPosition(BlockPos pos, Direction facing) {
        return seatPosition(pos, facing).add(forwardOffset(facing, BOSS_SEAT_FORWARD_OFFSET));
    }

    public static Vec3 bossCombatExitPosition(BlockPos pos, Direction facing, double y) {
        return new Vec3(pos.getX() + 0.5D, y, pos.getZ() + 0.5D)
                .add(forwardOffset(facing, BOSS_COMBAT_EXIT_FORWARD_OFFSET));
    }

    private static Vec3 forwardOffset(Direction facing, double distance) {
        return Vec3.atLowerCornerOf(facing.getNormal()).scale(distance);
    }

    private static VoxelShape shapeFor(Direction facing) {
        return switch (facing) {
            case EAST -> EAST_SHAPE;
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }

    private static VoxelShape rotateClockwise(VoxelShape shape) {
        final VoxelShape[] rotated = {Shapes.empty()};
        shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                rotated[0] = Shapes.or(rotated[0], Shapes.box(1.0D - maxZ, minY, minX,
                        1.0D - minZ, maxY, maxX)));
        return rotated[0].optimize();
    }
}
