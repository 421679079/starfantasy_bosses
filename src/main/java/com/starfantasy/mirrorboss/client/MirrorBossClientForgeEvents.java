package com.starfantasy.mirrorboss.client;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyMirrorBossMod.CONTAINER_MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MirrorBossClientForgeEvents {
    private MirrorBossClientForgeEvents() {
    }

    @SubscribeEvent
    public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            MirrorBossClientEnabledEvents.onLevelUnload(event);
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onLoggingIn(event);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onLoggingOut(event);
    }

    @SubscribeEvent
    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onClientPlayerClone(event);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onClientTick(event);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onLivingTick(event);
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        MirrorBossClientEnabledEvents.onRenderGuiOverlay(event);
    }
}
