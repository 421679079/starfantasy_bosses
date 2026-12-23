package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.voidworm.VoidWormSupportClient;
import java.util.UUID;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormSupportMessage(UUID id,ResourceLocation dimension,int head,long start,Vec3 clock,
        Vec3 outward,Vec3 landing,boolean deniaSupport,List<Actor> actors,boolean remove) {
    public com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.Timing timing(){
        return com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.timing(deniaSupport);
    }
    public Vec3 neck() {
        return com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.core(clock.subtract(outward.scale(14)),outward)
                .add(0,com.starfantasy.bosses.entity.voidworm.VoidWormSupportTimeline.NECK_HEIGHT,0);
    }
    public record Actor(UUID player,Vec3 home,float yaw,float pitch){}
    private static void vector(FriendlyByteBuf b,Vec3 v){b.writeDouble(v.x);b.writeDouble(v.y);b.writeDouble(v.z);}
    private static Vec3 vector(FriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
    public static void encode(VoidWormSupportMessage m,FriendlyByteBuf b) {
        b.writeUUID(m.id);b.writeResourceLocation(m.dimension);b.writeVarInt(m.head);b.writeLong(m.start);
        vector(b,m.clock);vector(b,m.outward);vector(b,m.landing);b.writeBoolean(m.deniaSupport);b.writeBoolean(m.remove);
        b.writeCollection(m.actors,(buf,a)->{buf.writeUUID(a.player);vector(buf,a.home);buf.writeFloat(a.yaw);buf.writeFloat(a.pitch);});
    }
    public static VoidWormSupportMessage decode(FriendlyByteBuf b) {
        var id=b.readUUID();var dimension=b.readResourceLocation();int head=b.readVarInt();long start=b.readLong();
        Vec3 clock=vector(b),outward=vector(b),landing=vector(b);boolean deniaSupport=b.readBoolean(),remove=b.readBoolean();
        var actors=b.readList(buf->new Actor(buf.readUUID(),vector(buf),buf.readFloat(),buf.readFloat()));
        return new VoidWormSupportMessage(id,dimension,head,start,clock,outward,landing,deniaSupport,actors,remove);
    }
    public static void handle(VoidWormSupportMessage m,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->VoidWormSupportClient.accept(m)));
        context.setPacketHandled(true);
    }
}
