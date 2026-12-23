package com.starfantasy.bosses.outworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.library.sky.client.StarFantasySkyRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class OutWorldDimensionEffects extends DimensionSpecialEffects {
    public OutWorldDimensionEffects() {
        super(Float.NaN, true, SkyType.NONE, true, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return Vec3.ZERO;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        boolean ownSky = com.starfantasy.bosses.halo.CreationRealm.isRealm(level)
                && com.starfantasy.bosses.client.halo.CreationConsoleClient.sky == com.starfantasy.bosses.halo.CreationRealmData.WANDERERS_END;
        if (!ownSky && StarFantasySkyRenderer.shouldRenderManagedSkyInVanillaSkyPass(level)) {
            StarFantasySkyRenderer.renderManagedSky(level, partialTick, camera, projectionMatrix, poseStack);
        }
        com.starfantasy.bosses.client.halo.WanderersEndRenderer.render(level,camera,projectionMatrix,poseStack,partialTick);
        return true;
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack,
                                double cameraX, double cameraY, double cameraZ, Matrix4f projectionMatrix) {
        return true;
    }
}
