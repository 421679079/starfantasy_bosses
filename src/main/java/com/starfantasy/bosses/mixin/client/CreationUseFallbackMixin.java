package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.halo.CreationHaloClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class CreationUseFallbackMixin {
    @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true)
    private void starfantasy$beginUse(CallbackInfo ci){if(CreationHaloClient.beforeVanillaUse())ci.cancel();}

    @Inject(method="startUseItem",at=@At("TAIL"))
    private void starfantasy$unusedUse(CallbackInfo ci){CreationHaloClient.afterVanillaUse();}
}
