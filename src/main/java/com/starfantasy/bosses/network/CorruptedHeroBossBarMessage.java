package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.bossbar.CorruptedHeroBossBarClientState;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

public record CorruptedHeroBossBarMessage(UUID bossEventId, int entityId, boolean remove) {
    public static CorruptedHeroBossBarMessage decode(FriendlyByteBuf buffer) {
        return new CorruptedHeroBossBarMessage(
                buffer.readUUID(),
                buffer.readVarInt(),
                buffer.readBoolean()
        );
    }

    public static void encode(CorruptedHeroBossBarMessage message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.bossEventId());
        buffer.writeVarInt(message.entityId());
        buffer.writeBoolean(message.remove());
    }

    public static void handle(CorruptedHeroBossBarMessage message,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CorruptedHeroBossBarClientState.accept(message)));
        context.setPacketHandled(true);
    }
}
