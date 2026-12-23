package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.block.CorruptedKingAltarBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class AntitowerLiftConnectionMixin {
    @Shadow public ServerPlayer player;
    @Shadow private int aboveGroundTickCount;

    @Inject(method = "tick", at = @At("HEAD"))
    private void starFantasy$allowAltarLift(CallbackInfo ci) {
        if (CorruptedKingAltarBlockEntity.isBeamLiftActive(player)) {
            aboveGroundTickCount = 0;
        }
    }
}
