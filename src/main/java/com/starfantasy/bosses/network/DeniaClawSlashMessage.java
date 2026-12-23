package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.denia.DeniaClawSlashClient;
import com.starfantasy.library.vfx.api.LongHandAttack;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;

public record DeniaClawSlashMessage(double x, double y, double z,
                                    float forwardX, float forwardZ,
                                    int style, float scale) {
    public static LongHandAttack attackForStyle(int style) {
        if (style <= 0) return LongHandAttack.LEFT;
        return style == 1 ? LongHandAttack.RIGHT : LongHandAttack.CROSS;
    }

    public static DeniaClawSlashMessage decode(FriendlyByteBuf buffer) {
        return new DeniaClawSlashMessage(
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readVarInt(),
                buffer.readFloat()
        );
    }

    public static void encode(DeniaClawSlashMessage message, FriendlyByteBuf buffer) {
        buffer.writeDouble(message.x());
        buffer.writeDouble(message.y());
        buffer.writeDouble(message.z());
        buffer.writeFloat(message.forwardX());
        buffer.writeFloat(message.forwardZ());
        buffer.writeVarInt(message.style());
        buffer.writeFloat(message.scale());
    }

    public static void handle(DeniaClawSlashMessage message,
                              Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> DeniaClawSlashClient.accept(message)));
        context.setPacketHandled(true);
    }
}
