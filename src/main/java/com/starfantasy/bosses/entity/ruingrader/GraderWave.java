package com.starfantasy.bosses.entity.ruingrader;

import net.minecraft.util.Mth;

public record GraderWave(int startTick, int startRadius) {
    public static final int DURATION = 20;
    private static final int DISTANCE = 30;

    public double radiusAt(double elapsed) {
        return startRadius + DISTANCE * Mth.clamp(elapsed / DURATION, 0, 1);
    }
}
