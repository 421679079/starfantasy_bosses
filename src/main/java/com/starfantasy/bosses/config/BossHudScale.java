package com.starfantasy.bosses.config;

public final class BossHudScale {
    public static float forWidth(int screenPixels) { return Math.min(1F, Math.max(1, screenPixels) / 1600F); }
    private BossHudScale() {}
}
