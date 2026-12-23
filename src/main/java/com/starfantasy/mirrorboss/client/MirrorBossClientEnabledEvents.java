package com.starfantasy.mirrorboss.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.bosses.client.music.StarFantasyBossMusicClient;
import com.starfantasy.bosses.music.BossMusicRules;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import com.starfantasy.library.vfx.client.afterimage.StarFantasyAfterimageClient;
import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.client.particle.DimensionSlashEmitterParticle;
import com.starfantasy.mirrorboss.entity.MirrorBossEntity;
import com.starfantasy.mirrorboss.entity.MirrorBossFutureShadowEntity;
import com.starfantasy.mirrorboss.registry.MirrorBossEntityRegistry;
import com.starfantasy.mirrorboss.registry.MirrorBossParticleRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.TickEvent;

import java.util.HashMap;
import java.util.Map;

public final class MirrorBossClientEnabledEvents {
    private static final int FLIGHT_AFTERIMAGE_LIFETIME_TICKS = 5;
    private static final int FLIGHT_AFTERIMAGE_COLOR = 0xFFFFFF;
    private static final float FLIGHT_AFTERIMAGE_ALPHA = 0.45F;
    private static final Map<Integer, Integer> LAST_FLIGHT_AFTERIMAGE_TICK = new HashMap<>();

    private MirrorBossClientEnabledEvents() {
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MirrorBossEntityRegistry.MIRROR_BOSS.get(), MirrorBossRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.FUTURE_SHADOW.get(), MirrorBossClientEnabledEvents::createFutureShadowRenderer);
        event.registerEntityRenderer(MirrorBossEntityRegistry.WORLD_WILL.get(), MirrorBossWorldWillRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.TELEGRAPH.get(), MirrorBossTelegraphRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.SHOCKWAVE_RING.get(), MirrorBossShockwaveRingRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.VISUAL_FALLING_BLOCK.get(), MirrorBossFallingBlockRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.JUDGEMENT_CUT_VISUAL.get(), MirrorBossJudgementCutRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.SLASH_VISUAL.get(), MirrorBossSlashVisualRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.SLASH_DRIVE.get(), MirrorBossSlashDriveRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.STAR_ARROW.get(), MirrorBossStarArrowRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.PHANTOM_SWORD.get(), MirrorBossPhantomSwordRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.COMBO_SWORD_FORMATION.get(),
                MirrorBossComboSwordFormationRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.ORBITAL_CANNON.get(), MirrorBossOrbitalCannonRenderer::new);
        event.registerEntityRenderer(MirrorBossEntityRegistry.BLACK_HOLE_RIFT.get(), MirrorBossBlackHoleRiftRenderer::new);
    }

    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpecial(MirrorBossParticleRegistry.DIMENSION_SLASH.get(), new DimensionSlashEmitterParticle.Provider());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static EntityRenderer<? super MirrorBossFutureShadowEntity> createFutureShadowRenderer(
            net.minecraft.client.renderer.entity.EntityRendererProvider.Context context) {
        return (EntityRenderer) new MirrorBossRenderer(context);
    }

    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        clearClientState("login");
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearClientState("logout");
    }

    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        clearClientState("respawn clone");
    }

    public static void clearClientStateFromServer(String reason) {
        clearClientState("server " + reason);
    }

    public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clearClientState("level unload");
        }
    }

    private static void clearClientState(String reason) {
        YsmMirrorBossClientBridge.clearCaches();
        LAST_FLIGHT_AFTERIMAGE_TICK.clear();
        MirrorBossCenterStarRenderer.clearClientState();
        MirrorBossStarArrowRenderer.clearClientState();
        MirrorBossScreenEffects.clear();
        MirrorBossFutureTipHud.clear();
        StarFantasyBossMusicClient.clear();
        StarFantasyMirrorBossMod.LOGGER.info("Cleared mirror boss YSM client caches after local player {}.", reason);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tickFlightAfterimages(Minecraft.getInstance().level);
            MirrorBossFutureTipHud.tick();
        }
    }

    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof MirrorBossEntity boss) || !(boss.level() instanceof ClientLevel)) {
            return;
        }
        if (boss.isMirrorFinaleSkillActiveForMusic()) {
            StarFantasyBossMusicClient.clear();
            return;
        }
        if (BossMusicRules.shouldKeepPlaying(boss)) {
            StarFantasyBossMusicClient.playBossMusic(
                    StarFantasyBossSoundRegistry.MIRROR_BOSS_PHASE1_BGM.get(),
                    boss,
                    1.0F,
                    1.0F);
        }
    }

    private static void tickFlightAfterimages(ClientLevel level) {
        if (level == null) {
            LAST_FLIGHT_AFTERIMAGE_TICK.clear();
            return;
        }

        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof MirrorBossEntity boss) || !shouldSpawnFlightAfterimage(boss)) {
                continue;
            }
            int id = boss.getId();
            int tick = boss.tickCount;
            if (LAST_FLIGHT_AFTERIMAGE_TICK.getOrDefault(id, Integer.MIN_VALUE) == tick) {
                continue;
            }
            LAST_FLIGHT_AFTERIMAGE_TICK.put(id, tick);
            StarFantasyAfterimageClient.spawnAt(boss, FLIGHT_AFTERIMAGE_LIFETIME_TICKS,
                    FLIGHT_AFTERIMAGE_COLOR, FLIGHT_AFTERIMAGE_ALPHA);
        }

        LAST_FLIGHT_AFTERIMAGE_TICK.keySet().removeIf(id -> {
            Entity entity = level.getEntity(id);
            return !(entity instanceof MirrorBossEntity boss) || !shouldSpawnFlightAfterimage(boss);
        });
    }

    private static boolean shouldSpawnFlightAfterimage(MirrorBossEntity boss) {
        return boss.isAlive() && boss.isMirrorFlightCenterStarActive() && boss.isFallFlying();
    }

    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (!VanillaGuiOverlay.HOTBAR.type().equals(event.getOverlay())) {
            return;
        }
        MirrorBossFutureTipHud.render(event.getGuiGraphics(), event.getPartialTick());
    }

    public static void onRenderCenterStarLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 cameraPosition = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();

        RenderSystem.disableDepthTest();
        poseStack.pushPose();
        poseStack.translate(-cameraPosition.x, -cameraPosition.y, -cameraPosition.z);
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof MirrorBossEntity boss && boss.isMirrorFlightCenterStarActive()) {
                MirrorBossCenterStarRenderer.renderWorldTrail(boss, event.getPartialTick(), poseStack, buffer);
            }
        }
        poseStack.popPose();
        buffer.endBatch();
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
    }

}
