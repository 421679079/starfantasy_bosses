package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.voidworm.VoidWormHopeSceneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class VoidWormHopeLookMixin {
    @Inject(method="turn",at=@At("HEAD"),cancellable=true)
    private void starfantasy$holdLook(double yaw,double pitch,CallbackInfo ci) {
        if((Object)this==Minecraft.getInstance().player&&VoidWormHopeSceneClient.locked())ci.cancel();
    }
}
