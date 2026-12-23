package com.starfantasy.bosses.worldgen;

import com.starfantasy.bosses.compat.waystones.AntitowerWaystonesCompat;
import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class TempleWaystoneMarkerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private final String destination;

    public TempleWaystoneMarkerBlock(Properties properties, String destination) {
        super(properties);
        this.destination = destination;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MarkerEntity(pos, state);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
        AntitowerWaystonesCompat.place(level, pos, state.getValue(FACING), destination);
    }

    public static final class MarkerEntity extends BlockEntity {
        public MarkerEntity(BlockPos pos, BlockState state) {
            super(StarFantasyBossBlockEntityRegistry.TEMPLE_WAYSTONE_MARKER.get(), pos, state);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level instanceof ServerLevel server) {
                server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            }
        }
    }
}
