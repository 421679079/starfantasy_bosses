package com.starfantasy.bosses.entity.corruptedhero;

import com.starfantasy.bosses.block.CorruptedHeroArenaFloorBlock;
import com.starfantasy.bosses.registry.StarFantasyBossBlockRegistry;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

public record ArenaFloorWarning(BlockPos origin, long startTick, int duration, int[] spans) {
    static ArenaFloorWarning capture(Level level, BlockPos origin, int outerRadius, int safeRadius, int duration) {
        IntArrayList spans = new IntArrayList();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int z = -outerRadius; z <= outerRadius; z++) {
            int nextX = outerRadius + 1;
            for (int x = -outerRadius; x <= outerRadius; x++) {
                int squared = x * x + z * z;
                if (squared <= safeRadius * safeRadius || squared > outerRadius * outerRadius) continue;
                pos.setWithOffset(origin, x, 0, z);
                if (!level.hasChunkAt(pos)) continue;
                var state = level.getBlockState(pos);
                if (!state.is(StarFantasyBossBlockRegistry.CORRUPTED_HERO_ARENA_FLOOR.get())
                        || !state.getValue(CorruptedHeroArenaFloorBlock.INTACT)) continue;
                if (x == nextX) {
                    spans.set(spans.size() - 1, x + 1);
                } else {
                    spans.add(z);
                    spans.add(x);
                    spans.add(x + 1);
                }
                nextX = x + 1;
            }
        }
        return new ArenaFloorWarning(origin.immutable(), level.getGameTime(), duration, spans.toIntArray());
    }

    CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        if (spans.length > 0) {
            tag.putLong("Origin", origin.asLong());
            tag.putLong("Start", startTick);
            tag.putInt("Duration", duration);
            tag.putIntArray("Spans", spans);
        }
        return tag;
    }

    static ArenaFloorWarning read(CompoundTag tag) {
        if (tag.isEmpty()) return null;
        return new ArenaFloorWarning(BlockPos.of(tag.getLong("Origin")), tag.getLong("Start"),
                tag.getInt("Duration"), tag.getIntArray("Spans"));
    }
}
