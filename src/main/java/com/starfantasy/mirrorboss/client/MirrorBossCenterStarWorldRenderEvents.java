package com.starfantasy.mirrorboss.client;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyMirrorBossMod.CONTAINER_MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MirrorBossCenterStarWorldRenderEvents {
    private MirrorBossCenterStarWorldRenderEvents() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onRenderCenterStarLevel(event);
    }
}
