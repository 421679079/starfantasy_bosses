package com.starfantasy.mirrorboss.client;

import com.starfantasy.mirrorboss.StarFantasyMirrorBossMod;
import com.starfantasy.mirrorboss.compat.MirrorBossOptionalDependencies;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = StarFantasyMirrorBossMod.CONTAINER_MODID, value = Dist.CLIENT)
public final class DimensionSlashScreenShakeHandler {
    private static final int MAX_DURATION = 10;
    private static int remainingTicks;

    private DimensionSlashScreenShakeHandler() {
    }

    public static void trigger(int durationTicks) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        remainingTicks = Math.max(remainingTicks, Math.min(durationTicks, MAX_DURATION));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            remainingTicks = 0;
            return;
        }
        if (event.phase != TickEvent.Phase.END || remainingTicks <= 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused() || minecraft.player == null) {
            return;
        }
        --remainingTicks;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!MirrorBossOptionalDependencies.isMirrorBossEnabled()) {
            return;
        }
        if (remainingTicks <= 0) {
            return;
        }

        float strength = 0.45F * ((float) remainingTicks / MAX_DURATION);
        long gameTime = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0L;
        float tickOffset = (float) ((double) (gameTime % 20L) + event.getPartialTick());
        float yawOffset = (float) Math.sin(tickOffset * 2.8F) * strength;
        float pitchOffset = (float) Math.cos(tickOffset * 3.6F) * strength * 0.65F;
        float rollOffset = (float) Math.sin(tickOffset * 4.2F) * strength * 0.45F;
        event.setYaw(event.getYaw() + yawOffset);
        event.setPitch(event.getPitch() + pitchOffset);
        event.setRoll(event.getRoll() + rollOffset);
    }
}
