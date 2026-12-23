package com.starfantasy.bosses.config;

public final class DeniaHudTuning {
    public static final double GUI_SCALE = 2.0;
    public static final double SIZE = 1.25;
    public static final double NAME_SIZE = 1.5;
    public static final double PIXELS_PER_ART_PIXEL = GUI_SCALE * SIZE / 4;
    public static final double TOP = 18.0;
    public static final double STAR_SPEED = 30.0;
    public static final double RING_SECONDS = 10.0;
    public static final double HAND_SECONDS = 4.0;
    public static final float HEALTH_EDGE_HALF_WIDTH = 3.0F;
    public static final double HEALTH_EDGE_FLOW_SECONDS = 2.4;

    public static final double POSTURE_Y = 410.0;
    public static final double POSTURE_WAVE_AMPLITUDE = 10.0;
    public static final double POSTURE_WAVE_SECONDS = 3.2;
    public static final double POSTURE_WAVE_PHASE_STEP = Math.PI / 2;

    public static final int TIP_MIN_TOP_PIXELS = (int) Math.ceil(TOP
            + (430 - 100) * PIXELS_PER_ART_PIXEL + 14);

    private DeniaHudTuning() {}
}
