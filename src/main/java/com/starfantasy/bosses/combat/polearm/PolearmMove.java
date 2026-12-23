package com.starfantasy.bosses.combat.polearm;

enum PolearmMove {
    STAFF_A1("staff_a_1", 8, 64, new int[]{2}, 1.0),
    STAFF_A2("staff_a_2", 11, 42, new int[]{4, 7}, .6, .6),
    STAFF_A3("staff_a_3", 20, 68, new int[]{14}, .3),
    STAFF_C("staff_combo_c", 24, 40, new int[]{8}, 1.5),
    STAFF_B_START("staff_combo_b_start", 0, 15, 15),
    STAFF_B_LOOP("staff_combo_b_loop", 0, StaffRain.ROUND_TICKS, StaffRain.ROUND_TICKS),
    STAFF_B_END("staff_combo_b_end", 0, 10, 54),
    STAFF_DASH(StaffDash.MOTION, StaffDash.TICKS, StaffDash.ANIMATION_TICKS, new int[]{0}, 1.5),
    STAFF_SLAM("staff_slam", 0, 26, 48),
    A1("combo_a_1", 2, 5, 18, 1.0),
    A2("combo_a_2", 7, 11, 24, 1.5),
    A3("combo_a_3", 6, 18, 32, 1.5, 1.0),
    A4("combo_a_4", 5, 12, 27, 2.7),
    A5("combo_a_5", 14, 22, 34, 1.6, 1.6, 1.6),
    SPEAR_A1("spear_a_1", 8, 29, new int[]{1, 4}, .5, .5),
    SPEAR_A2("spear_a_2", 10, 36, new int[]{1, 5}, .5, 1.0),
    SPEAR_A3("spear_a_3", 13, 47, new int[]{2, 4}, .4, 1.5),
    SPEAR_A4("spear_a_4", 13, 45, new int[]{3, 9}, 1.0, 1.2),
    SPEAR_A5("spear_a_5", 7, 23, new int[]{4}, 1.7),
    SPEAR_A6("spear_a_6", 23, 50, new int[]{12, 13, 14}, 1.2, 1.2, 1.2),
    SPEAR_D("spear_combo_d", 13, 49, new int[]{5, 7, 9, 11, 13}, .2, .2, .2, .2, .2),
    SPEAR_D_END("spear_combo_d_end", 17, 52, new int[]{10}, 1.5),
    SPEAR_C("spear_combo_c", 20, 36, new int[]{9, 10, 11, 12}, .9, .9, .9, .9),
    SPEAR_B_START("spear_combo_b_start", 6, 6, 6),
    SPEAR_B_LOOP("spear_combo_b_loop", 6, 6, new int[]{1, 3, 4, 5}, .55, .55, .55, .55),
    SPEAR_B_END("spear_combo_b_end", 14, 40, new int[]{7}, 1.7),
    SPEAR_UPPERCUT("spear_uppercut", 14, 40, new int[]{7}, 1.4),
    SPEAR_RISE(SpearRise.MOTION, 0, 0, 0),
    SPEAR_DASH_GROUND(SpearDash.GROUND, SpearDash.TICKS, SpearDash.ANIMATION_TICKS, new int[]{0}, 1.8),
    SPEAR_DASH_AIR(SpearDash.AIR, SpearDash.TICKS, SpearDash.ANIMATION_TICKS, new int[]{0}, 1.8),
    SPEAR_SWEEP(SpearSweep.MOTION, SpearSweep.ACTIVE_TICKS, 24, new int[]{SpearSweep.HIT_TICK}, 1.4),
    SPEAR_FALL_START("spear_falling_start", 0, 1, 1, .4),
    SPEAR_FALL_LOOP("spear_falling_loop", 0, 200, 200, .4),
    SPEAR_FALL_END("spear_falling_end", 0, 4, 19, .8),
    D("combo_d", 8, 13, 26, 1.8),
    D_START("combo_d_start", 0, 8, 8),
    D_LOOP("combo_d_loop", 0, 8, 8, .05),
    D_END("combo_d_end", 0, 16, 16),
    C("combo_c", 8, 15, 30, 2.6),
    B_START("combo_b_start", 0, 6, 6),
    B_LOOP("combo_b_loop", FlurryTiming.FIRST_THRUST, FlurryTiming.LENGTH, FlurryTiming.LENGTH, 1.0, 1.0, 1.0, 1.0),
    B_END("combo_b_end", 7, 15, 23, 2.7),
    HALBERD_FALL_START("combo_falling_start", 0, 1, 1, .4),
    HALBERD_FALL_LOOP("combo_falling_loop", 0, 200, 200, .4),
    HALBERD_FALL_END("combo_falling_end", 0, 4, 19, 1.3);

    private static final int HALBERD_LINK_TICKS = 5;
    private static final int SPEAR_KICK_LINK_TICKS = 5;
    private static final int HALBERD_BUFFER_TICKS = 5;
    private static final int SPEAR_BUFFER_TICKS = 5;
    final String id;
    final int windup, link, duration;
    final double[] hits;
    private final int[] strikeFrames;

    PolearmMove(String id, int windup, int link, int duration, double... hits) {
        this(id, windup, link, duration, null, hits);
    }

    PolearmMove(String id, int link, int duration, int[] frames, double... hits) {
        this(id, frames[0], link, duration, frames, hits);
        if (frames.length != hits.length) throw new IllegalArgumentException(id);
    }

    PolearmMove(String id, int windup, int link, int duration, int[] frames, double[] hits) {
        this.strikeFrames = frames;
        this.id = id;
        this.windup = windup;
        this.link = link;
        this.duration = duration;
        this.hits = hits;
    }

    double timeScale(double speed) {
        if (spear() || staff()) return 1.0;
        double base = PolearmTimingConfig.HALBERD_BASE_ATTACK_SPEED.get();
        return Math.sqrt(base / Math.min(5.0, Math.max(0.1, speed)));
    }

    int windupAt(double speed) {
        return (int) Math.ceil(windup * timeScale(speed));
    }

    static double spearDamageScale(double speed) {
        return Math.sqrt(Math.max(0, speed) / PolearmTimingConfig.SPEAR_BASE_ATTACK_SPEED.get());
    }

    int hitAt(int index, int actualWindup) {
        if (strikeFrames != null) return actualWindup + strikeFrames[index] - windup;
        if (this == A3) return isElbow(index) ? actualWindup + 9 : actualWindup;
        if (this == C) return actualWindup - 1;
        return actualWindup + index;
    }

    boolean isElbow(int index) {
        return this == A3 && index == 1;
    }

    PolearmMove next() {
        return switch (this) {
            case STAFF_A1 -> STAFF_A2;
            case STAFF_A2 -> STAFF_A3;
            case STAFF_A3 -> STAFF_A1;
            case A1 -> A2;
            case A2 -> A3;
            case A3 -> A4;
            case A4 -> A5;
            case SPEAR_A1 -> SPEAR_A2;
            case SPEAR_A2 -> SPEAR_A3;
            case SPEAR_A3 -> SPEAR_A4;
            case SPEAR_A4 -> SPEAR_A5;
            case SPEAR_A5 -> SPEAR_A6;
            case SPEAR_A6, SPEAR_D_END, SPEAR_C, SPEAR_B_END -> SPEAR_A1;
            case SPEAR_D -> SPEAR_D_END;
            case C -> D;
            default -> A1;
        };
    }

    private PolearmMove delayedFollowUp() {
        return switch (this) {
            case STAFF_A1 -> STAFF_C;
            case STAFF_A2 -> STAFF_B_START;
            case A1 -> D_START;
            case A2 -> C;
            case A3 -> B_START;
            case SPEAR_A2 -> SPEAR_D;
            case SPEAR_A3 -> SPEAR_C;
            case SPEAR_A4 -> SPEAR_B_START;
            default -> null;
        };
    }

    boolean staff() { return id.startsWith("staff_"); }
    boolean staffFinisher() { return this == STAFF_C || this == STAFF_B_END || this == STAFF_SLAM; }
    boolean spear() { return id.startsWith("spear_"); }
    boolean flurry() { return this == B_LOOP || this == SPEAR_B_LOOP; }
    boolean spearFinisher() { return this == SPEAR_B_END || this == SPEAR_C || this == SPEAR_D_END; }
    boolean sweep() { return this == SPEAR_SWEEP; }
    boolean spearBasic() { return id.startsWith("spear_a_"); }
    boolean spearGroundCombo() {
        return spearBasic() || this == SPEAR_D || this == SPEAR_B_START || this == SPEAR_B_LOOP || spearFinisher();
    }

    boolean buffersComboAttack() {
        return switch (this) {
            case STAFF_A1, STAFF_A2, STAFF_A3, A1, A2, A3, A4, A5, C, D, B_END -> true;
            default -> spearBasic() || this == SPEAR_D || spearFinisher();
        };
    }

    boolean dash() { return this == SPEAR_DASH_GROUND || this == SPEAR_DASH_AIR; }

    int bufferStart(int actualLink) {
        return switch (this) {
            case STAFF_A1 -> 3;
            case STAFF_A2 -> 6;
            case STAFF_A3 -> 15;
            case STAFF_SLAM -> 20;
            case SPEAR_A2 -> 4;
            case SPEAR_A3 -> 5;
            case SPEAR_A4 -> 7;
            default -> actualLink - (spear() ? SPEAR_BUFFER_TICKS : HALBERD_BUFFER_TICKS);
        };
    }

    int repeatLimit() {
        return switch (this) {
            case B_LOOP, SPEAR_B_LOOP, STAFF_B_LOOP -> 4;
            case D_LOOP -> 5;
            default -> throw new IllegalStateException("Not a repeating attack: " + id);
        };
    }

    private int spearBranchStart() { return this == SPEAR_A4 ? link + 1 : link; }

    int comboEnd() {
        if (this == STAFF_A1) return bufferStart(link) + 20;
        if (this == STAFF_A2) return 27;
        if (staff()) return link;
        if (spearBasic()) return spearBranchStart() + 10;
        if (spearFinisher()) return link;
        if (this == SPEAR_D) return link + SPEAR_KICK_LINK_TICKS;
        if (sweep() || this == SPEAR_UPPERCUT || landing()) return link;
        if (spear() || descending()) return duration;
        return delayedFollowUp() == null ? Math.min(duration, link + HALBERD_LINK_TICKS) : duration;
    }

    PolearmMove comboFollowUp(int baseAge, boolean freshPress) {
        if (staffFinisher()) return baseAge == link ? STAFF_A1 : null;
        if (this == STAFF_A3) return baseAge == link ? next() : null;
        if (staff()) {
            if (baseAge < link || baseAge >= comboEnd()) return null;
            if (baseAge < comboEnd() - 10) return next();
            return freshPress ? delayedFollowUp() : null;
        }
        if (this == SPEAR_UPPERCUT) return null;
        if ((this == D_END || spearFinisher()) && baseAge == link) return next();
        if (baseAge < link || baseAge >= comboEnd()) return null;
        if (spearBasic()) {
            PolearmMove branch = delayedFollowUp();
            if (branch == null || baseAge < spearBranchStart() || baseAge == link && !freshPress) return next();
            return freshPress ? branch : null;
        }
        if (this == SPEAR_D) return SPEAR_D_END;
        if (baseAge < link + HALBERD_LINK_TICKS) return next();
        return freshPress ? delayedFollowUp() : null;
    }

    boolean startsPlunge() { return this == HALBERD_FALL_START || this == SPEAR_FALL_START; }

    boolean descending() { return startsPlunge() || this == HALBERD_FALL_LOOP || this == SPEAR_FALL_LOOP; }

    boolean landing() { return this == HALBERD_FALL_END || this == SPEAR_FALL_END; }

    boolean aerial() { return descending() || landing(); }
}
