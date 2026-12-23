package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.halo.DimensionMonitorClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class MonitorNightVisionMixin {
    @Inject(method="getNightVisionScale",at=@At("HEAD"),cancellable=true)
    private static void starfantasy$monitorVision(LivingEntity entity,float partialTick,CallbackInfoReturnable<Float> ci){
        if(DimensionMonitorClient.nightVision()&&entity==Minecraft.getInstance().getCameraEntity())ci.setReturnValue(1F);
    }
}
