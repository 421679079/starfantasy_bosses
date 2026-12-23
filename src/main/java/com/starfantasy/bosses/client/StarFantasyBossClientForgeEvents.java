package com.starfantasy.bosses.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.client.bossbar.CorruptedHeroBossBarClientState;
import com.starfantasy.bosses.client.bossbar.CorruptedHeroBossBarRenderer;
import com.starfantasy.bosses.client.bossbar.VoidWormBossBarClientState;
import com.starfantasy.bosses.client.bossbar.VoidWormBossBarRenderer;
import com.starfantasy.bosses.client.denia.DeniaClawSlashClient;
import com.starfantasy.bosses.client.denia.DeniaBlackHoleScreenEffects;
import com.starfantasy.bosses.client.denia.DeniaInstantTeleportClient;
import com.starfantasy.bosses.client.music.StarFantasyBossMusicClient;
import com.starfantasy.bosses.client.yaya.YayaChestPickupClient;
import com.starfantasy.bosses.entity.corruptedhero.CorruptedHeroEntity;
import com.starfantasy.bosses.entity.denia.DeniaEntity;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyBossesMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StarFantasyBossClientForgeEvents {
    private StarFantasyBossClientForgeEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBossEventProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (com.starfantasy.bosses.client.bossbar.DeniaBossBarClientState.contains(event.getBossEvent().getId())) {
            event.setCanceled(true);
            event.setIncrement(0);
            return;
        }
        if (VoidWormBossBarClientState.contains(event.getBossEvent().getId())) {
            VoidWormBossBarRenderer.onBossEventProgress(event);
            return;
        }
        CorruptedHeroBossBarRenderer.onBossEventProgress(event);
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof CorruptedHeroEntity corruptedHero
                && corruptedHero.level() instanceof ClientLevel) {
            StarFantasyBossMusicClient.playBossMusic(
                    StarFantasyBossSoundRegistry.CORRUPTED_HERO_BGM.get(),
                    corruptedHero,
                    0.7F,
                    1.0F);
            return;
        }

        if (event.getEntity() instanceof DeniaEntity denia
                && denia.level() instanceof ClientLevel) {
            StarFantasyBossMusicClient.playBossMusic(
                    StarFantasyBossSoundRegistry.DENIA_BGM.get(),
                    denia,
                    0.7F,
                    1.0F);
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        VoidWormBossBarClientState.clear();
        com.starfantasy.bosses.client.bossbar.DeniaBossBarClientState.clear();
        com.starfantasy.bosses.client.voidworm.VoidWormDiveWaveRenderer.clear();
        com.starfantasy.bosses.client.voidworm.VoidWormWhiteHoleScreenEffects.clear();
        CorruptedHeroBossBarClientState.clear();
        DeniaClawSlashClient.clear();
        DeniaBlackHoleScreenEffects.clear();
        DeniaInstantTeleportClient.clear();
    }

    @SubscribeEvent
    public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if(event.getLevel() instanceof ClientLevel){
            YayaChestPickupClient.clear();
            VoidWormBossBarClientState.clear();
            DeniaInstantTeleportClient.clear();
            com.starfantasy.bosses.client.bossbar.DeniaBossBarClientState.clear();
            com.starfantasy.bosses.client.voidworm.VoidWormDiveWaveRenderer.clear();
            com.starfantasy.bosses.client.voidworm.VoidWormCoreSounds.clear();
            com.starfantasy.bosses.client.voidworm.VoidWormWhiteHoleScreenEffects.clear();
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        VoidWormBossBarClientState.clear();
        com.starfantasy.bosses.client.bossbar.DeniaBossBarClientState.clear();
        com.starfantasy.bosses.client.voidworm.VoidWormDiveWaveRenderer.clear();
        com.starfantasy.bosses.client.voidworm.VoidWormWhiteHoleScreenEffects.clear();
        com.starfantasy.bosses.client.voidworm.VoidWormCoreSounds.clear();
        StarFantasyBossMusicClient.clear();
        CorruptedHeroBossBarClientState.clear();
        DeniaClawSlashClient.clear();
        DeniaBlackHoleScreenEffects.clear();
        DeniaInstantTeleportClient.clear();
    }

    @SubscribeEvent
    public static void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if(event.phase==net.minecraftforge.event.TickEvent.Phase.END) {
            YayaChestPickupClient.tick();
            com.starfantasy.bosses.client.voidworm.VoidWormDiveWaveRenderer.clientTick();
            com.starfantasy.bosses.client.music.VoidWormBossMusicClient.tick();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        YayaChestPickupClient.render(event);
        com.starfantasy.bosses.client.voidworm.VoidWormDiveWaveRenderer.onRenderLevel(event);
        StarFantasyBossPlayerEffectOutlineRenderer.onRenderLevel(event);
        DeniaClawSlashClient.onRenderLevel(event);
        DeniaBlackHoleScreenEffects.onRenderLevel(event);
        com.starfantasy.bosses.client.voidworm.VoidWormWhiteHoleScreenEffects.onRenderLevel(event);
    }
}
