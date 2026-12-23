package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.voidworm.VoidWormExecutionScreenEffects;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormExecutionMessage(UUID id,ResourceLocation dimension,int kind,long start) {
    public static final int TIMELINE=0,CLEAR=1,PROTECT=2,STOP_DISTORTION=3,HOPE=4,HOPE_MUSIC=5,IDEAL_CITY_SHIELD=6,HOPE_FADE=7,HOPE_FINISH=8;
    public static void encode(VoidWormExecutionMessage m,FriendlyByteBuf b){b.writeUUID(m.id);b.writeResourceLocation(m.dimension);b.writeVarInt(m.kind);b.writeLong(m.start);}
    public static VoidWormExecutionMessage decode(FriendlyByteBuf b){return new VoidWormExecutionMessage(b.readUUID(),b.readResourceLocation(),b.readVarInt(),b.readLong());}
    public static void handle(VoidWormExecutionMessage m,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)
            context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->VoidWormExecutionScreenEffects.accept(m)));
        context.setPacketHandled(true);
    }
}
