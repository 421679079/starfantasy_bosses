package com.starfantasy.bosses.block;

import java.util.ArrayList;
import java.util.List;

import com.starfantasy.bosses.registry.StarFantasyBossItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class ExostriderGiantFigureBlock extends AbstractExostriderFigureBlock {
    public static final int FIGURE_COUNT = 4;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 14);
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, 4);
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, 9);
    private final boolean large;

    public ExostriderGiantFigureBlock(Properties properties) {
        this(properties, false);
    }

    public ExostriderGiantFigureBlock(Properties properties, boolean large) {
        super(properties);
        this.large = large;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(PART, width() / 2).setValue(DEPTH, depth() / 2).setValue(HEIGHT, 0));
    }

    public int width() { return large ? 15 : 9; }
    public int depth() { return large ? 5 : 3; }
    public int height() { return large ? 10 : 6; }
    public float modelScale() { return large ? 6F : 3.6F; }
    public int diamondCount() { return width() * depth() * height() - FIGURE_COUNT; }

    public static BlockPos anchor(BlockState state, BlockPos pos) {
        var statue = (ExostriderGiantFigureBlock)state.getBlock();
        return pos.relative(state.getValue(FACING).getClockWise(), statue.width() / 2 - state.getValue(PART))
                .relative(state.getValue(FACING), statue.depth() / 2 - state.getValue(DEPTH)).below(state.getValue(HEIGHT));
    }

    public BlockPos partPosition(BlockPos base, Direction facing, int part, int depth, int height) {
        return base.relative(facing.getClockWise(), part - width() / 2).relative(facing, depth - depth() / 2).above(height);
    }

    public static boolean isAnchor(BlockState state) {
        var statue = (ExostriderGiantFigureBlock)state.getBlock();
        return state.getValue(PART) == statue.width() / 2 && state.getValue(DEPTH) == statue.depth() / 2 && state.getValue(HEIGHT) == 0;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (ExostriderFigureStructure.isChanging()) return state;
        BlockPos base = anchor(state, pos);
        BlockState center = level.getBlockState(base);
        if (!center.is(this) || !isAnchor(center) || center.getValue(FACING) != state.getValue(FACING)) return Blocks.AIR.defaultBlockState();
        return state;
    }

    @Override
    protected BlockPos figureAnchor(BlockState state, BlockPos pos) { return anchor(state, pos); }

    @Override
    protected List<BlockPos> figureParts(BlockState state, BlockPos base) {
        return ExostriderFigureStructure.parts(base, state.getValue(FACING), this);
    }

    @Override
    protected List<ItemStack> materialDrops(BlockEntity anchorEntity) {
        int figures = anchorEntity instanceof ExostriderFigureBlockEntity figure
                ? figure.materialFigureCount() : FIGURE_COUNT;
        var drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(StarFantasyBossItemRegistry.EXOSTRIDER_FIGURE.get(), figures));
        for (int remaining = width() * depth() * height() - figures; remaining > 0; remaining -= 64) {
            drops.add(new ItemStack(Items.DIAMOND_BLOCK, Math.min(64, remaining)));
        }
        return drops;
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
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(StarFantasyBossItemRegistry.EXOSTRIDER_FIGURE.get());
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) { return false; }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, DEPTH, HEIGHT);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(PART, mirror == Mirror.NONE ? state.getValue(PART) : width() - 1 - state.getValue(PART));
    }
}
