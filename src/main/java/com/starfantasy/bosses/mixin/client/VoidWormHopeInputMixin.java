package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.client.voidworm.VoidWormHopeSceneClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class VoidWormHopeInputMixin {
    @Inject(method="handleKeybinds",at=@At("HEAD"),cancellable=true)
    private void starfantasy$holdGameplay(CallbackInfo ci){if(VoidWormHopeSceneClient.locked())ci.cancel();}
}
