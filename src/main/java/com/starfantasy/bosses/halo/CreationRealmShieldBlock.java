package com.starfantasy.bosses.halo;

import com.starfantasy.bosses.outworld.OutWorldShieldGridBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CreationRealmShieldBlock extends OutWorldShieldGridBlock {
    public CreationRealmShieldBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
