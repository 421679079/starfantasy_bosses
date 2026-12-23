package com.starfantasy.bosses.combat.polearm;

public record FlurryTiming(double start, double scale) {
    public static final int LENGTH = 12;
    public static final int FIRST_THRUST = 2;

    FlurryTiming next(int length, double nextScale) {
        return new FlurryTiming(start + length * scale, nextScale);
    }

    public int tickAt(int baseTick) {
        return (int) (Math.ceil(start + baseTick * scale) - Math.ceil(start));
    }

    public double elapsedAt(double poseTick) {
        return poseTick * scale - (Math.ceil(start) - start);
    }

    int thrustTick(PolearmMove move, int index) {
        return tickAt(move == PolearmMove.SPEAR_B_LOOP ? move.hitAt(index, move.windup) : FIRST_THRUST + 3 * index);
    }

    public float animationAge(float elapsed) {
        return (float) ((elapsed + (Math.ceil(start) - start)) / scale);
    }
}
