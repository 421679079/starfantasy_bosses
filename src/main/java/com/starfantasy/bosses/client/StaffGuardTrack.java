package com.starfantasy.bosses.client;

import com.starfantasy.library.vfx.client.polearm.PolearmTracks.Joint;
import java.util.Map;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

record StaffGuardTrack(Map<String, Key> bones, Key socket) {
    record Key(float[] position, float[] rotation, float[] move, float[] turn) {
        private static float value(float[] base, float[] delta, int i, float w) {
            return (base == null ? 0 : base[i]) + (delta == null ? 0 : delta[i] * w);
        }

        Vector3f pos(float w) {
            return new Vector3f(value(position, move, 0, w), value(position, move, 1, w), value(position, move, 2, w));
        }

        Quaternionf rot(float w, float stride, float pitch) {
            float x = value(rotation, turn, 0, w) * Mth.DEG_TO_RAD;
            float y = value(rotation, turn, 1, w) * Mth.DEG_TO_RAD;
            float z = value(rotation, turn, 2, w) * Mth.DEG_TO_RAD;
            return new Quaternionf().rotationZYX(z, y, Mth.lerp(stride, x, pitch));
        }
    }

    private Quaternionf rotation(String name, float w) {
        return bones.get(name).rot(w, 0, 0);
    }

    Joint joint(String name, float w, float stride, float pitch) {
        Key key = bones.get(name);
        Vector3f pos = key.pos(w);
        Quaternionf rot = key.rot(w, 0, 0);
        if (socket == null) {
            switch (name) {
                case "head", "left_arm", "right_arm" -> {
                    Quaternionf torso = rotation("body", w);
                    pos.rotate(torso).add(bones.get("body").pos(w));
                    rot.premul(torso);
                }
                case "left_leg", "right_leg" -> rot.rotateX(stride * pitch);
            }
        } else if (name.equals("RightHandLocator")) {
            Quaternionf palm = rotation("AllBody", w).mul(rotation("UpBody", w))
                    .mul(rotation("RightArm", w)).mul(rotation("RightForeArm", w)).mul(rotation("RightHand", w));
            rot.premul(palm.conjugate());
            pos.add(socket.pos(w).rotate(rot));
            rot.mul(socket.rot(w, 0, 0));
        } else if (stride > 0) {
            rot = key.rot(w, stride, pitch);
        }
        return new Joint(pos, rot, 1, 0);
    }
}
