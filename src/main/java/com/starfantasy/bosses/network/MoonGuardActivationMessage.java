package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.MoonGuardClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record MoonGuardActivationMessage(int entityId) {
    public static void encode(MoonGuardActivationMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId);
    }

    public static MoonGuardActivationMessage decode(FriendlyByteBuf buffer) {
        return new MoonGuardActivationMessage(buffer.readVarInt());
    }

    public static void handle(MoonGuardActivationMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        if (context.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> MoonGuardClientEffects.activate(message.entityId)));
        }
        context.setPacketHandled(true);
    }
}
