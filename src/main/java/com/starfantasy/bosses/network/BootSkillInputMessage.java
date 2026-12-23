package com.starfantasy.bosses.network;

import com.starfantasy.bosses.item.BootSkills;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record BootSkillInputMessage(float forward, float left) {
    public static void encode(BootSkillInputMessage message, FriendlyByteBuf buffer) {
        buffer.writeFloat(message.forward);
        buffer.writeFloat(message.left);
    }

    public static BootSkillInputMessage decode(FriendlyByteBuf buffer) {
        return new BootSkillInputMessage(buffer.readFloat(), buffer.readFloat());
    }

    public static void handle(BootSkillInputMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        var player = context.getSender();
        if (player != null) context.enqueueWork(() -> BootSkills.use(player, message.forward, message.left));
        context.setPacketHandled(true);
    }
}
