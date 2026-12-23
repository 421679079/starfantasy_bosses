package com.starfantasy.mirrorboss;

import com.mojang.logging.LogUtils;
import com.starfantasy.bosses.StarFantasyBossesMod;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class StarFantasyMirrorBossMod {
    public static final String CONTAINER_MODID = StarFantasyBossesMod.MODID;
    public static final String MODID = StarFantasyBossesMod.MODID;
    public static final Logger LOGGER = LogUtils.getLogger();

    private StarFantasyMirrorBossMod() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

}
