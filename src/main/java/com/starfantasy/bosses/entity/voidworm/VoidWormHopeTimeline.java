package com.starfantasy.bosses.entity.voidworm;

public final class VoidWormHopeTimeline {
    public static final int BLACK_TICKS=120, MUSIC_START=120, MUSIC_FADE=20, MOVIE_START=180;
    public static final int MOVIE_TICKS=240,WORLD_FADE=20;
    public static final int SHIELD_HOLD=80,DOME_FADE=10,RING_EXPAND=20,COLUMN_FADE=20,CAMERA_DELAY=30,CAMERA_RETURN=30;
    public static final int MOVIE_END=MOVIE_START+MOVIE_TICKS,SHIELD_BURST=MOVIE_END+SHIELD_HOLD;
    public static final int CONTROL_RELEASE=SHIELD_BURST+CAMERA_DELAY+CAMERA_RETURN;
    public static final int STAGE_END=CONTROL_RELEASE;
    public static final float SHIELD_RADIUS=20,DOME_EXPANSION_RADIUS=40,EXPANSION_RADIUS=60;
    public static final int COLUMN_COUNT=32;
    public static final int BURST_PARTICLES=288,BURST_PARTICLE_TICKS=30;
    public static final float BURST_PARTICLE_RADIUS=3;
    public static final float VOICE_VOLUME=.7F;
    private static final int[] VOICES={120,200,280,335,420,500,560};
    public static final int VOICE_COUNT=VOICES.length;
    public static int voiceStart(int line){return VOICES[line];}
    public static int subtitleHold(int line){return line+1<VOICES.length?VOICES[line+1]-VOICES[line]:90;}
    public static String speaker(int line){return line==0?"???":"dimension_will";}
    private VoidWormHopeTimeline(){}
}
