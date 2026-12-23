package com.starfantasy.mirrorboss.network;

import com.starfantasy.mirrorboss.client.MirrorBossScreenEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

import java.util.function.Supplier;

public record RedShockwaveEffectMessage(int action, int durationTicks, int redSpreadTicks,
                                        float shockScale, float shockStrength, float redStrength) {
    public static final int OPEN_BARRIER = 0;
    public static final int CLOSE_BARRIER = 1;
    public static final int SCREEN_SHOCKWAVE = 2;

    public static RedShockwaveEffectMessage decode(FriendlyByteBuf buffer) {
        int action = buffer.readVarInt();
        int durationTicks = buffer.readVarInt();
        int redSpreadTicks = buffer.readVarInt();
        float shockScale = buffer.readFloat();
        float shockStrength = buffer.readFloat();
        float redStrength = buffer.readFloat();
        return new RedShockwaveEffectMessage(action, durationTicks, redSpreadTicks, shockScale, shockStrength, redStrength);
    }

    public static void encode(RedShockwaveEffectMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.action());
        buffer.writeVarInt(message.durationTicks());
        buffer.writeVarInt(message.redSpreadTicks());
        buffer.writeFloat(message.shockScale());
        buffer.writeFloat(message.shockStrength());
        buffer.writeFloat(message.redStrength());
    }

    public static void handle(RedShockwaveEffectMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> {
                    if (message.action() == OPEN_BARRIER) {
                        MirrorBossScreenEffects.openRedBarrier(
                                message.durationTicks(),
                                message.redSpreadTicks(),
                                message.shockScale(),
                                message.shockStrength(),
                                message.redStrength()
                        );
                    } else if (message.action() == CLOSE_BARRIER) {
                        MirrorBossScreenEffects.closeRedBarrier(message.durationTicks());
                    } else if (message.action() == SCREEN_SHOCKWAVE) {
                        MirrorBossScreenEffects.playScreenShockwave(
                                message.durationTicks(),
                                message.shockScale(),
                                message.shockStrength()
                        );
                    }
                }));
        context.setPacketHandled(true);
    }
}
