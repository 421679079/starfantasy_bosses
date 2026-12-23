package com.starfantasy.bosses.block;

import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class ExostriderFigureStructure {
    private static final ThreadLocal<Boolean> CHANGING = ThreadLocal.withInitial(() -> false);

    static boolean isChanging() { return CHANGING.get(); }

    private static List<ExostriderGiantFigureBlock> statues() {
        return List.of(StarFantasyBossBlockRegistry.EXOSTRIDER_FIGURE_GIANT.get(),
                StarFantasyBossBlockRegistry.EXOSTRIDER_STATUE_LARGE.get());
    }

    static void tryMerge(Level level, BlockPos placed, Direction facing) {
        if (level.isClientSide || isChanging()) return;
        for (ExostriderGiantFigureBlock statue : statues()) {
            for (int y : new int[]{0, statue.height() - 1}) {
                for (int x : new int[]{0, statue.width() - 1}) {
                    BlockPos base = placed.relative(facing.getClockWise(), statue.width() / 2 - x)
                            .relative(facing, -statue.depth() / 2).below(y);
                    if (complete(level, base, facing, statue)) {
                        merge(level, base, facing, statue);
                        return;
                    }
                }
            }
        }
    }

    private static boolean smallFigure(BlockState state, Direction facing) {
        return state.is(StarFantasyBossBlockRegistry.EXOSTRIDER_FIGURE.get())
                && state.getValue(ExostriderFigureBlock.SMALL) && ExostriderFigureBlock.isAnchor(state)
                && state.getValue(ExostriderFigureBlock.FACING) == facing;
    }

    private static boolean complete(Level level, BlockPos base, Direction facing, ExostriderGiantFigureBlock statue) {
        for (int y : new int[]{0, statue.height() - 1}) {
            for (int x : new int[]{0, statue.width() - 1}) {
                BlockPos corner = statue.partPosition(base, facing, x, statue.depth() - 1, y);
                if (!level.hasChunkAt(corner) || level.isOutsideBuildHeight(corner)
                        || !level.getWorldBorder().isWithinBounds(corner)
                        || !smallFigure(level.getBlockState(corner), facing)) return false;
            }
        }
        for (int y = 0; y < statue.height(); y++) {
            for (int z = 0; z < statue.depth(); z++) {
                for (int x = 0; x < statue.width(); x++) {
                    boolean corner = (x == 0 || x == statue.width() - 1)
                            && z == statue.depth() - 1 && (y == 0 || y == statue.height() - 1);
                    BlockPos target = statue.partPosition(base, facing, x, z, y);
                    if (!level.hasChunkAt(target) || level.isOutsideBuildHeight(target)
                            || !level.getWorldBorder().isWithinBounds(target)) return false;
                    if (!corner && !level.getBlockState(target).is(Blocks.DIAMOND_BLOCK)) return false;
                }
            }
        }
        return true;
    }

    private static void merge(Level level, BlockPos base, Direction facing, ExostriderGiantFigureBlock statue) {
        BlockState state = statue.defaultBlockState().setValue(ExostriderGiantFigureBlock.FACING, facing);
        change(level, parts(base, facing, statue), () -> {
            for (int y = 0; y < statue.height(); y++) {
                for (int z = 0; z < statue.depth(); z++) {
                    for (int x = 0; x < statue.width(); x++) {
                        level.setBlock(statue.partPosition(base, facing, x, z, y),
                                state.setValue(ExostriderGiantFigureBlock.PART, x)
                                        .setValue(ExostriderGiantFigureBlock.DEPTH, z)
                                        .setValue(ExostriderGiantFigureBlock.HEIGHT, y), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
            if (level.getBlockEntity(base) instanceof ExostriderFigureBlockEntity figure) {
                figure.recordMaterials(ExostriderGiantFigureBlock.FIGURE_COUNT);
            }
        });
    }

    static List<BlockPos> parts(BlockPos base, Direction facing, ExostriderGiantFigureBlock statue) {
        List<BlockPos> parts = new ArrayList<>(statue.width() * statue.depth() * statue.height());
        for (int y = 0; y < statue.height(); y++) {
            for (int z = 0; z < statue.depth(); z++) {
                for (int x = 0; x < statue.width(); x++) parts.add(statue.partPosition(base, facing, x, z, y));
            }
        }
        return parts;
    }

    static void change(Level level, List<BlockPos> parts, Runnable change) {
        boolean previous = isChanging();
        CHANGING.set(true);
        try {
            change.run();
        } finally {
            CHANGING.set(previous);
        }
        if (!previous) {
            for (BlockPos pos : parts) {
                BlockState state = level.getBlockState(pos);
                state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
                level.updateNeighborsAt(pos, state.getBlock());
            }
        }
    }

    private ExostriderFigureStructure() {}
}
