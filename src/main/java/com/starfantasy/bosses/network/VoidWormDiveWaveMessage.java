package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.voidworm.VoidWormDiveWaveRenderer;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormDiveWaveMessage(UUID id,ResourceLocation dimension,Vec3 center,long start,int progress,boolean remove) {
    public static void encode(VoidWormDiveWaveMessage m,FriendlyByteBuf b) {
        b.writeUUID(m.id);b.writeResourceLocation(m.dimension);
        b.writeDouble(m.center.x);b.writeDouble(m.center.y);b.writeDouble(m.center.z);b.writeLong(m.start);b.writeVarInt(m.progress);b.writeBoolean(m.remove);
    }
    public static VoidWormDiveWaveMessage decode(FriendlyByteBuf b) {
        return new VoidWormDiveWaveMessage(b.readUUID(),b.readResourceLocation(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readLong(),b.readVarInt(),b.readBoolean());
    }
    public static void handle(VoidWormDiveWaveMessage message,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)
            context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->VoidWormDiveWaveRenderer.accept(message)));
        context.setPacketHandled(true);
    }
}
