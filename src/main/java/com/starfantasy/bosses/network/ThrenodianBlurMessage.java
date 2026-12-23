package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.fleurdelys.FleurdelysBladeFilters;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record ThrenodianBlurMessage(ResourceLocation dimension, long endTick) {
    public static ThrenodianBlurMessage decode(FriendlyByteBuf buffer) {
        return new ThrenodianBlurMessage(buffer.readResourceLocation(), buffer.readLong());
    }

    public static void encode(ThrenodianBlurMessage message, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(message.dimension);
        buffer.writeLong(message.endTick);
    }

    public static void handle(ThrenodianBlurMessage message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> FleurdelysBladeFilters.startLanceBlur(message.dimension, message.endTick)));
        context.setPacketHandled(true);
    }
}
