package com.starfantasy.bosses.block;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class RuinGraderAltarBlock extends Block {
    public enum Quarter implements StringRepresentable {
        NORTH_WEST(0, 0), NORTH_EAST(1, 0), SOUTH_WEST(0, 1), SOUTH_EAST(1, 1);
        final int x, z;

        Quarter(int x, int z) { this.x = x; this.z = z; }
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        private static Quarter at(int x, int z) {
            return z == 0 ? (x == 0 ? NORTH_WEST : NORTH_EAST) : (x == 0 ? SOUTH_WEST : SOUTH_EAST);
        }
    }

    public static final EnumProperty<Quarter> QUARTER = EnumProperty.create("quarter", Quarter.class);

    public RuinGraderAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(QUARTER, Quarter.NORTH_WEST)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(QUARTER, BlockStateProperties.HORIZONTAL_FACING);
    }

    public static BlockPos origin(BlockState state, BlockPos pos) {
        Quarter q = state.getValue(QUARTER);
        return pos.offset(-q.x, 0, -q.z);
    }

    public boolean complete(Level level, BlockPos origin, BlockState clicked) {
        for (Quarter q : Quarter.values()) {
            BlockPos part = origin.offset(q.x, 0, q.z);
            if (!level.hasChunkAt(part) || !level.getBlockState(part).equals(clicked.setValue(QUARTER, q))) return false;
        }
        return true;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        var level = context.getLevel();
        var player = context.getPlayer();
        var collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);
        for (Quarter q : Quarter.values()) {
            if (q == Quarter.NORTH_WEST) continue;
            BlockPos pos = context.getClickedPos().offset(q.x, 0, q.z);
            if (!level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).canBeReplaced(BlockPlaceContext.at(context, pos, Direction.UP))
                    || !level.isUnobstructed(state, pos, collision)
                    || player != null && !player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())) return null;
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos origin, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        for (Quarter q : Quarter.values()) {
            if (q != Quarter.NORTH_WEST) level.setBlock(origin.offset(q.x, 0, q.z), state.setValue(QUARTER, q), UPDATE_ALL);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (level.isClientSide || next.is(this)) return;
        BlockPos origin = origin(state, pos);
        for (Quarter q : Quarter.values()) {
            BlockPos part = origin.offset(q.x, 0, q.z);
            if (!part.equals(pos) && level.getBlockState(part).equals(state.setValue(QUARTER, q))) {
                level.setBlock(part, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
            }
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Quarter q = state.getValue(QUARTER);
        Quarter rotated = switch (rotation) {
            case NONE -> q;
            case CLOCKWISE_90 -> Quarter.at(1 - q.z, q.x);
            case CLOCKWISE_180 -> Quarter.at(1 - q.x, 1 - q.z);
            case COUNTERCLOCKWISE_90 -> Quarter.at(q.z, 1 - q.x);
        };
        return state.setValue(QUARTER, rotated).setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        Quarter q = state.getValue(QUARTER);
        Quarter mirrored = switch (mirror) {
            case NONE -> q;
            case LEFT_RIGHT -> Quarter.at(q.x, 1 - q.z);
            case FRONT_BACK -> Quarter.at(1 - q.x, q.z);
        };
        return state.setValue(QUARTER, mirrored).setValue(BlockStateProperties.HORIZONTAL_FACING,
                mirror.mirror(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
}
