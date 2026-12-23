package com.starfantasy.bosses.block;

import com.starfantasy.bosses.registry.StarFantasyBossBlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class VoidRespawnAnchorBlockEntity extends BlockEntity {
    public VoidRespawnAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(StarFantasyBossBlockEntityRegistry.VOID_RESPAWN_ANCHOR.get(), pos, state);
    }
}
