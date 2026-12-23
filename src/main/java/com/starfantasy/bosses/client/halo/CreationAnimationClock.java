package com.starfantasy.bosses.client.halo;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;

public final class CreationAnimationClock {
    private static long last=Util.getNanos();
    private static double seconds;
    public static double seconds(){
        long now=Util.getNanos();
        if(!Minecraft.getInstance().isPaused())seconds+=(now-last)/1_000_000_000D;
        last=now;
        return seconds;
    }
    private CreationAnimationClock(){}
}
