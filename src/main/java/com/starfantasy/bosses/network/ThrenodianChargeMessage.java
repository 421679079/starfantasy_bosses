package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.ThrenodianChargeRipple;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record ThrenodianChargeMessage(int playerId, boolean rightHand, boolean full) {
    public static ThrenodianChargeMessage decode(FriendlyByteBuf buffer) {
        return new ThrenodianChargeMessage(buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean());
    }

    public static void encode(ThrenodianChargeMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.playerId);
        buffer.writeBoolean(message.rightHand);
        buffer.writeBoolean(message.full);
    }

    public static void handle(ThrenodianChargeMessage message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ThrenodianChargeRipple.start(message.playerId, message.rightHand, message.full)));
        context.setPacketHandled(true);
    }
}
