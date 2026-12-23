package com.starfantasy.mirrorboss;

import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "starfantasy_bosses")
public final class ServerStateLifecycle {
    private ServerStateLifecycle() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        if (!com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        com.starfantasy.mirrorboss.MirrorBossFutureInputEvents.clearRuntimeState();
        com.starfantasy.mirrorboss.entity.MirrorBossSummonSequence.clearRuntimeState();
        com.starfantasy.mirrorboss.item.ShiningFinalityBowStrikeManager.clearRuntimeState();
        com.starfantasy.mirrorboss.entity.skill.MirrorBossA5ExCrossSwords.clearRuntimeState();
    }
}
