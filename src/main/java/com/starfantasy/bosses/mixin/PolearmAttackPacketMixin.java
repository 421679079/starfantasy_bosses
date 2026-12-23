package com.starfantasy.bosses.mixin;

import com.starfantasy.bosses.combat.polearm.PolearmCombat;
import com.starfantasy.bosses.item.PolearmItems;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PolearmAttackPacketMixin {
    @Shadow public ServerPlayer player;
    @Shadow private Vec3 awaitingPositionFromClient;

    @Inject(method = {"handleSetCarriedItem", "handlePlayerAction", "handleContainerClick",
            "handleSetCreativeModeSlot", "handlePickItem"}, at = @At("RETURN"))
    private void starfantasy$inventoryInput(CallbackInfo ci) {
        PolearmCombat.onInventoryInput(player);
    }

    @ModifyVariable(method="handleMovePlayer", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private ServerboundMovePlayerPacket starfantasy$dashLook(ServerboundMovePlayerPacket packet) {
        if (player.getServer() == null || !player.getServer().isSameThread() || awaitingPositionFromClient != null
                || !PolearmCombat.isDashing(player)) return packet;
        if (!Double.isFinite(packet.getX(0)) || !Double.isFinite(packet.getY(0)) || !Double.isFinite(packet.getZ(0))) return packet;
        return new ServerboundMovePlayerPacket.Rot(packet.getYRot(player.getYRot()), packet.getXRot(player.getXRot()), player.onGround());
    }

    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;setOnGroundWithKnownMovement(ZLnet/minecraft/world/phys/Vec3;)V",
            shift = At.Shift.AFTER))
    private void starfantasy$acceptedPlungeMovement(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        PolearmCombat.onAcceptedMovement(player);
    }

    @Redirect(method = "handleInteract", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;dispatch(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket$Handler;)V"))
    private void starfantasy$polearmInteraction(ServerboundInteractPacket packet, ServerboundInteractPacket.Handler original) {
        boolean comboTarget = PolearmItems.hasMoveset(player.getMainHandItem())
                && PolearmItems.comboTarget(packet.getTarget(player.serverLevel()));
        if (player.isSpectator() || !comboTarget && !PolearmCombat.isDescending(player) && !PolearmCombat.isDashing(player)) {
            packet.dispatch(original);
            return;
        }
        packet.dispatch(new ServerboundInteractPacket.Handler() {
            public void onInteraction(InteractionHand hand) { original.onInteraction(hand); }
            public void onInteraction(InteractionHand hand, Vec3 location) { original.onInteraction(hand, location); }
            public void onAttack() {  }
        });
    }
}
