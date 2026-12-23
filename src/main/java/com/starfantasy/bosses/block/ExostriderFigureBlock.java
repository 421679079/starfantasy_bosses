package com.starfantasy.bosses.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class ExostriderFigureBlock extends AbstractExostriderFigureBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty SMALL = BooleanProperty.create("small");

    public ExostriderFigureBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER).setValue(PART, 1).setValue(SMALL, false));
    }

    public static BlockPos anchor(BlockState state, BlockPos pos) {
        return pos.relative(state.getValue(FACING).getClockWise(), 1 - state.getValue(PART))
                .below(state.getValue(HALF) == DoubleBlockHalf.UPPER ? 1 : 0);
    }

    public static BlockPos partPos(BlockPos anchor, Direction facing, int part, DoubleBlockHalf half) {
        return anchor.relative(facing.getClockWise(), part - 1).above(half == DoubleBlockHalf.UPPER ? 1 : 0);
    }

    public static boolean isAnchor(BlockState state) {
        return state.getValue(PART) == 1 && state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing)
                .setValue(SMALL, context.getPlayer() != null && context.getPlayer().isShiftKeyDown());
        CollisionContext collision = context.getPlayer() == null ? CollisionContext.empty() : CollisionContext.of(context.getPlayer());
        if (state.getValue(SMALL)) {
            return level.isUnobstructed(state, pos, collision) ? state : null;
        }
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            for (int part = 0; part < 3; part++) {
                BlockPos target = partPos(pos, facing, part, half);
                if (level.isOutsideBuildHeight(target) || !level.getWorldBorder().isWithinBounds(target)
                        || !level.getBlockState(target).canBeReplaced(context)
                        || !level.isUnobstructed(state, target, collision)) return null;
            }
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (state.getValue(SMALL)) {
            level.scheduleTick(pos, this, 1);
            return;
        }
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            for (int part = 0; part < 3; part++) {
                BlockPos target = partPos(pos, state.getValue(FACING), part, half);
                if (!target.equals(pos)) level.setBlock(target, state.setValue(PART, part).setValue(HALF, half), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            }
        }
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            for (int part = 0; part < 3; part++) {
                BlockPos target = partPos(pos, state.getValue(FACING), part, half);
                level.getBlockState(target).updateNeighbourShapes(level, target, UPDATE_ALL);
                level.updateNeighborsAt(target, this);
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SMALL)) ExostriderFigureStructure.tryMerge(level, pos, state.getValue(FACING));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (ExostriderFigureStructure.isChanging()) return state;
        BlockPos base = anchor(state, pos);
        if (state.getValue(SMALL)) return state;
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            for (int part = 0; part < 3; part++) {
                BlockState other = level.getBlockState(partPos(base, state.getValue(FACING), part, half));
                if (!other.is(this) || other.getValue(SMALL) || other.getValue(FACING) != state.getValue(FACING)
                        || other.getValue(PART) != part || other.getValue(HALF) != half) return Blocks.AIR.defaultBlockState();
            }
        }
        return state;
    }

    @Override
    protected BlockPos figureAnchor(BlockState state, BlockPos pos) { return anchor(state, pos); }

    @Override
    protected List<BlockPos> figureParts(BlockState state, BlockPos base) {
        if (state.getValue(SMALL)) return List.of(base);
        var parts = new ArrayList<BlockPos>(6);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            for (int part = 0; part < 3; part++) parts.add(partPos(base, state.getValue(FACING), part, half));
        }
        return parts;
    }

    @Override
    protected List<ItemStack> materialDrops(BlockEntity anchorEntity) {
        return List.of(new ItemStack(this));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return isAnchor(state) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isAnchor(state) ? new ExostriderFigureBlockEntity(pos, state) : null;
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return false;
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, PART, SMALL);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(PART, mirror == Mirror.NONE ? state.getValue(PART) : 2 - state.getValue(PART));
    }
}
