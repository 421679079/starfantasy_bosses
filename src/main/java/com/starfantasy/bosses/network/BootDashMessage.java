package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.YsmBootDash;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record BootDashMessage(UUID player, boolean backstep) {
    public static void encode(BootDashMessage message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.player);
        buffer.writeBoolean(message.backstep);
    }

    public static BootDashMessage decode(FriendlyByteBuf buffer) {
        return new BootDashMessage(buffer.readUUID(), buffer.readBoolean());
    }

    public static void handle(BootDashMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> YsmBootDash.start(message)));
        context.setPacketHandled(true);
    }
}
