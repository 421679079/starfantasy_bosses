package com.starfantasy.bosses.network;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import com.starfantasy.bosses.halo.CreationRealmConsole;
public record CreationConsoleActionMessage(int session,int action,int value){
    public static void encode(CreationConsoleActionMessage m,FriendlyByteBuf b){b.writeInt(m.session);b.writeByte(m.action);b.writeInt(m.value);}
    public static CreationConsoleActionMessage decode(FriendlyByteBuf b){return new CreationConsoleActionMessage(b.readInt(),b.readUnsignedByte(),b.readInt());}
    public static void handle(CreationConsoleActionMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->{var p=c.getSender();if(p!=null)CreationRealmConsole.request(p,m.session,m.action,m.value);});c.setPacketHandled(true);}
}
