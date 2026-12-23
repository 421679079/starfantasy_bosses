package com.starfantasy.bosses.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record CreationTransferMessage(UUID player,long token,ResourceLocation dimension,Vec3 position,int elapsed,boolean arrival) {
    public static void encode(CreationTransferMessage m,FriendlyByteBuf b){b.writeUUID(m.player);b.writeLong(m.token);b.writeResourceLocation(m.dimension);b.writeDouble(m.position.x);b.writeDouble(m.position.y);b.writeDouble(m.position.z);b.writeVarInt(m.elapsed);b.writeBoolean(m.arrival);}
    public static CreationTransferMessage decode(FriendlyByteBuf b){return new CreationTransferMessage(b.readUUID(),b.readLong(),b.readResourceLocation(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readVarInt(),b.readBoolean());}
    public static void handle(CreationTransferMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.CreationTransferEffect.receive(m)));c.setPacketHandled(true);}
}
