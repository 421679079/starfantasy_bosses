package com.starfantasy.bosses.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record CreationHaloToggleMessage() {
    public static void encode(CreationHaloToggleMessage message, FriendlyByteBuf buffer) {}
    public static CreationHaloToggleMessage decode(FriendlyByteBuf buffer) { return new CreationHaloToggleMessage(); }
    public static void handle(CreationHaloToggleMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> {  });
        context.setPacketHandled(true);
    }
}
