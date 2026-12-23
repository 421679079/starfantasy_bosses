package com.starfantasy.bosses.network;

import com.starfantasy.bosses.client.WeaponGuardAnimation;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record WeaponGuardPoseMessage(UUID player, ResourceLocation dimension, Phase phase, int age, int remaining) {
    public enum Phase { RAISE, IMPACT, LOWER }

    public static void encode(WeaponGuardPoseMessage m, FriendlyByteBuf buf) {
        buf.writeUUID(m.player);
        buf.writeResourceLocation(m.dimension);
        buf.writeEnum(m.phase);
        buf.writeVarInt(m.age);
        buf.writeVarInt(m.remaining);
    }

    public static WeaponGuardPoseMessage decode(FriendlyByteBuf buf) {
        return new WeaponGuardPoseMessage(buf.readUUID(), buf.readResourceLocation(), buf.readEnum(Phase.class),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(WeaponGuardPoseMessage m, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WeaponGuardAnimation.receive(m)));
        context.setPacketHandled(true);
    }
}
