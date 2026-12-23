package com.starfantasy.bosses.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record CreationHaloStateMessage(boolean active) {
    public static void encode(CreationHaloStateMessage message, FriendlyByteBuf buffer) { buffer.writeBoolean(message.active); }
    public static CreationHaloStateMessage decode(FriendlyByteBuf buffer) { return new CreationHaloStateMessage(buffer.readBoolean()); }
    public static void handle(CreationHaloStateMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.starfantasy.bosses.client.halo.CreationHaloClient.state(message.active)));
        context.setPacketHandled(true);
    }
}
