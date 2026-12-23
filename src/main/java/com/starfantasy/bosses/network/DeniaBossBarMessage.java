package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.bossbar.DeniaBossBarClientState;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record DeniaBossBarMessage(UUID bossEventId, int entityId, boolean remove) {
    public static DeniaBossBarMessage decode(FriendlyByteBuf b) { return new DeniaBossBarMessage(b.readUUID(), b.readVarInt(), b.readBoolean()); }
    public static void encode(DeniaBossBarMessage m, FriendlyByteBuf b) { b.writeUUID(m.bossEventId); b.writeVarInt(m.entityId); b.writeBoolean(m.remove); }
    public static void handle(DeniaBossBarMessage m, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DeniaBossBarClientState.accept(m)));
        context.setPacketHandled(true);
    }
}
