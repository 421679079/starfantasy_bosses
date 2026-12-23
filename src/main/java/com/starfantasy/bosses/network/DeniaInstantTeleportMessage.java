package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.denia.DeniaInstantTeleportClient;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

public record DeniaInstantTeleportMessage(int entityId,
                                          double fromX, double fromY, double fromZ,
                                          double toX, double toY, double toZ,
                                          float visualYOffset,
                                          float visualScale,
                                          float blinkVolume) {
    public static DeniaInstantTeleportMessage decode(FriendlyByteBuf buffer) {
        return new DeniaInstantTeleportMessage(
                buffer.readVarInt(),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat()
        );
    }

    public static void encode(DeniaInstantTeleportMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId());
        buffer.writeDouble(message.fromX());
        buffer.writeDouble(message.fromY());
        buffer.writeDouble(message.fromZ());
        buffer.writeDouble(message.toX());
        buffer.writeDouble(message.toY());
        buffer.writeDouble(message.toZ());
        buffer.writeFloat(message.visualYOffset());
        buffer.writeFloat(message.visualScale());
        buffer.writeFloat(message.blinkVolume());
    }

    public static void handle(DeniaInstantTeleportMessage message,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> DeniaInstantTeleportClient.accept(message)));
        context.setPacketHandled(true);
    }
}
