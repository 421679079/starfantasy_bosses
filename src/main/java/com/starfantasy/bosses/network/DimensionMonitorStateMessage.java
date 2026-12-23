package com.starfantasy.bosses.network;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public record DimensionMonitorStateMessage(int session,int action,ResourceLocation dimension,double x,double y,double z,int value,List<Entry> players) {
    public record Entry(UUID id,String name){}
    public static void encode(DimensionMonitorStateMessage m,FriendlyByteBuf b){b.writeInt(m.session);b.writeByte(m.action);b.writeResourceLocation(m.dimension);b.writeDouble(m.x);b.writeDouble(m.y);b.writeDouble(m.z);b.writeInt(m.value);b.writeVarInt(m.players.size());for(var p:m.players){b.writeUUID(p.id);b.writeUtf(p.name,64);}}
    public static DimensionMonitorStateMessage decode(FriendlyByteBuf b){int session=b.readInt(),action=b.readUnsignedByte();var dim=b.readResourceLocation();double x=b.readDouble(),y=b.readDouble(),z=b.readDouble();int value=b.readInt(),size=b.readVarInt();if(size<0||size>1024)throw new IllegalArgumentException("Monitor player list too large");var players=new ArrayList<Entry>();for(int i=0;i<size;i++)players.add(new Entry(b.readUUID(),b.readUtf(64)));return new DimensionMonitorStateMessage(session,action,dim,x,y,z,value,List.copyOf(players));}
    public static void handle(DimensionMonitorStateMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.DimensionMonitorClient.accept(m)));c.setPacketHandled(true);}
}
