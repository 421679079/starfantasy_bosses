package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.outworld.OutWorldMaintenance;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class VoidWormPlacement {
    public static Vec3 aboveGround(ServerLevel level, Vec3 horizontalPosition) {
        return ground(level, horizontalPosition).add(0, VoidWormTuning.HEIGHT_ABOVE_GROUND, 0);
    }
    public static Vec3 ground(ServerLevel level, Vec3 horizontalPosition) {
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(horizontalPosition.x), Mth.floor(horizontalPosition.z));
        if (surface <= level.getMinBuildHeight()) surface = OutWorldMaintenance.FLOOR_Y + 1;
        return new Vec3(horizontalPosition.x, surface, horizontalPosition.z);
    }

    private VoidWormPlacement() {}
}
