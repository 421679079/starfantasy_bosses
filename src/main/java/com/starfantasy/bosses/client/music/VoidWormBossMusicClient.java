package com.starfantasy.bosses.client.music;

import com.starfantasy.bosses.client.bossbar.VoidWormBossBarClientState;
import com.starfantasy.bosses.client.voidworm.VoidWormHopeCinematic;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class VoidWormBossMusicClient {
    private static Music sound;
    private static int retryTicks;

    private VoidWormBossMusicClient() {}

    public static void tick() {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !VoidWormBossBarClientState.hasVisibleBar()
                || VoidWormHopeCinematic.musicActive()
                || mc.options.getSoundSourceVolume(SoundSource.MASTER) <= 0
                || mc.options.getSoundSourceVolume(SoundSource.RECORDS) <= 0) {
            clear();
            return;
        }
        mc.getMusicManager().stopPlaying();
        if (retryTicks > 0) retryTicks--;
        if (sound != null && (mc.getSoundManager().isActive(sound) || retryTicks > 0)) return;
        clear();
        StarFantasyBossMusicClient.clear();
        sound = new Music();
        mc.getSoundManager().play(sound);
        retryTicks = 20;
    }

    public static void clear() {
        if (sound != null) Minecraft.getInstance().getSoundManager().stop(sound);
        sound = null;
        retryTicks = 0;
    }

    private static final class Music extends AbstractSoundInstance {
        private Music() {
            super(StarFantasyBossSoundRegistry.VOID_WORM_BGM.get(), SoundSource.RECORDS, RandomSource.create());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 1;
            pitch = 1;
        }
    }
}
