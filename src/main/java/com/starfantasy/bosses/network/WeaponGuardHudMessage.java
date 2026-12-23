package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.WeaponGuardClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record WeaponGuardHudMessage(int playerId, ResourceLocation dimension, boolean visible, long serverTick,
        long windowEnd, long cooldownEnd, int cooldownLength, double horizontalLimit) {
    public static void encode(WeaponGuardHudMessage m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.playerId);
        buf.writeResourceLocation(m.dimension);
        buf.writeBoolean(m.visible);
        buf.writeVarLong(m.serverTick);
        buf.writeVarLong(m.windowEnd);
        buf.writeVarLong(m.cooldownEnd);
        buf.writeVarInt(m.cooldownLength);
        buf.writeDouble(m.horizontalLimit);
    }
    public static WeaponGuardHudMessage decode(FriendlyByteBuf buf) {
        return new WeaponGuardHudMessage(buf.readVarInt(), buf.readResourceLocation(), buf.readBoolean(),
                buf.readVarLong(), buf.readVarLong(), buf.readVarLong(), buf.readVarInt(), buf.readDouble());
    }
    public static void handle(WeaponGuardHudMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> WeaponGuardClient.receive(message)));
        context.setPacketHandled(true);
    }
}
