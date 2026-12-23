package com.starfantasy.bosses.mixin.client;

import com.starfantasy.bosses.combat.polearm.StaffDash;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class StaffDashEndpointMixin {
    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void starfantasy$acceptStaffEndpoint(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        var dash = player == null ? null : StaffDash.get(player);
        if (dash == null || !dash.travelling(player)) return;
        var flags = packet.getRelativeArguments();
        if (flags.size() == 2 && flags.contains(RelativeMovement.X_ROT) && flags.contains(RelativeMovement.Y_ROT)
                && packet.getXRot() == 0 && packet.getYRot() == 0) dash.acceptEndpoint();
    }
}
