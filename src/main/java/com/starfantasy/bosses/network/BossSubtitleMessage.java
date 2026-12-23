package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.BossSubtitleOverlay;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record BossSubtitleMessage(UUID id,ResourceLocation dimension,Component speaker,Component text,long start,int holdTicks) {
    public static final int FADE_TICKS=10;
    public static void encode(BossSubtitleMessage m,FriendlyByteBuf b) {
        b.writeUUID(m.id);b.writeResourceLocation(m.dimension);b.writeComponent(m.speaker);b.writeComponent(m.text);
        b.writeLong(m.start);b.writeVarInt(m.holdTicks);
    }
    public static BossSubtitleMessage decode(FriendlyByteBuf b) {
        return new BossSubtitleMessage(b.readUUID(),b.readResourceLocation(),b.readComponent(),b.readComponent(),b.readLong(),b.readVarInt());
    }
    public static void handle(BossSubtitleMessage m,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)
            context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->BossSubtitleOverlay.accept(m)));
        context.setPacketHandled(true);
    }
}
