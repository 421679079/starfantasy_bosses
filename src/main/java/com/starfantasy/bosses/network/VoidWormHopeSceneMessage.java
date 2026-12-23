package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.voidworm.VoidWormHopeSceneClient;
import static com.starfantasy.bosses.entity.voidworm.VoidWormHopeTimeline.COLUMN_COUNT;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormHopeSceneMessage(UUID id,ResourceLocation dimension,long start,Vec3 shield,Vec3 core,Vec3 head,List<Vec3> columns) {
    public VoidWormHopeSceneMessage {
        columns=List.copyOf(columns);
        if(columns.size()!=COLUMN_COUNT)throw new IllegalArgumentException("Expected "+COLUMN_COUNT+" hope columns");
    }
    public static void encode(VoidWormHopeSceneMessage m,FriendlyByteBuf b) {
        b.writeUUID(m.id);b.writeResourceLocation(m.dimension);b.writeLong(m.start);
        write(b,m.shield);write(b,m.core);write(b,m.head);
        for(var point:m.columns)write(b,point);
    }
    public static VoidWormHopeSceneMessage decode(FriendlyByteBuf b) {
        var id=b.readUUID();var dimension=b.readResourceLocation();long start=b.readLong();
        Vec3 shield=read(b),core=read(b),head=read(b);var columns=new java.util.ArrayList<Vec3>(COLUMN_COUNT);
        for(int i=0;i<COLUMN_COUNT;i++)columns.add(read(b));return new VoidWormHopeSceneMessage(id,dimension,start,shield,core,head,columns);
    }
    private static void write(FriendlyByteBuf b,Vec3 v){b.writeDouble(v.x);b.writeDouble(v.y);b.writeDouble(v.z);}
    private static Vec3 read(FriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
    public static void handle(VoidWormHopeSceneMessage message,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->VoidWormHopeSceneClient.accept(message)));context.setPacketHandled(true);
    }
}
