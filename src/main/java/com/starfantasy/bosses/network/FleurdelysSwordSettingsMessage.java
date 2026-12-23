package com.starfantasy.bosses.network;

import com.starfantasy.bosses.config.FleurdelysSwordSettings;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record FleurdelysSwordSettingsMessage(FleurdelysSwordSettings.Values values) {
    public static void encode(FleurdelysSwordSettingsMessage message, FriendlyByteBuf buf) {
        buf.writeDouble(message.values.attackDamage()); buf.writeDouble(message.values.attackSpeed()); buf.writeDouble(message.values.entityReach());
    }
    public static FleurdelysSwordSettingsMessage decode(FriendlyByteBuf buf) {
        return new FleurdelysSwordSettingsMessage(new FleurdelysSwordSettings.Values(buf.readDouble(), buf.readDouble(), buf.readDouble()));
    }
    public static void handle(FleurdelysSwordSettingsMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        if (context.getDirection() == NetworkDirection.PLAY_TO_CLIENT) context.enqueueWork(() -> FleurdelysSwordSettings.receive(message.values));
        context.setPacketHandled(true);
    }
}
