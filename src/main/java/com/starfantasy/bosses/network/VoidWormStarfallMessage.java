package com.starfantasy.bosses.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormStarfallMessage(UUID id, ResourceLocation dimension, Vec3 center, long start,int chargeTicks) {
    public static void encode(VoidWormStarfallMessage m, FriendlyByteBuf b) {
        b.writeUUID(m.id); b.writeResourceLocation(m.dimension);
        b.writeDouble(m.center.x); b.writeDouble(m.center.y); b.writeDouble(m.center.z); b.writeLong(m.start);b.writeVarInt(m.chargeTicks);
    }
    public static VoidWormStarfallMessage decode(FriendlyByteBuf b) {
        return new VoidWormStarfallMessage(b.readUUID(), b.readResourceLocation(),
                new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readLong(),b.readVarInt());
    }
    public static void handle(VoidWormStarfallMessage m, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.starfantasy.bosses.client.voidworm.VoidWormStarfallRenderer.accept(m)));
        context.setPacketHandled(true);
    }
}
