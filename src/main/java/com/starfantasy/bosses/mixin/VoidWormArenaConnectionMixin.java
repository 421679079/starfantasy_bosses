package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.entity.voidworm.VoidWormWebArena;
import java.util.Set;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class VoidWormArenaConnectionMixin {
    @Shadow public ServerPlayer player;
    @Unique private boolean starfantasy$correctingArenaTeleport,starfantasy$correctedArenaPacket;
    @Inject(method="teleport(DDDFFLjava/util/Set;)V",at=@At("HEAD"),cancellable=true)
    private void starfantasy$clipTeleport(double x,double y,double z,float yaw,float pitch,Set<RelativeMovement> flags,CallbackInfo ci) {
        if(starfantasy$correctingArenaTeleport)return;
        var safe=VoidWormWebArena.constrain(player,new Vec3(x,y,z));
        if(safe.x==x&&safe.y==y&&safe.z==z)return;
        starfantasy$correctingArenaTeleport=true;
        try{player.connection.teleport(safe.x,safe.y,safe.z,yaw,pitch,flags);}finally{starfantasy$correctingArenaTeleport=false;}
        VoidWormWebArena.trimVelocity(player,safe);ci.cancel();
    }
    @ModifyVariable(method="handleMovePlayer",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private ServerboundMovePlayerPacket starfantasy$clipMovementPacket(ServerboundMovePlayerPacket packet) {
        if(player.getServer()==null||!player.getServer().isSameThread())return packet;
        starfantasy$correctedArenaPacket=false;
        var desired=new Vec3(packet.getX(player.getX()),packet.getY(player.getY()),packet.getZ(player.getZ()));
        var safe=VoidWormWebArena.constrain(player,desired);
        if(safe.equals(desired))return packet;
        starfantasy$correctedArenaPacket=true;
        return new ServerboundMovePlayerPacket.PosRot(safe.x,safe.y,safe.z,packet.getYRot(player.getYRot()),packet.getXRot(player.getXRot()),packet.isOnGround());
    }
    @Inject(method="handleMovePlayer",at=@At("RETURN"))
    private void starfantasy$syncClippedPacket(ServerboundMovePlayerPacket packet,CallbackInfo ci) {
        if(player.getServer()==null||!player.getServer().isSameThread()||!starfantasy$correctedArenaPacket)return;
        starfantasy$correctedArenaPacket=false;
        player.connection.teleport(player.getX(),player.getY(),player.getZ(),player.getYRot(),player.getXRot());
        VoidWormWebArena.trimVelocity(player,player.position());
    }
}
