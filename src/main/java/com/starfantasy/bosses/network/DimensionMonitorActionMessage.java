package com.starfantasy.bosses.network;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import com.starfantasy.bosses.halo.DimensionMonitor;

public record DimensionMonitorActionMessage(int session,int action,double x,double y,double z,UUID target) {
    public static void encode(DimensionMonitorActionMessage m,FriendlyByteBuf b){b.writeInt(m.session);b.writeByte(m.action);b.writeDouble(m.x);b.writeDouble(m.y);b.writeDouble(m.z);b.writeBoolean(m.target!=null);if(m.target!=null)b.writeUUID(m.target);}
    public static DimensionMonitorActionMessage decode(FriendlyByteBuf b){return new DimensionMonitorActionMessage(b.readInt(),b.readUnsignedByte(),b.readDouble(),b.readDouble(),b.readDouble(),b.readBoolean()?b.readUUID():null);}
    public static void handle(DimensionMonitorActionMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->{if(c.getSender()!=null)DimensionMonitor.request(c.getSender(),m);});c.setPacketHandled(true);}
}
