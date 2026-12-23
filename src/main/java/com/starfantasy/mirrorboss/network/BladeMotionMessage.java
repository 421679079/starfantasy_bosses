package com.starfantasy.mirrorboss.network;

import com.starfantasy.mirrorboss.client.YsmMirrorBossClientBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

import java.util.function.Supplier;

public record BladeMotionMessage(int entityId, String comboId, boolean clearAnimationLayer) {
    public static BladeMotionMessage decode(FriendlyByteBuf buffer) {
        return new BladeMotionMessage(buffer.readVarInt(), buffer.readUtf(), buffer.readBoolean());
    }

    public static void encode(BladeMotionMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId());
        buffer.writeUtf(message.comboId());
        buffer.writeBoolean(message.clearAnimationLayer());
    }

    public static void handle(BladeMotionMessage message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> YsmMirrorBossClientBridge.applyBladeMotion(
                        message.entityId(),
                        message.comboId(),
                        message.clearAnimationLayer()
                )));
        context.setPacketHandled(true);
    }
}
