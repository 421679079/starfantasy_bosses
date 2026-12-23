package com.starfantasy.bosses.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record SeraphShieldMessage(UUID player,long token,ResourceLocation dimension,Vec3 position,float yaw,
                                  int age,int duration,int layers,int remaining,int action) {
    public static final int START=0,BLOCK=1,END=2;
    public static void encode(SeraphShieldMessage m,FriendlyByteBuf b){b.writeUUID(m.player);b.writeLong(m.token);b.writeResourceLocation(m.dimension);
        b.writeDouble(m.position.x);b.writeDouble(m.position.y);b.writeDouble(m.position.z);b.writeFloat(m.yaw);
        b.writeVarInt(m.age);b.writeVarInt(m.duration);b.writeVarInt(m.layers);b.writeVarInt(m.remaining);b.writeByte(m.action);}
    public static SeraphShieldMessage decode(FriendlyByteBuf b){return new SeraphShieldMessage(b.readUUID(),b.readLong(),b.readResourceLocation(),
            new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readFloat(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readUnsignedByte());}
    public static void handle(SeraphShieldMessage m,Supplier<NetworkEvent.Context> s){var c=s.get();
        c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.bosses.client.halo.SeraphShieldEffect.receive(m)));c.setPacketHandled(true);}
}
