package com.starfantasy.bosses.network;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import com.starfantasy.bosses.halo.CreationRealm;
public record CreationPowerMessage(int action) {
    public static void encode(CreationPowerMessage m,FriendlyByteBuf b){b.writeByte(m.action);}
    public static CreationPowerMessage decode(FriendlyByteBuf b){return new CreationPowerMessage(b.readByte());}
    public static void handle(CreationPowerMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->{var p=c.getSender();if(p==null)return;switch(m.action){case 0,1->CreationRealm.select(p,m.action);case 4->CreationRealm.select(p,2);case 5->CreationRealm.select(p,3);case 2->CreationRealm.input(p,true);case 3->CreationRealm.input(p,false);default->{}}});c.setPacketHandled(true);}
}
