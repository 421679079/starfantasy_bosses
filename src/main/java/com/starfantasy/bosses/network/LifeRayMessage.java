package com.starfantasy.bosses.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record LifeRayMessage(UUID id,ResourceLocation dimension,Vec3 origin,Vec3 direction,Vec3 position,int age,int action) {
    public static final int FIRE=0,IMPACT=1;
    private static void vector(FriendlyByteBuf b,Vec3 v){b.writeDouble(v.x);b.writeDouble(v.y);b.writeDouble(v.z);}
    private static Vec3 vector(FriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
    public static void encode(LifeRayMessage m,FriendlyByteBuf b){b.writeUUID(m.id);b.writeResourceLocation(m.dimension);vector(b,m.origin);vector(b,m.direction);vector(b,m.position);b.writeVarInt(m.age);b.writeByte(m.action);}
    public static LifeRayMessage decode(FriendlyByteBuf b){return new LifeRayMessage(b.readUUID(),b.readResourceLocation(),vector(b),vector(b),vector(b),b.readVarInt(),b.readUnsignedByte());}
    public static void handle(LifeRayMessage m,Supplier<NetworkEvent.Context> supplier){var c=supplier.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.LifeRayEffect.receive(m)));c.setPacketHandled(true);}
}
