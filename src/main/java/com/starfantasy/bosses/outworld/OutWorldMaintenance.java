package com.starfantasy.bosses.outworld;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class OutWorldMaintenance {
    public static final int FLOOR_Y = 64;
    private static final int LANDING_RADIUS_BLOCKS = 2;

    private OutWorldMaintenance() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !OutWorlds.isOutWorld(level)) {
            return;
        }
        maintainFloor(event.getChunk());
    }

    static boolean prepareLanding(ServerLevel level, BlockPos center) {
        if (!OutWorlds.isOutWorld(level)) return false;

        int r = LANDING_RADIUS_BLOCKS;
        BlockState base = StarFantasyBossBlockRegistry.OUT_WORLD_SHIELD_GRID.get().defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - r, FLOOR_Y, center.getZ() - r,
                center.getX() + r, FLOOR_Y, center.getZ() + r)) {
            BlockState desired = OutWorldShieldGridBlock.stateForPosition(base, pos);
            if (!level.getBlockState(pos).equals(desired)
                    && !level.setBlock(pos.immutable(), desired, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
                return false;
            }
        }
        return true;
    }

    private static void maintainFloor(ChunkAccess chunk) {
        ChunkPos bounds = chunk.getPos();
        BlockState base = StarFantasyBossBlockRegistry.OUT_WORLD_SHIELD_GRID.get().defaultBlockState();
        boolean changed = false;
        for (BlockPos pos : BlockPos.betweenClosed(bounds.getMinBlockX(), FLOOR_Y, bounds.getMinBlockZ(),
                bounds.getMaxBlockX(), FLOOR_Y, bounds.getMaxBlockZ())) {
            BlockState desired = OutWorldShieldGridBlock.stateForPosition(base, pos);
            if (!chunk.getBlockState(pos).equals(desired)) {
                chunk.setBlockState(pos, desired, false);
                changed = true;
            }
        }

        if (changed) {
            chunk.setUnsaved(true);
        }
    }
}
