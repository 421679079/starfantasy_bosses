package com.starfantasy.bosses.combat.polearm;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public record StaffView(Vec3 cameraOffset, Vec3 direction, float bodyOffset) {
    public static final float FIRST_PERSON = -181f;

    public static StaffView fromPlayer(Player player, float offset) {
        return new StaffView(Vec3.ZERO, player.getLookAngle(), offset);
    }

    boolean hasBodyYaw() {
        return bodyOffset != FIRST_PERSON;
    }

    Vec3 horizontalForward(Player player) {
        if (hasBodyYaw()) return Vec3.directionFromRotation(0, player.getYRot() + bodyOffset).normalize();
        Vec3 flat = direction.multiply(1, 0, 1);
        return flat.lengthSqr() < 1e-8 ? Vec3.directionFromRotation(0, player.getYRot()).normalize() : flat.normalize();
    }

    public boolean valid() {
        return cameraOffset.lengthSqr() <= 64 * 64 && Math.abs(direction.lengthSqr() - 1) < 1e-3
                && (bodyOffset == FIRST_PERSON || Math.abs(bodyOffset) <= 90);
    }

    public static void write(FriendlyByteBuf buf, StaffView view) {
        writeVector(buf, view.cameraOffset);
        writeVector(buf, view.direction);
        buf.writeFloat(view.bodyOffset);
    }

    public static StaffView read(FriendlyByteBuf buf) {
        return new StaffView(readVector(buf), readVector(buf), buf.readFloat());
    }

    private static void writeVector(FriendlyByteBuf buf, Vec3 v) {
        buf.writeFloat((float) v.x);
        buf.writeFloat((float) v.y);
        buf.writeFloat((float) v.z);
    }

    private static Vec3 readVector(FriendlyByteBuf buf) {
        return new Vec3(buf.readFloat(), buf.readFloat(), buf.readFloat());
    }
}
