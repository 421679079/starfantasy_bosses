package com.starfantasy.bosses.outworld;

import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class OutWorlds {
    public static final ResourceKey<Level> OUT_WORLD = ResourceKey.create(
            Registries.DIMENSION,
            StarFantasyBossesMod.id("out_world")
    );

    private OutWorlds() {
    }

    public static boolean isOutWorld(Level level) {
        return level != null && level.dimension().equals(OUT_WORLD);
    }
}
