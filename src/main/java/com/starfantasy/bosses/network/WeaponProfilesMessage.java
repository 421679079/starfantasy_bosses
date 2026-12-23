package com.starfantasy.bosses.network;

import com.starfantasy.bosses.item.WeaponProfiles;
import com.starfantasy.bosses.item.WeaponProfiles.Profile;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

public record WeaponProfilesMessage(Map<ResourceLocation, Profile> profiles) {
    public static void encode(WeaponProfilesMessage message, FriendlyByteBuf buf) {
        buf.writeMap(message.profiles, FriendlyByteBuf::writeResourceLocation, (out, profile) -> {
            out.writeNullable(profile.type(), FriendlyByteBuf::writeEnum);
            out.writeNullable(profile.color(), FriendlyByteBuf::writeInt);
            out.writeNullable(profile.guard(), FriendlyByteBuf::writeBoolean);
        });
    }

    public static WeaponProfilesMessage decode(FriendlyByteBuf buf) {
        return new WeaponProfilesMessage(buf.readMap(FriendlyByteBuf::readResourceLocation, in ->
                new Profile(in.readNullable(b -> b.readEnum(WeaponProfiles.Type.class)),
                        in.readNullable(FriendlyByteBuf::readInt), in.readNullable(FriendlyByteBuf::readBoolean))));
    }

    public static void handle(WeaponProfilesMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> WeaponProfiles.receive(message.profiles));
        context.setPacketHandled(true);
    }
}
