package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.bossbar.VoidWormBossBarClientState;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record VoidWormBossBarMessage(UUID bossEventId, boolean remove) {
    public static VoidWormBossBarMessage decode(FriendlyByteBuf buffer) {
        return new VoidWormBossBarMessage(buffer.readUUID(), buffer.readBoolean());
    }

    public static void encode(VoidWormBossBarMessage message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.bossEventId());
        buffer.writeBoolean(message.remove());
    }

    public static void handle(VoidWormBossBarMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> VoidWormBossBarClientState.accept(message)));
        context.setPacketHandled(true);
    }
}
