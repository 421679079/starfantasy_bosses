package com.starfantasy.mirrorboss.client;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = StarFantasyMirrorBossMod.CONTAINER_MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MirrorBossScreenEffects {
    private static final int MAX_SCREEN_SHOCKWAVE_EFFECTS = 8;
    private static final float MAX_SCREEN_RADIUS = 1.7F;
    private static final int JUDGEMENT_CUT_SHOCK_DURATION_TICKS = 14;
    private static final float JUDGEMENT_CUT_SHOCK_SCALE = 0.7F;
    private static final float JUDGEMENT_CUT_SHOCK_STRENGTH = 2.65F;

    private static final List<ScreenShockwaveEffect> SCREEN_SHOCKWAVE_EFFECTS = new ArrayList<>();
    private static RedBarrierEffect redBarrierEffect;
    private static MirrorBossPostEffectChain redShockwaveChain;
    private static boolean postChainLoadFailed;

    private MirrorBossScreenEffects() {
    }

    public static void openRedBarrier(int durationTicks, int redSpreadTicks, float shockScale,
                                      float shockStrength, float redStrength) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        redBarrierEffect = new RedBarrierEffect(
                Math.max(1, redSpreadTicks),
                Math.max(0.05F, shockScale),
                Math.max(0.0F, shockStrength),
                Mth.clamp(redStrength, 0.0F, 1.0F)
        );
    }

    public static void closeRedBarrier(int closeTicks) {
        if (redBarrierEffect == null) {
            return;
        }
        redBarrierEffect.startClosing(Math.max(1, closeTicks));
    }

    public static void playScreenShockwave(int durationTicks, float shockScale, float shockStrength) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        while (SCREEN_SHOCKWAVE_EFFECTS.size() >= MAX_SCREEN_SHOCKWAVE_EFFECTS) {
            SCREEN_SHOCKWAVE_EFFECTS.remove(0);
        }
        SCREEN_SHOCKWAVE_EFFECTS.add(new ScreenShockwaveEffect(
                Math.max(1, durationTicks),
                Math.max(0.05F, shockScale),
                Math.max(0.0F, shockStrength)
        ));
    }

    public static void playJudgementCutShockwave() {
        playJudgementCutShockwave(
                JUDGEMENT_CUT_SHOCK_DURATION_TICKS,
                JUDGEMENT_CUT_SHOCK_SCALE,
                JUDGEMENT_CUT_SHOCK_STRENGTH
        );
    }

    public static void playJudgementCutShockwave(int durationTicks, float shockScale, float shockStrength) {
        playScreenShockwave(
                durationTicks,
                shockScale,
                shockStrength
        );
    }

    public static void clear() {
        redBarrierEffect = null;
        SCREEN_SHOCKWAVE_EFFECTS.clear();
        closePostChain();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            clear();
            return;
        }
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            redBarrierEffect = null;
            SCREEN_SHOCKWAVE_EFFECTS.clear();
            return;
        }

        if (redBarrierEffect != null && redBarrierEffect.tick()) {
            redBarrierEffect = null;
        }

        Iterator<ScreenShockwaveEffect> iterator = SCREEN_SHOCKWAVE_EFFECTS.iterator();
        while (iterator.hasNext()) {
            ScreenShockwaveEffect effect = iterator.next();
            effect.ageTicks++;
            if (effect.ageTicks >= effect.durationTicks) {
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        if (redBarrierEffect == null && SCREEN_SHOCKWAVE_EFFECTS.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !ensurePostChain()) {
            return;
        }

        float partialTick = event.getPartialTick();
        if (redBarrierEffect != null) {
            applyRedBarrier(partialTick, redBarrierEffect);
        }

        List<ScreenShockwaveEffect> snapshot = new ArrayList<>(SCREEN_SHOCKWAVE_EFFECTS);
        for (ScreenShockwaveEffect effect : snapshot) {
            applyScreenShockwave(partialTick, effect);
        }
    }

    private static void applyRedBarrier(float partialTick, RedBarrierEffect effect) {
        float age = Math.max(0.0F, effect.ageTicks + partialTick);
        float redProgress = Mth.clamp(age / (float) effect.redSpreadTicks, 0.0F, 1.0F);
        float openStrength = smoothstep(0.0F, 0.16F, redProgress);
        float closeStrength = effect.closing
                ? 1.0F - smoothstep(0.0F, 1.0F, (effect.closeAgeTicks + partialTick) / (float) effect.closeTicks)
                : 1.0F;
        float strength = openStrength * closeStrength;

        applyScreenShader(
                age / 20.0F,
                effect.shockScale,
                effect.shockStrength * strength,
                0.0F,
                0.08F,
                0.0F,
                MAX_SCREEN_RADIUS * easeOutCubic(redProgress),
                0.11F,
                effect.redStrength * strength
        );
    }

    private static void applyScreenShockwave(float partialTick, ScreenShockwaveEffect effect) {
        float age = Math.max(0.0F, effect.ageTicks + partialTick);
        float progress = Mth.clamp(age / (float) effect.durationTicks, 0.0F, 1.0F);
        float ringFade = 1.0F - smoothstep(0.68F, 1.0F, progress);
        float ringRadius = MAX_SCREEN_RADIUS * progress * effect.shockScale;
        float ringWidth = 0.055F + 0.03F * effect.shockScale;
        float ringStrength = effect.shockStrength * ringFade;

        applyScreenShader(
                age / 20.0F,
                effect.shockScale,
                0.0F,
                ringRadius,
                ringWidth,
                ringStrength,
                0.0F,
                0.1F,
                0.0F
        );
    }

    private static void applyScreenShader(float time, float shockScale, float pulseStrength,
                                          float ringRadius, float ringWidth, float ringStrength,
                                          float redRadius, float redFeather, float redStrength) {
        if (redShockwaveChain == null) {
            return;
        }

        EffectInstance shader = redShockwaveChain.getMainShader();
        if (shader == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        shader.safeGetUniform("iResolution").set((float) minecraft.getWindow().getWidth(), (float) minecraft.getWindow().getHeight());
        shader.safeGetUniform("Center").set(.5F,.5F);
        shader.safeGetUniform("Time").set(time);
        shader.safeGetUniform("ShockScale").set(shockScale);
        shader.safeGetUniform("PulseStrength").set(pulseStrength);
        shader.safeGetUniform("RingRadius").set(ringRadius);
        shader.safeGetUniform("RingWidth").set(ringWidth);
        shader.safeGetUniform("RingStrength").set(ringStrength);
        shader.safeGetUniform("RedRadius").set(redRadius);
        shader.safeGetUniform("RedFeather").set(redFeather);
        shader.safeGetUniform("RedStrength").set(redStrength);
        redShockwaveChain.processAndRestore(0.0F);
    }

    private static boolean ensurePostChain() {
        if (postChainLoadFailed) {
            return false;
        }
        if (redShockwaveChain != null) {
            return true;
        }
        try {
            redShockwaveChain = new MirrorBossPostEffectChain(StarFantasyMirrorBossMod.id("shaders/post/red_shockwave.json"));
            return true;
        } catch (IOException | RuntimeException exception) {
            postChainLoadFailed = true;
            StarFantasyMirrorBossMod.LOGGER.error("Failed to load mirror boss red shockwave post effect.", exception);
            return false;
        }
    }

    private static void closePostChain() {
        if (redShockwaveChain != null) {
            redShockwaveChain.close();
            redShockwaveChain = null;
        }
        postChainLoadFailed = false;
    }

    private static float easeOutCubic(float value) {
        float inverse = 1.0F - Mth.clamp(value, 0.0F, 1.0F);
        return 1.0F - inverse * inverse * inverse;
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static final class RedBarrierEffect {
        private final int redSpreadTicks;
        private final float shockScale;
        private final float shockStrength;
        private final float redStrength;
        private int ageTicks;
        private boolean closing;
        private int closeTicks = 1;
        private int closeAgeTicks;

        private RedBarrierEffect(int redSpreadTicks, float shockScale, float shockStrength, float redStrength) {
            this.redSpreadTicks = redSpreadTicks;
            this.shockScale = shockScale;
            this.shockStrength = shockStrength;
            this.redStrength = redStrength;
        }

        private boolean tick() {
            ageTicks++;
            if (!closing) {
                return false;
            }
            closeAgeTicks++;
            return closeAgeTicks >= closeTicks;
        }

        private void startClosing(int closeTicks) {
            this.closing = true;
            this.closeTicks = closeTicks;
            this.closeAgeTicks = 0;
        }
    }

    private static final class ScreenShockwaveEffect {
        private final int durationTicks;
        private final float shockScale;
        private final float shockStrength;
        private int ageTicks;

        private ScreenShockwaveEffect(int durationTicks, float shockScale, float shockStrength) {
            this.durationTicks = durationTicks;
            this.shockScale = shockScale;
            this.shockStrength = shockStrength;
        }
    }
}
