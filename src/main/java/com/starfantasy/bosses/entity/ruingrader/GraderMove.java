package com.starfantasy.bosses.entity.ruingrader;

import net.minecraft.util.RandomSource;
import software.bernie.geckolib.core.animation.RawAnimation;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public enum GraderMove {
    IDLE(0), LASER(198), PUNISH(198), DASH(167), ARM(261), STOMP(126), SWIPE(114),
    SPIN(210), LEG(214), HIT(72), BROKEN(200),
    ENERGY(87), DESTROY_DASH(244), DESTROY_LASER(198), DESTROY_MOVE(216),
    DESTROY_MOVEATK(207), DESTROY_ENHANCE(215);

    private static final int BROKEN_FALL_TICKS = 42;
    private static final int BROKEN_RISE_TICKS = 91;
    public final int duration;
    GraderMove(int duration) { this.duration = duration; }
    public boolean tracking() { return this == LASER || this == PUNISH || this == DESTROY_LASER; }
    public boolean dash() { return this == DASH || this == DESTROY_DASH; }
    public int dashStart() { return this == DESTROY_DASH ? 84 : 39; }

    GraderMove enhanced() {
        return switch (this) {
            case LASER -> DESTROY_LASER;
            case DASH -> DESTROY_DASH;
            case SPIN -> DESTROY_MOVE;
            case STOMP -> DESTROY_ENHANCE;
            case SWIPE -> DESTROY_MOVEATK;
            case PUNISH -> ENERGY;
            default -> this;
        };
    }

    private static final RawAnimation LASER_START = once("laser_start"), LASER_LOOP = loop("laser_loop"), LASER_END = once("laser_end");
    private static final RawAnimation DASH_START = once("dash_start"), DASH_LOOP = loop("dash_loop"), DASH_END = once("dash_end");
    private static final RawAnimation SPIN_START = once("spin_start"), SPIN_LOOP = loop("spin_loop"), SPIN_END = once("spin_end");
    private static final RawAnimation DOWN = once("broken_start"), REST = loop("broken_loop"), UP = once("broken_end");
    private static final RawAnimation BALL = once("combo_energyball");
    private static final RawAnimation[] RUSH = phases("destroy_dash"), CHASE = phases("destroy_move"),
            SWEEP = phases("destroy_moveatk"), CRASH = phases("destroy_enhance");
    private static RawAnimation[] phases(String name) {
        return new RawAnimation[]{once(name+"_start"), loop(name+"_loop"), once(name+"_end")};
    }
    private static final RawAnimation PUNCHES = once("combo_arm"), STOMPS = once("combo_stomp"),
            CLAP = once("combo_swipe"), KICKS = once("combo_leg"), STAGGER = once("hit");

    private static RawAnimation once(String clip) { return RawAnimation.begin().thenPlayAndHold(clip); }
    private static RawAnimation loop(String clip) { return RawAnimation.begin().thenLoop(clip); }

    public int phaseStart(int t, int dashStop) {
        return switch (this) {
            case LASER, PUNISH, DESTROY_LASER -> t >= 159 ? 159 : t >= 59 ? 59 : 0;
            case DESTROY_DASH -> t>=dashStop ? dashStop : t>=84 ? 84 : 0;
            case DESTROY_MOVE -> t>=176 ? 176 : t>=41 ? 41 : 0;
            case DESTROY_MOVEATK -> t>=179 ? 179 : t>=33 ? 33 : 0;
            case DESTROY_ENHANCE -> t>=107 ? 107 : t>=47 ? 47 : 0;
            case DASH -> t >= dashStop ? dashStop : t >= 39 ? 39 : 0;
            case SPIN -> t >= 146 ? 146 : t >= 45 ? 45 : 0;
            case BROKEN -> t >= duration - BROKEN_RISE_TICKS ? duration - BROKEN_RISE_TICKS
                    : t >= BROKEN_FALL_TICKS ? BROKEN_FALL_TICKS : 0;
            default -> 0;
        };
    }

    public boolean isLoop(int phase) {
        return switch (this) {
            case LASER,PUNISH,DESTROY_LASER -> phase==59;
            case DESTROY_DASH -> phase==84;
            case DESTROY_MOVE -> phase==41;
            case DESTROY_MOVEATK -> phase==33;
            case DESTROY_ENHANCE -> phase==47;
            case DASH -> phase==39;
            case SPIN -> phase==45;
            case BROKEN -> phase==BROKEN_FALL_TICKS;
            default -> false;
        };
    }

    RawAnimation animation(int t, int dashStop) {
        return switch (this) {
            case LASER, PUNISH, DESTROY_LASER -> t < 59 ? LASER_START : t < 159 ? LASER_LOOP : LASER_END;
            case ENERGY -> BALL;
            case DESTROY_DASH -> RUSH[t<84?0:t<dashStop?1:2];
            case DESTROY_MOVE -> CHASE[t<41?0:t<176?1:2];
            case DESTROY_MOVEATK -> SWEEP[t<33?0:t<179?1:2];
            case DESTROY_ENHANCE -> CRASH[t<47?0:t<107?1:2];
            case DASH -> t < 39 ? DASH_START : t < dashStop ? DASH_LOOP : DASH_END;
            case SPIN -> t < 45 ? SPIN_START : t < 146 ? SPIN_LOOP : SPIN_END;
            case BROKEN -> t < BROKEN_FALL_TICKS ? DOWN : t < duration - BROKEN_RISE_TICKS ? REST : UP;
            case ARM -> PUNCHES;
            case STOMP -> STOMPS;
            case SWIPE -> CLAP;
            case LEG -> KICKS;
            case HIT -> STAGGER;
            default -> throw new IllegalStateException("Idle uses the locomotion controller");
        };
    }

    public double clipTick(double tick) {
        if (this == ARM) return tick - .30 * ease(1 - Math.abs(tick - 49) / 5)
                - .50 * ease(1 - Math.abs(tick - 69) / 5);
        if (this == LEG) return tick + ease((tick - 152) / 6) * (1 - ease((tick - 158) / 8));
        return tick;
    }

    static double ease(double t) {
        t = Math.min(1, Math.max(0, t));
        return t * t * (3 - 2 * t);
    }

    static final class Deck {
        private final EnumSet<GraderMove> cards = EnumSet.noneOf(GraderMove.class);

        private boolean eligible(GraderMove move, double distance) {
            return switch (move) {
                case LASER -> true;
                case LEG, DASH -> distance <= 40;
                case SPIN -> cards.size() == 1 && distance <= 10;
                default -> distance <= 10;
            };
        }

        GraderMove draw(double distance, RandomSource random) {
            if (cards.isEmpty()) cards.addAll(EnumSet.of(LASER, DASH, ARM, STOMP, SWIPE, SPIN, LEG));
            List<GraderMove> ready = new ArrayList<>(7);
            for (GraderMove move : cards) if (eligible(move, distance)) ready.add(move);
            if (ready.isEmpty()) {
                cards.clear();
                return PUNISH;
            }
            GraderMove move = ready.get(random.nextInt(ready.size()));
            cards.remove(move);
            return move;
        }

        void clear() { cards.clear(); }
    }
}
