package com.starfantasy.mirrorboss.network;

import com.starfantasy.mirrorboss.client.MirrorBossFutureTipHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

import java.util.function.Supplier;

public record FutureTipMessage(int action, String translationKey, int durationTicks, int fadeTicks,
                               int verticalOffsetPixels, int minimumTopScreenPixels) {
    public static final int SHOW = 0;
    public static final int CLEAR = 1;

    public FutureTipMessage(int action, String translationKey, int durationTicks, int fadeTicks,
                            int verticalOffsetPixels) {
        this(action, translationKey, durationTicks, fadeTicks, verticalOffsetPixels, 0);
    }

    public static FutureTipMessage decode(FriendlyByteBuf buffer) {
        int action = buffer.readVarInt();
        String translationKey = buffer.readUtf(256);
        int durationTicks = buffer.readVarInt();
        int fadeTicks = buffer.readVarInt();
        int verticalOffsetPixels = buffer.readInt();
        int minimumTopScreenPixels = buffer.readVarInt();
        return new FutureTipMessage(action, translationKey, durationTicks, fadeTicks, verticalOffsetPixels,
                minimumTopScreenPixels);
    }

    public static void encode(FutureTipMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.action());
        buffer.writeUtf(message.translationKey());
        buffer.writeVarInt(message.durationTicks());
        buffer.writeVarInt(message.fadeTicks());
        buffer.writeInt(message.verticalOffsetPixels());
        buffer.writeVarInt(message.minimumTopScreenPixels());
    }

    public static void handle(FutureTipMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> {
                    if (message.action() == SHOW) {
                        MirrorBossFutureTipHud.show(message.translationKey(), message.durationTicks(), message.fadeTicks(),
                                message.verticalOffsetPixels(), message.minimumTopScreenPixels());
                    } else if (message.action() == CLEAR) {
                        MirrorBossFutureTipHud.clear();
                    }
                }));
        context.setPacketHandled(true);
    }
}
