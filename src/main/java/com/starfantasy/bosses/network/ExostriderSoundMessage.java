package com.starfantasy.bosses.network;

import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

public record ExostriderSoundMessage(net.minecraft.resources.ResourceLocation dimension, boolean casting, double x, double y, double z) {
    public static ExostriderSoundMessage decode(FriendlyByteBuf buffer) {
        return new ExostriderSoundMessage(buffer.readResourceLocation(), buffer.readBoolean(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
    public static void encode(ExostriderSoundMessage message, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(message.dimension()); buffer.writeBoolean(message.casting());
        buffer.writeDouble(message.x()); buffer.writeDouble(message.y()); buffer.writeDouble(message.z());
    }
    public static void handle(ExostriderSoundMessage message, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        if (context.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.play(message)));
        }
        context.setPacketHandled(true);
    }
    private static final class ClientHandler {
        static void play(ExostriderSoundMessage message) {
            var minecraft = Minecraft.getInstance();
            if (minecraft.level == null || minecraft.player == null || !minecraft.level.dimension().location().equals(message.dimension())) return;
            var sound = message.casting() ? StarFantasyBossSoundRegistry.EXOSTRIDER_CAST.get() : StarFantasyBossSoundRegistry.EXOSTRIDER_SUMMON.get();
            minecraft.getSoundManager().play(new SimpleSoundInstance(sound.getLocation(), SoundSource.PLAYERS,
                    1F, 1F, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE,
                    message.x(), message.y(), message.z(), false));
        }
    }
}
