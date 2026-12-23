package com.starfantasy.bosses.client.voidworm;

import com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaser;
import com.starfantasy.bosses.entity.voidworm.VoidWormCoreLaserEntity;
import com.starfantasy.bosses.registry.StarFantasyBossSoundRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class VoidWormCoreSounds {
    private static final Map<VoidWormCoreLaserEntity,State> CASTS = new HashMap<>();
    private static final class State {
        int wave;
        final ArrayList<Burst> sounds = new ArrayList<>();
    }
    public static void tick(VoidWormCoreLaserEntity cast) {
        if(cast.isRemoved() || cast.age(0)>=VoidWormCoreLaser.END_TICKS) {stop(cast);return;}
        var state=CASTS.computeIfAbsent(cast,key->new State());
        int wave=(int)cast.age(0)/VoidWormCoreLaser.BURST_LOOP_INTERVAL;
        if(wave<=state.wave)return;
        state.wave=wave;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.player.distanceToSqr(cast)>256*256)return;
        state.sounds.removeIf(Burst::isStopped);
        var sound=new Burst(cast);state.sounds.add(sound);mc.getSoundManager().play(sound);
    }
    public static void stop(VoidWormCoreLaserEntity cast) {
        var state=CASTS.remove(cast);
        if(state!=null)for(var sound:state.sounds)Minecraft.getInstance().getSoundManager().stop(sound);
    }
    public static void clear() {
        for(var cast:new ArrayList<>(CASTS.keySet()))stop(cast);
    }
    private static final class Burst extends AbstractTickableSoundInstance {
        private final VoidWormCoreLaserEntity cast;
        private int ticks;
        Burst(VoidWormCoreLaserEntity cast) {
            super(StarFantasyBossSoundRegistry.BURST_LOOP.get(),SoundSource.HOSTILE,RandomSource.create());
            this.cast=cast;volume=4;pitch=1;relative=true;attenuation=Attenuation.NONE;
        }
        @Override public void tick() {
            if(cast.isRemoved() || cast.level()!=Minecraft.getInstance().level
                    || cast.age(0)>=VoidWormCoreLaser.END_TICKS || ++ticks>=VoidWormCoreLaser.BURST_LOOP_INTERVAL)stop();
        }
    }
    private VoidWormCoreSounds() {}
}
