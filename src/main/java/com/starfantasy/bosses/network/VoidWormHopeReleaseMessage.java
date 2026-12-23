package com.starfantasy.bosses.network;

import com.starfantasy.bosses.entity.voidworm.VoidWormHopeControl;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormHopeReleaseMessage(UUID id) {
    public static void encode(VoidWormHopeReleaseMessage m,FriendlyByteBuf b){b.writeUUID(m.id);}
    public static VoidWormHopeReleaseMessage decode(FriendlyByteBuf b){return new VoidWormHopeReleaseMessage(b.readUUID());}
    public static void handle(VoidWormHopeReleaseMessage m,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();context.enqueueWork(()->{var player=context.getSender();if(player!=null)VoidWormHopeControl.finish(player,m.id);});context.setPacketHandled(true);
    }
}
