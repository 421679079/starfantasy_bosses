package com.starfantasy.bosses.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public abstract class AbstractExostriderFigureBlock extends BaseEntityBlock {
    protected AbstractExostriderFigureBlock(Properties properties) {
        super(properties);
    }

    protected abstract BlockPos figureAnchor(BlockState state, BlockPos pos);
    protected abstract List<BlockPos> figureParts(BlockState state, BlockPos base);
    protected abstract List<ItemStack> materialDrops(BlockEntity anchorEntity);

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       boolean willHarvest, FluidState fluid) {
        if (!level.isClientSide && willHarvest) {
            playerWillDestroy(level, pos, state, player);
            return true;
        }
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        if (level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state.getFluidState().createLegacyBlock(), UPDATE_ALL);
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        if (ExostriderFigureStructure.isChanging()) return List.of();
        BlockPos pos = BlockPos.containing(loot.getParameter(LootContextParams.ORIGIN));
        BlockPos base = figureAnchor(state, pos);
        BlockEntity entity;
        if (base.equals(pos)) {
            entity = loot.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        } else {
            BlockState center = loot.getLevel().getBlockState(base);
            if (!belongsTo(state, center, base, base)) return List.of();
            entity = loot.getLevel().getBlockEntity(base);
        }
        return materialDrops(entity);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!replacement.is(this) && !level.isClientSide && !ExostriderFigureStructure.isChanging()) {
            BlockPos base = figureAnchor(state, pos);
            List<BlockPos> parts = figureParts(state, base);
            ExostriderFigureStructure.change(level, parts, () -> {
                for (BlockPos target : parts) {
                    if (!target.equals(pos) && belongsTo(state, level.getBlockState(target), target, base)) {
                        level.setBlock(target, Blocks.AIR.defaultBlockState(), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
                    }
                }
            });
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    private boolean belongsTo(BlockState original, BlockState other, BlockPos pos, BlockPos base) {
        return other.is(this)
                && other.getValue(BlockStateProperties.HORIZONTAL_FACING) == original.getValue(BlockStateProperties.HORIZONTAL_FACING)
                && figureAnchor(other, pos).equals(base);
    }
}
