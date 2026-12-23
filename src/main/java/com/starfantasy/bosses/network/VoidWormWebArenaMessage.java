package com.starfantasy.bosses.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormWebArenaMessage(UUID id,ResourceLocation dimension,Vec3 center,boolean active) {
    public static void encode(VoidWormWebArenaMessage m,FriendlyByteBuf b){b.writeUUID(m.id);b.writeResourceLocation(m.dimension);b.writeDouble(m.center.x);b.writeDouble(m.center.y);b.writeDouble(m.center.z);b.writeBoolean(m.active);}
    public static VoidWormWebArenaMessage decode(FriendlyByteBuf b){return new VoidWormWebArenaMessage(b.readUUID(),b.readResourceLocation(),new Vec3(b.readDouble(),b.readDouble(),b.readDouble()),b.readBoolean());}
    public static void handle(VoidWormWebArenaMessage m,Supplier<NetworkEvent.Context> supplier) {
        var context=supplier.get();context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->Client.accept(m)));
        context.setPacketHandled(true);
    }
    private static final class Client {
        static void accept(VoidWormWebArenaMessage m) {
            var level=net.minecraft.client.Minecraft.getInstance().level;
            if(level!=null&&level.dimension().location().equals(m.dimension))
                com.starfantasy.bosses.entity.voidworm.VoidWormWebArena.accept(level,m.id,m.center,m.active);
        }
    }
}
