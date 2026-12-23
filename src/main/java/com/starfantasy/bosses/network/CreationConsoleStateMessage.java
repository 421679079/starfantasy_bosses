package com.starfantasy.bosses.network;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
public record CreationConsoleStateMessage(int action,int session,int sky,int ground,int beam){
    public static void encode(CreationConsoleStateMessage m,FriendlyByteBuf b){b.writeByte(m.action);b.writeInt(m.session);b.writeByte(m.sky);b.writeByte(m.ground);b.writeInt(m.beam);}
    public static CreationConsoleStateMessage decode(FriendlyByteBuf b){return new CreationConsoleStateMessage(b.readUnsignedByte(),b.readInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readInt());}
    public static void handle(CreationConsoleStateMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.CreationConsoleClient.accept(m)));c.setPacketHandled(true);}
}
