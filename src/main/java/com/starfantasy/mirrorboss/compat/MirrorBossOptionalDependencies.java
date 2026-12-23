package com.starfantasy.mirrorboss.compat;

import net.minecraftforge.fml.ModList;

public final class MirrorBossOptionalDependencies {
    public static final String SLASHBLADE_MODID = "slashblade";

    private MirrorBossOptionalDependencies() {
    }

    public static boolean isSlashBladeLoaded() {
        return ModList.get().isLoaded(SLASHBLADE_MODID);
    }

    public static boolean isMirrorBossEnabled() {
        return true;
    }
}
