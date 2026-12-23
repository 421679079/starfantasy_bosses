package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.gravity.GravityState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class GravityConnectionMixin {
    @Shadow public ServerPlayer player;
    @Shadow private int aboveGroundTickCount;
    @Shadow private boolean clientIsFloating;
    @Inject(method = "tick", at = @At("HEAD"))
    private void starfantasy$authorizedGravity(CallbackInfo ci) {
        if (GravityState.inverted(player)) { aboveGroundTickCount = 0; clientIsFloating = false; }
    }
    @Redirect(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;resetFallDistance()V"))
    private void starfantasy$risingCanBeFalling(ServerPlayer player) {
        if (!GravityState.inverted(player)) player.resetFallDistance();
    }
}
