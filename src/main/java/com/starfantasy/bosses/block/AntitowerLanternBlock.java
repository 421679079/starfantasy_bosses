package com.starfantasy.bosses.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AntitowerLanternBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(5, 8, 5, 11, 15, 11), Block.box(6, 6, 6, 10, 8, 10));

    public AntitowerLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
