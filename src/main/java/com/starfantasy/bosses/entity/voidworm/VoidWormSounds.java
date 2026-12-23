package com.starfantasy.bosses.entity.voidworm;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class VoidWormSounds {
    public static void playAt(Entity source, SoundEvent sound,float volume) {
        if(source.level() instanceof ServerLevel level)
            level.playSound(null,source.getX(),source.getY(),source.getZ(),sound,SoundSource.HOSTILE,volume,1F);
    }
    public static void play(Entity source, SoundEvent sound) {
        play(source,sound,3.0F);
    }

    public static void play(Entity source, SoundEvent sound,float volume) {
        if (!(source.level() instanceof ServerLevel level)) return;
        for (var player : level.players())
            if (player.distanceToSqr(source) <= 256 * 256)
                player.playNotifySound(sound, SoundSource.HOSTILE, volume, 1.0F);
    }

    public static void playInDimension(Entity source, SoundEvent sound) {
        playInDimension(source, sound, 3F, 1F);
    }

    public static void playInDimension(Entity source, SoundEvent sound, float volume, float pitch) {
        if (!(source.level() instanceof ServerLevel level)) return;
        for (var player : level.players()) player.playNotifySound(sound, SoundSource.HOSTILE, volume, pitch);
    }

    private VoidWormSounds() {}
}
