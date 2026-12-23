package com.starfantasy.bosses.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.*;

public final class FoundryLaserGateBlock extends Block {
    private static final VoxelShape ACROSS_X = box(0,0,7.5,16,16,8.5);
    private static final VoxelShape ACROSS_Z = box(7.5,0,0,8.5,16,16);
    public FoundryLaserGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.OPEN,true)
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(BlockStateProperties.OPEN,BlockStateProperties.HORIZONTAL_AXIS);
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(BlockStateProperties.OPEN)) return Shapes.empty();
        return state.getValue(BlockStateProperties.HORIZONTAL_AXIS)==Direction.Axis.X ? ACROSS_X : ACROSS_Z;
    }
    @Override public BlockState rotate(BlockState state, Rotation rot) {
        return rot==Rotation.CLOCKWISE_90 || rot==Rotation.COUNTERCLOCKWISE_90 ? state.cycle(BlockStateProperties.HORIZONTAL_AXIS) : state;
    }
}
