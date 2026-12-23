package com.starfantasy.bosses.entity.voidworm;

public final class VoidWormDeathTimeline {
    private static final int PREVIEW_BODY_END=168;
    private static final int PREVIEW_SHIFT=(int)Math.ceil(PREVIEW_BODY_END
            *Math.pow(1.0/(VoidWormTuning.BODY_COUNT+1),1/2.2))-8;
    public static final int HOPE_CHARGE_START=PREVIEW_BODY_END-PREVIEW_SHIFT;
    public static final int HOPE_CHARGE_TICKS=22;
    public static final int HOPE_HEAD_EXPLOSION=HOPE_CHARGE_START+HOPE_CHARGE_TICKS;
    public static final int HOPE_END=HOPE_HEAD_EXPLOSION+VoidWormTuning.DEATH_BURST_TICKS;
    private static final int[] HOPE_BODY=new int[VoidWormTuning.BODY_COUNT+2];
    static {
        int count=VoidWormTuning.BODY_COUNT+1;
        for(int index=1;index<=count;index++)
            HOPE_BODY[index]=(int)Math.ceil(PREVIEW_BODY_END*Math.pow((count+1-index)/(double)count,1/2.2))-PREVIEW_SHIFT;
    }
    public static int bodyExplosion(int index,boolean hope) {
        return hope?HOPE_BODY[index]:VoidWormTuning.HEAD_EXPLOSION_TICKS+VoidWormTuning.BODY_EXPLOSION_INTERVAL*index;
    }
    private VoidWormDeathTimeline(){}
}
