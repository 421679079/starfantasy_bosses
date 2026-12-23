package com.starfantasy.bosses.entity.voidworm;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.library.api.StarFantasySkyApi;
import com.starfantasy.library.sky.StarFantasySkyMode;
import com.starfantasy.library.sky.StarFantasySkySavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID)
public final class VoidWormSkyLease extends SavedData {
    private String previous;
    private boolean hope;
    private static VoidWormSkyLease get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(VoidWormSkyLease::load, VoidWormSkyLease::new, "void_worm_sky_lease");
    }
    private static VoidWormSkyLease load(CompoundTag tag) {
        var lease = new VoidWormSkyLease();
        if (tag.contains("previous")) lease.previous = tag.getString("previous");
        return lease;
    }
    public static void acquire(ServerLevel level) {
        acquire(level, false);
    }
    public static void acquire(ServerLevel level, boolean hope) {
        var lease = get(level);
        if (lease.previous == null) lease.previous = StarFantasySkyApi.getDimensionSky(level);
        lease.hope = hope;
        lease.setDirty();
        StarFantasySkyApi.setDimensionSky(level, hope ? "hope" : "starfield");
    }
    public static void setHope(ServerLevel level, boolean hope) {
        var lease = get(level);
        if (lease.previous == null) return;
        lease.hope = hope;
        StarFantasySkyApi.ensureDimensionSky(level, hope ? "hope" : "starfield");
    }
    public static void release(ServerLevel level) {
        release(level, false);
    }
    public static void releaseAfterHopeDeath(ServerLevel level) {
        release(level, true);
    }
    private static void release(ServerLevel level, boolean retainHope) {
        var lease = get(level);
        if (lease.previous != null) {
            String current = StarFantasySkyApi.getDimensionSky(level);
            if (retainHope && "hope".equals(current)) {
                StarFantasySkySavedData.get(level).setSkyMode(StarFantasySkyMode.byId(lease.previous));
                for (var player : level.players()) StarFantasySkyApi.setSkyMode(player, "hope");
            } else if ("starfield".equals(current) || "hope".equals(current)) {
                StarFantasySkyApi.setDimensionSky(level, lease.previous);
            }
            lease.previous = null;
            lease.hope = false;
            lease.setDirty();
        }
    }
    public static void maintain(ServerLevel level) {
        var lease = get(level);
        if (lease.previous == null) return;
        StarFantasySkyApi.ensureDimensionSky(level, lease.hope ? "hope" : "starfield");
        for (var player : level.players()) StarFantasySkyApi.syncDimensionSky(player);
    }
    @SubscribeEvent public static void serverStarted(ServerStartedEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) release(level);
    }
    @Override public CompoundTag save(CompoundTag tag) {
        if (previous != null) tag.putString("previous", previous);
        return tag;
    }
}
