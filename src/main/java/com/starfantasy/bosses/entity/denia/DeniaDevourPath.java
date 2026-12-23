package com.starfantasy.bosses.entity.denia;

import com.starfantasy.bosses.entity.voidworm.VoidWormTuning;
import net.minecraft.world.phys.Vec3;

public final class DeniaDevourPath {
    public static final int WAIT = 40;
    public static final double SPEED = 4;
    public static final double BITE_HEIGHT = 4;
    public static final double START_X = -10;
    public static final double CURVATURE = (10 - BITE_HEIGHT) / (START_X * START_X);
    public static final double END_X = Math.sqrt((40 - BITE_HEIGHT) / CURVATURE);
    public static final double HEAD_FRONT = 13;
    public static final double TAIL_BACK = 19;
    public static final double LENGTH = arc(END_X) - arc(START_X);
    public static final double BITE_DISTANCE = -arc(START_X);
    public static final int BITE_TICK = WAIT + (int)Math.ceil((HEAD_FRONT + BITE_DISTANCE) / SPEED);
    public static final int EXIT_OPEN = WAIT + (int)Math.floor((LENGTH - 24) / SPEED);
    public static final int ENTRY_CLOSE = WAIT + (int)Math.ceil((HEAD_FRONT + VoidWormTuning.TAIL_DISTANCE + TAIL_BACK) / SPEED);
    public static final int WORM_END = WAIT + (int)Math.ceil((HEAD_FRONT + LENGTH + VoidWormTuning.TAIL_DISTANCE + TAIL_BACK) / SPEED);
    public static final int END = WORM_END + 20;

    private static double arc(double x) {
        double u = 2 * CURVATURE * x;
        return (u * Math.sqrt(1 + u * u) + Math.log(u + Math.sqrt(1 + u * u))) / (4 * CURVATURE);
    }

    public static double travel(double age) { return (age - WAIT) * SPEED - HEAD_FRONT; }

    public static Vec3 local(double distance) {
        if (distance < 0) return point(START_X).add(tangent(START_X).scale(distance));
        if (distance > LENGTH) return point(END_X).add(tangent(END_X).scale(distance - LENGTH));
        double low = START_X, high = END_X, target = arc(START_X) + distance;
        for (int i = 0; i < 28; i++) {
            double middle = (low + high) * .5;
            if (arc(middle) < target) low = middle; else high = middle;
        }
        return point((low + high) * .5);
    }

    public static Vec3 direction(double distance) {
        if (distance <= 0) return tangent(START_X);
        if (distance >= LENGTH) return tangent(END_X);
        return tangent(local(distance).x);
    }

    private static Vec3 point(double x) { return new Vec3(x, BITE_HEIGHT + CURVATURE * x * x, 0); }
    private static Vec3 tangent(double x) { return new Vec3(1, 2 * CURVATURE * x, 0).normalize(); }

    public static Vec3 orient(Vec3 local, float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vec3(-Math.sin(radians) * local.x, local.y, Math.cos(radians) * local.x);
    }

    public static double partDistance(int part) {
        if (part == 0) return 0;
        if (part == VoidWormTuning.BODY_COUNT + 1) return VoidWormTuning.TAIL_DISTANCE;
        return VoidWormTuning.FIRST_BODY + (part - 1) * VoidWormTuning.SPACING;
    }

    public static float portalScale(double age, boolean exit) {
        double start = exit ? EXIT_OPEN : 0, close = exit ? WORM_END : ENTRY_CLOSE;
        return (float)Math.max(0, Math.min(1, (age - start) / (exit ? 5 : 20)) * Math.min(1, (close + 20 - age) / 20));
    }

    private DeniaDevourPath() {}
}
