package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.entity.voidworm.VoidWormHopeControl;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class VoidWormHopeConnectionMixin {
    @Shadow public ServerPlayer player;
    @Shadow private int aboveGroundTickCount;
    @Inject(method={"handleMovePlayer","handlePlayerAction","handleUseItem","handleUseItemOn","handleInteract","handleSetCarriedItem","handleContainerClick"},at=@At("HEAD"),cancellable=true)
    private void starfantasy$holdGameplay(CallbackInfo ci) {
        if(player.getServer()!=null&&player.getServer().isSameThread()
                &&VoidWormHopeControl.locked(player))ci.cancel();
    }
    @ModifyVariable(method="handleMovePlayer",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private ServerboundMovePlayerPacket starfantasy$keepOppressedPosition(ServerboundMovePlayerPacket packet) {
        if(player.getServer()!=null&&player.getServer().isSameThread()&&com.starfantasy.bosses.effect.OppressionMobEffect.immobilized(player))
            return new ServerboundMovePlayerPacket.Rot(packet.getYRot(player.getYRot()),packet.getXRot(player.getXRot()),player.onGround());
        return packet;
    }
    @Inject(method="tick",at=@At("HEAD"))
    private void starfantasy$cinematicNotFlying(CallbackInfo ci){if(VoidWormHopeControl.locked(player)||com.starfantasy.bosses.effect.OppressionMobEffect.immobilized(player))aboveGroundTickCount=0;}
}
