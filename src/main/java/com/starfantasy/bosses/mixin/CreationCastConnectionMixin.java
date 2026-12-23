package com.starfantasy.bosses.mixin;
import com.starfantasy.bosses.halo.CreationCastMovement;
import com.starfantasy.bosses.item.WeaponGuard;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreationCastConnectionMixin {
    @Shadow public ServerPlayer player;
    @Shadow private Vec3 awaitingPositionFromClient;
    @Unique private boolean starfantasy$castClipped;
    @ModifyVariable(method="handleMovePlayer",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private ServerboundMovePlayerPacket starfantasy$limitCastPacket(ServerboundMovePlayerPacket packet){
        if(player.getServer()==null||!player.getServer().isSameThread())return packet;
        starfantasy$castClipped=false;
        if (awaitingPositionFromClient != null) return packet;
        if (!packet.hasPosition()) {
            WeaponGuard.onMovementPacket(player, player.position(), packet.isOnGround());
            return packet;
        }
        Vec3 desired=new Vec3(packet.getX(player.getX()),packet.getY(player.getY()),packet.getZ(player.getZ()));
        if(!Double.isFinite(desired.lengthSqr()))return packet;
        WeaponGuard.onMovementPacket(player, desired, packet.isOnGround());
        Vec3 safe=CreationCastMovement.packetPosition(player,desired);
        if(safe.distanceToSqr(desired)<1E-12)return packet;
        starfantasy$castClipped=true;
        return new ServerboundMovePlayerPacket.PosRot(safe.x,safe.y,safe.z,packet.getYRot(player.getYRot()),packet.getXRot(player.getXRot()),packet.isOnGround());
    }
    @Inject(method="handleMovePlayer",at=@At("RETURN"))
    private void starfantasy$syncCastPosition(ServerboundMovePlayerPacket packet,CallbackInfo ci){
        if(player.getServer()==null||!player.getServer().isSameThread()||!starfantasy$castClipped)return;
        starfantasy$castClipped=false;
        player.connection.teleport(player.getX(),player.getY(),player.getZ(),player.getYRot(),player.getXRot());
        CreationCastMovement.apply(player);
    }
}
