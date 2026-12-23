package com.starfantasy.bosses.combat.polearm;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record StaffSweep(Vec3 emitter, Vec3 landing, StaffForm form, Vec3 forward, Vec3 right) {
    private static final int FLOOR_DEPTH = 10;
    static final double HALF_WIDTH = 5, HALF_HEIGHT = 1.5;

    public StaffSweep(Vec3 emitter, Vec3 landing, StaffForm form) {
        this(emitter, landing, form, landing.subtract(emitter).multiply(1, 0, 1).normalize());
    }

    private StaffSweep(Vec3 emitter, Vec3 landing, StaffForm form, Vec3 forward) {
        this(emitter, landing, form, forward, new Vec3(-forward.z, 0, forward.x));
    }

    static StaffSweep cast(ServerPlayer player, StaffView view, StaffBeam.Aim pick, StaffForm form) {
        Vec3 feet = player.position();
        Vec3 toward = pick == null ? Vec3.ZERO : pick.part().getBoundingBox().getCenter().subtract(feet).multiply(1, 0, 1);
        Vec3 forward = toward.lengthSqr() > 1e-8 ? toward.normalize() : view.horizontalForward(player);
        Vec3 first = StaffBeam.floorBelow(player, feet.add(forward.scale(2)), FLOOR_DEPTH);
        return new StaffSweep(feet.add(0, 4, 0), first, form);
    }

    public Vec3 center(double age) {
        return landing.add(forward.scale(Mth.clamp(age, 0, form.sweepTicks)));
    }

    public Vec3 source(int lane) { return emitter.add(right.scale(lane * 3)); }
    public Vec3 endpoint(int lane, double age) { return center(age).add(right.scale(lane * 2)); }
}
