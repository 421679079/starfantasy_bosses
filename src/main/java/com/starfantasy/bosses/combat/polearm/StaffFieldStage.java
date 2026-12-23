package com.starfantasy.bosses.combat.polearm;

public enum StaffFieldStage {
    RISE(PolearmMove.STAFF_A1, 1, 0, 15),
    CROSS(PolearmMove.STAFF_A2, 2, 3, 15),
    FALL(PolearmMove.STAFF_A3, 8, 2, 36);

    public static final float RADIUS = 2;
    public static final int HANDOFF_SAMPLE = 255;
    final PolearmMove move;
    final double multiplier;
    final int hits, interval;
    public final int visualTicks;

    StaffFieldStage(PolearmMove move, int hits, int interval, int visualTicks) {
        this.move = move;
        this.multiplier = move.hits[0] * StaffForm.BEAM.rangedScale;
        this.hits = hits;
        this.interval = interval;
        this.visualTicks = visualTicks;
    }

    public int hitTick(int index) { return move.windup + index * interval; }

    static StaffFieldStage of(PolearmMove move) {
        return switch (move) {
            case STAFF_A1 -> RISE;
            case STAFF_A2 -> CROSS;
            case STAFF_A3 -> FALL;
            default -> null;
        };
    }

    public static int handoffTick(String motion) {
        for (PolearmMove move : new PolearmMove[]{PolearmMove.STAFF_A1, PolearmMove.STAFF_A2, PolearmMove.STAFF_A3,
                PolearmMove.STAFF_SLAM, PolearmMove.STAFF_C, PolearmMove.STAFF_B_END, PolearmMove.STAFF_DASH})
            if (move.id.equals(motion)) return move.link;
        return -1;
    }
}
