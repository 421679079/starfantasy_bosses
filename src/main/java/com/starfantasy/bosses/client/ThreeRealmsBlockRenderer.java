package com.starfantasy.bosses.client;

import com.starfantasy.bosses.StarFantasyBossesMod;
import com.starfantasy.bosses.network.ThreeRealmsBlockMessage;
import com.starfantasy.bosses.registry.StarFantasyBossMobEffectRegistry;
import com.starfantasy.library.vfx.client.StarFantasyShaderCompat;
import com.starfantasy.library.vfx.client.StarFantasyTranslucentWorldRenderer;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=StarFantasyBossesMod.MODID,value=Dist.CLIENT)
public final class ThreeRealmsBlockRenderer {
    private static final int LIFETIME=10,MAX_PULSES=256;
    private static final float FINAL_RADIUS=5;
    private static final ArrayList<Pulse> PULSES=new ArrayList<>();
    private static ClientLevel owner;
    private static long ticks;
    private record Pulse(UUID player,double start){}

    public static void accept(ThreeRealmsBlockMessage message) {
        var mc=Minecraft.getInstance();
        if(mc.level==null||!mc.level.dimension().location().equals(message.dimension()))return;
        if(owner!=mc.level){PULSES.clear();owner=mc.level;ticks=0;}
        if(PULSES.size()>=MAX_PULSES)PULSES.remove(0);
        PULSES.add(new Pulse(message.player(),ticks+mc.getFrameTime()));
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(owner!=mc.level){PULSES.clear();owner=null;ticks=0;return;}
        if(mc.isPaused())return;
        ticks++;
        PULSES.removeIf(pulse->ticks-pulse.start>=LIFETIME);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||StarFantasyShaderCompat.isRenderingShaderShadowPass())return;
        var mc=Minecraft.getInstance();if(owner==null||owner!=mc.level||PULSES.isEmpty())return;
        float partial=mc.isPaused()?mc.getFrameTime():event.getPartialTick();
        var camera=event.getCamera().getPosition();
        for(var pulse:PULSES) {
            var player=owner.getPlayerByUUID(pulse.player);
            if(player==null||!player.isAlive()||!player.hasEffect(StarFantasyBossMobEffectRegistry.THREE_REALMS_UNITY.get()))continue;
            float progress=Mth.clamp((float)(ticks+partial-pulse.start)/LIFETIME,0,1);
            if(progress>=1)continue;
            var center=player.getPosition(partial).add(0,player.getBbHeight()*.5,0);
            double distance=camera.distanceToSqr(center);
            if(distance>160*160||!event.getFrustum().isVisible(player.getBoundingBox().inflate(FINAL_RADIUS)))continue;
            float radius=Mth.lerp(progress,1.1F,FINAL_RADIUS),alpha=.5F*(1-progress);
            boolean inside=distance<radius*radius;
            var pose=event.getPoseStack();pose.pushPose();
            pose.translate(center.x-camera.x,center.y-camera.y,center.z-camera.z);
            StarFantasyTranslucentWorldRenderer.defer(pose,(restored,buffers)->{
                var type=StarFantasyBossEffectRenderTypes.translucentBeam();
                ThreeRealmsBlockGeometry.sphere(buffers.getBuffer(type),restored,radius,0xFFE04D,alpha,inside);
                buffers.endBatch(type);
            });
            pose.popPose();
        }
    }
    private ThreeRealmsBlockRenderer(){}
}
