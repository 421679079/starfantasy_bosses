package com.starfantasy.mirrorboss.network;

import com.starfantasy.mirrorboss.client.MirrorBossClientEnabledEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

import java.util.function.Supplier;

public record MirrorBossClientResetMessage(String reason) {
    public static MirrorBossClientResetMessage decode(FriendlyByteBuf buffer) {
        return new MirrorBossClientResetMessage(buffer.readUtf(128));
    }

    public static void encode(MirrorBossClientResetMessage message, FriendlyByteBuf buffer) {
        buffer.writeUtf(message.reason() == null ? "" : message.reason(), 128);
    }

    public static void handle(MirrorBossClientResetMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MirrorBossClientEnabledEvents.clearClientStateFromServer(message.reason())));
        context.setPacketHandled(true);
    }
}
