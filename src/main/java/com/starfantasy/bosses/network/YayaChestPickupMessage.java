package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.yaya.YayaChestPickupClient;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record YayaChestPickupMessage(int entityId, BlockPos chest, ItemStack stack) {
    public static Vec3 flightPosition(BlockPos chest, Vec3 target, float progress) {
        Vec3 origin = Vec3.atBottomCenterOf(chest).add(0, .82, 0);
        return origin.lerp(target, progress * progress).add(0, 1.2 * progress * (1 - progress), 0);
    }

    public static YayaChestPickupMessage decode(FriendlyByteBuf buffer) {
        return new YayaChestPickupMessage(buffer.readVarInt(), buffer.readBlockPos(), buffer.readItem());
    }

    public static void encode(YayaChestPickupMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId());
        buffer.writeBlockPos(message.chest());
        buffer.writeItem(message.stack());
    }

    public static void handle(YayaChestPickupMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> YayaChestPickupClient.accept(message)));
        context.setPacketHandled(true);
    }
}
