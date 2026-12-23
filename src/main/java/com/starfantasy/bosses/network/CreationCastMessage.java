package com.starfantasy.bosses.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record CreationCastMessage(UUID player,long token,ResourceLocation dimension,Vec3 position,int elapsed,int action,int skill,int duration,double horizontalLimit) {
    public CreationCastMessage(UUID player,long token,ResourceLocation dimension,Vec3 position,int elapsed,int action,int skill){this(player,token,dimension,position,elapsed,action,skill,40,.1);}
    public CreationCastMessage(UUID player,long token,ResourceLocation dimension,Vec3 position,int elapsed,int action){this(player,token,dimension,position,elapsed,action,1);}
    public static final int START=0,CANCEL=1,FINISH=2;
    public static void encode(CreationCastMessage m,FriendlyByteBuf b){b.writeUUID(m.player);b.writeLong(m.token);b.writeResourceLocation(m.dimension);b.writeDouble(m.position.x);b.writeDouble(m.position.y);b.writeDouble(m.position.z);b.writeVarInt(m.elapsed);b.writeByte(m.action);b.writeByte(m.skill);b.writeVarInt(m.duration);b.writeDouble(m.horizontalLimit);}
    public static CreationCastMessage decode(FriendlyByteBuf b){return new CreationCastMessage(b.readUUID(),b.readLong(),b.readResourceLocation(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readVarInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readVarInt(),b.readDouble());}
    public static void handle(CreationCastMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.CreationCastEffect.receive(m)));c.setPacketHandled(true);}
}
