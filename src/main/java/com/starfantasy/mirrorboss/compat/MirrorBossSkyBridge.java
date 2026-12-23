package com.starfantasy.mirrorboss.compat;

import com.starfantasy.bosses.outworld.OutWorlds;
import com.starfantasy.library.api.StarFantasySkyApi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class MirrorBossSkyBridge {
    public static final String SKY_DEFAULT = "default";
    public static final String SKY_STARFIELD = "starfield";
    public static final String SKY_AURORA = "aurora";
    public static final String SKY_BLOOD_MOON = "bloodmoon";
    public static final String SKY_TRIPLE_MOON = "triplemoon";

    private MirrorBossSkyBridge() {
    }

    public static int showBossSky(Entity boss, String skyModeId) {
        if (boss == null || !(boss.level() instanceof ServerLevel level) || !isOutWorld(level)) {
            return 0;
        }
        return StarFantasySkyApi.setDimensionSky(level, skyModeId);
    }

    public static int showBossSkyForAllPlayers(Entity boss, String skyModeId) {
        if (boss == null || !(boss.level() instanceof ServerLevel level) || !isOutWorld(level)) {
            return 0;
        }
        return StarFantasySkyApi.setDimensionSky(level, skyModeId);
    }

    public static int ensureBossSky(Entity boss, String skyModeId) {
        if (boss == null || !(boss.level() instanceof ServerLevel level) || !isOutWorld(level)) {
            return 0;
        }
        return StarFantasySkyApi.ensureDimensionSky(level, skyModeId);
    }

    public static boolean isOutWorld(Level level) {
        return OutWorlds.isOutWorld(level);
    }

}
