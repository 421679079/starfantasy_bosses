package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.ThreeRealmsBlockRenderer;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record ThreeRealmsBlockMessage(UUID player,ResourceLocation dimension) {
    public static void encode(ThreeRealmsBlockMessage message,FriendlyByteBuf buffer) {
        buffer.writeUUID(message.player);buffer.writeResourceLocation(message.dimension);
    }
    public static ThreeRealmsBlockMessage decode(FriendlyByteBuf buffer) {
        return new ThreeRealmsBlockMessage(buffer.readUUID(),buffer.readResourceLocation());
    }
    public static void handle(ThreeRealmsBlockMessage message,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)
            context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ThreeRealmsBlockRenderer.accept(message)));
        context.setPacketHandled(true);
    }
}
