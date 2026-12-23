package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.halo.DimensionMonitorClient;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LightTexture.class)
public abstract class MonitorLightTextureMixin {
    @ModifyVariable(method = "updateLightTexture", index = 9,
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/LightTexture;blockLightRedFlicker:F"))
    private float starfantasy$monitorLightmap(float strength) {
        return DimensionMonitorClient.nightVision() ? 1.0F : strength;
    }
}
