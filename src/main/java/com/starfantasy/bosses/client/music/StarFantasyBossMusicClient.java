package com.starfantasy.bosses.client.music;

import com.starfantasy.bosses.music.BossMusicRules;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;

public final class StarFantasyBossMusicClient {
    private StarFantasyBossMusicClient() {
    }

    public static void playBossMusic(SoundEvent soundEvent, LivingEntity mob, float volume, float pitch) {
        if (com.starfantasy.bosses.client.voidworm.VoidWormHopeCinematic.musicActive()) return;
        if (com.starfantasy.bosses.client.bossbar.VoidWormBossBarClientState.hasVisibleBar()) return;
        if (!BossMusicRules.shouldKeepPlaying(mob)) return;
        com.starfantasy.library.music.client.StarFantasyBossMusicClient.playEntityBossMusic(
                soundEvent, mob, volume, pitch,
                BossMusicRules::shouldKeepPlaying,
                BossMusicRules::shouldFadeImmediately);
    }

    public static void clear() {
        com.starfantasy.library.music.client.StarFantasyBossMusicClient.clear();
    }

}
